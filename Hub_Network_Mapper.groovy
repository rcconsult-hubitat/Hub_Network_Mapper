import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import groovy.transform.Field
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Matcher
import java.util.regex.Pattern

#include rcHubNetworkMapper.HubNetworkMapperScanner
#include rcHubNetworkMapper.HubNetworkMapperUI
#include rcHubNetworkMapper.HubNetworkMapperGraphJS
#include rcHubNetworkMapper.HubNetworkMapperConfigJS

@Field static ConcurrentHashMap<String, String> STATIC_ASSET_CACHE = new ConcurrentHashMap<String, String>()
@Field static ConcurrentHashMap<String, Map> LOOPBACK_TTL_CACHE = new ConcurrentHashMap<String, Map>()
@Field static ConcurrentHashMap<String, Map> SNAPSHOT_MEMO_CACHE = new ConcurrentHashMap<String, Map>()

@Field static final String APP_VERSION = "1.0.0"
@Field static final String STATIC_BUNDLE_VERSION = "hnm20"

@Field static final int DEFAULT_WEAK_LQI_THRESHOLD = 120
@Field static final int DEFAULT_CRITICAL_LQI_THRESHOLD = 70
@Field static final int DEFAULT_WEAK_RSSI_THRESHOLD = -82
@Field static final int DEFAULT_ASYMMETRIC_COST_DELTA = 3
@Field static final int DEFAULT_STALE_HOURS = 24
@Field static final int MAX_LEARNED_ROUTES = 200
@Field static final int MAX_PEER_HUBS = 8
@Field static final int MAX_NODES_PER_PEER_HUB = 400
@Field static final int MAX_STATIC_CACHE_ENTRIES = 32
@Field static final int MAX_LOOPBACK_CACHE_ENTRIES = 48
@Field static final int MAX_SNAPSHOT_MEMO_ENTRIES = 8
@Field static final int MAX_INGEST_BODY_CHARS = 524288
@Field static final long LOOPBACK_CACHE_TTL_MS = 30000L

@Field static final List<Map> DEVICE_POOL_CATALOG = [
    [input: "allHubDevices", cap: "capability.*", title: "All Hub Devices"]
]

@Field static final Pattern LIB_MARKER_PATTERN = ~/ \/\/ library marker [A-Za-z0-9_.:-]+, line \d+/
@Field static final Pattern LINE_EDGE_WS_PATTERN = ~/(?m)^[ \t]+|[ \t]+$/
@Field static final Pattern BLANK_LINES_PATTERN = ~/\r?\n(?:\r?\n)+/
@Field static final Pattern LOG_TOKEN_REDACT_PATTERN = Pattern.compile('(?i)(access_token|editor_key|token|api_key|apikey|authorization|secret|password)(\\s*[=:]\\s*)(Bearer\\s+)?([^\\s&",;\'\\}]+)')
@Field static final Pattern SAFE_ID_TOKEN_PATTERN = ~/^[A-Za-z0-9_:-]{1,64}$/
@Field static final Pattern SHORT_HEX_ADDR_PATTERN = ~/^(?:0x)?([0-9A-Fa-f]{4})$/
@Field static final Pattern SHORT_HEX_PARTIAL_PATTERN = ~/^[0-9A-F]{1,3}$/
@Field static final Pattern SAFE_UID_SANITIZE_PATTERN = ~/[^A-Za-z0-9_-]/
@Field static final Pattern NUM_RANGE_EXPR_PATTERN = ~/^(-?\d+(?:\.\d+)?)\s*-\s*(-?\d+(?:\.\d+)?)$/
@Field static final Pattern NUM_CMP_EXPR_PATTERN = ~/^(<=|>=|!=|==|=|<|>)\s*(-?\d+(?:\.\d+)?)$/
@Field static final Pattern NUM_PLAIN_EXPR_PATTERN = ~/^-?\d+(?:\.\d+)?$/
@Field static final Pattern ZB_NEIGHBOR_LINE_PATTERN = ~/\[([^\],]*),\s*([0-9A-Fa-f]{4})\]\s*,\s*LQI\s*:\s*(\d+)\s*,\s*age\s*:\s*(\d+)\s*,\s*inCost\s*:\s*(\d+)\s*,\s*outCost\s*:\s*(\d+)/
@Field static final Pattern ZB_ROUTE_LINE_PATTERN = ~/status\s*:\s*([A-Za-z0-9_-]+).*?\[([^\],]*),\s*([0-9A-Fa-f]{4})\]\s+via\s+\[([^\],]*),\s*([0-9A-Fa-f]{4})\]/
@Field static final Pattern ZB_CHILD_LINE_PATTERN = ~/\[([^\],]*),\s*([0-9A-Fa-f]{4})\s*,\s*type\s*:\s*([A-Za-z0-9_]+)\]/

definition(
    name: "Hub Network Mapper",
    namespace: "rcHubNetworkMapper",
    author: "Rasmus Christiansen",
    description: "Interactive UI2 network topology and RF health explorer for Zigbee, Z-Wave, Matter/Thread, LAN/Virtual, and Hub Mesh peers—with star-radial, hierarchical tree, and circular room-cluster maps plus dashboard embeds.",
    category: "Utility",
    menu: "Apps",
    version: "1.0.0",
    iconUrl: "",
    iconX2Url: "",
    installOnOpen: true,
    singleInstance: true,
    singleThreaded: true,
    oauth: true
)

preferences {
    page(name: "mainPage")
    page(name: "mapPage")
    page(name: "configPage")
}

mappings {
    path("/dashboard") { action: [GET: "handleRenderDashboardRedirect"] }
    path("/map") { action: [GET: "handleRenderStandaloneMap"] }
    path("/fullscreen") { action: [GET: "handleRenderParameterizedFullscreen"] }
    path("/svg") { action: [GET: "handleRenderParameterizedSvg"] }
    path("/api/asset") { action: [GET: "handleApiStaticAsset"] }
    path("/api/bootstrap") { action: [GET: "handleApiBootstrap"] }
    path("/api/status") { action: [GET: "handleApiStatus"] }
    path("/api/refresh") { action: [POST: "handleApiTriggerRefresh"] }
    path("/api/collector/clear-routes") { action: [POST: "handleApiClearLearnedRoutes"] }
    path("/api/snapshot/ingest") { action: [POST: "handleApiIngestBrowserSnapshot"] }
}

// ============================================================================
// LOGGING, TOKEN SECURITY & LIFECYCLE
// ============================================================================

Boolean isDebugEnabled() {
    return (settings?.enableDebug == true)
}

Boolean isInfoEnabled() {
    return (settings?.enableInfo != false)
}

String sanitizeLogMessage(def rawMsg) {
    if (rawMsg == null) return ""
    String s = rawMsg.toString()
    s = LOG_TOKEN_REDACT_PATTERN.matcher(s).replaceAll('$1$2[REDACTED]')
    String tok = (state?.accessToken ?: "").toString()
    if (tok && tok.length() >= 8) s = s.replace(tok, "[REDACTED]")
    String edKey = (state?.editorKey ?: "").toString()
    if (edKey && edKey.length() >= 8) s = s.replace(edKey, "[REDACTED]")
    return s
}

String formatDeviceLogRef(def devObj = null, def fallbackId = null, String fallbackName = "Device") {
    String devId = (devObj?.id ?: fallbackId ?: "?").toString().trim()
    String nm = ""
    try {
        nm = (devObj?.displayName ?: devObj?.label ?: devObj?.name ?: "").toString().trim()
    } catch (Exception ignored) {}
    if (!nm) nm = (fallbackName ?: "Device").trim()
    return "'${nm}' (#${devId})"
}

void infoLog(String msg) {
    if (isInfoEnabled()) log.info "[Hub Network Mapper #${app.id}] ${sanitizeLogMessage(msg)}"
}

void debugLog(String msg) {
    if (isDebugEnabled()) log.debug "[Hub Network Mapper #${app.id}] ${sanitizeLogMessage(msg)}"
}

void warnLog(String msg) {
    log.warn "[Hub Network Mapper #${app.id}] ${sanitizeLogMessage(msg)}"
}

void errorLog(String msg) {
    log.error "[Hub Network Mapper #${app.id}] ${sanitizeLogMessage(msg)}"
}

void logsOff() {
    app.updateSetting("enableDebug", [value: "false", type: "bool"])
    infoLog("Debug logging automatically disabled after 30 minutes.")
}

String nordicSortKey(def raw) {
    String s = (raw ?: "").toString().toLowerCase()
    if (s.indexOf((int) 0x00E6) < 0 && s.indexOf((int) 0x00F8) < 0 && s.indexOf((int) 0x00E5) < 0) return s
    return s.replace("\u00E6", "\uE001").replace("\u00F8", "\uE002").replace("\u00E5", "\uE003")
}

Boolean isTokenMatch(String expectedToken, String providedToken) {
    if (!expectedToken || !providedToken) return false
    byte[] a = expectedToken.getBytes("UTF-8")
    byte[] b = providedToken.getBytes("UTF-8")
    if (a.length != b.length) return false
    int diff = 0
    for (int i = 0; i < a.length; i++) {
        diff |= (a[i] ^ b[i])
    }
    return (diff == 0)
}

Boolean isConstantTimeTokenValid(String providedToken) {
    return isTokenMatch(state?.accessToken as String, providedToken)
}

Boolean isEditorKeyValid(String providedKey) {
    return isTokenMatch(state?.editorKey as String, providedKey)
}

Boolean ensureAccessToken() {
    if (state.accessToken) return true
    try {
        createAccessToken()
        if (state.accessToken) debugLog("Generated initial OAuth access token.")
        return (state.accessToken != null)
    } catch (Exception e) {
        warnLog("OAuth is not enabled in Apps Code for Hub Network Mapper (${sanitizeLogMessage(e.message)})")
        return false
    }
}

void ensureInitialInstallDefaults() {
    if (!state.editorKey) {
        state.editorKey = UUID.randomUUID().toString().replace("-", "")
    }
    if (settings?.weakLqiThreshold == null) {
        app.updateSetting("weakLqiThreshold", [value: DEFAULT_WEAK_LQI_THRESHOLD, type: "number"])
    }
    if (settings?.criticalLqiThreshold == null) {
        app.updateSetting("criticalLqiThreshold", [value: DEFAULT_CRITICAL_LQI_THRESHOLD, type: "number"])
    }
    if (settings?.weakRssiThreshold == null) {
        app.updateSetting("weakRssiThreshold", [value: DEFAULT_WEAK_RSSI_THRESHOLD, type: "number"])
    }
    if (settings?.asymmetricCostDelta == null) {
        app.updateSetting("asymmetricCostDelta", [value: DEFAULT_ASYMMETRIC_COST_DELTA, type: "number"])
    }
    if (settings?.staleHours == null) {
        app.updateSetting("staleHours", [value: DEFAULT_STALE_HOURS, type: "number"])
    }
    if (settings?.defaultMapLayout == null) {
        app.updateSetting("defaultMapLayout", [value: "radial", type: "enum"])
    }
    if (settings?.uiRefreshMode == null || !(settings.uiRefreshMode.toString().toLowerCase() in ["auto", "manual"])) {
        app.updateSetting("uiRefreshMode", [value: "auto", type: "enum"])
    }
    if (settings?.enableBackgroundCollector == null) {
        app.updateSetting("enableBackgroundCollector", [value: "true", type: "bool"])
    }
    if (settings?.backgroundCollectorInterval == null || !(settings.backgroundCollectorInterval.toString() in ["1", "2", "5", "10", "15", "30"])) {
        if (settings?.backgroundCollectorInterval?.toString() == "0") {
            app.updateSetting("enableBackgroundCollector", [value: "false", type: "bool"])
        }
        app.updateSetting("backgroundCollectorInterval", [value: "5", type: "enum"])
    }
    if (settings?.enableEventRouteHarvest == null) {
        app.updateSetting("enableEventRouteHarvest", [value: "true", type: "bool"])
    }
    if (settings?.collectorWarmupOnBoot == null) {
        app.updateSetting("collectorWarmupOnBoot", [value: "true", type: "bool"])
    }
    if (settings?.learnedRouteRetentionDays == null || !(settings.learnedRouteRetentionDays.toString() in ["1", "3", "7", "14", "30"])) {
        app.updateSetting("learnedRouteRetentionDays", [value: "7", type: "enum"])
    }
    if (settings?.autoHideDisabledRadios == null) {
        app.updateSetting("autoHideDisabledRadios", [value: "true", type: "bool"])
    }
    if (settings?.includeVirtualDevices == null) {
        app.updateSetting("includeVirtualDevices", [value: "true", type: "bool"])
    }
    if (settings?.showRepairRecommendations == null) {
        app.updateSetting("showRepairRecommendations", [value: "true", type: "bool"])
    }
    if (settings?.excludeDisabledDevices == null) {
        app.updateSetting("excludeDisabledDevices", [value: "true", type: "bool"])
    }
    if (settings?.enableInfo == null) {
        app.updateSetting("enableInfo", [value: "true", type: "bool"])
    }
}

void clearLegacySnapshotSchedules() {
    unschedule("scheduledTopologySnapshotHandler")
    unschedule("dailyHistoryMaintenanceHandler")
    unschedule("flushNetworkHistoryDelayedHandler")
    state.legacyHistoryUnscheduled = true
}

void invalidateSnapshotMemoCache() {
    SNAPSHOT_MEMO_CACHE.remove("app_${app?.id ?: '0'}")
    if (SNAPSHOT_MEMO_CACHE.size() > MAX_SNAPSHOT_MEMO_ENTRIES) {
        SNAPSHOT_MEMO_CACHE.clear()
    }
}

void configureBackgroundCollectorSchedule() {
    unschedule("scheduledBackgroundCollectorHandler")
    unschedule("runLightweightRouteTableHarvestAsync")
    Boolean enabled = isBackgroundCollectorEnabled()
    int mins = getBackgroundCollectorIntervalMinutes()
    if (enabled && mins > 0) {
        int secOffset = Math.max(3, Math.min(53, ((app?.id instanceof Number ? ((Number) app.id).intValue() : 17) * 7) % 53))
        if (mins == 1) {
            runEvery1Minute("scheduledBackgroundCollectorHandler")
        } else if (mins == 2) {
            schedule("${secOffset} 0/2 * * * ?", "scheduledBackgroundCollectorHandler")
        } else if (mins == 5) {
            runEvery5Minutes("scheduledBackgroundCollectorHandler")
        } else if (mins == 10) {
            runEvery10Minutes("scheduledBackgroundCollectorHandler")
        } else if (mins == 15) {
            runEvery15Minutes("scheduledBackgroundCollectorHandler")
        } else if (mins == 30) {
            runEvery30Minutes("scheduledBackgroundCollectorHandler")
        }
    }
    configurePassiveCollectorSubscriptions()
    state.activeCollectorSig = "${enabled}:${mins}:${isEventRouteHarvestEnabled()}:${isCollectorWarmupOnBootEnabled()}"
}

void configurePassiveCollectorSubscriptions() {
    try { unsubscribe() } catch (Exception e) { debugLog("Passive collector unsubscribe note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    if (isBackgroundCollectorEnabled() && isCollectorWarmupOnBootEnabled()) {
        subscribe(location, "systemStart", "handleHubSystemStart")
    }
    if (isBackgroundCollectorEnabled() && isEventRouteHarvestEnabled()) {
        List<Object> zbDevs = getZigbeePoolDevicesForPassiveHarvest()
        if (!zbDevs.isEmpty()) {
            for (String attr : ["motion", "contact", "pushed", "held", "water", "temperature", "illuminance", "humidity", "switch"]) {
                try {
                    subscribe(zbDevs, attr, "handlePassiveRouteActivityEvent")
                } catch (Exception e) {
                    debugLog("Passive collector subscribe('${attr}') skipped: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
                }
            }
        }
    }
}

void ensureBackgroundCollectorScheduled() {
    String wantSig = "${isBackgroundCollectorEnabled()}:${getBackgroundCollectorIntervalMinutes()}:${isEventRouteHarvestEnabled()}:${isCollectorWarmupOnBootEnabled()}"
    if ((state?.activeCollectorSig ?: "").toString() != wantSig) {
        configureBackgroundCollectorSchedule()
    }
}

void handleHubSystemStart(def evt) {
    if (!isBackgroundCollectorEnabled() || !isCollectorWarmupOnBootEnabled()) return
    debugLog("Hub systemStart detected; scheduling background topology warm-up in 25s.")
    runIn(25, "scheduledBackgroundCollectorHandler", [overwrite: true])
}

void handlePassiveRouteActivityEvent(def evt) {
    if (!isBackgroundCollectorEnabled() || !isEventRouteHarvestEnabled()) return
    String devId = evt?.deviceId?.toString()?.trim()
    if (!devId) return
    long nowMs = now()
    Map lastEv = getCachedLoopbackEntry("lastEventHarvestTrigger")
    long prevTs = (lastEv?.time instanceof Number) ? ((Number) lastEv.time).longValue() : 0L
    if ((nowMs - prevTs) < 25000L) return

    def skipSetObj = getCachedLoopbackEntry("directOrFreshRouteIds")?.data
    if (skipSetObj instanceof Collection && ((Collection) skipSetObj).contains(devId)) return

    putCachedLoopbackEntry("lastEventHarvestTrigger", [deviceId: devId], nowMs)
    runIn(2, "runLightweightRouteTableHarvestAsync", [overwrite: true])
}

void runLightweightRouteTableHarvestAsync() {
    if (!isBackgroundCollectorEnabled() || !isEventRouteHarvestEnabled()) return
    refreshZigbeeRouteTableOnlyAsync()
}

void scheduledBackgroundCollectorHandler() {
    if (!isBackgroundCollectorEnabled()) return
    Map inFlight = getCachedLoopbackEntry("refreshInFlight")
    long inFlightTs = (inFlight?.time instanceof Number) ? ((Number) inFlight.time).longValue() : 0L
    if ((now() - inFlightTs) > 12000L) {
        refreshLoopbackDiagnosticsAsync([background: true])
    }
}

void installed() {
    infoLog("Installed v${APP_VERSION}")
    ensureAccessToken()
    ensureInitialInstallDefaults()
    initialize()
}

void updated() {
    infoLog("Updated configuration (v${APP_VERSION})")
    invalidateSnapshotMemoCache()
    ensureAccessToken()
    initialize()
}

void initialize() {
    ensureInitialInstallDefaults()
    clearLegacySnapshotSchedules()
    configureBackgroundCollectorSchedule()
    unschedule("logsOff")
    if (isDebugEnabled()) {
        runIn(1800, "logsOff")
    }
    pruneStaleStaticCaches()
    scheduleStaticPrewarm(1)
    runInMillis(150, "refreshLoopbackDiagnosticsAsync", [overwrite: true])
}

void uninstalled() {
    try { unschedule() } catch (Exception e) { debugLog("Uninstall unschedule note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { unsubscribe() } catch (Exception e) { debugLog("Uninstall unsubscribe note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { removeAllInUseGlobalVar() } catch (Exception e) { debugLog("Uninstall globalVar note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try {
        getChildApps()?.each { def ca ->
            try { deleteChildApp(ca.id) } catch (Exception ce) { warnLog("Uninstall child app #${ca?.id} cleanup note: ${sanitizeLogMessage(ce.message ?: ce.class.simpleName)}") }
        }
    } catch (Exception e) { debugLog("Uninstall childApps enumeration note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try {
        getChildDevices()?.each { def cd ->
            try { deleteChildDevice(cd.deviceNetworkId) } catch (Exception de) {
                warnLog("Uninstall child device ${formatDeviceLogRef(cd, cd?.id ?: cd?.deviceNetworkId, 'Child device')} cleanup note: ${sanitizeLogMessage(de.message ?: de.class.simpleName)}")
            }
        }
    } catch (Exception e) { debugLog("Uninstall childDevices enumeration note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    STATIC_ASSET_CACHE.clear()
    String appPrefix = "app_${app?.id ?: '0'}:"
    LOOPBACK_TTL_CACHE.keySet().findAll { String k -> k.startsWith(appPrefix) || !k.contains(":") }.toList().each { String k ->
        LOOPBACK_TTL_CACHE.remove(k)
    }
    SNAPSHOT_MEMO_CACHE.remove("app_${app?.id ?: '0'}")
    try { state.clear() } catch (Exception e) { debugLog("Uninstall state.clear note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    infoLog("Uninstalled Hub Network Mapper and cleaned up all schedules, subscriptions, static caches, and state.")
}

void pruneStaleStaticCaches() {
    String prefix = "${STATIC_BUNDLE_VERSION}:"
    List<String> staleKeys = STATIC_ASSET_CACHE.keySet().findAll { String k -> !k.startsWith(prefix) }.toList()
    staleKeys.each { String k -> STATIC_ASSET_CACHE.remove(k) }
    if (STATIC_ASSET_CACHE.size() > MAX_STATIC_CACHE_ENTRIES) {
        STATIC_ASSET_CACHE.clear()
    }
    if (LOOPBACK_TTL_CACHE.size() > MAX_LOOPBACK_CACHE_ENTRIES) {
        LOOPBACK_TTL_CACHE.clear()
    }
    if (SNAPSHOT_MEMO_CACHE.size() > MAX_SNAPSHOT_MEMO_ENTRIES) {
        SNAPSHOT_MEMO_CACHE.clear()
    }
}

void appButtonHandler(String btn) {
    if (btn == "regenerateTokenBtn") {
        try {
            createAccessToken()
            state.editorKey = UUID.randomUUID().toString().replace("-", "")
            infoLog("OAuth access token and write editor key regenerated.")
        } catch (Exception e) {
            errorLog("Failed to regenerate OAuth token: ${sanitizeLogMessage(e.message)}")
        }
    }
}

// ============================================================================
// IMMUTABLE STATIC ASSET BUNDLING & HTML/JSON ESCAPING
// ============================================================================

String stripLibraryMarkers(String s) {
    return s ? LIB_MARKER_PATTERN.matcher(s).replaceAll("") : ""
}

String compactStaticAsset(String raw) {
    if (!raw) return ""
    String clean = stripLibraryMarkers(raw)
    clean = LINE_EDGE_WS_PATTERN.matcher(clean).replaceAll("")
    clean = BLANK_LINES_PATTERN.matcher(clean).replaceAll("\n")
    return clean.trim()
}

String getCachedStaticString(String cacheKey, Closure<String> generator) {
    String fullKey = "${STATIC_BUNDLE_VERSION}:${cacheKey}"
    String hit = STATIC_ASSET_CACHE.get(fullKey)
    if (hit != null) return hit
    String built = compactStaticAsset(generator.call())
    if (STATIC_ASSET_CACHE.size() > MAX_STATIC_CACHE_ENTRIES) pruneStaleStaticCaches()
    STATIC_ASSET_CACHE.put(fullKey, built)
    return built
}

void scheduleStaticPrewarm(int delaySec = 1) {
    runIn(delaySec, "prewarmStaticCaches", [overwrite: true])
}

Boolean isStaticCacheWarm() {
    String p = "${STATIC_BUNDLE_VERSION}:"
    return STATIC_ASSET_CACHE.containsKey("${p}sharedCssBlock") &&
           STATIC_ASSET_CACHE.containsKey("${p}parentDashboardBundleJs") &&
           STATIC_ASSET_CACHE.containsKey("${p}fullscreenEmbedBundleJs") &&
           STATIC_ASSET_CACHE.containsKey("${p}configPageCssBlock") &&
           STATIC_ASSET_CACHE.containsKey("${p}configPageBundleJs")
}

void ensureStaticPrewarmScheduled(int delaySec = 1) {
    if (!isStaticCacheWarm()) {
        scheduleStaticPrewarm(delaySec)
    }
}

void prewarmStaticCaches() {
    pruneStaleStaticCaches()
    getSharedCssBlock()
    getParentDashboardBundleJs()
    getFullscreenEmbedBundleJs()
    getConfigPageCssBlock()
    getConfigPageBundleJs()
}

String escapeHtml(String s) {
    if (s == null) return ""
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace('"', "&quot;").replace("'", "&#39;")
}

String safeInlineJson(def obj) {
    String raw = JsonOutput.toJson(obj)
    return raw.replace("</", "<\\/").replace("<!--", "<\\!--").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
}

String getStaticAssetApiUrl(String key) {
    if (!state.accessToken) return null
    String tokEnc = URLEncoder.encode(state.accessToken.toString(), "UTF-8")
    return "/apps/api/${app.id}/api/asset?k=${URLEncoder.encode(key, 'UTF-8')}&v=${STATIC_BUNDLE_VERSION}&access_token=${tokEnc}"
}

// ============================================================================
// OAUTH API HANDLERS (CONSTANT-TIME AUTH + WRITE EDITOR_KEY SEPARATION)
// ============================================================================

private String extractProvidedOAuthToken() {
    String authHdr = null
    try {
        Map hdrs = request?.headers
        if (hdrs) {
            def found = hdrs.find { k, v -> k?.toString()?.equalsIgnoreCase("Authorization") }?.value
            authHdr = (found instanceof List) ? (found ? found[0]?.toString() : null) : found?.toString()
        }
    } catch (Exception e) {
        debugLog("Auth header parse fallback: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
    if (authHdr && authHdr.regionMatches(true, 0, "Bearer ", 0, 7)) {
        String bearer = authHdr.substring(7).trim()
        if (bearer) return bearer
    }
    return (params?.access_token ?: "").toString().trim()
}

private Map parseJsonBody() {
    try {
        String raw = request?.body?.toString()
        if (raw != null) {
            if (raw.length() > MAX_INGEST_BODY_CHARS) {
                warnLog("Rejected oversized JSON request body (${raw.length()} chars > ${MAX_INGEST_BODY_CHARS})")
                return [_oversized: true]
            }
            if (raw.startsWith("\uFEFF")) raw = raw.substring(1)
            if (!raw.trim()) return [:]
            def parsed = new JsonSlurper().parseText(raw)
            if (parsed instanceof Map) return (Map) parsed
        } else if (request?.JSON instanceof Map) {
            return (Map) request.JSON
        }
    } catch (Exception e) {
        warnLog("Invalid JSON request body (${sanitizeLogMessage(e.message)})")
    }
    return [:]
}

private def rejectUnauthorized(String endpointName) {
    warnLog("Rejected unauthorized request to ${endpointName}")
    return render(
        status: 401,
        contentType: "application/json; charset=utf-8",
        headers: ["Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"],
        data: JsonOutput.toJson([ok: false, error: "Unauthorized"])
    )
}

private def rejectForbiddenEditor(String endpointName) {
    warnLog("Rejected write request with missing or invalid editor_key on ${endpointName}")
    return render(
        status: 403,
        contentType: "application/json; charset=utf-8",
        headers: ["Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"],
        data: JsonOutput.toJson([ok: false, error: "Forbidden: invalid editor_key"])
    )
}

private Boolean checkWriteEditorKey(Map body = null) {
    String hdrKey = ""
    try {
        def foundHdr = request?.headers?.find { k, v -> k?.toString()?.equalsIgnoreCase("X-Editor-Key") }?.value
        hdrKey = ((foundHdr instanceof List) ? (foundHdr ? foundHdr[0]?.toString() : "") : (foundHdr?.toString() ?: "")).trim()
    } catch (Exception e) {
        debugLog("Editor key header parse fallback: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
    String key = (body?.editor_key ?: hdrKey ?: "").toString().trim()
    return isEditorKeyValid(key)
}

private def jsonResponse(Map payload, int statusCode = 200) {
    return render(
        status: statusCode,
        contentType: "application/json; charset=utf-8",
        headers: [
            "Cache-Control"         : "no-store, no-cache, must-revalidate",
            "X-Content-Type-Options": "nosniff"
        ],
        data: JsonOutput.toJson(payload)
    )
}

def handleApiStaticAsset() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/asset")
    String key = (params?.k ?: "").toString().trim()
    String content = null
    String cType = "text/plain; charset=utf-8"
    if (key == "parent_css") {
        cType = "text/css; charset=utf-8"
        content = getSharedCssBlock()
    } else if (key == "parent_js") {
        cType = "application/javascript; charset=utf-8"
        content = getParentDashboardBundleJs()
    } else if (key == "embed_js") {
        cType = "application/javascript; charset=utf-8"
        content = getFullscreenEmbedBundleJs()
    } else if (key == "config_css") {
        cType = "text/css; charset=utf-8"
        content = getConfigPageCssBlock()
    } else if (key == "config_js") {
        cType = "application/javascript; charset=utf-8"
        content = getConfigPageBundleJs()
    } else {
        return render(status: 404, contentType: "text/plain; charset=utf-8", data: "Unknown asset key")
    }
    return render(status: 200, contentType: cType, headers: ["Cache-Control": "private, max-age=31536000, immutable"], data: content ?: "")
}

def handleApiBootstrap() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/bootstrap")
    ensureInitialInstallDefaults()
    ensureBackgroundCollectorScheduled()
    ensureLoopbackFreshnessScheduled()
    Map snap = buildNetworkBootstrapPayload()
    String knownRev = (params?.knownRev ?: "").toString().trim()
    if (knownRev && snap?.rev && knownRev == snap.rev.toString()) {
        return jsonResponse([
            ok                 : true,
            unchanged          : true,
            rev                : snap.rev,
            lastRefreshMs      : snap.lastRefreshMs,
            lastRefreshRel     : snap.lastRefreshRel,
            cacheFresh         : snap.cacheFresh,
            loopbackAuthBlocked: snap.loopbackAuthBlocked
        ])
    }
    return jsonResponse(snap)
}

def handleApiStatus() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/status")
    ensureInitialInstallDefaults()
    ensureBackgroundCollectorScheduled()
    ensureLoopbackFreshnessScheduled()
    Map snap = buildNetworkBootstrapPayload()
    String knownRev = (params?.knownRev ?: params?.rev ?: "").toString().trim()
    if (knownRev && snap?.rev && knownRev == snap.rev.toString()) {
        return jsonResponse([
            ok                 : true,
            unchanged          : true,
            rev                : snap.rev,
            lastRefreshMs      : snap.lastRefreshMs,
            lastRefreshRel     : snap.lastRefreshRel,
            cacheFresh         : snap.cacheFresh,
            loopbackAuthBlocked: snap.loopbackAuthBlocked
        ])
    }
    return jsonResponse([
        ok                 : true,
        unchanged          : false,
        rev                : snap?.rev ?: "",
        lastRefreshMs      : snap?.lastRefreshMs,
        lastRefreshRel     : snap?.lastRefreshRel ?: "Never",
        cacheFresh         : (snap?.cacheFresh == true),
        loopbackAuthBlocked: (snap?.loopbackAuthBlocked == true)
    ])
}

def handleApiTriggerRefresh() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/refresh")
    Map body = parseJsonBody()
    if (body?._oversized == true) return jsonResponse([ok: false, error: "Payload too large"], 413)
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/refresh")
    long nowMs = now()
    Map lastManual = getCachedLoopbackEntry("lastManualRefreshTrigger")
    long prevManualMs = (lastManual?.time instanceof Number) ? ((Number) lastManual.time).longValue() : 0L
    if ((nowMs - prevManualMs) < 2500L) {
        return jsonResponse([ok: true, queued: false, coalesced: true, epochMs: nowMs])
    }
    putCachedLoopbackEntry("lastManualRefreshTrigger", [triggered: true], nowMs)
    runInMillis(40, "refreshLoopbackDiagnosticsAsync", [overwrite: true])
    return jsonResponse([ok: true, queued: true, epochMs: nowMs])
}

def handleApiClearLearnedRoutes() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/collector/clear-routes")
    Map body = parseJsonBody()
    if (body?._oversized == true) return jsonResponse([ok: false, error: "Payload too large"], 413)
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/collector/clear-routes")
    int prevCnt = (state?.learnedRoutes instanceof Map) ? ((Map) state.learnedRoutes).size() : 0
    state.learnedRoutes = [:]
    LOOPBACK_TTL_CACHE.remove(loopbackCacheKey("directOrFreshRouteIds"))
    invalidateSnapshotMemoCache()
    evaluateNetworkTopology()
    infoLog("Cleared ${prevCnt} passively learned multi-hop route(s) on user request.")
    return jsonResponse([ok: true, clearedCount: prevCnt, learnedRoutesCount: 0, epochMs: now()])
}

def handleApiIngestBrowserSnapshot() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/snapshot/ingest")
    Map body = parseJsonBody()
    if (body?._oversized == true) return jsonResponse([ok: false, error: "Payload too large"], 413)
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/snapshot/ingest")
    Map res = ingestBrowserDiagnosticsPayload(body)
    return jsonResponse(res, (res.ok == false) ? 400 : 200)
}

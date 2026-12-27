library(
    name: "HubNetworkMapperScanner",
    namespace: "rcHubNetworkMapper",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Non-blocking asynchttpGet loopback diagnostics scanner and Zigbee/Z-Wave/Matter/Thread/LAN/Hub-Mesh live topology graph builder for Hub Network Mapper."
)

// ============================================================================
// SETTINGS & THRESHOLD ACCESSORS
// ============================================================================

Integer parseIntOrNull(def raw) {
    if (raw == null) return null
    if (raw instanceof Number) return ((Number) raw).intValue()
    String s = raw.toString().trim()
    if (!s) return null
    try {
        return new BigDecimal(s).intValue()
    } catch (Exception ignored) {
        return null
    }
}

Long parseLongOrNull(def raw) {
    if (raw == null) return null
    if (raw instanceof Number) return ((Number) raw).longValue()
    String s = raw.toString().trim()
    if (!s) return null
    try {
        return new BigDecimal(s).longValue()
    } catch (Exception ignored) {
        return null
    }
}

int getWeakLqiThreshold() {
    Integer v = parseIntOrNull(settings?.weakLqiThreshold)
    return (v != null) ? Math.max(20, Math.min(240, v)) : DEFAULT_WEAK_LQI_THRESHOLD
}

int getCriticalLqiThreshold() {
    int weak = getWeakLqiThreshold()
    Integer v = parseIntOrNull(settings?.criticalLqiThreshold)
    int raw = (v != null) ? v : DEFAULT_CRITICAL_LQI_THRESHOLD
    return Math.max(5, Math.min(weak - 5, raw))
}

int getWeakRssiThreshold() {
    Integer v = parseIntOrNull(settings?.weakRssiThreshold)
    return (v != null) ? Math.max(-110, Math.min(-45, v)) : DEFAULT_WEAK_RSSI_THRESHOLD
}

int getAsymmetricCostDelta() {
    Integer v = parseIntOrNull(settings?.asymmetricCostDelta)
    return (v != null) ? Math.max(1, Math.min(6, v)) : DEFAULT_ASYMMETRIC_COST_DELTA
}

int getStaleThresholdHours() {
    Integer v = parseIntOrNull(settings?.staleHours)
    return (v != null) ? Math.max(1, Math.min(720, v)) : DEFAULT_STALE_HOURS
}

String getDefaultMapLayout() {
    String v = (settings?.defaultMapLayout ?: "radial").toString().trim().toLowerCase()
    return (v in ["radial", "tree", "rooms"]) ? v : "radial"
}

String getUiRefreshMode() {
    String v = (settings?.uiRefreshMode ?: "auto").toString().trim().toLowerCase()
    return (v == "manual") ? "manual" : "auto"
}

Boolean isBackgroundCollectorEnabled() {
    if (settings?.enableBackgroundCollector != null) return (settings.enableBackgroundCollector != false)
    return (settings?.backgroundCollectorInterval?.toString() != "0")
}

int getBackgroundCollectorIntervalMinutes() {
    String raw = (settings?.backgroundCollectorInterval != null) ? settings.backgroundCollectorInterval.toString().trim() : "5"
    if (raw in ["1", "2", "5", "10", "15", "30"]) return raw.toInteger()
    return 5
}

Boolean isEventRouteHarvestEnabled() {
    return (settings?.enableEventRouteHarvest != false)
}

Boolean isCollectorWarmupOnBootEnabled() {
    return (settings?.collectorWarmupOnBoot != false)
}

int getLearnedRouteRetentionDays() {
    String raw = (settings?.learnedRouteRetentionDays != null) ? settings.learnedRouteRetentionDays.toString().trim() : "7"
    if (raw in ["1", "3", "7", "14", "30"]) return raw.toInteger()
    return 7
}

int getLearnedRoutesCount() {
    return (state?.learnedRoutes instanceof Map) ? ((Map) state.learnedRoutes).size() : 0
}

Boolean isSafePeerHubHost(String hostOnly, Integer portNum = null) {
    if (!hostOnly) return false
    String h = hostOnly.trim().toLowerCase()
    if (!h || h.contains("@") || h.contains("/") || h.contains("\\")) return false
    if (portNum != null && (portNum < 1 || portNum > 65535)) return false
    if (h in ["localhost", "127.0.0.1", "0.0.0.0", "::1", "[::1]", "metadata.google.internal"]) return false
    if (h.startsWith("127.") || h.startsWith("0.") || h.startsWith("169.254.") || h.startsWith("fe80:") || h.startsWith("ff0")) return false
    Matcher ipv4 = (h =~ /^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/)
    if (ipv4.matches()) {
        int o1 = ipv4.group(1).toInteger()
        int o2 = ipv4.group(2).toInteger()
        int o3 = ipv4.group(3).toInteger()
        int o4 = ipv4.group(4).toInteger()
        if (o1 > 255 || o2 > 255 || o3 > 255 || o4 > 255) return false
        if (o1 == 127 || o1 == 0 || o1 >= 224) return false
        if (o1 == 169 && o2 == 254) return false
    }
    return true
}

Boolean isAutoHideDisabledRadiosEnabled() {
    return (settings?.autoHideDisabledRadios != false)
}

Boolean isIncludeVirtualDevicesEnabled() {
    return (settings?.includeVirtualDevices != false)
}

Boolean isShowRepairRecommendationsEnabled() {
    return (settings?.showRepairRecommendations != false)
}

Boolean isExcludeDisabledDevicesEnabled() {
    return (settings?.excludeDisabledDevices != false)
}

List<Map> getConfiguredPeerHubTargets() {
    String raw = (settings?.peerHubUrls ?: "").toString().trim()
    if (!raw) return []
    String selfIp = ""
    try { selfIp = (location?.hub?.localIP ?: "").toString().trim().toLowerCase() } catch (Exception ignored) {}
    String selfAppId = (app?.id ?: "").toString().trim()

    List<Map> out = new ArrayList<Map>()
    Set<String> seenOriginsAndApps = new LinkedHashSet<String>()
    String[] parts = raw.split(/[\r\n,;]+/)
    int idx = 2
    for (String p : parts) {
        if (out.size() >= MAX_PEER_HUBS) break
        String line = (p ?: "").trim()
        if (!line) continue
        if (line.contains("@")) continue
        Matcher m = (line =~ /(?i)^(https?:\/\/([A-Za-z0-9._-]+)(?::(\d{1,5}))?)\/apps\/api\/(\d+)\/([A-Za-z0-9_\/-]+)(?:\?(.*))?$/)
        if (!m.matches()) continue
        String origin = m.group(1)
        String hostOnly = m.group(2).toLowerCase()
        Integer portNum = m.group(3) ? parseIntOrNull(m.group(3)) : null
        String hostPort = portNum != null ? "${hostOnly}:${portNum}" : hostOnly
        String remoteAppId = m.group(4)
        String queryStr = (m.group(6) ?: "").trim()

        if (!isSafePeerHubHost(hostOnly, portNum)) continue
        if (selfIp && hostOnly == selfIp && remoteAppId == selfAppId) continue

        String dedupKey = "${origin.toLowerCase()}|${remoteAppId}"
        if (seenOriginsAndApps.contains(dedupKey)) continue

        String token = ""
        if (queryStr) {
            for (String qp : queryStr.split("&")) {
                int eq = qp.indexOf("=")
                if (eq > 0) {
                    String qk = qp.substring(0, eq).trim()
                    if (qk.equalsIgnoreCase("access_token")) {
                        try {
                            token = URLDecoder.decode(qp.substring(eq + 1).trim(), "UTF-8")
                        } catch (Exception ignored) {
                            token = qp.substring(eq + 1).trim()
                        }
                        break
                    }
                }
            }
        }
        if (!token) continue
        seenOriginsAndApps.add(dedupKey)
        String peerKey = "h${idx}"
        idx++
        out.add([
            key         : peerKey,
            hubId       : "hub_${peerKey}",
            origin      : origin,
            host        : hostPort,
            remoteAppId : remoteAppId,
            bootstrapUri: "${origin}/apps/api/${remoteAppId}/api/bootstrap",
            token       : token
        ])
    }
    return out
}

Boolean isDevicePoolConfigured() {
    return (settings?.devicePoolConfiguredFlag == true) && (settings?.allHubDevices != null)
}

Set<String> getExcludedDeviceIdSet() {
    Set<String> out = new LinkedHashSet<String>()
    def raw = settings?.excludedHubDevices
    if (raw instanceof Collection) {
        raw.each { def d ->
            String id = (d?.hasProperty("id") ? d.id : d)?.toString()?.trim()
            if (id) out.add(id)
        }
    } else if (raw != null) {
        String id = (raw?.hasProperty("id") ? raw.id : raw)?.toString()?.trim()
        if (id) out.add(id)
    }
    return out
}

List<Object> getAllPoolDevicesSorted() {
    Map<String, Object> byId = new LinkedHashMap<String, Object>()
    def list = settings?.allHubDevices
    if (list instanceof Collection) {
        for (def d : list) {
            String id = d?.id?.toString()?.trim()
            if (id && !byId.containsKey(id)) byId.put(id, d)
        }
    } else if (list != null) {
        String id = list?.id?.toString()?.trim()
        if (id) byId.put(id, list)
    }
    List<Object> out = new ArrayList<Object>(byId.values())
    out.sort { a, b ->
        String na = nordicSortKey(a?.displayName ?: a?.label ?: a?.name ?: "")
        String nb = nordicSortKey(b?.displayName ?: b?.label ?: b?.name ?: "")
        int cmp = na <=> nb
        return (cmp != 0) ? cmp : ((a?.id?.toString() ?: "") <=> (b?.id?.toString() ?: ""))
    }
    return out
}

List<Object> getZigbeePoolDevicesForPassiveHarvest() {
    Set<String> manualExcl = getExcludedDeviceIdSet()
    Boolean excludeDis = isExcludeDisabledDevicesEnabled()
    Set<String> knownZbIds = new HashSet<String>()
    Map zbDet = (getCachedLoopbackEntry("zigbeeDetails")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("zigbeeDetails").data : [:]
    if (zbDet.devices instanceof Collection) {
        for (def zd : zbDet.devices) {
            if (zd instanceof Map && zd.id != null) knownZbIds.add(zd.id.toString().trim())
        }
    }
    Map devWrap = (getCachedLoopbackEntry("devicesList")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("devicesList").data : [:]
    if (devWrap.devices instanceof Collection) {
        for (def sd : devWrap.devices) {
            if (sd instanceof Map && sd.id != null && (sd.controllerType ?: "").toString().equalsIgnoreCase("ZGB")) {
                knownZbIds.add(sd.id.toString().trim())
            }
        }
    }
    List<Object> out = []
    for (def w : getAllPoolDevicesSorted()) {
        String id = w?.id?.toString()?.trim()
        if (!id || manualExcl.contains(id)) continue
        try {
            if (excludeDis && w.hasProperty("disabled") && w.disabled == true) continue
        } catch (Exception ignored) {}
        boolean isZb = knownZbIds.contains(id)
        if (!isZb) {
            try {
                String zId = (w.hasProperty("zigbeeId") ? w.zigbeeId : "")?.toString()?.trim()
                if (zId && zId.length() >= 8) isZb = true
            } catch (Exception ignored) {}
        }
        if (isZb) out.add(w)
    }
    return out
}

void refreshZigbeeRouteTableOnlyAsync() {
    try {
        Map reqParams = [
            uri            : "http://127.0.0.1:8080/hub/zigbee/getChildAndRouteInfoJson",
            timeout        : 8,
            textParser     : true,
            ignoreSSLIssues: true
        ]
        asynchttpGet("handleLightweightRouteHarvestCallback", reqParams, [ts: now()])
    } catch (Exception e) {
        debugLog("Lightweight passive route harvest skipped: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
}

void handleLightweightRouteHarvestCallback(def response, Map data) {
    Integer st = response?.status as Integer
    if (st != 200 || response?.data == null) {
        if (st != null && !(st in [204, 404])) debugLog("Lightweight passive route harvest returned HTTP ${st}")
        return
    }
    try {
        String txt = response.data.toString().trim()
        if (txt.startsWith("\uFEFF")) txt = txt.substring(1)
        if (isLoopbackLoginOrHtml(txt) || !txt.startsWith("{")) return
        def parsed = new JsonSlurper().parseText(txt)
        if (parsed instanceof Map) {
            long ts = now()
            putCachedLoopbackEntry("zigbeeTableJson", parsed, ts)
            putCachedLoopbackEntry("lastRefreshMeta", [completedMs: ts, eventHarvest: true], ts)
            invalidateSnapshotMemoCache()
            evaluateNetworkTopology()
        }
    } catch (Exception e) {
        debugLog("Lightweight route harvest parse fallback: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
}

// ============================================================================
// NON-BLOCKING ASYNC LOOPBACK DIAGNOSTICS CACHE
// ============================================================================

String loopbackCacheKey(String name) {
    return "app_${app?.id ?: '0'}:${name}"
}

Map getCachedLoopbackEntry(String name) {
    return LOOPBACK_TTL_CACHE.get(loopbackCacheKey(name))
}

void putCachedLoopbackEntry(String name, def parsedData, long tsMs = now()) {
    if (LOOPBACK_TTL_CACHE.size() > MAX_LOOPBACK_CACHE_ENTRIES) {
        pruneStaleStaticCaches()
    }
    LOOPBACK_TTL_CACHE.put(loopbackCacheKey(name), [time: tsMs, data: parsedData])
}

Boolean isLoopbackCacheFresh(long maxAgeMs = LOOPBACK_CACHE_TTL_MS) {
    Map entry = getCachedLoopbackEntry("lastRefreshMeta")
    if (entry == null) return false
    long ts = (entry.time instanceof Number) ? ((Number) entry.time).longValue() : 0L
    return (ts > 0L) && ((now() - ts) <= maxAgeMs)
}

void ensureLoopbackFreshnessScheduled() {
    if (state?.legacyHistoryUnscheduled != true) {
        clearLegacySnapshotSchedules()
    }
    if (!isLoopbackCacheFresh(LOOPBACK_CACHE_TTL_MS)) {
        Map inFlight = getCachedLoopbackEntry("refreshInFlight")
        long inFlightTs = (inFlight?.time instanceof Number) ? ((Number) inFlight.time).longValue() : 0L
        if ((now() - inFlightTs) > 12000L) {
            runInMillis(60, "refreshLoopbackDiagnosticsAsync", [overwrite: true])
        }
    }
}

Boolean isLoopbackLoginOrHtml(String body) {
    if (!body) return false
    String head = body.take(320).toLowerCase()
    return head.contains("<!doctype html") || head.contains("<html") || head.contains("action=\"/login\"") || head.contains("action='/login'")
}

void noteLoopbackAuthBlocked(String ep, def statusCode) {
    long nowMs = now()
    putCachedLoopbackEntry("loopbackAuthBlocked", [blocked: true, endpoint: ep, status: (statusCode ?: 200)], nowMs)
    Map lastWarn = getCachedLoopbackEntry("lastAuthWarn")
    long prevTs = (lastWarn?.time instanceof Number) ? ((Number) lastWarn.time).longValue() : 0L
    if ((nowMs - prevTs) >= 3600000L) {
        putCachedLoopbackEntry("lastAuthWarn", [warned: true], nowMs)
        warnLog("Loopback diagnostic endpoint '${ep}' requires Hub Login Security session (HTTP ${statusCode ?: 'HTML'}); live UI2 browser hydration fallback is active.")
    }
}

void refreshLoopbackDiagnosticsAsync(Map opts = null) {
    long startMs = now()
    putCachedLoopbackEntry("refreshInFlight", [active: true], startMs)

    List<Map> endpoints = [
        [key: "hubData",          path: "/hub2/hubData",                         isJson: true],
        [key: "devicesList",      path: "/hub2/devicesList",                     isJson: true],
        [key: "zigbeeDetails",    path: "/hub/zigbeeDetails/json",               isJson: true],
        [key: "zigbeeTableJson",  path: "/hub/zigbee/getChildAndRouteInfoJson",  isJson: true],
        [key: "zwaveDetails",     path: "/hub/zwaveDetails/json",                isJson: true],
        [key: "matterDetails",    path: "/hub/matterDetails/json",               isJson: true],
        [key: "threadDetails",    path: "/hub/threadDetails/json",               isJson: true],
        [key: "hubMesh",          path: "/hub2/hubMeshJson",                     isJson: true]
    ]
    if (getCachedLoopbackEntry("zigbeeTableJson")?.data == null) {
        endpoints.add([key: "zigbeeTableText", path: "/hub/zigbee/getChildAndRouteInfo", isJson: false])
    }
    List<Map> peerTargets = getConfiguredPeerHubTargets()

    String batchId = UUID.randomUUID().toString().replace("-", "").take(12)
    putCachedLoopbackEntry("batch_${batchId}", [remaining: (endpoints.size() + peerTargets.size())], startMs)

    for (Map ep : endpoints) {
        try {
            Map reqParams = [
                uri            : "http://127.0.0.1:8080${ep.path}",
                timeout        : 10,
                textParser     : true,
                ignoreSSLIssues: true
            ]
            Map cbData = [
                key    : (ep.key as String),
                path   : (ep.path as String),
                isJson : (ep.isJson == true),
                batchId: batchId
            ]
            asynchttpGet("handleLoopbackDiagnosticCallback", reqParams, cbData)
        } catch (Exception e) {
            debugLog("Async loopback dispatch skipped for ${ep.path}: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
            decrementAsyncBatchCounter(batchId)
        }
    }

    for (Map pt : peerTargets) {
        try {
            String tokEnc = URLEncoder.encode((pt.token ?: "").toString(), "UTF-8")
            Map peerReq = [
                uri            : "${pt.bootstrapUri}?access_token=${tokEnc}",
                headers        : ["Authorization": "Bearer ${pt.token}", "Accept": "application/json"],
                timeout        : 10,
                textParser     : true,
                ignoreSSLIssues: true
            ]
            Map peerCb = [
                peerKey: (pt.key as String),
                host   : (pt.host as String),
                origin : (pt.origin as String),
                batchId: batchId
            ]
            asynchttpGet("handlePeerHubBootstrapCallback", peerReq, peerCb)
        } catch (Exception pe) {
            putCachedLoopbackEntry("peerHub_${pt.key}", [ok: false, error: "Request dispatch error", host: pt.host], now())
            debugLog("Peer hub (${pt.host}) async dispatch failed: ${sanitizeLogMessage(pe.message ?: pe.class.simpleName)}")
            decrementAsyncBatchCounter(batchId)
        }
    }
}

void handlePeerHubBootstrapCallback(def response, Map data) {
    String peerKey = (data?.peerKey ?: "").toString()
    String host = (data?.host ?: "peer").toString()
    String batchId = (data?.batchId ?: "").toString()
    Integer st = response?.status as Integer
    try {
        if (st == 200 && response?.data != null) {
            String txt = response.data.toString().trim()
            if (txt.startsWith("\uFEFF")) txt = txt.substring(1)
            if (txt.startsWith("{")) {
                def parsed = new JsonSlurper().parseText(txt)
                if (parsed instanceof Map && parsed.ok == true) {
                    Map pMap = (Map) parsed
                    List<Map> pNodes = (pMap.nodes instanceof Collection) ? ((Collection) pMap.nodes).take(MAX_NODES_PER_PEER_HUB).collect { (Map) it } : []
                    putCachedLoopbackEntry("peerHub_${peerKey}", [
                        ok    : true,
                        host  : host,
                        origin: (data?.origin ?: "").toString(),
                        hub   : (pMap.hub instanceof Map) ? (Map) pMap.hub : [name: "Hub (${host})"],
                        radios: (pMap.radios instanceof Map) ? (Map) pMap.radios : [:],
                        nodes : pNodes
                    ], now())
                } else {
                    putCachedLoopbackEntry("peerHub_${peerKey}", [ok: false, host: host, error: "Invalid bootstrap payload"], now())
                }
            } else {
                putCachedLoopbackEntry("peerHub_${peerKey}", [ok: false, host: host, error: "Non-JSON response"], now())
            }
        } else {
            putCachedLoopbackEntry("peerHub_${peerKey}", [ok: false, host: host, error: "HTTP ${st ?: 'timeout'}"], now())
            debugLog("Peer hub (${host}) bootstrap returned HTTP ${st ?: 'timeout'}")
        }
    } catch (Exception e) {
        putCachedLoopbackEntry("peerHub_${peerKey}", [ok: false, host: host, error: "Parse error"], now())
        debugLog("Peer hub (${host}) callback error: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    } finally {
        decrementAsyncBatchCounter(batchId)
    }
}

void handleLoopbackDiagnosticCallback(def response, Map data) {
    String key = (data?.key ?: "").toString()
    String path = (data?.path ?: "").toString()
    Boolean expectJson = (data?.isJson == true)
    String batchId = (data?.batchId ?: "").toString()
    Integer st = response?.status as Integer

    try {
        if (st in [301, 302, 303, 307, 401, 403]) {
            noteLoopbackAuthBlocked(path, st)
        } else if (st == 200 && response?.data != null) {
            String txt = response.data.toString().trim()
            if (txt.startsWith("\uFEFF")) txt = txt.substring(1)
            if (isLoopbackLoginOrHtml(txt)) {
                noteLoopbackAuthBlocked(path, st)
            } else if (expectJson) {
                if (txt.startsWith("{") || txt.startsWith("[")) {
                    def parsed = new JsonSlurper().parseText(txt)
                    putCachedLoopbackEntry(key, sanitizeCachedLoopbackObject(key, parsed), now())
                    putCachedLoopbackEntry("loopbackAuthBlocked", [blocked: false], now())
                }
            } else {
                putCachedLoopbackEntry(key, txt.take(196608), now())
                putCachedLoopbackEntry("loopbackAuthBlocked", [blocked: false], now())
            }
        } else if (st == null) {
            debugLog("Loopback ${path} did not return an HTTP status (timeout or connection closed)")
        } else if (!(st in [404, 204])) {
            debugLog("Loopback ${path} returned HTTP ${st}")
        }
    } catch (Exception e) {
        debugLog("Loopback parse fallback on ${path}: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    } finally {
        decrementAsyncBatchCounter(batchId)
    }
}

private synchronized void decrementAsyncBatchCounter(String batchId) {
    long nowMs = now()
    if (!batchId) {
        putCachedLoopbackEntry("lastRefreshMeta", [completedMs: nowMs], nowMs)
        LOOPBACK_TTL_CACHE.remove(loopbackCacheKey("refreshInFlight"))
        return
    }
    String bKey = loopbackCacheKey("batch_${batchId}")
    Map bMeta = LOOPBACK_TTL_CACHE.get(bKey)
    if (bMeta == null) return
    int rem = ((bMeta.remaining instanceof Number) ? ((Number) bMeta.remaining).intValue() : 1) - 1
    if (rem <= 0) {
        LOOPBACK_TTL_CACHE.remove(bKey)
        LOOPBACK_TTL_CACHE.remove(loopbackCacheKey("refreshInFlight"))
        putCachedLoopbackEntry("lastRefreshMeta", [completedMs: nowMs], nowMs)
        invalidateSnapshotMemoCache()
        try {
            evaluateNetworkTopology()
        } catch (Exception e) {
            warnLog("Post-refresh topology evaluation note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
        }
    } else {
        bMeta.remaining = rem
        LOOPBACK_TTL_CACHE.put(bKey, bMeta)
    }
}

private def sanitizeCachedLoopbackObject(String key, def rawObj) {
    if (key == "devicesList" && rawObj instanceof Map) {
        List<Map> slimDevs = []
        def items = ((Map) rawObj).devices
        if (items instanceof Collection) {
            for (def it : ((Collection) items).take(1000)) {
                Map d = (it instanceof Map && it.data instanceof Map) ? (Map) it.data : ((it instanceof Map) ? (Map) it : null)
                if (d == null || d.id == null) continue
                Map<String, Object> states = new LinkedHashMap<String, Object>()
                List<String> stateKeys = new ArrayList<String>()
                if (d.currentStates instanceof Collection) {
                    for (def cs : d.currentStates) {
                        if (cs instanceof Map && cs.key != null) {
                            String k = cs.key.toString()
                            String kl = k.trim().toLowerCase()
                            if (kl && !stateKeys.contains(kl)) stateKeys.add(kl)
                            if (k in ["battery", "healthStatus", "powerSource", "networkRejoinCount", "rtt", "switch", "checkInterval"]) {
                                states.put(k, cs.value?.toString())
                            }
                        }
                    }
                }
                slimDevs.add([
                    id            : d.id.toString(),
                    name          : (d.name ?: "").toString(),
                    label         : (d.label ?: d.displayName ?: d.name ?: "").toString(),
                    roomName      : (d.roomName ?: "").toString().trim(),
                    controllerType: (d.controllerType ?: "").toString().trim(),
                    disabled      : (d.disabled == true),
                    status        : (d.status ?: "").toString(),
                    typeName      : (d.type ?: d.deviceTypeName ?: "").toString(),
                    dni           : (d.dni ?: d.deviceNetworkId ?: "").toString(),
                    lastActivity  : (d.lastActivity ?: "").toString(),
                    states        : states,
                    stateKeys     : stateKeys
                ])
            }
        }
        return [devices: slimDevs]
    }
    return rawObj
}

Map ingestBrowserDiagnosticsPayload(Map body) {
    if (!(body instanceof Map)) return [ok: false, error: "Invalid payload"]
    long ts = now()
    int ingested = 0
    if (body.hubData instanceof Map) {
        putCachedLoopbackEntry("hubData", body.hubData, ts)
        ingested++
    }
    if (body.devicesList instanceof Map) {
        putCachedLoopbackEntry("devicesList", sanitizeCachedLoopbackObject("devicesList", body.devicesList), ts)
        ingested++
    }
    if (body.zigbeeDetails instanceof Map) {
        putCachedLoopbackEntry("zigbeeDetails", body.zigbeeDetails, ts)
        ingested++
    }
    if (body.zigbeeTableJson instanceof Map) {
        putCachedLoopbackEntry("zigbeeTableJson", body.zigbeeTableJson, ts)
        ingested++
    }
    if (body.zigbeeTableText instanceof CharSequence) {
        putCachedLoopbackEntry("zigbeeTableText", body.zigbeeTableText.toString().take(196608), ts)
        ingested++
    }
    if (body.zwaveDetails instanceof Map) {
        putCachedLoopbackEntry("zwaveDetails", body.zwaveDetails, ts)
        ingested++
    }
    if (body.matterDetails instanceof Map) {
        putCachedLoopbackEntry("matterDetails", body.matterDetails, ts)
        ingested++
    }
    if (body.threadDetails instanceof Map) {
        putCachedLoopbackEntry("threadDetails", body.threadDetails, ts)
        ingested++
    }
    if (body.hubMesh instanceof Map || body.hubMesh instanceof List) {
        putCachedLoopbackEntry("hubMesh", body.hubMesh, ts)
        ingested++
    }
    if (ingested > 0) {
        putCachedLoopbackEntry("lastRefreshMeta", [completedMs: ts, browserHydrated: true], ts)
        invalidateSnapshotMemoCache()
    }
    Map snap = evaluateNetworkTopology()
    return [ok: true, ingested: ingested, snapshot: snap]
}

// ============================================================================
// ZIGBEE / Z-WAVE / MATTER / LAN / HUB-MESH TOPOLOGY NORMALIZATION
// ============================================================================

String normalizeShortHex(def raw) {
    if (raw == null) return ""
    String s = raw.toString().trim().toUpperCase()
    if (s.startsWith("0X")) s = s.substring(2)
    if (s.length() == 4 && SHORT_HEX_ADDR_PATTERN.matcher(s).matches()) return s
    if (SHORT_HEX_PARTIAL_PATTERN.matcher(s).matches()) return s.padLeft(4, "0")
    return ""
}

Map parseZigbeeRoutingTables(def jsonTableObj, String rawTextTable) {
    Map<String, Map> neighborsByShort = new LinkedHashMap<String, Map>()
    Map<String, Map> childrenByShort = new LinkedHashMap<String, Map>()
    Map<String, Map> routesByDestShort = new LinkedHashMap<String, Map>()

    if (jsonTableObj instanceof Map) {
        Map jt = (Map) jsonTableObj
        def cList = jt.childData ?: jt.children ?: jt.childTable
        if (cList instanceof Collection) {
            for (def c : cList) {
                if (!(c instanceof Map)) continue
                String sh = normalizeShortHex(c.shortZigbeeId ?: c.shortId ?: c.networkId ?: c.id)
                if (!sh) continue
                childrenByShort.put(sh, [
                    shortId  : sh,
                    name     : (c.name ?: c.label ?: "").toString().trim(),
                    childType: (c.type ?: c.deviceType ?: "EMBER_SLEEPY_END_DEVICE").toString().trim()
                ])
            }
        }
        def nList = jt.neighborTableEntry ?: jt.neighbors ?: jt.neighborTable
        if (nList instanceof Collection) {
            for (def n : nList) {
                if (!(n instanceof Map)) continue
                String sh = normalizeShortHex(n.shortZigbeeId ?: n.shortId ?: n.networkId ?: n.id)
                if (!sh) continue
                neighborsByShort.put(sh, [
                    shortId: sh,
                    name   : (n.name ?: n.label ?: "").toString().trim(),
                    lqi    : parseIntOrNull(n.lqi ?: n.LQI),
                    age    : parseIntOrNull(n.age),
                    inCost : parseIntOrNull(n.inCost),
                    outCost: parseIntOrNull(n.outCost)
                ])
            }
        }
        def rList = jt.routeTableEntry ?: jt.routes ?: jt.routeTable
        if (rList instanceof Collection) {
            for (def r : rList) {
                if (!(r instanceof Map)) continue
                String destSh = normalizeShortHex(r.destinationShortId ?: r.destShortId ?: r.shortZigbeeId ?: r.shortId ?: r.destination)
                String viaSh = normalizeShortHex(r.nextHopShortId ?: r.viaShortId ?: r.nextHop ?: r.via)
                String st = (r.status ?: "Active").toString().trim()
                if (!destSh || !viaSh || st.equalsIgnoreCase("Unused") || st.equalsIgnoreCase("Inactive")) continue
                routesByDestShort.put(destSh, [
                    destShortId: destSh,
                    destName   : (r.destinationName ?: r.destName ?: r.name ?: "").toString().trim(),
                    viaShortId : viaSh,
                    viaName    : (r.nextHopName ?: r.viaName ?: "").toString().trim(),
                    status     : st,
                    age        : parseIntOrNull(r.age)
                ])
            }
        }
    }

    if (rawTextTable) {
        for (String rawLn : rawTextTable.split(/\r?\n/)) {
            String ln = rawLn.trim()
            if (!ln) continue
            Matcher nm = ZB_NEIGHBOR_LINE_PATTERN.matcher(ln)
            if (nm.find()) {
                String sh = normalizeShortHex(nm.group(2))
                if (sh && !neighborsByShort.containsKey(sh)) {
                    neighborsByShort.put(sh, [
                        shortId: sh,
                        name   : nm.group(1).trim(),
                        lqi    : parseIntOrNull(nm.group(3)),
                        age    : parseIntOrNull(nm.group(4)),
                        inCost : parseIntOrNull(nm.group(5)),
                        outCost: parseIntOrNull(nm.group(6))
                    ])
                }
                continue
            }
            Matcher rm = ZB_ROUTE_LINE_PATTERN.matcher(ln)
            if (rm.find()) {
                String st = rm.group(1).trim()
                String destSh = normalizeShortHex(rm.group(3))
                String viaSh = normalizeShortHex(rm.group(5))
                if (destSh && viaSh && !st.equalsIgnoreCase("Unused") && !st.equalsIgnoreCase("Inactive") && !routesByDestShort.containsKey(destSh)) {
                    routesByDestShort.put(destSh, [
                        destShortId: destSh,
                        destName   : rm.group(2).trim(),
                        viaShortId : viaSh,
                        viaName    : rm.group(4).trim(),
                        status     : st
                    ])
                }
                continue
            }
            Matcher cm = ZB_CHILD_LINE_PATTERN.matcher(ln)
            if (cm.find()) {
                String sh = normalizeShortHex(cm.group(2))
                if (sh && !childrenByShort.containsKey(sh)) {
                    childrenByShort.put(sh, [
                        shortId  : sh,
                        name     : cm.group(1).trim(),
                        childType: cm.group(3).trim()
                    ])
                }
            }
        }
    }

    return [
        neighborsByShort : neighborsByShort,
        childrenByShort  : childrenByShort,
        routesByDestShort: routesByDestShort
    ]
}

Long parseTimestampToEpochMs(def rawTs) {
    if (rawTs == null) return null
    if (rawTs instanceof Date) return ((Date) rawTs).time
    if (rawTs instanceof Number) {
        long v = ((Number) rawTs).longValue()
        return (v > 100000000000L) ? v : (v * 1000L)
    }
    String s = rawTs.toString().trim()
    if (!s || s == "null") return null
    TimeZone tz = location?.timeZone ?: TimeZone.getDefault()
    for (String fmt : [
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
        "yyyy-MM-dd HH:mm:ss.SSS",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm"
    ]) {
        try {
            return Date.parse(fmt, s, tz).time
        } catch (Exception ignored) {}
    }
    return null
}

String formatRelativeTime(Long epochMs, long nowMs) {
    if (epochMs == null || epochMs <= 0L) return "Never"
    long diffSec = Math.max(0L, (long) ((nowMs - epochMs) / 1000L))
    if (diffSec < 60L) return "Just now"
    long mins = (long) (diffSec / 60L)
    if (mins < 60L) return "${mins}m ago"
    long hrs = (long) (mins / 60L)
    if (hrs < 48L) return "${hrs}h ago"
    long days = (long) (hrs / 24L)
    return "${days}d ago"
}

String formatLocalTimestamp(Long epochMs) {
    if (epochMs == null || epochMs <= 0L) return ""
    TimeZone tz = location?.timeZone ?: TimeZone.getDefault()
    return new Date(epochMs).format("yyyy-MM-dd HH:mm", tz)
}

String classifyDeviceIcon(String label, String driverName, List<String> caps, Collection<String> stateKeys = null) {
    Set<String> capSet = new HashSet<String>((caps ?: []).collect { it.toString().trim().toLowerCase() })
    Set<String> attrSet = new HashSet<String>((stateKeys ?: []).collect { it.toString().trim().toLowerCase() })
    String drv = (driverName ?: "").toLowerCase()
    if (drv.contains("group bulb") || drv.contains("group dimmer") || drv.contains("group switch") || drv.startsWith("group ") || drv.contains("scene")) return "fa-layer-group"
    if (capSet.contains("lock") || attrSet.contains("lock") || drv.contains("lock")) return "fa-lock"
    if (capSet.contains("thermostat") || capSet.contains("thermostatoperatingstate") || attrSet.contains("thermostatmode") || attrSet.contains("thermostatoperatingstate") || attrSet.contains("heatingsetpoint") || drv.contains("thermostat")) return "fa-temperature-arrow-up"
    if (capSet.contains("windowshade") || capSet.contains("garagedoorcontrol") || capSet.contains("doorcontrol") || attrSet.contains("windowshade") || attrSet.contains("door") || drv.contains("shade") || drv.contains("blind")) return "fa-blinds"
    if (capSet.contains("watersensor") || capSet.contains("valve") || attrSet.contains("water") || attrSet.contains("valve") || drv.contains("water") || drv.contains("leak") || drv.contains("moisture")) return "fa-droplet"
    if (capSet.contains("smokedetector") || capSet.contains("carbonmonoxidedetector") || attrSet.contains("smoke") || attrSet.contains("carbonmonoxide")) return "fa-bell"
    if (capSet.contains("contactsensor") || attrSet.contains("contact") || drv.contains("contact")) return "fa-door-open"
    if (capSet.contains("motionsensor") || attrSet.contains("motion") || drv.contains("motion")) return "fa-person-walking"
    if (capSet.contains("pushablebutton") || capSet.contains("holdablebutton") || capSet.contains("releasablebutton") || capSet.contains("doubletapablebutton") || attrSet.contains("pushed") || attrSet.contains("held") || attrSet.contains("numberofbuttons") || drv.contains("button") || drv.contains("remote") || drv.contains("pico") || drv.contains("scene controller")) return "fa-hand-pointer"
    if (capSet.contains("outlet") || drv.contains("outlet") || drv.contains("plug") || drv.contains("receptacle") || drv.contains("socket")) return "fa-plug"
    if (capSet.contains("light") || capSet.contains("bulb") || capSet.contains("colortemperature") || capSet.contains("colorcontrol") || capSet.contains("switchlevel") || attrSet.contains("colortemperature") || attrSet.contains("hue") || attrSet.contains("colormode") || attrSet.contains("level") || drv.contains("light") || drv.contains("bulb") || drv.contains("dimmer") || drv.contains("led") || drv.contains("rgb") || drv.contains("spot") || drv.contains("strip")) return "fa-lightbulb"
    if (capSet.contains("switch") || capSet.contains("relay") || attrSet.contains("switch") || drv.contains("switch") || drv.contains("relay")) return "fa-toggle-on"
    if (capSet.contains("presencesensor") || capSet.contains("notification") || attrSet.contains("presence") || drv.contains("mobile app")) return "fa-mobile"
    if (capSet.contains("speechsynthesis") || capSet.contains("mediatransport") || capSet.contains("audiovolume") || capSet.contains("musicplayer") || attrSet.contains("volume") || drv.contains("chromecast") || drv.contains("sonos") || drv.contains("speaker")) return "fa-volume-high"
    if (capSet.contains("temperaturemeasurement") || capSet.contains("relativehumiditymeasurement") || capSet.contains("illuminancemeasurement") || attrSet.contains("temperature") || attrSet.contains("humidity") || attrSet.contains("illuminance")) return "fa-temperature-half"
    return "fa-microchip"
}

Map evaluateNetworkTopology() {
    long nowMs = now()
    int weakLqiThr = getWeakLqiThreshold()
    int critLqiThr = getCriticalLqiThreshold()
    int weakRssiThr = getWeakRssiThreshold()
    int asymDeltaThr = getAsymmetricCostDelta()
    int staleHrs = getStaleThresholdHours()
    Boolean collectorEnabled = isBackgroundCollectorEnabled()
    int collectorMins = getBackgroundCollectorIntervalMinutes()
    Boolean eventHarvestEnabled = isEventRouteHarvestEnabled()
    Boolean warmupOnBootEnabled = isCollectorWarmupOnBootEnabled()
    int retentionDays = getLearnedRouteRetentionDays()
    long retentionWindowMs = retentionDays * 86400000L
    String defLayoutPref = getDefaultMapLayout()
    String refreshModePref = getUiRefreshMode()
    Boolean autoHidePref = isAutoHideDisabledRadiosEnabled()
    Boolean excludeDis = isExcludeDisabledDevicesEnabled()
    Boolean includeVirt = isIncludeVirtualDevicesEnabled()
    Boolean showRepairRecs = isShowRepairRecommendationsEnabled()
    Set<String> manualExcl = getExcludedDeviceIdSet()
    List<Map> peerTargets = getConfiguredPeerHubTargets()
    boolean hasFederatedPeers = !peerTargets.isEmpty()

    Map refreshMetaEarly = getCachedLoopbackEntry("lastRefreshMeta")
    Long lastRefreshMsEarly = (refreshMetaEarly?.time instanceof Number) ? ((Number) refreshMetaEarly.time).longValue() : null
    long freshBudgetMs = Math.max(LOOPBACK_CACHE_TTL_MS, (collectorEnabled && collectorMins > 0) ? ((collectorMins * 60000L) + 20000L) : LOOPBACK_CACHE_TTL_MS)
    Boolean isFreshEarly = (lastRefreshMsEarly != null) && ((nowMs - lastRefreshMsEarly) <= freshBudgetMs)

    String peerStampsSig = peerTargets.collect { Map pt ->
        Map pe = getCachedLoopbackEntry("peerHub_${pt.key}")
        "${pt.key}:${pe?.time ?: 0L}"
    }.join(",")
    String memoInputKey = [
        (app?.id ?: 0),
        (lastRefreshMsEarly ?: 0L),
        peerStampsSig,
        weakLqiThr,
        critLqiThr,
        weakRssiThr,
        asymDeltaThr,
        staleHrs,
        collectorEnabled,
        collectorMins,
        eventHarvestEnabled,
        warmupOnBootEnabled,
        retentionDays,
        defLayoutPref,
        refreshModePref,
        autoHidePref,
        excludeDis,
        includeVirt,
        showRepairRecs,
        manualExcl.toList().sort().join(",")
    ].join("|")

    String memoCacheKey = "app_${app?.id ?: '0'}"
    Map memoHit = SNAPSHOT_MEMO_CACHE.get(memoCacheKey)
    if (memoHit != null && memoHit.inputKey == memoInputKey && memoHit.snapshot instanceof Map) {
        long builtAt = (memoHit.builtAtMs instanceof Number) ? ((Number) memoHit.builtAtMs).longValue() : 0L
        if ((nowMs - builtAt) <= 25000L) {
            Map shallow = new LinkedHashMap((Map) memoHit.snapshot)
            shallow.generatedAtMs = nowMs
            shallow.cacheFresh = isFreshEarly
            shallow.lastRefreshRel = formatRelativeTime(lastRefreshMsEarly, nowMs)
            return shallow
        }
    }

    Map hubData = (getCachedLoopbackEntry("hubData")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("hubData").data : [:]
    Map devListWrap = (getCachedLoopbackEntry("devicesList")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("devicesList").data : [:]
    Map zbDetails = (getCachedLoopbackEntry("zigbeeDetails")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("zigbeeDetails").data : [:]
    Map zbTableJson = (getCachedLoopbackEntry("zigbeeTableJson")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("zigbeeTableJson").data : [:]
    String zbTableText = (getCachedLoopbackEntry("zigbeeTableText")?.data instanceof CharSequence) ? getCachedLoopbackEntry("zigbeeTableText").data.toString() : ""
    Map zwDetails = (getCachedLoopbackEntry("zwaveDetails")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("zwaveDetails").data : [:]
    Map matDetails = (getCachedLoopbackEntry("matterDetails")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("matterDetails").data : [:]
    Map thrDetails = (getCachedLoopbackEntry("threadDetails")?.data instanceof Map) ? (Map) getCachedLoopbackEntry("threadDetails").data : [:]
    def hubMeshRaw = getCachedLoopbackEntry("hubMesh")?.data

    Map zbTables = parseZigbeeRoutingTables(zbTableJson, zbTableText)
    Map<String, Map> zbNeighbors = (Map<String, Map>) zbTables.neighborsByShort
    Map<String, Map> zbChildren = (Map<String, Map>) zbTables.childrenByShort
    Map<String, Map> zbRoutes = (Map<String, Map>) zbTables.routesByDestShort

    Map<String, Map> zbByDevId = new LinkedHashMap<String, Map>()
    Map<String, Map> zbByShort = new LinkedHashMap<String, Map>()
    if (zbDetails.devices instanceof Collection) {
        for (def zd : zbDetails.devices) {
            if (!(zd instanceof Map)) continue
            String did = zd.id?.toString()?.trim()
            String sh = normalizeShortHex(zd.shortZigbeeId ?: zd.shortId)
            Map norm = [
                id          : did ?: "",
                name        : (zd.name ?: "").toString().trim(),
                zigbeeId    : (zd.zigbeeId ?: "").toString().trim().toUpperCase(),
                shortId     : sh,
                lastHopLqi  : parseIntOrNull(zd.lastHopLqi),
                lastHopRssi : parseIntOrNull(zd.lastHopRssi),
                messageCount: parseLongOrNull(zd.messageCount) ?: 0L,
                lastMessage : (zd.lastMessage ?: "").toString().trim(),
                zbType      : (zd.type ?: "").toString().trim()
            ]
            if (did) zbByDevId.put(did, norm)
            if (sh) zbByShort.put(sh, norm)
        }
    }

    Map<String, Map> zwByDevId = new LinkedHashMap<String, Map>()
    Map<String, String> zwDevIdByNodeHex = new LinkedHashMap<String, String>()
    def zwNodesRaw = zwDetails.nodes ?: zwDetails.devices
    if (zwNodesRaw instanceof Collection) {
        for (def zn : zwNodesRaw) {
            if (!(zn instanceof Map)) continue
            String did = (zn.deviceId ?: zn.id ?: "").toString().trim()
            String nodeHex = (zn.nodeId ?: zn.nodeHex ?: zn.dni ?: "").toString().trim().toUpperCase()
            if (did) {
                zwByDevId.put(did, (Map) zn)
                if (nodeHex) zwDevIdByNodeHex.put(nodeHex, did)
            }
        }
    }

    Set<String> matterDevIds = new LinkedHashSet<String>()
    def matNodes = matDetails.devices ?: matDetails.nodes
    if (matNodes instanceof Collection) {
        for (def mn : matNodes) {
            if (mn instanceof Map && (mn.deviceId != null || mn.id != null)) {
                matterDevIds.add((mn.deviceId ?: mn.id).toString().trim())
            }
        }
    }

    Map<String, Map> slimDevById = new LinkedHashMap<String, Map>()
    if (devListWrap.devices instanceof Collection) {
        for (def sd : devListWrap.devices) {
            if (sd instanceof Map && sd.id != null) {
                slimDevById.put(sd.id.toString(), (Map) sd)
            }
        }
    }

    Map<String, Object> wrapperById = new LinkedHashMap<String, Object>()
    for (def w : getAllPoolDevicesSorted()) {
        String id = w?.id?.toString()?.trim()
        if (id) wrapperById.put(id, w)
    }

    Set<String> allCandidateIds = new LinkedHashSet<String>()
    allCandidateIds.addAll(slimDevById.keySet())
    allCandidateIds.addAll(wrapperById.keySet())
    allCandidateIds.addAll(zbByDevId.keySet())
    allCandidateIds.addAll(zwByDevId.keySet())

    Map<String, String> shortIdToNodeId = new LinkedHashMap<String, String>()
    for (String cid : allCandidateIds) {
        Map zInfo = zbByDevId.get(cid)
        Map sInfo = slimDevById.get(cid)
        def wObj = wrapperById.get(cid)
        String sh = zInfo?.shortId ?: normalizeShortHex(sInfo?.dni ?: (wObj?.hasProperty("deviceNetworkId") ? wObj.deviceNetworkId : ""))
        if (sh) shortIdToNodeId.put(sh, cid)
    }

    Map<String, Map> learnedRoutes = new LinkedHashMap<String, Map>()
    boolean learnedRoutesDirty = false
    if (state?.learnedRoutes instanceof Map) {
        ((Map) state.learnedRoutes).each { k, v ->
            if (k == null || v == null) return
            String dk = k.toString().trim()
            if (!dk) return
            if (v instanceof Map) {
                String viaVal = (v.via ?: "").toString().trim()
                long seenTs = (v.ts instanceof Number) ? ((Number) v.ts).longValue() : nowMs
                if (viaVal && (nowMs - seenTs) <= retentionWindowMs) {
                    learnedRoutes.put(dk, [via: viaVal, ts: seenTs])
                } else {
                    learnedRoutesDirty = true
                }
            } else {
                String viaStr = v.toString().trim()
                if (viaStr) {
                    learnedRoutes.put(dk, [via: viaStr, ts: nowMs])
                    learnedRoutesDirty = true
                }
            }
        }
    }
    Set<String> directOrFreshRouteIds = new HashSet<String>()

    int excludedCount = 0
    int disabledExcludedCount = 0
    List<Map> nodes = new ArrayList<Map>()
    List<Map> edges = new ArrayList<Map>()
    Set<String> roomsSet = new LinkedHashSet<String>()

    Map<String, Integer> protoCounts = [
        zigbee : 0,
        zwave  : 0,
        matter : 0,
        lan    : 0,
        hubmesh: 0
    ]

    for (String devId : allCandidateIds) {
        if (!devId) continue
        Map sDev = slimDevById.get(devId)
        def wDev = wrapperById.get(devId)
        Map zDev = zbByDevId.get(devId)
        Map zwDev = zwByDevId.get(devId)

        Boolean isDisabled = (sDev?.disabled == true)
        if (!isDisabled && wDev != null) {
            try { isDisabled = (wDev.hasProperty("disabled") && wDev.disabled == true) } catch (Exception ignored) {}
        }
        if (manualExcl.contains(devId)) {
            excludedCount++
            continue
        }
        if (excludeDis && isDisabled) {
            excludedCount++
            disabledExcludedCount++
            continue
        }

        String label = ""
        try {
            label = (wDev?.displayName ?: wDev?.label ?: sDev?.label ?: zDev?.name ?: wDev?.name ?: sDev?.name ?: "Device #${devId}").toString().trim()
        } catch (Exception ignored) {
            label = (sDev?.label ?: zDev?.name ?: "Device #${devId}").toString().trim()
        }
        String room = ""
        try {
            room = (sDev?.roomName ?: (wDev?.getRoomName() ?: "")).toString().trim()
        } catch (Exception ignored) {
            room = (sDev?.roomName ?: "").toString().trim()
        }
        String driver = ""
        try {
            driver = (wDev?.typeName ?: sDev?.typeName ?: "").toString().trim()
        } catch (Exception ignored) {
            driver = (sDev?.typeName ?: "").toString().trim()
        }
        String dni = ""
        try {
            dni = (wDev?.deviceNetworkId ?: sDev?.dni ?: "").toString().trim()
        } catch (Exception ignored) {
            dni = (sDev?.dni ?: "").toString().trim()
        }
        List<String> caps = []
        try {
            if (wDev?.capabilities) {
                caps = wDev.capabilities.collect { it?.name?.toString() ?: it?.toString() ?: "" }.findAll { it }
            }
        } catch (Exception ignored) {}

        Map stMap = (sDev?.states instanceof Map) ? (Map) sDev.states : [:]
        List<String> sStateKeys = (sDev?.stateKeys instanceof Collection) ? ((Collection) sDev.stateKeys).collect { it.toString() } : stMap.keySet().collect { it.toString() }
        if (wDev != null && sStateKeys.isEmpty()) {
            try {
                if (wDev.currentStates) {
                    sStateKeys = wDev.currentStates.collect { it?.name?.toString() ?: "" }.findAll { it }
                }
            } catch (Exception ignored) {}
        }
        Integer batteryPct = parseIntOrNull(stMap.battery ?: readWrapperAttrCached(wDev, "battery"))
        String powerSrc = (stMap.powerSource ?: readWrapperAttrCached(wDev, "powerSource") ?: "").toString().trim().toLowerCase()
        String healthSt = (stMap.healthStatus ?: readWrapperAttrCached(wDev, "healthStatus") ?: "").toString().trim().toLowerCase()
        Integer rejoinCnt = parseIntOrNull(stMap.networkRejoinCount ?: readWrapperAttrCached(wDev, "networkRejoinCount"))
        Integer rttMs = parseIntOrNull(stMap.rtt ?: readWrapperAttrCached(wDev, "rtt"))

        String ctrl = (sDev?.controllerType ?: "").toString().trim().toUpperCase()
        String protocol = "lan"
        if (ctrl == "ZGB" || zDev != null) {
            protocol = "zigbee"
        } else if (ctrl == "ZWV" || zwDev != null) {
            protocol = "zwave"
        } else if (ctrl == "MAT" || matterDevIds.contains(devId) || driver.toLowerCase().contains("matter")) {
            protocol = "matter"
        } else if (ctrl in ["LNK", "MESH"] || dni.toLowerCase().contains("hubmesh") || driver.toLowerCase().contains("hub mesh")) {
            if (hasFederatedPeers) continue
            protocol = "hubmesh"
        } else {
            Boolean isVirt = driver.toLowerCase().contains("virtual") || driver.toLowerCase().contains("group bulb") || driver.toLowerCase().contains("scene")
            if (isVirt && !includeVirt) continue
            protocol = "lan"
        }

        String shortId = zDev?.shortId ?: ((protocol == "zigbee") ? normalizeShortHex(dni) : "")
        if (protocol == "zigbee" && !zDev && shortId && zbByShort.containsKey(shortId)) {
            zDev = zbByShort.get(shortId)
        }

        Map nbEntry = shortId ? zbNeighbors.get(shortId) : null
        Map chEntry = shortId ? zbChildren.get(shortId) : null
        Map rtEntry = shortId ? zbRoutes.get(shortId) : null

        Boolean isBattery = (batteryPct != null) || (powerSrc == "battery") || caps.any { it.equalsIgnoreCase("Battery") }
        Boolean isMains = (powerSrc in ["mains", "dc"]) || (!isBattery && protocol in ["zigbee", "zwave"] && (nbEntry != null || caps.any { it.equalsIgnoreCase("Actuator") || it.equalsIgnoreCase("Switch") || it.equalsIgnoreCase("Light") }))

        String role = "endpoint"
        String roleLabel = "Device"
        String parentNodeId = "hub"
        String parentLabel = "Hub (Direct)"
        int hopCount = 1
        Boolean isIndirectMesh = false

        Integer lqi = null
        Integer rssi = null
        Integer inCost = null
        Integer outCost = null
        Long msgCount = null

        if (protocol == "zigbee") {
            lqi = (zDev?.lastHopLqi != null) ? (zDev.lastHopLqi as Integer) : (nbEntry?.lqi as Integer)
            rssi = zDev?.lastHopRssi as Integer
            msgCount = (zDev?.messageCount instanceof Number) ? ((Number) zDev.messageCount).longValue() : null
            if (nbEntry != null) {
                inCost = nbEntry.inCost as Integer
                outCost = nbEntry.outCost as Integer
                if (lqi == null && nbEntry.lqi != null) lqi = nbEntry.lqi as Integer
            }

            Boolean actsAsRouter = (nbEntry != null) || zbRoutes.values().any { Map r -> r.viaShortId == shortId && r.destShortId != shortId }
            if (actsAsRouter || (isMains && chEntry == null)) {
                role = "router"
                roleLabel = (nbEntry != null) ? "Zigbee Router (1-Hop)" : "Zigbee Router (2+ Hop)"
            } else {
                role = "end_device"
                roleLabel = (chEntry != null) ? "Zigbee Child (Direct)" : "Zigbee End Device"
            }

            Map savedEntry = learnedRoutes.get(devId)
            String savedViaId = (savedEntry?.via ?: "").toString().trim()
            long savedSeenTs = (savedEntry?.ts instanceof Number) ? ((Number) savedEntry.ts).longValue() : 0L
            if (savedViaId in ["hub", "mesh_unknown"] || !allCandidateIds.contains(savedViaId) || savedViaId == devId) {
                savedViaId = ""
            }

            if (rtEntry != null && rtEntry.viaShortId && rtEntry.viaShortId != shortId && rtEntry.viaShortId != "0000") {
                String viaNodeId = shortIdToNodeId.get(rtEntry.viaShortId as String)
                if (viaNodeId && viaNodeId != devId) {
                    parentNodeId = viaNodeId
                    Map viaSlim = slimDevById.get(viaNodeId)
                    def viaWrap = wrapperById.get(viaNodeId)
                    String vName = (viaWrap?.displayName ?: viaWrap?.label ?: viaSlim?.label ?: rtEntry.viaName ?: "Router ${rtEntry.viaShortId}").toString().trim()
                    parentLabel = "via ${vName}"
                    hopCount = 2
                    directOrFreshRouteIds.add(devId)
                    if (savedViaId != viaNodeId || (nowMs - savedSeenTs) > 600000L) {
                        learnedRoutes.remove(devId)
                        learnedRoutes.put(devId, [via: viaNodeId, ts: nowMs])
                        while (learnedRoutes.size() > MAX_LEARNED_ROUTES) {
                            String oldestKey = learnedRoutes.keySet().iterator().next()
                            learnedRoutes.remove(oldestKey)
                        }
                        learnedRoutesDirty = true
                    }
                } else if (rtEntry.viaName) {
                    parentNodeId = "hub"
                    parentLabel = "via ${rtEntry.viaName} (${rtEntry.viaShortId})"
                    hopCount = 2
                    isIndirectMesh = true
                }
            } else if (nbEntry != null) {
                parentNodeId = "hub"
                parentLabel = "Direct Neighbor (1-Hop)"
                hopCount = 1
                directOrFreshRouteIds.add(devId)
                if (learnedRoutes.containsKey(devId)) {
                    learnedRoutes.remove(devId)
                    learnedRoutesDirty = true
                }
            } else if (chEntry != null) {
                parentNodeId = "hub"
                parentLabel = "Direct Hub Child (1-Hop)"
                hopCount = 1
                directOrFreshRouteIds.add(devId)
                if (learnedRoutes.containsKey(devId)) {
                    learnedRoutes.remove(devId)
                    learnedRoutesDirty = true
                }
            } else if (savedViaId) {
                parentNodeId = savedViaId
                Map viaSlim = slimDevById.get(savedViaId)
                def viaWrap = wrapperById.get(savedViaId)
                String vName = (viaWrap?.displayName ?: viaWrap?.label ?: viaSlim?.label ?: "Router #${savedViaId}").toString().trim()
                parentLabel = "via ${vName}"
                hopCount = 2
                if ((nowMs - savedSeenTs) <= 1800000L) {
                    directOrFreshRouteIds.add(devId)
                }
            } else {
                parentNodeId = "hub"
                parentLabel = "Via Mesh Repeater (2+ Hops)"
                hopCount = 2
                isIndirectMesh = true
            }
        } else if (protocol == "zwave") {
            Boolean listening = (zwDev?.isListening == true) || isMains
            role = listening ? "router" : "end_device"
            roleLabel = listening ? "Z-Wave Repeater" : "Z-Wave Node"
            lqi = parseIntOrNull(zwDev?.lqi)
            rssi = parseIntOrNull(zwDev?.rssi)
            String routeStr = (zwDev?.route ?: zwDev?.lastRoute ?: "").toString().trim()
            if (routeStr && routeStr.contains("->")) {
                List<String> hops = routeStr.split("->").collect { it.trim().toUpperCase() }.findAll { it && it != "01" }
                if (hops.size() >= 2) {
                    String prevHopHex = hops[hops.size() - 2]
                    String viaZwId = zwDevIdByNodeHex.get(prevHopHex)
                    if (viaZwId && viaZwId != devId) {
                        parentNodeId = viaZwId
                        String vName = (slimDevById.get(viaZwId)?.label ?: "Node ${prevHopHex}").toString().trim()
                        parentLabel = "via ${vName}"
                        hopCount = hops.size()
                    }
                }
            }
        } else if (protocol == "matter") {
            role = "matter"
            roleLabel = "Matter / Thread"
            parentLabel = "Fabric / Thread"
        } else if (protocol == "hubmesh") {
            role = "hubmesh"
            roleLabel = "Hub Mesh Linked"
            parentLabel = "Hub Mesh LAN"
        } else {
            Boolean isVirt = driver.toLowerCase().contains("virtual") || driver.toLowerCase().contains("group bulb")
            role = isVirt ? "virtual" : "lan"
            roleLabel = isVirt ? "Virtual / Group" : "LAN / IP Device"
            parentLabel = isVirt ? "Hub Internal" : "LAN / Local IP"
        }

        Long lastActMs = null
        try {
            if (wDev?.lastActivity instanceof Date) lastActMs = ((Date) wDev.lastActivity).time
        } catch (Exception ignored) {}
        if (lastActMs == null && sDev?.lastActivity) {
            lastActMs = parseTimestampToEpochMs(sDev.lastActivity)
        }
        Long zbLastMsgMs = zDev?.lastMessage ? parseTimestampToEpochMs(zDev.lastMessage) : null
        Long effectiveLastMs = (zbLastMsgMs != null && (lastActMs == null || zbLastMsgMs > lastActMs)) ? zbLastMsgMs : lastActMs

        double ageHours = (effectiveLastMs != null && effectiveLastMs > 0L) ? ((nowMs - effectiveLastMs) / 3600000.0d) : 999999.0d
        Boolean isDriverOffline = (healthSt == "offline") || ((sDev?.status ?: "").toString().equalsIgnoreCase("OFFLINE"))
        Boolean isZeroZbTraffic = (protocol == "zigbee" && zDev != null && msgCount != null && msgCount == 0L && effectiveLastMs == null)
        Boolean isStale = isDriverOffline || isZeroZbTraffic || (protocol in ["zigbee", "zwave", "matter"] && effectiveLastMs != null && ageHours > (double) staleHrs)

        Boolean isAsymmetric = (inCost != null && outCost != null && outCost > 0) && (Math.abs(inCost - outCost) >= asymDeltaThr || outCost >= 6 || inCost >= 5)
        Boolean isCritRf = (!isStale) && (protocol in ["zigbee", "zwave"]) && ((lqi != null && lqi < critLqiThr) || (rssi != null && rssi <= (weakRssiThr - 10)))
        Boolean isWeakRf = (!isStale && !isCritRf) && (protocol in ["zigbee", "zwave"]) && ((lqi != null && lqi < weakLqiThr) || (rssi != null && rssi <= weakRssiThr) || isAsymmetric)

        String status = "healthy"
        String statusLabel = "Healthy"
        if (isStale) {
            status = "offline"
            statusLabel = isDriverOffline ? "Offline" : "Silent / Stale"
        } else if (isCritRf) {
            status = "critical"
            statusLabel = "Critical RF"
        } else if (isWeakRf) {
            status = isAsymmetric ? "asymmetric" : "weak"
            statusLabel = isAsymmetric ? "Asymmetric" : "Weak RF"
        }

        if (room) roomsSet.add(room)
        protoCounts[protocol] = (protoCounts[protocol] ?: 0) + 1

        nodes.add([
            id             : devId,
            name           : label,
            room           : room,
            driver         : driver,
            dni            : dni,
            shortId        : shortId ?: "",
            zigbeeId       : (zDev?.zigbeeId ?: ""),
            protocol       : protocol,
            role           : role,
            roleLabel      : roleLabel,
            icon           : classifyDeviceIcon(label, driver, caps, sStateKeys),
            status         : status,
            statusLabel    : statusLabel,
            isOffline      : isStale,
            isCritRf       : isCritRf,
            isWeakRf       : isWeakRf,
            isAsymmetric   : isAsymmetric,
            parentNodeId   : parentNodeId,
            parentLabel    : parentLabel,
            hopCount       : hopCount,
            isIndirectMesh : isIndirectMesh,
            lqi            : lqi,
            rssi           : rssi,
            inCost         : inCost,
            outCost        : outCost,
            messageCount   : msgCount,
            rejoinCount    : rejoinCnt,
            rttMs          : rttMs,
            batteryPct     : batteryPct,
            powerSource    : isBattery ? "battery" : (isMains ? "mains" : "virtual"),
            lastActivityMs : effectiveLastMs,
            lastActivityRel: formatRelativeTime(effectiveLastMs, nowMs),
            lastActivityText: formatLocalTimestamp(effectiveLastMs),
            childCount     : 0
        ])
    }

    // Add Hub Mesh remote peer hubs if reported by /hub2/hubMeshJson (when not replaced by full Multi-Hub federation)
    List<Map> peerHubs = hasFederatedPeers ? [] : extractHubMeshPeers(hubMeshRaw)
    for (Map peer : peerHubs) {
        String pid = "peer_${peer.id}"
        protoCounts["hubmesh"] = (protoCounts["hubmesh"] ?: 0) + 1
        nodes.add([
            id                : pid,
            name              : peer.name,
            room              : "Hub Mesh",
            driver            : "Hubitat Elevation Peer",
            dni               : peer.ip ?: "",
            shortId           : "",
            zigbeeId          : "",
            protocol          : "hubmesh",
            role              : "peer_hub",
            roleLabel         : "Hub Mesh Peer",
            icon              : "fa-server",
            status            : (peer.active != false) ? "healthy" : "offline",
            statusLabel       : (peer.active != false) ? "Connected" : "Offline",
            isOffline         : (peer.active == false),
            isCritRf          : false,
            isWeakRf        : false,
            isAsymmetric    : false,
            parentNodeId    : "hub",
            parentLabel     : peer.ip ? "LAN (${peer.ip})" : "Hub Mesh LAN",
            hopCount        : 1,
            lqi             : null,
            rssi            : null,
            inCost          : null,
            outCost         : null,
            messageCount    : null,
            rejoinCount     : null,
            rttMs           : null,
            batteryPct      : null,
            powerSource     : "mains",
            lastActivityMs  : nowMs,
            lastActivityRel : "Active",
            lastActivityText: "",
            childCount      : 0,
            isPeerHub       : true
        ])
    }

    // Sort nodes alphabetically (Nordic a-z, ae, oe, aa) by default
    nodes.sort { Map a, Map b ->
        int cmp = nordicSortKey(a.name) <=> nordicSortKey(b.name)
        return (cmp != 0) ? cmp : ((a.id?.toString() ?: "") <=> (b.id?.toString() ?: ""))
    }

    Map<String, Map> nodeById = new LinkedHashMap<String, Map>()
    for (Map n : nodes) {
        nodeById.put(n.id.toString(), n)
    }
    for (Map n : nodes) {
        String pId = (n.parentNodeId ?: "hub").toString()
        if (pId != "hub" && !nodeById.containsKey(pId)) {
            n.parentNodeId = "hub"
            pId = "hub"
        }
        if (pId != "hub" && nodeById.containsKey(pId)) {
            Map pNode = nodeById.get(pId)
            pNode.childCount = ((pNode.childCount as Integer) ?: 0) + 1
        }
    }

    // Resolve full multi-hop parent chain (Hub -> Repeater 1 -> Repeater 2 ...) for every node
    for (Map n : nodes) {
        List<Map> ancestors = new ArrayList<Map>()
        Set<String> seenChain = new HashSet<String>()
        seenChain.add(n.id.toString())
        String curPid = (n.parentNodeId ?: "hub").toString()
        while (curPid != "hub" && nodeById.containsKey(curPid) && !seenChain.contains(curPid) && ancestors.size() < 8) {
            seenChain.add(curPid)
            Map anc = nodeById.get(curPid)
            ancestors.add(anc)
            curPid = (anc.parentNodeId ?: "hub").toString()
        }
        Collections.reverse(ancestors)

        String devDisplay = (n.name ?: "Device #${n.id}").toString()
        if (!ancestors.isEmpty()) {
            Map topAnc = ancestors[0]
            boolean topIsIndirect = (topAnc.isIndirectMesh == true && (topAnc.parentNodeId ?: "hub").toString() == "hub")
            List<String> chainIds = new ArrayList<String>()
            chainIds.add("hub")
            List<String> chainNames = new ArrayList<String>()
            chainNames.add("Hub")
            if (topIsIndirect) {
                chainNames.add("Mesh Repeater")
            }
            for (Map anc : ancestors) {
                chainIds.add(anc.id.toString())
                chainNames.add((anc.name ?: "Node #${anc.id}").toString())
            }
            int exactHops = ancestors.size() + 1 + (topIsIndirect ? 1 : 0)
            n.hopCount = exactHops
            n.parentChainIds = chainIds
            n.parentChain = chainNames
            n.parentChainText = chainNames.join(" \u2192 ")
            n.fullPathText = (chainNames + [devDisplay]).join(" \u2192 ")
        } else if (n.isIndirectMesh == true) {
            n.parentChainIds = ["hub"]
            n.parentChain = ["Hub", "Mesh Repeater"]
            n.parentChainText = "Hub \u2192 Mesh Repeater"
            n.fullPathText = "Hub \u2192 Mesh Repeater \u2192 ${devDisplay}"
        } else {
            n.parentChainIds = ["hub"]
            n.parentChain = ["Hub"]
            String qual = (n.parentLabel ?: "Direct").toString()
            if (qual == "Direct Neighbor (1-Hop)") qual = "Direct Neighbor"
            else if (qual == "Direct Hub Child (1-Hop)") qual = "Direct Child"
            else if (qual == "Hub (Direct)") qual = "Direct"
            n.parentChainText = "Hub (${qual})"
            n.fullPathText = "Hub \u2192 ${devDisplay} (${qual})"
        }

        String pId = (n.parentNodeId ?: "hub").toString()
        String edgeQuality = "good"
        if (n.isOffline) edgeQuality = "offline"
        else if (n.isCritRf) edgeQuality = "critical"
        else if (n.isWeakRf || n.isAsymmetric) edgeQuality = "weak"
        else if (n.protocol in ["zigbee", "zwave"] && n.lqi != null && (n.lqi as Integer) >= 180) edgeQuality = "strong"

        edges.add([
            source  : pId,
            target  : n.id,
            protocol: n.protocol,
            quality : edgeQuality,
            logical : !(n.protocol in ["zigbee", "zwave"]),
            indirect: (n.isIndirectMesh == true),
            lqi     : n.lqi,
            rssi    : n.rssi,
            inCost  : n.inCost,
            outCost : n.outCost,
            hops    : n.hopCount
        ])
    }

    putCachedLoopbackEntry("directOrFreshRouteIds", directOrFreshRouteIds, nowMs)
    if (learnedRoutesDirty) {
        state.learnedRoutes = learnedRoutes
    }

    // Evaluate Re-Pair & Repeater Connectivity Upgrade Recommendations
    Map<String, List<Map>> strongRepeatersByProto = [zigbee: [], zwave: []]
    int minStrongRepeaterLqi = Math.max(weakLqiThr + 25, 155)
    for (Map r : nodes) {
        String rp = (r.protocol ?: "").toString()
        if (!(rp in ["zigbee", "zwave"])) continue
        if (r.role != "router") continue
        if (r.isOffline == true || r.isCritRf == true || r.isWeakRf == true || r.isAsymmetric == true) continue
        Integer rlqi = r.lqi as Integer
        if (rlqi == null || rlqi < minStrongRepeaterLqi) continue
        strongRepeatersByProto[rp].add(r)
    }
    strongRepeatersByProto.each { String protoKey, List<Map> repList ->
        repList.sort { Map a, Map b ->
            int sa = ((a.lqi as Integer) ?: 0) + (((a.hopCount as Integer) ?: 1) == 1 ? 12 : 0) - (((a.outCost as Integer) ?: 1) * 3)
            int sb = ((b.lqi as Integer) ?: 0) + (((b.hopCount as Integer) ?: 1) == 1 ? 12 : 0) - (((b.outCost as Integer) ?: 1) * 3)
            int c = sb <=> sa
            return (c != 0) ? c : (nordicSortKey(a.name) <=> nordicSortKey(b.name))
        }
    }

    for (Map n : nodes) {
        n.repairRecommended = false
        n.repairGainLqi = 0
        n.repairGainText = ""
        n.repairViaText = ""
        n.repairCandidates = []

        String np = (n.protocol ?: "").toString()
        if (!(np in ["zigbee", "zwave"])) continue
        // Mains-powered Zigbee routers dynamically recalculate mesh routes via link-status/MTOR; only recommend manual re-pairing for sleepy end-devices or dropped/offline routers
        if (np == "zigbee" && n.role == "router" && n.isOffline != true) continue
        List<Map> pool = strongRepeatersByProto[np] ?: []
        if (pool.isEmpty()) continue

        String nid = n.id.toString()
        String pid = (n.parentNodeId ?: "hub").toString()
        Map pNode = (pid != "hub") ? nodeById.get(pid) : null
        String nRoom = (n.room ?: "").toString().trim()

        List<Map> sameRoomCands = []
        List<Map> otherMeshCands = []
        for (Map cand : pool) {
            String cid = cand.id.toString()
            if (cid == nid || cid == pid) continue
            if ((cand.parentNodeId ?: "hub").toString() == nid) continue
            String cRoom = (cand.room ?: "").toString().trim()
            if (nRoom && cRoom && nRoom.equalsIgnoreCase(cRoom)) {
                sameRoomCands.add(cand)
            } else {
                otherMeshCands.add(cand)
            }
        }
        sameRoomCands.sort { Map a, Map b ->
            int c = ((b.lqi as Integer) ?: 0) <=> ((a.lqi as Integer) ?: 0)
            return (c != 0) ? c : (nordicSortKey(a.name) <=> nordicSortKey(b.name))
        }

        List<Map> ranked = new ArrayList<Map>()
        ranked.addAll(sameRoomCands)
        for (Map oc : otherMeshCands) {
            if (ranked.size() >= 3) break
            ranked.add(oc)
        }
        if (ranked.size() > 3) ranked = ranked.subList(0, 3)
        if (ranked.isEmpty()) continue

        Map bestCand = ranked[0]
        int bestLqi = (bestCand.lqi as Integer) ?: 180
        Integer curLqi = n.lqi as Integer
        Integer parLqi = pNode?.lqi as Integer
        boolean parentDegraded = (pNode != null) && (pNode.isOffline == true || pNode.isCritRf == true || pNode.isWeakRf == true || pNode.isAsymmetric == true)
        boolean bestIsSameRoom = !sameRoomCands.isEmpty() && (sameRoomCands[0].id == bestCand.id)
        boolean isDirectEndDevice = (np == "zigbee" && n.role == "end_device" && pid == "hub" && ((n.hopCount as Integer) ?: 1) == 1 && n.isIndirectMesh != true)

        boolean recommend = false
        int gainLqi = 0
        String gainText = ""

        if (n.isOffline == true) {
            recommend = true
            gainLqi = (curLqi != null) ? Math.max(25, bestLqi - curLqi) : 0
            gainText = (curLqi != null && gainLqi > 0)
                ? "Restore silent link & gain up to +${gainLqi} LQI (LQI ${curLqi} -> ~LQI ${bestLqi})"
                : "Restore silent RF connection via ~LQI ${bestLqi} repeater"
        } else if (n.isCritRf == true || n.isWeakRf == true || n.isAsymmetric == true) {
            int rawDelta = (curLqi != null) ? (bestLqi - curLqi) : 50
            if (rawDelta >= 22 || n.isAsymmetric == true) {
                recommend = true
                gainLqi = Math.max(0, rawDelta)
                if (n.isAsymmetric == true && gainLqi < 22) {
                    gainText = "Fix asymmetric link cost (in ${n.inCost}/out ${n.outCost}) via ~LQI ${bestLqi} repeater"
                } else {
                    gainText = "+${gainLqi} LQI potential (${curLqi != null ? 'LQI ' + curLqi : 'weak RF'} -> ~LQI ${bestLqi}${n.isAsymmetric == true ? ', fixing asymmetric cost' : ''})"
                }
            }
        } else if (parentDegraded) {
            int pDelta = (parLqi != null) ? (bestLqi - parLqi) : 55
            if (pDelta >= 28) {
                recommend = true
                gainLqi = Math.max(0, pDelta)
                gainText = "Bypass weak parent ${pNode.name} (${parLqi != null ? 'LQI ' + parLqi : 'degraded'}) for +${gainLqi} LQI stronger backbone (~LQI ${bestLqi})"
            }
        } else if (isDirectEndDevice && curLqi != null && curLqi < (weakLqiThr + 15) && bestIsSameRoom && (bestLqi - curLqi) >= 35) {
            recommend = true
            gainLqi = bestLqi - curLqi
            gainText = "Move off direct hub link (LQI ${curLqi}) to same-room repeater (~LQI ${bestLqi}, +${gainLqi} LQI)"
        }

        if (recommend && showRepairRecs) {
            List<Map> candDtos = ranked.collect { Map rc ->
                String rRm = (rc.room ?: "").toString().trim()
                [
                    id      : rc.id.toString(),
                    name    : (rc.name ?: "Repeater").toString(),
                    room    : rRm,
                    lqi     : (rc.lqi as Integer) ?: 0,
                    sameRoom: (nRoom && rRm && nRoom.equalsIgnoreCase(rRm))
                ]
            }
            List<String> topViaParts = candDtos.take(2).collect { Map cd ->
                "${cd.name}${cd.room ? ' (' + cd.room + ', LQI ' + cd.lqi + ')' : ' (LQI ' + cd.lqi + ')'}"
            }
            n.repairRecommended = true
            n.repairGainLqi = gainLqi
            n.repairGainText = gainText
            n.repairViaText = topViaParts.join(" or ")
            n.repairCandidates = candDtos
        }
    }

    int healthyCnt = nodes.count { it.status == "healthy" }
    int weakCnt = nodes.count { it.isWeakRf == true || it.isCritRf == true }
    int critCnt = nodes.count { it.isCritRf == true }
    int asymCnt = nodes.count { it.isAsymmetric == true }
    int offlineCnt = nodes.count { it.isOffline == true }
    int repairCnt = nodes.count { it.repairRecommended == true }
    int routerCnt = nodes.count { it.role == "router" }

    Map radios = buildRadioSummaryMap(hubData, zbDetails, zwDetails, matDetails, thrDetails, protoCounts)
    List<String> sortedRooms = roomsSet.toList().sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }

    Map authEntry = getCachedLoopbackEntry("loopbackAuthBlocked")?.data as Map
    Boolean loopbackBlocked = (authEntry?.blocked == true)
    Map refreshMeta = getCachedLoopbackEntry("lastRefreshMeta")
    Long lastRefreshMs = (refreshMeta?.time instanceof Number) ? ((Number) refreshMeta.time).longValue() : null

    String hubName = "Hubitat Hub"
    try { hubName = (location?.hub?.name ?: hubData?.name ?: location?.name ?: "Hubitat Hub").toString().trim() } catch (Exception ignored) {}
    String hubModel = (hubData?.model ?: hubData?.hubModel ?: "").toString().trim()
    String hubFw = (hubData?.version ?: hubData?.firmwareVersion ?: "").toString().trim()
    String localIp = ""
    try { localIp = (location?.hub?.localIP ?: "").toString().trim() } catch (Exception ignored) {}

    for (Map ln : nodes) {
        ln.hubId = "hub"
        ln.hubName = hubName
        if (ln.parentChainText instanceof String && ((String) ln.parentChainText).startsWith("Hub") && hasFederatedPeers) {
            ln.parentChainText = hubName + ((String) ln.parentChainText).substring(3)
        }
        if (ln.fullPathText instanceof String && ((String) ln.fullPathText).startsWith("Hub ") && hasFederatedPeers) {
            ln.fullPathText = hubName + ((String) ln.fullPathText).substring(3)
        }
    }

    int localNodeCount = nodes.size()
    List<Map> hubsList = [
        [
            id       : "hub",
            name     : hubName,
            model    : hubModel,
            firmware : hubFw,
            ip       : localIp,
            isLocal  : true,
            online   : true,
            nodeCount: localNodeCount
        ]
    ]
    List<Map> hubLinks = []

    for (Map pt : peerTargets) {
        String pKey = pt.key.toString()
        String pHubId = pt.hubId.toString()
        Map cachedPeer = getCachedLoopbackEntry("peerHub_${pKey}")?.data as Map
        if (cachedPeer?.ok == true) {
            Map rHubMeta = (cachedPeer.hub instanceof Map) ? (Map) cachedPeer.hub : [:]
            String rHubName = (rHubMeta.name ?: "Hub (${pt.host})").toString().trim()
            List<Map> rawRemoteNodes = (cachedPeer.nodes instanceof List) ? (List<Map>) cachedPeer.nodes : []
            Map<String, String> idRemap = new LinkedHashMap<String, String>()
            for (Map rn : rawRemoteNodes) {
                if (rn?.id == null) continue
                String origId = rn.id.toString()
                if ((rn.protocol ?: "").toString() == "hubmesh") continue
                idRemap.put(origId, "${pKey}_${origId}")
            }
            int importedForHub = 0
            for (Map rn : rawRemoteNodes) {
                if (rn?.id == null) continue
                String origId = rn.id.toString()
                String newId = idRemap.get(origId)
                if (!newId) continue
                Map copyN = new LinkedHashMap(rn)
                copyN.id = newId
                copyN.origDeviceId = origId
                copyN.hubId = pHubId
                copyN.hubName = rHubName
                copyN.isRemoteHubNode = true
                copyN.remoteDeviceUrl = "${pt.origin}/device/edit/${URLEncoder.encode(origId, 'UTF-8')}"

                String origParent = (rn.parentNodeId ?: "hub").toString()
                String mappedParent = (origParent == "hub") ? pHubId : (idRemap.get(origParent) ?: pHubId)
                copyN.parentNodeId = mappedParent

                if (rn.parentChainIds instanceof Collection) {
                    copyN.parentChainIds = ((Collection) rn.parentChainIds).collect { def cid ->
                        String cs = cid?.toString() ?: "hub"
                        (cs == "hub") ? pHubId : (idRemap.get(cs) ?: cs)
                    }
                } else {
                    copyN.parentChainIds = [pHubId]
                }
                if (copyN.parentChainText instanceof String) {
                    String pct = (String) copyN.parentChainText
                    if (pct.startsWith("Hub")) copyN.parentChainText = rHubName + pct.substring(3)
                }
                if (copyN.fullPathText instanceof String) {
                    String fpt = (String) copyN.fullPathText
                    if (fpt.startsWith("Hub ")) copyN.fullPathText = rHubName + fpt.substring(3)
                }
                if (!showRepairRecs) {
                    copyN.repairRecommended = false
                    copyN.repairGainLqi = 0
                    copyN.repairGainText = ""
                    copyN.repairViaText = ""
                    copyN.repairCandidates = []
                }

                String rRoom = (copyN.room ?: "").toString().trim()
                if (rRoom) roomsSet.add(rRoom)
                String rProto = (copyN.protocol ?: "lan").toString()
                protoCounts[rProto] = (protoCounts[rProto] ?: 0) + 1

                String eQual = "good"
                if (copyN.isOffline == true) eQual = "offline"
                else if (copyN.isCritRf == true) eQual = "critical"
                else if (copyN.isWeakRf == true || copyN.isAsymmetric == true) eQual = "weak"
                else if (rProto in ["zigbee", "zwave"] && copyN.lqi != null && (copyN.lqi as Integer) >= 180) eQual = "strong"

                nodes.add(copyN)
                edges.add([
                    source  : mappedParent,
                    target  : newId,
                    hubId   : pHubId,
                    protocol: rProto,
                    quality : eQual,
                    logical : !(rProto in ["zigbee", "zwave"]),
                    indirect: (copyN.isIndirectMesh == true),
                    lqi     : copyN.lqi,
                    rssi    : copyN.rssi,
                    inCost  : copyN.inCost,
                    outCost : copyN.outCost,
                    hops    : copyN.hopCount
                ])
                importedForHub++
            }
            hubsList.add([
                id       : pHubId,
                name     : rHubName,
                model    : (rHubMeta.model ?: "").toString(),
                firmware : (rHubMeta.firmware ?: "").toString(),
                ip       : pt.host,
                origin   : pt.origin,
                isLocal  : false,
                online   : true,
                nodeCount: importedForHub
            ])
            hubLinks.add([source: "hub", target: pHubId, online: true, ip: pt.host])
        } else {
            hubsList.add([
                id       : pHubId,
                name     : "Hub (${pt.host})",
                model    : "",
                firmware : "",
                ip       : pt.host,
                origin   : pt.origin,
                isLocal  : false,
                online   : false,
                error    : (cachedPeer?.error ?: "Connecting...").toString(),
                nodeCount: 0
            ])
            hubLinks.add([source: "hub", target: pHubId, online: false, ip: pt.host])
        }
    }

    if (hasFederatedPeers) {
        nodes.sort { Map a, Map b ->
            int cmp = nordicSortKey(a.name) <=> nordicSortKey(b.name)
            return (cmp != 0) ? cmp : ((a.id?.toString() ?: "") <=> (b.id?.toString() ?: ""))
        }
        healthyCnt = nodes.count { it.status == "healthy" }
        weakCnt = nodes.count { it.isWeakRf == true || it.isCritRf == true }
        critCnt = nodes.count { it.isCritRf == true }
        asymCnt = nodes.count { it.isAsymmetric == true }
        offlineCnt = nodes.count { it.isOffline == true }
        repairCnt = showRepairRecs ? nodes.count { it.repairRecommended == true } : 0
        routerCnt = nodes.count { it.role == "router" }
        sortedRooms = roomsSet.toList().sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
    }

    Boolean isFreshNow = (lastRefreshMs != null) && ((nowMs - lastRefreshMs) <= freshBudgetMs)
    String revBasis = memoInputKey + "||" + nodes.collect { Map n ->
        "${n.id}:${n.status}:${n.parentNodeId}:${n.childCount}:${n.lqi}:${n.rssi}:${n.inCost}:${n.outCost}:${n.messageCount}:${n.repairRecommended}"
    }.join(";")
    String snapshotRev = Integer.toHexString(revBasis.hashCode()) + "_" + (lastRefreshMs ?: 0L) + "_" + nodes.size()

    Map resultSnap = [
        ok                    : true,
        rev                   : snapshotRev,
        generatedAtMs         : nowMs,
        cacheWarm             : (lastRefreshMs != null),
        cacheFresh            : isFreshNow,
        lastRefreshMs         : lastRefreshMs,
        lastRefreshRel        : formatRelativeTime(lastRefreshMs, nowMs),
        loopbackAuthBlocked   : loopbackBlocked,
        hub                   : [
            id      : "hub",
            name    : hubName,
            model   : hubModel,
            firmware: hubFw,
            ip      : localIp
        ],
        hubs                  : hubsList,
        hubLinks              : hubLinks,
        radios                : radios,
        counts                : [
            total            : nodes.size(),
            hubs             : hubsList.size(),
            healthy          : healthyCnt,
            weakTotal        : weakCnt,
            criticalRf       : critCnt,
            asymmetric       : asymCnt,
            offline          : offlineCnt,
            repairRecommended: repairCnt,
            routers          : routerCnt,
            rooms            : sortedRooms.size(),
            zigbee           : protoCounts.zigbee ?: 0,
            zwave            : protoCounts.zwave ?: 0,
            matter           : protoCounts.matter ?: 0,
            lan              : protoCounts.lan ?: 0,
            hubmesh          : protoCounts.hubmesh ?: 0
        ],
        rooms                 : sortedRooms,
        thresholds            : [
            weakLqi            : weakLqiThr,
            criticalLqi        : critLqiThr,
            weakRssi           : weakRssiThr,
            asymmetricCostDelta: asymDeltaThr,
            staleHours         : staleHrs
        ],
        preferences           : [
            defaultMapLayout           : defLayoutPref,
            uiRefreshMode              : refreshModePref,
            enableBackgroundCollector  : collectorEnabled,
            backgroundCollectorInterval: collectorMins,
            enableEventRouteHarvest    : eventHarvestEnabled,
            collectorWarmupOnBoot      : warmupOnBootEnabled,
            learnedRouteRetentionDays  : retentionDays,
            learnedRoutesCount         : learnedRoutes.size(),
            autoHideDisabledRadios     : autoHidePref,
            includeVirtualDevices      : includeVirt,
            showRepairRecommendations  : showRepairRecs,
            excludeDisabledDevices     : excludeDis,
            peerHubCount               : peerTargets.size()
        ],
        excludedCount         : excludedCount,
        disabledExcludedCount : disabledExcludedCount,
        nodes                 : nodes,
        edges                 : edges
    ]
    if (SNAPSHOT_MEMO_CACHE.size() >= MAX_SNAPSHOT_MEMO_ENTRIES) {
        SNAPSHOT_MEMO_CACHE.clear()
    }
    SNAPSHOT_MEMO_CACHE.put(memoCacheKey, [
        inputKey : memoInputKey,
        builtAtMs: nowMs,
        snapshot : resultSnap
    ])
    return resultSnap
}

String readWrapperAttrCached(def devWrapper, String attrName) {
    if (devWrapper == null || !attrName) return null
    try {
        def v = devWrapper.currentValue(attrName)
        return (v != null) ? v.toString() : null
    } catch (Exception ignored) {
        return null
    }
}

List<Map> extractHubMeshPeers(def hubMeshRaw) {
    List<Map> out = []
    def list = null
    if (hubMeshRaw instanceof Map) {
        list = hubMeshRaw.hubs ?: hubMeshRaw.peers ?: hubMeshRaw.remoteHubs
    } else if (hubMeshRaw instanceof Collection) {
        list = hubMeshRaw
    }
    if (list instanceof Collection) {
        int idx = 1
        for (def p : list) {
            if (!(p instanceof Map)) continue
            String nm = (p.name ?: p.hubName ?: p.ip ?: "Remote Hub #${idx}").toString().trim()
            String uid = SAFE_UID_SANITIZE_PATTERN.matcher((p.uid ?: p.id ?: p.ip ?: "${idx}").toString()).replaceAll("_")
            out.add([
                id    : uid,
                name  : nm,
                ip    : (p.ip ?: p.address ?: "").toString().trim(),
                active: (p.active != false && p.offline != true)
            ])
            idx++
        }
    }
    return out
}

Map buildRadioSummaryMap(Map hubData, Map zbDetails, Map zwDetails, Map matDetails, Map thrDetails, Map protoCounts) {
    Map baseModel = (hubData?.baseModel instanceof Map) ? (Map) hubData.baseModel : hubData
    Boolean zbEnabled = true
    if (zbDetails?.networkState != null) {
        String ns = zbDetails.networkState.toString().toUpperCase()
        zbEnabled = !(ns.contains("OFF") || ns.contains("DISABLED") || ns.contains("DOWN"))
    } else if (baseModel?.zigbeeStatus != null) {
        // In /hub2/hubData baseModel, zigbeeStatus=="false" indicates enabled (not disabled) on some builds; prefer node count fallback
        zbEnabled = ((protoCounts?.zigbee ?: 0) > 0) || !baseModel.zigbeeStatus.toString().equalsIgnoreCase("disabled")
    }

    Boolean zwEnabled = false
    if (zwDetails?.enabled != null) {
        zwEnabled = (zwDetails.enabled == true)
    } else if (zwDetails?.status != null) {
        String zs = zwDetails.status.toString().toLowerCase()
        zwEnabled = !(zs.contains("disabled") || zs.contains("off"))
    } else if ((protoCounts?.zwave ?: 0) > 0) {
        zwEnabled = true
    }

    Boolean matEnabled = ((protoCounts?.matter ?: 0) > 0)

    return [
        zigbee : [
            enabled   : zbEnabled,
            healthy   : (zbDetails?.healthy != false),
            channel   : parseIntOrNull(zbDetails?.channel),
            powerLevel: parseIntOrNull(zbDetails?.powerLevel),
            panId     : (zbDetails?.panId ?: "").toString(),
            nodeCount : protoCounts?.zigbee ?: 0
        ],
        zwave  : [
            enabled  : zwEnabled,
            region   : (zwDetails?.region ?: "").toString(),
            nodeCount: protoCounts?.zwave ?: 0
        ],
        matter : [
            enabled  : matEnabled,
            nodeCount: protoCounts?.matter ?: 0
        ],
        lan    : [
            enabled  : true,
            nodeCount: protoCounts?.lan ?: 0
        ],
        hubmesh: [
            enabled  : ((protoCounts?.hubmesh ?: 0) > 0),
            nodeCount: protoCounts?.hubmesh ?: 0
        ]
    ]
}

Map buildNetworkBootstrapPayload() {
    return evaluateNetworkTopology()
}

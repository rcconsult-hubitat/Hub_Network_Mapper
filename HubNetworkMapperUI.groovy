library(
    name: "HubNetworkMapperUI",
    namespace: "rcHubNetworkMapper",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Canonical Hubitat UI2 / PrimeVue Main Page, Topbar, 3-Column KPI Grid, Interactive Topology Map Accordion, Sortable Routing DataTable, Standalone /map /fullscreen /svg Endpoints, and Config Page for Hub Network Mapper."
)

// ============================================================================
// SHARED UI2 PRIMEVUE HEAD, ANTI-FOUC CSS & PRELUDE
// ============================================================================

String getSharedBootstrapHeadLinks() {
    return """<meta name="referrer" content="same-origin"><link rel="stylesheet" href="/ui2/css/vue-hub2.min.css">"""
}

String getCriticalAntiFoucCss() {
    return getCachedStaticString("criticalAntiFoucCss") {
        '''
:root, [data-theme="light"], [data-hubitat-theme="light"] {
  --bg-primary: var(--surface-card, #ffffff);
  --surface-overlay-fb: var(--surface-overlay, var(--surface-card, #ffffff));
  --text-primary: var(--text-color, #212529);
  --text-secondary: var(--text-color-secondary, #6c757d);
  --border-color: var(--surface-border, #dee2e6);
  --th-sticky-bg: #f8f9fa;
  --th-sticky-hover-bg: #eef0f4;
  --th-sticky-sorted-bg: color-mix(in srgb, var(--primary-color, #3f51b5) 12%, #ffffff);
  --hnm-canvas-bg: #f8fafc;
  --hnm-grid-dot: rgba(100, 116, 139, 0.18);
}
[data-theme="dark"], [data-hubitat-theme="dark"] {
  --bg-primary: var(--surface-card, #1e1e24);
  --surface-overlay-fb: var(--surface-overlay, var(--surface-card, #1e1e24));
  --text-primary: var(--text-color, #dedede);
  --text-secondary: var(--text-color-secondary, #9ca3af);
  --border-color: var(--surface-border, #383842);
  --th-sticky-bg: #26262e;
  --th-sticky-hover-bg: #2f2f3a;
  --th-sticky-sorted-bg: color-mix(in srgb, var(--primary-color, #818cf8) 20%, #1e1e24);
  --hnm-canvas-bg: #18181f;
  --hnm-grid-dot: rgba(148, 163, 184, 0.16);
}
.mdl-card { min-height: unset !important; height: auto !important; background: transparent !important; border: none !important; box-shadow: none !important; padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; overflow: visible !important; }
.mdl-card__supporting-text, .mdl-grid:not(.rc-config-section-card) { padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
.page-content, .content, .mdl-layout__content { padding-top: 0 !important; margin-top: 0 !important; }
.mdl-cell, [class*="mdl-cell--"] { padding-left: 0 !important; padding-right: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
div[style*="pre-wrap"] { white-space: normal !important; }
.native-config-hidden, a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), button[name*="toConfigPage"], button[name*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), input[name*="toConfigPage"], .mdl-cell:has(a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn)):not(:has(#dataCollectionProxyCard)), .mdl-cell:has([name*="toConfigPage"]):not(:has(#dataCollectionProxyCard)), a[href*="mapPage"]:not(#openFullscreenMapBtn):not(#hnmExitFullscreenBtn), button[name*="toMapPage"], input[name*="toMapPage"], .mdl-cell:has(a[href*="mapPage"]:not(#openFullscreenMapBtn):not(#hnmExitFullscreenBtn)), .mdl-cell:has([name*="toMapPage"]), a[href$="/mainPage"]:not(#mapBackBtn):not(#rcBackToParentLink):not(#networkTable), button[name*="backToMainFromMap"], input[name*="backToMainFromMap"], .mdl-cell:has(a[href$="/mainPage"]:not(#mapBackBtn):not(#rcBackToParentLink)):not(:has(.rc-hub-topbar)):not(:has(#hnmMapPageRoot)), .mdl-cell:has([name*="backToMainFromMap"]):not(:has(.rc-hub-topbar)), .mdl-cell:has(.rc-seed-marker):not(:has(#dataCollectionProxyCard)), .mdl-cell:has(input[name*="devicePoolConfiguredFlag"]):not(:has(#dataCollectionProxyCard)), .mdl-card:has(.rc-seed-marker):not(:has(#dataCollectionProxyCard)) { display: none !important; visibility: hidden !important; height: 0 !important; margin: 0 !important; padding: 0 !important; }
div.capability, .mdl-cell.capability, .rc-config-section-card div.capability, .rc-config-section-card .mdl-cell.capability { position: fixed !important; left: -9999px !important; top: -9999px !important; width: 320px !important; height: 24px !important; opacity: 0 !important; pointer-events: none !important; z-index: -1 !important; }
.rc-help-popup { visibility: hidden; opacity: 0; pointer-events: none; position: absolute; }
.rc-modal-overlay:not(.rc-modal-open) { display: none !important; }
'''
    }
}

String renderParentPageHeadStyles() {
    String cssUrl = getStaticAssetApiUrl("parent_css")
    if (cssUrl) {
        return """${getSharedBootstrapHeadLinks()}<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}">"""
    }
    return """${getSharedBootstrapHeadLinks()}<style class="rc-theme-style">${getSharedCssBlock()}</style>"""
}

String getSharedCssBlock() {
    return getCachedStaticString("sharedCssBlock") {
        getCriticalAntiFoucCss() + "\n" + '''
a.p-button, a.p-button:hover, a.p-button:visited, .mdl-card a.p-button, .mdl-card a.p-button:hover, .mdl-card a.p-button:visited { text-decoration: none !important; }
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:hover,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:focus,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:active,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:visited,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button .p-button-icon {
  color: var(--hubitat-control-text, var(--text-color, var(--text-primary, #363636))) !important;
  text-decoration: none !important;
}
#divAppUISettings #rcBackToParentLink { color: var(--primary-color, #3f51b5) !important; background: transparent !important; border: none !important; box-shadow: none !important; text-decoration: none !important; display: inline-flex; align-items: center; justify-content: center; cursor: pointer; }
#divAppUISettings #rcBackToParentLink > i { pointer-events: none; }
.p-inputtext, .p-dropdown-label, .p-dropdown-item, .p-button, .p-component { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; }
input.p-inputtext { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.p-dropdown { cursor: pointer; user-select: none; display: inline-flex !important; align-items: center !important; position: relative; margin: 0 !important; box-sizing: border-box !important; vertical-align: middle; }
.p-dropdown .p-dropdown-label { flex: 1 1 auto; width: 1%; display: block !important; align-self: center !important; height: auto !important; margin: 0 !important; padding-right: 0 !important; border: 0 none !important; background: transparent !important; outline: none !important; box-shadow: none !important; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; cursor: pointer; line-height: 1.25 !important; }
.p-dropdown .p-dropdown-trigger { display: flex !important; align-items: center !important; justify-content: center !important; align-self: stretch !important; flex-shrink: 0; width: 2.5rem; margin: 0 !important; color: var(--text-secondary); }
.p-dropdown-panel { max-width: calc(100vw - 24px) !important; box-sizing: border-box; }
.p-dropdown-panel .p-dropdown-items { margin: 0 !important; padding: 0.25rem 0 !important; list-style-type: none !important; }
.p-dropdown-panel .p-dropdown-item { cursor: pointer; padding: 0.625rem 1rem; margin: 0; border: 0 none; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; line-height: 1.35; white-space: normal; word-break: break-word; overflow: visible; text-overflow: clip; }
.rc-pv-opt-inner { display: inline-flex; align-items: center; gap: 0.5rem; }
.rc-pv-opt-ico { font-size: 0.875rem; opacity: 0.82; width: 1rem; text-align: center; flex-shrink: 0; }
.rc-pv-dropdown-compact { height: 2.4rem !important; min-height: 2.4rem !important; width: auto !important; min-width: 156px !important; max-width: min(380px, 100%) !important; flex-shrink: 0; align-items: center !important; background: var(--bg-primary) !important; border: 1px solid var(--surface-border, var(--border-color)) !important; }
.rc-pv-dropdown-compact .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.875rem !important; font-size: 1rem !important; line-height: 1.25 !important; color: var(--text-color, var(--text-primary)) !important; }
.rc-pv-dropdown-compact .p-dropdown-trigger { width: 2rem !important; }
.rc-pv-dropdown-bulk { height: 2.4rem !important; min-height: 2.4rem !important; width: 100% !important; min-width: 118px !important; background: var(--bg-primary) !important; border: 1px solid var(--surface-border, var(--border-color)) !important; border-radius: 1.5rem !important; align-items: center !important; box-shadow: none !important; }
.rc-pv-dropdown-bulk .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.875rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 400 !important; line-height: 1.25 !important; color: var(--text-primary) !important; }
.rc-pv-dropdown-bulk .p-dropdown-trigger { width: 2rem !important; }
.rc-pv-dropdown-bulk.p-focus, .rc-pv-dropdown-bulk:focus-within { border-color: var(--primary-color, #3f51b5) !important; }
.rc-pv-dropdown-bulk.is-filled { border: 1.5px solid var(--primary-color, #3f51b5) !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)) !important; }
.p-inputswitch.p-inputswitch-fixed-width { flex-shrink: 0; }
.p-inputswitch.p-disabled { opacity: 0.5; pointer-events: none; cursor: not-allowed; }
.p-inputswitch .p-inputswitch-input { position: absolute; top: 0; left: 0; width: 100%; height: 100%; opacity: 0; z-index: 2; margin: 0; padding: 0; cursor: pointer; }
html body .p-inputswitch.p-highlight .p-inputswitch-slider { background: var(--primary-color, #3f51b5) !important; background-color: var(--primary-color, #3f51b5) !important; }
.rc-pv-switch-label { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; font-weight: 400; color: var(--text-primary); line-height: 1.4; }
.rc-help-trigger { position: relative; display: inline-flex; align-items: center; justify-content: center; color: var(--text-color-secondary, var(--text-secondary)); cursor: pointer; line-height: 1; outline: none; overflow: visible !important; margin-left: 0.375rem; transition: color 0.12s ease; }
.rc-help-trigger:hover, .rc-help-trigger:focus-visible, .rc-help-trigger.rc-help-open { color: var(--primary-color, #3f51b5); }
.rc-help-trigger.p-button { margin-left: 0; }
.rc-help-popup { visibility: hidden; opacity: 0; position: absolute; left: 0; bottom: calc(100% + 8px); width: 350px; max-width: calc(100vw - 24px); background-color: var(--surface-overlay-fb, var(--surface-card, #ffffff)); color: var(--text-color, var(--text-primary, #212529)); border: 1px solid var(--surface-border, var(--border-color, #dee2e6)); border-radius: var(--border-radius, 0.375rem); padding: 0.75rem 1rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 400; line-height: 1.45; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.16); z-index: 99999; pointer-events: none; transition: opacity 0.15s ease, visibility 0.15s ease; white-space: normal; text-align: left; }
.rc-topbar-help-popup { left: auto !important; right: 0 !important; bottom: auto !important; top: calc(100% + 8px) !important; width: 470px !important; max-width: calc(100vw - 24px) !important; }
html.rc-help-portal-ready .rc-help-popup { display: none !important; }
.rc-help-portal { position: fixed; z-index: 2147483000; background-color: var(--surface-overlay-fb, var(--surface-card, #ffffff)); color: var(--text-color, var(--text-primary, #212529)); border: 1px solid var(--surface-border, var(--border-color, #dee2e6)); border-radius: var(--border-radius, 0.375rem); padding: 0.75rem 1rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 400; line-height: 1.45; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.16); display: none; text-align: left; white-space: normal; pointer-events: auto; max-height: calc(100vh - 24px); overflow-y: auto; }
[data-theme="dark"] .rc-help-portal, [data-hubitat-theme="dark"] .rc-help-portal, [data-theme="dark"] .rc-help-popup, [data-hubitat-theme="dark"] .rc-help-popup { box-shadow: 0 4px 18px 0 rgba(0, 0, 0, 0.42); }
.rc-help-portal code, .rc-help-popup code { font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 0.8em; padding: 0.1rem 0.35rem; border-radius: 0.25rem; background: var(--surface-ground, rgba(128, 128, 128, 0.14)); border: 1px solid var(--surface-border, rgba(128, 128, 128, 0.22)); }
.rc-hub-topbar, .rc-hub-topbar-actions, .rc-hub-topbar .home-page-icon-button, #topGearConfigBtn, .rc-topbar-help-trigger { position: relative !important; z-index: 500 !important; pointer-events: auto !important; }
.rc-hub-topbar .home-page-icon-button > .p-button-icon, .rc-hub-topbar .home-page-icon-button > .p-button-label { pointer-events: none; }
.reliability-center:has(.rc-hub-topbar), .mdl-cell:has(.rc-hub-topbar) { position: relative !important; z-index: 500 !important; }
.mdl-cell:has(details.hubitat-accordion), .mdl-card:has(details.hubitat-accordion) { min-width: 0 !important; max-width: 100% !important; }
details.hubitat-accordion { overflow: visible; max-width: 100%; min-width: 0; }
details.hubitat-accordion > summary { cursor: pointer; padding: 1.25rem; user-select: none; outline: none; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.75rem; list-style: none !important; font-size: 1.25rem; font-weight: 700; color: var(--text-primary); }
details.hubitat-accordion > summary::-webkit-details-marker, details.hubitat-accordion > summary::marker { display: none !important; content: "" !important; }
details.hubitat-accordion[open] > summary { padding-bottom: 0.75rem; }
.hnm-static-card-header { padding: 1.25rem 1.25rem 0.75rem 1.25rem; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.75rem; font-size: 1.25rem; font-weight: 700; color: var(--text-primary); cursor: default; }
.rc-accordion-body { padding: 0 1.25rem 1.25rem 1.25rem; display: flex; flex-direction: column; gap: 0.75rem; width: 100%; min-width: 0; box-sizing: border-box; }
.hubitat-summary-right { display: flex; align-items: center; gap: 0.75rem; margin-left: auto; flex-wrap: wrap; }
.hubitat-accordion-icon { font-size: 0.875rem; color: var(--text-secondary); width: 1rem; text-align: center; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; transition: transform 0.18s ease; }
details.hubitat-accordion[open] > summary > .hubitat-accordion-icon, details.hubitat-accordion[open] > summary > .hubitat-summary-right > .hubitat-accordion-icon { transform: rotate(180deg); }
.reliability-healthy-icon { background-color: color-mix(in srgb, var(--green-500, #22c55e) 15%, transparent); color: var(--green-700, #15803d); }
[data-theme="dark"] .reliability-healthy-icon, [data-hubitat-theme="dark"] .reliability-healthy-icon { background-color: color-mix(in srgb, var(--green-400, #4ade80) 20%, transparent); color: var(--green-400, #4ade80); }
.rc-modal-overlay { position: fixed; inset: 0; height: 100%; width: 100%; left: 0; top: 0; display: none; align-items: center; justify-content: center; z-index: 100000; pointer-events: auto; background: rgba(15, 23, 42, 0.45); }
.rc-modal-overlay.rc-modal-open { display: flex !important; }
.rc-sensor-mini-btn { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; padding: 0 1rem !important; height: 2.4rem !important; min-height: 2.4rem !important; white-space: nowrap !important; width: auto !important; min-width: 0 !important; }
.rc-meta-pill { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 500; padding: 0.25rem 0.75rem; border-radius: 999px; white-space: nowrap; line-height: 1.25; border: 1px solid var(--surface-border, var(--border-color)); background: var(--surface-ground, rgba(128, 128, 128, 0.08)); color: var(--text-color, var(--text-primary)); max-width: none; box-sizing: border-box; }
.rc-meta-pill i { font-size: 0.875rem; line-height: 1; display: inline-flex; align-items: center; opacity: 0.85; flex-shrink: 0; }
.rc-meta-pill span { line-height: 1.25; }
.rc-meta-type { background: var(--highlight-bg, rgba(63, 81, 181, 0.12)); border-color: color-mix(in srgb, var(--primary-color, #3f51b5) 32%, transparent); color: var(--highlight-text-color, var(--primary-color, #3f51b5)); }
.rc-meta-room.is-unassigned { opacity: 0.62; font-style: italic; }
.rc-cfg-acc-badge, .rc-cfg-sub-badge, #hnmUrlsAccBadge, details.hubitat-accordion > summary .hubitat-summary-right .rc-meta-pill.is-wrapping-pill { max-width: 100%; white-space: normal; height: auto; border-radius: 0.75rem; word-break: break-word; text-align: center; }
details.hubitat-accordion > summary .hubitat-summary-right { max-width: 100%; min-width: 0; }
details.hubitat-accordion > summary .hubitat-summary-right .rc-meta-pill { max-width: 100%; height: auto; }
''' + "\n" + getNetworkMapperExtraCssBlock()
    }
}

String getNetworkMapperExtraCssBlock() {
    return '''
#dataCollectionProxyCard { flex-wrap: wrap; }
#dataCollectionProxyCard > .flex-1 { min-width: 140px; }
.hnm-kpi-clickable { cursor: pointer; transition: border-color 0.14s ease, background-color 0.14s ease; }
.hnm-kpi-clickable:hover { border-color: var(--primary-color, #3f51b5) !important; }
.hnm-kpi-clickable.is-kpi-active { border-color: var(--primary-color, #3f51b5) !important; box-shadow: inset 0 0 0 1px var(--primary-color, #3f51b5); }
.hnm-map-toolbar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.75rem; padding: 0.25rem 0; }
.hnm-proto-pills { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; }
.hnm-proto-btn { display: inline-flex; align-items: center; justify-content: center; gap: 0.375rem; height: 2.4rem; padding: 0 0.875rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color)); background: var(--bg-primary); color: var(--text-primary); font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 500; cursor: pointer; user-select: none; white-space: nowrap; transition: border-color 0.14s ease, background-color 0.14s ease, color 0.14s ease; }
.hnm-proto-btn:hover { border-color: var(--primary-color, #3f51b5); }
.hnm-proto-btn.is-active { background: color-mix(in srgb, var(--primary-color, #3f51b5) 14%, var(--bg-primary)); border-color: var(--primary-color, #3f51b5); color: var(--highlight-text-color, var(--primary-color, #3f51b5)); font-weight: 600; }
.hnm-proto-cnt { display: inline-flex; align-items: center; justify-content: center; padding: 0.125rem 0.5rem; border-radius: 999px; font-size: 0.75rem; font-weight: 600; background: var(--surface-ground, rgba(128, 128, 128, 0.14)); color: var(--text-secondary); }
.hnm-proto-btn.is-active .hnm-proto-cnt { background: color-mix(in srgb, var(--primary-color, #3f51b5) 22%, transparent); color: inherit; }
.hnm-canvas-stage { position: relative; width: 100%; height: calc(100vh - 432px); min-height: 480px; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background-color: var(--hnm-canvas-bg); background-image: radial-gradient(var(--hnm-grid-dot) 1px, transparent 1px); background-size: 20px 20px; overflow: hidden; user-select: none; box-sizing: border-box; }
.hnm-canvas-stage.is-fullscreen-stage { height: calc(100vh - 156px); min-height: 440px; }
.hnm-svg-viewport { width: 100%; height: 100%; display: block; cursor: grab; touch-action: none; }
.hnm-svg-viewport.is-panning { cursor: grabbing; }
.hnm-map-zoom-dock { position: absolute; right: 0.75rem; bottom: 0.75rem; display: flex; align-items: center; gap: 0.375rem; background: var(--surface-overlay-fb, var(--bg-primary)); border: 1px solid var(--surface-border, var(--border-color)); border-radius: 999px; padding: 0.25rem 0.375rem; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.14); z-index: 12; }
.hnm-zoom-icon-btn { min-width: 2rem; height: 2rem; padding: 0 0.5rem; border-radius: 999px; border: none; background: transparent; color: var(--text-primary); display: inline-flex; align-items: center; justify-content: center; cursor: pointer; user-select: none; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 600; }
.hnm-zoom-icon-btn:hover { background: var(--surface-hover, rgba(128, 128, 128, 0.12)); color: var(--primary-color, #3f51b5); }
.hnm-zoom-combo { position: relative; display: inline-flex; align-items: center; border: 1px solid var(--surface-border, var(--border-color)); border-radius: 999px; background: var(--surface-ground, rgba(128, 128, 128, 0.06)); height: 2rem; padding: 0 0.125rem 0 0.375rem; }
.hnm-zoom-combo:focus-within { border-color: var(--primary-color, #3f51b5); box-shadow: 0 0 0 2px color-mix(in srgb, var(--primary-color, #3f51b5) 18%, transparent); }
input.hnm-zoom-input { width: 3.125rem !important; height: 1.75rem !important; min-height: 0 !important; border: 0 !important; outline: none !important; background: transparent !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 0.875rem !important; font-weight: 600 !important; text-align: center !important; color: var(--text-primary) !important; padding: 0 !important; margin: 0 !important; box-shadow: none !important; }
.hnm-zoom-caret { width: 1.375rem; height: 1.375rem; border: 0; border-radius: 999px; background: transparent; color: var(--text-secondary); display: inline-flex; align-items: center; justify-content: center; cursor: pointer; user-select: none; font-size: 0.75rem; padding: 0; flex-shrink: 0; }
.hnm-zoom-caret:hover { background: var(--surface-hover, rgba(128, 128, 128, 0.14)); color: var(--text-primary); }
.hnm-zoom-menu { position: absolute; left: 50%; bottom: calc(100% + 0.5rem); transform: translateX(-50%); min-width: 5.25rem; background: var(--surface-overlay-fb, var(--bg-primary)); border: 1px solid var(--surface-border, var(--border-color)); border-radius: 0.5rem; box-shadow: 0 10px 26px rgba(0, 0, 0, 0.22); padding: 0.25rem; display: none; flex-direction: column; gap: 0.125rem; z-index: 30; }
.hnm-zoom-menu.is-open { display: flex; }
.hnm-zoom-opt { border: 0; background: transparent; color: var(--text-primary); font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 600; padding: 0.375rem 0.625rem; border-radius: 0.375rem; text-align: center; cursor: pointer; user-select: none; }
.hnm-zoom-opt:hover { background: var(--surface-hover, rgba(128, 128, 128, 0.12)); }
.hnm-zoom-opt.is-active { background: color-mix(in srgb, var(--primary-color, #3f51b5) 15%, transparent); color: var(--highlight-text-color, var(--primary-color, #3f51b5)); }
.hnm-map-legend { position: absolute; left: 0.75rem; bottom: 0.75rem; display: flex; flex-wrap: wrap; align-items: center; gap: 0.625rem; background: color-mix(in srgb, var(--surface-overlay-fb, var(--bg-primary)) 92%, transparent); border: 1px solid var(--surface-border, var(--border-color)); border-radius: 999px; padding: 0.375rem 0.875rem; font-size: 0.75rem; color: var(--text-secondary); z-index: 8; max-width: calc(100% - 210px); }
.hnm-leg-item { display: inline-flex; align-items: center; gap: 0.375rem; white-space: nowrap; }
.hnm-leg-dot { width: 0.625rem; height: 0.625rem; border-radius: 999px; display: inline-block; flex-shrink: 0; }
.hnm-leg-line { width: 1.125rem; height: 0; border-top: 2.5px solid currentColor; display: inline-block; flex-shrink: 0; }
.hnm-leg-line.is-dashed { border-top-style: dashed; }
.hnm-leg-repair-dot { width: 0.875rem; height: 0.875rem; border-radius: 999px; background: #0284c7; color: #ffffff; display: inline-flex; align-items: center; justify-content: center; font-size: 0.75rem; font-weight: 700; line-height: 1; flex-shrink: 0; }
.hnm-repair-pill { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 600; line-height: 1.25; padding: 0.25rem 0.75rem; border-radius: 999px; white-space: nowrap; background: color-mix(in srgb, #0284c7 15%, transparent); color: #0369a1; border: 1px solid color-mix(in srgb, #0284c7 34%, transparent); }
[data-theme="dark"] .hnm-repair-pill, [data-hubitat-theme="dark"] .hnm-repair-pill { color: #38bdf8; border-color: rgba(56, 189, 248, 0.36); }
.hnm-repair-callout { margin-top: 0.25rem; padding: 0.625rem 0.75rem; border-radius: 0.5rem; background: color-mix(in srgb, #0284c7 11%, var(--bg-primary)); border: 1px solid color-mix(in srgb, #0284c7 32%, var(--surface-border, var(--border-color))); display: flex; flex-direction: column; gap: 0.25rem; font-size: 0.875rem; line-height: 1.35; }
.hnm-repair-hdr { display: flex; align-items: center; gap: 0.375rem; font-weight: 700; color: #0369a1; }
[data-theme="dark"] .hnm-repair-hdr, [data-hubitat-theme="dark"] .hnm-repair-hdr { color: #38bdf8; }
.hnm-repair-note { font-size: 0.75rem; color: var(--text-secondary); line-height: 1.35; padding-top: 0.125rem; }
.hnm-rf-guide-box { margin-top: 0.25rem; padding: 0.5rem 0.625rem; border-radius: 0.5rem; background: var(--surface-ground, rgba(128, 128, 128, 0.08)); border: 1px solid var(--surface-border, var(--border-color)); display: flex; flex-direction: column; gap: 0.25rem; font-size: 0.75rem; line-height: 1.35; color: var(--text-secondary); }
.hnm-rf-guide-title { font-size: 0.75rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.03em; color: var(--text-primary); }
.hnm-rf-guide-row { display: flex; align-items: center; gap: 0.375rem; }
.hnm-rf-dot { width: 0.5rem; height: 0.5rem; border-radius: 999px; display: inline-block; flex-shrink: 0; }
.hnm-chain-pill { white-space: nowrap !important; text-align: left !important; justify-content: flex-start !important; line-height: 1.25 !important; flex-shrink: 0; }
.hnm-repair-callout .rc-meta-pill, .rc-help-portal .hnm-chain-pill, .rc-help-popup .hnm-chain-pill, .hnm-kv-box .hnm-chain-pill { max-width: 100% !important; white-space: normal !important; height: auto !important; border-radius: 0.75rem; flex-shrink: 1 !important; word-break: break-word; text-align: left !important; }
.hnm-leg-item[data-hover-html] { cursor: help; }
.hnm-hub-pills { display: none; flex-wrap: wrap; align-items: center; gap: 0.375rem; }
.hnm-hub-pills.is-visible { display: inline-flex; }
.hnm-svg-node { cursor: pointer; transition: opacity 0.15s ease; }
.hnm-svg-node.is-dimmed { opacity: 0.22; }
.hnm-svg-edge { transition: opacity 0.15s ease, stroke-width 0.15s ease; pointer-events: stroke; }
.hnm-svg-edge.is-dimmed { opacity: 0.12; }
.hnm-search-wrap { position: relative; display: inline-flex; align-items: center; min-width: 205px; max-width: 290px; flex: 1 1 215px; }
.hnm-search-wrap > i.hnm-search-ico { position: absolute; left: 0.875rem; color: var(--text-secondary); font-size: 0.875rem; pointer-events: none; z-index: 2; }
.hnm-search-wrap input.p-inputtext.hnm-search-input { padding: 0.375rem 2rem 0.375rem 2.25rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; width: 100% !important; box-sizing: border-box !important; }
.hnm-search-wrap input.p-inputtext.hnm-search-input:placeholder-shown { padding-right: 0.75rem !important; }
.hnm-table-scroll, #networkTableWrap.hnm-table-scroll { width: 100% !important; max-width: 100% !important; min-width: 0 !important; display: block !important; overflow-x: auto !important; box-sizing: border-box; background: var(--bg-primary); }
table.hnm-table.p-datatable-table { width: 100%; border-collapse: separate; border-spacing: 0; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; color: var(--text-primary); }
table.hnm-table.p-datatable-table thead th { text-align: left; font-weight: 600; font-size: 0.875rem; color: var(--text-primary); background: var(--th-sticky-bg); border-top: none !important; border-left: none !important; border-right: none !important; white-space: nowrap; user-select: none; }
table.hnm-table.p-datatable-table thead tr.hnm-col-hdr-row th { position: sticky; top: 0; z-index: 12; background: var(--th-sticky-bg); padding: 0.75rem 0.625rem 0.375rem 0.625rem; border-bottom: none !important; vertical-align: top; }
table.hnm-table.p-datatable-table thead tr.hnm-col-flt-row th { position: sticky; top: var(--hnm-hdr-r1-h, 42px); z-index: 11; background: var(--th-sticky-bg) !important; padding: 0.25rem 0.625rem 0.75rem 0.625rem; border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; font-weight: 400; cursor: default; vertical-align: middle; }
table.hnm-table.p-datatable-table thead th.rc-sortable-th { cursor: pointer; transition: background-color 0.12s ease, color 0.12s ease; }
table.hnm-table.p-datatable-table thead th.rc-sortable-th:hover { background: var(--th-sticky-hover-bg) !important; }
table.hnm-table.p-datatable-table thead th.rc-sortable-th.is-sorted { background: var(--th-sticky-sorted-bg) !important; color: var(--highlight-text-color, var(--primary-color, #3f51b5)); }
table.hnm-table.p-datatable-table thead th .rc-th-inner { display: inline-flex; align-items: center; gap: 0.5rem; width: 100%; }
table.hnm-table.p-datatable-table thead th .rc-sort-ico { font-size: 0.75rem; opacity: 0.55; margin-left: auto; flex-shrink: 0; }
table.hnm-table.p-datatable-table thead th.is-sorted .rc-sort-ico { opacity: 1; }
table.hnm-table.p-datatable-table tbody td { padding: 0.75rem 0.625rem; border-bottom: 1px solid var(--surface-border, var(--border-color)); border-left: none !important; border-right: none !important; vertical-align: middle; font-size: 1rem; white-space: nowrap; }
.hnm-pill-row { display: flex; align-items: center; flex-wrap: wrap !important; gap: 0.375rem; white-space: normal !important; vertical-align: middle; }
#networkTableWrap .rc-meta-pill, #networkTableWrap .hnm-status-pill, #networkTableWrap .hnm-repair-pill, #networkTableWrap .hnm-chain-pill, #networkTableWrap .hnm-dev-link { white-space: nowrap !important; flex-shrink: 0; }
table.hnm-table.p-datatable-table tbody tr:hover td { background: var(--surface-hover, rgba(128, 128, 128, 0.08)); }
table.hnm-table.p-datatable-table tbody tr.is-selected-node td { background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)); }
#networkTableWrap table.hnm-table.p-datatable-table thead tr.hnm-col-flt-row th:has(.hnm-hdr-in-wrap) { min-width: 184px !important; }
#networkTableWrap .hnm-hdr-in-wrap, .hnm-hdr-in-wrap { position: relative; display: inline-flex; align-items: center; width: max(100%, 168px); min-width: 168px !important; }
.hnm-hdr-in-ico { position: absolute; left: 0.875rem; font-size: 0.875rem; color: var(--text-secondary); pointer-events: none; z-index: 2; }
#networkTableWrap input.hnm-hdr-in, #networkTableWrap input.p-inputtext.hnm-hdr-in, input.hnm-hdr-in, input.p-inputtext.hnm-hdr-in { height: 2.4rem !important; min-height: 2.4rem !important; margin: 0 !important; padding: 0 2rem 0 2.25rem !important; line-height: 1.25 !important; box-sizing: border-box !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 400 !important; width: max(100%, 168px) !important; min-width: 168px !important; max-width: none !important; outline: none; }
#networkTableWrap input.hnm-hdr-in:placeholder-shown, input.hnm-hdr-in:placeholder-shown, input.p-inputtext.hnm-hdr-in:placeholder-shown { padding-right: 0.75rem !important; }
input.hnm-hdr-in:focus { border-color: var(--primary-color, #3f51b5) !important; }
input.hnm-hdr-in.is-filled { border: 1.5px solid var(--primary-color, #3f51b5) !important; font-weight: 600 !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)) !important; }
.hnm-hdr-clear-btn { position: absolute; right: 0.5rem; border: none !important; background: transparent !important; color: var(--text-secondary); cursor: pointer; padding: 0.25rem; display: none; align-items: center; justify-content: center; font-size: 0.875rem; z-index: 2; line-height: 1; }
.hnm-hdr-clear-btn:hover { color: var(--text-primary); }
.hnm-dev-link { border: none; background: transparent; padding: 0; margin: 0; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; font-weight: 600; color: var(--text-primary); cursor: pointer; text-align: left; display: inline-flex; align-items: center; gap: 0.5rem; }
.hnm-dev-link:hover { color: var(--primary-color, #3f51b5); text-decoration: underline; }
.hnm-status-pill { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 600; line-height: 1.25; padding: 0.25rem 0.75rem; border-radius: 999px; white-space: nowrap; max-width: none; box-sizing: border-box; border: 1px solid transparent; }
.hnm-status-pill.st-healthy { background: color-mix(in srgb, #16a34a 14%, transparent); color: #15803d; border-color: color-mix(in srgb, #16a34a 30%, transparent); }
.hnm-status-pill.st-weak, .hnm-status-pill.st-asymmetric { background: color-mix(in srgb, #d97706 15%, transparent); color: #b45309; border-color: color-mix(in srgb, #d97706 32%, transparent); }
.hnm-status-pill.st-critical, .hnm-status-pill.st-offline { background: color-mix(in srgb, #dc2626 15%, transparent); color: #b91c1c; border-color: color-mix(in srgb, #dc2626 32%, transparent); }
[data-theme="dark"] .hnm-status-pill.st-healthy, [data-hubitat-theme="dark"] .hnm-status-pill.st-healthy { color: #4ade80; border-color: rgba(74, 222, 128, 0.32); }
[data-theme="dark"] .hnm-status-pill.st-weak, [data-hubitat-theme="dark"] .hnm-status-pill.st-weak, [data-theme="dark"] .hnm-status-pill.st-asymmetric, [data-hubitat-theme="dark"] .hnm-status-pill.st-asymmetric { color: #fbbf24; border-color: rgba(251, 191, 36, 0.34); }
[data-theme="dark"] .hnm-status-pill.st-critical, [data-hubitat-theme="dark"] .hnm-status-pill.st-critical, [data-theme="dark"] .hnm-status-pill.st-offline, [data-hubitat-theme="dark"] .hnm-status-pill.st-offline { color: #f87171; border-color: rgba(248, 113, 113, 0.36); }
.hnm-refresh-btn-wrap { display: inline-flex; align-items: center; border-radius: 999px; }
.hnm-refresh-btn-wrap.is-hidden { display: none !important; }
.hnm-refresh-btn-wrap.is-disabled { cursor: not-allowed; }
.hnm-refresh-btn-wrap.is-disabled .hnm-manual-refresh-btn { opacity: 0.46; pointer-events: none; cursor: not-allowed; }
@keyframes hnmPendingBlink {
  0%, 100% { box-shadow: 0 0 0 0 rgba(217, 119, 6, 0.0); border-color: #d97706; background-color: color-mix(in srgb, #d97706 16%, var(--bg-primary)); color: #b45309; }
  50% { box-shadow: 0 0 0 4px rgba(217, 119, 6, 0.30); border-color: #f59e0b; background-color: color-mix(in srgb, #f59e0b 32%, var(--bg-primary)); color: #92400e; }
}
.hnm-manual-refresh-btn.is-pending-blink { animation: hnmPendingBlink 1.2s ease-in-out infinite; font-weight: 700 !important; cursor: pointer; }
[data-theme="dark"] .hnm-manual-refresh-btn.is-pending-blink, [data-hubitat-theme="dark"] .hnm-manual-refresh-btn.is-pending-blink { color: #fbbf24 !important; }
.hnm-modal-card { width: min(760px, calc(100vw - 24px)); max-height: calc(100vh - 32px); overflow-y: auto; background: var(--bg-primary); color: var(--text-primary); border: 1px solid var(--surface-border, var(--border-color)); border-radius: 0.75rem; box-shadow: 0 12px 36px rgba(0, 0, 0, 0.28); display: flex; flex-direction: column; }
.hnm-modal-hdr { padding: 1rem 1.25rem; border-bottom: 1px solid var(--surface-border, var(--border-color)); display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.75rem; }
.hnm-modal-title { font-size: 1.25rem; font-weight: 700; color: var(--text-primary); display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; }
.hnm-modal-body { padding: 1.25rem; display: flex; flex-direction: column; gap: 1rem; }
.hnm-kv-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(165px, 1fr)); gap: 0.75rem; }
.hnm-kv-box { padding: 0.75rem; border: 1px solid var(--surface-border, var(--border-color)); border-radius: 0.5rem; background: var(--surface-ground, rgba(128, 128, 128, 0.05)); display: flex; flex-direction: column; gap: 0.25rem; }
.hnm-kv-lbl { font-size: 0.75rem; font-weight: 600; text-transform: uppercase; color: var(--text-secondary); letter-spacing: 0.03em; }
.hnm-kv-val { font-size: 1rem; font-weight: 600; color: var(--text-primary); word-break: break-word; }
.hnm-pop-card { display: flex; flex-direction: column; gap: 0.5rem; font-size: 0.875rem; }
.hnm-pop-hdr { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.5rem; padding-bottom: 0.375rem; border-bottom: 1px solid var(--surface-border, var(--border-color)); }
.hnm-pop-title { font-size: 1rem; font-weight: 700; color: var(--text-primary); }
.hnm-pop-row { display: flex; align-items: center; justify-content: space-between; gap: 0.75rem; }
.hnm-pop-k { color: var(--text-secondary); }
.hnm-pop-v { font-weight: 600; color: var(--text-primary); text-align: right; }
.hnm-url-row { display: flex; align-items: center; gap: 0.5rem; width: 100%; }
.hnm-urls-fields { display: flex; flex-direction: column; gap: 1rem; width: 100%; }
.hnm-url-field { display: flex; flex-direction: column; gap: 0.375rem; width: 100%; }
input.hnm-param-url-input { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.75rem !important; min-height: 2.75rem !important; padding: 0.5rem 1rem !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--surface-ground, rgba(128, 128, 128, 0.05)) !important; color: var(--text-primary) !important; box-sizing: border-box !important; }
'''
}

String getSharedJsPrelude() {
    return getCachedStaticString("sharedJsPrelude") {
        '''
function escapeHtml(s){return s!==null&&s!==undefined?String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;").replace(/'/g,"&#039;"):"";}
function byId(id){return document.getElementById(id);}
function mkEl(t,c){var e=document.createElement(t);if(c)e.className=c;return e;}
function natCmp(a,b){return String(a||"").localeCompare(String(b||""),"da",{numeric:true,sensitivity:"base"});}
function isHnmDarkTheme(){var h=document.documentElement,b=document.body,dt=(h.getAttribute("data-theme")||h.getAttribute("data-hubitat-theme")||(b&&b.getAttribute("data-theme"))||"").toLowerCase();if(dt==="dark")return true;if(dt==="light")return false;try{var bg=window.getComputedStyle(b||h).backgroundColor||"",m=bg.match(/\\d+/g);if(m&&m.length>=3)return((0.299*Number(m[0]))+(0.587*Number(m[1]))+(0.114*Number(m[2])))<110;}catch(eT){}return false;}
function ensurePvOutsideListeners(){if(window._pvDropdownOutsideBound)return;window._pvDropdownOutsideBound=true;document.addEventListener("click",function(e){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(!dd.contains(e.target)&&(!dd._pvPanel||!dd._pvPanel.contains(e.target))&&dd._pvClose)dd._pvClose();});},true);document.addEventListener("keydown",function(e){var k=e&&(e.key||e.code||"");if(k==="Escape"||k==="Esc"||(e&&e.keyCode===27)){var openDds=document.querySelectorAll(".p-dropdown.p-overlay-open");if(openDds.length>0){e.preventDefault();e.stopPropagation();openDds.forEach(function(dd){if(dd._pvClose)dd._pvClose();});}}},true);window.addEventListener("resize",function(){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(dd._pvPosition)dd._pvPosition();});});window.addEventListener("scroll",function(e){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(dd._pvPanel&&e&&e.target&&dd._pvPanel.contains(e.target))return;if(dd._pvPosition)dd._pvPosition();});},true);}
window.initHubitatPrimeSwitches=function(rootEl){var root=rootEl||document;if(!window._pvSwitchFormFlushBound){window._pvSwitchFormFlushBound=true;document.addEventListener("submit",function(){document.querySelectorAll(".p-inputswitch").forEach(function(sw){if(sw._pvSyncState)sw._pvSyncState();});},true);}root.querySelectorAll("label.mdl-switch").forEach(function(swLabel){if(swLabel.closest&&swLabel.closest(".capability"))return;var cb=swLabel.querySelector('input[type="checkbox"]');if(!cb)return;var txtEl=swLabel.querySelector(".mdl-switch__label"),labelHtml=txtEl?txtEl.innerHTML:"",rowWrap=mkEl("div","flex align-items-center py-1"),isChecked=Boolean(cb.checked),isDisabled=Boolean(cb.disabled),pvSwitch=mkEl("div","p-inputswitch p-component p-inputswitch-fixed-width mr-3"+(isChecked?" p-highlight":"")+(isDisabled?" p-disabled":""));pvSwitch.setAttribute("data-pc-name","inputswitch");pvSwitch.setAttribute("data-pc-section","root");pvSwitch.style.position="relative";cb.classList.remove("mdl-switch__input");cb.classList.add("p-inputswitch-input");cb.setAttribute("role","switch");cb.setAttribute("aria-checked",isChecked?"true":"false");var slider=mkEl("span","p-inputswitch-slider");swLabel.parentNode.insertBefore(rowWrap,swLabel);swLabel.querySelectorAll('input[type="hidden"]').forEach(function(hid){rowWrap.appendChild(hid);});pvSwitch.appendChild(cb);pvSwitch.appendChild(slider);rowWrap.appendChild(pvSwitch);if(labelHtml){var newLbl=mkEl("label","ml-1 cursor-pointer pl-2 rc-pv-switch-label"+(isDisabled?" is-disabled":""));if(cb.id)newLbl.setAttribute("for",cb.id);newLbl.innerHTML=labelHtml;rowWrap.appendChild(newLbl);}swLabel.remove();});root.querySelectorAll(".p-inputswitch").forEach(function(pvSwitch){if(pvSwitch._pvSwitchBound||(pvSwitch.closest&&pvSwitch.closest(".rc-cfg-picker-box")))return;pvSwitch._pvSwitchBound=true;var cb=pvSwitch.querySelector('input[type="checkbox"]');if(!cb)return;function syncHiddenBoolInputs(checked){var rawNm=String(cb.getAttribute("name")||cb.getAttribute("id")||""),lbIdx=rawNm.indexOf("["),rbIdx=rawNm.lastIndexOf("]"),settingKey=(lbIdx>0&&rbIdx>lbIdx)?rawNm.substring(lbIdx+1,rbIdx):rawNm;if(!settingKey)return;var valStr=checked?"true":"false";document.querySelectorAll('input[type="hidden"][name="settings['+settingKey+']"],input[type="hidden"][name="'+settingKey+'"]').forEach(function(hid){hid.value=valStr;hid.setAttribute("value",valStr);});}function sync(){var c=Boolean(cb.checked),d=Boolean(cb.disabled);pvSwitch.classList.toggle("p-highlight",c);pvSwitch.classList.toggle("p-disabled",d);pvSwitch.setAttribute("data-p-highlight",c?"true":"false");cb.setAttribute("aria-checked",c?"true":"false");syncHiddenBoolInputs(c);}pvSwitch._pvSyncState=sync;cb.addEventListener("change",sync);cb.addEventListener("click",function(){setTimeout(sync,0);});sync();});};
window._rcPvChevronSvg='<svg width="14" height="14" viewBox="0 0 14 14" fill="none" xmlns="http://www.w3.org/2000/svg" class="p-icon p-dropdown-trigger-icon" aria-hidden="true"><path d="M7.017 10.4a.8.8 0 0 1-.56-.23L1.14 4.85a.75.75 0 0 1 1.13-1.1l4.75 4.72 4.75-4.72a.75.75 0 1 1 1.13 1.06L7.58 10.13a.8.8 0 0 1-.56.27Z" fill="currentColor"/></svg>';
window.initHubitatPrimeDropdowns=function(rootEl){var root=rootEl||document;ensurePvOutsideListeners();document.querySelectorAll(".p-dropdown-panel").forEach(function(p){if(p._pvOwnerSelect&&!document.body.contains(p._pvOwnerSelect)&&p.parentNode)p.parentNode.removeChild(p);});function renderOptContent(elTarget,opt){if(!opt){elTarget.textContent="";return;}var ico=opt.getAttribute?String(opt.getAttribute("data-icon")||"").trim():"",icls=opt.getAttribute?String(opt.getAttribute("data-icon-cls")||"").trim():"";if(ico&&/^[a-z0-9 -]+$/i.test(ico)){var clsOk=(icls&&/^[a-z0-9 _-]+$/i.test(icls))?(" "+icls):"";elTarget.innerHTML='<span class="rc-pv-opt-inner"><i class="fa-regular '+ico+clsOk+' rc-pv-opt-ico" aria-hidden="true"></i><span class="rc-pv-opt-txt">'+escapeHtml(opt.textContent||"")+"</span></span>";}else{elTarget.textContent=opt.textContent||"";}}root.querySelectorAll("select.rc-pv-select").forEach(function(sel){if(sel.multiple||sel.getAttribute("data-pv-skip")==="1")return;if(sel._pvDropdown){if(sel._pvSync)sel._pvSync();return;}var isCompact=sel.classList.contains("rc-pv-select-compact"),isHdr=sel.classList.contains("rc-pv-select-bulk"),sizeCls=isHdr?"rc-pv-dropdown-bulk":(isCompact?"rc-pv-dropdown-compact":"w-full"),dd=mkEl("div","p-dropdown p-component p-inputwrapper p-inputwrapper-filled border-round-3xl "+sizeCls),labelSpan=mkEl("span","p-dropdown-label p-inputtext"),triggerDiv=mkEl("div","p-dropdown-trigger"),panel=mkEl("div","p-dropdown-panel p-component"),itemsWrapper=mkEl("div","p-dropdown-items-wrapper"),ul=mkEl("ul","p-dropdown-items"),renderedSig="";dd.style.position="relative";labelSpan.setAttribute("tabindex","0");labelSpan.setAttribute("role","combobox");labelSpan.setAttribute("aria-haspopup","listbox");labelSpan.setAttribute("aria-expanded","false");if(sel.getAttribute("aria-label"))labelSpan.setAttribute("aria-label",sel.getAttribute("aria-label"));triggerDiv.innerHTML=window._rcPvChevronSvg;dd.appendChild(labelSpan);dd.appendChild(triggerDiv);panel.style.cssText="display:none;position:fixed;z-index:100025";panel._pvOwnerSelect=sel;itemsWrapper.style.cssText="max-height:260px;overflow-y:auto";ul.setAttribute("role","listbox");itemsWrapper.appendChild(ul);panel.appendChild(itemsWrapper);document.body.appendChild(panel);sel.classList.add("p-hidden-accessible");sel.style.display="none";sel.parentNode.insertBefore(dd,sel.nextSibling);sel._pvDropdown=dd;dd._pvPanel=panel;function getOptSig(){var parts=[];for(var i=0;i<sel.options.length;i++){var op=sel.options[i];parts.push(op.value+"::"+op.textContent+"::"+(op.getAttribute("data-icon")||""));}return parts.join("|");}function syncFromSelect(){var o=sel.options[sel.selectedIndex]||sel.options[0];renderOptContent(labelSpan,o);dd.classList.toggle("p-disabled",Boolean(sel.disabled));dd.classList.toggle("is-filled",sel.getAttribute("data-pv-unit")!=="1"&&(sel.classList.contains("is-filled")||(isHdr&&sel.value!==""&&sel.value!=="all")));if(dd.classList.contains("p-overlay-open")&&renderedSig!==getOptSig())rebuildItems();}function rebuildItems(){ul.innerHTML="";renderedSig=getOptSig();Array.prototype.forEach.call(sel.options,function(opt,idx){var isSel=(idx===sel.selectedIndex),li=mkEl("li","p-dropdown-item"+(isSel?" p-highlight":"")+(opt.disabled?" p-disabled":""));li.setAttribute("role","option");li.setAttribute("aria-selected",isSel?"true":"false");renderOptContent(li,opt);li.addEventListener("mousedown",function(e){e.preventDefault();});li.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(opt.disabled)return;var changed=(sel.selectedIndex!==idx||sel.value!==opt.value);closePanel();if(changed){sel.selectedIndex=idx;sel.value=opt.value;syncFromSelect();sel.dispatchEvent(new Event("change",{bubbles:true}));}else syncFromSelect();});ul.appendChild(li);});}function positionPanel(){var r=dd.getBoundingClientRect(),sb=window.innerHeight-r.bottom-12,sa=r.top-12,maxVw=Math.max(160,window.innerWidth-24),minW=Math.min(maxVw,isHdr?Math.max(r.width,150):Math.max(r.width,164));panel.style.minWidth=minW+"px";panel.style.maxWidth=maxVw+"px";var pw=Math.min(maxVw,Math.max(minW,panel.offsetWidth||0));panel.style.left=Math.max(12,Math.min(r.left,window.innerWidth-pw-12))+"px";if(sb<180&&sa>sb){panel.style.top="auto";panel.style.bottom=(window.innerHeight-r.top+4)+"px";}else{panel.style.bottom="auto";panel.style.top=(r.bottom+4)+"px";}}function openPanel(){if(sel.disabled)return;document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(o){if(o!==dd&&o._pvClose)o._pvClose();});rebuildItems();panel.style.display="block";dd.classList.add("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","true");positionPanel();}function closePanel(){panel.style.display="none";dd.classList.remove("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","false");}dd._pvClose=closePanel;dd._pvPosition=positionPanel;sel._pvSync=syncFromSelect;dd.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(dd.classList.contains("p-overlay-open"))closePanel();else openPanel();});labelSpan.addEventListener("keydown",function(e){if(e.key==="Enter"||e.key===" "||e.key==="ArrowDown"){e.preventDefault();if(!dd.classList.contains("p-overlay-open"))openPanel();}else if(e.key==="Escape")closePanel();});sel.addEventListener("change",syncFromSelect);syncFromSelect();});};
window.commitHubitatAppFormNow=function(appId,multiOverrides){if(!appId)return Promise.resolve(false);var targetId=String(appId);try{document.querySelectorAll(".p-inputswitch").forEach(function(sw){if(sw._pvSyncState)sw._pvSyncState();});var bp=new URLSearchParams(),form=byId("formApp")||document.querySelector('form[action*="/installedapp/"]')||document.querySelector("form"),fId=form?form.querySelector('input[name="id"]'):null;if(form&&form.tagName==="FORM"&&(!fId||String(fId.value)===targetId)){new FormData(form).forEach(function(v,k){if(typeof v==="string")bp.append(k,v);});}else{(form||document).querySelectorAll("input[name],select[name],textarea[name]").forEach(function(el){if(el.disabled||!el.name)return;if((el.type==="checkbox"||el.type==="radio")&&!el.checked)return;bp.append(el.name,String(el.value||""));});}if(multiOverrides&&typeof multiOverrides==="object"){var capTypes={allHubDevices:"capability.*",excludedHubDevices:"capability.*"};Object.keys(multiOverrides).forEach(function(k){var arr=multiOverrides[k];if(!Array.isArray(arr))return;bp.delete("settings["+k+"]");var clean=arr.map(function(id){return String(id||"").trim();}).filter(Boolean),hasMultiSel=Boolean(document.querySelector('select[multiple][name="settings['+k+']"]'));if(!bp.get(k+".type")&&capTypes[k])bp.set(k+".type",capTypes[k]);if(!bp.get(k+".multiple"))bp.set(k+".multiple","true");if(clean.length===0)bp.set("settings["+k+"]","");else if(hasMultiSel)clean.forEach(function(s){bp.append("settings["+k+"]",s);});else bp.set("settings["+k+"]",clean.join(","));});}bp.set("id",targetId);var nextBtn=form?form.querySelector('#btnNext,button[name="_action_next"],input[name="_action_next"]'):byId("btnNext"),updBtn=form?form.querySelector('#Done,button[name="_action_update"],input[name="_action_update"]'):byId("Done");if(nextBtn&&!updBtn){bp.delete("_action_update");bp.set(nextBtn.getAttribute("name")||"_action_next",nextBtn.getAttribute("value")||"Next");if(!bp.get("formAction"))bp.set("formAction","next");}else{if(!bp.get("formAction"))bp.set("formAction","update");if(!bp.get("_action_update"))bp.set("_action_update","Done");}return fetch("/installedapp/update/json",{method:"POST",credentials:"same-origin",headers:{"Accept":"application/json, text/javascript, */*; q=0.01","Content-Type":"application/x-www-form-urlencoded; charset=UTF-8","X-Requested-With":"XMLHttpRequest"},body:bp.toString()}).then(function(r){return Boolean(r&&r.ok&&(!r.redirected||!r.url||r.url.indexOf("/login")===-1));}).catch(function(err){if(typeof console!=="undefined"&&console.warn)console.warn("[Hub Network Mapper] Form commit failed:",err&&err.message?err.message:err);return false;});}catch(e){if(typeof console!=="undefined"&&console.warn)console.warn("[Hub Network Mapper] Form commit exception:",e&&e.message?e.message:e);return Promise.resolve(false);}};
window.bindRcHelpPopups=function(){if(window._rcHelpTriggersBound)return;window._rcHelpTriggersBound=true;document.documentElement.classList.add("rc-help-portal-ready");var portal=null,activeTrig=null,pinned=false,hideTimer=null,SEL=".rc-help-trigger,[data-hover-html]";function ensurePortal(){if(portal&&portal.parentNode)return portal;portal=byId("rcGlobalHelpPortal");if(!portal){portal=mkEl("div","rc-help-portal p-overlaypanel p-component surface-overlay border-1 surface-border border-round");portal.id="rcGlobalHelpPortal";portal.setAttribute("role","tooltip");document.body.appendChild(portal);}return portal;}function getHtml(t){if(!t)return null;var ah=t.getAttribute("data-hover-html");if(ah)return ah;var s=t.querySelector?t.querySelector(".rc-help-popup"):null;return s?s.innerHTML:null;}function posPortal(trig){var p=ensurePortal(),src=trig.querySelector?trig.querySelector(".rc-help-popup"):null,cw=Number(trig.getAttribute("data-help-width")||0),isTop=trig.classList&&trig.classList.contains("rc-topbar-help-trigger")||Boolean(src&&src.classList.contains("rc-topbar-help-popup")),maxW=cw>0?cw:(isTop?470:350);p.style.width=Math.min(maxW,Math.max(220,window.innerWidth-24))+"px";p.style.visibility="hidden";p.style.display="block";var pr=p.getBoundingClientRect(),tr=trig.getBoundingClientRect(),left=Math.max(12,Math.min(isTop?(tr.right-pr.width):tr.left,window.innerWidth-pr.width-12)),top;if(isTop){top=tr.bottom+8;if(top+pr.height>window.innerHeight-12)top=Math.max(12,window.innerHeight-pr.height-12);}else if(tr.top-pr.height-8>=12){top=tr.top-pr.height-8;}else{top=Math.min(Math.max(12,window.innerHeight-pr.height-12),tr.bottom+8);}p.style.left=Math.round(left)+"px";p.style.top=Math.round(top)+"px";p.style.visibility="visible";}function showHelp(trig,pinIt){if(!trig)return;var h=getHtml(trig);if(!h)return;clearTimeout(hideTimer);var p=ensurePortal();if(!pinIt&&activeTrig!==trig)pinned=false;if(activeTrig!==trig||p.style.display==="none")p.innerHTML=h;if(activeTrig&&activeTrig!==trig&&activeTrig.classList)activeTrig.classList.remove("rc-help-open");activeTrig=trig;if(pinIt&&trig.classList){pinned=true;trig.classList.add("rc-help-open");}posPortal(trig);}function hideHelp(){clearTimeout(hideTimer);if(activeTrig&&activeTrig.classList)activeTrig.classList.remove("rc-help-open");activeTrig=null;pinned=false;if(portal){portal.style.display="none";portal.innerHTML="";}}window.hideRcHelpPortal=hideHelp;function schedHide(){if(pinned)return;clearTimeout(hideTimer);hideTimer=setTimeout(hideHelp,130);}document.addEventListener("mouseover",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null,inP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(t)showHelp(t,false);else if(inP)clearTimeout(hideTimer);});document.addEventListener("mouseout",function(e){var fT=e.target&&e.target.closest?e.target.closest(SEL):null,fP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(!fT&&!fP)return;var rel=e.relatedTarget,tT=rel&&rel.closest?rel.closest(SEL):null,tP=rel&&rel.closest?rel.closest("#rcGlobalHelpPortal"):null;if(tT===activeTrig||tP)return;schedHide();});document.addEventListener("focusin",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null;if(t)showHelp(t,false);});document.addEventListener("focusout",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null;if(t)schedHide();});document.addEventListener("click",function(e){var trig=e.target&&e.target.closest?e.target.closest(".rc-help-trigger"):null,inP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(inP)return;if(trig){e.preventDefault();e.stopPropagation();if(activeTrig===trig&&pinned)hideHelp();else showHelp(trig,true);}else hideHelp();});document.addEventListener("keydown",function(e){if(e.key==="Escape")hideHelp();});window.addEventListener("scroll",function(e){if(!activeTrig||!portal||portal.style.display==="none")return;if(e&&e.target&&portal.contains(e.target))return;if(!document.body.contains(activeTrig)){hideHelp();return;}posPortal(activeTrig);},true);window.addEventListener("resize",function(){if(!activeTrig||!portal||portal.style.display==="none")return;if(!document.body.contains(activeTrig)){hideHelp();return;}posPortal(activeTrig);});};window.bindRcHelpPopups();
'''
    }
}

// ============================================================================
// MAIN PAGE, HEADER, 3-COLUMN KPI GRID & TOPOLOGY + TABLE CARDS
// ============================================================================

def handleRenderDashboardRedirect() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /dashboard")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    String parentMainHref = "/installedapp/configure/${app.id}/mainPage"
    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="referrer" content="same-origin">
<meta http-equiv="refresh" content="0;url=${parentMainHref}">
<title>Hub Network Mapper</title>
</head>
<body><p>Redirecting to <a href="${parentMainHref}" id="networkTable">Hub Network Mapper Main Page</a>...</p></body>
</html>""")
    return render(status: 200, contentType: "text/html; charset=utf-8", data: html)
}

Map mainPage(Map params = null) {
    debugLog("mainPage loaded.")
    Boolean oauthActive = ensureAccessToken()
    ensureInitialInstallDefaults()
    ensureBackgroundCollectorScheduled()
    ensureLoopbackFreshnessScheduled()
    ensureStaticPrewarmScheduled(1)

    Boolean inlinePoolSync = !isDevicePoolConfigured() || (params?.syncDevices?.toString() == "1")
    Map snap = evaluateNetworkTopology()

    dynamicPage(name: "mainPage", title: "", install: true, uninstall: true) {
        if (inlinePoolSync) {
            section {
                paragraph """${renderParentPageHeadStyles()}<div class="rc-seed-marker native-config-hidden" style="display:none!important;"></div>"""
                input "devicePoolConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
                DEVICE_POOL_CATALOG.each { Map cat ->
                    input(
                        name: cat.input as String,
                        type: cat.cap as String,
                        title: cat.title as String,
                        multiple: true,
                        required: false,
                        hideWhenEmpty: true,
                        width: 12
                    )
                }
            }
        }

        section {
            StringBuilder topHtml = new StringBuilder(16384)
            topHtml.append(renderAppHeaderOverview(!inlinePoolSync))
            if (!oauthActive) {
                topHtml.append(stripLibraryMarkers("""
<div class="reliability-center w-full"><div class="surface-card border-1 surface-border border-round-lg p-3 mb-3 flex align-items-center gap-3">
  <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-warning" aria-hidden="true"><i class="fa-regular fa-triangle-exclamation text-xl"></i></span>
  <div class="text-sm line-height-3"><strong>OAuth Setup Required:</strong> To enable live topology updates and dashboard embeds, go to <em>Developer Tools &rarr; Apps Code</em>, open <strong>Hub Network Mapper</strong>, click <strong>OAuth</strong> in the top toolbar, and click <strong>Update</strong>.</div>
</div></div>
"""))
            }
            topHtml.append(renderTopKpiCards(snap))
            paragraph topHtml.toString()

            href name: "toConfigPage",
                 title: "Network Map Settings",
                 page: "configPage",
                 description: ""

            href name: "toMapPage",
                 title: "Fullscreen Topology Map",
                 page: "mapPage",
                 description: ""

            paragraph renderMainPageTopologyAndTableHtml(snap, inlinePoolSync)
        }
    }
}

String renderAppHeaderOverview(Boolean includeHeadStyles = true) {
    String headBlock = includeHeadStyles ? renderParentPageHeadStyles() : ""
    return stripLibraryMarkers("""
${headBlock}
<div class="reliability-center w-full">
  <div class="rc-hub-topbar flex justify-content-end align-items-center mb-3">
    <div class="rc-hub-topbar-actions flex flex-wrap gap-2">
      <span class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0 rc-help-trigger rc-topbar-help-trigger" tabindex="0" aria-label="Overview &amp; Quick Guide" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-circle-question" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
        <span class="rc-help-popup rc-topbar-help-popup surface-card border-1 surface-border border-round-lg p-3">
          <span class="block font-semibold text-base text-900 mb-2">Overview &amp; Quick Guide</span>
          <span class="block text-sm text-600 line-height-3 mb-2">Explore your Hubitat hub&rsquo;s live Zigbee, Z-Wave, Matter/Thread, LAN/Virtual, and Hub Mesh topology with 100% read-only zero-radio-traffic diagnostics.</span>
          <ol class="mt-2 pt-2 pl-4 mb-0 text-sm text-900 line-height-3 border-top-1 surface-border">
            <li class="mb-1"><strong>Interactive Topology Views:</strong> Switch between <strong>Radial Rings</strong> (cross-room affinity star layout), <strong>Hierarchical Tree</strong>, and <strong>Room Clusters</strong> (Hubitat &amp; orphans in the center circle surrounded by per-room circles with strongest signal closest to Hub).</li>
            <li class="mb-1"><strong>RF Signal Scale &amp; Parent Chains:</strong> Hover any node, legend item, or device row to view its exact multi-hop <strong>Parent Chain</strong> (<code>Hub &rarr; Repeater 1 &rarr; Repeater 2 &hellip;</code>) and RF band thresholds: <strong>Strong</strong> (<code>LQI &ge; 180</code>), <strong>Good / Normal</strong> (<code>LQI 120&ndash;179</code>), <strong>Weak / Asymmetric</strong> (<code>LQI 70&ndash;119</code>, low RSSI, or cost mismatch), and <strong>Critical / Offline</strong> (<code>LQI &lt; 70</code> or silent).</li>
            <li class="mb-1"><strong>Smart Topology-Diff Refresh:</strong> In <strong>Auto</strong> mode, the graph only redraws when topology changes while hover/inspector metadata updates silently in place. In <strong>Manual</strong> mode, the toolbar <strong>Refresh</strong> button stays disabled until a pending topology update causes it to blink.</li>
            <li><strong>Dashboard Map Embeds:</strong> Open <strong>Fullscreen</strong> or copy parameterized <code>/fullscreen</code> and vector <code>/svg</code> map URLs from the bottom accordion for Hubitat Dashboards.</li>
          </ol>
        </span>
      </span>
      <a href="/hub/fileManager" target="_blank" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button app-button-link flex-shrink-0" title="Open Hubitat File Manager" aria-label="Open Hubitat File Manager" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-folder-tree" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
      </a>
      <button type="button" id="topGearConfigBtn" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0" title="Network Map Settings" aria-label="Network Map Settings" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-gear" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
      </button>
    </div>
  </div>
</div>
""")
}

String renderTopKpiCards(Map snap) {
    Map counts = (Map) (snap?.counts ?: [:])
    Map thr = (Map) (snap?.thresholds ?: [:])
    Map radios = (Map) (snap?.radios ?: [:])
    Map prefs = (Map) (snap?.preferences ?: [:])
    int total = (counts.total instanceof Number) ? ((Number) counts.total).intValue() : 0
    int healthyCnt = (counts.healthy instanceof Number) ? ((Number) counts.healthy).intValue() : 0
    int roomCnt = (counts.rooms instanceof Number) ? ((Number) counts.rooms).intValue() : 0
    int routerCnt = (counts.routers instanceof Number) ? ((Number) counts.routers).intValue() : 0
    int weakCnt = (counts.weakTotal instanceof Number) ? ((Number) counts.weakTotal).intValue() : 0
    int critCnt = (counts.criticalRf instanceof Number) ? ((Number) counts.criticalRf).intValue() : 0
    int asymCnt = (counts.asymmetric instanceof Number) ? ((Number) counts.asymmetric).intValue() : 0
    Boolean showRepairRecs = (prefs.showRepairRecommendations != false)
    int repairCnt = (showRepairRecs && counts.repairRecommended instanceof Number) ? ((Number) counts.repairRecommended).intValue() : 0
    int hubCnt = (counts.hubs instanceof Number) ? ((Number) counts.hubs).intValue() : 1
    int offlineCnt = (counts.offline instanceof Number) ? ((Number) counts.offline).intValue() : 0
    int staleHrs = (thr.staleHours instanceof Number) ? ((Number) thr.staleHours).intValue() : 24
    int weakLqi = (thr.weakLqi instanceof Number) ? ((Number) thr.weakLqi).intValue() : 120
    int critLqi = (thr.criticalLqi instanceof Number) ? ((Number) thr.criticalLqi).intValue() : 70
    int excludedCnt = (snap?.excludedCount instanceof Number) ? ((Number) snap.excludedCount).intValue() : 0

    String weakBadgeCls = (critCnt > 0) ? "p-tag p-tag-danger" : ((weakCnt > 0) ? "p-tag p-tag-warning" : "reliability-healthy-icon")
    String weakSub = (weakCnt == 0)
        ? (repairCnt > 0 ? "All LQI &ge; ${weakLqi} &middot; ${repairCnt} re-pair upgrade${repairCnt == 1 ? '' : 's'}" : "All radio links LQI &ge; ${weakLqi}")
        : "${critCnt} critical &middot; ${Math.max(0, weakCnt - critCnt)} weak${asymCnt > 0 ? ' (' + asymCnt + ' asym)' : ''}${repairCnt > 0 ? ' &middot; ' + repairCnt + ' re-pair' : ''}"

    String offBadgeCls = (offlineCnt > 0) ? "p-tag p-tag-warning" : "reliability-healthy-icon"
    String offIconCls = (offlineCnt > 0) ? "fa-triangle-exclamation" : "fa-circle-check"
    String offSub = (offlineCnt == 0)
        ? "All nodes active within ${staleHrs}h"
        : "${offlineCnt} silent &gt; ${staleHrs}h"

    Map zbR = (Map) (radios.zigbee ?: [:])
    String zbStatusTxt = (zbR.enabled == true)
        ? "Zigbee: Ch ${zbR.channel ?: '?'} &middot; Pwr ${zbR.powerLevel ?: '?'}${zbR.panId ? ' &middot; PAN ' + escapeHtml(zbR.panId.toString()) : ''}"
        : "Zigbee: Off"
    Map zwR = (Map) (radios.zwave ?: [:])
    String zwSpan = (zwR.enabled == true || prefs.autoHideDisabledRadios == false)
        ? """<span aria-hidden="true">&middot;</span><span id="statusZwaveTxt">Z-Wave: ${zwR.enabled == true ? 'Active (' + (zwR.nodeCount ?: 0) + ')' : 'Disabled'}</span>"""
        : ""
    Boolean collectorOn = (prefs.enableBackgroundCollector != false)
    int collectorMins = (prefs.backgroundCollectorInterval instanceof Number) ? ((Number) prefs.backgroundCollectorInterval).intValue() : 5
    String collectorTxt = collectorOn ? "Collector: ${collectorMins}m${prefs.enableEventRouteHarvest != false ? ' + events' : ''}" : "Collector: Off"
    String refreshModeTxt = "Refresh: ${(prefs.uiRefreshMode == 'manual') ? 'Manual' : 'Auto'} &middot; ${collectorTxt}"
    String exclSpan = (excludedCnt > 0) ? """<span aria-hidden="true">&middot;</span><span>${excludedCnt} excluded</span>""" : ""

    return stripLibraryMarkers("""
<div class="reliability-center w-full">
  <div class="grid mb-2">
    <div class="col-12 lg:col-4">
      <section id="dataCollectionProxyCard" class="hnm-kpi-clickable surface-card border-1 surface-border border-round-lg p-3 h-full flex flex-wrap align-items-center gap-3" title="Click to show all mapped network nodes">
        <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem reliability-healthy-icon" aria-hidden="true">
          <i class="fa-regular fa-diagram-project text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiTotalNodesCnt" class="text-2xl font-semibold">${total}</div>
          <div class="font-medium">Mapped nodes</div>
          <div id="kpiTotalNodesSub" class="text-sm text-600 mt-1">${hubCnt > 1 ? hubCnt + ' hubs &middot; ' : ''}${routerCnt} router${routerCnt == 1 ? '' : 's'} &middot; ${roomCnt} room${roomCnt == 1 ? '' : 's'} &middot; ${healthyCnt} healthy</div>
        </div>
        <button type="button" id="openConfigPageBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0">
          <span class="p-button-icon p-button-icon-left fa-regular fa-sliders-up"></span>
          <span class="p-button-label">Configure</span>
        </button>
      </section>
    </div>
    <div class="col-12 lg:col-4">
      <section id="kpiWeakRfCard" class="hnm-kpi-clickable surface-card border-1 surface-border border-round-lg p-3 h-full flex align-items-center gap-3" title="Click to filter Weak, Asymmetric, and Critical RF links">
        <span id="kpiWeakRfIconWrap" class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem ${weakBadgeCls}" aria-hidden="true">
          <i id="kpiWeakRfIcon" class="fa-regular fa-tower-broadcast text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiWeakRfCnt" class="text-2xl font-semibold">${weakCnt}</div>
          <div class="font-medium">Weak &amp; asymmetric RF</div>
          <div id="kpiWeakRfSub" class="text-sm text-600 mt-1">${weakSub}</div>
        </div>
      </section>
    </div>
    <div class="col-12 lg:col-4">
      <section id="kpiOfflineCard" class="hnm-kpi-clickable surface-card border-1 surface-border border-round-lg p-3 h-full flex align-items-center gap-3" title="Click to filter Offline or Silent nodes">
        <span id="kpiOfflineIconWrap" class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem ${offBadgeCls}" aria-hidden="true">
          <i id="kpiOfflineIcon" class="fa-regular ${offIconCls} text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiOfflineCnt" class="text-2xl font-semibold">${offlineCnt}</div>
          <div class="font-medium">Silent / offline</div>
          <div id="kpiOfflineSub" class="text-sm text-600 mt-1">${offSub}</div>
        </div>
      </section>
    </div>
  </div>
  <div class="flex flex-wrap align-items-center gap-2 text-sm text-600 mb-3" role="status">
    <span id="statusHubsWrap" class="align-items-center gap-2" style="${hubCnt > 1 ? 'display:inline-flex;' : 'display:none;'}"><span id="statusHubsTxt">Hubs: ${hubCnt}</span><span aria-hidden="true">&middot;</span></span>
    <span id="statusZigbeeRadioTxt">${zbStatusTxt}</span>
    ${zwSpan}
    <span aria-hidden="true">&middot;</span>
    <span id="statusRfBoundsTxt">Weak LQI &lt; ${weakLqi} &middot; Critical &lt; ${critLqi} &middot; Stale &gt; ${staleHrs}h</span>
    <span aria-hidden="true">&middot;</span>
    <span id="statusRefreshModeTxt">${refreshModeTxt}</span>
    ${exclSpan}
  </div>
</div>
""")
}

String renderMainPageTopologyAndTableHtml(Map snap, Boolean inlinePoolSync) {
    String rawTok = (state.accessToken ?: "").toString()
    String editorKeySafe = (state.editorKey ?: "").toString()
    String tokEnc = rawTok ? URLEncoder.encode(rawTok, "UTF-8") : ""
    String fullscreenHref = rawTok ? "/apps/api/${app.id}/map?access_token=${tokEnc}" : "/installedapp/configure/${app.id}/mapPage"
    List<Map> seedCatalogList = DEVICE_POOL_CATALOG.collect { [input: (it.input as String), cap: (it.cap as String)] }

    Map bootMap = [
        appId          : (app.id ?: "").toString(),
        appLabel       : app.getLabel() ?: "Hub Network Mapper",
        version        : APP_VERSION,
        apiBase        : "/apps/api/${app.id}",
        accessToken    : rawTok,
        editorKey      : editorKeySafe,
        inlinePoolSync : (inlinePoolSync == true),
        seedPoolCatalog: seedCatalogList,
        initialData    : snap
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountNetworkMapperMain_${STATIC_BUNDLE_VERSION}"
    String jsUrl = getStaticAssetApiUrl("parent_js")
    String scriptBlockHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){${getParentDashboardBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""

    String defLayout = getDefaultMapLayout()
    Boolean isManualRefresh = (getUiRefreshMode() == "manual")

    return stripLibraryMarkers("""
<details id="topologyMapAccordion" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion" open>
  <summary>
    <div class="hubitat-summary-left flex align-items-center">
      <span>Network Topology Map</span>
      <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question text-base"></i><span class="rc-help-popup">Interactive read-only network graph. Drag the background to pan, use the mouse wheel or zoom bar to zoom in 5% steps, drag any node to pin its custom position, hover any node for live RF metrics, or click a node to open its Node Inspector.</span></span>
    </div>
    <div class="hubitat-summary-right">
      <span id="hnmMapSummaryPill" class="rc-meta-pill">${snap?.counts?.total ?: 0} nodes</span>
      <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
    </div>
  </summary>
  <div class="rc-accordion-body">
    <div class="hnm-map-toolbar">
      <div class="flex flex-wrap align-items-center gap-2">
        <div id="hnmHubPills" class="hnm-hub-pills"></div>
        <div id="hnmProtocolPills" class="hnm-proto-pills"></div>
      </div>
      <div class="flex flex-wrap align-items-center gap-2">
        <div class="hnm-search-wrap">
          <i class="fa-regular fa-magnifying-glass hnm-search-ico"></i>
          <input type="text" id="hnmMapSearchInput" class="p-inputtext p-component hnm-search-input" placeholder="Find node or room...">
          <span role="button" tabindex="0" id="hnmMapSearchClearBtn" class="hnm-hdr-clear-btn" title="Clear search" aria-label="Clear search"><i class="fa-regular fa-xmark"></i></span>
        </div>
        <select id="hnmLayoutSelect" class="rc-pv-select rc-pv-select-compact" data-pv-unit="1" aria-label="Topology map layout">
          <option value="radial" data-icon="fa-bullseye"${defLayout == 'radial' ? ' selected' : ''}>Radial Rings</option>
          <option value="tree" data-icon="fa-sitemap"${defLayout == 'tree' ? ' selected' : ''}>Hierarchical Tree</option>
          <option value="rooms" data-icon="fa-bed-front"${defLayout == 'rooms' ? ' selected' : ''}>Room Clusters</option>
        </select>
        <span id="hnmManualRefreshWrap" class="hnm-refresh-btn-wrap${isManualRefresh ? ' is-disabled' : ' is-hidden'}" title="No pending topology updates">
          <span role="button" tabindex="0" id="hnmManualRefreshBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn hnm-manual-refresh-btn" aria-disabled="true">
            <span class="p-button-icon p-button-icon-left fa-regular fa-arrows-rotate"></span><span class="p-button-label">Refresh</span>
          </span>
        </span>
        <a href="${fullscreenHref}" target="_blank" id="openFullscreenMapBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn" title="Open standalone Fullscreen Topology Map">
          <span class="p-button-icon p-button-icon-left fa-regular fa-expand"></span><span class="p-button-label">Fullscreen</span>
        </a>
      </div>
    </div>

    <div id="hnmCanvasStage" class="hnm-canvas-stage">
      <svg id="hnmTopologySvg" class="hnm-svg-viewport" viewBox="0 0 1100 680" aria-label="Hub Network Topology Map"></svg>
      <div class="hnm-map-legend">
        <span class="hnm-leg-item" data-leg-tier="strong"><span class="hnm-leg-line" style="color:#16a34a;"></span>Strong (&ge;180)</span>
        <span class="hnm-leg-item" data-leg-tier="good"><span class="hnm-leg-line" style="color:#3f51b5;"></span>Good (Normal)</span>
        <span class="hnm-leg-item" data-leg-tier="weak"><span class="hnm-leg-line" style="color:#d97706;"></span>Weak / Asym</span>
        <span class="hnm-leg-item" data-leg-tier="critical"><span class="hnm-leg-line is-dashed" style="color:#dc2626;"></span>Critical / Offline</span>
        <span class="hnm-leg-item" data-leg-tier="repair"${isShowRepairRecommendationsEnabled() ? '' : ' style="display:none;"'}><span class="hnm-leg-repair-dot"><i class="fa-regular fa-arrow-up"></i></span>Re-pair upgrade</span>
      </div>
      <div class="hnm-map-zoom-dock">
        <span role="button" tabindex="0" id="hnmZoomOutBtn" class="hnm-zoom-icon-btn" title="Zoom Out (-5%)" aria-label="Zoom Out (-5%)"><i class="fa-regular fa-minus"></i></span>
        <div id="hnmZoomComboWrap" class="hnm-zoom-combo">
          <input id="hnmZoomPctInput" type="text" inputmode="numeric" class="hnm-zoom-input" value="100%" aria-label="Zoom percentage (50-200%)" title="Enter zoom (50-200%)">
          <span role="button" tabindex="0" id="hnmZoomPresetBtn" class="hnm-zoom-caret" title="Zoom Presets" aria-label="Zoom Presets" aria-expanded="false"><i class="fa-regular fa-chevron-up"></i></span>
          <div id="hnmZoomPresetMenu" class="hnm-zoom-menu" role="menu">
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="50">50%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="75">75%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="100">100%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="125">125%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="150">150%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="175">175%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="200">200%</span>
          </div>
        </div>
        <span role="button" tabindex="0" id="hnmZoomInBtn" class="hnm-zoom-icon-btn" title="Zoom In (+5%)" aria-label="Zoom In (+5%)"><i class="fa-regular fa-plus"></i></span>
        <span role="button" tabindex="0" id="hnmZoomFitBtn" class="hnm-zoom-icon-btn" title="Reset View">Fit</span>
      </div>
    </div>
  </div>
</details>

<details id="networkDevicesAccordion" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion" open>
  <summary>
    <div class="hubitat-summary-left flex align-items-center">
      <span>Network Devices &amp; Routing Table</span>
      <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question text-base"></i><span class="rc-help-popup">Sorted alphabetically by <strong>Device</strong> (<code>A&ndash;Z, &aelig;, &oslash;, &aring;</code>) by default. Filter inside any column header (supports LQI expressions like <code>&lt;120</code> or <code>180-255</code>), or click any device name to open its live Node Inspector.</span></span>
    </div>
    <div class="hubitat-summary-right">
      <span id="hnmTableSummaryPill" class="rc-meta-pill">${snap?.counts?.total ?: 0} nodes</span>
      <span role="button" tabindex="0" id="resetFiltersBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap cursor-pointer" title="Reset search, filters, and default alphabetical sort">
        <span class="p-button-icon p-button-icon-left fa-regular fa-filter-slash"></span><span class="p-button-label">Reset</span>
      </span>
      <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
    </div>
  </summary>
  <div class="rc-accordion-body">
    <div id="networkTableWrap" class="hnm-table-scroll p-datatable p-component p-datatable-sm p-datatable-hoverable-rows border-1 surface-border border-round-lg">
      <table id="networkTable" class="hnm-table p-datatable-table">
        <thead id="networkThead" class="p-datatable-thead"></thead>
        <tbody id="networkTbody" class="p-datatable-tbody"></tbody>
      </table>
    </div>
    <div class="flex flex-wrap align-items-center justify-content-between gap-2 px-1 text-sm text-600">
      <span id="hnmShowingCountTxt">Loading network topology...</span>
      <span id="hnmRefreshStatusTxt"></span>
    </div>
  </div>
</details>

<details id="urlsAccordion" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion">
  <summary>
    <div class="hubitat-summary-left flex align-items-center">
      <span>Fullscreen and SVG Image URLs</span>
      <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question text-base"></i><span class="rc-help-popup">Embed live topology views into any Hubitat Dashboard or external wall tablet. Parameterized URLs lock in your currently selected protocol, layout, and room filter; Compact URLs automatically follow your saved default layout in Settings.</span></span>
    </div>
    <div class="hubitat-summary-right">
      <span id="hnmUrlsAccBadge" class="rc-meta-pill">All Layers &middot; Radial Rings</span>
      <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
    </div>
  </summary>
  <div class="rc-accordion-body">
    <div class="hnm-urls-fields">
      <div class="hnm-url-field">
        <label for="hnmSvgFullUrlInput" class="font-semibold pl-1 flex align-items-center">
          <span>SVG URL (Full Parameters)</span>
          <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Standalone vector SVG image URL with your active protocol, layout, room filter, and theme embedded directly in the query string.</span></span>
        </label>
        <div class="flex align-items-center gap-2 w-full">
          <input type="text" id="hnmSvgFullUrlInput" class="p-inputtext p-component w-full border-round-3xl flex-1 hnm-param-url-input" readonly>
          <span role="button" tabindex="0" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hnm-copy-url-btn cursor-pointer" data-copy-target="hnmSvgFullUrlInput"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></span>
        </div>
      </div>
      <div class="hnm-url-field">
        <label for="hnmSvgCompactUrlInput" class="font-semibold pl-1 flex align-items-center">
          <span>Compact SVG URL (App ID #${app.id})</span>
          <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Short SVG image URL that uses your saved default layout automatically. Changes in Settings take effect immediately without changing this URL.</span></span>
        </label>
        <div class="flex align-items-center gap-2 w-full">
          <input type="text" id="hnmSvgCompactUrlInput" class="p-inputtext p-component w-full border-round-3xl flex-1 hnm-param-url-input" readonly>
          <span role="button" tabindex="0" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hnm-copy-url-btn cursor-pointer" data-copy-target="hnmSvgCompactUrlInput"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></span>
        </div>
      </div>
      <div class="hnm-url-field">
        <label for="hnmFsFullUrlInput" class="font-semibold pl-1 flex align-items-center">
          <span>Fullscreen URL (Full Parameters)</span>
          <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Interactive pan/zoom fullscreen topology map URL with your active protocol, layout, room filter, and theme embedded in the query string.</span></span>
        </label>
        <div class="flex align-items-center gap-2 w-full">
          <input type="text" id="hnmFsFullUrlInput" class="p-inputtext p-component w-full border-round-3xl flex-1 hnm-param-url-input" readonly>
          <span role="button" tabindex="0" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hnm-copy-url-btn cursor-pointer" data-copy-target="hnmFsFullUrlInput"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></span>
        </div>
      </div>
      <div class="hnm-url-field">
        <label for="hnmFsCompactUrlInput" class="font-semibold pl-1 flex align-items-center">
          <span>Fullscreen Compact URL (App ID #${app.id})</span>
          <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Short interactive fullscreen topology map URL tied to App ID #${app.id}.</span></span>
        </label>
        <div class="flex align-items-center gap-2 w-full">
          <input type="text" id="hnmFsCompactUrlInput" class="p-inputtext p-component w-full border-round-3xl flex-1 hnm-param-url-input" readonly>
          <span role="button" tabindex="0" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hnm-copy-url-btn cursor-pointer" data-copy-target="hnmFsCompactUrlInput"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></span>
        </div>
      </div>
    </div>
  </div>
</details>
${scriptBlockHtml}
""")
}

// ============================================================================
// SUB-PAGE mapPage + STANDALONE /map, /fullscreen, AND /svg ENDPOINTS
// ============================================================================

Map parseNetworkMapperQuerySpec(Map snap) {
    String proto = (params?.protocol ?: "all").toString().trim().toLowerCase()
    if (!(proto in ["all", "zigbee", "zwave", "matter", "lan", "hubmesh"])) proto = "all"
    String layout = (params?.layout ?: getDefaultMapLayout()).toString().trim().toLowerCase()
    if (!(layout in ["radial", "tree", "rooms"])) layout = getDefaultMapLayout()
    String hubFilter = (params?.hub ?: "all").toString().trim()
    if (hubFilter.length() > 48 || !(hubFilter ==~ /[A-Za-z0-9_-]+/)) hubFilter = "all"
    String qFilter = (params?.q ?: params?.search ?: "").toString().trim()
    if (qFilter.length() > 80) qFilter = qFilter.take(80)
    String statusFilter = (params?.status ?: "").toString().trim().toLowerCase()
    if (!(statusFilter in ["", "all", "repair", "healthy", "weak_any", "weak", "critical", "asymmetric", "offline"])) statusFilter = ""
    String roleFilter = (params?.role ?: "all").toString().trim().toLowerCase()
    if (!(roleFilter in ["all", "zb_router", "zb_end", "zwave", "matter", "lan", "hubmesh"])) roleFilter = "all"
    String routeFilter = (params?.route ?: "all").toString().trim()
    if (routeFilter.length() > 64 || !(routeFilter in ["all", "direct", "multihop"] || routeFilter.startsWith("via_"))) routeFilter = "all"
    String signalFilter = (params?.signal ?: "").toString().trim()
    if (signalFilter.length() > 32) signalFilter = signalFilter.take(32)
    String activityFilter = (params?.activity ?: "all").toString().trim().toLowerCase()
    if (!(activityFilter in ["all", "le_1", "le_6", "le_24", "gt_24", "offline"])) activityFilter = "all"
    String roomFilter = (params?.room ?: "").toString().trim()
    if (roomFilter.length() > 64) roomFilter = roomFilter.take(64)
    String highlightFilter = (params?.highlight ?: "").toString().trim()
    if (highlightFilter.length() > 80) highlightFilter = highlightFilter.take(80)
    boolean showTitle = (params?.title == null) || !(params.title.toString().trim().toLowerCase() in ["false", "0", "no"])
    String themeReq = (params?.theme ?: "auto").toString().trim().toLowerCase()
    if (!(themeReq in ["auto", "light", "dark"])) themeReq = "auto"
    boolean rawSvg = ((params?.raw ?: "").toString().trim().toLowerCase() in ["1", "true", "yes"]) ||
        ((params?.format ?: "").toString().trim().toLowerCase() == "svg")
    int refreshSec = 60
    if (params?.refresh != null && params.refresh.toString().trim() != "") {
        try {
            int rParsed = params.refresh.toString().trim().toInteger()
            refreshSec = (rParsed <= 0) ? 0 : Math.max(15, Math.min(3600, rParsed))
        } catch (Exception ignored) { refreshSec = 60 }
    }
    return [
        hub       : hubFilter,
        protocol  : proto,
        layout    : layout,
        q         : qFilter,
        status    : statusFilter,
        role      : roleFilter,
        route     : routeFilter,
        signal    : signalFilter,
        activity  : activityFilter,
        room      : roomFilter,
        highlight : highlightFilter,
        showTitle : showTitle,
        theme     : themeReq,
        rawSvg    : rawSvg,
        refresh   : refreshSec
    ]
}

Boolean matchesNumericExprGroovy(def valObj, String rawExpr) {
    String expr = (rawExpr ?: "").trim()
    if (!expr) return true
    String low = expr.toLowerCase()
    if (low in ["n/a", "none", "-"]) return (valObj == null)
    if (valObj == null) return false
    double num
    try { num = (valObj as BigDecimal).doubleValue() } catch (Exception ignored) { return false }
    Matcher rng = NUM_RANGE_EXPR_PATTERN.matcher(expr)
    if (rng.matches()) {
        double a = rng.group(1).toDouble()
        double b = rng.group(2).toDouble()
        return num >= Math.min(a, b) && num <= Math.max(a, b)
    }
    Matcher cmp = NUM_CMP_EXPR_PATTERN.matcher(expr)
    if (cmp.matches()) {
        String op = cmp.group(1)
        double t = cmp.group(2).toDouble()
        if (op == "<=") return num <= t
        if (op == ">=") return num >= t
        if (op == "<") return num < t
        if (op == ">") return num > t
        if (op == "!=") return num != t
        return num == t
    }
    if (NUM_PLAIN_EXPR_PATTERN.matcher(expr).matches()) {
        double exact = expr.toDouble()
        return num == exact || String.valueOf((int) Math.round(num)).startsWith(expr)
    }
    return false
}

Boolean matchesSvgNodeFilterSpec(Map n, Map spec, long nowMs, boolean showRepairRecs) {
    if (spec.hub && spec.hub != "all" && (n.hubId ?: "hub").toString() != spec.hub) return false
    if (spec.protocol && spec.protocol != "all" && n.protocol != spec.protocol) return false
    if (spec.q) {
        String ql = spec.q.toString().toLowerCase()
        String hay = "${n.name ?: ''} ${n.room ?: ''} ${n.shortId ?: ''} ${n.dni ?: ''} ${n.driver ?: ''} ${n.hubName ?: ''}".toLowerCase()
        if (!hay.contains(ql)) return false
    }
    if (spec.status && spec.status != "all") {
        if (spec.status == "repair") {
            if (!showRepairRecs || n.repairRecommended != true) return false
        } else if (spec.status == "weak_any") {
            if (n.isWeakRf != true && n.isCritRf != true && n.isAsymmetric != true) return false
        } else if ((n.status ?: "").toString() != spec.status) {
            return false
        }
    }
    if (spec.role && spec.role != "all") {
        if (spec.role == "zb_router" && !(n.protocol == "zigbee" && n.role == "router")) return false
        else if (spec.role == "zb_end" && !(n.protocol == "zigbee" && n.role != "router")) return false
        else if (spec.role in ["zwave", "matter", "lan", "hubmesh"] && n.protocol != spec.role) return false
    }
    if (spec.route && spec.route != "all") {
        String pid = (n.parentNodeId ?: "hub").toString()
        boolean isHubParent = (pid == "hub" || pid.startsWith("hub_"))
        int hops = (n.hopCount instanceof Number) ? ((Number) n.hopCount).intValue() : 1
        if (spec.route == "direct" && (!isHubParent || hops > 1)) return false
        else if (spec.route == "multihop" && (isHubParent && hops <= 1)) return false
        else if (spec.route.toString().startsWith("via_")) {
            String wantRep = spec.route.toString().substring(4)
            boolean inChain = (n.parentChainIds instanceof Collection) ? ((Collection) n.parentChainIds).collect { it?.toString() }.contains(wantRep) : (pid == wantRep)
            if (!inChain) return false
        }
    }
    if (spec.signal && !matchesNumericExprGroovy(n.lqi, spec.signal.toString())) return false
    if (spec.activity && spec.activity != "all") {
        double ageH = (n.lastActivityMs instanceof Number) ? ((nowMs - ((Number) n.lastActivityMs).longValue()) / 3600000.0d) : 999999.0d
        boolean off = (n.isOffline == true)
        if (spec.activity == "offline" && !off) return false
        if (spec.activity == "le_1" && (off || ageH > 1.0d)) return false
        if (spec.activity == "le_6" && (off || ageH > 6.0d)) return false
        if (spec.activity == "le_24" && (off || ageH > 24.0d)) return false
        if (spec.activity == "gt_24" && (!off && ageH <= 24.0d)) return false
    }
    if (spec.room && spec.room != "all") {
        String nr = (n.room ?: "").toString().trim()
        String rLow = spec.room.toString().trim().toLowerCase()
        if (rLow in ["__unassigned__", "no room", "unassigned"]) {
            if (nr) return false
        } else if (!spec.room.toString().equalsIgnoreCase(nr)) {
            return false
        }
    }
    return true
}

Map mapPage(Map params = null) {
    ensureAccessToken()
    ensureInitialInstallDefaults()
    ensureLoopbackFreshnessScheduled()
    ensureStaticPrewarmScheduled(1)
    Map snap = evaluateNetworkTopology()
    Map spec = parseNetworkMapperQuerySpec(snap)

    String rawTok = (state.accessToken ?: "").toString()
    Map bootMap = [
        appId       : (app.id ?: "").toString(),
        appLabel    : app.getLabel() ?: "Hub Network Mapper",
        apiBase     : "/apps/api/${app.id}",
        accessToken : rawTok,
        spec        : spec,
        isStandalone: false,
        initialData : snap
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountNetworkMapperEmbed_${STATIC_BUNDLE_VERSION}"
    String jsUrl = getStaticAssetApiUrl("embed_js")
    String scriptHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){${getFullscreenEmbedBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""

    dynamicPage(name: "mapPage", title: "", nextPage: "mainPage", nextText: "Done") {
        section {
            paragraph stripLibraryMarkers("""
${renderParentPageHeadStyles()}
<div id="hnmMapPageRoot" class="p-card p-component border-1 surface-border border-round-lg p-3">
  <div class="hnm-map-toolbar mb-2">
    <div class="flex align-items-center gap-2">
      <a href="/installedapp/configure/${app.id}/mainPage" id="mapBackBtn" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button" title="Back to Hub Network Mapper"><i class="fa-regular fa-arrow-left"></i></a>
      <span class="font-bold text-lg">Fullscreen Network Topology Map</span>
    </div>
    <div class="flex flex-wrap align-items-center gap-2">
      <div id="hnmEmbedHubPills" class="hnm-hub-pills"></div>
      <div id="hnmEmbedProtoPills" class="hnm-proto-pills"></div>
    </div>
    <div class="flex align-items-center gap-2">
      <select id="hnmEmbedLayoutSelect" class="rc-pv-select rc-pv-select-compact" data-pv-unit="1" aria-label="Topology layout">
        <option value="radial" data-icon="fa-bullseye"${spec.layout == 'radial' ? ' selected' : ''}>Radial Rings</option>
        <option value="tree" data-icon="fa-sitemap"${spec.layout == 'tree' ? ' selected' : ''}>Hierarchical Tree</option>
        <option value="rooms" data-icon="fa-bed-front"${spec.layout == 'rooms' ? ' selected' : ''}>Room Clusters</option>
      </select>
    </div>
  </div>
  <div id="hnmEmbedStage" class="hnm-canvas-stage is-fullscreen-stage">
    <svg id="hnmEmbedSvg" class="hnm-svg-viewport" viewBox="0 0 1200 680"></svg>
    <div class="hnm-map-legend">
      <span class="hnm-leg-item" data-leg-tier="strong"><span class="hnm-leg-line" style="color:#16a34a;"></span>Strong (&ge;180)</span>
      <span class="hnm-leg-item" data-leg-tier="good"><span class="hnm-leg-line" style="color:#3f51b5;"></span>Good (Normal)</span>
      <span class="hnm-leg-item" data-leg-tier="weak"><span class="hnm-leg-line" style="color:#d97706;"></span>Weak / Asym</span>
      <span class="hnm-leg-item" data-leg-tier="critical"><span class="hnm-leg-line is-dashed" style="color:#dc2626;"></span>Critical / Offline</span>
      <span class="hnm-leg-item" data-leg-tier="repair"${isShowRepairRecommendationsEnabled() ? '' : ' style="display:none;"'}><span class="hnm-leg-repair-dot"><i class="fa-regular fa-arrow-up"></i></span>Re-pair upgrade</span>
    </div>
    <div class="hnm-map-zoom-dock">
      <span role="button" tabindex="0" id="hnmEmbedZoomOut" class="hnm-zoom-icon-btn" title="Zoom Out (-5%)" aria-label="Zoom Out (-5%)"><i class="fa-regular fa-minus"></i></span>
      <div id="hnmEmbedZoomCombo" class="hnm-zoom-combo">
        <input id="hnmEmbedZoomInput" type="text" inputmode="numeric" class="hnm-zoom-input" value="100%" aria-label="Zoom percentage" title="Enter zoom (50-200%)">
        <span role="button" tabindex="0" id="hnmEmbedZoomPresetBtn" class="hnm-zoom-caret" title="Zoom Presets" aria-label="Zoom Presets" aria-expanded="false"><i class="fa-regular fa-chevron-up"></i></span>
        <div id="hnmEmbedZoomPresetMenu" class="hnm-zoom-menu" role="menu">
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="50">50%</span>
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="75">75%</span>
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="100">100%</span>
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="125">125%</span>
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="150">150%</span>
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="175">175%</span>
          <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="200">200%</span>
        </div>
      </div>
      <span role="button" tabindex="0" id="hnmEmbedZoomIn" class="hnm-zoom-icon-btn" title="Zoom In (+5%)" aria-label="Zoom In (+5%)"><i class="fa-regular fa-plus"></i></span>
      <span role="button" tabindex="0" id="hnmEmbedZoomFit" class="hnm-zoom-icon-btn" title="Reset View">Fit</span>
    </div>
  </div>
</div>
${scriptHtml}
""")
        }
    }
}

def handleRenderStandaloneMap() {
    return renderStandaloneInteractiveMapPage("hnmStandaloneMapRoot")
}

def handleRenderParameterizedFullscreen() {
    return renderStandaloneInteractiveMapPage("chartsContainer")
}

private def renderStandaloneInteractiveMapPage(String rootContainerId) {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to standalone map endpoint")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    ensureInitialInstallDefaults()
    ensureLoopbackFreshnessScheduled()
    ensureStaticPrewarmScheduled(1)
    Map snap = evaluateNetworkTopology()
    Map spec = parseNetworkMapperQuerySpec(snap)

    String rawTok = (state.accessToken ?: "").toString()
    Map bootMap = [
        appId       : (app.id ?: "").toString(),
        appLabel    : app.getLabel() ?: "Hub Network Mapper",
        apiBase     : "/apps/api/${app.id}",
        accessToken : rawTok,
        spec        : spec,
        isStandalone: true,
        initialData : snap
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountNetworkMapperEmbed_${STATIC_BUNDLE_VERSION}"
    String cssUrl = getStaticAssetApiUrl("parent_css")
    String jsUrl = getStaticAssetApiUrl("embed_js")
    String themeHref = (spec.theme == "dark") ? "/ui2/themes/mdc-dark-indigo/theme.css" : "/ui2/themes/mdc-light-indigo/theme.css"
    String htmlThemeAttr = (spec.theme == "dark") ? ' data-theme="dark"' : ((spec.theme == "light") ? ' data-theme="light"' : "")
    String cssLinkOrInline = cssUrl
        ? """<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}">"""
        : """<style class="rc-theme-style">${getSharedCssBlock()}</style>"""
    String scriptHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){${getFullscreenEmbedBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""

    String headerDisplay = (spec.showTitle == false) ? " style=\"display:none;\"" : ""

    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en"${htmlThemeAttr}>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="same-origin">
<title>Network Topology &mdash; Hub Network Mapper</title>
<link id="hnmEmbedThemeCss" rel="stylesheet" href="${themeHref}">
<link rel="stylesheet" href="/ui2/css/vue-hub2.min.css">
<link rel="stylesheet" href="/ui2/css/primevue.min.css">
<link rel="stylesheet" href="/ui2/css/primeflex.min.css">
<link rel="stylesheet" href="/ui2/css/fontawesome.min.css">
<link rel="stylesheet" href="/ui2/css/fontawesome-regular.min.css">
<script>(function(){try{var req='${spec.theme}';if(req==='auto'){var d=false,ls=window.localStorage;if(ls){for(var i=0;i<ls.length;i++){var k=ls.key(i)||"",v=String(ls.getItem(k)||"").toLowerCase();if((k.toLowerCase().indexOf("theme")>=0||k.toLowerCase().indexOf("dark")>=0)&&(v==="dark"||v==="true"||v.indexOf("mdc-dark")>=0)){d=true;break;}}}if(!d&&window.matchMedia&&window.matchMedia('(prefers-color-scheme: dark)').matches)d=true;if(d){document.documentElement.setAttribute("data-theme","dark");var tl=document.getElementById("hnmEmbedThemeCss");if(tl)tl.href="/ui2/themes/mdc-dark-indigo/theme.css";}}}catch(e){}})();</script>
${cssLinkOrInline}
<style>
html{font-size:14px;}
html,body{margin:0;padding:0;height:100%;background:var(--surface-ground,var(--bg-primary));color:var(--text-primary);font-family:var(--font-family,Roboto,Helvetica,Arial,sans-serif);}
#${rootContainerId}{box-sizing:border-box;width:100%;height:100vh;padding:0.75rem 1rem;display:flex;flex-direction:column;gap:0.625rem;}
.hnm-standalone-card{flex:1 1 auto;min-height:0;background:var(--bg-primary);border:1px solid var(--surface-border,var(--border-color));border-radius:0.75rem;padding:0.75rem 1rem;display:flex;flex-direction:column;gap:0.625rem;box-sizing:border-box;}
#hnmEmbedStage{flex:1 1 auto;height:auto;min-height:240px;}
</style>
</head>
<body>
<div id="${rootContainerId}">
  <div class="hnm-standalone-card">
    <div id="hnmEmbedToolbar" class="hnm-map-toolbar"${headerDisplay}>
      <div class="flex align-items-center gap-2">
        <span class="font-bold text-lg">${escapeHtml(snap?.hub?.name?.toString() ?: 'Hub Network Mapper')}</span>
        <span id="hnmEmbedCountPill" class="rc-meta-pill">${snap?.counts?.total ?: 0} nodes</span>
      </div>
      <div class="flex flex-wrap align-items-center gap-2">
        <div id="hnmEmbedHubPills" class="hnm-hub-pills"></div>
        <div id="hnmEmbedProtoPills" class="hnm-proto-pills"></div>
      </div>
      <div class="flex align-items-center gap-2">
        <select id="hnmEmbedLayoutSelect" class="rc-pv-select rc-pv-select-compact" data-pv-unit="1" aria-label="Topology layout">
          <option value="radial" data-icon="fa-bullseye"${spec.layout == 'radial' ? ' selected' : ''}>Radial Rings</option>
          <option value="tree" data-icon="fa-sitemap"${spec.layout == 'tree' ? ' selected' : ''}>Hierarchical Tree</option>
          <option value="rooms" data-icon="fa-bed-front"${spec.layout == 'rooms' ? ' selected' : ''}>Room Clusters</option>
        </select>
        <a href="/installedapp/configure/${app.id}/mainPage" id="hnmExitFullscreenBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn" title="Open Hub Network Mapper in Hubitat UI2"><span class="p-button-icon p-button-icon-left fa-regular fa-up-right-from-square"></span><span class="p-button-label">Open App</span></a>
      </div>
    </div>
    <div id="hnmEmbedStage" class="hnm-canvas-stage">
      <svg id="hnmEmbedSvg" class="hnm-svg-viewport" viewBox="0 0 1200 680"></svg>
      <div class="hnm-map-legend">
        <span class="hnm-leg-item" data-leg-tier="strong"><span class="hnm-leg-line" style="color:#16a34a;"></span>Strong (&ge;180)</span>
        <span class="hnm-leg-item" data-leg-tier="good"><span class="hnm-leg-line" style="color:#3f51b5;"></span>Good (Normal)</span>
        <span class="hnm-leg-item" data-leg-tier="weak"><span class="hnm-leg-line" style="color:#d97706;"></span>Weak / Asym</span>
        <span class="hnm-leg-item" data-leg-tier="critical"><span class="hnm-leg-line is-dashed" style="color:#dc2626;"></span>Critical / Offline</span>
        <span class="hnm-leg-item" data-leg-tier="repair"${isShowRepairRecommendationsEnabled() ? '' : ' style="display:none;"'}><span class="hnm-leg-repair-dot"><i class="fa-regular fa-arrow-up"></i></span>Re-pair upgrade</span>
      </div>
      <div class="hnm-map-zoom-dock">
        <span role="button" tabindex="0" id="hnmEmbedZoomOut" class="hnm-zoom-icon-btn" title="Zoom Out (-5%)" aria-label="Zoom Out (-5%)"><i class="fa-regular fa-minus"></i></span>
        <div id="hnmEmbedZoomCombo" class="hnm-zoom-combo">
          <input id="hnmEmbedZoomInput" type="text" inputmode="numeric" class="hnm-zoom-input" value="100%" aria-label="Zoom percentage" title="Enter zoom (35-200%)">
          <span role="button" tabindex="0" id="hnmEmbedZoomPresetBtn" class="hnm-zoom-caret" title="Zoom Presets" aria-label="Zoom Presets" aria-expanded="false"><i class="fa-regular fa-chevron-up"></i></span>
          <div id="hnmEmbedZoomPresetMenu" class="hnm-zoom-menu" role="menu">
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="50">50%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="75">75%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="100">100%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="125">125%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="150">150%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="175">175%</span>
            <span role="menuitem" tabindex="0" class="hnm-zoom-opt" data-zpct="200">200%</span>
          </div>
        </div>
        <span role="button" tabindex="0" id="hnmEmbedZoomIn" class="hnm-zoom-icon-btn" title="Zoom In (+5%)" aria-label="Zoom In (+5%)"><i class="fa-regular fa-plus"></i></span>
        <span role="button" tabindex="0" id="hnmEmbedZoomFit" class="hnm-zoom-icon-btn" title="Reset View">Fit</span>
      </div>
    </div>
  </div>
</div>
${scriptHtml}
</body>
</html>""")
    return render(status: 200, contentType: "text/html; charset=utf-8", data: html)
}

def handleRenderParameterizedSvg() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /svg")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    ensureInitialInstallDefaults()
    ensureBackgroundCollectorScheduled()
    ensureLoopbackFreshnessScheduled()
    Map snap = evaluateNetworkTopology()
    Map spec = parseNetworkMapperQuerySpec(snap)

    List<Map> allHubsSvg = (snap?.hubs instanceof List && !((List) snap.hubs).isEmpty()) ? (List<Map>) snap.hubs : [[id: "hub", name: (snap?.hub?.name ?: "Hubitat"), online: true]]
    List<Map> visHubsSvg = (spec.hub && spec.hub != "all") ? allHubsSvg.findAll { (it.id ?: "hub").toString() == spec.hub } : allHubsSvg
    if (visHubsSvg.isEmpty()) visHubsSvg = [allHubsSvg[0]]
    Set<String> hubIdsSvg = new HashSet<String>(visHubsSvg.collect { (it.id ?: "hub").toString() })
    String primaryHubIdSvg = (visHubsSvg[0].id ?: "hub").toString()

    long svgNowMs = (snap?.generatedAtMs instanceof Number) ? ((Number) snap.generatedAtMs).longValue() : now()
    boolean svgShowRepair = isShowRepairRecommendationsEnabled()
    List<Map> allNodes = (List<Map>) (snap?.nodes ?: [])
    Map<String, Map> allNodeByIdSvg = new LinkedHashMap<String, Map>()
    for (Map an : allNodes) allNodeByIdSvg.put(an.id.toString(), an)
    List<Map> directMatches = allNodes.findAll { Map n ->
        matchesSvgNodeFilterSpec(n, spec, svgNowMs, svgShowRepair)
    }
    List<Map> filtered = new ArrayList<Map>(directMatches)
    Set<String> keptIdsSvg = new HashSet<String>(directMatches.collect { it.id.toString() })
    for (Map mn : directMatches) {
        List<String> cIds = (mn.parentChainIds instanceof Collection) ? ((Collection) mn.parentChainIds).collect { it?.toString() } : [(mn.parentNodeId ?: primaryHubIdSvg).toString()]
        for (String ancId : cIds) {
            if (ancId && !hubIdsSvg.contains(ancId) && ancId != "hub" && !keptIdsSvg.contains(ancId) && allNodeByIdSvg.containsKey(ancId)) {
                keptIdsSvg.add(ancId)
                filtered.add(allNodeByIdSvg.get(ancId))
            }
        }
    }

    int w = 1160
    int h = 720
    double cx = w * 0.5d
    double cy = (spec.showTitle ? 380.0d : 360.0d)
    double hClusterR = (visHubsSvg.size() <= 1) ? 0.0d : ((visHubsSvg.size() == 2) ? 46.0d : Math.min(76.0d, 28.0d + visHubsSvg.size() * 12.0d))
    Map<String, List<Double>> pos = new LinkedHashMap<String, List<Double>>()
    visHubsSvg.eachWithIndex { Map hb, int hi ->
        String hid = (hb.id ?: "hub").toString()
        if (visHubsSvg.size() == 1) {
            pos.put(hid, [cx, cy])
        } else {
            double hAng = (visHubsSvg.size() == 2) ? (hi == 0 ? Math.PI : 0.0d) : ((-Math.PI * 0.5d) + ((2.0d * Math.PI * hi) / visHubsSvg.size()))
            pos.put(hid, [cx + hClusterR * Math.cos(hAng), cy + hClusterR * Math.sin(hAng)])
        }
    }

    Map<String, Map> filtNodeMap = new LinkedHashMap<String, Map>()
    for (Map nd : filtered) filtNodeMap.put(nd.id.toString(), nd)
    Map<String, Integer> activeChildrenCnt = new LinkedHashMap<String, Integer>()
    Set<String> filtIdSet = new HashSet<String>(filtered.collect { it.id.toString() })
    for (Map nd : filtered) {
        String pid = (nd.parentNodeId ?: primaryHubIdSvg).toString()
        if (!hubIdsSvg.contains(pid) && filtIdSet.contains(pid)) {
            activeChildrenCnt.put(pid, (activeChildrenCnt.get(pid) ?: 0) + 1)
        }
    }

    Closure<List<String>> orderSvgRoomsByAffinity = { List<String> alphaRms, List<Map> scopeList ->
        if (alphaRms.size() <= 2) return alphaRms
        Map<String, Map<String, Double>> aff = new LinkedHashMap<String, Map<String, Double>>()
        for (String r : alphaRms) aff.put(r, new LinkedHashMap<String, Double>())
        for (Map nd : scopeList) {
            String ra = (nd.room ?: "").toString().trim() ?: "zzz_unassigned"
            String pid = (nd.parentNodeId ?: primaryHubIdSvg).toString()
            if (hubIdsSvg.contains(pid) || !filtNodeMap.containsKey(pid)) continue
            String rb = (filtNodeMap.get(pid).room ?: "").toString().trim() ?: "zzz_unassigned"
            if (ra == rb || !aff.containsKey(ra) || !aff.containsKey(rb)) continue
            double wt = ((activeChildrenCnt.get(nd.id.toString()) ?: 0) > 0) ? 28.0d : 12.0d
            aff.get(ra).put(rb, (aff.get(ra).get(rb) ?: 0.0d) + wt)
            aff.get(rb).put(ra, (aff.get(rb).get(ra) ?: 0.0d) + wt)
        }
        Set<String> visited = new HashSet<String>()
        List<List<String>> comps = []
        for (String r : alphaRms) {
            if (visited.contains(r)) continue
            List<String> comp = []
            List<String> q = [r]
            visited.add(r)
            while (!q.isEmpty()) {
                String cur = q.remove(0)
                comp.add(cur)
                for (String nb : alphaRms) {
                    if (!visited.contains(nb) && (aff.get(cur)?.get(nb) ?: 0.0d) > 0.0d) {
                        visited.add(nb)
                        q.add(nb)
                    }
                }
            }
            if (comp.size() <= 1) {
                comps.add(comp)
            } else {
                String bestA = comp[0], bestB = comp[1]
                double bestW = -1.0d
                for (int i = 0; i < comp.size(); i++) {
                    for (int j = i + 1; j < comp.size(); j++) {
                        double wPair = aff.get(comp[i])?.get(comp[j]) ?: 0.0d
                        if (wPair > bestW) { bestW = wPair; bestA = comp[i]; bestB = comp[j] }
                    }
                }
                List<String> chain = [bestA, bestB]
                Set<String> used = new HashSet<String>(chain)
                while (used.size() < comp.size()) {
                    String pick = null; boolean prep = false; double pickSc = -1.0d
                    for (String cand : comp) {
                        if (used.contains(cand)) continue
                        double sL = aff.get(cand)?.get(chain[0]) ?: 0.0d
                        double sR = aff.get(cand)?.get(chain[chain.size() - 1]) ?: 0.0d
                        if (sL >= sR && sL > pickSc) { pickSc = sL; pick = cand; prep = true }
                        else if (sR > sL && sR > pickSc) { pickSc = sR; pick = cand; prep = false }
                    }
                    if (!pick) break
                    if (prep) chain.add(0, pick) else chain.add(pick)
                    used.add(pick)
                }
                comps.add(chain)
            }
        }
        List<String> out = []
        for (List<String> c : comps) out.addAll(c)
        return out
    }

    List<Map> roomCirclesSvg = []
    List<Double> radialRingsSvg = []

    if (spec.layout == "rooms") {
        List<Map> orphans = filtered.findAll { Map n -> !(n.room ?: "").toString().trim() }
        Map<String, List<Map>> byRoom = new LinkedHashMap<String, List<Map>>()
        for (Map n : filtered) {
            String rk = (n.room ?: "").toString().trim()
            if (!rk) continue
            if (!byRoom.containsKey(rk)) byRoom.put(rk, [])
            byRoom.get(rk).add(n)
        }
        List<String> alphaRoomKeys = byRoom.keySet().toList().sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
        List<String> roomKeys = orderSvgRoomsByAffinity(alphaRoomKeys, filtered)
        double centerR = (orphans.isEmpty() ? 46.0d : Math.min(96.0d, 52.0d + Math.sqrt((double) orphans.size()) * 16.0d)) + hClusterR
        roomCirclesSvg.add([name: (orphans.isEmpty() ? "" : "Unassigned (${orphans.size()})"), x: cx, y: cy, r: centerR, isCenter: true])
        orphans.eachWithIndex { Map nd, int idx ->
            double ang = (-Math.PI * 0.5d) + ((2.0d * Math.PI * idx) / Math.max(1, orphans.size()))
            double orR = Math.max(hClusterR + 28.0d, centerR - 18.0d)
            pos.put(nd.id.toString(), [cx + orR * Math.cos(ang), cy + orR * Math.sin(ang)])
        }
        int rCnt = roomKeys.size()
        if (rCnt > 0) {
            double orbitRx = 335.0d
            double orbitRy = 225.0d
            roomKeys.eachWithIndex { String rk, int rIdx ->
                double ang = (-Math.PI * 0.5d) + ((2.0d * Math.PI * rIdx) / rCnt)
                double rcx = cx + orbitRx * Math.cos(ang)
                double rcy = cy + orbitRy * Math.sin(ang)
                List<Map> rNodes = byRoom.get(rk).sort { Map a, Map b ->
                    double sa = (a.isOffline == true) ? -100.0d : ((a.lqi != null) ? (a.lqi as Double) : 125.0d)
                    double sb = (b.isOffline == true) ? -100.0d : ((b.lqi != null) ? (b.lqi as Double) : 125.0d)
                    int c = sb <=> sa
                    return (c != 0) ? c : (nordicSortKey(a.name) <=> nordicSortKey(b.name))
                }
                double rr = Math.min(96.0d, 38.0d + Math.sqrt((double) rNodes.size()) * 16.0d)
                double dx = cx - rcx
                double dy = cy - rcy
                double dist = Math.max(1.0d, Math.hypot(dx, dy))
                double ux = dx / dist
                double uy = dy / dist
                double px = -uy
                double py = ux
                roomCirclesSvg.add([name: "${rk} (${rNodes.size()})", x: rcx, y: rcy, r: rr, lx: rcx - ux * (rr + 14.0d), ly: rcy - uy * (rr + 14.0d), isCenter: false])
                int m = rNodes.size()
                int rows = Math.max(1, (int) Math.ceil(Math.sqrt(m * 0.9d)))
                int cursor = 0
                for (int row = 0; row < rows && cursor < m; row++) {
                    int remNodes = m - cursor
                    int remRows = rows - row
                    int take = (row == 0 && rows >= 2 && m >= 3) ? Math.min(2, (int) Math.ceil((double) remNodes / remRows)) : (int) Math.ceil((double) remNodes / remRows)
                    double s = (rows == 1) ? 0.18d : (0.64d - (1.28d * row / (double) (rows - 1)))
                    double dOff = s * (rr - 16.0d)
                    double halfW = Math.sqrt(Math.max(0.0d, ((rr - 18.0d) * (rr - 18.0d)) - (dOff * dOff)))
                    for (int k = 0; k < take && cursor < m; k++) {
                        Map nd = rNodes[cursor++]
                        double lat = (take == 1) ? 0.0d : (((k / (double) (take - 1)) * 2.0d - 1.0d) * halfW * 0.84d)
                        pos.put(nd.id.toString(), [rcx + ux * dOff + px * lat, rcy + uy * dOff + py * lat])
                    }
                }
            }
        }
    } else if (spec.layout == "tree") {
        List<Map> tier1 = filtered.findAll { Map n -> (activeChildrenCnt.get(n.id.toString()) ?: 0) > 0 || ((n.role in ["router", "peer_hub"]) && n.isIndirectMesh != true) }
        Set<String> tier1Ids = new HashSet<String>(tier1.collect { it.id.toString() })
        List<Map> tier2 = filtered.findAll { Map n -> !tier1Ids.contains(n.id.toString()) }
        double svgHubSp = 110.0d
        visHubsSvg.eachWithIndex { Map hb, int hi ->
            String hid = (hb.id ?: "hub").toString()
            double hx = (visHubsSvg.size() == 1) ? cx : (cx + (hi - (visHubsSvg.size() - 1) * 0.5d) * svgHubSp)
            pos.put(hid, [hx, 95.0d])
        }
        int n1 = Math.max(1, tier1.size())
        tier1.eachWithIndex { Map nd, int idx ->
            double px = (n1 == 1) ? cx : (90.0d + ((w - 180.0d) * idx / (double) (n1 - 1)))
            pos.put(nd.id.toString(), [px, 285.0d])
        }
        int n2 = Math.max(1, tier2.size())
        tier2.eachWithIndex { Map nd, int idx ->
            double px = (n2 == 1) ? cx : (65.0d + ((w - 130.0d) * idx / (double) (n2 - 1)))
            double py = 505.0d + ((idx % 2 == 1 && n2 > 14) ? 56.0d : 0.0d)
            pos.put(nd.id.toString(), [px, py])
        }
    } else {
        List<Map> innerSpokes = filtered.findAll { Map n -> (activeChildrenCnt.get(n.id.toString()) ?: 0) > 0 || (hubIdsSvg.contains((n.parentNodeId ?: primaryHubIdSvg).toString()) && n.isIndirectMesh != true && (n.role in ["router", "peer_hub"] || (n.hopCount ?: 1) <= 1)) }
        Set<String> innerSet = new HashSet<String>(innerSpokes.collect { it.id.toString() })
        Map<String, List<Map>> childBuckets = new LinkedHashMap<String, List<Map>>()
        List<Map> freeOuter = []
        for (Map n : filtered) {
            if (innerSet.contains(n.id.toString())) continue
            String pid = (n.parentNodeId ?: primaryHubIdSvg).toString()
            if (!hubIdsSvg.contains(pid) && innerSet.contains(pid)) {
                if (!childBuckets.containsKey(pid)) childBuckets.put(pid, [])
                childBuckets.get(pid).add(n)
            } else {
                freeOuter.add(n)
            }
        }
        double rInnerA = hClusterR + 132.0d
        double rInnerB = hClusterR + 168.0d
        double rOuter = hClusterR + 272.0d
        radialRingsSvg = (freeOuter.isEmpty() && childBuckets.isEmpty()) ? [rInnerA, rInnerB] : [rInnerA, rOuter]
        double totalWeight = 0.0d
        List<Map> sectors = []
        for (Map sp : innerSpokes) {
            int cc = (childBuckets.get(sp.id.toString()) ?: []).size()
            double wt = Math.max(1.0d, cc * 1.15d)
            sectors.add([type: "spoke", node: sp, children: (childBuckets.get(sp.id.toString()) ?: []), weight: wt])
            totalWeight += wt
        }
        for (Map fo : freeOuter) {
            sectors.add([type: "outer", node: fo, weight: 0.85d])
            totalWeight += 0.85d
        }
        double curAng = -Math.PI * 0.5d
        int spIdx = 0
        int outIdx = 0
        for (Map sec : sectors) {
            double span = (2.0d * Math.PI * (sec.weight as Double)) / Math.max(1.0d, totalWeight)
            double midAng = curAng + span * 0.5d
            if (sec.type == "spoke") {
                Map nd = (Map) sec.node
                List<Map> kids = (List<Map>) sec.children
                double radUse = !kids.isEmpty() ? 150.0d : ((spIdx % 2 == 1 && innerSpokes.size() > 12) ? rInnerB : rInnerA)
                spIdx++
                pos.put(nd.id.toString(), [cx + radUse * Math.cos(midAng), cy + radUse * Math.sin(midAng)])
                int kCnt = kids.size()
                kids.eachWithIndex { Map kd, int ki ->
                    double kAng = (kCnt == 1) ? midAng : (curAng + (span * (ki + 0.5d) / kCnt))
                    double kRad = rOuter + ((kCnt >= 4 && ki % 2 == 1) ? 22.0d : 0.0d)
                    pos.put(kd.id.toString(), [cx + kRad * Math.cos(kAng), cy + kRad * Math.sin(kAng)])
                }
            } else {
                Map fo = (Map) sec.node
                double fRad = rOuter + ((freeOuter.size() > 14 && (outIdx++ % 2 == 1)) ? 24.0d : 0.0d)
                pos.put(fo.id.toString(), [cx + fRad * Math.cos(midAng), cy + fRad * Math.sin(midAng)])
            }
            curAng += span
        }
    }

    boolean isDark = (spec.theme == "dark")
    String bgCol = isDark ? "#18181f" : "#f8fafc"
    String cardBg = isDark ? "#1e1e24" : "#ffffff"
    String txtCol = isDark ? "#e5e7eb" : "#1e293b"
    String subCol = isDark ? "#9ca3af" : "#64748b"
    String ringCol = isDark ? "rgba(148,163,184,0.16)" : "rgba(100,116,139,0.18)"
    String roomFill = isDark ? "rgba(38,38,48,0.56)" : "rgba(255,255,255,0.72)"
    String roomBorder = isDark ? "rgba(148,163,184,0.26)" : "rgba(100,116,139,0.24)"

    Closure<String> colorForNode = { Map nd ->
        if (nd.isOffline == true || nd.isCritRf == true) return isDark ? "#f87171" : "#dc2626"
        if (nd.isWeakRf == true || nd.isAsymmetric == true) return isDark ? "#fbbf24" : "#d97706"
        if (nd.protocol in ["zigbee", "zwave"] && nd.lqi != null && (nd.lqi as Integer) >= 180) return isDark ? "#4ade80" : "#16a34a"
        return isDark ? "#818cf8" : "#3f51b5"
    }

    StringBuilder svgSb = new StringBuilder(32768)
    svgSb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}" style="width:100%;height:100%;display:block;font-family:Roboto,Helvetica,Arial,sans-serif;">""")
    svgSb.append("""<rect x="0" y="0" width="${w}" height="${h}" rx="12" fill="${bgCol}"/>""")
    if (spec.layout == "radial") {
        for (Double rr : radialRingsSvg) {
            svgSb.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="none" stroke="%s" stroke-dasharray="4,4"/>', cx, cy, rr, ringCol))
        }
    } else if (spec.layout == "rooms") {
        for (Map rc : roomCirclesSvg) {
            svgSb.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="%s" stroke="%s" stroke-width="1.3"/>', rc.x as Double, rc.y as Double, rc.r as Double, roomFill, roomBorder))
            if (rc.name) {
                double lx = (rc.lx != null) ? (rc.lx as Double) : (rc.x as Double)
                double ly = (rc.ly != null) ? (rc.ly as Double) : ((rc.y as Double) + (rc.r as Double) + 14.0d)
                svgSb.append(String.format(Locale.US, '<text x="%.1f" y="%.1f" text-anchor="middle" fill="%s" font-size="12" font-weight="700">%s</text>', lx, ly, subCol, escapeHtml(rc.name.toString())))
            }
        }
    }

    if (spec.showTitle) {
        String titleStr = "${snap?.hub?.name ?: 'Hubitat'} — Network Topology (${filtered.size()} nodes)"
        svgSb.append("""<text x="24" y="34" fill="${txtCol}" font-size="16" font-weight="700">${escapeHtml(titleStr)}</text>""")
        String subStr = "Healthy: ${snap?.counts?.healthy ?: 0} · Weak/Asym: ${snap?.counts?.weakTotal ?: 0} · Offline: ${snap?.counts?.offline ?: 0}"
        svgSb.append("""<text x="24" y="54" fill="${subCol}" font-size="12">${escapeHtml(subStr)}</text>""")
    }

    if (visHubsSvg.size() > 1 && snap?.hubLinks instanceof List) {
        for (Map hl : (List<Map>) snap.hubLinks) {
            List<Double> hp1 = pos.get((hl.source ?: "").toString())
            List<Double> hp2 = pos.get((hl.target ?: "").toString())
            if (hp1 != null && hp2 != null) {
                String hbCol = (hl.online == false) ? (isDark ? "#f87171" : "#dc2626") : (isDark ? "#818cf8" : "#3f51b5")
                svgSb.append(String.format(Locale.US, '<line x1="%.1f" y1="%.1f" x2="%.1f" y2="%.1f" stroke="%s" stroke-width="2.6" stroke-opacity="0.72" stroke-dasharray="8,4"/>', hp1[0], hp1[1], hp2[0], hp2[1], hbCol))
            }
        }
    }

    for (Map nd : filtered) {
        List<Double> pTarget = pos.get(nd.id.toString())
        List<Double> pSource = pos.get((nd.parentNodeId ?: (nd.hubId ?: primaryHubIdSvg)).toString()) ?: pos.get(primaryHubIdSvg)
        if (pTarget == null || pSource == null) continue
        String eCol = colorForNode(nd)
        String dash = ""
        if (nd.isOffline || nd.isCritRf) dash = ' stroke-dasharray="5,4"'
        else if (nd.isIndirectMesh == true || !(nd.protocol in ["zigbee", "zwave"])) dash = ' stroke-dasharray="2,4"'
        svgSb.append(String.format(Locale.US, '<line x1="%.1f" y1="%.1f" x2="%.1f" y2="%.1f" stroke="%s" stroke-width="1.6" stroke-opacity="0.76"%s/>', pSource[0], pSource[1], pTarget[0], pTarget[1], eCol, dash))
    }

    visHubsSvg.eachWithIndex { Map hb, int hi ->
        String hid = (hb.id ?: "hub").toString()
        List<Double> hubPt = pos.get(hid) ?: [cx, cy]
        String hFill = (hb.online == false) ? "#dc2626" : "#3f51b5"
        svgSb.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="22" fill="%s" stroke="%s" stroke-width="3"/>', hubPt[0], hubPt[1], hFill, cardBg))
        svgSb.append(String.format(Locale.US, '<text x="%.1f" y="%.1f" text-anchor="middle" fill="#ffffff" font-size="11" font-weight="700">HUB</text>', hubPt[0], hubPt[1] + 4.0d))
        if (visHubsSvg.size() > 1) {
            double hLblY = (hi % 2 == 0) ? 35.0d : -27.0d
            svgSb.append(String.format(Locale.US, '<text x="%.1f" y="%.1f" text-anchor="middle" fill="%s" font-size="12" font-weight="700">%s</text>', hubPt[0], hubPt[1] + hLblY, txtCol, escapeHtml((hb.name ?: "Hub").toString())))
        }
    }

    for (Map nd : filtered) {
        List<Double> pt = pos.get(nd.id.toString())
        if (pt == null) continue
        String nCol = colorForNode(nd)
        int childCnt = Math.max((activeChildrenCnt.get(nd.id.toString()) ?: 0), ((nd.childCount as Integer) ?: 0))
        boolean isParent = (childCnt > 0)
        double rad = isParent ? (childCnt >= 100 ? 13.2d : 11.6d) : 8.5d
        if (isParent) {
            svgSb.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="none" stroke="%s" stroke-opacity="0.76" stroke-width="1.9"/>', pt[0], pt[1], rad + 3.8d, nCol))
        }
        svgSb.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="%s" stroke="%s" stroke-width="2"/>', pt[0], pt[1], rad, nCol, cardBg))
        if (isParent) {
            String cntCol = (isDark && (nd.isWeakRf == true || nd.isAsymmetric == true || (nd.protocol in ["zigbee", "zwave"] && nd.lqi != null && (nd.lqi as Integer) >= 180))) ? "#0f172a" : "#ffffff"
            int cntFs = (childCnt >= 100) ? 10 : 12
            double cntDy = (childCnt >= 100) ? 3.5d : 4.1d
            svgSb.append(String.format(Locale.US, '<text x="%.1f" y="%.1f" text-anchor="middle" fill="%s" font-size="%d" font-weight="700">%d</text>', pt[0], pt[1] + cntDy, cntCol, cntFs, childCnt))
        }
        if (isShowRepairRecommendationsEnabled() && nd.repairRecommended == true) {
            double outerR = isParent ? (rad + 3.8d) : rad
            double bx = pt[0] + outerR * 0.74d
            double by = pt[1] - outerR * 0.74d
            svgSb.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="5.2" fill="#0284c7" stroke="%s" stroke-width="1.5"/>', bx, by, cardBg))
            svgSb.append(String.format(Locale.US, '<path d="M %.1f,%.1f L %.1f,%.1f H %.1f V %.1f H %.1f V %.1f H %.1f Z" fill="#ffffff"/>', bx, by - 2.5d, bx + 2.3d, by + 0.2d, bx + 0.85d, by + 2.5d, bx - 0.85d, by + 0.2d, bx - 2.3d))
        }
        String fullLbl = (nd.name ?: "").toString()
        svgSb.append(String.format(Locale.US, '<text x="%.1f" y="%.1f" text-anchor="middle" fill="%s" font-size="12" font-weight="%s">%s</text>', pt[0], pt[1] + (isParent ? rad + 16.5d : rad + 13.5d), txtCol, (isParent ? "600" : "400"), escapeHtml(fullLbl)))
    }
    svgSb.append("</svg>")
    if (spec.rawSvg == true) {
        return render(status: 200, contentType: "image/svg+xml; charset=utf-8", headers: ["Cache-Control": "no-store"], data: svgSb.toString())
    }

    int refSec = (spec.refresh instanceof Number) ? ((Number) spec.refresh).intValue() : 60
    String refreshScript = (refSec >= 15)
        ? """<script>(function(){var ms=${refSec * 1000},t=setInterval(function(){var c=document.getElementById("svgContainer");if(!c){clearInterval(t);return;}if(document.hidden===true)return;var u=new URL(window.location.href);u.searchParams.set("raw","1");fetch(u.toString(),{cache:"no-store"}).then(function(r){return(r&&r.ok)?r.text():null;}).then(function(svg){var el=document.getElementById("svgContainer");if(el&&svg&&svg.indexOf("<svg")>=0)el.innerHTML=svg;}).catch(function(){});},ms);})();</script>"""
        : ""

    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en"${isDark ? ' data-theme="dark"' : ''}>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="same-origin">
<title>Hub Network Mapper &mdash; SVG</title>
<style>
html{font-size:14px;}
html,body{margin:0;padding:0;width:100%;height:100%;background:${bgCol};color:${txtCol};font-family:var(--font-family,Roboto,Helvetica,Arial,sans-serif);overflow:hidden;}
#svgContainer{width:100%;height:100vh;box-sizing:border-box;padding:0.5rem;}
</style>
</head>
<body>
<div id="svgContainer">${svgSb.toString()}</div>${refreshScript}
</body>
</html>""")
    return render(status: 200, contentType: "text/html; charset=utf-8", headers: ["Cache-Control": "no-store"], data: html)
}

// ============================================================================
// CONFIG PAGE (CANONICAL PRIMEVUE SECTION CARDS, RF BANDS PREVIEW & PICKER)
// ============================================================================

Map configPage(Map params = null) {
    debugLog("configPage opened.")
    ensureAccessToken()
    ensureInitialInstallDefaults()

    dynamicPage(name: "configPage", title: "", nextPage: "mainPage", nextText: "Done") {
        section {
            paragraph """<div class="rc-header-card native-config-hidden" style="display:none!important;">${renderConfigPageBootstrapStyles()}</div>"""
            input "devicePoolConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
            DEVICE_POOL_CATALOG.each { Map cat ->
                input(
                    name: cat.input as String,
                    type: cat.cap as String,
                    title: cat.title as String,
                    multiple: true,
                    required: false,
                    hideWhenEmpty: true,
                    width: 12
                )
            }
        }

        section("RF Health and Stale Boundaries") {
            paragraph """<div class="text-sm text-600 line-height-3">Customize the Link Quality Indicator (<code>LQI 0&ndash;255</code>), received signal strength (<code>RSSI dBm</code>), asymmetric neighbor cost, and stale-activity boundaries used to classify links and nodes.</div>"""

            input name: "weakLqiThreshold",
                  type: "number",
                  title: "Weak LQI Threshold (0–255; links below this LQI are flagged Weak RF; default 120)",
                  range: "20..240",
                  defaultValue: DEFAULT_WEAK_LQI_THRESHOLD,
                  required: true,
                  width: 12

            input name: "criticalLqiThreshold",
                  type: "number",
                  title: "Critical LQI Threshold (0–255, must be below Weak LQI; default 70)",
                  range: "5..220",
                  defaultValue: DEFAULT_CRITICAL_LQI_THRESHOLD,
                  required: true,
                  width: 12

            input name: "weakRssiThreshold",
                  type: "number",
                  title: "Weak RSSI Threshold (dBm, -110 to -45; closer to 0 is stronger; default -82)",
                  range: "-110..-45",
                  defaultValue: DEFAULT_WEAK_RSSI_THRESHOLD,
                  required: true,
                  width: 12

            input name: "asymmetricCostDelta",
                  type: "number",
                  title: "Asymmetric Neighbor Cost Delta (|inCost - outCost| 1 to 6; flags one-way RF links; default 3)",
                  range: "1..6",
                  defaultValue: DEFAULT_ASYMMETRIC_COST_DELTA,
                  required: true,
                  width: 12

            input name: "staleHours",
                  type: "number",
                  title: "Silent / Stale Activity Threshold (Hours without traffic — 1 to 720; driver offline state is flagged immediately; default 24)",
                  range: "1..720",
                  defaultValue: DEFAULT_STALE_HOURS,
                  required: true,
                  width: 12

            paragraph """<div id="rcRfBoundariesPreview"></div>"""
        }

        section("Topology Map and Refresh") {
            input name: "defaultMapLayout",
                  type: "enum",
                  title: "Default Topology Map Layout",
                  options: [
                      "tree"  : "Hierarchical Tree (Top-Down Routing Tiers)",
                      "radial": "Radial Rings (Star Hub -> Repeaters -> Child Fan-Out — Default)",
                      "rooms" : "Room Clusters (Center Hub + Orphans & Per-Room Circles)"
                  ],
                  defaultValue: "radial",
                  required: true,
                  width: 12

            input name: "uiRefreshMode",
                  type: "enum",
                  title: "Topology Map Refresh Mode",
                  options: [
                      "auto"  : "Auto (Refresh graph automatically on topology changes — Default)",
                      "manual": "Manual (Blink Refresh button when topology changes are pending)"
                  ],
                  defaultValue: "auto",
                  required: true,
                  width: 12

            input name: "autoHideDisabledRadios",
                  type: "bool",
                  title: "Automatically hide disabled radios with 0 devices from protocol filter bar",
                  defaultValue: true,
                  width: 12

            input name: "includeVirtualDevices",
                  type: "bool",
                  title: "Include Virtual & Group devices under LAN / Virtual layer",
                  defaultValue: true,
                  width: 12

            input name: "showRepairRecommendations",
                  type: "bool",
                  title: "Show re-pair & repeater upgrade recommendations on map, hover popups, and routing table",
                  defaultValue: true,
                  width: 12
        }

        section("Passive Background Collector") {
            paragraph """<div class="text-sm text-600 line-height-3">Keeps an always-current topology image in memory and passively harvests transient Zigbee multi-hop <code>Route Table Entry</code> links 24/7 using Hubitat&rsquo;s internal in-memory tables (<strong>0 extra Zigbee/Z-Wave radio packets</strong>, zero battery sensor drain, and zero File Manager bloat).</div>"""

            input name: "enableBackgroundCollector",
                  type: "bool",
                  title: "Enable Passive Background Collector (Recommended Default)",
                  defaultValue: true,
                  width: 12

            input name: "backgroundCollectorInterval",
                  type: "enum",
                  title: "Periodic Background Collection Interval",
                  options: [
                      "1" : "Every 1 minute (Fastest periodic refresh)",
                      "2" : "Every 2 minutes",
                      "5" : "Every 5 minutes (Recommended Default — <0.01% CPU)",
                      "10": "Every 10 minutes",
                      "15": "Every 15 minutes",
                      "30": "Every 30 minutes"
                  ],
                  defaultValue: "5",
                  required: true,
                  width: 12

            input name: "enableEventRouteHarvest",
                  type: "bool",
                  title: "Event-driven passive route harvesting (reads local in-memory route table ~2s after unmapped Zigbee device activity, >= 25s cooldown, 0 radio traffic)",
                  defaultValue: true,
                  width: 12

            input name: "collectorWarmupOnBoot",
                  type: "bool",
                  title: "Automatically warm up topology cache 25 seconds after Hubitat reboot (systemStart)",
                  defaultValue: true,
                  width: 12

            input name: "learnedRouteRetentionDays",
                  type: "enum",
                  title: "Passively Learned Multi-Hop Route Retention Window",
                  options: [
                      "1" : "1 day (24 hours)",
                      "3" : "3 days",
                      "7" : "7 days (Recommended Default)",
                      "14": "14 days",
                      "30": "30 days"
                  ],
                  defaultValue: "7",
                  required: true,
                  width: 12

            paragraph """<div id="rcCollectorStatusPreview"></div>"""
        }

        section("Multi-Hub Federation (Optional)") {
            paragraph stripLibraryMarkers("""
<div class="text-sm text-600 line-height-3 mb-3">Combine 2 or more Hubitat hubs into one unified topology map and routing table. Federated hubs cluster together at the center of Radial Rings and Room Clusters and automatically unlock the <strong>All Hubs</strong> map filter, sortable/filterable <strong>Hub</strong> table column, and owning-hub details in hover popups and Node Inspector. Install <strong>Hub Network Mapper</strong> (with OAuth enabled) on each peer hub, copy its <strong>Peer Hub Federation URL</strong> below, and paste one or more remote hub URLs into the box on your primary hub.</div>
<div class="hnm-url-field">
  <label for="cfgSelfFederationUrlIn" class="font-semibold pl-1 flex align-items-center"><span>This Hub&rsquo;s Peer Federation URL (copy to another hub)</span></label>
  <div class="flex align-items-center gap-2 w-full" style="max-width:640px;">
    <input type="text" id="cfgSelfFederationUrlIn" class="p-inputtext p-component w-full border-round-3xl flex-1 hnm-param-url-input" readonly>
    <span role="button" tabindex="0" id="cfgCopySelfFedUrlBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 cursor-pointer"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></span>
  </div>
</div>
""")

            input name: "peerHubUrls",
                  type: "textarea",
                  title: "Remote Peer Hub Federation URLs (one OAuth bootstrap/map URL per line — up to 8 peer hubs)",
                  rows: 3,
                  required: false,
                  width: 12
        }

        section("Excluded Devices (Optional)") {
            paragraph """<div class="text-sm text-600 line-height-3">All hub devices are discovered automatically. Automatically skip devices marked Disabled in Hubitat, or toggle specific devices below to hide them from the topology map and routing table.</div>"""

            input name: "excludeDisabledDevices",
                  type: "bool",
                  title: "Automatically exclude disabled Hubitat devices",
                  defaultValue: true,
                  width: 12

            paragraph """<div id="rcExcludedDevicePicker"></div>"""

            input name: "excludedHubDevices",
                  type: "capability.*",
                  title: "Excluded Hub Devices",
                  multiple: true,
                  required: false,
                  hideWhenEmpty: true,
                  width: 12
        }

        section("Security & OAuth Token") {
            paragraph stripLibraryMarkers("""
<div class="flex align-items-center justify-content-between gap-3 flex-wrap">
  <div class="text-base text-900 line-height-3 mb-0" style="flex:1 1 240px; color: var(--text-primary);">
    <span>Regenerate OAuth access token and write editor key if existing endpoints are ever compromised.</span>
  </div>
  <div>
    <button type="button" id="proxyRegenerateOAuthBtn" class="p-button p-component reliability-action-button p-button-rounded p-button-danger px-3 white-space-nowrap flex-shrink-0"><span class="p-button-icon p-button-icon-left fa-regular fa-key"></span><span class="p-button-label">Regenerate OAuth Token</span></button>
  </div>
</div>
""")
            input name: "regenerateTokenBtn", type: "button", title: "Regenerate OAuth Token", width: 12
        }

        section("Logging") {
            input name: "enableInfo",
                  type: "bool",
                  title: "Enable Info Logging",
                  defaultValue: true,
                  width: 12

            input name: "enableDebug",
                  type: "bool",
                  title: "Enable Debug Logging (automatically turns off after 30 minutes)",
                  defaultValue: false,
                  width: 12
        }
    }
}

String renderConfigPageBootstrapStyles() {
    List<Map> catalogMeta = DEVICE_POOL_CATALOG.collect { Map cat -> [input: (cat.input as String), cap: (cat.cap as String)] }
    List<String> excludedIds = getExcludedDeviceIdSet().toList()
    Map snap = evaluateNetworkTopology()
    Map<String, String> roomsById = new LinkedHashMap<String, String>()
    for (Map n : ((List<Map>) (snap?.nodes ?: []))) {
        String id = n?.id?.toString()?.trim()
        String rn = (n?.room ?: "").toString().trim()
        if (id && rn) roomsById.put(id, rn)
    }

    String bootJson = safeInlineJson([
        appId                 : (app.id ?: "").toString(),
        apiBase               : "/apps/api/${app.id}",
        accessToken           : (state.accessToken ?: "").toString(),
        editorKey             : (state.editorKey ?: "").toString(),
        poolCatalog           : catalogMeta,
        excludedIds           : excludedIds,
        roomsById             : roomsById,
        weakLqiThreshold      : getWeakLqiThreshold(),
        criticalLqiThreshold  : getCriticalLqiThreshold(),
        weakRssiThreshold     : getWeakRssiThreshold(),
        asymmetricCostDelta   : getAsymmetricCostDelta(),
        staleHours            : getStaleThresholdHours(),
        defaultMapLayout           : getDefaultMapLayout(),
        uiRefreshMode              : getUiRefreshMode(),
        enableBackgroundCollector  : isBackgroundCollectorEnabled(),
        backgroundCollectorInterval: getBackgroundCollectorIntervalMinutes(),
        enableEventRouteHarvest    : isEventRouteHarvestEnabled(),
        collectorWarmupOnBoot      : isCollectorWarmupOnBootEnabled(),
        learnedRouteRetentionDays  : getLearnedRouteRetentionDays(),
        learnedRoutesCount         : getLearnedRoutesCount(),
        lastRefreshRel             : (snap?.lastRefreshRel ?: "Never"),
        autoHideDisabledRadios     : isAutoHideDisabledRadiosEnabled(),
        includeVirtualDevices    : isIncludeVirtualDevicesEnabled(),
        showRepairRecommendations: isShowRepairRecommendationsEnabled(),
        peerHubCount             : getConfiguredPeerHubTargets().size(),
        excludeDisabledDevices   : isExcludeDisabledDevicesEnabled(),
        enableInfo            : isInfoEnabled(),
        enableDebug           : isDebugEnabled()
    ])
    String mountFn = "_rcMountNetworkMapperConfig_${STATIC_BUNDLE_VERSION}"
    String cssUrl = getStaticAssetApiUrl("config_css")
    String jsUrl = getStaticAssetApiUrl("config_js")
    if (cssUrl && jsUrl) {
        return """${getSharedBootstrapHeadLinks()}<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}"><script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
    }
    return """${getSharedBootstrapHeadLinks()}<style class="rc-theme-style">${getConfigPageCssBlock()}</style><script>(function(){${getConfigPageBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""
}

String getConfigPageCssBlock() {
    return getCachedStaticString("configPageCssBlock") {
        getSharedCssBlock() + "\n" + '''
.mdl-cell:empty, .mdl-card:empty { display: none !important; margin: 0 !important; padding: 0 !important; height: 0 !important; border: none !important; }
.rc-header-section-wrapper, .mdl-card:has(.rc-config-section-card), .mdl-card:has(.rc-header-card), .form-horizontal { background: transparent !important; border: none !important; box-shadow: none !important; padding: 0 !important; margin: 0 !important; min-height: unset !important; height: auto !important; width: 100% !important; max-width: 100% !important; display: block !important; box-sizing: border-box !important; overflow: visible !important; }
.rc-config-section-card { padding: 0 !important; margin: 0 0 1rem 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; display: block !important; background: var(--bg-primary) !important; }
details.rc-config-section-card > summary { padding: 1.25rem !important; font-size: 1.25rem !important; font-weight: 700 !important; color: var(--text-primary) !important; display: flex !important; flex-wrap: wrap !important; align-items: center !important; justify-content: space-between !important; gap: 0.75rem !important; cursor: pointer !important; user-select: none !important; list-style: none !important; }
details.rc-config-section-card[open] > summary { border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; padding-bottom: 1rem !important; }
.rc-cfg-accordion-body { padding: 1.25rem !important; display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; }
.rc-cfg-accordion-body .mdl-card__supporting-text { display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; }
.rc-cfg-native-heading-hidden { display: none !important; height: 0 !important; margin: 0 !important; padding: 0 !important; }
.rc-config-section-card .mdl-grid { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; display: flex !important; flex-direction: column !important; gap: 1.25rem !important; box-sizing: border-box !important; overflow: visible !important; position: relative !important; }
.rc-config-section-card .mdl-grid > .form-group:not(:has(.mdl-cell)):not(:has(input:not([type="hidden"]))) { position: absolute !important; width: 0 !important; height: 0 !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; pointer-events: none !important; }
.rc-cfg-accordion-body :is(.mdl-cell, [class*="mdl-cell--"], .col-12, .field, .p-field) { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; flex: 0 0 auto !important; min-height: unset !important; display: block !important; box-sizing: border-box !important; overflow: visible !important; }
.rc-cfg-accordion-body .mdl-cell:has(> .rc-cfg-native-heading-hidden) { display: none !important; margin: 0 !important; }
.rc-config-section-card :is(.form-group, .mdl-textfield, .mdl-selectfield, .input-field, .he-input-wrapper, .SumoSelect) { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; display: block !important; position: relative !important; box-sizing: border-box !important; }
.rc-config-section-card :is(.mdl-textfield:after, .mdl-textfield:before, .mdl-selectfield:after, .mdl-selectfield:before, .mdl-textfield__label:after, .mdl-selectfield__icon, .mdl-selectfield > i, .SumoSelect > .CaptionCont, .SumoSelect > .optWrapper, .select-wrapper span.caret, .req-ind, .required-indicator) { display: none !important; content: none !important; }
.rc-config-section-card .p-dropdown.w-full { max-width: min(620px, 100%) !important; height: 2.75rem !important; min-height: 2.75rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; }
.rc-config-section-card .p-dropdown.w-full .p-dropdown-label { padding: 0 0.25rem 0 1rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.rc-config-section-card :is(.control-label, label.mdl-textfield__label, label.mdl-selectfield__label, .mdl-cell > label, .form-group > label, .mdl-textfield > label, .field > label, .p-field > label):not(.mdl-switch):not(.mdl-checkbox):not(.rc-pv-switch-label) { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 600 !important; color: var(--text-primary) !important; margin: 0 0 0.375rem 0 !important; padding: 0 0 0 0.25rem !important; display: flex !important; align-items: center !important; position: static !important; top: auto !important; left: auto !important; transform: none !important; pointer-events: auto !important; width: 100% !important; line-height: 1.4 !important; }
.rc-config-section-card input[type="number"], .rc-config-section-card input[type="text"]:not(.rc-picker-q) { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.75rem !important; min-height: 2.75rem !important; padding: 0.5rem 1rem !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; width: 100% !important; max-width: 420px !important; box-sizing: border-box !important; -moz-appearance: textfield !important; }
.rc-config-section-card input#cfgSelfFederationUrlIn { max-width: 100% !important; }
.rc-config-section-card textarea { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; line-height: 1.45 !important; min-height: 5.5rem !important; padding: 0.75rem 1rem !important; border-radius: 0.75rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; width: 100% !important; max-width: 640px !important; box-sizing: border-box !important; resize: vertical !important; }
.rc-config-section-card input[type="number"]::-webkit-outer-spin-button, .rc-config-section-card input[type="number"]::-webkit-inner-spin-button { -webkit-appearance: none !important; margin: 0 !important; }
.rc-config-section-card div.flex.align-items-center.py-1 { padding: 0 !important; }
.rc-cfg-picker-box { border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.04)); padding: 1rem; display: flex; flex-direction: column; gap: 0.75rem; }
.rc-cfg-picker-top { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.5rem; }
.rc-cfg-picker-list { display: flex; flex-direction: column; gap: 0.5rem; max-height: 280px; overflow-y: auto; padding-right: 0.25rem; }
.rc-cfg-dev-row { display: flex; align-items: center; justify-content: space-between; gap: 0.75rem; min-height: 2.75rem; padding: 0.5rem 0.75rem; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--bg-primary); cursor: pointer; user-select: none; box-sizing: border-box; }
.rc-cfg-dev-row:hover { background: var(--surface-hover, rgba(128, 128, 128, 0.08)); }
.rc-tpl-preview { border: 1px dashed var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--bg-primary); padding: 1rem; display: flex; flex-direction: column; gap: 0.5rem; }
.rc-tpl-preview-hdr { font-size: 0.75rem; font-weight: 600; color: var(--text-secondary); text-transform: uppercase; letter-spacing: 0.03em; }
'''
    }
}

library(
    name: "HubNetworkMapperGraphJS",
    namespace: "rcHubNetworkMapper",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Interactive SVG Network Topology Map Engine (Star Radial Rings, Hierarchical Tree, and Circular Room Clusters with pan/zoom/drag), Topology-Diff Auto/Manual Refresh, Sortable & Filterable PrimeVue DataTable, Live Node Inspector Modal, and Fullscreen Embed Controller for Hub Network Mapper."
)

// ============================================================================
// SHARED TOPOLOGY MAP SVG ENGINE & LIVE POPUP / DIFF HELPERS
// ============================================================================

String getTopologyMapEngineJs() {
    return '''
window.HNM_PROTO_META = {
  all:     { label: "All Layers",     icon: "fa-layer-group" },
  zigbee:  { label: "Zigbee",         icon: "fa-tower-broadcast" },
  zwave:   { label: "Z-Wave",         icon: "fa-wave-square" },
  matter:  { label: "Matter / Thread",icon: "fa-circle-nodes" },
  lan:     { label: "LAN / Virtual",  icon: "fa-network-wired" },
  hubmesh: { label: "Hub Mesh",       icon: "fa-server" }
};

window.hnmVisualTierForNode = function(n) {
  if (!n) return "good";
  if (n.isOffline) return "offline";
  if (n.isCritRf) return "critical";
  if (n.isWeakRf || n.isAsymmetric) return "weak";
  if ((n.protocol === "zigbee" || n.protocol === "zwave") && n.lqi !== null && n.lqi !== undefined && Number(n.lqi) >= 180) {
    return "strong";
  }
  return "good";
};

window.hnmColorForTier = function(tier, dark) {
  if (tier === "offline" || tier === "critical") return dark ? "#f87171" : "#dc2626";
  if (tier === "weak") return dark ? "#fbbf24" : "#d97706";
  if (tier === "strong") return dark ? "#4ade80" : "#16a34a";
  return dark ? "#818cf8" : "#3f51b5";
};

window.hnmColorForNode = function(n, dark) {
  return window.hnmColorForTier(window.hnmVisualTierForNode(n), dark);
};

window.hnmComputeTopologySignature = function(snapObj) {
  var nodes = Array.isArray(snapObj && snapObj.nodes) ? snapObj.nodes.slice() : [];
  nodes.sort(function(a, b) { return natCmp(a.id, b.id); });
  var hubNm = (snapObj && snapObj.hub && snapObj.hub.name) ? String(snapObj.hub.name) : "";
  var hubsSig = Array.isArray(snapObj && snapObj.hubs)
    ? snapObj.hubs.map(function(h) { return String(h.id || "") + ":" + String(h.name || "") + ":" + (h.online === false ? "0" : "1"); }).join(",")
    : hubNm;
  var showRepPref = !(snapObj && snapObj.preferences && snapObj.preferences.showRepairRecommendations === false);
  return hubsSig + "||" + (showRepPref ? "R1" : "R0") + "||" + nodes.map(function(n) {
    var cCnt = String(Number(n.childCount || 0));
    return [
      String(n.id || ""),
      String(n.hubId || "hub"),
      String(n.name || ""),
      String(n.room || ""),
      String(n.protocol || ""),
      String(n.role || ""),
      String(n.parentNodeId || "hub"),
      n.isIndirectMesh ? "1" : "0",
      cCnt,
      (showRepPref && n.repairRecommended) ? "1" : "0",
      window.hnmVisualTierForNode(n)
    ].join("~");
  }).join("|");
};

window.HNM_SHOW_REPAIR_RECS = true;
window.HNM_MULTI_HUB_COUNT = 1;

window.HNM_ACTIVE_THRESHOLDS = {
  weakLqi: 120,
  criticalLqi: 70,
  weakRssi: -82,
  asymmetricCostDelta: 3,
  staleHours: 24
};

window.hnmSetActiveThresholds = function(thr) {
  if (!thr || typeof thr !== "object") return;
  window.HNM_ACTIVE_THRESHOLDS = {
    weakLqi: Number(thr.weakLqi || 120),
    criticalLqi: Number(thr.criticalLqi || 70),
    weakRssi: Number(thr.weakRssi !== undefined ? thr.weakRssi : -82),
    asymmetricCostDelta: Number(thr.asymmetricCostDelta || 3),
    staleHours: Number(thr.staleHours || 24)
  };
};

window.hnmBuildRfScaleGuideHtml = function(compact) {
  var t = window.HNM_ACTIVE_THRESHOLDS || {};
  var wLqi = Number(t.weakLqi || 120);
  var cLqi = Number(t.criticalLqi || 70);
  var wRssi = Number(t.weakRssi !== undefined ? t.weakRssi : -82);
  var cRssi = wRssi - 10;
  var asym = Number(t.asymmetricCostDelta || 3);
  var stale = Number(t.staleHours || 24);
  return '<div class="hnm-rf-guide-box">' +
    '<div class="hnm-rf-guide-title">RF Signal &amp; Health Guide</div>' +
    '<div class="hnm-rf-guide-row"><span class="hnm-rf-dot" style="background:#16a34a;"></span><span><strong class="text-900">Strong:</strong> LQI &ge; 180 &amp; RSSI &gt; ' + wRssi + ' dBm (excellent margin)</span></div>' +
    '<div class="hnm-rf-guide-row"><span class="hnm-rf-dot" style="background:#3f51b5;"></span><span><strong class="text-900">Good (Normal):</strong> LQI ' + wLqi + '&ndash;179 &amp; RSSI &gt; ' + wRssi + ' dBm (reliable normal RF / LAN)</span></div>' +
    '<div class="hnm-rf-guide-row"><span class="hnm-rf-dot" style="background:#d97706;"></span><span><strong class="text-900">Weak / Asym:</strong> LQI ' + cLqi + '&ndash;' + (wLqi - 1) + ', RSSI &le; ' + wRssi + ' dBm, or |inCost - outCost| &ge; ' + asym + '</span></div>' +
    '<div class="hnm-rf-guide-row"><span class="hnm-rf-dot" style="background:#dc2626;"></span><span><strong class="text-900">Critical / Offline:</strong> LQI &lt; ' + cLqi + ', RSSI &le; ' + cRssi + ' dBm, or silent &gt; ' + stale + 'h</span></div>' +
    (compact ? '' : '<div class="text-xs pt-1">LQI (0&ndash;255, higher is cleaner) measures packet link quality; RSSI (dBm, closer to 0 is stronger, e.g. -55 dBm beats -85 dBm) measures raw radio power; Neighbor Cost (1&ndash;7, 1 is best) measures 1-hop router path cost.</div>') +
  '</div>';
};

window.hnmBindLegendHoverTooltips = function(rootEl) {
  var root = rootEl || document;
  var t = window.HNM_ACTIVE_THRESHOLDS || {};
  var wLqi = Number(t.weakLqi || 120);
  var cLqi = Number(t.criticalLqi || 70);
  var wRssi = Number(t.weakRssi !== undefined ? t.weakRssi : -82);
  var asym = Number(t.asymmetricCostDelta || 3);
  var stale = Number(t.staleHours || 24);
  var tips = {
    strong: '<div class="hnm-pop-card"><div class="hnm-pop-hdr"><span class="hnm-pop-title">Strong Signal (LQI &ge; 180)</span><span class="hnm-status-pill st-healthy">Strong</span></div><div>Excellent radio link quality (<strong>LQI 180&ndash;255</strong>, <strong>RSSI &gt; ' + wRssi + ' dBm</strong>, and balanced neighbor cost). Ideal for Mains repeaters carrying child devices.</div>' + window.hnmBuildRfScaleGuideHtml(true) + '</div>',
    good: '<div class="hnm-pop-card"><div class="hnm-pop-hdr"><span class="hnm-pop-title">Good / Normal Signal</span><span class="hnm-status-pill st-healthy">Normal</span></div><div>Solid everyday mesh connectivity (<strong>LQI ' + wLqi + '&ndash;179</strong> and <strong>RSSI &gt; ' + wRssi + ' dBm</strong>, plus healthy LAN / Virtual / Hub Mesh devices). Normal operation with no action needed.</div>' + window.hnmBuildRfScaleGuideHtml(true) + '</div>',
    weak: '<div class="hnm-pop-card"><div class="hnm-pop-hdr"><span class="hnm-pop-title">Weak or Asymmetric RF</span><span class="hnm-status-pill st-weak">Weak / Asym</span></div><div>Marginal radio link (<strong>LQI ' + cLqi + '&ndash;' + (wLqi - 1) + '</strong>, <strong>RSSI &le; ' + wRssi + ' dBm</strong>, or one-way neighbor cost mismatch <strong>|inCost - outCost| &ge; ' + asym + '</strong>). May experience retries or delayed commands.</div>' + window.hnmBuildRfScaleGuideHtml(true) + '</div>',
    critical: '<div class="hnm-pop-card"><div class="hnm-pop-hdr"><span class="hnm-pop-title">Critical RF or Silent / Offline</span><span class="hnm-status-pill st-critical">Critical</span></div><div>Very low signal margin (<strong>LQI &lt; ' + cLqi + '</strong> or <strong>RSSI &le; ' + (wRssi - 10) + ' dBm</strong>) or no traffic for <strong>&gt; ' + stale + ' hours</strong> (or driver offline). High risk of dropped packets.</div>' + window.hnmBuildRfScaleGuideHtml(true) + '</div>',
    repair: '<div class="hnm-pop-card"><div class="hnm-pop-hdr"><span class="hnm-pop-title">Re-Pair Upgrade Candidate</span><span class="hnm-repair-pill">Re-pair</span></div><div>Marks RF devices with weak/critical/offline signal or a weak parent repeater when a much stronger Mains repeater exists nearby. Hover or click the node to see the exact expected <strong>+LQI gain</strong> and candidate repeaters.</div></div>'
  };
  root.querySelectorAll(".hnm-leg-item[data-leg-tier]").forEach(function(el) {
    var k = el.getAttribute("data-leg-tier");
    if (tips[k]) {
      el.setAttribute("data-help-width", "380");
      el.setAttribute("data-hover-html", tips[k]);
    }
  });
};

window.hnmSignalTierWord = function(n) {
  if (!n) return "Normal";
  if (n.isOffline) return "Silent / Offline";
  if (n.isCritRf) return "Critical RF";
  if (n.isAsymmetric) return "Asymmetric Cost";
  if (n.isWeakRf) return "Weak RF";
  if ((n.protocol === "zigbee" || n.protocol === "zwave") && n.lqi !== null && n.lqi !== undefined) {
    return Number(n.lqi) >= 180 ? "Strong" : "Good / Normal";
  }
  return "Normal (Non-RF)";
};

window.hnmFormatParentChainDisplay = function(n, includeSelf) {
  if (!n) return "Hub (Direct)";
  if (includeSelf && n.fullPathText) return String(n.fullPathText);
  if (n.parentChainText) return String(n.parentChainText);
  return String(n.parentLabel || "Hub (Direct)");
};

window.hnmBuildNodeHoverHtml = function(n) {
  if (!n) return "";
  var stCls = "st-" + String(n.status || "healthy");
  var rows = [];
  if (window.HNM_MULTI_HUB_COUNT > 1 && n.hubName) {
    rows.push(['Hub', escapeHtml(n.hubName)]);
  }
  rows.push(['Protocol &amp; Role', escapeHtml(n.roleLabel || n.protocol || "Device")]);
  var hopTxt = n.hopCount ? (" &middot; " + n.hopCount + (Number(n.hopCount) === 1 ? " hop" : " hops")) : "";
  rows.push(['Parent Chain', escapeHtml(window.hnmFormatParentChainDisplay(n, true)) + hopTxt]);
  if (Number(n.childCount || 0) > 0) {
    rows.push(['Routed Children', Number(n.childCount) + (Number(n.childCount) === 1 ? " child device" : " child devices")]);
  }
  if (n.shortId || n.dni) rows.push(['Network Addr', '<code>' + escapeHtml(n.shortId ? ("0x" + n.shortId) : n.dni) + '</code>']);
  if (n.lqi !== null && n.lqi !== undefined) {
    var rfStr = "LQI " + n.lqi + "/255";
    if (n.rssi !== null && n.rssi !== undefined) rfStr += " &middot; " + n.rssi + " dBm";
    rfStr += " (" + escapeHtml(window.hnmSignalTierWord(n)) + ")";
    rows.push(['Signal Quality', rfStr]);
  }
  if (n.inCost !== null && n.inCost !== undefined && n.outCost !== null && n.outCost !== undefined) {
    rows.push(['Neighbor Cost', "inCost " + n.inCost + " / outCost " + n.outCost + (n.isAsymmetric ? " (Asymmetric)" : " (1=best, 7=worst)")]);
  }
  if (n.messageCount !== null && n.messageCount !== undefined) {
    rows.push(['Zigbee Frames', String(n.messageCount) + ((n.rejoinCount !== null && n.rejoinCount !== undefined) ? (" &middot; " + n.rejoinCount + " rejoins") : "")]);
  }
  if (n.batteryPct !== null && n.batteryPct !== undefined) {
    rows.push(['Power', "Battery " + n.batteryPct + "%"]);
  } else if (n.powerSource) {
    rows.push(['Power', n.powerSource === "mains" ? "Mains Powered" : "Virtual / Local"]);
  }
  if (n.room) rows.push(['Room', escapeHtml(n.room)]);
  rows.push(['Last Activity', escapeHtml(n.lastActivityRel || "Unknown")]);
  var repairHtml = "";
  if (window.HNM_SHOW_REPAIR_RECS !== false && n.repairRecommended) {
    repairHtml = '<div class="hnm-repair-callout">' +
      '<div class="hnm-repair-hdr"><i class="fa-regular fa-circle-up"></i><span>Consider Re-Pairing for Better Signal</span></div>' +
      '<div><strong>Gain:</strong> ' + escapeHtml(n.repairGainText || "Stronger mesh route available") + '</div>' +
      (n.repairViaText ? ('<div><strong>Via repeater:</strong> ' + escapeHtml(n.repairViaText) + '</div>') : '') +
      '<div class="hnm-repair-note">Reminder: Re-pairing can require re-selecting or re-saving this device in Groups &amp; Scenes or apps afterwards.</div>' +
    '</div>';
  }
  var showRfScale = (n.protocol === "zigbee" || n.protocol === "zwave");
  return '<div class="hnm-pop-card" data-pop-node-id="' + escapeHtml(n.id || "") + '">' +
    '<div class="hnm-pop-hdr"><span class="hnm-pop-title">' + escapeHtml(n.name || "Node") + '</span><span class="hnm-status-pill ' + escapeHtml(stCls) + '">' + escapeHtml(n.statusLabel || "Healthy") + '</span></div>' +
    rows.map(function(r) { return '<div class="hnm-pop-row"><span class="hnm-pop-k">' + r[0] + '</span><span class="hnm-pop-v">' + r[1] + '</span></div>'; }).join("") +
    repairHtml +
    (showRfScale ? window.hnmBuildRfScaleGuideHtml(true) : '') +
    '<div class="text-xs text-500 pt-1">Click to open Node Inspector</div>' +
  '</div>';
};

window.hnmMatchesNumericExpr = function(val, rawExpr) {
  var expr = String(rawExpr || "").trim();
  if (!expr) return true;
  var low = expr.toLowerCase();
  if (low === "n/a" || low === "none" || low === "-") return (val === null || val === undefined);
  if (val === null || val === undefined) return false;
  var num = Number(val);
  var rng = expr.match(/^(-?\\d+(?:\\.\\d+)?)\\s*-\\s*(-?\\d+(?:\\.\\d+)?)$/);
  if (rng) {
    var a = Number(rng[1]), b = Number(rng[2]);
    return num >= Math.min(a, b) && num <= Math.max(a, b);
  }
  var cmp = expr.match(/^(<=|>=|!=|==|=|<|>)\\s*(-?\\d+(?:\\.\\d+)?)$/);
  if (cmp) {
    var op = cmp[1], t = Number(cmp[2]);
    if (op === "<=") return num <= t;
    if (op === ">=") return num >= t;
    if (op === "<") return num < t;
    if (op === ">") return num > t;
    if (op === "!=") return num !== t;
    return num === t;
  }
  if (/^-?\\d+(?:\\.\\d+)?$/.test(expr)) return String(num).indexOf(expr) === 0 || num === Number(expr);
  return false;
};

window.hnmMatchesFilterSpec = function(n, fSpec, nowMs, showRepair) {
  if (!n) return false;
  var sp = fSpec || {};
  if (sp.hub && sp.hub !== "all" && String(n.hubId || "hub") !== String(sp.hub)) return false;
  if (sp.protocol && sp.protocol !== "all" && n.protocol !== sp.protocol) return false;
  if (sp.q) {
    var ql = String(sp.q).toLowerCase();
    var hay = (String(n.name || "") + " " + String(n.shortId || "") + " " + String(n.dni || "") + " " + String(n.driver || "") + " " + String(n.hubName || "")).toLowerCase();
    if (hay.indexOf(ql) < 0) return false;
  }
  if (sp.status && sp.status !== "all") {
    if (sp.status === "repair") {
      if (!showRepair || !n.repairRecommended) return false;
    } else if (sp.status === "weak_any") {
      if (!n.isWeakRf && !n.isCritRf && !n.isAsymmetric) return false;
    } else if (String(n.status || "") !== String(sp.status)) {
      return false;
    }
  }
  if (sp.role && sp.role !== "all") {
    if (sp.role === "zb_router" && !(n.protocol === "zigbee" && n.role === "router")) return false;
    else if (sp.role === "zb_end" && !(n.protocol === "zigbee" && n.role !== "router")) return false;
    else if (sp.role in { zwave: 1, matter: 1, lan: 1, hubmesh: 1 } && n.protocol !== sp.role) return false;
  }
  if (sp.route && sp.route !== "all") {
    var isHubParent = !n.parentNodeId || n.parentNodeId === "hub" || String(n.parentNodeId).indexOf("hub_") === 0;
    if (sp.route === "direct" && (!isHubParent || Number(n.hopCount || 1) > 1)) return false;
    else if (sp.route === "multihop" && (isHubParent && Number(n.hopCount || 1) <= 1)) return false;
    else if (String(sp.route).indexOf("via_") === 0) {
      var wantRep = String(sp.route).substring(4);
      var inChain = Array.isArray(n.parentChainIds) ? (n.parentChainIds.indexOf(wantRep) >= 0) : (String(n.parentNodeId) === wantRep);
      if (!inChain) return false;
    }
  }
  if (sp.signal && !window.hnmMatchesNumericExpr(n.lqi, sp.signal)) return false;
  if (sp.activity && sp.activity !== "all") {
    var refMs = Number(nowMs || Date.now());
    var ageH = (n.lastActivityMs !== null && n.lastActivityMs !== undefined) ? ((refMs - Number(n.lastActivityMs)) / 3600000.0) : 999999;
    if (sp.activity === "offline" && !n.isOffline) return false;
    if (sp.activity === "le_1" && (n.isOffline || ageH > 1)) return false;
    if (sp.activity === "le_6" && (n.isOffline || ageH > 6)) return false;
    if (sp.activity === "le_24" && (n.isOffline || ageH > 24)) return false;
    if (sp.activity === "gt_24" && (!n.isOffline && ageH <= 24)) return false;
  }
  if (sp.room && sp.room !== "all") {
    var rLow = String(sp.room).trim().toLowerCase();
    var isUnassignedFilter = (rLow === "__unassigned__" || rLow === "no room" || rLow === "unassigned");
    if (isUnassignedFilter && n.room) return false;
    if (!isUnassignedFilter && String(n.room || "").toLowerCase() !== rLow) return false;
  }
  return true;
};
''' + "\n" + '''
window.hnmCreateTopologyController = function(opts) {
  var svgEl = opts.svgEl;
  var stageEl = opts.stageEl;
  var zoomInputEl = opts.zoomInputEl;
  var zoomPresetBtnEl = opts.zoomPresetBtnEl;
  var zoomPresetMenuEl = opts.zoomPresetMenuEl;
  var zoomComboEl = opts.zoomComboEl;
  var isEmbed = Boolean(opts.isEmbed);
  var minZoomPct = isEmbed ? 35 : 50;
  var maxZoomPct = 200;
  var globalZoomStorageKey = "hnm_global_zoom_pct";
  var onNodeClick = opts.onNodeClick || function() {};

  function readSavedZoomPct() {
    if (isEmbed) return 100;
    try {
      var raw = window.localStorage ? window.localStorage.getItem(globalZoomStorageKey) : null;
      if (raw !== null && raw !== "") {
        var pz = Math.round(Number(raw));
        if (isFinite(pz) && pz >= minZoomPct && pz <= maxZoomPct) return pz;
      }
    } catch (eZ) {}
    return 100;
  }

  function persistZoomPct(pct) {
    if (isEmbed) return;
    try {
      if (window.localStorage) window.localStorage.setItem(globalZoomStorageKey, String(pct));
    } catch (eZ2) {}
  }

  var initPct = readSavedZoomPct();
  var state = {
    layout: opts.initialLayout || "radial",
    nodes: [],
    edges: [],
    hub: { id: "hub", name: "Hubitat" },
    hubs: [{ id: "hub", name: "Hubitat", online: true }],
    hubLinks: [],
    radialRingGroups: [],
    roomCircles: [],
    selectedId: null,
    highlightQuery: "",
    hoveredId: null,
    pinnedPos: {},
    posMap: {},
    tx: 0,
    ty: 0,
    scale: initPct / 100.0,
    baseW: 1100,
    baseH: 640,
    isPanning: false,
    panStartX: 0,
    panStartY: 0,
    dragNodeId: null,
    dragMoved: false
  };

  function syncZoomInputAndPresets() {
    var pct = Math.round(state.scale * 100);
    if (zoomInputEl && document.activeElement !== zoomInputEl) {
      zoomInputEl.value = pct + "%";
    }
    if (zoomPresetMenuEl) {
      zoomPresetMenuEl.querySelectorAll(".hnm-zoom-opt").forEach(function(opt) {
        var opPct = Number(opt.getAttribute("data-zpct") || 0);
        opt.classList.toggle("is-active", opPct === pct);
      });
    }
  }

  function closeZoomPresetMenu() {
    if (zoomPresetMenuEl) zoomPresetMenuEl.classList.remove("is-open");
    if (zoomPresetBtnEl) zoomPresetBtnEl.setAttribute("aria-expanded", "false");
  }

  function updateTransform() {
    if (!svgEl) return;
    var g = svgEl.querySelector("#hnmViewportGroup");
    if (g) {
      g.setAttribute("transform", "translate(" + state.tx.toFixed(1) + "," + state.ty.toFixed(1) + ") scale(" + state.scale.toFixed(3) + ")");
    }
    syncZoomInputAndPresets();
  }

  function setZoomPct(rawPct, focalSvgX, focalSvgY) {
    var parsed = Number(rawPct);
    if (!isFinite(parsed)) parsed = Math.round(state.scale * 100);
    var pct = Math.min(Math.max(Math.round(parsed), minZoomPct), maxZoomPct);
    var prevZ = state.scale || 1.0;
    var nextZ = pct / 100.0;
    if (Math.abs(nextZ - prevZ) > 0.0001) {
      var fx = (typeof focalSvgX === "number") ? focalSvgX : (state.baseW * 0.5);
      var fy = (typeof focalSvgY === "number") ? focalSvgY : (state.baseH * 0.5);
      var wx = (fx - state.tx) / prevZ;
      var wy = (fy - state.ty) / prevZ;
      state.scale = nextZ;
      state.tx = fx - wx * nextZ;
      state.ty = fy - wy * nextZ;
    }
    updateTransform();
    persistZoomPct(pct);
    return pct;
  }

  function rfStrengthScore(nd) {
    if (nd.isOffline) return -200 + ((nd.lqi !== null && nd.lqi !== undefined) ? Number(nd.lqi) * 0.1 : 0);
    if (nd.lqi !== null && nd.lqi !== undefined) {
      var s = Number(nd.lqi);
      if (nd.rssi !== null && nd.rssi !== undefined) s += (Number(nd.rssi) + 100) * 0.01;
      return s;
    }
    if (nd.protocol === "zigbee" || nd.protocol === "zwave") return 130;
    return 125;
  }

  function estSvgTextWidth(str, isBold) {
    var s = String(str || "");
    var w = 0;
    for (var i = 0; i < s.length; i++) {
      var ch = s.charAt(i);
      if ("MW\u00C6\u00D8@#%".indexOf(ch) >= 0) w += 8.4;
      else if ("mwABCDFGHKNOPQRSTUVXYZ\u00C5023456789".indexOf(ch) >= 0) w += 7.35;
      else if ("iltjrI1!.,:;|()[] ".indexOf(ch) >= 0) w += 4.1;
      else w += 6.45;
    }
    if (isBold) w *= 1.06;
    return Math.ceil(w + 10);
  }

  function orderRoomsByCrossLinkAffinity(alphaRooms, roomAff) {
    if (alphaRooms.length <= 2) return alphaRooms.slice();
    var used = {};
    var chains = [];
    while (Object.keys(used).length < alphaRooms.length) {
      var bestA = "", bestB = "", bestSc = 0;
      for (var i = 0; i < alphaRooms.length; i++) {
        if (used[alphaRooms[i]]) continue;
        for (var j = i + 1; j < alphaRooms.length; j++) {
          if (used[alphaRooms[j]]) continue;
          var sc = (roomAff[alphaRooms[i]] && roomAff[alphaRooms[i]][alphaRooms[j]]) || 0;
          if (sc > bestSc) {
            bestSc = sc;
            bestA = alphaRooms[i];
            bestB = alphaRooms[j];
          }
        }
      }
      if (bestSc <= 0) break;
      var chain = [bestA, bestB];
      used[bestA] = true;
      used[bestB] = true;
      var grew = true;
      while (grew) {
        grew = false;
        var lEnd = chain[0], rEnd = chain[chain.length - 1];
        var nextCand = "", nextSide = "right", nextBest = 0;
        alphaRooms.forEach(function(cand) {
          if (used[cand]) return;
          var sL = (roomAff[lEnd] && roomAff[lEnd][cand]) || 0;
          var sR = (roomAff[rEnd] && roomAff[rEnd][cand]) || 0;
          if (sL > nextBest) { nextBest = sL; nextCand = cand; nextSide = "left"; }
          if (sR > nextBest) { nextBest = sR; nextCand = cand; nextSide = "right"; }
        });
        if (nextCand && nextBest > 0) {
          used[nextCand] = true;
          if (nextSide === "left") chain.unshift(nextCand);
          else chain.push(nextCand);
          grew = true;
        }
      }
      chains.push(chain);
    }
    var tour = [];
    chains.forEach(function(ch) { ch.forEach(function(rk) { tour.push(rk); }); });
    alphaRooms.forEach(function(rk) { if (!used[rk]) tour.push(rk); });

    var m = tour.length;
    if (m >= 4) {
      var scoreTour = function(arr) {
        var tot = 0;
        for (var k = 0; k < m; k++) {
          var a = arr[k], b = arr[(k + 1) % m], c = arr[(k + 2) % m];
          tot += ((roomAff[a] && roomAff[a][b]) || 0);
          tot += ((roomAff[a] && roomAff[a][c]) || 0) * 0.22;
        }
        return tot;
      };
      var curBest = scoreTour(tour);
      for (var pass = 0; pass < 4; pass++) {
        var improved = false;
        for (var s = 0; s < m - 1; s++) {
          for (var e = s + 1; e < m; e++) {
            if (s === 0 && e === m - 1) continue;
            var candTour = tour.slice(0, s).concat(tour.slice(s, e + 1).reverse(), tour.slice(e + 1));
            var candSc = scoreTour(candTour);
            if (candSc > curBest + 0.01) {
              tour = candTour;
              curBest = candSc;
              improved = true;
            }
          }
        }
        if (!improved) break;
      }
    }
    return tour;
  }

  function buildCrossRoomAffinityOrder(alphaRooms, scopeNodes, nodeMap, childrenByParent, hubIdMap, roomKeyOf) {
    var roomAff = {};
    var roomHubCnt = {};
    alphaRooms.forEach(function(ra) { roomAff[ra] = {}; roomHubCnt[ra] = {}; });
    scopeNodes.forEach(function(n) {
      var ra = roomKeyOf(n);
      if (!ra) return;
      var hid = String(n.hubId || "hub");
      if (!roomHubCnt[ra]) roomHubCnt[ra] = {};
      roomHubCnt[ra][hid] = (roomHubCnt[ra][hid] || 0) + 1;

      var pid = String(n.parentNodeId || hid);
      if (hubIdMap[pid] || !nodeMap[pid]) return;
      var rb = roomKeyOf(nodeMap[pid]);
      if (!rb || ra === rb) return;
      var hasOwnKids = Boolean(childrenByParent[n.id] && childrenByParent[n.id].length > 0);
      var linkWeight = hasOwnKids ? 28 : 12;
      if (!roomAff[ra]) roomAff[ra] = {};
      if (!roomAff[rb]) roomAff[rb] = {};
      roomAff[ra][rb] = (roomAff[ra][rb] || 0) + linkWeight;
      roomAff[rb][ra] = (roomAff[rb][ra] || 0) + linkWeight;
    });
    if (Object.keys(hubIdMap).length > 1) {
      for (var i = 0; i < alphaRooms.length; i++) {
        for (var j = i + 1; j < alphaRooms.length; j++) {
          var r1 = alphaRooms[i], r2 = alphaRooms[j];
          var h1 = Object.keys(roomHubCnt[r1] || {}).sort(function(a, b) { return (roomHubCnt[r1][b] || 0) - (roomHubCnt[r1][a] || 0); })[0];
          var h2 = Object.keys(roomHubCnt[r2] || {}).sort(function(a, b) { return (roomHubCnt[r2][b] || 0) - (roomHubCnt[r2][a] || 0); })[0];
          if (h1 && h1 === h2) {
            roomAff[r1][r2] = (roomAff[r1][r2] || 0) + 2.5;
            roomAff[r2][r1] = (roomAff[r2][r1] || 0) + 2.5;
          }
        }
      }
    }
    return orderRoomsByCrossLinkAffinity(alphaRooms, roomAff);
  }
''' + "\n" + '''
  function placeClusteredHubsAtCenter(hubsList, cx, cy, clusterR, nodesList, posOut, primaryHubId) {
    if (hubsList.length <= 1) {
      var h0 = hubsList[0];
      posOut[h0.id] = state.pinnedPos[h0.id]
        ? { x: state.pinnedPos[h0.id].x, y: state.pinnedPos[h0.id].y, tier: 0 }
        : { x: cx, y: cy, tier: 0 };
      return;
    }
    var sums = {};
    hubsList.forEach(function(hb, idx) { sums[hb.id] = { sx: 0, sy: 0, cnt: 0, idx: idx }; });
    (nodesList || []).forEach(function(n) {
      var pt = posOut[n.id];
      if (!pt) return;
      var hid = (n.hubId && sums[n.hubId]) ? n.hubId : primaryHubId;
      if (!sums[hid]) return;
      sums[hid].sx += (pt.x - cx);
      sums[hid].sy += (pt.y - cy);
      sums[hid].cnt += 1;
    });
    var orderedHubs = hubsList.slice().sort(function(a, b) {
      var sa = sums[a.id], sb = sums[b.id];
      var aa = (sa && sa.cnt > 0) ? Math.atan2(sa.sy / sa.cnt, sa.sx / sa.cnt) : (-Math.PI * 0.5 + (2.0 * Math.PI * (sa ? sa.idx : 0)) / hubsList.length);
      var ab = (sb && sb.cnt > 0) ? Math.atan2(sb.sy / sb.cnt, sb.sx / sb.cnt) : (-Math.PI * 0.5 + (2.0 * Math.PI * (sb ? sb.idx : 0)) / hubsList.length);
      return aa - ab;
    });
    var rotSumX = 0, rotSumY = 0;
    orderedHubs.forEach(function(hb, idx) {
      var baseSlotAng = (orderedHubs.length === 2) ? (idx === 0 ? Math.PI : 0) : ((-Math.PI * 0.5) + ((2.0 * Math.PI * idx) / orderedHubs.length));
      var sh = sums[hb.id];
      if (sh && sh.cnt > 0 && (Math.abs(sh.sx) > 1 || Math.abs(sh.sy) > 1)) {
        var wantAng = Math.atan2(sh.sy / sh.cnt, sh.sx / sh.cnt);
        var diff = wantAng - baseSlotAng;
        rotSumX += Math.cos(diff);
        rotSumY += Math.sin(diff);
      }
    });
    var rotOffset = (Math.abs(rotSumX) > 0.01 || Math.abs(rotSumY) > 0.01) ? Math.atan2(rotSumY, rotSumX) : 0;
    orderedHubs.forEach(function(hb, idx) {
      var baseSlotAng = (orderedHubs.length === 2) ? (idx === 0 ? Math.PI : 0) : ((-Math.PI * 0.5) + ((2.0 * Math.PI * idx) / orderedHubs.length));
      var finalAng = baseSlotAng + rotOffset;
      posOut[hb.id] = state.pinnedPos[hb.id]
        ? { x: state.pinnedPos[hb.id].x, y: state.pinnedPos[hb.id].y, tier: 0 }
        : { x: cx + clusterR * Math.cos(finalAng), y: cy + clusterR * Math.sin(finalAng), tier: 0 };
    });
  }

  function layoutClusteredRadialConstellation(hubsList, hubIdMap, primaryHubId, cx, cy, maxRadius, clusterR, allNodes, nodeMap, childrenByParent, posOut, ringGroupsOut) {
    if (!allNodes || allNodes.length === 0) {
      placeClusteredHubsAtCenter(hubsList, cx, cy, clusterR, [], posOut, primaryHubId);
      return;
    }
    var roomKeyOf = function(nd) {
      return String((nd && nd.room) || "zzz_unassigned").trim() || "zzz_unassigned";
    };

    var innerSpokes = [];
    var innerIds = {};
    allNodes.forEach(function(n) {
      var ownerHub = (n.hubId && hubIdMap[n.hubId]) ? String(n.hubId) : primaryHubId;
      var hasKids = Boolean(childrenByParent[n.id] && childrenByParent[n.id].length > 0);
      var pid = String(n.parentNodeId || ownerHub);
      if (!hubIdMap[pid] && !nodeMap[pid]) pid = ownerHub;
      if (hasKids || (Boolean(hubIdMap[pid]) && !n.isIndirectMesh)) {
        innerSpokes.push(n);
        innerIds[n.id] = true;
      }
    });

    var childFans = {};
    var grandChildFans = {};
    var freeOuter = [];
    allNodes.forEach(function(n) {
      if (innerIds[n.id]) return;
      var ownerHub = (n.hubId && hubIdMap[n.hubId]) ? String(n.hubId) : primaryHubId;
      var pid = String(n.parentNodeId || ownerHub);
      if (!hubIdMap[pid] && innerIds[pid]) {
        if (!childFans[pid]) childFans[pid] = [];
        childFans[pid].push(n);
      } else if (!hubIdMap[pid] && nodeMap[pid]) {
        if (!grandChildFans[pid]) grandChildFans[pid] = [];
        grandChildFans[pid].push(n);
      } else {
        freeOuter.push(n);
      }
    });

    var effR = Math.max(250, maxRadius - clusterR);
    var r1Inner = clusterR + Math.max(98, effR * 0.34);
    var r1Mid = clusterR + Math.max(122, effR * 0.43);
    var r1MidHigh = clusterR + Math.max(146, effR * 0.51);
    var rParent = clusterR + Math.max(154, effR * 0.54);
    var r1Outer = (innerSpokes.length > 8) ? (clusterR + Math.max(170, effR * 0.60)) : r1Inner;
    var rSubParent = clusterR + Math.max(196, effR * 0.69);
    var r2Inner = clusterR + Math.max(232, effR * 0.81);
    var r2Mid = clusterR + Math.max(258, effR * 0.90);
    var r2Outer = clusterR + Math.max(284, effR * 0.99);
    var hasAnyOuter = (freeOuter.length > 0) || (Object.keys(childFans).length > 0);

    if (!hasAnyOuter) {
      r1Inner = clusterR + Math.max(125, effR * 0.62);
      r1Mid = clusterR + Math.max(148, effR * 0.74);
      r1Outer = (innerSpokes.length > 12) ? (clusterR + Math.max(170, effR * 0.85)) : r1Inner;
      rParent = r1Outer;
      rSubParent = r1Outer;
      ringGroupsOut.push({ cx: cx, cy: cy, radii: (innerSpokes.length > 12) ? [r1Inner, r1Outer] : [r1Inner] });
    } else if (innerSpokes.length === 0) {
      ringGroupsOut.push({ cx: cx, cy: cy, radii: [r2Inner] });
    } else {
      ringGroupsOut.push({ cx: cx, cy: cy, radii: [rParent, r2Inner] });
    }
''' + "\n" + '''
    var sectors = [];
    var totalWeight = 0;
    var hubBuckets = (hubsList.length <= 1) ? [{ hubId: primaryHubId, nodes: allNodes }] : hubsList.map(function(hb) {
      return {
        hubId: String(hb.id),
        nodes: allNodes.filter(function(n) { return ((n.hubId && hubIdMap[n.hubId]) ? String(n.hubId) : primaryHubId) === String(hb.id); })
      };
    });

    hubBuckets.forEach(function(bucket) {
      var bNodes = bucket.nodes;
      if (!bNodes || bNodes.length === 0) return;
      var bSet = {};
      var roomsSet = {};
      bNodes.forEach(function(n) { bSet[n.id] = true; roomsSet[roomKeyOf(n)] = true; });
      var alphaRooms = Object.keys(roomsSet).sort(natCmp);
      var orderedRoomKeys = buildCrossRoomAffinityOrder(alphaRooms, bNodes, nodeMap, childrenByParent, hubIdMap, roomKeyOf);
      var roomOrderIdx = {};
      orderedRoomKeys.forEach(function(rk, idx) { roomOrderIdx[rk] = idx; });
      var roomCntTotal = Math.max(1, orderedRoomKeys.length);
      var signedRoomStep = function(fromIdx, toIdx) {
        if (fromIdx === undefined || toIdx === undefined || fromIdx === toIdx) return 0;
        var d = toIdx - fromIdx;
        while (d > roomCntTotal * 0.5) d -= roomCntTotal;
        while (d < -roomCntTotal * 0.5) d += roomCntTotal;
        return d;
      };
      var nodeBoundaryPull = function(nd, myRoomIdx) {
        var pull = 0;
        var pid = String(nd.parentNodeId || bucket.hubId);
        if (!hubIdMap[pid] && nodeMap[pid]) {
          var pRmIdx = roomOrderIdx[roomKeyOf(nodeMap[pid])];
          var pd = signedRoomStep(myRoomIdx, pRmIdx);
          if (pd !== 0) pull += (pd > 0 ? 1 : -1) * (2.6 / Math.max(1, Math.abs(pd)));
        }
        var allKids = childrenByParent[nd.id] || [];
        allKids.forEach(function(kd) {
          var kRmIdx = roomOrderIdx[roomKeyOf(kd)];
          var kdStep = signedRoomStep(myRoomIdx, kRmIdx);
          if (kdStep !== 0) pull += (kdStep > 0 ? 1 : -1) * (1.5 / Math.max(1, Math.abs(kdStep)));
        });
        return pull;
      };

      innerSpokes.filter(function(sp) { return bSet[sp.id]; }).forEach(function(sp) {
        var kids = childFans[sp.id];
        if (!kids || kids.length <= 1) return;
        var pRmIdx = roomOrderIdx[roomKeyOf(sp)];
        kids.sort(function(a, b) {
          var da = signedRoomStep(pRmIdx, roomOrderIdx[roomKeyOf(a)]);
          var db = signedRoomStep(pRmIdx, roomOrderIdx[roomKeyOf(b)]);
          if (da !== db) return da - db;
          return natCmp(a.name, b.name);
        });
      });

      orderedRoomKeys.forEach(function(rk, rIdx) {
        var roomItems = [];
        innerSpokes.filter(function(n) { return bSet[n.id] && roomKeyOf(n) === rk; }).forEach(function(sp) {
          var kids = childFans[sp.id] || [];
          var wt = (kids.length > 0) ? Math.max(1.65, kids.length * 1.25) : 1.12;
          roomItems.push({ kind: "spoke", node: sp, kids: kids, weight: wt, pull: nodeBoundaryPull(sp, rIdx), hubId: bucket.hubId });
        });
        freeOuter.filter(function(n) { return bSet[n.id] && roomKeyOf(n) === rk; }).forEach(function(fo) {
          roomItems.push({ kind: "outer", node: fo, kids: [], weight: 0.96, pull: nodeBoundaryPull(fo, rIdx), hubId: bucket.hubId });
        });
        roomItems.sort(function(a, b) {
          var pa = Math.abs(a.pull) > 0.05 ? a.pull : 0;
          var pb = Math.abs(b.pull) > 0.05 ? b.pull : 0;
          if (Math.abs(pa - pb) > 0.05) return pa - pb;
          if (a.kind !== b.kind) return a.kind === "spoke" ? -1 : 1;
          if (a.kids.length !== b.kids.length) return b.kids.length - a.kids.length;
          return natCmp(a.node.name, b.node.name);
        });
        roomItems.forEach(function(it) {
          sectors.push(it);
          totalWeight += it.weight;
        });
      });
    });

    var curAng = -Math.PI * 0.5;
    var nonParentSpokeIdx = 0;
    var outerRayIdx = 0;
    var innerRadiiCycle = (innerSpokes.length > 10) ? [r1Inner, r1Outer, r1Mid, r1MidHigh] : [r1Inner, r1Outer];
    var outerRadiiCycle = [r2Inner, r2Outer, r2Mid];

    sectors.forEach(function(sec) {
      var span = (2.0 * Math.PI * sec.weight) / Math.max(1.0, totalWeight);
      var midAng = curAng + span * 0.5;
      if (sec.kind === "spoke") {
        var nd = sec.node;
        var kids = sec.kids;
        var pid = String(nd.parentNodeId || sec.hubId);
        var isChainedSubParent = (!hubIdMap[pid] && Boolean(innerIds[pid]));
        var radUse;
        if (isChainedSubParent) {
          radUse = rSubParent;
        } else if (kids.length > 0 || (childrenByParent[nd.id] && childrenByParent[nd.id].length > 0)) {
          radUse = rParent;
        } else {
          radUse = innerRadiiCycle[nonParentSpokeIdx % innerRadiiCycle.length];
          nonParentSpokeIdx++;
        }
        if (state.pinnedPos[nd.id]) {
          posOut[nd.id] = { x: state.pinnedPos[nd.id].x, y: state.pinnedPos[nd.id].y, tier: (hasAnyOuter ? 1 : 2), angle: midAng, hubX: cx, hubY: cy };
        } else {
          posOut[nd.id] = { x: cx + radUse * Math.cos(midAng), y: cy + radUse * Math.sin(midAng), tier: (hasAnyOuter ? 1 : 2), angle: midAng, hubX: cx, hubY: cy };
        }
        var kCnt = kids.length;
        kids.forEach(function(kd, ki) {
          var fanSpan = span * 0.88;
          var kAng = (kCnt === 1) ? midAng : ((midAng - fanSpan * 0.5) + (fanSpan * (ki + 0.5) / kCnt));
          var kRad = isChainedSubParent ? r2Outer : ((kCnt >= 2) ? outerRadiiCycle[ki % outerRadiiCycle.length] : r2Inner);
          if (state.pinnedPos[kd.id]) {
            posOut[kd.id] = { x: state.pinnedPos[kd.id].x, y: state.pinnedPos[kd.id].y, tier: 2, angle: kAng, hubX: cx, hubY: cy };
          } else {
            posOut[kd.id] = { x: cx + kRad * Math.cos(kAng), y: cy + kRad * Math.sin(kAng), tier: 2, angle: kAng, hubX: cx, hubY: cy };
          }
          var gKids = grandChildFans[kd.id] || [];
          gKids.forEach(function(gk, gi) {
            var gAng = kAng + ((gi - (gKids.length - 1) * 0.5) * 0.08);
            var gRad = r2Outer + 30;
            posOut[gk.id] = state.pinnedPos[gk.id]
              ? { x: state.pinnedPos[gk.id].x, y: state.pinnedPos[gk.id].y, tier: 2, angle: gAng, hubX: cx, hubY: cy }
              : { x: cx + gRad * Math.cos(gAng), y: cy + gRad * Math.sin(gAng), tier: 2, angle: gAng, hubX: cx, hubY: cy };
          });
        });
      } else {
        var fo = sec.node;
        var oRad = ((freeOuter.length + innerSpokes.length) > 16) ? outerRadiiCycle[(outerRayIdx++) % outerRadiiCycle.length] : r2Inner;
        if (state.pinnedPos[fo.id]) {
          posOut[fo.id] = { x: state.pinnedPos[fo.id].x, y: state.pinnedPos[fo.id].y, tier: 2, angle: midAng, hubX: cx, hubY: cy };
        } else {
          posOut[fo.id] = { x: cx + oRad * Math.cos(midAng), y: cy + oRad * Math.sin(midAng), tier: 2, angle: midAng, hubX: cx, hubY: cy };
        }
      }
      curAng += span;
    });

    placeClusteredHubsAtCenter(hubsList, cx, cy, clusterR, allNodes, posOut, primaryHubId);
  }
''' + "\n" + '''
  function computePositions() {
    if (stageEl && !stageEl.classList.contains("is-fullscreen-stage") && stageEl.style.height) {
      stageEl.style.height = "";
    }
    var rect = stageEl ? stageEl.getBoundingClientRect() : { width: 1100, height: 640 };
    var w = Math.max(680, Math.round(rect.width || 1100));
    var h = Math.max(480, Math.round(rect.height || 640));

    var nodes = state.nodes || [];
    var hubsList = (Array.isArray(state.hubs) && state.hubs.length > 0) ? state.hubs : [state.hub || { id: "hub", name: "Hubitat", online: true }];
    var hubIdMap = {};
    hubsList.forEach(function(hb) { hubIdMap[String(hb.id || "hub")] = hb; });
    var primaryHubId = String(hubsList[0].id || "hub");

    var nodeMap = {};
    nodes.forEach(function(n) { nodeMap[String(n.id)] = n; });
    var childrenByParent = {};
    nodes.forEach(function(n) {
      var ownerHub = (n.hubId && hubIdMap[n.hubId]) ? String(n.hubId) : primaryHubId;
      var pid = String(n.parentNodeId || ownerHub);
      if (!hubIdMap[pid] && (!nodeMap[pid] || pid === String(n.id))) pid = ownerHub;
      if (!childrenByParent[pid]) childrenByParent[pid] = [];
      childrenByParent[pid].push(n);
    });

    var applyWorldFitScale = function(neededW, neededH) {
      var fit = Math.max(1.0, neededW / Math.max(1, w), neededH / Math.max(1, h));
      if (fit > 1.001) {
        w = Math.round(w * fit);
        h = Math.round(h * fit);
      }
      state.baseW = w;
      state.baseH = h;
      if (svgEl) svgEl.setAttribute("viewBox", "0 0 " + w + " " + h);
    };
    applyWorldFitScale(w, h);

    var cx = w * 0.5;
    var cy = h * 0.5;
    var pos = {};
    state.roomCircles = [];
    state.radialRingGroups = [];

    if (state.layout === "rooms") {
      var orphans = [];
      var byRoom = {};
      var roomNameOf = function(nd) {
        var rk = String((nd && nd.room) || "").trim();
        return (!rk || rk.toLowerCase() === "unassigned") ? "" : rk;
      };
      nodes.forEach(function(n) {
        var rk = roomNameOf(n);
        if (!rk) {
          orphans.push(n);
        } else {
          if (!byRoom[rk]) byRoom[rk] = [];
          byRoom[rk].push(n);
        }
      });
      var alphaRoomKeys = Object.keys(byRoom).sort(natCmp);
      var roomKeys = buildCrossRoomAffinityOrder(alphaRoomKeys, nodes, nodeMap, childrenByParent, hubIdMap, roomNameOf);
      var roomOrderIdx = {};
      roomKeys.forEach(function(rk, idx) { roomOrderIdx[rk] = idx; });
      var totalRoomsCnt = Math.max(1, roomKeys.length);
      var signedRoomOrbitStep = function(fromIdx, toIdx) {
        if (fromIdx === undefined || toIdx === undefined || fromIdx === toIdx) return 0;
        var d = toIdx - fromIdx;
        while (d > totalRoomsCnt * 0.5) d -= totalRoomsCnt;
        while (d < -totalRoomsCnt * 0.5) d += totalRoomsCnt;
        return d;
      };
      var roomCircleLateralPull = function(nd, myRoomIdx) {
        var pull = 0;
        var ownerHub = (nd.hubId && hubIdMap[nd.hubId]) ? String(nd.hubId) : primaryHubId;
        var pid = String(nd.parentNodeId || ownerHub);
        if (!hubIdMap[pid] && nodeMap[pid]) {
          var pRm = roomNameOf(nodeMap[pid]);
          if (pRm && roomOrderIdx[pRm] !== undefined) {
            var pd = signedRoomOrbitStep(myRoomIdx, roomOrderIdx[pRm]);
            if (pd !== 0) pull += (pd > 0 ? 1 : -1) * (2.6 / Math.max(1, Math.abs(pd)));
          }
        }
        (childrenByParent[nd.id] || []).forEach(function(kd) {
          var kRm = roomNameOf(kd);
          if (kRm && roomOrderIdx[kRm] !== undefined) {
            var kdStep = signedRoomOrbitStep(myRoomIdx, roomOrderIdx[kRm]);
            if (kdStep !== 0) pull += (kdStep > 0 ? 1 : -1) * (1.5 / Math.max(1, Math.abs(kdStep)));
          }
        });
        return pull;
      };

      var hClusterR = (hubsList.length <= 1) ? 0 : ((hubsList.length === 2) ? 52 : Math.min(88, 34 + hubsList.length * 14));
      var orRing = (orphans.length > 0) ? (hClusterR + Math.max(46, 32 + Math.sqrt(orphans.length) * 15)) : 0;
      var centerR = (orphans.length === 0)
        ? ((hubsList.length <= 1) ? 52 : (hClusterR + 44))
        : Math.min(186, Math.max(76, orRing + 26));
      var roomRadii = {};
      var maxRoomR = 0;
      var perimNeeded = 0;
      roomKeys.forEach(function(rk) {
        var cnt = byRoom[rk].length;
        var rr = Math.max(76, 52 + Math.sqrt(cnt) * 42);
        roomRadii[rk] = rr;
        if (rr > maxRoomR) maxRoomR = rr;
        perimNeeded += (2.0 * rr + 54.0);
      });

      var aspect = Math.min(1.45, Math.max(1.0, w / Math.max(1, h)));
      var minOrbitAvg = (roomKeys.length > 0) ? Math.max(centerR + maxRoomR + 58, perimNeeded / (2.0 * Math.PI)) : 0;
      var orbitRy = (roomKeys.length > 0) ? Math.max(centerR + maxRoomR + 52, minOrbitAvg / Math.sqrt(aspect)) : 0;
      var orbitRx = orbitRy * aspect;

      if (roomKeys.length > 0) {
        applyWorldFitScale(2.0 * (orbitRx + maxRoomR + 96), 2.0 * (orbitRy + maxRoomR + 74));
        cx = w * 0.5;
        cy = h * 0.5;
      }

      state.roomCircles.push({
        name: orphans.length > 0 ? ("Unassigned (" + orphans.length + ")") : "",
        x: cx,
        y: cy,
        r: centerR,
        lx: cx,
        ly: cy + centerR + 16,
        anchor: "middle",
        isCenter: true
      });

      if (orphans.length > 0) {
        var sortedOrphans = orphans.slice().sort(function(a, b) {
          var ds = rfStrengthScore(b) - rfStrengthScore(a);
          return Math.abs(ds) > 0.01 ? ds : natCmp(a.name, b.name);
        });
        sortedOrphans.forEach(function(nd, idx) {
          if (state.pinnedPos[nd.id]) {
            pos[nd.id] = { x: state.pinnedPos[nd.id].x, y: state.pinnedPos[nd.id].y, tier: 1 };
            return;
          }
          var ang = (-Math.PI * 0.5) + ((2.0 * Math.PI * idx) / sortedOrphans.length);
          pos[nd.id] = { x: cx + orRing * Math.cos(ang), y: cy + orRing * Math.sin(ang), tier: 1 };
        });
      }

      if (roomKeys.length > 0) {
        var totalArcWeight = 0;
        roomKeys.forEach(function(rk) { totalArcWeight += (roomRadii[rk] + 18); });
        var curAng = -Math.PI * 0.5;
        roomKeys.forEach(function(rk, rIdx) {
          var rr = roomRadii[rk];
          var spanAng = (2.0 * Math.PI * (rr + 18)) / Math.max(1, totalArcWeight);
          var ang = curAng + spanAng * 0.5;
          curAng += spanAng;

          var rcx = cx + orbitRx * Math.cos(ang);
          var rcy = cy + orbitRy * Math.sin(ang);
          var dx = cx - rcx;
          var dy = cy - rcy;
          var dist = Math.max(1, Math.sqrt(dx * dx + dy * dy));
          var ux = dx / dist;
          var uy = dy / dist;
          var px = -uy;
          var py = ux;

          var lx = rcx - ux * (rr + 16);
          var ly = rcy - uy * (rr + 16) + 4;
          var lAnchor = (ux < -0.42) ? "start" : ((ux > 0.42) ? "end" : "middle");
          var rNodes = byRoom[rk].slice().sort(function(a, b) {
            var ds = rfStrengthScore(b) - rfStrengthScore(a);
            return Math.abs(ds) > 0.01 ? ds : natCmp(a.name, b.name);
          });
          state.roomCircles.push({
            name: rk + " (" + rNodes.length + ")",
            x: rcx,
            y: rcy,
            r: rr,
            lx: lx,
            ly: ly,
            anchor: lAnchor,
            isCenter: false
          });

          var m = rNodes.length;
          if (m === 1) {
            var only = rNodes[0];
            if (state.pinnedPos[only.id]) {
              pos[only.id] = { x: state.pinnedPos[only.id].x, y: state.pinnedPos[only.id].y, tier: 1 };
            } else {
              var d1 = Math.min(14, (rr - 20) * 0.28);
              var latPull1 = roomCircleLateralPull(only, rIdx);
              var latOff1 = Math.abs(latPull1) > 0.05 ? ((latPull1 > 0 ? 1 : -1) * Math.min(16, (rr - 24) * 0.34)) : 0;
              pos[only.id] = { x: rcx + ux * d1 + px * latOff1, y: rcy + uy * d1 + py * latOff1, tier: 1 };
            }
          } else {
            var rows = (m <= 2) ? 2 : Math.min(7, Math.max(2, Math.ceil(Math.sqrt(m * 1.35))));
            var cursor = 0;
            for (var row = 0; row < rows && cursor < m; row++) {
              var remNodes = m - cursor;
              var remRows = rows - row;
              var take = (row === 0 && rows >= 2 && m >= 4)
                ? Math.min(2, Math.ceil(remNodes / remRows))
                : Math.ceil(remNodes / remRows);
              var sNorm = 0.71 - (1.42 * row / Math.max(1, rows - 1));
              var dOff = sNorm * (rr - 22);
              var availHalfW = Math.sqrt(Math.max(0, ((rr - 24) * (rr - 24)) - (dOff * dOff)));
              var rowSlice = rNodes.slice(cursor, cursor + take);
              cursor += rowSlice.length;
              var hasLateralPull = rowSlice.some(function(rn) { return Math.abs(roomCircleLateralPull(rn, rIdx)) > 0.05; });
              var slotOrder = [];
              if (rowSlice.length === 1) {
                var pSingle = roomCircleLateralPull(rowSlice[0], rIdx);
                slotOrder = [Math.abs(pSingle) > 0.05 ? ((pSingle > 0 ? 1 : -1) * Math.min(22, availHalfW * 0.50)) : 0];
              } else {
                var rawSlots = [];
                for (var si = 0; si < rowSlice.length; si++) {
                  rawSlots.push(((si / (rowSlice.length - 1)) * 2.0 - 1.0) * availHalfW * 0.90);
                }
                if (hasLateralPull) {
                  rawSlots.sort(function(a, b) { return a - b; });
                  rowSlice.sort(function(a, b) {
                    var pa = roomCircleLateralPull(a, rIdx);
                    var pb = roomCircleLateralPull(b, rIdx);
                    if (Math.abs(pa - pb) > 0.05) return pa - pb;
                    return natCmp(a.name, b.name);
                  });
                } else {
                  rawSlots.sort(function(a, b) { return Math.abs(a) - Math.abs(b); });
                }
                slotOrder = rawSlots;
              }
              for (var k = 0; k < rowSlice.length; k++) {
                var nd = rowSlice[k];
                if (state.pinnedPos[nd.id]) {
                  pos[nd.id] = { x: state.pinnedPos[nd.id].x, y: state.pinnedPos[nd.id].y, tier: 1 };
                } else {
                  var lat = slotOrder[k] || 0;
                  pos[nd.id] = { x: rcx + ux * dOff + px * lat, y: rcy + uy * dOff + py * lat, tier: 1 };
                }
              }
            }
          }
        });
      }
      placeClusteredHubsAtCenter(hubsList, cx, cy, hClusterR, nodes, pos, primaryHubId);
    } else if (state.layout === "tree") {
      var tier1List = nodes.filter(function(n) {
        var hasKids = (childrenByParent[n.id] && childrenByParent[n.id].length > 0);
        return hasKids || ((n.role === "router" || n.role === "peer_hub") && !n.isIndirectMesh);
      }).sort(function(a, b) {
        var hc = natCmp(a.hubId || primaryHubId, b.hubId || primaryHubId);
        if (hc !== 0) return hc;
        var rc = natCmp(a.room || "", b.room || "");
        return rc !== 0 ? rc : natCmp(a.name, b.name);
      });
      var tier1Ids = {};
      tier1List.forEach(function(r) { tier1Ids[r.id] = true; });
      var tier2Raw = nodes.filter(function(d) { return !tier1Ids[d.id]; });

      var maxRowCnt = Math.max(tier1List.length, tier2Raw.length, hubsList.length * 3);
      if (maxRowCnt > 12) {
        applyWorldFitScale(Math.max(w, maxRowCnt * 72 + 150), Math.max(h, 740));
        cx = w * 0.5;
        cy = h * 0.5;
      }

      var treeHubSpacing = Math.min(144, Math.max(106, (w - 160) / Math.max(2, hubsList.length + 2)));
      hubsList.forEach(function(hb, hi) {
        var hx = (hubsList.length === 1) ? cx : (cx + (hi - (hubsList.length - 1) * 0.5) * treeHubSpacing);
        pos[hb.id] = state.pinnedPos[hb.id] ? { x: state.pinnedPos[hb.id].x, y: state.pinnedPos[hb.id].y, tier: 0 } : { x: hx, y: 64, tier: 0 };
      });

      var tier1X = {};
      var roomMeanX = {};
      var roomSums = {};
      var yOffsets = [0, 38, -32, 72];
      var placeRow = function(arr, yBase, stagger, recordX) {
        var cnt = arr.length;
        if (cnt === 0) return;
        var margin = 64;
        arr.forEach(function(nd, idx) {
          var px = (cnt === 1) ? cx : (margin + ((w - margin * 2) * idx / (cnt - 1)));
          var py = yBase + ((stagger && cnt > 10) ? yOffsets[idx % yOffsets.length] : 0);
          if (state.pinnedPos[nd.id]) {
            px = state.pinnedPos[nd.id].x;
            py = state.pinnedPos[nd.id].y;
          }
          pos[nd.id] = { x: px, y: py, tier: 1 };
          if (recordX) {
            tier1X[nd.id] = px;
            var rmKey = (nd.hubId || primaryHubId) + "::" + (nd.room || "");
            if (nd.room) {
              if (!roomSums[rmKey]) roomSums[rmKey] = { sum: 0, cnt: 0 };
              roomSums[rmKey].sum += px;
              roomSums[rmKey].cnt += 1;
            }
          }
        });
      };
      if (tier1List.length > 0 && tier2Raw.length > 0) {
        placeRow(tier1List, Math.round(h * 0.38), tier1List.length > 10, true);
        Object.keys(roomSums).forEach(function(rk) { roomMeanX[rk] = roomSums[rk].sum / roomSums[rk].cnt; });
        var tier2List = tier2Raw.slice().sort(function(a, b) {
          var hxa = pos[a.hubId || primaryHubId] ? pos[a.hubId || primaryHubId].x : cx;
          var hxb = pos[b.hubId || primaryHubId] ? pos[b.hubId || primaryHubId].x : cx;
          var rmKa = (a.hubId || primaryHubId) + "::" + (a.room || "");
          var rmKb = (b.hubId || primaryHubId) + "::" + (b.room || "");
          var ax = (a.parentNodeId && tier1X[a.parentNodeId] !== undefined) ? tier1X[a.parentNodeId] : ((a.room && roomMeanX[rmKa] !== undefined) ? roomMeanX[rmKa] : hxa);
          var bx = (b.parentNodeId && tier1X[b.parentNodeId] !== undefined) ? tier1X[b.parentNodeId] : ((b.room && roomMeanX[rmKb] !== undefined) ? roomMeanX[rmKb] : hxb);
          if (Math.abs(ax - bx) > 0.5) return ax - bx;
          var rc = natCmp(a.room || "", b.room || "");
          return rc !== 0 ? rc : natCmp(a.name, b.name);
        });
        placeRow(tier2List, Math.round(h * 0.76), true, false);
      } else {
        placeRow(nodes, Math.round(h * 0.62), true, false);
      }
    } else {
      var radialHubClusterR = (hubsList.length <= 1) ? 0 : ((hubsList.length === 2) ? 54 : Math.min(92, 36 + hubsList.length * 14));
      var desiredDim = Math.max(Math.min(w, h), Math.min(1480, 480 + nodes.length * 10.6 + radialHubClusterR * 2.4));
      if (desiredDim > Math.min(w, h)) {
        var sc1 = desiredDim / Math.max(1, Math.min(w, h));
        applyWorldFitScale(w * sc1, h * sc1);
        cx = w * 0.5;
        cy = h * 0.5;
      }
      var maxR1 = Math.min(w, h) * 0.445;
      layoutClusteredRadialConstellation(hubsList, hubIdMap, primaryHubId, cx, cy, maxR1, radialHubClusterR, nodes, nodeMap, childrenByParent, pos, state.radialRingGroups);
    }
    state.posMap = pos;
  }
''' + "\n" + '''
  function getHubTitleOffsetY(hubsList, hi, hp, midY) {
    if (!hubsList || hubsList.length <= 1 || state.layout === "tree") return 36;
    if (hp.y < midY - 10) return -29;
    if (hp.y > midY + 10) return 36;
    if (hubsList.length >= 2) {
      var wSum = estSvgTextWidth(String(hubsList[0].name || "Hubitat"), true) + estSvgTextWidth(String(hubsList[1].name || "Hubitat"), true);
      if (wSum > 94) return (hi % 2 === 0) ? 36 : -29;
    }
    return 36;
  }

  function resolveNonOverlappingLabels(hubsList, roomCircles, nodesList, posMap, activeParentChildCnt) {
    var obstacles = [];
    var midY = state.baseH * 0.5;
    (Array.isArray(hubsList) ? hubsList : []).forEach(function(hb, hi) {
      var hp = posMap[hb.id];
      if (!hp) return;
      obstacles.push({ cx: hp.x, cy: hp.y, w: 52, h: 52 });
      var hNm = String(hb.name || "Hubitat");
      var hOffY = getHubTitleOffsetY(hubsList, hi, hp, midY);
      obstacles.push({ cx: hp.x, cy: hp.y + hOffY - 3, w: estSvgTextWidth(hNm, true) + 6, h: 17 });
    });
    (Array.isArray(roomCircles) ? roomCircles : []).forEach(function(rc) {
      if (!rc || !rc.name) return;
      var rw = estSvgTextWidth(rc.name, true) + 8;
      var rcx = rc.lx;
      if (rc.anchor === "start") rcx = rc.lx + rw * 0.5;
      else if (rc.anchor === "end") rcx = rc.lx - rw * 0.5;
      obstacles.push({ cx: rcx, cy: rc.ly - 4, w: rw, h: 17 });
    });

    var boxes = [];
    nodesList.forEach(function(n, idx) {
      var pt = posMap[n.id];
      if (!pt) return;
      var childCnt = Math.max(Number(activeParentChildCnt[n.id] || 0), Number(n.childCount || 0));
      var isParent = (childCnt > 0);
      var rad = isParent ? (childCnt >= 100 ? 13.2 : 11.6) : 8.8;
      var outerAllowance = isParent ? (rad + 4.0) : rad;
      obstacles.push({ cx: pt.x, cy: pt.y, w: outerAllowance * 2 + 12, h: outerAllowance * 2 + 12, ownerId: n.id });

      var fullName = String(n.name || "");
      var lw = estSvgTextWidth(fullName, isParent);
      var lh = 17.5;
      var prefCx = pt.x;
      var prefCy = pt.y + outerAllowance + 12.5;

      if (state.layout === "radial" && pt.tier === 2 && pt.angle !== undefined) {
        var ca = Math.cos(pt.angle), sa = Math.sin(pt.angle);
        if (ca > 0.24) {
          prefCx = pt.x + outerAllowance + 8 + lw * 0.5;
          prefCy = pt.y + sa * 3.0;
        } else if (ca < -0.24) {
          prefCx = pt.x - outerAllowance - 8 - lw * 0.5;
          prefCy = pt.y + sa * 3.0;
        } else {
          prefCx = pt.x + ca * 14.0;
          prefCy = (sa >= 0) ? (pt.y + outerAllowance + 13.0) : (pt.y - outerAllowance - 13.0);
        }
      }

      boxes.push({
        id: n.id,
        idx: idx,
        shortName: fullName,
        isParent: isParent,
        nodeX: pt.x,
        nodeY: pt.y,
        outerR: outerAllowance,
        prefCx: prefCx,
        prefCy: prefCy,
        cx: prefCx,
        cy: prefCy,
        w: lw,
        h: lh
      });
    });

    var nB = boxes.length;
    for (var iter = 0; iter < 64; iter++) {
      var allowSpring = (iter < 40);
      if (allowSpring) {
        for (var s = 0; s < nB; s++) {
          var sb = boxes[s];
          sb.cx += (sb.prefCx - sb.cx) * 0.05;
          sb.cy += (sb.prefCy - sb.cy) * 0.05;
        }
      }
      for (var i = 0; i < nB; i++) {
        var a = boxes[i];
        for (var j = i + 1; j < nB; j++) {
          var b = boxes[j];
          var dx = b.cx - a.cx;
          var dy = b.cy - a.cy;
          var reqX = (a.w + b.w) * 0.5 + 10.0;
          if (Math.abs(dx) >= reqX) continue;
          var reqY = (a.h + b.h) * 0.5 + 6.0;
          if (Math.abs(dy) >= reqY) continue;

          var penX = reqX - Math.abs(dx);
          var penY = reqY - Math.abs(dy);
          var dirY = (Math.abs(dy) > 0.25) ? (dy > 0 ? 1 : -1) : ((Math.abs(b.nodeY - a.nodeY) > 0.5) ? (b.nodeY > a.nodeY ? 1 : -1) : (b.idx > a.idx ? 1 : -1));
          var dirX = (Math.abs(dx) > 0.25) ? (dx > 0 ? 1 : -1) : ((b.nodeX >= a.nodeX) ? 1 : -1);
          var pushY = penY * 0.55;
          var pushX = Math.min(12.5, penX * 0.20);
          a.cy -= dirY * pushY;
          b.cy += dirY * pushY;
          a.cx -= dirX * pushX;
          b.cx += dirX * pushX;
        }
        for (var oi = 0; oi < obstacles.length; oi++) {
          var ob = obstacles[oi];
          var odx = a.cx - ob.cx;
          var ody = a.cy - ob.cy;
          var oReqX = (a.w + ob.w) * 0.5 + 4.5;
          if (Math.abs(odx) >= oReqX) continue;
          var oReqY = (a.h + ob.h) * 0.5 + 4.5;
          if (Math.abs(ody) >= oReqY) continue;
          var oPenX = oReqX - Math.abs(odx);
          var oPenY = oReqY - Math.abs(ody);
          if (oPenY <= oPenX * 1.4) {
            var oDirY = (Math.abs(ody) > 0.2) ? (ody >= 0 ? 1 : -1) : 1;
            a.cy += oDirY * oPenY * 0.78;
          } else {
            var oDirX = (Math.abs(odx) > 0.2) ? (odx >= 0 ? 1 : -1) : 1;
            a.cx += oDirX * oPenX * 0.78;
          }
        }
        if (allowSpring) {
          var tdx = a.cx - a.nodeX;
          var tdy = a.cy - a.nodeY;
          var tDist = Math.sqrt(tdx * tdx + tdy * tdy);
          var maxDrift = a.w * 0.5 + a.outerR + 74;
          if (tDist > maxDrift && tDist > 1) {
            var pullBack = (tDist - maxDrift) / tDist;
            a.cx -= tdx * pullBack;
            a.cy -= tdy * pullBack;
          }
        }
      }
    }

    var outById = {};
    boxes.forEach(function(b) {
      var nearX = Math.max(b.cx - b.w * 0.5, Math.min(b.nodeX, b.cx + b.w * 0.5));
      var nearY = Math.max(b.cy - b.h * 0.5, Math.min(b.nodeY, b.cy + b.h * 0.5));
      var edgeGap = Math.sqrt((nearX - b.nodeX) * (nearX - b.nodeX) + (nearY - b.nodeY) * (nearY - b.nodeY)) - b.outerR;
      outById[b.id] = {
        shortName: b.shortName,
        localX: b.cx - b.nodeX,
        localY: (b.cy - b.nodeY) + 4.1,
        nearLocalX: nearX - b.nodeX,
        nearLocalY: nearY - b.nodeY,
        showLeader: (edgeGap > 11.0),
        minX: b.cx - b.w * 0.5,
        maxX: b.cx + b.w * 0.5,
        minY: b.cy - b.h * 0.5,
        maxY: b.cy + b.h * 0.5
      };
    });
    return outById;
  }

  function render() {
    if (!svgEl) return;
    computePositions();
    var dark = isHnmDarkTheme();
    var cardStroke = dark ? "#1e1e24" : "#ffffff";
    var txtCol = dark ? "#e5e7eb" : "#1e293b";
    var subCol = dark ? "#9ca3af" : "#64748b";
    var ringStroke = dark ? "rgba(148,163,184,0.16)" : "rgba(100,116,139,0.20)";
    var roomFill = dark ? "rgba(38,38,48,0.56)" : "rgba(255,255,255,0.72)";
    var roomBorder = dark ? "rgba(148,163,184,0.26)" : "rgba(100,116,139,0.24)";
    var centerFill = dark ? "rgba(63,81,181,0.10)" : "rgba(63,81,181,0.06)";
    var centerBorder = dark ? "rgba(129,140,248,0.34)" : "rgba(63,81,181,0.28)";
    var showRepair = (window.HNM_SHOW_REPAIR_RECS !== false);

    var hubsList = (Array.isArray(state.hubs) && state.hubs.length > 0) ? state.hubs : [state.hub || { id: "hub", name: "Hubitat", online: true }];
    var validNodeIds = {};
    hubsList.forEach(function(hb) { validNodeIds[hb.id] = true; });
    var hubIdSet = {};
    hubsList.forEach(function(hb) { hubIdSet[hb.id] = true; });
    var primaryHubId = String(hubsList[0].id || "hub");

    var q = String(state.highlightQuery || "").trim().toLowerCase();
    var matchedIds = {};
    var hasFilterHighlight = false;
    if (q) {
      hasFilterHighlight = true;
      state.nodes.forEach(function(n) {
        var hay = (String(n.name || "") + " " + String(n.room || "") + " " + String(n.shortId || "") + " " + String(n.parentLabel || "") + " " + String(n.hubName || "")).toLowerCase();
        if (hay.indexOf(q) >= 0) {
          matchedIds[n.id] = true;
          if (n.parentNodeId) matchedIds[n.parentNodeId] = true;
        }
      });
    } else if (state.hoveredId) {
      hasFilterHighlight = true;
      matchedIds[state.hoveredId] = true;
      state.edges.forEach(function(e) {
        if (e.target === state.hoveredId) matchedIds[e.source] = true;
        if (e.source === state.hoveredId) matchedIds[e.target] = true;
      });
    }

    var haloBg = dark ? "#18181f" : "#f8fafc";
    var haloStyle = ' style="paint-order:stroke;stroke:' + haloBg + ';stroke-width:3.2px;stroke-linejoin:round;"';

    var nodeById = {};
    state.nodes.forEach(function(n) {
      validNodeIds[n.id] = true;
      nodeById[n.id] = n;
    });

    var activeParentChildCnt = {};
    state.edges.forEach(function(e) {
      if (!validNodeIds[e.source] || !validNodeIds[e.target]) return;
      if (!hubIdSet[e.source]) {
        activeParentChildCnt[e.source] = (activeParentChildCnt[e.source] || 0) + 1;
      }
    });

    var labelMap = resolveNonOverlappingLabels(hubsList, (state.layout === "rooms" ? state.roomCircles : []), state.nodes, state.posMap, activeParentChildCnt);

    // Ensure viewBox expands symmetrically if any resolved outer label extends past canvas edge
    var padMargin = 18;
    var reqHalfW = state.baseW * 0.5;
    var reqHalfH = state.baseH * 0.5;
    var midW = state.baseW * 0.5;
    var midH = state.baseH * 0.5;
    Object.keys(labelMap).forEach(function(nid) {
      var lb = labelMap[nid];
      reqHalfW = Math.max(reqHalfW, Math.abs(lb.minX - midW) + padMargin, Math.abs(lb.maxX - midW) + padMargin);
      reqHalfH = Math.max(reqHalfH, Math.abs(lb.minY - midH) + padMargin, Math.abs(lb.maxY - midH) + padMargin);
    });
    if (state.layout === "rooms" && Array.isArray(state.roomCircles)) {
      state.roomCircles.forEach(function(rc) {
        if (!rc) return;
        if (typeof rc.x === "number" && typeof rc.r === "number") {
          reqHalfW = Math.max(reqHalfW, Math.abs((rc.x - rc.r) - midW) + padMargin, Math.abs((rc.x + rc.r) - midW) + padMargin);
          reqHalfH = Math.max(reqHalfH, Math.abs((rc.y - rc.r) - midH) + padMargin, Math.abs((rc.y + rc.r) - midH) + padMargin);
        }
        if (rc.name && typeof rc.lx === "number" && typeof rc.ly === "number") {
          var rw = estSvgTextWidth(rc.name, true) + 8;
          var rcMinX = (rc.anchor === "start") ? rc.lx : ((rc.anchor === "end") ? (rc.lx - rw) : (rc.lx - rw * 0.5));
          var rcMaxX = (rc.anchor === "start") ? (rc.lx + rw) : ((rc.anchor === "end") ? rc.lx : (rc.lx + rw * 0.5));
          var rcMinY = rc.ly - 13;
          var rcMaxY = rc.ly + 5;
          reqHalfW = Math.max(reqHalfW, Math.abs(rcMinX - midW) + padMargin, Math.abs(rcMaxX - midW) + padMargin);
          reqHalfH = Math.max(reqHalfH, Math.abs(rcMinY - midH) + padMargin, Math.abs(rcMaxY - midH) + padMargin);
        }
      });
    }
    var grow = Math.max(1.0, (reqHalfW * 2.0) / Math.max(1, state.baseW), (reqHalfH * 2.0) / Math.max(1, state.baseH));
    if (grow > 1.005) {
      var newW = Math.round(state.baseW * grow);
      var newH = Math.round(state.baseH * grow);
      var shiftX = (newW - state.baseW) * 0.5;
      var shiftY = (newH - state.baseH) * 0.5;
      Object.keys(state.posMap).forEach(function(k) {
        state.posMap[k].x += shiftX;
        state.posMap[k].y += shiftY;
      });
      state.radialRingGroups.forEach(function(rg) { rg.cx += shiftX; rg.cy += shiftY; });
      state.roomCircles.forEach(function(rc) { rc.x += shiftX; rc.y += shiftY; rc.lx += shiftX; rc.ly += shiftY; });
      state.baseW = newW;
      state.baseH = newH;
      if (svgEl) svgEl.setAttribute("viewBox", "0 0 " + newW + " " + newH);
    }

    var parts = [];
    parts.push('<g id="hnmViewportGroup" transform="translate(' + state.tx.toFixed(1) + ',' + state.ty.toFixed(1) + ') scale(' + state.scale.toFixed(3) + ')">');

    if (state.layout === "radial" && Array.isArray(state.radialRingGroups)) {
      state.radialRingGroups.forEach(function(rg) {
        (rg.radii || []).forEach(function(rad) {
          parts.push('<circle cx="' + rg.cx.toFixed(1) + '" cy="' + rg.cy.toFixed(1) + '" r="' + rad.toFixed(1) + '" fill="none" stroke="' + ringStroke + '" stroke-width="1.2" stroke-dasharray="5,5"/>');
        });
      });
    } else if (state.layout === "rooms" && Array.isArray(state.roomCircles)) {
      state.roomCircles.forEach(function(rc) {
        var fCol = rc.isCenter ? centerFill : roomFill;
        var sCol = rc.isCenter ? centerBorder : roomBorder;
        parts.push('<g class="hnm-room-circle">');
        parts.push('<circle cx="' + rc.x.toFixed(1) + '" cy="' + rc.y.toFixed(1) + '" r="' + rc.r.toFixed(1) + '" fill="' + fCol + '" stroke="' + sCol + '" stroke-width="1.4"' + (rc.isCenter ? ' stroke-dasharray="5,4"' : '') + '/>');
        if (rc.name) {
          parts.push('<text x="' + rc.lx.toFixed(1) + '" y="' + rc.ly.toFixed(1) + '" text-anchor="' + (rc.anchor || "middle") + '" fill="' + subCol + '" font-size="12" font-weight="700"' + haloStyle + '>' + escapeHtml(rc.name) + '</text>');
        }
        parts.push('</g>');
      });
    }

    // Draw Multi-Hub LAN / Hub Mesh backbone links when 2+ hubs are present
    (Array.isArray(state.hubLinks) ? state.hubLinks : []).forEach(function(hl) {
      var hp1 = state.posMap[hl.source];
      var hp2 = state.posMap[hl.target];
      if (!hp1 || !hp2) return;
      var hbCol = (hl.online === false) ? (dark ? "#f87171" : "#dc2626") : (dark ? "#818cf8" : "#3f51b5");
      var hbDash = (hl.online === false) ? ' stroke-dasharray="6,5"' : ' stroke-dasharray="8,4"';
      parts.push('<line class="hnm-svg-edge hnm-hub-backbone" x1="' + hp1.x.toFixed(1) + '" y1="' + hp1.y.toFixed(1) + '" x2="' + hp2.x.toFixed(1) + '" y2="' + hp2.y.toFixed(1) + '" stroke="' + hbCol + '" stroke-width="2.8" stroke-opacity="0.72"' + hbDash + '/>');
    });

    state.edges.forEach(function(e) {
      if (!validNodeIds[e.source] || !validNodeIds[e.target]) return;
      var p1 = state.posMap[e.source] || state.posMap[primaryHubId];
      var p2 = state.posMap[e.target];
      if (!p1 || !p2) return;
      var tNode = nodeById[e.target];
      var eCol = tNode ? window.hnmColorForNode(tNode, dark) : window.hnmColorForTier(e.quality, dark);
      var isOfflineOrCrit = tNode ? Boolean(tNode.isOffline || tNode.isCritRf) : (e.quality === "offline" || e.quality === "critical");
      var isLogicalOrIndirect = Boolean(e.indirect || e.logical || (tNode && tNode.protocol !== "zigbee" && tNode.protocol !== "zwave"));
      var dash = isOfflineOrCrit ? ' stroke-dasharray="5,4"' : (isLogicalOrIndirect ? ' stroke-dasharray="2,5"' : '');
      var isFocusEdge = hasFilterHighlight && ((state.hoveredId && (e.source === state.hoveredId || e.target === state.hoveredId)) || (q && matchedIds[e.target]));
      var dimCls = (hasFilterHighlight && !isFocusEdge) ? " is-dimmed" : "";
      var opStr = (e.indirect && !isFocusEdge) ? "0.34" : "0.80";
      var sw = isFocusEdge ? "2.6" : (e.indirect ? "1.2" : (!hubIdSet[e.source] ? "1.8" : "1.5"));

      if (state.layout === "tree") {
        var midY = (p1.y + p2.y) * 0.5;
        parts.push('<path class="hnm-svg-edge' + dimCls + '" d="M ' + p1.x.toFixed(1) + ',' + p1.y.toFixed(1) + ' C ' + p1.x.toFixed(1) + ',' + midY.toFixed(1) + ' ' + p2.x.toFixed(1) + ',' + midY.toFixed(1) + ' ' + p2.x.toFixed(1) + ',' + p2.y.toFixed(1) + '" fill="none" stroke="' + eCol + '" stroke-width="' + sw + '" stroke-opacity="' + opStr + '"' + dash + '/>');
      } else {
        parts.push('<line class="hnm-svg-edge' + dimCls + '" x1="' + p1.x.toFixed(1) + '" y1="' + p1.y.toFixed(1) + '" x2="' + p2.x.toFixed(1) + '" y2="' + p2.y.toFixed(1) + '" stroke="' + eCol + '" stroke-width="' + sw + '" stroke-opacity="' + opStr + '"' + dash + '/>');
      }
    });

    hubsList.forEach(function(hb, hi) {
      var hp = state.posMap[hb.id] || { x: state.baseW * 0.5, y: state.baseH * 0.5 };
      var hLblY = getHubTitleOffsetY(hubsList, hi, hp, state.baseH * 0.5);
      var hOnline = (hb.online !== false);
      var hFill = hOnline ? "#3f51b5" : "#dc2626";
      var hHalo = hOnline ? "rgba(63,81,181,0.16)" : "rgba(220,38,38,0.18)";
      var hPop = '<div class="hnm-pop-card"><div class="hnm-pop-hdr"><span class="hnm-pop-title">' + escapeHtml(hb.name || "Hubitat") + '</span><span class="hnm-status-pill ' + (hOnline ? "st-healthy" : "st-offline") + '">' + (hOnline ? (hb.isLocal === false ? "Federated Peer" : "Primary Hub") : "Offline") + '</span></div>' +
        (hb.ip ? ('<div class="hnm-pop-row"><span class="hnm-pop-k">Host / IP</span><span class="hnm-pop-v"><code>' + escapeHtml(hb.ip) + '</code></span></div>') : '') +
        (hb.model ? ('<div class="hnm-pop-row"><span class="hnm-pop-k">Model &amp; Firmware</span><span class="hnm-pop-v">' + escapeHtml(hb.model + (hb.firmware ? (" \u00B7 " + hb.firmware) : "")) + '</span></div>') : '') +
        (hb.nodeCount !== undefined ? ('<div class="hnm-pop-row"><span class="hnm-pop-k">Mapped Nodes</span><span class="hnm-pop-v">' + Number(hb.nodeCount) + '</span></div>') : '') +
        (hb.error ? ('<div class="hnm-pop-row"><span class="hnm-pop-k">Status Detail</span><span class="hnm-pop-v">' + escapeHtml(hb.error) + '</span></div>') : '') +
      '</div>';
      parts.push('<g class="hnm-svg-node hnm-hub-node" data-is-hub="1" data-node-id="' + escapeHtml(hb.id) + '" data-help-width="320" data-hover-html="' + escapeHtml(hPop) + '" transform="translate(' + hp.x.toFixed(1) + ',' + hp.y.toFixed(1) + ')">');
      parts.push('<circle r="26" fill="' + hHalo + '"/>');
      parts.push('<circle r="20" fill="' + hFill + '" stroke="' + cardStroke + '" stroke-width="3"/>');
      parts.push('<text x="0" y="4" text-anchor="middle" fill="#ffffff" font-size="11" font-weight="700">HUB</text>');
      parts.push('<text x="0" y="' + hLblY + '" text-anchor="middle" fill="' + txtCol + '" font-size="12" font-weight="700"' + haloStyle + '>' + escapeHtml(hb.name || "Hubitat") + '</text>');
      parts.push('</g>');
    });
''' + "\n" + '''
    state.nodes.forEach(function(n) {
      var pt = state.posMap[n.id];
      if (!pt) return;
      var tier = window.hnmVisualTierForNode(n);
      var col = window.hnmColorForTier(tier, dark);
      var childCnt = Math.max(Number(activeParentChildCnt[n.id] || 0), Number(n.childCount || 0));
      var isParent = (childCnt > 0);
      var rad = isParent ? (childCnt >= 100 ? 13.2 : 11.6) : 8.8;
      var outerAllowance = isParent ? (rad + 4.0) : rad;
      var isSel = (state.selectedId && String(state.selectedId) === String(n.id));
      var dimNode = (hasFilterHighlight && !matchedIds[n.id]) ? " is-dimmed" : "";
      var hoverHtml = escapeHtml(window.hnmBuildNodeHoverHtml(n));
      var lb = labelMap[n.id] || { shortName: String(n.name || ""), localX: 0, localY: outerAllowance + 13.5, showLeader: false };

      parts.push('<g class="hnm-svg-node' + dimNode + '" data-node-id="' + escapeHtml(n.id) + '" data-node-col="' + col + '" data-help-width="395" data-hover-html="' + hoverHtml + '" transform="translate(' + pt.x.toFixed(1) + ',' + pt.y.toFixed(1) + ')">');
      if (lb.showLeader) {
        var lDist = Math.max(1, Math.sqrt(lb.nearLocalX * lb.nearLocalX + lb.nearLocalY * lb.nearLocalY));
        var lx1 = (lb.nearLocalX / lDist) * (outerAllowance + 1.5);
        var ly1 = (lb.nearLocalY / lDist) * (outerAllowance + 1.5);
        parts.push('<line class="hnm-lbl-leader" x1="' + lx1.toFixed(1) + '" y1="' + ly1.toFixed(1) + '" x2="' + lb.nearLocalX.toFixed(1) + '" y2="' + lb.nearLocalY.toFixed(1) + '" stroke="' + col + '" stroke-opacity="0.38" stroke-width="1" pointer-events="none"/>');
      }
      if (isSel) {
        parts.push('<circle r="' + (outerAllowance + 4.5).toFixed(1) + '" fill="none" stroke="#3f51b5" stroke-width="2.2" stroke-dasharray="3,2"/>');
      }
      if (isParent) {
        parts.push('<circle r="' + (rad + 3.8).toFixed(1) + '" fill="none" stroke="' + col + '" stroke-opacity="0.80" stroke-width="1.9"/>');
      }
      parts.push('<circle r="' + rad.toFixed(1) + '" fill="' + col + '" stroke="' + cardStroke + '" stroke-width="2.1"/>');
      if (isParent) {
        var cntTxtCol = (dark && (tier === "weak" || tier === "strong")) ? "#0f172a" : "#ffffff";
        var cntFs = (childCnt >= 100) ? 10 : 12;
        var cntDy = (childCnt >= 100) ? "3.5" : "4.1";
        parts.push('<text x="0" y="' + cntDy + '" text-anchor="middle" fill="' + cntTxtCol + '" font-size="' + cntFs + '" font-weight="700">' + childCnt + '</text>');
      }
      if (showRepair && n.repairRecommended) {
        var bx = outerAllowance * 0.74;
        var by = -outerAllowance * 0.74;
        parts.push('<g class="hnm-repair-badge" transform="translate(' + bx.toFixed(1) + ',' + by.toFixed(1) + ')">');
        parts.push('<circle r="5.3" fill="#0284c7" stroke="' + cardStroke + '" stroke-width="1.5"/>');
        parts.push('<path d="M 0,-2.5 L 2.3,0.2 H 0.85 V 2.5 H -0.85 V 0.2 H -2.3 Z" fill="#ffffff"/>');
        parts.push('</g>');
      }
      parts.push('<text class="hnm-node-lbl" x="' + lb.localX.toFixed(1) + '" y="' + lb.localY.toFixed(1) + '" text-anchor="middle" fill="' + txtCol + '" font-size="12" font-weight="' + (isParent ? "600" : "400") + '"' + haloStyle + '>' + escapeHtml(lb.shortName) + '</text>');
      parts.push('</g>');
    });

    parts.push('</g>');
    svgEl.innerHTML = parts.join("");
    if (state.hoveredId) {
      var hovG = svgEl.querySelector('.hnm-svg-node[data-node-id="' + state.hoveredId.replace(/"/g, "") + '"]');
      if (hovG) applyHoverPillOutline(hovG);
    }
    syncZoomInputAndPresets();
  }

  function clearHoverPillOutline() {
    if (!svgEl) return;
    svgEl.querySelectorAll(".hnm-hover-pill").forEach(function(el) {
      if (el.parentNode) el.parentNode.removeChild(el);
    });
  }

  function applyHoverPillOutline(nodeG) {
    clearHoverPillOutline();
    if (!nodeG || nodeG.getAttribute("data-is-hub") === "1") return;
    try {
      var bb = nodeG.getBBox();
      if (!bb || bb.width <= 0 || bb.height <= 0) return;
      var dark = isHnmDarkTheme();
      var padX = 9.0;
      var padY = 5.5;
      var ph = Math.max(26.0, bb.height + padY * 2.0);
      var pw = Math.max(ph + 16.0, bb.width + padX * 2.0);
      var px = (bb.x + bb.width * 0.5) - (pw * 0.5);
      var py = (bb.y + bb.height * 0.5) - (ph * 0.5);
      var pr = ph * 0.5;
      var strokeCol = nodeG.getAttribute("data-node-col") || (dark ? "#818cf8" : "#3f51b5");
      var pill = document.createElementNS("http://www.w3.org/2000/svg", "rect");
      pill.setAttribute("class", "hnm-hover-pill");
      pill.setAttribute("x", px.toFixed(1));
      pill.setAttribute("y", py.toFixed(1));
      pill.setAttribute("width", pw.toFixed(1));
      pill.setAttribute("height", ph.toFixed(1));
      pill.setAttribute("rx", pr.toFixed(1));
      pill.setAttribute("ry", pr.toFixed(1));
      pill.setAttribute("fill", dark ? "rgba(255,255,255,0.06)" : "rgba(15,23,42,0.04)");
      pill.setAttribute("stroke", strokeCol);
      pill.setAttribute("stroke-width", "2");
      pill.setAttribute("pointer-events", "none");
      nodeG.insertBefore(pill, nodeG.firstChild);
    } catch (ePill) {}
  }

  function svgPointFromClient(clientX, clientY) {
    var r = svgEl.getBoundingClientRect();
    var sx = ((clientX - r.left) / Math.max(1, r.width)) * state.baseW;
    var sy = ((clientY - r.top) / Math.max(1, r.height)) * state.baseH;
    return {
      x: (sx - state.tx) / state.scale,
      y: (sy - state.ty) / state.scale,
      rawX: sx,
      rawY: sy
    };
  }

  if (svgEl && !svgEl._hnmEventsBound) {
    svgEl._hnmEventsBound = true;

    svgEl.addEventListener("wheel", function(e) {
      if (!e.deltaY) return;
      e.preventDefault();
      var curPct = Math.round(state.scale * 100);
      var nextPct = curPct + (e.deltaY < 0 ? 5 : -5);
      var pt = svgPointFromClient(e.clientX, e.clientY);
      setZoomPct(nextPct, pt.rawX, pt.rawY);
    }, { passive: false });

    svgEl.addEventListener("mousedown", function(e) {
      if (e.button !== 0) return;
      var nodeG = e.target && e.target.closest ? e.target.closest(".hnm-svg-node") : null;
      if (nodeG) {
        var nid = nodeG.getAttribute("data-node-id");
        state.dragNodeId = nid;
        state.dragMoved = false;
        e.preventDefault();
        return;
      }
      state.isPanning = true;
      svgEl.classList.add("is-panning");
      var pt = svgPointFromClient(e.clientX, e.clientY);
      state.panStartX = pt.rawX - state.tx;
      state.panStartY = pt.rawY - state.ty;
    });

    var dragRafId = null;
    var panRafId = null;
    var onWinMouseMove = function(e) {
      if (!document.body.contains(svgEl)) return;
      if (state.dragNodeId) {
        var pt = svgPointFromClient(e.clientX, e.clientY);
        state.pinnedPos[state.dragNodeId] = { x: pt.x, y: pt.y, userDragged: true };
        state.dragMoved = true;
        if (!dragRafId) {
          dragRafId = window.requestAnimationFrame(function() {
            dragRafId = null;
            render();
          });
        }
        return;
      }
      if (state.isPanning) {
        var p2 = svgPointFromClient(e.clientX, e.clientY);
        state.tx = p2.rawX - state.panStartX;
        state.ty = p2.rawY - state.panStartY;
        if (!panRafId) {
          panRafId = window.requestAnimationFrame(function() {
            panRafId = null;
            updateTransform();
          });
        }
      }
    };

    var onWinMouseUp = function() {
      if (state.dragNodeId) {
        var clickedId = state.dragNodeId;
        var wasMoved = state.dragMoved;
        state.dragNodeId = null;
        state.dragMoved = false;
        var clickedEl = svgEl ? svgEl.querySelector('.hnm-svg-node[data-node-id="' + String(clickedId).replace(/"/g, "") + '"]') : null;
        var isHubNode = clickedEl && clickedEl.getAttribute("data-is-hub") === "1";
        if (!wasMoved && clickedId && !isHubNode) {
          onNodeClick(clickedId);
        }
      }
      if (state.isPanning) {
        state.isPanning = false;
        svgEl.classList.remove("is-panning");
      }
    };
    window.addEventListener("mousemove", onWinMouseMove);
    window.addEventListener("mouseup", onWinMouseUp);
    svgEl._hnmDestroyWinListeners = function() {
      if (dragRafId) { window.cancelAnimationFrame(dragRafId); dragRafId = null; }
      if (panRafId) { window.cancelAnimationFrame(panRafId); panRafId = null; }
      window.removeEventListener("mousemove", onWinMouseMove);
      window.removeEventListener("mouseup", onWinMouseUp);
      svgEl._hnmEventsBound = false;
    };

    svgEl.addEventListener("mouseover", function(e) {
      if (state.dragNodeId || state.isPanning) return;
      var nodeG = e.target && e.target.closest ? e.target.closest(".hnm-svg-node") : null;
      var nid = nodeG ? nodeG.getAttribute("data-node-id") : null;
      if (nodeG && nodeG.getAttribute("data-is-hub") === "1") { nid = null; nodeG = null; }
      if (state.hoveredId !== nid) {
        state.hoveredId = nid;
        svgEl.querySelectorAll(".hnm-svg-node, .hnm-svg-edge").forEach(function(el) { el.classList.remove("is-dimmed"); });
        if (nodeG) applyHoverPillOutline(nodeG);
        else clearHoverPillOutline();
      }
    });

    svgEl.addEventListener("mouseleave", function() {
      if (state.hoveredId) {
        state.hoveredId = null;
        clearHoverPillOutline();
      }
    });
  }

  if (zoomInputEl && !zoomInputEl._hnmZoomBound) {
    zoomInputEl._hnmZoomBound = true;
    var commitInput = function() {
      var cleaned = String(zoomInputEl.value || "").replace(/[^0-9.-]/g, "");
      if (!cleaned) {
        zoomInputEl.value = Math.round(state.scale * 100) + "%";
        return;
      }
      var applied = setZoomPct(parseFloat(cleaned));
      zoomInputEl.value = applied + "%";
    };
    zoomInputEl.addEventListener("focus", function() {
      closeZoomPresetMenu();
      setTimeout(function() { try { zoomInputEl.select(); } catch (eS) {} }, 0);
    });
    zoomInputEl.addEventListener("blur", commitInput);
    zoomInputEl.addEventListener("keydown", function(ev) {
      ev.stopPropagation();
      if (ev.key === "Enter") {
        ev.preventDefault();
        commitInput();
        zoomInputEl.blur();
      } else if (ev.key === "Escape") {
        ev.preventDefault();
        zoomInputEl.value = Math.round(state.scale * 100) + "%";
        zoomInputEl.blur();
      } else if (ev.key === "ArrowUp") {
        ev.preventDefault();
        var up = setZoomPct(Math.round(state.scale * 100) + 1);
        zoomInputEl.value = up + "%";
      } else if (ev.key === "ArrowDown") {
        ev.preventDefault();
        var dn = setZoomPct(Math.round(state.scale * 100) - 1);
        zoomInputEl.value = dn + "%";
      }
    });
  }

  if (zoomPresetBtnEl && zoomPresetMenuEl && !zoomPresetBtnEl._hnmPresetBound) {
    zoomPresetBtnEl._hnmPresetBound = true;
    var toggleMenu = function(ev) {
      if (ev) { ev.preventDefault(); ev.stopPropagation(); }
      var willOpen = !zoomPresetMenuEl.classList.contains("is-open");
      zoomPresetMenuEl.classList.toggle("is-open", willOpen);
      zoomPresetBtnEl.setAttribute("aria-expanded", willOpen ? "true" : "false");
      syncZoomInputAndPresets();
    };
    zoomPresetBtnEl.addEventListener("click", toggleMenu);
    zoomPresetBtnEl.addEventListener("keydown", function(ev) {
      if (ev.key === "Enter" || ev.key === " ") toggleMenu(ev);
      else if (ev.key === "Escape") closeZoomPresetMenu();
    });
''' + "\n" + '''
    zoomPresetMenuEl.querySelectorAll(".hnm-zoom-opt").forEach(function(optEl) {
      var pickOpt = function(ev) {
        if (ev) { ev.preventDefault(); ev.stopPropagation(); }
        var targetPct = Number(optEl.getAttribute("data-zpct") || 100);
        closeZoomPresetMenu();
        setZoomPct(targetPct);
      };
      optEl.addEventListener("click", pickOpt);
      optEl.addEventListener("keydown", function(ev) {
        if (ev.key === "Enter" || ev.key === " ") pickOpt(ev);
      });
    });
    if (!window._hnmZoomDocCloseBound) {
      window._hnmZoomDocCloseBound = true;
      document.addEventListener("click", function(ev) {
        document.querySelectorAll(".hnm-zoom-menu.is-open").forEach(function(mEl) {
          var wrap = mEl.parentElement;
          if (!wrap || !wrap.contains(ev.target)) {
            mEl.classList.remove("is-open");
            var bEl = wrap ? wrap.querySelector(".hnm-zoom-caret") : null;
            if (bEl) bEl.setAttribute("aria-expanded", "false");
          }
        });
      });
      document.addEventListener("keydown", function(ev) {
        if (ev.key === "Escape") {
          document.querySelectorAll(".hnm-zoom-menu.is-open").forEach(function(mEl) {
            mEl.classList.remove("is-open");
          });
        }
      });
    }
  }

  var lastParentMap = {};
  return {
    destroy: function() {
      if (svgEl && typeof svgEl._hnmDestroyWinListeners === "function") {
        svgEl._hnmDestroyWinListeners();
      }
    },
    setData: function(hubOrHubs, nodes, edges, hubLinks) {
      if (Array.isArray(hubOrHubs) && hubOrHubs.length > 0) {
        state.hubs = hubOrHubs;
        state.hub = hubOrHubs[0];
      } else {
        state.hub = hubOrHubs || { id: "hub", name: "Hubitat", online: true };
        state.hubs = [state.hub];
      }
      state.hubLinks = Array.isArray(hubLinks) ? hubLinks : [];
      var arr = Array.isArray(nodes) ? nodes : [];
      arr.forEach(function(nd) {
        var curP = String(nd.parentNodeId || "hub");
        if (lastParentMap[nd.id] && lastParentMap[nd.id] !== curP && state.pinnedPos[nd.id] && !state.pinnedPos[nd.id].userDragged) {
          delete state.pinnedPos[nd.id];
        }
        lastParentMap[nd.id] = curP;
      });
      state.nodes = arr;
      state.edges = Array.isArray(edges) ? edges : [];
      render();
    },
    setLayout: function(ly) {
      state.layout = ly || "radial";
      state.pinnedPos = {};
      state.tx = 0;
      state.ty = 0;
      render();
    },
    setHighlightQuery: function(q) {
      state.highlightQuery = String(q || "");
      render();
    },
    setSelectedNode: function(id) {
      state.selectedId = id ? String(id) : null;
      render();
    },
    stepZoomPct: function(deltaPct) {
      setZoomPct(Math.round(state.scale * 100) + Number(deltaPct || 0));
    },
    setZoomPct: setZoomPct,
    resetView: function() {
      closeZoomPresetMenu();
      state.pinnedPos = {};
      state.tx = 0;
      state.ty = 0;
      state.scale = 1.0;
      persistZoomPct(100);
      render();
    },
    updateHoverMetadata: function(nodesList) {
      if (!svgEl || !Array.isArray(nodesList)) return;
      var byIdMap = {};
      nodesList.forEach(function(nd) {
        byIdMap[String(nd.id)] = nd;
        var curN = state.nodes.filter(function(x) { return String(x.id) === String(nd.id); })[0];
        if (curN) {
          ["lqi", "rssi", "inCost", "outCost", "messageCount", "rejoinCount", "batteryPct", "lastActivityMs", "lastActivityRel", "lastActivityText", "parentChain", "parentChainIds", "parentChainText", "fullPathText", "hopCount", "repairRecommended", "repairGainLqi", "repairGainText", "repairViaText", "repairCandidates"].forEach(function(k) {
            if (nd[k] !== undefined) curN[k] = nd[k];
          });
        }
      });
      svgEl.querySelectorAll(".hnm-svg-node[data-node-id]").forEach(function(gEl) {
        if (gEl.getAttribute("data-is-hub") === "1") return;
        var nid = String(gEl.getAttribute("data-node-id") || "");
        if (nid && byIdMap[nid]) {
          gEl.setAttribute("data-hover-html", window.hnmBuildNodeHoverHtml(byIdMap[nid]));
        }
      });
    },
    render: render
  };
};
'''
}

// ============================================================================
// PARENT MAIN DASHBOARD JS BUNDLE
// ============================================================================

String getParentDashboardBundleJs() {
    return getCachedStaticString("parentDashboardBundleJs") {
        StringBuilder b = new StringBuilder(65536)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\n")
        b.append(getTopologyMapEngineJs())
        b.append("\nwindow._rcMountNetworkMapperMain_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getParentMainControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getParentMainControllerJs() {
    return '''
  if (typeof window._rcNetworkMapperSpaCleanup === "function") {
    try { window._rcNetworkMapperSpaCleanup(); } catch (eOldClean) {}
  }

  BOOT = BOOT || {};
  var snap = BOOT.initialData || { counts: {}, nodes: [], edges: [], radios: {}, thresholds: {}, preferences: {} };
  var prefsStorageKey = "hnm_ui_prefs_" + String(BOOT.appId || "0");
  function loadUiPrefs() {
    try {
      var raw = window.localStorage ? window.localStorage.getItem(prefsStorageKey) : null;
      if (raw) {
        var p = JSON.parse(raw);
        if (p && typeof p === "object") return p;
      }
    } catch (eLs) {}
    return {};
  }
  var uiPrefs = loadUiPrefs();
  function saveUiPrefs(patch) {
    if (patch && typeof patch === "object") {
      Object.keys(patch).forEach(function(k) { uiPrefs[k] = patch[k]; });
    }
    try {
      if (window.localStorage) window.localStorage.setItem(prefsStorageKey, JSON.stringify(uiPrefs));
    } catch (eLsSave) {}
  }

  var activeHubFilter = uiPrefs.hubFilter ? String(uiPrefs.hubFilter) : "all";
  var activeProtocol = uiPrefs.protocol ? String(uiPrefs.protocol) : "all";
  var defCfgLayout = (snap.preferences && snap.preferences.defaultMapLayout) ? String(snap.preferences.defaultMapLayout) : "radial";
  var activeLayout = (uiPrefs.layout && ["radial", "tree", "rooms"].indexOf(String(uiPrefs.layout)) >= 0) ? String(uiPrefs.layout) : defCfgLayout;
  var activeKpiMode = "";
  var mapSearchText = "";
  var selectedNodeId = null;

  var mapAccInit = byId("topologyMapAccordion");
  if (mapAccInit && uiPrefs.mapOpen !== undefined) {
    mapAccInit.open = Boolean(uiPrefs.mapOpen);
  }
  var tblAccInit = byId("networkDevicesAccordion");
  if (tblAccInit && uiPrefs.tableOpen !== undefined) {
    tblAccInit.open = Boolean(uiPrefs.tableOpen);
  }
  var urlsAccInit = byId("urlsAccordion");
  if (urlsAccInit && uiPrefs.urlsOpen !== undefined) {
    urlsAccInit.open = Boolean(uiPrefs.urlsOpen);
  }
  var lySelInit = byId("hnmLayoutSelect");
  if (lySelInit && lySelInit.value !== activeLayout) {
    lySelInit.value = activeLayout;
  }

  var sortCol = "name";
  var sortAsc = true;
  var flt = {
    name: "",
    status: "all",
    role: "all",
    route: "all",
    signal: "",
    activity: "all",
    room: "all"
  };

  var pollTimer = null;
  var warmupTimer = null;
  var browserHydratedOnce = false;
  var initialColdHydrated = Boolean(snap.cacheFresh);
  var renderedTopologySig = window.hnmComputeTopologySignature(snap);
  var pendingTopologySnap = null;

  function isShowRepairEnabled() {
    return !(snap && snap.preferences && snap.preferences.showRepairRecommendations === false);
  }

  function isMultiHubActive() {
    var hCnt = Array.isArray(snap && snap.hubs) ? snap.hubs.length : 1;
    var pCnt = Number((snap && snap.preferences && snap.preferences.peerHubCount) || 0);
    return hCnt > 1 || pCnt > 0;
  }

  function getUiRefreshModeSetting() {
    var m = (snap && snap.preferences && snap.preferences.uiRefreshMode) ? String(snap.preferences.uiRefreshMode).toLowerCase() : "auto";
    return (m === "manual") ? "manual" : "auto";
  }

  function syncManualRefreshButtonUi() {
    var wrap = byId("hnmManualRefreshWrap");
    var btn = byId("hnmManualRefreshBtn");
    var modeTxt = byId("statusRefreshModeTxt");
    var isManual = (getUiRefreshModeSetting() === "manual");
    var colOn = !(snap && snap.preferences && snap.preferences.enableBackgroundCollector === false);
    var bgMins = (snap && snap.preferences && snap.preferences.backgroundCollectorInterval !== undefined)
      ? Number(snap.preferences.backgroundCollectorInterval)
      : 5;
    var evOn = !(snap && snap.preferences && snap.preferences.enableEventRouteHarvest === false);
    var bgTxt = (colOn && !isNaN(bgMins) && bgMins > 0)
      ? ("Collector: " + bgMins + "m" + (evOn ? " + events" : ""))
      : "Collector: Off";
    if (modeTxt) {
      modeTxt.textContent = "Refresh: " + (isManual ? "Manual" : "Auto") + " \u00B7 " + bgTxt;
    }
    if (!wrap || !btn) return;
    if (!isManual) {
      wrap.classList.add("is-hidden");
      wrap.classList.remove("is-disabled");
      btn.classList.remove("is-pending-blink");
      btn.setAttribute("aria-disabled", "true");
      return;
    }
    wrap.classList.remove("is-hidden");
    var hasPending = Boolean(pendingTopologySnap);
    wrap.classList.toggle("is-disabled", !hasPending);
    wrap.setAttribute("title", hasPending ? "Topology update pending \u2014 click to refresh graph" : "No pending topology updates");
    btn.classList.toggle("is-pending-blink", hasPending);
    btn.setAttribute("aria-disabled", hasPending ? "false" : "true");
  }

  function syncSettingIdsToHubitat(inputName, ids) {
    var cleanIds = (Array.isArray(ids) ? ids : []).map(function(x) { return String(x || "").trim(); }).filter(Boolean);
    cleanIds.sort();
    var csvVal = cleanIds.join(",");
    var nativeHids = document.querySelectorAll('input[type="hidden"][name="settings[' + inputName + ']"]');
    if (nativeHids && nativeHids.length > 0) {
      nativeHids.forEach(function(hEl) {
        hEl.disabled = false;
        hEl.removeAttribute("disabled");
        hEl.value = csvVal;
        hEl.setAttribute("value", csvVal);
      });
    }
  }

  function runInlinePoolSeedIfNeeded() {
    if (!BOOT.inlinePoolSync || typeof window.fetch !== "function") return;
    var cats = Array.isArray(BOOT.seedPoolCatalog) ? BOOT.seedPoolCatalog : [];
    if (cats.length === 0) return;
    Promise.all(cats.map(function(cat) {
      return fetch("/device/listJson?capability=" + encodeURIComponent(cat.cap), { credentials: "same-origin", cache: "no-store" })
        .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : []; })
        .then(function(rows) {
          var ids = [];
          if (Array.isArray(rows)) {
            rows.forEach(function(row) {
              var id = Array.isArray(row) ? String(row[0] || "").trim() : String((row && row.id) || "").trim();
              if (id) ids.push(id);
            });
          }
          syncSettingIdsToHubitat(cat.input, ids);
          return { input: cat.input, ids: ids };
        })
        .catch(function() { return { input: cat.input, ids: [] }; });
    })).then(function(resList) {
      var overrides = {};
      resList.forEach(function(item) { overrides[item.input] = item.ids; });
      document.querySelectorAll('input[name="settings[devicePoolConfiguredFlag]"], input[id*="devicePoolConfiguredFlag"]').forEach(function(el) {
        el.value = "true";
        el.setAttribute("value", "true");
        if (el.type === "checkbox") el.checked = true;
      });
      if (window.commitHubitatAppFormNow) {
        window.commitHubitatAppFormNow(BOOT.appId, overrides);
      }
    });
  }

  function hydrateFromSameOriginBrowserIfNeeded() {
    if (browserHydratedOnce || !snap.loopbackAuthBlocked || !BOOT.accessToken || !BOOT.editorKey) return;
    browserHydratedOnce = true;
    var fetchJsonSafe = function(u) {
      return fetch(u, { credentials: "same-origin", cache: "no-store" })
        .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : null; })
        .catch(function() { return null; });
    };
    var fetchTextSafe = function(u) {
      return fetch(u, { credentials: "same-origin", cache: "no-store" })
        .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.text() : ""; })
        .catch(function() { return ""; });
    };
    Promise.all([
      fetchJsonSafe("/hub2/hubData"),
      fetchJsonSafe("/hub2/devicesList"),
      fetchJsonSafe("/hub/zigbeeDetails/json"),
      fetchJsonSafe("/hub/zigbee/getChildAndRouteInfoJson"),
      fetchJsonSafe("/hub/zwaveDetails/json"),
      fetchJsonSafe("/hub2/hubMeshJson"),
      fetchJsonSafe("/hub/matterDetails/json"),
      fetchJsonSafe("/hub/threadDetails/json")
    ]).then(function(arr) {
      var zbJson = arr[3];
      var textPromise = zbJson ? Promise.resolve("") : fetchTextSafe("/hub/zigbee/getChildAndRouteInfo");
      return textPromise.then(function(zbTxt) {
        return [arr[0], arr[1], arr[2], zbJson, zbTxt, arr[4], arr[5], arr[6], arr[7]];
      });
    }).then(function(arr) {
      var body = {
        editor_key: String(BOOT.editorKey),
        hubData: arr[0],
        devicesList: arr[1],
        zigbeeDetails: arr[2],
        zigbeeTableJson: arr[3],
        zigbeeTableText: arr[4],
        zwaveDetails: arr[5],
        hubMesh: arr[6],
        matterDetails: arr[7],
        threadDetails: arr[8]
      };
      return fetch(String(BOOT.apiBase) + "/api/snapshot/ingest?access_token=" + encodeURIComponent(String(BOOT.accessToken)), {
        method: "POST",
        credentials: "same-origin",
        headers: {
          "Content-Type": "application/json; charset=UTF-8",
          "Authorization": "Bearer " + String(BOOT.accessToken)
        },
        body: JSON.stringify(body)
      });
    }).then(function(r) { return (r && r.ok) ? r.json() : null; })
      .then(function(res) {
        if (res && res.ok && res.snapshot) {
          renderedTopologySig = window.hnmComputeTopologySignature(res.snapshot);
          pendingTopologySnap = null;
          applySnapshot(res.snapshot, true);
        }
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Network Mapper] Browser hydration fallback note:", err);
      });
  }

  var mapCtrl = window.hnmCreateTopologyController({
    svgEl: byId("hnmTopologySvg"),
    stageEl: byId("hnmCanvasStage"),
    zoomInputEl: byId("hnmZoomPctInput"),
    zoomPresetBtnEl: byId("hnmZoomPresetBtn"),
    zoomPresetMenuEl: byId("hnmZoomPresetMenu"),
    zoomComboEl: byId("hnmZoomComboWrap"),
    isEmbed: false,
    initialLayout: activeLayout,
    onNodeClick: function(nodeId) {
      openNodeInspectorModal(nodeId);
    }
  });
''' + "\n" + '''
  function renderHubPills() {
    var host = byId("hnmHubPills");
    if (!host) return;
    var hubs = Array.isArray(snap.hubs) && snap.hubs.length > 0 ? snap.hubs : (snap.hub ? [snap.hub] : []);
    var multiHub = isMultiHubActive();
    window.HNM_MULTI_HUB_COUNT = multiHub ? Math.max(2, hubs.length) : hubs.length;
    var mSearch = byId("hnmMapSearchInput");
    if (mSearch) mSearch.placeholder = multiHub ? "Find node, room, or hub..." : "Find node or room...";
    if (!multiHub || hubs.length <= 1) {
      activeHubFilter = "all";
      host.classList.remove("is-visible");
      host.innerHTML = "";
      return;
    }
    if (activeHubFilter !== "all" && !hubs.some(function(h) { return String(h.id) === activeHubFilter; })) {
      activeHubFilter = "all";
    }
    host.classList.add("is-visible");
    var items = [{ id: "all", name: "All Hubs", count: Number((snap.counts && snap.counts.total) || (snap.nodes || []).length) }];
    hubs.forEach(function(hb) {
      var cnt = (hb.nodeCount !== undefined) ? Number(hb.nodeCount) : (snap.nodes || []).filter(function(n) { return String(n.hubId || "hub") === String(hb.id); }).length;
      items.push({ id: String(hb.id), name: String(hb.name || hb.id), count: cnt, offline: (hb.online === false) });
    });
    host.innerHTML = items.map(function(it) {
      var cls = "hnm-proto-btn" + (it.id === activeHubFilter ? " is-active" : "");
      var ico = it.offline ? "fa-triangle-exclamation" : "fa-server";
      return '<span role="button" tabindex="0" class="' + cls + '" data-hub-flt="' + escapeHtml(it.id) + '">' +
        '<i class="fa-regular ' + ico + '" aria-hidden="true"></i>' +
        '<span>' + escapeHtml(it.name) + '</span>' +
        '<span class="hnm-proto-cnt">' + it.count + '</span>' +
      '</span>';
    }).join("");
    host.querySelectorAll("[data-hub-flt]").forEach(function(btn) {
      var actHub = function(e) {
        if (e) { e.preventDefault(); e.stopPropagation(); }
        activeHubFilter = String(btn.getAttribute("data-hub-flt") || "all");
        saveUiPrefs({ hubFilter: activeHubFilter });
        var hs = byId("fltHubSel");
        if (hs) { hs.value = activeHubFilter; if (hs._pvSync) hs._pvSync(); }
        renderHubPills();
        refreshAllViews();
      };
      btn.addEventListener("click", actHub);
      btn.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") actHub(e);
      });
    });
  }

  function getVisibleProtocols() {
    var radios = snap.radios || {};
    var counts = snap.counts || {};
    var autoHide = !(snap.preferences && snap.preferences.autoHideDisabledRadios === false);
    var list = [{ key: "all", count: Number(counts.total || 0) }];
    ["zigbee", "zwave", "matter", "lan", "hubmesh"].forEach(function(pk) {
      var cnt = Number(counts[pk] || 0);
      var rInfo = radios[pk] || {};
      var enabled = (rInfo.enabled === true) || (cnt > 0);
      if (autoHide && !enabled && cnt === 0) return;
      list.push({ key: pk, count: cnt });
    });
    return list;
  }

  function renderProtocolPills() {
    var host = byId("hnmProtocolPills");
    if (!host) return;
    var pills = getVisibleProtocols();
    if (!pills.some(function(p) { return p.key === activeProtocol; })) activeProtocol = "all";
    host.innerHTML = pills.map(function(p) {
      var meta = window.HNM_PROTO_META[p.key] || { label: p.key, icon: "fa-circle-nodes" };
      var cls = "hnm-proto-btn" + (p.key === activeProtocol ? " is-active" : "");
      return '<span role="button" tabindex="0" class="' + cls + '" data-proto="' + p.key + '">' +
        '<i class="fa-regular ' + meta.icon + '" aria-hidden="true"></i>' +
        '<span>' + escapeHtml(meta.label) + '</span>' +
        '<span class="hnm-proto-cnt">' + p.count + '</span>' +
      '</span>';
    }).join("");
    host.querySelectorAll(".hnm-proto-btn").forEach(function(btn) {
      var activatePill = function(e) {
        if (e) { e.preventDefault(); e.stopPropagation(); }
        activeProtocol = String(btn.getAttribute("data-proto") || "all");
        saveUiPrefs({ protocol: activeProtocol });
        renderProtocolPills();
        refreshAllViews();
      };
      btn.addEventListener("click", activatePill);
      btn.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") activatePill(e);
      });
    });
  }

  function buildEmbedUrls() {
    var origin = (window.location && window.location.origin) ? window.location.origin : "";
    var base = origin + String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var tokPart = BOOT.accessToken ? ("access_token=" + encodeURIComponent(String(BOOT.accessToken))) : "";
    var qTrim = String(flt.name || "").trim();
    var sigTrim = String(flt.signal || "").trim();
    var hiTrim = String(mapSearchText || "").trim();

    var qsParts = [
      "protocol=" + encodeURIComponent(activeProtocol),
      "layout=" + encodeURIComponent(activeLayout)
    ];
    if (activeHubFilter && activeHubFilter !== "all") qsParts.push("hub=" + encodeURIComponent(activeHubFilter));
    if (qTrim) qsParts.push("q=" + encodeURIComponent(qTrim));
    if (flt.status && flt.status !== "all") qsParts.push("status=" + encodeURIComponent(flt.status));
    if (flt.role && flt.role !== "all") qsParts.push("role=" + encodeURIComponent(flt.role));
    if (flt.route && flt.route !== "all") qsParts.push("route=" + encodeURIComponent(flt.route));
    if (sigTrim) qsParts.push("signal=" + encodeURIComponent(sigTrim));
    if (flt.activity && flt.activity !== "all") qsParts.push("activity=" + encodeURIComponent(flt.activity));
    if (flt.room && flt.room !== "all") qsParts.push("room=" + encodeURIComponent(flt.room));
    if (hiTrim) qsParts.push("highlight=" + encodeURIComponent(hiTrim));
    qsParts.push("title=true");
    qsParts.push("theme=auto");
    if (tokPart) qsParts.push(tokPart);
    var fullQs = qsParts.join("&");
    var compactQs = tokPart ? ("?" + tokPart) : "";

    var svgFullIn = byId("hnmSvgFullUrlInput");
    var svgCompIn = byId("hnmSvgCompactUrlInput");
    var fsFullIn = byId("hnmFsFullUrlInput");
    var fsCompIn = byId("hnmFsCompactUrlInput");
    if (svgFullIn) svgFullIn.value = base + "/svg?" + fullQs;
    if (svgCompIn) svgCompIn.value = base + "/svg" + compactQs;
    if (fsFullIn) fsFullIn.value = base + "/fullscreen?" + fullQs;
    if (fsCompIn) fsCompIn.value = base + "/map" + compactQs;

    var protoMeta = window.HNM_PROTO_META[activeProtocol] || { label: activeProtocol };
    var lyLbl = activeLayout === "tree" ? "Hierarchical Tree" : (activeLayout === "rooms" ? "Room Clusters" : "Radial Rings");
    var selHubObj = (activeHubFilter && activeHubFilter !== "all" && Array.isArray(snap.hubs))
      ? snap.hubs.filter(function(h) { return String(h.id) === activeHubFilter; })[0]
      : null;
    var badgeTokens = [];
    if (selHubObj) badgeTokens.push(String(selHubObj.name || activeHubFilter));
    badgeTokens.push(protoMeta.label || "All Layers");
    badgeTokens.push(lyLbl);
    if (flt.room && flt.room !== "all") badgeTokens.push(flt.room === "__unassigned__" ? "Unassigned" : flt.room);
    var extraFilterCnt = (qTrim ? 1 : 0) +
      ((flt.status && flt.status !== "all") ? 1 : 0) +
      ((flt.role && flt.role !== "all") ? 1 : 0) +
      ((flt.route && flt.route !== "all") ? 1 : 0) +
      (sigTrim ? 1 : 0) +
      ((flt.activity && flt.activity !== "all") ? 1 : 0) +
      (hiTrim ? 1 : 0);
    if (extraFilterCnt > 0) badgeTokens.push(extraFilterCnt + (extraFilterCnt === 1 ? " table filter" : " table filters"));
    var uBadge = byId("hnmUrlsAccBadge");
    if (uBadge) {
      uBadge.style.whiteSpace = "normal";
      uBadge.style.borderRadius = "0.75rem";
      uBadge.style.height = "auto";
      uBadge.style.maxWidth = "100%";
      uBadge.textContent = badgeTokens.join(" \u00B7 ");
    }

    var fsBtn = byId("openFullscreenMapBtn");
    if (fsBtn && BOOT.accessToken) {
      fsBtn.href = String(BOOT.apiBase) + "/fullscreen?" + fullQs;
    }
  }
''' + "\n" + '''
  function matchesRowFilters(n) {
    return window.hnmMatchesFilterSpec(n, {
      hub: activeHubFilter,
      protocol: activeProtocol,
      q: flt.name,
      status: flt.status,
      role: flt.role,
      route: flt.route,
      signal: flt.signal,
      activity: flt.activity,
      room: flt.room
    }, Number(snap.generatedAtMs || Date.now()), isShowRepairEnabled());
  }

  function statusRank(n) {
    if (n.isOffline) return 0;
    if (n.isCritRf) return 1;
    if (n.isAsymmetric) return 2;
    if (n.isWeakRf) return 3;
    return 4;
  }

  function compareNodes(a, b) {
    var r = 0;
    if (sortCol === "status") {
      r = statusRank(a) - statusRank(b);
      if (r === 0) r = Number(a.lqi !== null ? a.lqi : 999) - Number(b.lqi !== null ? b.lqi : 999);
    } else if (sortCol === "role") {
      r = natCmp(a.roleLabel || "", b.roleLabel || "");
    } else if (sortCol === "route") {
      r = Number(b.hopCount || 1) - Number(a.hopCount || 1);
      if (r === 0) r = natCmp(a.parentLabel || "", b.parentLabel || "");
    } else if (sortCol === "signal") {
      var la = (a.lqi !== null && a.lqi !== undefined) ? Number(a.lqi) : -999;
      var lb = (b.lqi !== null && b.lqi !== undefined) ? Number(b.lqi) : -999;
      r = la - lb;
    } else if (sortCol === "activity") {
      var ta = (a.lastActivityMs !== null && a.lastActivityMs !== undefined) ? Number(a.lastActivityMs) : 0;
      var tb = (b.lastActivityMs !== null && b.lastActivityMs !== undefined) ? Number(b.lastActivityMs) : 0;
      r = tb - ta;
    } else if (sortCol === "hub") {
      r = natCmp(a.hubName || "", b.hubName || "");
    } else if (sortCol === "room") {
      r = natCmp(a.room || "zzz", b.room || "zzz");
    } else {
      r = natCmp(a.name || "", b.name || "");
    }
    if (r === 0) r = natCmp(a.name || "", b.name || "");
    return sortAsc ? r : -r;
  }

  var tableHeadMounted = false;
  var lastHeaderOptionSig = "";
  function computeHeaderOptionSig() {
    var multiHub = isMultiHubActive();
    var hbs = (Array.isArray(snap.hubs) ? snap.hubs : []).map(function(h) { return h.id + ":" + (h.name || "") + ":" + (h.nodeCount || 0); }).join(",");
    var rtrs = (snap.nodes || []).filter(function(n) { return Number(n.childCount || 0) > 0; }).map(function(n) { return n.id + ":" + n.childCount; }).join(",");
    var rms = (Array.isArray(snap.rooms) ? snap.rooms : []).join(",");
    return (multiHub ? "M1" : "M0") + "||" + hbs + "||" + (isShowRepairEnabled() ? "R1" : "R0") + "||" + rtrs + "||" + rms;
  }
  function mountTableHeader() {
    var thead = byId("networkThead");
    if (!thead) return;
    document.querySelectorAll(".p-dropdown-panel").forEach(function(p) {
      if (p._pvOwnerSelect && thead.contains(p._pvOwnerSelect) && p.parentNode) p.parentNode.removeChild(p);
    });

    var multiHub = isMultiHubActive();
    if (!multiHub && sortCol === "hub") {
      sortCol = "name";
      sortAsc = true;
    }

    var cols = [{ key: "name", label: "Device" }];
    if (multiHub) cols.push({ key: "hub", label: "Hub" });
    cols.push(
      { key: "status",   label: "Status" },
      { key: "role",     label: "Protocol & Role" },
      { key: "route",    label: "Parent Chain" },
      { key: "signal",   label: "Signal (LQI / RSSI)", helpHtml: window.hnmBuildRfScaleGuideHtml(false) },
      { key: "activity", label: "Traffic & Last Seen" },
      { key: "room",     label: "Room" }
    );

    var hdrCells = cols.map(function(c) {
      var isS = (sortCol === c.key);
      var ico = isS ? (sortAsc ? "fa-arrow-up" : "fa-arrow-down") : "fa-sort";
      var helpAttr = c.helpHtml ? (' data-help-width="390" data-hover-html="' + escapeHtml(c.helpHtml) + '"') : '';
      var helpIco = c.helpHtml ? ' <i class="fa-regular fa-circle-question text-500"></i>' : '';
      return '<th class="rc-sortable-th p-sortable-column' + (isS ? " is-sorted p-highlight" : "") + '" data-sort="' + c.key + '"' + helpAttr + '>' +
        '<span class="rc-th-inner"><span>' + escapeHtml(c.label) + helpIco + '</span><i class="fa-regular ' + ico + ' rc-sort-ico"></i></span>' +
      '</th>';
    }).join("");

    var hubsForFilter = (Array.isArray(snap.hubs) && snap.hubs.length > 0) ? snap.hubs : [snap.hub || { id: "hub", name: "Hubitat" }];
    var routersForFilter = (snap.nodes || []).filter(function(n) { return Number(n.childCount || 0) > 0; })
      .sort(function(a, b) { return natCmp(a.name, b.name); });
    var roomsList = Array.isArray(snap.rooms) ? snap.rooms : [];

    var showRepOpt = isShowRepairEnabled();
    if (!showRepOpt && flt.status === "repair") flt.status = "all";

    var hubFltTh = multiHub
      ? ('<th><select id="fltHubSel" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by hub">' +
          '<option value="all">All Hubs</option>' +
          hubsForFilter.map(function(hb) {
            var hCnt = (hb.nodeCount !== undefined) ? Number(hb.nodeCount) : (snap.nodes || []).filter(function(n) { return String(n.hubId || "hub") === String(hb.id); }).length;
            return '<option value="' + escapeHtml(hb.id) + '">' + escapeHtml((hb.name || hb.id) + " (" + hCnt + ")") + '</option>';
          }).join("") +
        '</select></th>')
      : '';

    var fltRowHtml = '<tr class="hnm-col-flt-row">' +
      '<th><div class="hnm-hdr-in-wrap" style="min-width:184px;"><i class="fa-regular fa-magnifying-glass hnm-hdr-in-ico"></i><input type="text" id="fltDeviceIn" class="p-inputtext hnm-hdr-in" style="min-width:184px !important;" placeholder="Filter devices..."><span role="button" tabindex="0" id="fltDeviceClr" class="hnm-hdr-clear-btn" aria-label="Clear"><i class="fa-regular fa-xmark"></i></span></div></th>' +
      hubFltTh +
      '<th><select id="fltStatusSel" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by status">' +
        '<option value="all">All Statuses</option>' +
        (showRepOpt ? '<option value="repair">Re-pair Recommended</option>' : '') +
        '<option value="healthy">Healthy</option>' +
        '<option value="weak_any">Weak / Asym / Crit</option>' +
        '<option value="weak">Weak RF</option>' +
        '<option value="asymmetric">Asymmetric Cost</option>' +
        '<option value="critical">Critical RF</option>' +
        '<option value="offline">Silent / Offline</option>' +
      '</select></th>' +
      '<th><select id="fltRoleSel" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by protocol and role">' +
        '<option value="all">All Protocols</option>' +
        '<option value="zb_router">Zigbee Routers</option>' +
        '<option value="zb_end">Zigbee End Devices</option>' +
        '<option value="zwave">Z-Wave</option>' +
        '<option value="matter">Matter / Thread</option>' +
        '<option value="lan">LAN / Virtual</option>' +
        '<option value="hubmesh">Hub Mesh</option>' +
      '</select></th>' +
      '<th><select id="fltRouteSel" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by route">' +
        '<option value="all">All Routes</option>' +
        '<option value="direct">Direct to Hub (1-Hop)</option>' +
        '<option value="multihop">Via Repeater (2+ Hops)</option>' +
        routersForFilter.map(function(rt) { return '<option value="via_' + escapeHtml(rt.id) + '">via ' + escapeHtml(rt.name) + ' (' + rt.childCount + ')</option>'; }).join("") +
      '</select></th>' +
      '<th><div class="hnm-hdr-in-wrap" style="min-width:184px;"><i class="fa-regular fa-signal hnm-hdr-in-ico"></i><input type="text" id="fltSignalIn" class="p-inputtext hnm-hdr-in" style="min-width:184px !important;" placeholder="&lt;120, 200-255"><span role="button" tabindex="0" id="fltSignalClr" class="hnm-hdr-clear-btn" aria-label="Clear"><i class="fa-regular fa-xmark"></i></span></div></th>' +
      '<th><select id="fltActivitySel" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by last seen">' +
        '<option value="all">Any Time</option>' +
        '<option value="le_1">Active &le; 1h</option>' +
        '<option value="le_6">Active &le; 6h</option>' +
        '<option value="le_24">Active &le; 24h</option>' +
        '<option value="gt_24">Silent &gt; 24h</option>' +
        '<option value="offline">Offline / Stale</option>' +
      '</select></th>' +
      '<th><select id="fltRoomSel" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by room">' +
        '<option value="all">All Rooms</option>' +
        roomsList.map(function(rm) { return '<option value="' + escapeHtml(rm) + '">' + escapeHtml(rm) + '</option>'; }).join("") +
        '<option value="__unassigned__">Unassigned</option>' +
      '</select></th>' +
    '</tr>';

    thead.innerHTML = '<tr class="hnm-col-hdr-row">' + hdrCells + '</tr>' + fltRowHtml;
    tableHeadMounted = true;
    lastHeaderOptionSig = computeHeaderOptionSig();

    thead.querySelectorAll("th.rc-sortable-th").forEach(function(th) {
      th.addEventListener("click", function() {
        var k = th.getAttribute("data-sort");
        if (sortCol === k) sortAsc = !sortAsc;
        else { sortCol = k; sortAsc = true; }
        syncHeaderSortIndicators();
        renderTableBody(false);
      });
    });

    var bindTextFlt = function(inId, clrId, key) {
      var inp = byId(inId), clr = byId(clrId);
      if (!inp) return;
      inp.value = flt[key] || "";
      var syncUi = function() {
        var has = inp.value.trim().length > 0;
        inp.classList.toggle("is-filled", has);
        if (clr) clr.style.display = has ? "inline-flex" : "none";
      };
      inp.addEventListener("input", function() {
        flt[key] = inp.value;
        syncUi();
        refreshAllViews();
      });
      inp.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });
        if (clr) {
          clr.addEventListener("click", function(e) {
            e.preventDefault();
            e.stopPropagation();
            inp.value = "";
            flt[key] = "";
            syncUi();
            refreshAllViews();
          });
        }
      syncUi();
    };
    bindTextFlt("fltDeviceIn", "fltDeviceClr", "name");
    bindTextFlt("fltSignalIn", "fltSignalClr", "signal");

    var bindSelFlt = function(selId, key) {
      var sel = byId(selId);
      if (!sel) return;
      sel.value = flt[key] || "all";
      sel.addEventListener("change", function() {
        flt[key] = sel.value || "all";
        activeKpiMode = "";
        syncKpiHighlight();
        refreshAllViews();
      });
    };
    var hubSel = byId("fltHubSel");
    if (hubSel) {
      hubSel.value = activeHubFilter || "all";
      hubSel.addEventListener("change", function() {
        activeHubFilter = hubSel.value || "all";
        saveUiPrefs({ hubFilter: activeHubFilter });
        renderHubPills();
        refreshAllViews();
      });
    }
    bindSelFlt("fltStatusSel", "status");
    bindSelFlt("fltRoleSel", "role");
    bindSelFlt("fltRouteSel", "route");
    bindSelFlt("fltActivitySel", "activity");
    bindSelFlt("fltRoomSel", "room");

    if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(thead);
    var r1 = thead.querySelector("tr.hnm-col-hdr-row");
    if (r1 && r1.offsetHeight > 24) {
      thead.style.setProperty("--hnm-hdr-r1-h", r1.offsetHeight + "px");
    }
  }

  function syncHeaderSortIndicators() {
    var thead = byId("networkThead");
    if (!thead) return;
    thead.querySelectorAll("th.rc-sortable-th").forEach(function(th) {
      var k = th.getAttribute("data-sort");
      var isS = (k === sortCol);
      th.classList.toggle("is-sorted", isS);
      th.classList.toggle("p-highlight", isS);
      var ic = th.querySelector(".rc-sort-ico");
      if (ic) ic.className = "fa-regular " + (isS ? (sortAsc ? "fa-arrow-up" : "fa-arrow-down") : "fa-sort") + " rc-sort-ico";
    });
  }

  function renderTableBody(redrawGraph) {
    var shouldRedrawGraph = (redrawGraph !== false);
    var tbody = byId("networkTbody");
    if (!tbody) return;
    var multiHub = isMultiHubActive();
    var allNodes = Array.isArray(snap.nodes) ? snap.nodes : [];
    var filtered = allNodes.filter(matchesRowFilters).sort(compareNodes);

    if (filtered.length === 0) {
      tbody.innerHTML = '<tr><td colspan="' + (multiHub ? 8 : 7) + '" class="text-center text-600 py-4">No network nodes match the active filters.</td></tr>';
    } else {
      tbody.innerHTML = filtered.map(function(n) {
        var stCls = "st-" + String(n.status || "healthy");
        var stIcon = n.isOffline ? "fa-triangle-exclamation" : (n.isCritRf || n.isWeakRf || n.isAsymmetric ? "fa-tower-broadcast" : "fa-circle-check");
        var stText = n.statusLabel || "Healthy";

        var sigHtml = '<span class="text-600">&mdash;</span>';
        var sigHoverAttr = ' data-help-width="390" data-hover-html="' + escapeHtml(window.hnmBuildRfScaleGuideHtml(false)) + '"';
        if (n.lqi !== null && n.lqi !== undefined) {
          var bandWord = window.hnmSignalTierWord(n);
          sigHtml = '<div class="flex flex-column cursor-help"' + sigHoverAttr + '>' +
            '<span class="font-semibold">LQI ' + n.lqi + ((n.rssi !== null && n.rssi !== undefined) ? (' <span class="text-600 font-normal">&middot; ' + n.rssi + ' dBm</span>') : '') + ' <span class="text-xs text-600 font-normal">(' + escapeHtml(bandWord) + ')</span></span>' +
            ((n.inCost !== null && n.inCost !== undefined && n.outCost !== null && n.outCost !== undefined)
              ? ('<span class="text-xs text-600">inCost ' + n.inCost + ' &middot; outCost ' + n.outCost + '</span>')
              : '') +
          '</div>';
        }

        var isHubRoot = !n.parentNodeId || n.parentNodeId === "hub" || String(n.parentNodeId).indexOf("hub_") === 0;
        var routeIcon = !isHubRoot ? "fa-arrows-turn-right" : "fa-bullseye";
''' + "\n" + '''
        var chainDisplay = window.hnmFormatParentChainDisplay(n, false);
        var hopsNum = Number(n.hopCount || 1);
        var hopNote = (hopsNum > 1) ? ('<span class="rc-meta-pill">' + hopsNum + ' hops</span>') : '';
        var childNote = (n.childCount && Number(n.childCount) > 0) ? ('<span class="rc-meta-pill rc-meta-type">' + n.childCount + ' routed</span>') : '';

        var trafficSub = [];
        if (n.messageCount !== null && n.messageCount !== undefined) trafficSub.push(n.messageCount + " msgs");
        if (n.rejoinCount !== null && n.rejoinCount !== undefined && Number(n.rejoinCount) > 0) trafficSub.push(n.rejoinCount + " rejoins");
        var actHtml = '<div class="flex flex-column">' +
          '<span>' + escapeHtml(n.lastActivityRel || "Never") + '</span>' +
          (trafficSub.length > 0 ? ('<span class="text-xs text-600">' + escapeHtml(trafficSub.join(" \u00B7 ")) + '</span>') : '') +
        '</div>';

        var roomHtml = n.room
          ? ('<span class="rc-meta-pill rc-meta-room"><i class="fa-regular fa-bed-front"></i><span>' + escapeHtml(n.room) + '</span></span>')
          : '<span class="rc-meta-pill rc-meta-room is-unassigned">Unassigned</span>';

        var hubTd = multiHub
          ? ('<td><div class="hnm-pill-row"><span class="rc-meta-pill" title="Owning Hub"><i class="fa-regular fa-server"></i><span>' + escapeHtml(n.hubName || (snap.hub && snap.hub.name) || "Hubitat") + '</span></span></div></td>')
          : '';

        var hoverAttr = ' data-help-width="395" data-hover-html="' + escapeHtml(window.hnmBuildNodeHoverHtml(n)) + '"';
        var selCls = (selectedNodeId && String(selectedNodeId) === String(n.id)) ? ' class="is-selected-node"' : '';
        var repairPill = "";
        if (isShowRepairEnabled() && n.repairRecommended) {
          var rpTxt = (n.repairGainLqi && Number(n.repairGainLqi) > 0) ? ("Re-pair (+" + Number(n.repairGainLqi) + " LQI)") : "Re-pair Upgrade";
          repairPill = '<span class="hnm-repair-pill"' + hoverAttr + '><i class="fa-regular fa-circle-up"></i><span>' + escapeHtml(rpTxt) + '</span></span>';
        }

        return '<tr' + selCls + ' data-row-id="' + escapeHtml(n.id) + '">' +
          '<td><div class="hnm-pill-row"><span role="button" tabindex="0" class="hnm-dev-link" data-inspect-id="' + escapeHtml(n.id) + '"' + hoverAttr + '><i class="fa-regular ' + escapeHtml(n.icon || "fa-microchip") + ' text-600"></i><span>' + escapeHtml(n.name) + '</span></span></div></td>' +
          hubTd +
          '<td><div class="hnm-pill-row"><span class="hnm-status-pill ' + escapeHtml(stCls) + '"' + hoverAttr + '><i class="fa-regular ' + stIcon + '"></i><span>' + escapeHtml(stText) + '</span></span>' + repairPill + '</div></td>' +
          '<td><div class="hnm-pill-row"><span class="rc-meta-pill"><i class="fa-regular ' + (n.role === "router" ? "fa-tower-broadcast" : "fa-circle-nodes") + '"></i><span>' + escapeHtml(n.roleLabel || n.protocol) + '</span></span></div></td>' +
          '<td><div class="hnm-pill-row"><span class="rc-meta-pill hnm-chain-pill"' + hoverAttr + '><i class="fa-regular ' + routeIcon + '"></i><span>' + escapeHtml(chainDisplay) + '</span></span>' + hopNote + childNote + '</div></td>' +
          '<td>' + sigHtml + '</td>' +
          '<td>' + actHtml + '</td>' +
          '<td><div class="hnm-pill-row">' + roomHtml + '</div></td>' +
        '</tr>';
      }).join("");
    }

    tbody.querySelectorAll("[data-inspect-id]").forEach(function(btn) {
      var triggerInspect = function(e) {
        if (e) { e.preventDefault(); e.stopPropagation(); }
        openNodeInspectorModal(btn.getAttribute("data-inspect-id"));
      };
      btn.addEventListener("click", triggerInspect);
      btn.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") triggerInspect(e);
      });
    });

    var cntEl = byId("hnmShowingCountTxt");
    if (cntEl) {
      cntEl.textContent = "Showing " + filtered.length + " of " + allNodes.length + " mapped nodes";
    }
    var pillTxt = filtered.length + (filtered.length === 1 ? " node" : " nodes");
    var mapPill = byId("hnmMapSummaryPill");
    if (mapPill) mapPill.textContent = pillTxt;
    var tblPill = byId("hnmTableSummaryPill");
    if (tblPill) tblPill.textContent = pillTxt;

    if (shouldRedrawGraph) {
      var allHubs = (Array.isArray(snap.hubs) && snap.hubs.length > 0) ? snap.hubs : [snap.hub || { id: "hub", name: "Hubitat", online: true }];
      var visibleHubs = (activeHubFilter === "all") ? allHubs : allHubs.filter(function(h) { return String(h.id) === activeHubFilter; });
      if (visibleHubs.length === 0) visibleHubs = [allHubs[0]];
      var visHubIds = {};
      visibleHubs.forEach(function(h) { visHubIds[String(h.id)] = true; });

      var filteredIds = {};
      filtered.forEach(function(n) { filteredIds[n.id] = true; });
      var mapNodes = filtered.slice();
      filtered.forEach(function(n) {
        var chainArr = Array.isArray(n.parentChainIds) ? n.parentChainIds : (n.parentNodeId ? [n.parentNodeId] : []);
        chainArr.forEach(function(ancId) {
          if (ancId && !visHubIds[ancId] && ancId !== "hub" && !filteredIds[ancId]) {
            var parentObj = allNodes.filter(function(x) { return String(x.id) === String(ancId); })[0];
            if (parentObj) {
              filteredIds[parentObj.id] = true;
              mapNodes.push(parentObj);
            }
          }
        });
      });
      var mapEdges = (snap.edges || []).filter(function(e) {
        return (visHubIds[e.source] || filteredIds[e.source]) && filteredIds[e.target];
      });
      var mapHubLinks = (Array.isArray(snap.hubLinks) ? snap.hubLinks : []).filter(function(hl) {
        return visHubIds[hl.source] && visHubIds[hl.target];
      });
      mapCtrl.setData(visibleHubs, mapNodes, mapEdges, mapHubLinks);
    }
  }

  function updateKpiDom() {
    var c = snap.counts || {};
    var thr = snap.thresholds || {};
    var setTxt = function(id, v) { var el = byId(id); if (el) el.textContent = String(v); };
    var showRep = isShowRepairEnabled();
    window.HNM_SHOW_REPAIR_RECS = showRep;
    document.querySelectorAll('.hnm-leg-item[data-leg-tier="repair"]').forEach(function(el) {
      el.style.display = showRep ? "" : "none";
    });
    var hubCnt = Number(c.hubs || (Array.isArray(snap.hubs) ? snap.hubs.length : 1));
    var hubsOnlineCnt = Array.isArray(snap.hubs) ? snap.hubs.filter(function(h) { return h.online !== false; }).length : hubCnt;
    var stHubsWrap = byId("statusHubsWrap");
    var stHubsTxt = byId("statusHubsTxt");
    if (stHubsWrap && stHubsTxt) {
      if (isMultiHubActive()) {
        stHubsWrap.style.display = "inline-flex";
        stHubsTxt.textContent = "Hubs: " + hubCnt + " (" + hubsOnlineCnt + " online)";
      } else {
        stHubsWrap.style.display = "none";
      }
    }
    setTxt("kpiTotalNodesCnt", Number(c.total || 0));
    var sub1 = byId("kpiTotalNodesSub");
    if (sub1) sub1.innerHTML = (hubCnt > 1 ? (hubCnt + " hubs &middot; ") : "") + Number(c.routers || 0) + " router" + (Number(c.routers || 0) === 1 ? "" : "s") + " &middot; " + Number(c.rooms || 0) + " room" + (Number(c.rooms || 0) === 1 ? "" : "s") + " &middot; " + Number(c.healthy || 0) + " healthy";

    var wk = Number(c.weakTotal || 0), cr = Number(c.criticalRf || 0), asy = Number(c.asymmetric || 0), rep = showRep ? Number(c.repairRecommended || 0) : 0;
    setTxt("kpiWeakRfCnt", wk);
    var sub2 = byId("kpiWeakRfSub");
    if (sub2) {
      sub2.innerHTML = (wk === 0)
        ? (rep > 0 ? ("All LQI &ge; " + (thr.weakLqi || 120) + " &middot; " + rep + " re-pair upgrade" + (rep === 1 ? "" : "s")) : ("All radio links LQI &ge; " + (thr.weakLqi || 120)))
        : (cr + " critical &middot; " + Math.max(0, wk - cr) + " weak" + (asy > 0 ? (" (" + asy + " asym)") : "") + (rep > 0 ? (" &middot; " + rep + " re-pair") : ""));
    }
    var wWrap = byId("kpiWeakRfIconWrap");
    if (wWrap) wWrap.className = "flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem " + (cr > 0 ? "p-tag p-tag-danger" : (wk > 0 ? "p-tag p-tag-warning" : "reliability-healthy-icon"));

    var off = Number(c.offline || 0);
    setTxt("kpiOfflineCnt", off);
    var sub3 = byId("kpiOfflineSub");
    if (sub3) sub3.innerHTML = (off === 0) ? ("All nodes active within " + (thr.staleHours || 24) + "h") : (off + " silent &gt; " + (thr.staleHours || 24) + "h");
    var oWrap = byId("kpiOfflineIconWrap");
    if (oWrap) oWrap.className = "flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem " + (off > 0 ? "p-tag p-tag-warning" : "reliability-healthy-icon");

    var refEl = byId("hnmRefreshStatusTxt");
    if (refEl && snap.lastRefreshRel) {
      refEl.textContent = "Updated " + snap.lastRefreshRel;
    }
    var zbTxtEl = byId("statusZigbeeRadioTxt");
    var zbR = (snap.radios && snap.radios.zigbee) ? snap.radios.zigbee : null;
    if (zbTxtEl && zbR) {
      zbTxtEl.innerHTML = (zbR.enabled === true)
        ? ("Zigbee: Ch " + escapeHtml(zbR.channel !== null && zbR.channel !== undefined ? zbR.channel : "?") + " &middot; Pwr " + escapeHtml(zbR.powerLevel !== null && zbR.powerLevel !== undefined ? zbR.powerLevel : "?") + (zbR.panId ? (" &middot; PAN " + escapeHtml(zbR.panId)) : ""))
        : "Zigbee: Off";
    }
    syncManualRefreshButtonUi();
  }

  function syncKpiHighlight() {
    var cAll = byId("dataCollectionProxyCard"), cWeak = byId("kpiWeakRfCard"), cOff = byId("kpiOfflineCard");
    if (cAll) cAll.classList.toggle("is-kpi-active", activeKpiMode === "all");
    if (cWeak) cWeak.classList.toggle("is-kpi-active", activeKpiMode === "weak");
    if (cOff) cOff.classList.toggle("is-kpi-active", activeKpiMode === "offline");
  }

  function refreshAllViews(redrawGraph) {
    buildEmbedUrls();
    renderTableBody(redrawGraph !== false);
  }

  function formatNodeInspectorFields(n) {
    var routeVal = window.hnmFormatParentChainDisplay(n, true) + " (" + (n.hopCount || 1) + ((n.hopCount || 1) === 1 ? " hop" : " hops") + ")";
    if (Number(n.childCount || 0) > 0) {
      routeVal += " \u00B7 " + Number(n.childCount) + " child" + (Number(n.childCount) === 1 ? "" : "ren");
    }
    var sigVal = "N/A (Non-RF)";
    if (n.lqi !== null && n.lqi !== undefined) {
      sigVal = "LQI " + n.lqi + "/255" + ((n.rssi !== null && n.rssi !== undefined) ? (" \u00B7 " + n.rssi + " dBm") : "") + " (" + window.hnmSignalTierWord(n) + ")";
    }
    var hubDisplay = (n.hubName || (snap.hub && snap.hub.name) || "Hubitat") + (isMultiHubActive() ? (n.isRemoteHubNode ? " (Federated Peer)" : " (Primary Hub)") : "");
    return {
      hub: hubDisplay,
      role: n.roleLabel || n.protocol || "Device",
      route: routeVal,
      signal: sigVal,
      cost: (n.inCost !== null && n.inCost !== undefined) ? ("in " + n.inCost + " / out " + n.outCost + (n.isAsymmetric ? " (Asym)" : " (1=best)")) : "Leaf / Routed",
      addr: n.shortId ? ("0x" + n.shortId + (n.zigbeeId ? (" \u00B7 " + n.zigbeeId) : "")) : (n.dni || ("#" + n.id)),
      room: (n.room || "Unassigned") + (n.driver ? (" \u00B7 " + n.driver) : ""),
      traffic: ((n.messageCount !== null && n.messageCount !== undefined) ? (n.messageCount + " frames") : "Active") + ((n.rejoinCount !== null && n.rejoinCount !== undefined) ? (" \u00B7 " + n.rejoinCount + " rejoins") : "") + ((n.batteryPct !== null && n.batteryPct !== undefined) ? (" \u00B7 Bat " + n.batteryPct + "%") : ""),
      activity: (n.lastActivityRel || "Never") + (n.lastActivityText ? (" (" + n.lastActivityText + ")") : "")
    };
  }

  function updateOpenPopupsInPlace(nodesSource) {
    var list = Array.isArray(nodesSource) ? nodesSource : (snap.nodes || []);
    mapCtrl.updateHoverMetadata(list);

    var portal = byId("rcGlobalHelpPortal");
    if (portal && portal.style.display !== "none") {
      var popCard = portal.querySelector(".hnm-pop-card[data-pop-node-id]");
      var popId = popCard ? String(popCard.getAttribute("data-pop-node-id") || "") : "";
      if (popId) {
        var popNode = list.filter(function(x) { return String(x.id) === popId; })[0];
        if (popNode) portal.innerHTML = window.hnmBuildNodeHoverHtml(popNode);
      }
    }

    var modal = byId("hnmNodeInspectorModal");
    if (modal && modal.classList.contains("rc-modal-open") && selectedNodeId) {
      var mNode = list.filter(function(x) { return String(x.id) === String(selectedNodeId); })[0];
      if (mNode) {
        var kv = formatNodeInspectorFields(mNode);
        Object.keys(kv).forEach(function(k) {
          var el = modal.querySelector('[data-kv-field="' + k + '"]');
          if (el) el.textContent = kv[k];
        });
        var pillEl = modal.querySelector("[data-modal-status-pill]");
        if (pillEl) {
          pillEl.className = "hnm-status-pill st-" + String(mNode.status || "healthy");
          pillEl.textContent = mNode.statusLabel || "Healthy";
        }
      }
    }
  }

  function patchNonTopologyMetadata(freshSnap) {
    if (!freshSnap || typeof freshSnap !== "object") return;
    if (freshSnap.preferences) snap.preferences = freshSnap.preferences;
    if (freshSnap.radios) snap.radios = freshSnap.radios;
    if (freshSnap.lastRefreshRel) snap.lastRefreshRel = freshSnap.lastRefreshRel;
    if (freshSnap.generatedAtMs) snap.generatedAtMs = freshSnap.generatedAtMs;
    var freshById = {};
    (Array.isArray(freshSnap.nodes) ? freshSnap.nodes : []).forEach(function(fn) { freshById[String(fn.id)] = fn; });
    (Array.isArray(snap.nodes) ? snap.nodes : []).forEach(function(cn) {
      var fn = freshById[String(cn.id)];
      if (!fn) return;
      ["lqi", "rssi", "inCost", "outCost", "messageCount", "rejoinCount", "rttMs", "batteryPct", "lastActivityMs", "lastActivityRel", "lastActivityText"].forEach(function(k) {
        if (fn[k] !== undefined) cn[k] = fn[k];
      });
    });
    updateKpiDom();
    updateOpenPopupsInPlace(freshSnap.nodes || snap.nodes);
    var portalOpen = byId("rcGlobalHelpPortal");
    var isHoveringTable = Boolean(portalOpen && portalOpen.style.display !== "none" && document.querySelector("#networkTbody .rc-help-open"));
    if (!isHoveringTable) {
      renderTableBody(false);
    }
  }

  function applySnapshot(nextSnap, redrawGraph) {
    if (!nextSnap || typeof nextSnap !== "object") return;
    snap = nextSnap;
    window.HNM_SHOW_REPAIR_RECS = isShowRepairEnabled();
    if (snap.thresholds) window.hnmSetActiveThresholds(snap.thresholds);
    window.hnmBindLegendHoverTooltips(document);
    updateKpiDom();
    renderHubPills();
    renderProtocolPills();
    if (!tableHeadMounted || computeHeaderOptionSig() !== lastHeaderOptionSig) {
      mountTableHeader();
    } else {
      syncHeaderSortIndicators();
    }
    refreshAllViews(redrawGraph !== false);
    updateOpenPopupsInPlace(snap.nodes);
  }
''' + "\n" + '''
  var modalOpenedAtMs = 0;
  function openNodeInspectorModal(nodeId) {
    var n = (snap.nodes || []).filter(function(x) { return String(x.id) === String(nodeId); })[0];
    if (!n) return;
    modalOpenedAtMs = Date.now();
    selectedNodeId = String(n.id);
    mapCtrl.setSelectedNode(selectedNodeId);
    renderTableBody(false);
    if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();

    var modal = byId("hnmNodeInspectorModal");
    if (!modal) {
      modal = mkEl("div", "rc-modal-overlay");
      modal.id = "hnmNodeInspectorModal";
      document.body.appendChild(modal);
      modal.addEventListener("click", function(e) {
        if (e.target === modal && (Date.now() - modalOpenedAtMs) > 260) closeNodeInspectorModal();
      });
    }

    var devHref = n.isPeerHub ? "#" : (n.remoteDeviceUrl ? String(n.remoteDeviceUrl) : ("/device/edit/" + encodeURIComponent(String(n.id))));
    var openDevBtn = n.isPeerHub ? "" : ('<a href="' + escapeHtml(devHref) + '" target="_blank" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn"><span class="p-button-icon p-button-icon-left fa-regular fa-up-right-from-square"></span><span class="p-button-label">Open Device</span></a>');
    var stCls = "st-" + String(n.status || "healthy");
    var kv = formatNodeInspectorFields(n);

    var repairModalSection = "";
    if (isShowRepairEnabled() && n.repairRecommended) {
      var candListHtml = (Array.isArray(n.repairCandidates) ? n.repairCandidates : []).map(function(cd) {
        return '<span class="rc-meta-pill"><i class="fa-regular fa-tower-broadcast"></i><span>' + escapeHtml(cd.name + (cd.room ? (" \u00B7 " + cd.room) : "") + " \u00B7 LQI " + cd.lqi + (cd.sameRoom ? " (same room)" : "")) + '</span></span>';
      }).join(" ");
      repairModalSection = '<div class="hnm-repair-callout">' +
        '<div class="hnm-repair-hdr"><i class="fa-regular fa-circle-up"></i><span>Connectivity Upgrade &mdash; Consider Re-Pairing</span></div>' +
        '<div><strong>Expected gain:</strong> ' + escapeHtml(n.repairGainText || "Stronger mesh routing path available") + '</div>' +
        (candListHtml ? ('<div class="flex flex-wrap align-items-center gap-2 py-1"><strong>Stronger repeaters:</strong> ' + candListHtml + '</div>') : '') +
        '<div class="hnm-repair-note"><i class="fa-regular fa-triangle-exclamation mr-1"></i><strong>Important before re-pairing:</strong> Standard Zigbee in-place re-pairing (<em>Devices &rarr; Add Device &rarr; Zigbee</em> without deleting the device first) preserves your Device ID, Flows, and Rules, <strong>but you may need to re-select or re-save the device in Hubitat Groups &amp; Scenes, hardware group bindings, or button apps after re-pairing.</strong></div>' +
      '</div>';
    }

    modal.innerHTML = '<div class="hnm-modal-card" role="dialog" aria-modal="true" aria-label="' + escapeHtml(n.name) + '">' +
      '<div class="hnm-modal-hdr">' +
        '<div class="hnm-modal-title">' +
          '<i class="fa-regular ' + escapeHtml(n.icon || "fa-microchip") + '"></i>' +
          '<span>' + escapeHtml(n.name) + '</span>' +
          '<span data-modal-status-pill="1" class="hnm-status-pill ' + escapeHtml(stCls) + '">' + escapeHtml(n.statusLabel || "Healthy") + '</span>' +
        '</div>' +
        '<div class="flex align-items-center gap-2">' +
          openDevBtn +
          '<span role="button" tabindex="0" id="hnmModalCloseBtn" class="p-button p-component p-button-icon-only p-button-rounded p-button-text cursor-pointer" aria-label="Close"><i class="fa-regular fa-xmark"></i></span>' +
        '</div>' +
      '</div>' +
      '<div class="hnm-modal-body">' +
        '<div class="hnm-kv-grid">' +
          (isMultiHubActive() ? ('<div class="hnm-kv-box"><span class="hnm-kv-lbl">Owning Hub</span><span class="hnm-kv-val" data-kv-field="hub">' + escapeHtml(kv.hub) + '</span></div>') : '') +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Protocol &amp; Role</span><span class="hnm-kv-val" data-kv-field="role">' + escapeHtml(kv.role) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Parent Chain</span><span class="hnm-kv-val" data-kv-field="route">' + escapeHtml(kv.route) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Signal (LQI / RSSI)</span><span class="hnm-kv-val" data-kv-field="signal">' + escapeHtml(kv.signal) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Neighbor Cost</span><span class="hnm-kv-val" data-kv-field="cost">' + escapeHtml(kv.cost) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Address / DNI</span><span class="hnm-kv-val" data-kv-field="addr">' + escapeHtml(kv.addr) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Room &amp; Driver</span><span class="hnm-kv-val" data-kv-field="room">' + escapeHtml(kv.room) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Traffic &amp; Power</span><span class="hnm-kv-val" data-kv-field="traffic">' + escapeHtml(kv.traffic) + '</span></div>' +
          '<div class="hnm-kv-box"><span class="hnm-kv-lbl">Last Activity</span><span class="hnm-kv-val" data-kv-field="activity">' + escapeHtml(kv.activity) + '</span></div>' +
        '</div>' +
        repairModalSection +
        ((n.protocol === "zigbee" || n.protocol === "zwave") ? window.hnmBuildRfScaleGuideHtml(false) : '') +
      '</div>' +
    '</div>';

    modal.classList.add("rc-modal-open");
    var closeBtn = byId("hnmModalCloseBtn");
    if (closeBtn) {
      closeBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        closeNodeInspectorModal();
      });
      closeBtn.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          e.stopPropagation();
          closeNodeInspectorModal();
        }
      });
    }
  }

  function closeNodeInspectorModal() {
    var m = byId("hnmNodeInspectorModal");
    if (m) m.classList.remove("rc-modal-open");
    selectedNodeId = null;
    mapCtrl.setSelectedNode(null);
    renderTableBody(false);
  }

  function handleIncomingLiveSnapshot(res, isInitialWarmup) {
    if (!res || !res.ok) return;
    if (res.preferences) snap.preferences = res.preferences;
    var nextSig = window.hnmComputeTopologySignature(res);
    var isManual = (getUiRefreshModeSetting() === "manual");

    if (isInitialWarmup && !initialColdHydrated) {
      initialColdHydrated = true;
      renderedTopologySig = nextSig;
      pendingTopologySnap = null;
      applySnapshot(res, true);
      return;
    }

    if (nextSig === renderedTopologySig) {
      pendingTopologySnap = null;
      patchNonTopologyMetadata(res);
      syncManualRefreshButtonUi();
      return;
    }

    if (!isManual) {
      renderedTopologySig = nextSig;
      pendingTopologySnap = null;
      applySnapshot(res, true);
      syncManualRefreshButtonUi();
    } else {
      pendingTopologySnap = res;
      updateOpenPopupsInPlace(res.nodes || []);
      if (res.lastRefreshRel) {
        snap.lastRefreshRel = res.lastRefreshRel;
        var refEl = byId("hnmRefreshStatusTxt");
        if (refEl) refEl.textContent = "Updated " + res.lastRefreshRel + " (topology update pending)";
      }
      syncManualRefreshButtonUi();
    }
  }
''' + "\n" + '''
  var activeSnapshotRev = String((snap && snap.rev) || "");

  function fetchFullBootstrap(isInitialWarmup) {
    if (!BOOT.accessToken || document.hidden === true) return Promise.resolve(false);
    var u = String(BOOT.apiBase) + "/api/bootstrap?access_token=" + encodeURIComponent(String(BOOT.accessToken));
    return fetch(u, {
      credentials: "same-origin",
      cache: "no-store",
      headers: { "Authorization": "Bearer " + String(BOOT.accessToken) }
    })
      .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : null; })
      .then(function(res) {
        if (res && res.ok) {
          if (res.rev) activeSnapshotRev = String(res.rev);
          handleIncomingLiveSnapshot(res, Boolean(isInitialWarmup));
          if (res.loopbackAuthBlocked) hydrateFromSameOriginBrowserIfNeeded();
          return true;
        }
        return false;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Network Mapper] Live bootstrap failed:", err);
        return false;
      });
  }

  function fetchBootstrapLive(isInitialWarmup) {
    if (!BOOT.accessToken || document.hidden === true) return Promise.resolve(false);
    if (isInitialWarmup || !activeSnapshotRev) {
      return fetchFullBootstrap(isInitialWarmup);
    }
    var stUrl = String(BOOT.apiBase) + "/api/status?knownRev=" + encodeURIComponent(activeSnapshotRev) + "&access_token=" + encodeURIComponent(String(BOOT.accessToken));
    return fetch(stUrl, {
      credentials: "same-origin",
      cache: "no-store",
      headers: { "Authorization": "Bearer " + String(BOOT.accessToken) }
    })
      .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : null; })
      .then(function(stRes) {
        if (!stRes || !stRes.ok) return false;
        if (stRes.loopbackAuthBlocked) hydrateFromSameOriginBrowserIfNeeded();
        if (stRes.unchanged === true) {
          if (stRes.lastRefreshRel && !pendingTopologySnap) {
            snap.lastRefreshRel = stRes.lastRefreshRel;
            var refEl = byId("hnmRefreshStatusTxt");
            if (refEl) refEl.textContent = "Updated " + stRes.lastRefreshRel;
          }
          return true;
        }
        return fetchFullBootstrap(false);
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Network Mapper] Live status poll failed:", err);
        return false;
      });
  }

  function wireControls() {
    var navToConfig = function(e) {
      if (e) { e.preventDefault(); e.stopPropagation(); }
      var nativeLink = document.querySelector('a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), button[name*="toConfigPage"], input[name*="toConfigPage"]');
      if (nativeLink) {
        nativeLink.click();
        return;
      }
      if (typeof window._rcNetworkMapperSpaCleanup === "function") window._rcNetworkMapperSpaCleanup();
      window.location.href = "/installedapp/configure/" + encodeURIComponent(String(BOOT.appId)) + "/configPage";
    };
    var gearBtn = byId("topGearConfigBtn");
    if (gearBtn) gearBtn.addEventListener("click", navToConfig);
    var cfgBtn = byId("openConfigPageBtn");
    if (cfgBtn) cfgBtn.addEventListener("click", navToConfig);

    var kpiAll = byId("dataCollectionProxyCard");
    if (kpiAll) {
      kpiAll.addEventListener("click", function(e) {
        if (e.target && e.target.closest && e.target.closest("#openConfigPageBtn")) return;
        activeKpiMode = (activeKpiMode === "all") ? "" : "all";
        flt.status = "all";
        var s = byId("fltStatusSel");
        if (s) { s.value = "all"; if (s._pvSync) s._pvSync(); }
        syncKpiHighlight();
        refreshAllViews();
      });
    }
    var kpiWeak = byId("kpiWeakRfCard");
    if (kpiWeak) {
      kpiWeak.addEventListener("click", function() {
        var next = (activeKpiMode === "weak") ? "all" : "weak_any";
        activeKpiMode = (next === "all") ? "" : "weak";
        flt.status = next;
        var s = byId("fltStatusSel");
        if (s) { s.value = next; if (s._pvSync) s._pvSync(); }
        syncKpiHighlight();
        refreshAllViews();
      });
    }
    var kpiOff = byId("kpiOfflineCard");
    if (kpiOff) {
      kpiOff.addEventListener("click", function() {
        var next = (activeKpiMode === "offline") ? "all" : "offline";
        activeKpiMode = (next === "all") ? "" : "offline";
        flt.status = next;
        var s = byId("fltStatusSel");
        if (s) { s.value = next; if (s._pvSync) s._pvSync(); }
        syncKpiHighlight();
        refreshAllViews();
      });
    }

    var lySel = byId("hnmLayoutSelect");
    if (lySel) {
      lySel.value = activeLayout;
      if (lySel._pvSync) lySel._pvSync();
      lySel.addEventListener("change", function() {
        activeLayout = lySel.value || "radial";
        saveUiPrefs({ layout: activeLayout });
        mapCtrl.setLayout(activeLayout);
        buildEmbedUrls();
      });
    }

    var mIn = byId("hnmMapSearchInput"), mClr = byId("hnmMapSearchClearBtn");
    if (mIn) {
      mIn.addEventListener("input", function() {
        mapSearchText = mIn.value || "";
        if (mClr) mClr.style.display = mapSearchText.trim().length > 0 ? "inline-flex" : "none";
        mapCtrl.setHighlightQuery(mapSearchText);
        buildEmbedUrls();
      });
      mIn.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });
    }
    if (mClr && mIn) {
      mClr.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        mIn.value = "";
        mapSearchText = "";
        mClr.style.display = "none";
        mapCtrl.setHighlightQuery("");
        buildEmbedUrls();
      });
    }

    var bindRoleBtn = function(el, fn) {
      if (!el) return;
      el.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        fn(e);
      });
      el.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          e.stopPropagation();
          fn(e);
        }
      });
    };

    bindRoleBtn(byId("hnmZoomInBtn"), function() { mapCtrl.stepZoomPct(5); });
    bindRoleBtn(byId("hnmZoomOutBtn"), function() { mapCtrl.stepZoomPct(-5); });
    bindRoleBtn(byId("hnmZoomFitBtn"), function() { mapCtrl.resetView(); });
    bindRoleBtn(byId("hnmManualRefreshBtn"), function() {
      if (!pendingTopologySnap) return;
      var toApply = pendingTopologySnap;
      pendingTopologySnap = null;
      renderedTopologySig = window.hnmComputeTopologySignature(toApply);
      syncManualRefreshButtonUi();
      applySnapshot(toApply, true);
    });

    document.querySelectorAll(".hnm-copy-url-btn").forEach(function(btn) {
      bindRoleBtn(btn, function() {
        var tid = btn.getAttribute("data-copy-target");
        var inp = tid ? byId(tid) : null;
        if (!inp) return;
        inp.select();
        if (navigator.clipboard && window.isSecureContext) navigator.clipboard.writeText(inp.value);
        else { try { document.execCommand("copy"); } catch (eCp) {} }
        var orig = btn.getAttribute("data-orig-html") || btn.innerHTML;
        btn.setAttribute("data-orig-html", orig);
        btn.innerHTML = '<span class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span class="p-button-label">Copied!</span>';
        setTimeout(function() { btn.innerHTML = orig; }, 1500);
      });
    });

    var rstBtn = byId("resetFiltersBtn");
    bindRoleBtn(rstBtn, function() {
      activeHubFilter = "all";
      activeProtocol = "all";
      saveUiPrefs({ hubFilter: "all", protocol: "all" });
      activeKpiMode = "";
      mapSearchText = "";
      sortCol = "name";
      sortAsc = true;
      flt = { name: "", status: "all", role: "all", route: "all", signal: "", activity: "all", room: "all" };
      if (mIn) mIn.value = "";
      if (mClr) mClr.style.display = "none";
      mapCtrl.setHighlightQuery("");
      syncKpiHighlight();
      renderHubPills();
      renderProtocolPills();
      mountTableHeader();
      refreshAllViews();
    });

    var acc = byId("topologyMapAccordion");
    if (acc) {
      acc.addEventListener("toggle", function() {
        saveUiPrefs({ mapOpen: Boolean(acc.open) });
        if (acc.open) setTimeout(function() { mapCtrl.render(); }, 40);
      });
    }

    var tblAcc = byId("networkDevicesAccordion");
    if (tblAcc) {
      tblAcc.addEventListener("toggle", function() {
        saveUiPrefs({ tableOpen: Boolean(tblAcc.open) });
      });
    }

    var urlsAcc = byId("urlsAccordion");
    if (urlsAcc) {
      urlsAcc.addEventListener("toggle", function() {
        saveUiPrefs({ urlsOpen: Boolean(urlsAcc.open) });
      });
    }
  }

  var onKeyEsc = function(e) {
    if (e.key === "Escape") closeNodeInspectorModal();
  };
  document.addEventListener("keydown", onKeyEsc);

  var onResize = function() {
    if (byId("hnmTopologySvg")) mapCtrl.render();
  };
  window.addEventListener("resize", onResize);

  var domObs = new MutationObserver(function() {
    if (!byId("networkDevicesAccordion")) {
      if (typeof window._rcNetworkMapperSpaCleanup === "function") window._rcNetworkMapperSpaCleanup();
    }
  });
  if (document.body) domObs.observe(document.body, { childList: true, subtree: true });

  window._rcNetworkMapperSpaCleanup = function() {
    try { domObs.disconnect(); } catch (e0) {}
    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
    if (warmupTimer) { clearTimeout(warmupTimer); warmupTimer = null; }
    if (mapCtrl && typeof mapCtrl.destroy === "function") mapCtrl.destroy();
    document.removeEventListener("keydown", onKeyEsc);
    window.removeEventListener("resize", onResize);
    var oldModal = byId("hnmNodeInspectorModal");
    if (oldModal && oldModal.parentNode) oldModal.parentNode.removeChild(oldModal);
    if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();
    document.querySelectorAll(".p-dropdown-panel").forEach(function(p) {
      if (p._pvOwnerSelect && !document.body.contains(p._pvOwnerSelect) && p.parentNode) p.parentNode.removeChild(p);
    });
  };

  if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(document);
  wireControls();
  applySnapshot(snap, true);
  syncManualRefreshButtonUi();
  runInlinePoolSeedIfNeeded();

  if (!snap.cacheFresh) {
    warmupTimer = setTimeout(function() { fetchBootstrapLive(true); }, 1150);
  } else if (snap.loopbackAuthBlocked) {
    hydrateFromSameOriginBrowserIfNeeded();
  }

  pollTimer = setInterval(function() {
    if (document.hidden === true) return;
    if (!byId("networkDevicesAccordion")) {
      if (typeof window._rcNetworkMapperSpaCleanup === "function") window._rcNetworkMapperSpaCleanup();
      return;
    }
    fetchBootstrapLive(false);
  }, 30000);
'''
}

// ============================================================================
// FULLSCREEN / STANDALONE EMBED JS BUNDLE
// ============================================================================

String getFullscreenEmbedBundleJs() {
    return getCachedStaticString("fullscreenEmbedBundleJs") {
        StringBuilder b = new StringBuilder(32768)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\n")
        b.append(getTopologyMapEngineJs())
        b.append("\nwindow._rcMountNetworkMapperEmbed_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getFullscreenEmbedControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getFullscreenEmbedControllerJs() {
    return '''
  if (typeof window._rcNetworkMapperEmbedCleanup === "function") {
    try { window._rcNetworkMapperEmbedCleanup(); } catch (eClean) {}
  }

  BOOT = BOOT || {};
  var snap = BOOT.initialData || { counts: {}, nodes: [], edges: [], radios: {} };
  var spec = BOOT.spec || {};
  var activeEmbedHub = (spec.hub && spec.hub !== "all") ? String(spec.hub) : "all";
  var activeProtocol = spec.protocol || "all";
  var activeLayout = spec.layout || "radial";
  var roomFilter = String(spec.room || "").trim();

  var mapCtrl = window.hnmCreateTopologyController({
    svgEl: byId("hnmEmbedSvg"),
    stageEl: byId("hnmEmbedStage"),
    zoomInputEl: byId("hnmEmbedZoomInput"),
    zoomPresetBtnEl: byId("hnmEmbedZoomPresetBtn"),
    zoomPresetMenuEl: byId("hnmEmbedZoomPresetMenu"),
    zoomComboEl: byId("hnmEmbedZoomCombo"),
    isEmbed: Boolean(BOOT.isStandalone),
    initialLayout: activeLayout,
    onNodeClick: function(nodeId) {
      mapCtrl.setSelectedNode(nodeId);
    }
  });

  function renderPills() {
    window.HNM_SHOW_REPAIR_RECS = !(snap && snap.preferences && snap.preferences.showRepairRecommendations === false);
    document.querySelectorAll('.hnm-leg-item[data-leg-tier="repair"]').forEach(function(el) {
      el.style.display = window.HNM_SHOW_REPAIR_RECS ? "" : "none";
    });
    var hubHost = byId("hnmEmbedHubPills");
    var hubs = (Array.isArray(snap.hubs) && snap.hubs.length > 0) ? snap.hubs : [snap.hub || { id: "hub", name: "Hubitat", online: true }];
    window.HNM_MULTI_HUB_COUNT = hubs.length;
    if (hubHost) {
      if (hubs.length <= 1) {
        activeEmbedHub = "all";
        hubHost.classList.remove("is-visible");
        hubHost.innerHTML = "";
      } else {
        hubHost.classList.add("is-visible");
        var hItems = [{ id: "all", name: "All Hubs", count: Number((snap.counts && snap.counts.total) || (snap.nodes || []).length) }];
        hubs.forEach(function(hb) {
          hItems.push({ id: String(hb.id), name: String(hb.name || hb.id), count: Number(hb.nodeCount || 0) });
        });
        hubHost.innerHTML = hItems.map(function(it) {
          return '<span role="button" tabindex="0" class="hnm-proto-btn' + (it.id === activeEmbedHub ? " is-active" : "") + '" data-hub="' + escapeHtml(it.id) + '">' +
            '<i class="fa-regular fa-server"></i><span>' + escapeHtml(it.name) + '</span><span class="hnm-proto-cnt">' + it.count + '</span></span>';
        }).join("");
        hubHost.querySelectorAll("[data-hub]").forEach(function(btn) {
          var actEmbedHub = function(e) {
            e.preventDefault();
            e.stopPropagation();
            activeEmbedHub = btn.getAttribute("data-hub") || "all";
            renderPills();
            refreshEmbedMap();
          };
          btn.addEventListener("click", actEmbedHub);
          btn.addEventListener("keydown", function(e) {
            if (e.key === "Enter" || e.key === " ") actEmbedHub(e);
          });
        });
      }
    }

    var host = byId("hnmEmbedProtoPills");
    if (!host) return;
    var counts = snap.counts || {};
    var radios = snap.radios || {};
    var items = [{ key: "all", count: Number(counts.total || 0) }];
    ["zigbee", "zwave", "matter", "lan", "hubmesh"].forEach(function(pk) {
      var cnt = Number(counts[pk] || 0);
      if (cnt > 0 || (radios[pk] && radios[pk].enabled === true)) items.push({ key: pk, count: cnt });
    });
    host.innerHTML = items.map(function(p) {
      var meta = window.HNM_PROTO_META[p.key] || { label: p.key, icon: "fa-circle-nodes" };
      return '<span role="button" tabindex="0" class="hnm-proto-btn' + (p.key === activeProtocol ? " is-active" : "") + '" data-proto="' + p.key + '">' +
        '<i class="fa-regular ' + meta.icon + '"></i><span>' + escapeHtml(meta.label) + '</span><span class="hnm-proto-cnt">' + p.count + '</span></span>';
    }).join("");
    host.querySelectorAll(".hnm-proto-btn").forEach(function(btn) {
      var actEmbedProto = function(e) {
        e.preventDefault();
        e.stopPropagation();
        activeProtocol = btn.getAttribute("data-proto") || "all";
        renderPills();
        refreshEmbedMap();
      };
      btn.addEventListener("click", actEmbedProto);
      btn.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") actEmbedProto(e);
      });
    });
  }

  function refreshEmbedMap() {
    var allNodes = Array.isArray(snap.nodes) ? snap.nodes : [];
    var allHubs = (Array.isArray(snap.hubs) && snap.hubs.length > 0) ? snap.hubs : [snap.hub || { id: "hub", name: "Hubitat", online: true }];
    var visHubs = (activeEmbedHub === "all") ? allHubs : allHubs.filter(function(h) { return String(h.id) === activeEmbedHub; });
    if (visHubs.length === 0) visHubs = [allHubs[0]];
    var keep = {};
    visHubs.forEach(function(h) { keep[String(h.id)] = true; });

    var filtered = allNodes.filter(function(n) {
      return window.hnmMatchesFilterSpec(n, {
        hub: activeEmbedHub,
        protocol: activeProtocol,
        q: spec.q || "",
        status: spec.status || "all",
        role: spec.role || "all",
        route: spec.route || "all",
        signal: spec.signal || "",
        activity: spec.activity || "all",
        room: roomFilter || "all"
      }, Number(snap.generatedAtMs || Date.now()), window.HNM_SHOW_REPAIR_RECS !== false);
    });
    var embedNodes = filtered.slice();
    filtered.forEach(function(n) { keep[n.id] = true; });
    filtered.forEach(function(n) {
      var chainArr = Array.isArray(n.parentChainIds) ? n.parentChainIds : (n.parentNodeId ? [n.parentNodeId] : []);
      chainArr.forEach(function(ancId) {
        if (ancId && !keep[ancId] && ancId !== "hub") {
          var parentObj = allNodes.filter(function(x) { return String(x.id) === String(ancId); })[0];
          if (parentObj) {
            keep[parentObj.id] = true;
            embedNodes.push(parentObj);
          }
        }
      });
    });
    var edges = (snap.edges || []).filter(function(e) { return keep[e.source] && keep[e.target]; });
    var hubLinks = (Array.isArray(snap.hubLinks) ? snap.hubLinks : []).filter(function(hl) { return keep[hl.source] && keep[hl.target]; });
    var pill = byId("hnmEmbedCountPill");
    if (pill) pill.textContent = filtered.length + (filtered.length === 1 ? " node" : " nodes");
    mapCtrl.setData(visHubs, embedNodes, edges, hubLinks);
  }

  if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(document);
  var lySel = byId("hnmEmbedLayoutSelect");
  if (lySel) {
    lySel.addEventListener("change", function() {
      activeLayout = lySel.value || "radial";
      mapCtrl.setLayout(activeLayout);
    });
  }
  var bindEmbedRoleBtn = function(el, fn) {
    if (!el) return;
    var act = function(e) { e.preventDefault(); e.stopPropagation(); fn(); };
    el.addEventListener("click", act);
    el.addEventListener("keydown", function(e) {
      if (e.key === "Enter" || e.key === " ") act(e);
    });
  };
  var zIn = byId("hnmEmbedZoomIn"), zOut = byId("hnmEmbedZoomOut"), zFit = byId("hnmEmbedZoomFit");
  bindEmbedRoleBtn(zIn, function() { mapCtrl.stepZoomPct(5); });
  bindEmbedRoleBtn(zOut, function() { mapCtrl.stepZoomPct(-5); });
  bindEmbedRoleBtn(zFit, function() { mapCtrl.resetView(); });

  if (typeof window._rcNetworkMapperEmbedCleanup === "function") {
    try { window._rcNetworkMapperEmbedCleanup(); } catch (eCl) {}
  }

  var onResize = function() {
    if (!byId("hnmEmbedSvg")) {
      if (typeof window._rcNetworkMapperEmbedCleanup === "function") window._rcNetworkMapperEmbedCleanup();
      return;
    }
    mapCtrl.render();
  };
  window.addEventListener("resize", onResize);

  var renderedEmbedSig = window.hnmComputeTopologySignature(snap);
  var activeEmbedRev = String((snap && snap.rev) || "");
  var embedDomObserver = null;
  var embedTimer = setInterval(function() {
    if (!byId("hnmEmbedSvg")) {
      if (typeof window._rcNetworkMapperEmbedCleanup === "function") window._rcNetworkMapperEmbedCleanup();
      return;
    }
    if (document.hidden === true || !BOOT.accessToken) return;
    var stUrl = String(BOOT.apiBase) + "/api/status?knownRev=" + encodeURIComponent(activeEmbedRev) + "&access_token=" + encodeURIComponent(String(BOOT.accessToken));
    fetch(stUrl, { cache: "no-store", headers: { "Authorization": "Bearer " + String(BOOT.accessToken) } })
      .then(function(r) { return (r && r.ok) ? r.json() : null; })
      .then(function(st) {
        if (!st || !st.ok || st.unchanged === true) return null;
        return fetch(String(BOOT.apiBase) + "/api/bootstrap?access_token=" + encodeURIComponent(String(BOOT.accessToken)), { cache: "no-store", headers: { "Authorization": "Bearer " + String(BOOT.accessToken) } })
          .then(function(r2) { return (r2 && r2.ok) ? r2.json() : null; });
      })
      .then(function(res) {
        if (res && res.ok) {
          if (res.rev) activeEmbedRev = String(res.rev);
          var nextSig = window.hnmComputeTopologySignature(res);
          snap = res;
          if (res.thresholds) {
            window.hnmSetActiveThresholds(res.thresholds);
            window.hnmBindLegendHoverTooltips(document);
          }
          if (nextSig !== renderedEmbedSig) {
            renderedEmbedSig = nextSig;
            renderPills();
            refreshEmbedMap();
          } else {
            mapCtrl.updateHoverMetadata(res.nodes || []);
          }
        }
      })
      .catch(function() {});
  }, 30000);

  if (typeof MutationObserver !== "undefined" && document.body && !BOOT.isStandalone) {
    embedDomObserver = new MutationObserver(function() {
      if (!byId("hnmEmbedSvg") && typeof window._rcNetworkMapperEmbedCleanup === "function") {
        window._rcNetworkMapperEmbedCleanup();
      }
    });
    embedDomObserver.observe(document.body, { childList: true, subtree: true });
  }

  window._rcNetworkMapperEmbedCleanup = function() {
    clearInterval(embedTimer);
    window.removeEventListener("resize", onResize);
    if (embedDomObserver) { try { embedDomObserver.disconnect(); } catch (eObs) {} embedDomObserver = null; }
    if (mapCtrl && typeof mapCtrl.destroy === "function") mapCtrl.destroy();
  };

  if (snap.thresholds) window.hnmSetActiveThresholds(snap.thresholds);
  if (spec.highlight) mapCtrl.setHighlightQuery(String(spec.highlight));
  window.hnmBindLegendHoverTooltips(document);
  renderPills();
  refreshEmbedMap();
'''
}

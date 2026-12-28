library(
    name: "HubNetworkMapperConfigJS",
    namespace: "rcHubNetworkMapper",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Canonical UI2 PrimeVue Config Page Controller (Accordion Section Cards, Live RF Classification Preview, Excluded Device Picker, Auto Pool Sync, and OAuth Regenerate Modal) for Hub Network Mapper."
)

String getConfigPageBundleJs() {
    return getCachedStaticString("configPageBundleJs") {
        StringBuilder b = new StringBuilder(32768)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountNetworkMapperConfig_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getConfigPageControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getConfigPageControllerJs() {
    return '''
  if (typeof window._rcNetworkMapperCfgSpaCleanup === "function") {
    try { window._rcNetworkMapperCfgSpaCleanup(); } catch (eCfgClean) {}
  }

  BOOT = BOOT || {};
  var poolCatalog = Array.isArray(BOOT.poolCatalog) ? BOOT.poolCatalog : [];
  var roomsById = BOOT.roomsById || {};
  var isMutating = false;
  var preloadDone = false;
  var cfgLayoutTimer = null;

  function esc(s) { return escapeHtml(s); }

  function syncSettingIdsToHubitat(inputName, ids) {
    var cleanIds = [];
    var wantMap = {};
    (Array.isArray(ids) ? ids : []).forEach(function(rawId) {
      var s = String(rawId || "").trim();
      if (s && !wantMap[s]) {
        wantMap[s] = true;
        cleanIds.push(s);
      }
    });
    cleanIds.sort();
    var csvVal = cleanIds.join(",");

    document.querySelectorAll('input.rc-synced-cap-hidden[data-cap-input="' + inputName + '"]').forEach(function(oldHid) {
      if (oldHid.parentNode) oldHid.parentNode.removeChild(oldHid);
    });

    var sel = document.querySelector('select[name="settings[' + inputName + ']"], select[name="' + inputName + '"], select[id="settings[' + inputName + ']"]');
    if (sel && sel.options) {
      sel.disabled = false;
      sel.removeAttribute("disabled");
      var existingOpts = {};
      for (var oi = 0; oi < sel.options.length; oi++) {
        existingOpts[String(sel.options[oi].value || "").trim()] = true;
      }
      cleanIds.forEach(function(id) {
        if (!existingOpts[id]) {
          var opt = document.createElement("option");
          opt.value = id;
          opt.textContent = id;
          sel.appendChild(opt);
        }
      });
      for (var si = 0; si < sel.options.length; si++) {
        var o = sel.options[si];
        var ov = String(o.value || "").trim();
        if (!ov || ov === "null" || o.disabled) continue;
        var isSel = Boolean(wantMap[ov]);
        o.selected = isSel;
        if (isSel) o.setAttribute("selected", "selected");
        else o.removeAttribute("selected");
      }
      try { sel.dispatchEvent(new Event("input", { bubbles: true })); } catch (e0) {}
      try { sel.dispatchEvent(new Event("change", { bubbles: true })); } catch (e1) {}
      return;
    }

    var nativeHids = document.querySelectorAll('input[type="hidden"]:not(.rc-synced-cap-hidden)[name="settings[' + inputName + ']"]');
    if (nativeHids && nativeHids.length > 0) {
      nativeHids.forEach(function(hEl) {
        hEl.disabled = false;
        hEl.removeAttribute("disabled");
        hEl.value = csvVal;
        hEl.setAttribute("value", csvVal);
        try { hEl.dispatchEvent(new Event("input", { bubbles: true })); } catch (e3) {}
        try { hEl.dispatchEvent(new Event("change", { bubbles: true })); } catch (e4) {}
      });
      return;
    }

    var typeMarker = document.querySelector('input[name="' + inputName + '.type"]');
    var targetHost = (typeMarker && typeMarker.parentElement)
      ? typeMarker.parentElement
      : (document.getElementById("formApp") || document.querySelector('form[action*="/installedapp/"]') || document.querySelector("form"));
    if (targetHost) {
      var hid = document.createElement("input");
      hid.type = "hidden";
      hid.className = "rc-synced-cap-hidden";
      hid.setAttribute("data-cap-input", inputName);
      hid.id = "settings[" + inputName + "]";
      hid.name = "settings[" + inputName + "]";
      hid.value = csvVal;
      hid.setAttribute("value", csvVal);
      targetHost.appendChild(hid);
    }
  }

  var roomsLoadedPromise = null;
  function ensureAllHubRoomsLoaded() {
    if (roomsLoadedPromise) return roomsLoadedPromise;
    roomsLoadedPromise = fetch("/hub2/devicesList", { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : null; })
      .then(function(data) {
        if (data && Array.isArray(data.devices)) {
          data.devices.forEach(function(it) {
            var d = (it && it.data) ? it.data : it;
            if (d && d.id !== null && d.id !== undefined && d.roomName) {
              var k = String(d.id).trim();
              if (k && !roomsById[k]) roomsById[k] = String(d.roomName).trim();
            }
          });
        }
        return roomsById;
      })
      .catch(function() { return roomsById; });
    return roomsLoadedPromise;
  }

  function fetchCapDevices(cap) {
    return fetch("/device/listJson?capability=" + encodeURIComponent(cap), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) {
        if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) return [];
        var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
        if (ct.indexOf("text/html") !== -1 || (ct && ct.indexOf("json") === -1)) return [];
        return r.json();
      })
      .then(function(rows) {
        var list = [];
        if (Array.isArray(rows)) {
          rows.forEach(function(r) {
            var id = Array.isArray(r) ? String(r[0] || "").trim() : String((r && r.id) || "").trim();
            var nm = Array.isArray(r) ? String(r[1] || "").trim() : String((r && (r.label || r.displayName || r.name)) || "").trim();
            var rm = (!Array.isArray(r) && r && r.roomName) ? String(r.roomName).trim() : String(roomsById[id] || "");
            if (id) list.push({ id: id, name: nm || ("Device #" + id), room: rm });
          });
        }
        list.sort(function(a, b) { return natCmp(a.name, b.name); });
        return list;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Network Mapper] Device picker fetch failed:", err);
        return [];
      });
  }

  function autoSyncDevicePool() {
    if (preloadDone || typeof window.fetch !== "function") return;
    preloadDone = true;
    poolCatalog.forEach(function(cat) {
      fetchCapDevices(cat.cap).then(function(list) {
        syncSettingIdsToHubitat(cat.input, list.map(function(x) { return x.id; }));
      });
    });
  }

  function refreshExcludedSectionBadge() {
    var eCnt = Array.isArray(BOOT.excludedIds) ? BOOT.excludedIds.length : 0;
    var disEl = document.querySelector('input[type="checkbox"][name="settings[excludeDisabledDevices]"], input[type="checkbox"][name="excludeDisabledDevices"], input[type="checkbox"][id*="excludeDisabledDevices"]');
    var autoDis = disEl ? Boolean(disEl.checked) : (BOOT.excludeDisabledDevices !== false);
    var exBadge = document.querySelector('details[data-sec-key="excluded devices (optional)"] > summary .rc-cfg-acc-badge');
    if (exBadge) {
      exBadge.textContent = eCnt + " excluded \u00B7 " + (autoDis ? "Disabled auto-excluded" : "Disabled included");
    }
  }

  function mountExcludedDevicePicker() {
    var host = byId("rcExcludedDevicePicker");
    if (!host || host._hnmMounted) return;
    host._hnmMounted = true;

    var selectedSet = {};
    (Array.isArray(BOOT.excludedIds) ? BOOT.excludedIds : []).forEach(function(id) {
      if (id) selectedSet[String(id)] = true;
    });

    host.innerHTML = '<div class="rc-cfg-picker-box">' +
      '<div class="rc-cfg-picker-top">' +
        '<div class="hnm-search-wrap" style="max-width:260px;">' +
          '<i class="fa-regular fa-magnifying-glass hnm-search-ico"></i>' +
          '<input type="text" class="p-inputtext p-component hnm-search-input rc-picker-q" placeholder="Filter devices...">' +
        '</div>' +
        '<span class="rc-meta-pill rc-picker-cnt">Loading...</span>' +
      '</div>' +
      '<div class="rc-cfg-picker-list"><div class="text-sm text-500 p-2">Loading hub devices...</div></div>' +
    '</div>';

    var qInput = host.querySelector(".rc-picker-q");
    var cntBadge = host.querySelector(".rc-picker-cnt");
    var listBox = host.querySelector(".rc-cfg-picker-list");
    var allItems = [];

    function flushSelection() {
      var activeIds = Object.keys(selectedSet).filter(function(k) { return selectedSet[k]; });
      BOOT.excludedIds = activeIds;
      syncSettingIdsToHubitat("excludedHubDevices", activeIds);
      if (cntBadge) cntBadge.textContent = activeIds.length + " excluded";
      refreshExcludedSectionBadge();
    }

    function renderRows() {
      var q = String((qInput && qInput.value) || "").trim().toLowerCase();
      var shown = allItems.filter(function(it) {
        if (!q) return true;
        return (it.name + " " + (it.room || "")).toLowerCase().indexOf(q) >= 0;
      });
      if (allItems.length === 0) {
        listBox.innerHTML = '<div class="text-sm text-500 p-2">No devices found on this hub.</div>';
        return;
      }
      if (shown.length === 0) {
        listBox.innerHTML = '<div class="text-sm text-500 p-2">No devices match your filter.</div>';
        return;
      }
      listBox.innerHTML = "";
      shown.forEach(function(it) {
        var isOn = Boolean(selectedSet[it.id]);
        var row = mkEl("div", "rc-cfg-dev-row");
        var roomPill = it.room
          ? ('<span class="rc-meta-pill rc-meta-room"><i class="fa-regular fa-bed-front"></i><span>' + esc(it.room) + '</span></span>')
          : '<span class="rc-meta-pill rc-meta-room is-unassigned">Unassigned</span>';
        row.innerHTML = '<div class="flex align-items-center gap-2 min-w-0">' +
          '<div class="p-inputswitch p-component p-inputswitch-fixed-width' + (isOn ? " p-highlight" : "") + '" style="position:relative;">' +
            '<input type="checkbox" role="switch" class="p-inputswitch-input" aria-label="' + esc(it.name) + '" aria-checked="' + (isOn ? "true" : "false") + '"' + (isOn ? " checked" : "") + '>' +
            '<span class="p-inputswitch-slider"></span>' +
          '</div>' +
          '<span class="text-base text-900 ml-1" style="white-space:normal;word-break:break-word;">' + esc(it.name) + '</span>' +
        '</div>' + roomPill;

        var sw = row.querySelector(".p-inputswitch");
        var swCb = row.querySelector(".p-inputswitch-input");
        function applyState(nextOn) {
          var nowOn = Boolean(nextOn);
          selectedSet[it.id] = nowOn;
          if (sw) sw.classList.toggle("p-highlight", nowOn);
          if (swCb) { swCb.checked = nowOn; swCb.setAttribute("aria-checked", nowOn ? "true" : "false"); }
          flushSelection();
        }
        if (swCb) {
          swCb.addEventListener("click", function(e) { e.stopPropagation(); });
          swCb.addEventListener("change", function(e) { e.stopPropagation(); applyState(Boolean(swCb.checked)); });
        }
        row.addEventListener("click", function(e) {
          if (e.target === swCb) return;
          e.preventDefault();
          applyState(!selectedSet[it.id]);
        });
        listBox.appendChild(row);
      });
    }

    if (qInput) {
      qInput.addEventListener("input", renderRows);
      qInput.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });
    }
    flushSelection();
    Promise.all([ensureAllHubRoomsLoaded(), fetchCapDevices("capability.*")]).then(function(resArr) {
      var items = resArr[1] || [];
      items.forEach(function(it) { if (!it.room && roomsById[it.id]) it.room = String(roomsById[it.id]).trim(); });
      allItems = items;
      flushSelection();
      renderRows();
    });
  }
''' + "\n" + '''
  function applyConfigLayout() {
    if (isMutating) return;
    isMutating = true;
    try {
      var SECTION_TITLES = {
        "rf health and stale boundaries": true,
        "topology map and refresh": true,
        "passive background collector": true,
        "multi-hub federation (optional)": true,
        "excluded devices (optional)": true,
        "security & oauth token": true,
        "logging": true
      };
      var isFooter = function(node) {
        if (!node) return false;
        return node.id === "Done" || node.id === "removeApp" || Boolean(node.querySelector && node.querySelector('#Done, #removeApp, button[name*="_action"], input[name*="_action"]'));
      };

      var headings = [];
      document.querySelectorAll("h2, h3, h4, h5, legend, .section-title, .mdl-card__title-text, .collapse-title").forEach(function(h) {
        if (h.closest(".rc-header-card, .capability")) return;
        var txt = String(h.textContent || "").replace(/\\s+/g, " ").trim().toLowerCase();
        if (SECTION_TITLES[txt] && headings.indexOf(h) === -1) headings.push(h);
      });

      function getInitialBadge(secKey) {
        if (secKey === "rf health and stale boundaries") {
          return "Weak LQI < " + (BOOT.weakLqiThreshold || 120) + " \u00B7 Crit < " + (BOOT.criticalLqiThreshold || 70) + " \u00B7 Stale > " + (BOOT.staleHours || 24) + "h";
        }
        if (secKey === "topology map and refresh") {
          var ly = String(BOOT.defaultMapLayout || "radial");
          var lyLbl = ly === "tree" ? "Tree" : (ly === "rooms" ? "Rooms" : "Radial");
          var rm = String(BOOT.uiRefreshMode || "auto");
          var rmLbl = rm === "manual" ? "Refresh: Manual" : "Refresh: Auto";
          var repLbl = (BOOT.showRepairRecommendations === false) ? "Re-pair hints: Off" : "Re-pair hints: On";
          return "Layout: " + lyLbl + " \u00B7 " + rmLbl + " \u00B7 " + repLbl;
        }
        if (secKey === "passive background collector") {
          var cOn = (BOOT.enableBackgroundCollector !== false);
          var cM = Number(BOOT.backgroundCollectorInterval || 5);
          var evOn = (BOOT.enableEventRouteHarvest !== false);
          var lrCnt = Number(BOOT.learnedRoutesCount || 0);
          if (!cOn) return "Off (On-Demand Only) \u00B7 " + lrCnt + (lrCnt === 1 ? " route cached" : " routes cached");
          return "Active \u00B7 Every " + cM + "m" + (evOn ? " + Events" : "") + " \u00B7 " + lrCnt + (lrCnt === 1 ? " route learned" : " routes learned");
        }
        if (secKey === "multi-hub federation (optional)") {
          var pCnt = Number(BOOT.peerHubCount || 0);
          return pCnt > 0 ? (pCnt + (pCnt === 1 ? " peer hub linked" : " peer hubs linked")) : "Single Hub (Local)";
        }
        if (secKey === "excluded devices (optional)") {
          var cnt = Array.isArray(BOOT.excludedIds) ? BOOT.excludedIds.length : 0;
          return cnt + " excluded \u00B7 " + (BOOT.excludeDisabledDevices !== false ? "Disabled auto-excluded" : "Disabled included");
        }
        if (secKey === "security & oauth token") {
          return BOOT.accessToken ? "OAuth Active" : "OAuth Off";
        }
        if (secKey === "logging") {
          return BOOT.enableDebug ? "Info + Debug" : (BOOT.enableInfo !== false ? "Info On" : "Warnings/Errors Only");
        }
        return "";
      }

      headings.forEach(function(h) {
        if (h.closest(".rc-config-section-card")) return;
        var rawTitle = String(h.textContent || "").replace(/\\s+/g, " ").trim();
        var secKey = rawTitle.toLowerCase();
        var cur = h.parentElement;
        var topEl = h;
        while (cur && cur !== document.body && cur.tagName !== "FORM" && cur.tagName !== "MAIN") {
          if (cur.querySelector(".rc-header-card") || isFooter(cur)) break;
          var cnt = headings.filter(function(x) { return cur.contains(x); }).length;
          if (cnt > 1) break;
          topEl = cur;
          cur = cur.parentElement;
        }
        if (topEl && topEl.parentElement) {
          var det = mkEl("details", "rc-config-section-card p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion");
          det.setAttribute("data-sec-key", secKey);
          if (secKey === "rf health and stale boundaries") det.open = true;

          var sumEl = document.createElement("summary");
          var bTxt = getInitialBadge(secKey);
          sumEl.innerHTML = '<div class="hubitat-summary-left flex align-items-center"><span>' + esc(rawTitle) + '</span></div>' +
            '<div class="hubitat-summary-right">' + (bTxt ? ('<span class="rc-meta-pill rc-cfg-acc-badge">' + esc(bTxt) + '</span>') : '') + '<span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span></div>';

          var bodyWrap = mkEl("div", "rc-accordion-body rc-cfg-accordion-body");
          det.appendChild(sumEl);
          det.appendChild(bodyWrap);
          topEl.parentElement.insertBefore(det, topEl);

          h.classList.add("rc-cfg-native-heading-hidden");
          var nx = topEl;
          while (nx) {
            var after = nx.nextElementSibling;
            if (nx !== topEl) {
              if (nx.classList && nx.classList.contains("rc-config-section-card")) break;
              var hitsOther = headings.some(function(sh) { return sh !== h && (nx === sh || nx.contains(sh)); });
              if (hitsOther || isFooter(nx)) break;
            }
            bodyWrap.appendChild(nx);
            nx = after;
          }
        }
      });

      if (window.initHubitatPrimeSwitches) window.initHubitatPrimeSwitches(document);
      document.querySelectorAll('.rc-config-section-card input[type="number"], .rc-config-section-card input[type="text"]:not(.rc-picker-q)').forEach(function(inp) {
        if (inp.closest(".capability")) return;
        inp.classList.add("p-inputtext", "p-component", "border-round-3xl");
      });
      var selectDefaultByName = {
        defaultMapLayout: String(BOOT.defaultMapLayout || "radial"),
        uiRefreshMode: String(BOOT.uiRefreshMode || "auto"),
        backgroundCollectorInterval: String(BOOT.backgroundCollectorInterval || 5),
        learnedRouteRetentionDays: String(BOOT.learnedRouteRetentionDays || 7)
      };
      document.querySelectorAll('.rc-config-section-card select:not([multiple])').forEach(function(sel) {
        if (sel.closest(".capability")) return;
        Array.prototype.slice.call(sel.options || []).forEach(function(opt) {
          var ov = String(opt.value || "").trim();
          var ot = String(opt.textContent || "").trim().toLowerCase();
          if (ov === "" || ov === "null" || ot === "no selection" || ot === "click to set") {
            sel.removeChild(opt);
          }
        });
        if ((!sel.value || String(sel.value).trim() === "") && sel.options && sel.options.length > 0) {
          var nmRaw = String(sel.getAttribute("name") || sel.id || "");
          var wantedVal = "";
          Object.keys(selectDefaultByName).forEach(function(k) {
            if (nmRaw.indexOf(k) >= 0) wantedVal = selectDefaultByName[k];
          });
          var matchedIdx = 0;
          for (var oi = 0; oi < sel.options.length; oi++) {
            if (wantedVal && String(sel.options[oi].value) === wantedVal) { matchedIdx = oi; break; }
          }
          sel.selectedIndex = matchedIdx;
          sel.value = sel.options[matchedIdx].value;
        }
        if (!sel.classList.contains("rc-pv-select")) sel.classList.add("rc-pv-select");
      });
      if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(document);

      var renderRfPreview = function() {
        var readNum = function(nm, defV) {
          var el = document.querySelector('input[name="settings[' + nm + ']"], input[name="' + nm + '"], input[id*="' + nm + '"]');
          var v = (el && el.value !== "") ? Number(el.value) : Number(defV);
          return isNaN(v) ? Number(defV) : Math.round(v);
        };
        var wLqi = Math.max(20, Math.min(240, readNum("weakLqiThreshold", BOOT.weakLqiThreshold || 120)));
        var cLqi = Math.max(5, Math.min(wLqi - 5, readNum("criticalLqiThreshold", BOOT.criticalLqiThreshold || 70)));
        var wRssi = Math.max(-110, Math.min(-45, readNum("weakRssiThreshold", BOOT.weakRssiThreshold || -82)));
        var asym = Math.max(1, Math.min(6, readNum("asymmetricCostDelta", BOOT.asymmetricCostDelta || 3)));
        var stale = Math.max(1, Math.min(720, readNum("staleHours", BOOT.staleHours || 24)));

        var b = document.querySelector('details[data-sec-key="rf health and stale boundaries"] > summary .rc-cfg-acc-badge');
        if (b) b.textContent = "Weak LQI < " + wLqi + " \u00B7 Crit < " + cLqi + " \u00B7 RSSI <= " + wRssi + " dBm \u00B7 Stale > " + stale + "h";

        var box = byId("rcRfBoundariesPreview");
        if (box) {
          box.innerHTML = '<div class="rc-tpl-preview">' +
            '<div class="rc-tpl-preview-hdr">Active RF &amp; Node Classification Bands</div>' +
            '<div class="flex flex-column gap-2 text-sm">' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2"><span class="hnm-status-pill st-healthy"><i class="fa-regular fa-circle-check"></i><span>Healthy</span></span><span class="font-semibold">LQI &ge; ' + wLqi + ' &middot; RSSI &gt; ' + wRssi + ' dBm &middot; Active &le; ' + stale + 'h</span></div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2"><span class="hnm-status-pill st-weak"><i class="fa-regular fa-tower-broadcast"></i><span>Weak RF / Asymmetric</span></span><span class="font-semibold">LQI ' + cLqi + '&ndash;' + (wLqi - 1) + ', RSSI &le; ' + wRssi + ' dBm, or |inCost - outCost| &ge; ' + asym + '</span></div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2"><span class="hnm-status-pill st-critical"><i class="fa-regular fa-tower-broadcast"></i><span>Critical RF</span></span><span class="font-semibold">LQI &lt; ' + cLqi + ' or RSSI &le; ' + (wRssi - 10) + ' dBm</span></div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2"><span class="hnm-status-pill st-offline"><i class="fa-regular fa-triangle-exclamation"></i><span>Silent / Offline</span></span><span class="font-semibold">&gt; ' + stale + 'h silent or driver offline</span></div>' +
            '</div>' +
          '</div>';
        }
      };

      ["weakLqiThreshold", "criticalLqiThreshold", "weakRssiThreshold", "asymmetricCostDelta", "staleHours"].forEach(function(nm) {
        document.querySelectorAll('input[name="settings[' + nm + ']"], input[name="' + nm + '"], input[id*="' + nm + '"]').forEach(function(el) {
          if (el._hnmBound) return;
          el._hnmBound = true;
          el.addEventListener("input", renderRfPreview);
          el.addEventListener("change", renderRfPreview);
        });
      });
      renderRfPreview();

      var syncMapRefreshBadge = function() {
        var lyEl = document.querySelector('select[name="settings[defaultMapLayout]"], select[name="defaultMapLayout"], select[id*="defaultMapLayout"]');
        var rmEl = document.querySelector('select[name="settings[uiRefreshMode]"], select[name="uiRefreshMode"], select[id*="uiRefreshMode"]');
        var repEl = document.querySelector('input[type="checkbox"][name="settings[showRepairRecommendations]"], input[type="checkbox"][name="showRepairRecommendations"], input[type="checkbox"][id*="showRepairRecommendations"]');
        var ly = lyEl ? String(lyEl.value || "radial") : String(BOOT.defaultMapLayout || "radial");
        var rm = rmEl ? String(rmEl.value || "auto") : String(BOOT.uiRefreshMode || "auto");
        var repOn = repEl ? Boolean(repEl.checked) : (BOOT.showRepairRecommendations !== false);
        var lyLbl = ly === "tree" ? "Tree" : (ly === "rooms" ? "Rooms" : "Radial");
        var bMap = document.querySelector('details[data-sec-key="topology map and refresh"] > summary .rc-cfg-acc-badge');
        if (bMap) bMap.textContent = "Layout: " + lyLbl + " \u00B7 Refresh: " + (rm === "manual" ? "Manual" : "Auto") + " \u00B7 Re-pair hints: " + (repOn ? "On" : "Off");
      };
      ["defaultMapLayout", "uiRefreshMode", "showRepairRecommendations"].forEach(function(nm) {
        document.querySelectorAll('[name="settings[' + nm + ']"], [name="' + nm + '"], [id*="' + nm + '"]').forEach(function(el) {
          if (el._hnmMapBadgeBound) return;
          el._hnmMapBadgeBound = true;
          el.addEventListener("change", syncMapRefreshBadge);
          el.addEventListener("click", function() { setTimeout(syncMapRefreshBadge, 15); });
        });
      });
''' + "\n" + '''
      var renderCollectorStatusCard = function() {
        var enEl = document.querySelector('input[type="checkbox"][name="settings[enableBackgroundCollector]"], input[type="checkbox"][name="enableBackgroundCollector"], input[type="checkbox"][id*="enableBackgroundCollector"]');
        var ivEl = document.querySelector('select[name="settings[backgroundCollectorInterval]"], select[name="backgroundCollectorInterval"], select[id*="backgroundCollectorInterval"]');
        var evEl = document.querySelector('input[type="checkbox"][name="settings[enableEventRouteHarvest]"], input[type="checkbox"][name="enableEventRouteHarvest"], input[type="checkbox"][id*="enableEventRouteHarvest"]');
        var btEl = document.querySelector('input[type="checkbox"][name="settings[collectorWarmupOnBoot]"], input[type="checkbox"][name="collectorWarmupOnBoot"], input[type="checkbox"][id*="collectorWarmupOnBoot"]');
        var rtEl = document.querySelector('select[name="settings[learnedRouteRetentionDays]"], select[name="learnedRouteRetentionDays"], select[id*="learnedRouteRetentionDays"]');

        var isOn = enEl ? Boolean(enEl.checked) : (BOOT.enableBackgroundCollector !== false);
        var ivM = ivEl ? Number(ivEl.value || 5) : Number(BOOT.backgroundCollectorInterval || 5);
        var evOn = evEl ? Boolean(evEl.checked) : (BOOT.enableEventRouteHarvest !== false);
        var btOn = btEl ? Boolean(btEl.checked) : (BOOT.collectorWarmupOnBoot !== false);
        var retD = rtEl ? Number(rtEl.value || 7) : Number(BOOT.learnedRouteRetentionDays || 7);
        var lrCnt = Number(BOOT.learnedRoutesCount || 0);

        [ivEl, evEl, btEl].forEach(function(subCtrl) {
          if (!subCtrl) return;
          var fieldBox = subCtrl.closest(".mdl-cell, .form-group, .field");
          if (fieldBox) fieldBox.style.opacity = isOn ? "1" : "0.52";
        });

        var bCol = document.querySelector('details[data-sec-key="passive background collector"] > summary .rc-cfg-acc-badge');
        if (bCol) {
          bCol.textContent = !isOn
            ? ("Off (On-Demand Only) \u00B7 " + lrCnt + (lrCnt === 1 ? " route cached" : " routes cached"))
            : ("Active \u00B7 Every " + ivM + "m" + (evOn ? " + Events" : "") + " \u00B7 " + lrCnt + (lrCnt === 1 ? " route learned" : " routes learned"));
        }

        var cBox = byId("rcCollectorStatusPreview");
        if (cBox) {
          var stPill = isOn
            ? '<span class="hnm-status-pill st-healthy"><i class="fa-regular fa-circle-check"></i><span>Collector Active</span></span>'
            : '<span class="rc-meta-pill"><i class="fa-regular fa-circle-info"></i><span>Paused (On-Demand Only)</span></span>';
          var modeDetail = isOn
            ? ("Every " + ivM + "m periodic loopback refresh" + (evOn ? " &middot; Event-driven route harvest (&ge;25s cooldown)" : "") + (btOn ? " &middot; Reboot warm-up on" : ""))
            : "Snapshot refreshes automatically whenever you open Hub Network Mapper or /fullscreen";
          cBox.innerHTML = '<div class="rc-tpl-preview">' +
            '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
              '<div class="flex align-items-center gap-2 flex-wrap"><span class="rc-tpl-preview-hdr">Passive Collector Status</span>' + stPill + '</div>' +
              '<span role="button" tabindex="0" id="cfgClearLearnedRoutesBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn cursor-pointer"' + (lrCnt === 0 ? ' style="opacity:0.55;"' : '') + ' title="Clear cached multi-hop Zigbee parent routes so fresh routes are re-learned"><span class="p-button-icon p-button-icon-left fa-regular fa-trash-can"></span><span class="p-button-label">Clear Learned Routes (' + lrCnt + ')</span></span>' +
            '</div>' +
            '<div class="text-sm text-600 line-height-3">' + modeDetail + ' &middot; Route retention: <strong>' + retD + (retD === 1 ? ' day' : ' days') + '</strong> &middot; Last snapshot: <strong>' + esc(BOOT.lastRefreshRel || "Just now") + '</strong>.</div>' +
          '</div>';

          var clrBtn = byId("cfgClearLearnedRoutesBtn");
          if (clrBtn && !clrBtn._hnmClrBound) {
            clrBtn._hnmClrBound = true;
            var triggerClearRoutes = function(ev) {
              ev.preventDefault();
              ev.stopPropagation();
              if (!BOOT.accessToken || !BOOT.editorKey) return;
              clrBtn.innerHTML = '<span class="p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin"></span><span class="p-button-label">Clearing...</span>';
              fetch(String(BOOT.apiBase || ("/apps/api/" + BOOT.appId)) + "/api/collector/clear-routes?access_token=" + encodeURIComponent(String(BOOT.accessToken)), {
                method: "POST",
                credentials: "same-origin",
                headers: {
                  "Content-Type": "application/json; charset=UTF-8",
                  "Authorization": "Bearer " + String(BOOT.accessToken),
                  "X-Editor-Key": String(BOOT.editorKey)
                },
                body: JSON.stringify({ editor_key: String(BOOT.editorKey) })
              }).then(function(r) { return (r && r.ok) ? r.json() : null; })
                .then(function(res) {
                  if (res && res.ok) {
                    BOOT.learnedRoutesCount = 0;
                    renderCollectorStatusCard();
                  }
                })
                .catch(function() { renderCollectorStatusCard(); });
            };
            clrBtn.addEventListener("click", triggerClearRoutes);
            clrBtn.addEventListener("keydown", function(ev) {
              if (ev.key === "Enter" || ev.key === " ") triggerClearRoutes(ev);
            });
          }
        }
      };
      ["enableBackgroundCollector", "backgroundCollectorInterval", "enableEventRouteHarvest", "collectorWarmupOnBoot", "learnedRouteRetentionDays"].forEach(function(nm) {
        document.querySelectorAll('[name="settings[' + nm + ']"], [name="' + nm + '"], [id*="' + nm + '"]').forEach(function(el) {
          if (el._hnmColBound) return;
          el._hnmColBound = true;
          el.addEventListener("change", renderCollectorStatusCard);
          el.addEventListener("click", function() { setTimeout(renderCollectorStatusCard, 15); });
        });
      });
      renderCollectorStatusCard();

      var selfFedIn = byId("cfgSelfFederationUrlIn");
      if (selfFedIn) {
        var origin = (window.location && window.location.origin) ? window.location.origin : "";
        selfFedIn.value = BOOT.accessToken
          ? (origin + String(BOOT.apiBase || ("/apps/api/" + BOOT.appId)) + "/api/bootstrap?access_token=" + encodeURIComponent(String(BOOT.accessToken)))
          : "Enable OAuth in Apps Code first to generate Peer Federation URL";
      }
      var copySelfBtn = byId("cfgCopySelfFedUrlBtn");
      if (copySelfBtn && selfFedIn && !copySelfBtn._hnmBound) {
        copySelfBtn._hnmBound = true;
        var triggerCopySelfFedUrl = function(ev) {
          ev.preventDefault();
          ev.stopPropagation();
          if (!BOOT.accessToken) return;
          selfFedIn.select();
          if (navigator.clipboard && window.isSecureContext) navigator.clipboard.writeText(selfFedIn.value);
          else { try { document.execCommand("copy"); } catch (eCp) {} }
          var orig = copySelfBtn.getAttribute("data-orig-html") || copySelfBtn.innerHTML;
          copySelfBtn.setAttribute("data-orig-html", orig);
          copySelfBtn.innerHTML = '<span class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span class="p-button-label">Copied!</span>';
          setTimeout(function() { copySelfBtn.innerHTML = orig; }, 1500);
        };
        copySelfBtn.addEventListener("click", triggerCopySelfFedUrl);
        copySelfBtn.addEventListener("keydown", function(ev) {
          if (ev.key === "Enter" || ev.key === " ") triggerCopySelfFedUrl(ev);
        });
      }

      var peerTa = document.querySelector('textarea[name="settings[peerHubUrls]"], textarea[name="peerHubUrls"], textarea[id*="peerHubUrls"]');
      if (peerTa && !peerTa._hnmPeerBound) {
        peerTa._hnmPeerBound = true;
        peerTa.placeholder = "http://192.168.x.x/apps/api/123/api/bootstrap?access_token=...";
        var syncPeerBadge = function() {
          var lines = String(peerTa.value || "").split(/[\\s,;]+/).map(function(s) { return s.trim(); }).filter(function(s) { return s.toLowerCase().indexOf("http://") === 0 || s.toLowerCase().indexOf("https://") === 0; });
          var bPeer = document.querySelector('details[data-sec-key="multi-hub federation (optional)"] > summary .rc-cfg-acc-badge');
          if (bPeer) bPeer.textContent = lines.length > 0 ? (lines.length + (lines.length === 1 ? " peer hub linked" : " peer hubs linked")) : "Single Hub (Local)";
        };
        peerTa.addEventListener("input", syncPeerBadge);
        peerTa.addEventListener("change", syncPeerBadge);
      }

      mountExcludedDevicePicker();
      document.querySelectorAll('[name="settings[excludeDisabledDevices]"], [name="excludeDisabledDevices"], [id*="excludeDisabledDevices"]').forEach(function(ctrl) {
        if (ctrl._hnmExclBound) return;
        ctrl._hnmExclBound = true;
        ctrl.addEventListener("change", refreshExcludedSectionBadge);
        ctrl.addEventListener("click", function() { setTimeout(refreshExcludedSectionBadge, 10); });
      });

      var nativeRegen = null;
      document.querySelectorAll('.rc-config-section-card button, .rc-config-section-card input[type="button"], .rc-config-section-card input[type="submit"]').forEach(function(b) {
        if (b.id === "proxyRegenerateOAuthBtn" || b.closest(".capability")) return;
        var t = ((b.getAttribute("name") || "") + " " + (b.value || "") + " " + (b.textContent || "")).toLowerCase();
        if (t.indexOf("regeneratetokenbtn") !== -1 || t.indexOf("regenerate oauth token") !== -1) {
          nativeRegen = b;
          var cell = b.closest(".mdl-cell");
          if (cell && !cell.querySelector("#proxyRegenerateOAuthBtn")) {
            cell.classList.add("native-config-hidden");
            cell.style.setProperty("display", "none", "important");
          } else {
            b.classList.add("native-config-hidden");
            b.style.setProperty("display", "none", "important");
          }
        }
      });
      window._rcCfgNativeRegenBtn = nativeRegen;

      document.querySelectorAll('#btnNext, #Done, button[name*="_action_next"], input[name*="_action_next"]').forEach(function(doneBtn) {
        var lblSpan = doneBtn.querySelector ? doneBtn.querySelector(".p-button-label") : null;
        if (lblSpan && String(lblSpan.textContent || "").trim() === "Next") lblSpan.textContent = "Done";
        else if (!lblSpan && doneBtn.tagName === "BUTTON" && String(doneBtn.textContent || "").trim() === "Next") doneBtn.textContent = "Done";
        else if (doneBtn.tagName === "INPUT" && String(doneBtn.value || "").trim() === "Next") doneBtn.value = "Done";
      });

      var flushBeforeSave = function() {
        if (Array.isArray(BOOT.excludedIds)) syncSettingIdsToHubitat("excludedHubDevices", BOOT.excludedIds);
        document.querySelectorAll(".p-inputswitch").forEach(function(sw) {
          if (sw._pvSyncState) sw._pvSyncState();
        });
      };
      var cfgFormEl = byId("formApp") || document.querySelector("form");
      if (cfgFormEl && !cfgFormEl._hnmFlushBound) {
        cfgFormEl._hnmFlushBound = true;
        cfgFormEl.addEventListener("submit", flushBeforeSave, true);
      }
      document.querySelectorAll('#btnNext, #Done, button[name*="_action"], input[name*="_action"]').forEach(function(actBtn) {
        if (actBtn.closest && actBtn.closest(".rc-config-section-card")) return;
        if (!actBtn._hnmFlushBound) {
          actBtn._hnmFlushBound = true;
          actBtn.addEventListener("click", flushBeforeSave, true);
        }
      });

      var regenProxy = byId("proxyRegenerateOAuthBtn");
      if (regenProxy && !regenProxy._rcBound) {
        regenProxy._rcBound = true;
        regenProxy.addEventListener("click", function(ev) {
          ev.preventDefault();
          ev.stopPropagation();
          var targetNative = window._rcCfgNativeRegenBtn || nativeRegen;
          if (!targetNative) return;
          var m = byId("rcCfgRegenModal");
          if (!m) {
            m = mkEl("div", "p-dialog-mask p-component-overlay p-component-overlay-enter rc-modal-overlay");
            m.id = "rcCfgRegenModal";
            m.innerHTML = '<div class="p-dialog p-component p-confirm-dialog hubitat-confirm-dialog" role="alertdialog" aria-labelledby="rcCfgRegenTitle" aria-modal="true" style="display:flex;flex-direction:column;pointer-events:auto;"><div class="p-dialog-header"><span id="rcCfgRegenTitle" class="p-dialog-title">Regenerate OAuth Token</span><div class="p-dialog-header-icons"><button id="rcCfgRegenClose" class="p-dialog-header-icon p-dialog-header-close p-link" aria-label="Close" type="button"><i class="fa-regular fa-xmark"></i></button></div></div><div class="p-dialog-content"><span class="fa-regular fa-triangle-exclamation p-confirm-dialog-icon"></span><span class="p-confirm-dialog-message">This immediately rotates the OAuth access token and write editor key for Hub Network Mapper. Continue?</span></div><div class="p-dialog-footer"><button id="rcCfgRegenNo" class="p-button p-component p-confirm-dialog-reject p-button-primary" type="button"><span class="p-button-label">Cancel</span></button><button id="rcCfgRegenYes" class="p-button p-component p-confirm-dialog-accept p-button-text" type="button"><span class="p-button-label">Regenerate</span></button></div></div>';
            document.body.appendChild(m);
            var cls = function() { m.classList.remove("rc-modal-open"); m.style.display = "none"; };
            m.addEventListener("click", function(e2) { if (e2.target === m) cls(); });
            if (window._rcCfgRegenKeyHandler) document.removeEventListener("keydown", window._rcCfgRegenKeyHandler);
            window._rcCfgRegenKeyHandler = function(e2) {
              if ((e2.key === "Escape" || e2.key === "Esc") && m.classList.contains("rc-modal-open")) { e2.preventDefault(); cls(); }
            };
            document.addEventListener("keydown", window._rcCfgRegenKeyHandler);
            byId("rcCfgRegenClose").addEventListener("click", function(e2) { e2.preventDefault(); cls(); });
            byId("rcCfgRegenNo").addEventListener("click", function(e2) { e2.preventDefault(); cls(); });
            byId("rcCfgRegenYes").addEventListener("click", function(e2) { e2.preventDefault(); cls(); targetNative.click(); });
          }
          m.style.display = "flex";
          m.classList.add("rc-modal-open");
        });
      }
    } finally {
      isMutating = false;
    }
  }

  function ensureConfigHostBackButton() {
    var bar = byId("divAppUISettings");
    var appIdStr = String((BOOT && BOOT.appId) || "").trim();
    if (!bar || !appIdStr || byId("rcBackToParentWrap")) return;
    var pUrl = "/installedapp/configure/" + encodeURIComponent(appIdStr) + "/mainPage";
    var w = mkEl("div", "p-2");
    w.id = "rcBackToParentWrap";
    var a = mkEl("a", "no-underline");
    a.id = "rcBackToParentLink";
    a.href = pUrl;
    a.title = "Back to Hub Network Mapper";
    a.setAttribute("aria-label", "Back to Hub Network Mapper");
    a.addEventListener("click", function(ev) {
      if (ev && (ev.ctrlKey || ev.metaKey || ev.shiftKey || ev.altKey || (ev.button != null && ev.button !== 0))) return;
      if (ev) { ev.preventDefault(); ev.stopPropagation(); }
      if (typeof window._rcNetworkMapperCfgSpaCleanup === "function") window._rcNetworkMapperCfgSpaCleanup();
      if (window.location.pathname && window.location.pathname.indexOf("/mainPage/configPage") >= 0 && window.history && window.history.length > 1) {
        window.history.back();
      } else {
        window.location.assign(pUrl);
      }
    });
    var ic = mkEl("i", "fa-regular fa-arrow-left text-2xl");
    a.appendChild(ic);
    w.appendChild(a);
    var tEl = byId("divAppUIAppTitle");
    if (tEl && tEl.parentElement === bar) bar.insertBefore(w, tEl.nextSibling);
    else bar.insertBefore(w, bar.firstChild);
  }

  function initCfg() {
    var staleBack = byId("rcBackToParentWrap");
    if (staleBack && staleBack.parentNode) staleBack.parentNode.removeChild(staleBack);
    ensureConfigHostBackButton();
    var cfgObs = new MutationObserver(function() {
      if (!document.querySelector(".rc-header-card")) {
        if (typeof window._rcNetworkMapperCfgSpaCleanup === "function") window._rcNetworkMapperCfgSpaCleanup();
      }
    });
    if (document.body) cfgObs.observe(document.body, { childList: true, subtree: true });

    window._rcNetworkMapperCfgSpaCleanup = function() {
      try { cfgObs.disconnect(); } catch (e0) {}
      var bk = byId("rcBackToParentWrap");
      if (bk && bk.parentNode) bk.parentNode.removeChild(bk);
      if (cfgLayoutTimer) { clearTimeout(cfgLayoutTimer); cfgLayoutTimer = null; }
      if (window._rcCfgRegenKeyHandler) {
        document.removeEventListener("keydown", window._rcCfgRegenKeyHandler);
        window._rcCfgRegenKeyHandler = null;
      }
      var oldM = byId("rcCfgRegenModal");
      if (oldM && oldM.parentNode) oldM.parentNode.removeChild(oldM);
      if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();
      document.querySelectorAll(".p-dropdown-panel").forEach(function(p) {
        if (p._pvOwnerSelect && !document.body.contains(p._pvOwnerSelect) && p.parentNode) p.parentNode.removeChild(p);
      });
    };

    applyConfigLayout();
    autoSyncDevicePool();
    cfgLayoutTimer = setTimeout(function() { ensureConfigHostBackButton(); applyConfigLayout(); }, 180);
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", initCfg, { once: true });
  else initCfg();
'''
}

[← Back to Overview](../README.md) · [Main Dashboard & Routing Table](main-page.md) · [Fullscreen Maps & Dashboard Embeds](fullscreen-embeds.md) · **Configuration & Federation**

---

# Configuration & Multi-Hub Federation — Hub Network Mapper

Open **Configure** via the **Configure** button on the first KPI card or the top-right gear icon (`#topGearConfigBtn`) to customize RF health boundaries, default map layout and refresh mode, passive background route harvesting, Multi-Hub Federation, device exclusions, OAuth security, and logging.

![Hub Network Mapper — Configuration & RF Health Boundaries](images/configuration.png)

---

## Navigation & Live Summary Badges

- **UI2 Blue Back Arrow (`← Back to Hub Network Mapper`)**: Located in the Hubitat app header next to the page title, returning you to the [Main Dashboard](main-page.md) in one click. Click **Done** at the bottom of the page whenever you want to save configuration changes.
- **Collapsible Summary-Pill Accordions**: All 7 configuration sections display live `.rc-meta-pill` summary badges so you can audit thresholds, collector cadence, federated hubs, exclusions, OAuth status, and log settings at a glance.

---

## 1. RF Health and Stale Boundaries

Defines how radio links and device activity are classified across the Topology Map, KPI cards, and Routing Table, complete with an interactive **RF Band Preview**:

- **Weak LQI Threshold (`20..240`, default `120`)**: Links reporting `LQI` below this value are flagged **Weak RF** (amber).
- **Critical LQI Threshold (`5..220`, default `70`)**: Links below this `LQI` (must be lower than Weak LQI) are flagged **Critical RF** (dashed red).
- **Weak RSSI Threshold (`-110..-45 dBm`, default `-82 dBm`)**: Flags Z-Wave or RSSI-reporting links with weak received signal strength.
- **Asymmetric Neighbor Cost Delta (`1..6`, default `3`)**: Flags Zigbee neighbor links where `|inCost - outCost|` meets or exceeds this delta, surfacing one-way interference or transmit-power asymmetry.
- **Silent / Stale Activity Threshold (`1..720` hours, default `24`)**: Flags devices with no recorded Hubitat activity within the configured window (devices reporting `healthStatus: offline` are flagged immediately).

---

## 2. Topology Map and Refresh

- **Default Topology Map Layout**: Choose **Radial Rings** (default star fan-out), **Hierarchical Tree**, or **Room Clusters** for initial dashboard loads and Compact `/fullscreen` / `/svg` embeds.
- **Topology Map Refresh Mode**:
  - **Auto (Default)**: Automatically re-renders the SVG map only when routing topology changes while updating hover and Node Inspector telemetry silently in place.
  - **Manual**: Keeps the canvas completely static during troubleshooting and blinks the toolbar **Refresh** button whenever a topology change is waiting to be applied.
- **Auto-Hide Disabled Radios (`Enabled` by default)**: Hides disabled radios that have `0` paired devices from the protocol pill bar.
- **Include Virtual & Group Devices (`Enabled` by default)**: Includes Virtual and Hubitat Group devices under the **LAN / Virtual** layer.
- **Show Re-Pair & Repeater Upgrade Recommendations (`Enabled` by default)**: Displays upward **`↑`** upgrade badges and repeater recommendations when a weak endpoint has a high-LQI repeater available nearby.

---

## 3. Passive Background Collector

Keeps an always-warm topology snapshot in RAM and passively learns multi-hop Zigbee `Route Table Entry` links 24/7 with **`0` extra Zigbee/Z-Wave radio packets** and **`0 KB` File Manager writes**:

- **Enable Passive Background Collector (`Enabled` by default)**: Master toggle for background loopback collection (`< 0.01%` CPU).
- **Periodic Background Collection Interval**: `Every 1 minute`, `2 minutes`, **`5 minutes` (Recommended Default)**, `10 minutes`, `15 minutes`, or `30 minutes`.
- **Event-Driven Passive Route Harvesting (`Enabled` by default)**: Reads Hubitat's local in-memory route table ~2 seconds after unmapped Zigbee device activity (`>= 25s` cooldown, zero radio traffic) so brief sleeping-sensor check-ins capture their active parent repeater automatically.
- **Reboot Warm-Up (`Enabled` by default)**: Warms the topology cache 25 seconds after Hubitat `systemStart`.
- **Passively Learned Multi-Hop Route Retention Window**: Retains learned Zigbee parent routes in bounded `state` (`max 200` routes) for `1`, `3`, **`7` (Default)**, `14`, or `30` days, with a 1-click **Clear Learned Routes** button in the live collector status panel.

---

## 4. Multi-Hub Federation (Optional)

Combine up to **8 peer Hubitat hubs** with your primary hub into one unified topology canvas and routing table:

1. Install **Hub Network Mapper** (with OAuth enabled) on each Hubitat hub.
2. Open **Configure -> Multi-Hub Federation (Optional)** on each secondary hub and click **Copy** next to **This Hub's Peer Federation URL**.
3. Paste each secondary hub's URL (one per line) into **Remote Peer Hub Federation URLs** on your primary hub and click **Done**.
4. Federated hubs cluster together at the center of **Radial Rings** and **Room Clusters** with inter-hub LAN / Hub Mesh links, unlock the **`All Hubs | <Hub>`** toolbar filter pills and sortable **Hub** table column, and validate all peer hosts against loopback, link-local, multicast, and cloud-metadata SSRF protections.

---

## 5. Excluded Devices (Optional)

- **Automatically Exclude Disabled Hubitat Devices (`Enabled` by default)**: Skips devices disabled in Hubitat's native Devices table.
- **Searchable Excluded Device Picker**: Filter by device name or room and toggle individual devices to hide test or virtual utility devices from your map and routing counts.

---

## 6. Security & OAuth Token

- **Regenerate OAuth Token**: Immediately rotates both the OAuth `access_token` and internal write `editor_key` used by standalone `/map`, `/fullscreen`, `/svg`, and Multi-Hub Federation URLs (remember to update any dashboard tiles or peer-hub federation links using the old token).

---

## 7. Logging

- **Enable Info Logging (`Enabled` by default)**: Logs lifecycle, configuration, and manual route-reset events (`[Hub Network Mapper #<appId>]`).
- **Enable Debug Logging (`Disabled` by default)**: Enables detailed diagnostic trace logs (always formatting devices as `'Device Name' (#ID)` and redacting tokens/keys automatically) and **automatically turns off after 30 minutes**.

---

[← Back to Overview](../README.md) · [Main Dashboard & Routing Table](main-page.md) · [Fullscreen Maps & Dashboard Embeds](fullscreen-embeds.md) · **Configuration & Federation**

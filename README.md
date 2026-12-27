# Hub Network Mapper for Hubitat Elevation

**Hub Network Mapper** (`rcHubNetworkMapper`) lets you visualize, audit, and troubleshoot your **Hubitat Elevation** mesh and network topology across **Zigbee**, **Z-Wave**, **Matter / Thread**, **LAN / Virtual devices**, and **federated Multi-Hub setups**—100% locally with zero active radio probing and zero battery sensor drain. Explore collision-free **Radial Rings**, **Hierarchical Tree**, and **Room Clusters** maps, trace multi-hop parent chains and LQI/RSSI link health, and embed live interactive or vector topology maps into any dashboard.

![Hub Network Mapper — Interactive Topology Map & Routing Table](docs/images/main-page-radial.png)

---

## Documentation & Page Guides

| Guide | What It Covers |
| :--- | :--- |
| **[Main Dashboard & Routing Table](docs/main-page.md)** | Top action bar (`?` Quick Guide, File Manager shortcut, Configure gear), 3 clickable KPI filter cards, interactive SVG Topology Map (`Radial Rings`, `Hierarchical Tree`, `Room Clusters`, pan/zoom, drag-to-pin, hover RF guide), sortable & in-header filterable Routing DataTable, and live Node Inspector modal. |
| **[Fullscreen Maps & Dashboard Embed URLs](docs/fullscreen-embeds.md)** | Standalone interactive `/map` and parameterized `/fullscreen` & pure vector `/svg` OAuth endpoints, Compact vs. Full-Parameter URLs, table-filter synchronization (`hub`, `protocol`, `layout`, `status`, `role`, `route`, `signal`, `activity`, `room`, `highlight`, `theme`), and dashboard integration tips. |
| **[Configuration & Multi-Hub Federation](docs/configuration.md)** | UI2 back-arrow navigation and 7 collapsible accordions with live summary pills: RF Health & Stale Boundaries, Topology Map & Refresh (`Auto` vs `Manual`), Passive Background Collector (`1m–30m` + event route harvest), Multi-Hub Federation (up to 8 peer hubs), Excluded Devices, OAuth token rotation, and 30-minute auto-off debug logging. |

---

## Key Features

1. **100% Read-Only, Zero Extra Radio Traffic & Passive Route Discovery**
   Active ZDO or Z-Wave mesh crawlers flood radio channels and wake sleepy battery sensors. Hub Network Mapper reads Hubitat's internal diagnostic tables asynchronously (`asynchttpGet` loopback with memoized snapshots and `O(1)` revision polling) while a **Passive Background Collector** harvests transient multi-hop Zigbee `Route Table Entry` paths 24/7 (`< 0.01%` CPU, `0` extra radio packets).
2. **Three Collision-Free Interactive Topology Layouts**
   Switch live between **Radial Rings** (central hub cluster with contiguous room sectors and dedicated parent-repeater star fan-out), **Hierarchical Tree** (top-down routing tiers from Coordinator Hub to Repeaters to Endpoints), and **Room Clusters** (central Hub + unassigned orbit surrounded by per-room circles ordered by cross-room routing affinity, placing strongest signals closest to the hub)—all backed by an automatic 2D non-overlapping label solver and drag-to-pin node positions.
3. **Instant Weak-RF, Asymmetric Link & Re-Pair Upgrade Detection**
   Nodes and links share unified health colors (**Strong `>= 180`**, **Good / Normal**, **Weak / Asymmetric**, **Critical / Offline**), highlighting one-way neighbor cost mismatches (`|inCost - outCost|`), silent/offline devices, multi-hop `Parent Chain` traces, and optional **Re-pair & Repeater Upgrade** suggestions when a nearby repeater offers a much stronger path.
4. **Unified Multi-Hub Federation (Up to 8 Peer Hubs)**
   Paste OAuth **Peer Federation URLs** from secondary Hubitat hubs to view all hubs clustered together with inter-hub LAN / Hub Mesh backbone links, `All Hubs | <Hub>` toolbar filter pills, a sortable **Hub** column in the Routing Table, and direct remote device links.
5. **Drop-In Interactive & Pure Vector SVG Dashboard Maps**
   Copy ready-made Compact or Full-Parameter **`/fullscreen`** and **`/svg`** OAuth URLs that mirror your active protocol, layout, room, LQI expression (`<120`, `180-255`), and theme filters for Hubitat Dashboards, SharpTools, HD+, or wall tablets.

---

## Mapped Protocols, Layouts & RF Health Tiers

- **Supported Layers**: **Zigbee** (`Coordinator`, `Mains Repeaters`, `Sleepy End Devices`, `Neighbors`, `Child Table`, and passively learned `Route Table` hops), **Z-Wave** (`Direct` & multi-hop `0x01 -> ...` repeater chains, `RSSI dBm`, link speed, and route changes), **Matter / Thread**, **LAN / Virtual**, and **Hub Mesh Peers** (disabled radios with `0` devices auto-hide cleanly by default).
- **RF Signal & Activity Health Classification**:
  - **Strong (`LQI >= 180` / strong RSSI)**: Solid green node ring and link line.
  - **Good / Normal (`LQI 120–179` default)**: Solid indigo node ring and link line.
  - **Weak / Asymmetric (`LQI 70–119`, `RSSI < -82 dBm`, or `|inCost - outCost| >= 3` default)**: Amber node ring/link flagging marginal range or one-way interference.
  - **Critical / Offline (`LQI < 70`, driver `healthStatus: offline`, or silent `> 24h` default)**: Dashed red link and alert badge so dropped sensors stand out immediately.
  - **Re-Pair Upgrade Badge (`↑`)**: Optional indicator when an end device is clinging to a weak distant hop despite a high-LQI repeater operating in the same room.

![Hub Network Mapper — Sortable & Filterable PrimeVue Routing Table](docs/images/main-page-table.png)

---

## How It Works

### 1. Non-Blocking Loopback Diagnostics & Passive Background Collector
- **Asynchronous Loopback Cache (`LOOPBACK_TTL_CACHE`)**: Queries Hubitat's local diagnostic endpoints (`127.0.0.1:8080`, `ignoreSSLIssues: true`) asynchronously via `asynchttpGet` with a bounded TTL cache (plus automatic same-origin browser hydration fallback when Hub Login Security is active) so page loads never block hub worker threads.
- **Event-Driven + Periodic Route Harvesting**: Because Hubitat's active Zigbee `Route Table Entry` window only holds recent transient routes, the background collector combines a lightweight periodic check (`5 minutes` default) with a debounced (`>= 25s` cooldown) passive read ~2 seconds after unmapped Zigbee device activity—retaining learned multi-hop parent associations in bounded `state.learnedRoutes` (`max 200` entries, `7-day` default retention) without transmitting a single radio frame.

### 2. Memoized Topology Engine, Smart Diff Refresh & 2D Label Solver
- **Snapshot Memoization & `O(1)` Status Polling (`SNAPSHOT_MEMO_CACHE`)**: Computed topology graphs are memoized by a composite revision token (`rev`). Open browser tabs poll `/api/status?knownRev=...` in `O(1)` time (`unchanged: true`) and only fetch `/api/bootstrap` when a route, RF tier, or device state actually changes.
- **Smart `Auto` vs. `Manual` Topology Refresh**: In `Auto` mode, hover/inspector telemetry updates silently in place while the SVG canvas only re-layouts when structural links change; in `Manual` mode, the toolbar **Refresh** button stays disabled until a pending topology change causes it to blink.

### 3. Security, Multi-Hub SSRF Protection & Hub Login Security Compatibility
- **Privilege Separation & Constant-Time OAuth**: Enforces constant-time token comparison (`isConstantTimeTokenValid`) on all OAuth viewer routes (`/map`, `/fullscreen`, `/svg`, `/api/bootstrap`, `/api/status`, `/api/asset`) and requires a separate `editor_key` (`403`) on state-mutating POST endpoints (`/api/refresh`, `/api/collector/clear-routes`, `/api/snapshot/ingest`).
- **Hardened Peer Federation & Referrer Hygiene**: Validates remote peer hub hosts against loopback, link-local, multicast, and cloud-metadata SSRF protections (`max 8` peer hubs, `400` nodes/hub, `512 KB` ingest cap), strips credentials from all logs via `sanitizeLogMessage` (with 30-minute debug auto-off), and serves `<meta name="referrer" content="same-origin">` and origin-relative URLs across HTTP and HTTPS/TLS.

---

## Hub Footprint, Memory & Storage

| Resource | Footprint & Bounds |
| :--- | :--- |
| **Code & HPM Bundle Size** | `1` App + `4` `#include` Libraries — **`468 KB`** Groovy source (`8,582` lines; **`~103 KB`** compressed HPM library `.zip`) |
| **File Manager Disk Storage** | **`0 KB`** (reads and writes zero files in Hubitat File Manager) |
| **App `state` & Steady-State RAM** | **`~6–30 KB`** bounded app `state` (OAuth/editor keys + passively learned Zigbee route map capped at `200` entries); static UI cache capped at `32` entries, loopback TTL cache at `48`, and snapshot memo cache at `8`. *Platform compile note:* HPM install/update expands committed JVM memory (`freeOSMemory`) by `~15–25 MB` during `groovyc` compilation |
| **Background CPU & Radio Traffic** | **`< 0.01%` hub CPU** via `5-minute` non-blocking passive loopback collector + `>= 25s` debounced event route harvest (**`0` extra Zigbee/Z-Wave/Matter radio packets**; browser polling pauses automatically when hidden) |

---

## Installation

### Via Hubitat Package Manager (Recommended)
1. Open **Hubitat Package Manager (HPM)** on your hub.
2. Search for **Hub Network Mapper** (via **Search by Keywords** or **Browse by Tags**), or select **Install** -> **From a URL** and paste:
   ```text
   https://raw.githubusercontent.com/rcconsult-hubitat/Hub_Network_Mapper/main/packageManifest.json
   ```
3. Follow the prompts. HPM installs `Hub_Network_Mapper_Libraries.zip` (`4` libraries) and `Hub_Network_Mapper.groovy` with **OAuth** enabled automatically.
4. Go to **Apps** -> **Add User App** -> **Hub Network Mapper** (installs immediately on first open and discovers all hub devices automatically), then explore **[Main Dashboard](docs/main-page.md)**, **[Fullscreen & SVG Embeds](docs/fullscreen-embeds.md)**, and **[Configuration](docs/configuration.md)**.

### Manual Installation
1. In Hubitat **Developer Tools -> Bundles**, import `Hub_Network_Mapper_Libraries.zip` (or paste `HubNetworkMapperScanner.groovy`, `HubNetworkMapperUI.groovy`, `HubNetworkMapperGraphJS.groovy`, and `HubNetworkMapperConfigJS.groovy` under **Developer Tools -> Libraries Code**).
2. In **Developer Tools -> Apps Code**, click **New App**, paste `Hub_Network_Mapper.groovy`, click **Save**, then click **OAuth** -> **Enable OAuth in App** -> **Update**.
3. Go to **Apps** -> **Add User App** -> **Hub Network Mapper**.
4. *(Optional Multi-Hub)* Repeat steps 1–3 on secondary hubs and paste their **Peer Federation URL** under **Configure -> Multi-Hub Federation**.

---

## Configuration Reference

See **[Configuration & Multi-Hub Federation](docs/configuration.md)** for full details on each collapsible section and live preview badge:

| Section | Setting | Default | Description |
| :--- | :--- | :--- | :--- |
| **1. RF Health and Stale Boundaries** | `Weak / Critical LQI, Weak RSSI, Asymmetric Cost & Stale Hours` | `120` / `70` LQI · `-82 dBm` · `Δ3` · `24h` | Sets LQI (`0–255`), RSSI (`dBm`), neighbor `|inCost - outCost|`, and silent-activity hour thresholds with a live RF band preview. |
| **2. Topology Map and Refresh** | `Default Layout, Refresh Mode & Layer Toggles` | `Radial Rings` · `Auto` | Chooses default layout (`Radial Rings`, `Hierarchical Tree`, `Room Clusters`), `Auto` vs. `Manual` refresh, auto-hide disabled empty radios, Virtual/Group inclusion, and Re-pair upgrade badges. |
| **3. Passive Background Collector** | `Periodic Collector, Event Harvest, Boot Warm-Up & Retention` | `Enabled` · `5m` · `7 days` | Passively harvests transient multi-hop Zigbee routes in memory (`1–30m` periodic + debounced event harvest + `systemStart` warm-up, `1–30d` retention, `0` radio packets). |
| **4. Multi-Hub Federation (Optional)** | `This Hub's URL & Remote Peer Hub Federation URLs` | None | Exposes a 1-click copyable OAuth Federation URL for this hub and links up to `8` remote peer hubs into one unified topology map and routing table. |
| **5. Excluded Devices (Optional)** | `Auto-Exclude Disabled & Excluded Hub Devices` | `Disabled auto-excluded` | Automatically hides disabled Hubitat devices and provides a searchable UI2 picker to exclude specific devices by name or room. |
| **6. Security & OAuth Token** | `Regenerate OAuth Token` | — | Revokes and rotates fresh OAuth `access_token` and `editor_key` credentials across all dashboard and federation URLs. |
| **7. Logging** | `Enable Info / Debug Logging` | `Info: On` · `Debug: Off` | Controls informational logs and verbose diagnostic traces (with device `Name (#ID)` formatting, credential redaction, and 30-minute debug auto-shutoff). |

---

## Troubleshooting, Upgrades & Data Preservation

- **In-Place HPM Upgrades**: Updating via Hubitat Package Manager preserves all RF health thresholds, passively learned multi-hop route tables, peer-hub federation links, and OAuth dashboard URLs automatically. See [CHANGELOG.md](CHANGELOG.md) for release history.
- **Uninstallation & Zero File Footprint**: Hub Network Mapper stores **`0` files** in Hubitat File Manager; removing the app unschedules the background collector, unsubscribes passive route events, clears all `@Field static` caches (`STATIC_ASSET_CACHE`, `LOOPBACK_TTL_CACHE`, `SNAPSHOT_MEMO_CACHE`), and clears `state` cleanly.
- **Sleepy Zigbee End Devices & Hub Login Security / TLS**: Sleepy Zigbee battery sensors not currently in the hub's 16-slot child table or active route window appear with direct/last-known routing on first install and automatically snap onto their active parent repeater as the passive collector observes normal check-ins. When **Hub Login Security** is enabled, in-app views hydrate seamlessly via same-origin browser session fallback, while standalone `/map`, `/fullscreen`, and `/svg` embeds authenticate directly via OAuth `access_token` over both `http://` and `https://`.

---

## Repository Policy

This repository is a read-only release mirror maintained from the author's local workspace for **Hubitat Package Manager (HPM)** distribution. External Pull Requests and GitHub Issues are disabled.

## License

Released under the [MIT License](LICENSE).

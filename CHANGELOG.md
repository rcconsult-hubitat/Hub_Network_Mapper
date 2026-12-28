# Changelog — Hub Network Mapper

All notable user-facing changes to **Hub Network Mapper** (`rcHubNetworkMapper`) are documented in this file.

## [1.0.1] - 2026-12-28

### Changed
- Expanded **Configure** dropdown widths so full Zigbee/Z-Wave RF threshold option descriptions display cleanly without clipping, widened **Device** and **Signal (LQI / RSSI)** table filter inputs for multi-range expressions (`<120, 200-255`) at `1280px` laptop widths, and updated the 3-column KPI grid (`lg:col-4`).

### Fixed
- Added `Enter` / `Space` keyboard activation on interactive pill buttons, live RF threshold refresh on standalone `/fullscreen` embeds, and Matter/Thread browser-hydration endpoints when Hub Login Security blocks loopback calls.

## [1.0.0] - 2026-12-27

### Added
- **Interactive Multi-Protocol UI2 Topology Map**:
  - Supports **Zigbee**, **Z-Wave**, **Matter / Thread**, **LAN / Virtual**, and **Hub Mesh Peers** in one unified view, automatically hiding disabled radios with zero devices by default.
  - Switch live between **Radial Rings** (straight-line star hierarchy with central hub clustering, contiguous room sectors, generic cross-room parent/child adjacency, and dedicated parent-child star fan-out), **Hierarchical Tree**, and **Room Clusters** (central Hubitat hub cluster + orphans circle surrounded by per-room circles ordered by cross-room parent/child adjacency with strongest signal closest to Hub), plus pan, `±5%` zoom (`50–200%`), search highlighting, drag-to-pin node positioning, and automatic 2D non-overlapping label placement.
- **Multi-Hub Federation**:
  - Link up to 8 peer Hubitat hubs via OAuth **Peer Federation URLs** in **Configure → Multi-Hub Federation (Optional)** with non-blocking `asynchttpGet` polling, clustered central hubs & inter-hub LAN/Hub-Mesh backbone links, `All Hubs | <Hub>` toolbar filter pills, dedicated sortable & filterable **Hub** column in the Routing Table, owning-hub metadata in hover popups and Node Inspector, `?hub=` filter support in `/fullscreen` & `/svg`, and direct remote device edit links.
- **100% Read-Only, Zero-Radio-Traffic Diagnostics, Re-Pair Advisor & Smart Refresh**:
  - Uses non-blocking `asynchttpGet` loopback reads with a bounded TTL cache (plus seamless same-origin browser hydration fallback when Hub Login Security is active) so opening the map never floods the Zigbee/Z-Wave mesh or wakes sleeping battery sensors.
  - Detects **Weak RF** (`LQI` / `RSSI dBm`), **Critical RF**, **Asymmetric Neighbor Cost** (`inCost` vs `outCost`), and **Silent / Offline** devices, using matching colors across nodes and links, outer rings + centered child counts on active parent nodes, pill-shaped hover outlines, full multi-hop `Parent Chain` traces, and configurable **Re-pair & Repeater Upgrade Recommendations** (`showRepairRecommendations` toggle in **Configure**).
  - **Topology-Diff `Auto` vs `Manual` Refresh**: `Auto` refreshes the graph only on actual topology updates while updating hover/modal popups silently in place; `Manual` shows a disabled **Refresh** button that blinks only when a topology update is pending.
- **Sortable & In-Header Filterable PrimeVue Routing DataTable**:
  - Alphabetical Nordic-aware sorting (`A–Z, æ, ø, å`) by default, single-line non-wrapping status/chain/device pill rows, numeric LQI range/comparison filtering (`<120`, `180-255`), repeater hop filtering (`via <Repeater>`), room pills, and live Node Inspector modal.
- **Dashboard & Fullscreen Map Embeds**:
  - Standalone OAuth-protected `/map`, parameterized `/fullscreen`, and pure server-rendered vector `/svg` topology map endpoints reflecting all active table and map filters (`hub`, `protocol`, `layout`, `q`, `status`, `role`, `route`, `signal`, `activity`, `room`, `highlight`) with `theme=auto|light|dark` and TLS / origin-relative URL support.
- **Performance & Security Hardening**:
  - Passive background loopback collector (`1m` / `5m` default / `15m` / `Off`) + `systemStart` warm-up, memoized topology evaluation (`SNAPSHOT_MEMO_CACHE`), O(1) `/api/status?knownRev=` lightweight revision polling, `requestAnimationFrame` pan/drag batching, strict peer-hub SSRF validation, payload size caps, `/api/refresh` rate-limiting, and `Cache-Control: no-store` JSON headers.

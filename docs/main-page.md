[← Back to Overview](../README.md) · **Main Dashboard & Routing Table** · [Fullscreen Maps & Dashboard Embeds](fullscreen-embeds.md) · [Configuration & Federation](configuration.md)

---

# Main Dashboard & Routing Table — Hub Network Mapper

The **Hub Network Mapper** main page gives you a real-time, 100% read-only visual topology map and filterable routing table across all **Zigbee**, **Z-Wave**, **Matter / Thread**, **LAN / Virtual**, and **federated Peer Hub** devices—without sending extra radio probes or waking battery-powered sensors.

![Hub Network Mapper — Radial Rings Topology Map](images/main-page-radial.png)

---

## Top Bar & Clickable 3-Column KPI Cards

- **Top Action Bar (`.rc-hub-topbar`)**:
  - **`?` (`Overview & Quick Guide`)**: Opens an inline summary of the three topology layouts, RF signal bands, `Auto` vs. `Manual` topology-diff refresh, and dashboard map embeds.
  - **File Manager (`fa-folder-tree`)**: Opens Hubitat File Manager in a new tab.
  - **Configure Gear (`#topGearConfigBtn`)**: Opens [Configuration & Multi-Hub Federation](configuration.md).
- **3 Clickable KPI Filter Cards**:
  1. **Mapped nodes**: Displays total discovered nodes, active routers/repeaters, rooms, and healthy count (plus a 1-click **Configure** shortcut). Clicking the card resets quick filters to show all mapped nodes.
  2. **Weak & asymmetric RF**: Highlights links below your configured **Weak LQI** (`< 120`), **Critical LQI** (`< 70`), **Weak RSSI** (`< -82 dBm`), or **Asymmetric Neighbor Cost** (`|inCost - outCost| >= 3`) thresholds, plus optional re-pair upgrade count. Click to filter the table and highlight weak/asymmetric links.
  3. **Silent / offline**: Surfaces devices reporting `healthStatus: offline` or exceeding your **Silent / Stale Activity** window (`> 24h` default). Click to isolate silent or offline devices immediately.
- **Live Radio & Collector Status Strip**: Shows active Zigbee channel, transmit power, and PAN state, Z-Wave node state (when enabled), active LQI/stale thresholds, and background collector cadence (`Refresh: Auto · Collector: 5m + events`).

---

## Interactive Network Topology Map (`3` Layouts)

Expand **Network Topology Map** to explore your hub's live routing structure interactively:

- **Protocol & Hub Filter Pills**: Filter instantaneously by **All Layers**, **Zigbee**, **Z-Wave**, **Matter / Thread**, **LAN / Virtual**, or **Hub Mesh** (and switch between **All Hubs** or individual hubs when Multi-Hub Federation is configured).
- **Search & Layout Selector**:
  - **Radial Rings (Default)**: Places your Hubitat hub(s) at the center with straight spokes to repeaters, contiguous room grouping, cross-room parent/child adjacency around the 360° ring, and dedicated star fan-out sectors for active parent repeaters.
  - **Hierarchical Tree**: Organizes devices top-down from Coordinator Hub(s) -> Tier-1 Repeaters -> Multi-Hop Repeaters -> Endpoints.
  - **Room Clusters**: Places the Hub(s) and unassigned devices in a central circle surrounded by per-room circles ordered by cross-room routing affinity, positioning each room's strongest-signal devices closest to the hub.
- **Pan, `±5%` Zoom Bar, Drag-to-Pin & Collision-Free Labels**:
  - Drag the canvas background to pan, scroll or use the bottom-right pill zoom bar (`50%–200%` in `±5%` steps, editable `%` input, upward preset menu, and **Fit** reset), or drag any node to adjust its position during interactive inspection (click **Fit** to reset layout positions).
  - Automatic 2D bounding-box label de-collision places leader lines cleanly so device names never overlap.
- **Matching Health Legend & Rich Hover RF Guide**:
  - Nodes and links share unified colors: **Strong (`>= 180`)**, **Good (Normal)**, **Weak / Asym**, **Critical / Offline** (dashed red), plus an upward **`↑` Re-pair upgrade** badge when a stronger in-room repeater is available.
  - Active parent repeaters display a dual outer ring and centered child count; hovering any node highlights its entire multi-hop **Parent Chain** (`Hub → Repeater 1 → Repeater 2 → Device`) and displays live LQI, `inCost / outCost`, RSSI, hop count, and last activity.

![Hub Network Mapper — Room Clusters Layout](images/main-page-rooms.png)

---

## Network Devices & Routing DataTable & Node Inspector

Below the canvas, **Network Devices & Routing Table** presents every mapped node in a sortable Hubitat UI2 PrimeVue DataTable:

![Hub Network Mapper — Sortable & Filterable PrimeVue Routing Table](images/main-page-table.png)

- **Default Nordic Alphabetical Sorting (`A–Z, æ, ø, å`)**: Sorted alphabetically by **Device** by default; click any column header (**Device**, **Hub** [when federated], **Status**, **Protocol & Role**, **Parent Chain**, **Signal (LQI / RSSI)**, **Traffic & Last Seen**, **Room**) to sort ascending or descending.
- **In-Header Column Filters & Numeric Signal Expressions**:
  - Filter by **Device** search, **Status** (`All`, `Weak / Crit / Asym`, `Critical RF`, `Weak RF`, `Asymmetric Cost`, `Silent / Offline`, `Re-Pair Upgrade`, `Healthy`), **Protocol & Role** (`Zigbee Router`, `Zigbee End Device`, `Z-Wave`, `Matter`, `Hub Mesh`, `LAN / Virtual`), **Parent Chain** (`Direct to Hub`, `Multi-Hop`, or `via <Specific Repeater>`), **Signal (LQI / RSSI)** expressions (`<120`, `<=70`, `180-255`, `<120, 200-255`), **Traffic & Last Seen** (`<= 1h`, `<= 6h`, `<= 24h`, `> 24h`, `Offline`), and **Room** (including `Unassigned`).
  - Click **Reset** in the accordion header at any time to clear all active filters and restore default alphabetical sorting.
- **Live Node Inspector Modal**: Click any node on the map or any row in the Routing Table to open its **Node Inspector**—showing full multi-hop routing path cards, radio address/DNI (`16-bit hex` / Z-Wave node hex), neighbor `inCost`/`outCost`, the repeater's routed child count (filter individual children in the Routing Table via `via <Repeater>`), re-pair advisor details, and a direct link to open the device's native Hubitat Device page.

---

[← Back to Overview](../README.md) · **Main Dashboard & Routing Table** · [Fullscreen Maps & Dashboard Embeds](fullscreen-embeds.md) · [Configuration & Federation](configuration.md)

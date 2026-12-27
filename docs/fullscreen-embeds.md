[← Back to Overview](../README.md) · [Main Dashboard & Routing Table](main-page.md) · **Fullscreen Maps & Dashboard Embeds** · [Configuration & Federation](configuration.md)

---

# Fullscreen Maps & Dashboard Embed URLs — Hub Network Mapper

**Hub Network Mapper** provides cookie-free OAuth endpoints for both interactive pan/zoom fullscreen views (`/map` and `/fullscreen`) and zero-JavaScript vector SVG topology maps (`/svg`)—making it easy to monitor mesh health on Hubitat Dashboards, SharpTools, HD+, Home Assistant, or wall-mounted tablets.

---

## Copying Synchronized Embed URLs

Expand **Fullscreen and SVG Image URLs** at the bottom of the [Main Dashboard](main-page.md) (or click **Fullscreen** in the map toolbar):

- **Automatic Filter Synchronization**: Every time you switch protocol pills (`Zigbee`, `Z-Wave`, `Matter`, `LAN`), change layout (`Radial Rings`, `Hierarchical Tree`, `Room Clusters`), pick a federated hub, or apply Routing Table column filters (such as `status=weak_any`, `signal=<120`, or `room=Kitchen`), the **Full Parameters** URLs update live to lock in that exact view.
- **4 Ready-to-Copy OAuth Links**:
  1. **SVG URL (Full Parameters)** — Vector `/svg` URL encoding your currently active protocol, layout, hub, table filters, and theme.
  2. **Compact SVG URL (`App ID #<id>`)** — Short `/svg` URL that automatically follows your saved default layout and thresholds in [Configuration](configuration.md).
  3. **Fullscreen URL (Full Parameters)** — Interactive pan/zoom `/fullscreen` page locked to your active filters and layout.
  4. **Fullscreen Compact URL (`App ID #<id>`)** — Short `/map` interactive workspace URL with full toolbar controls.

---

## Endpoint Reference

1. **Interactive Parameterized Fullscreen Map (`/fullscreen`)**:
   ```text
   http://hubitat.local/apps/api/<appId>/fullscreen?protocol=zigbee&layout=radial&theme=auto&access_token=<YOUR_TOKEN>
   ```
2. **Live Vector SVG Map (`/svg`)**:
   - By default, renders inside a lightweight responsive HTML wrapper with `<meta name="referrer" content="same-origin">` and automatic background refresh (pausing when hidden), or pass `&raw=1` (or `format=svg`) to serve raw `image/svg+xml; charset=utf-8` directly inside `<img>` / Dashboard Image tiles:
   ```text
   http://hubitat.local/apps/api/<appId>/svg?protocol=zigbee&layout=rooms&theme=dark&refresh=60&access_token=<YOUR_TOKEN>
   ```
3. **Standalone Interactive Map Workspace (`/map`)**:
   ```text
   http://hubitat.local/apps/api/<appId>/map?access_token=<YOUR_TOKEN>
   ```

---

## Supported Query Parameters (`/fullscreen` & `/svg`)

| Parameter | Allowed Values | Default | Description |
| :--- | :--- | :--- | :--- |
| `access_token` | `<YOUR_TOKEN>` | *(Required)* | App OAuth token (also accepted via `Authorization: Bearer <YOUR_TOKEN>`). Works across HTTP, HTTPS/TLS, and Hub Login Security ON or OFF. |
| `layout` | `radial`, `tree`, `rooms` | Saved default (`radial`) | Selects **Radial Rings**, **Hierarchical Tree**, or **Room Clusters** layout. |
| `protocol` | `all`, `zigbee`, `zwave`, `matter`, `lan`, `hubmesh` | `all` | Filters the topology map to a specific radio or network layer. |
| `hub` | `all` or `<hubId>` | `all` | Filters to a single local or federated peer hub when Multi-Hub Federation is active. |
| `status` | `all`, `healthy`, `weak_any`, `weak`, `critical`, `asymmetric`, `offline`, `repair` | `all` | Filters visible nodes to specific RF health, offline, or re-pair upgrade states. |
| `role` | `all`, `zb_router`, `zb_end`, `zwave`, `matter`, `lan`, `hubmesh` | `all` | Filters by mesh routing role (for example, `zb_router` to inspect your Zigbee repeater backbone only). |
| `route` | `all`, `direct`, `multihop`, `via_<repeaterId>` | `all` | Isolates 1-hop direct links, multi-hop routed devices, or children routing through a specific repeater. |
| `signal` | Numeric LQI expression (`<120`, `<=70`, `>=180`, `120-179`) | *(None)* | Filters nodes matching an LQI comparison or range expression. |
| `room` | Exact room name or `Unassigned` (`__unassigned__`) | *(All rooms)* | Restricts the map to devices in a single Hubitat Room (plus upstream routing parents). |
| `activity` | `all`, `le_1`, `le_6`, `le_24`, `gt_24`, `offline` | `all` | Filters by last device activity window (`<= 1h`, `<= 6h`, `<= 24h`, `> 24h`, or `offline`). |
| `q` / `highlight` | Search string (up to `80` chars) | *(None)* | Filters (`q`, `/fullscreen` & `/svg`) or visually spotlights (`highlight`, interactive `/fullscreen` & `/map`) matching device or room names. |
| `title` | `true`, `false` *(or `1`, `0`)* | `true` | Shows or hides the compact summary header bar on embedded maps. |
| `theme` | `auto`, `light`, `dark` | `auto` | Color theme (`auto` follows Hubitat UI2 / system dark-mode preference; pass `dark` or `light` explicitly on `/svg` image tiles). |
| `refresh` | `0`, or `15`–`3600` (seconds) | `60` | **`/svg` HTML wrapper only**: Background SVG auto-refresh interval in seconds (`0` disables auto-refresh). |
| `raw` | `1`, `true` *(or `format=svg`)* | Off (HTML wrapper) | **`/svg` only**: Returns raw `Content-Type: image/svg+xml; charset=utf-8` without the HTML wrapper for `<img>` tags. |

---

[← Back to Overview](../README.md) · [Main Dashboard & Routing Table](main-page.md) · **Fullscreen Maps & Dashboard Embeds** · [Configuration & Federation](configuration.md)

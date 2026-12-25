# Create: Telecom — blocks, block entities and items

Current design reference for code and art. Stack: Minecraft 1.21.1, NeoForge
21.1.268, Create 6.0.10.

## Levels and generations

- **Tower level** and **server level** are numeric and have no hard-coded cap of
  three. They increase with upgrade items.
- **Network generation** is a separate scale: 2G, 3G, 4G, 5G, 6G. A transceiver
  serves every generation up to its installed module; a phone uses the best
  generation shared with the tower.
- Antenna, amplifier, generation modules and server upgrades are items, not blocks.

## Blocks — 9 total

| # | Block id | Name | Purpose | Block entity |
|---|---|---|---|---|
| 1 | `provider_terminal` | Provider Terminal | Create a provider, manage owner/staff, tariffs, cash desk, SIM sales and statistics | yes, kinetic |
| 2 | `provider_server` | Provider Server | 3×3×32 multiblock server: capacity, load, overload, failure and manual restart | yes, kinetic |
| 3 | `signal_transceiver` | Signal Transceiver | Tower head with bottom shaft: level, generation, antenna/amplifier and coverage | yes, kinetic |
| 4 | `data_cable` | Data Cable | Data wire: server ↔ server, server ↔ main transceiver | no |
| 5 | `network_switch` | Network Switch | Data-cable branching node | no |
| 6 | `fiber_cable` | Fibre Cable | Optical link between transceivers, poles and routers | no |
| 7 | `fiber_pole` | Fibre Pole | Support and routing point for overhead fibre | no |
| 8 | `router` | Home Router | Fibre endpoint, Wi-Fi access point for phones and computers | yes |
| 9 | `home_computer` | Home Computer | Wi-Fi client with downloads and provider load | yes |

### Short descriptions

1. **Provider Terminal** — administrative and cash-desk block. Kinetic input is
   the bottom shaft, consuming 4 SU impact. A server must touch its side; the
   terminal's horizontal face becomes the virtual rotation output for that server.
   It rotates with a Create wrench.
2. **Provider Server** — a square Create-style multiblock (max 3 wide and 32 tall).
   `ConnectivityHandler` and `IMultiBlockEntityContainer` form the group; the formed
   cuboid is drawn as one object with a single stretched screen texture per visible
   side and casing on top/bottom. No GUI: an empty-hand click restarts a faulted
   group. Capacity and stress
   scale with block count and RPM.
3. **Signal Transceiver** — sits directly on a Create shaft or player-built support.
   It accepts antenna, amplifier and 2G–6G modules by right-click, opens its status
   screen, and is the only block type registered as a tower. There is no tower mast.
4. **Data Cable** — connects on six faces to cables, switches, servers and the main
   transceiver. Right-click two blocks up to 32 apart to stretch one sagging
   `CableSpanEntity`; Shift+right-click places a block-grid piece. Topology is
   stored in `SavedData`, not block entities.
5. **Network Switch** — deliberate junction for data wiring.
6. **Fibre Cable** — connects to adjacent fibre, poles, transceivers and
   routers, and also stretches point-to-point as a sagging green span between two
   clicked blocks.
7. **Fibre Pole** — vertical support and turn for aerial fibre lines.
8. **Router** — owned by a player, linked to a provider by a manager using fibre,
   with configurable SSID, password, radius and co-owners. Auto-links when its
   owner manages a provider whose fibre reaches it.
9. **Home Computer** — has no cable port; downloads only over Wi-Fi and drives
    provider traffic load.

## Block entities (5)

| Block entity | Block | Stores / does |
|---|---|---|
| `ProviderTerminalBlockEntity` | `provider_terminal` | Provider UUID, kinetic link and goggle info |
| `ProviderServerBlockEntity` | `provider_server` | RPM, level, overload, fault, controller/width/height of multiblock |
| `SignalTransceiverBlockEntity` | `signal_transceiver` | RPM, level, generation, modules, main flag, computed signal |
| `RouterBlockEntity` | `router` | Owner, provider link, SSID, password, Wi-Fi settings |
| `HomeComputerBlockEntity` | `home_computer` | Wi-Fi status, active downloads and traffic |

`data_cable`, `network_switch`, `fiber_cable` and `fiber_pole`
have no block entity; they are plain blocks with block states.

## Non-block items

- `phone` — right-click opens the phone UI with SIM and module slots.
- `sim_card` — provider, number, tariff and expiry.
- `network_module_2g` … `network_module_6g` — transceiver generation modules.
- `phone_module_2g` … `phone_module_6g` — phone generation modules.
- `antenna_upgrade`, `amplifier_upgrade`, `server_upgrade` — stackable upgrade items.

## Art status

- Finished custom art: `provider_terminal`, `provider_server`, `signal_transceiver`,
  the low-profile `router`, the `network_switch` (Ethernet LEDs on its back) and
  `data_cable` (multipart core/arms, copper tile, custom item icon) and
  `fiber_cable` (thin multipart core/arms, green tile, curved-fiber item icon).
- Remaining blocks still use placeholder models: two blocks (fibre pole, PC).
- Model grid is the standard 16×16×16 block in Create style. The transceiver's
  shaft enters from the bottom; the terminal also accepts rotation from below.

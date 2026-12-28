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

## Blocks — 7 total

| # | Block id | Name | Purpose | Block entity |
|---|---|---|---|---|
| 1 | `provider_terminal` | Provider Terminal | Create a provider, manage owner/staff, tariffs, cash desk, SIM sales and statistics | yes, kinetic |
| 2 | `provider_server` | Provider Server | 3×3×32 multiblock server: capacity, load, overload, failure and manual restart | yes, kinetic |
| 3 | `signal_transceiver` | Signal Transceiver | Tower head with bottom shaft: level, generation, antenna/amplifier and coverage | yes, kinetic |
| 4 | `network_switch` | Network Switch | Branching and routing node for stretched data cables | no |
| 5 | `fiber_pole` | Fibre Pole | Relay/support node for stretched fibre lines | no |
| 6 | `router` | Home Router | Fibre endpoint, Wi-Fi access point for phones and computers | yes |
| 7 | `home_computer` | Home Computer | Wi-Fi client with downloads and provider load | yes |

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
4. **Network Switch** — junction for stretched data wiring; multiple spans can
   meet on one switch.
5. **Fibre Pole** — relay/support for aerial fibre. A span may end on a pole and
   another span may start there without removing the first one, so poles extend
   and turn routes.
6. **Router** — owned by a player, linked to a provider by a manager using fibre,
   with configurable SSID, password, radius and co-owners. Auto-links when its
   owner manages a provider whose fibre reaches it.
7. **Home Computer** — has no cable port; downloads only over Wi-Fi and drives
    provider traffic load.

## Block entities (5)

| Block entity | Block | Stores / does |
|---|---|---|
| `ProviderTerminalBlockEntity` | `provider_terminal` | Provider UUID, kinetic link and goggle info |
| `ProviderServerBlockEntity` | `provider_server` | RPM, level, overload, fault, controller/width/height of multiblock |
| `SignalTransceiverBlockEntity` | `signal_transceiver` | RPM, level, generation, modules, main flag, computed signal |
| `RouterBlockEntity` | `router` | Owner, provider link, SSID, password, Wi-Fi settings |
| `HomeComputerBlockEntity` | `home_computer` | Wi-Fi status, active downloads and traffic |

`network_switch` and `fiber_pole` have no block entity; they are plain blocks
used as cable-span endpoints. Cables themselves are entities, not blocks.

## Non-block items

- `phone` — right-click opens the phone UI with SIM and module slots.
- `sim_card` — provider, number, tariff and expiry.
- `data_cable` — copper cable item. Right-click two telecom blocks to stretch a
  sagging copper span between them (max 32 blocks). A span breaks in one hit and
  can only attach to telecom network blocks.
- `fiber_cable` — green fibre cable item. Same point-to-point span mechanics;
  use fibre poles to relay/extend long routes.
- `network_module_2g` … `network_module_6g` — transceiver generation modules.
- `phone_module_2g` … `phone_module_6g` — phone generation modules.
- `antenna_upgrade`, `amplifier_upgrade`, `server_upgrade` — stackable upgrade items.

## Art status

- Finished custom art: `provider_terminal`, `provider_server`, `signal_transceiver`,
  the low-profile `router`, the `network_switch` (Ethernet LEDs on its back),
  `fiber_pole` (wooden pole with brass bands, fibre spool, relay box and
  insulators) and `home_computer` (wooden retro terminal with brass keyboard,
  CRT screen and antenna). All blocks have custom 32×32 or 16×16 textures in
  the same brass/slate/teal palette.
- Cable art: copper/green curved item icons, matching seamless span textures and a
  sagging 3D tube renderer. Data/fibre cables are items, not placeable blocks.
- Item art: `phone` and `sim_card` keep the author's Blockbench boxes/UVs but
  use Create-style 32×32 pixel-art atlases: the phone has a brass frame, dark
  slate screen with teal app pixels and wood/brass back with camera; the SIM
  has a brass frame, dark chip panel with six brass pads and teal signal bars.
  Generated by `art-source/phone` and `art-source/sim_card`.
- Upgrade and module items use 16×16 pixel-art icons in the same palette:
  antenna mast, lightning amplifier badge, server rack with brass up arrow,
  network cartridges and SIM-style phone chips labelled **2G–6G**.
- Phone UI: right-clicking the phone opens a portrait smartphone screen — a
  launcher with clock, wallpaper and apps **Calls**, **Chat**, **Settings** and
  **Wi-Fi**. Settings keeps SIM insert/eject, generation upgrade and the Wi-Fi
  scanner reachable; voice calls have no server backend yet, so the Calls app
  shows the SIM/network state and an empty call history.
- The fibre pole and home computer have custom 32×32 atlases plus matching
  `VoxelShape`s (the computer has a horizontal `FACING`).
- Model grid is the standard 16×16×16 block in Create style. The transceiver's
  shaft enters from the bottom; the terminal also accepts rotation from below.

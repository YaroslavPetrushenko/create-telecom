<div align="center">
  <img src="docs/banner.png" alt="Create: Telecom — build your own communication network in Minecraft" width="100%">
  <p><em>Illustration from the project's Blockbench concepts</em></p>
  <p>
    <img src="https://img.shields.io/badge/Minecraft-1.21.1-5a9c52?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft 1.21.1">
    <img src="https://img.shields.io/badge/NeoForge-21.1.268-e08a32?style=for-the-badge" alt="NeoForge 21.1.268">
    <img src="https://img.shields.io/badge/Create-6.0.10-e6b35c?style=for-the-badge" alt="Create 6.0.10">
    <img src="https://img.shields.io/badge/Java-21-4f86c6?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
    <img src="https://img.shields.io/badge/License-All%20Rights%20Reserved-red?style=for-the-badge" alt="All Rights Reserved">
  </p>
</div>

## 📡 What is Create: Telecom?

**Create: Telecom** is a mod for Minecraft 1.21.1 on NeoForge that turns **Create**
kinetics into a complete telecommunications company. Build a provider, spin up
servers, sell SIM cards, raise radio towers and run fibre to your neighbors.

There is no abstract "internet from nowhere": infrastructure, rotation, stress,
coverage, capacity, failures and money form one living system.

> [!WARNING]
> **Early build: version 0.1.0.** The core loop works; Ponder scenes, voice calls,
> state indicators and final polish are still in progress. See [TODO.md](TODO.md)
> for the current priority list.

## 🖼️ Server as one large block

![Provider terminal and 3×3×3 server](docs/screenshots/provider_server_multiblock.png)

*A terminal supplies rotation to a 3×3×3 server. Each visible side is drawn
as one large screen texture with no per-block seams, while top and bottom use
one shared casing texture.*

<details>
<summary><strong>▶ Animated preview (GIF from the in-game screenshot)</strong></summary>

![Provider server animated showcase](docs/screenshots/provider_server_showcase.gif)

</details>

## ✨ What works now

### 🏢 Your own provider

- Placing a terminal creates a provider and binds the terminal to it.
- Every provider has an owner, managers, staff, mobile tariffs, a cash desk and statistics.
- Owners create and remove mobile tariffs in the terminal: choose an item price,
  name, duration and amount.
- Tariffs can be renamed, repriced or re-timed in place from the terminal (`E`
  next to an offer), and the owner/manager can choose the main tower from the
  connected transceivers (`Main tower...`).
- Purchases move items from the buyer's inventory into the provider's cash desk.
- Provider stats show active users, queued messages, load, traffic and server state.

### 📱 Phones and SIM cards

![Smartphone interface art in Create style](docs/screenshots/phone_ui_home.png)

- The phone is an item with its own screen: status, messages, SIM, generation module and Wi-Fi.
- Right-clicking opens a portrait smartphone shell: launcher with clock, wallpaper, the
  **Calls** and **Chat** dock apps, plus **Settings** and **Wi-Fi** icons. Calls is a
  placeholder for now (voice calls arrive in a later update); Chat, SIM, network and Wi-Fi
  screens are fully functional.
- A SIM stores provider, number, tariff and expiry date. The provider allocates the
  six-digit number automatically when it issues the SIM (starting at `100000`).
- Messages are delivered with signal- and load-dependent delay.
- Vanilla chat and private messages are blocked; use the phone instead.
- Modules upgrade the supported generation: **2G → 3G → 4G → 5G → 6G**.

### 📡 Towers and coverage

- **Signal Transceiver** sets tower level, network generation and coverage.
- Range depends on RPM, height above surrounding terrain, antenna, amplifier and generation.
- The main tower is discovered automatically from the wired transceiver that
  reaches a provider server; other towers join by fibre or wireless backhaul.
- A tower directly sits on a Create shaft or any player-built support — there is no separate mast block.
- If rotation stops, the tower stops serving its coverage area.

### 🧵 Wired infrastructure

- **Stretch cables:** right-click a compatible telecom network block with a
  Data Cable or Fibre Cable, walk up to 32 blocks, then right-click a second
  compatible telecom block.
  A thin cable is stretched between the points and sags naturally. Left-click it
  (or right-click it with an empty hand) to cut it; it drops one cable item.
- Either cable can be anchored to **any telecom network block** (server,
  transceiver, router, network switch, fibre pole or home computer). **Data Cable** carries the
  provider's server backbone, while **Fibre Cable** carries tower backhaul and
  home internet.
- Adjacent telecom blocks are **not** linked automatically: reachability follows
  actual cable spans of the right material. Network switches and fibre poles
  both act as relay junctions for either cable.
- **Extending through a pole:** the fibre pole is a relay, not a replacement.
  Stretch a span to the pole, then right-click the pole again to start another
  span; the first span stays in place. Chain poles to route cable over a distance.
- **Cable in hand has priority:** while you hold a Data or Fibre Cable, right-clicking
  any block never opens its GUI — it is treated as a cable anchor click, so routers,
  transceivers and computers can be wired directly.
- **Removing a span:** only Create's wrench can cut a stretched cable (left-click or
  right-click the cable with the wrench). Empty hands and other items no longer remove it.
- There are no block-grid cable blocks: all wiring is point-to-point spans.
- Network reachability uses the actual block topology.
- Chunks containing active provider infrastructure stay loaded.

### ⚙️ Create mechanics

- **Terminal, server and transceiver are kinetic blocks** driven by real Create RPM and stress.
- **The terminal is the only rotation input for the server:** a shaft enters the
  terminal from below, and an adjacent server receives rotation from the terminal's side.
- **The server is a true Fluid Tank-style multiblock:** a complete square cuboid up to
  3×3 in footprint and up to 32 blocks tall. Extra blocks remain separate servers.
- **One texture per face:** the formed cuboid is rendered as one object, with a single
  screen texture stretched over each visible side and casing across the caps.
- **No server GUI:** right-clicking a faulted server with an empty hand restarts its
  group; all status information is shown in the provider terminal.
- **Create wrench support:** all mod blocks support Create's wrench; the terminal
  rotates with it, and sneak-wrench picks up blocks.
- **Create goggles:** terminal, server and transceiver report provider/kinetic state
  through the goggle overlay.
- **Ponder:** terminal, server and transceiver have Ponder storyboards and a
  Create: Telecom tag; goggle lines are localised in English and Russian.
- **Status lights:** terminal, server and transceiver show idle / active /
  warning / fault status with small LEDs built from the author's palette.
- Per-hit power, capacity, load, overload, failure and manual restart are tracked
  for the whole server group.
- Balance — RPM, range, capacity, load weights, overload timer and Wi-Fi radius —
  is configurable.

### 🏠 Home internet and Wi-Fi

- **Router** connects to a provider network over fibre and broadcasts Wi-Fi.
- SSID, password and per-router Wi-Fi radius are configured right in the router screen
  (owner and co-owners); the owner can also add or remove co-owners directly in
  that screen.
- The phone's Wi-Fi app scans nearby networks, shows SSID, signal, lock and connected
  state, accepts the password for locked networks and remembers the chosen router.
  Connected phones show the network name in Settings and can exchange messages even
  without a mobile tariff; connection state updates live when you return to the phone.
- **Home Computer** is a laptop that reaches its owner's router either over
  **Wi‑Fi** or through **a cable** (directly or through switches/fibre poles).
  It has `small`, `medium` and `heavy` downloads that add provider load.

### 🖥️ Screens

- Phone: status, messages, SIM, generation module, Wi-Fi.
- Terminal: network overview, tariffs, statistics, staff and cash desk.
- Device screens: transceiver, router and home computer.
- Dedicated Wi-Fi, tariff editor and staff screens.

## 🚀 Getting started

1. **Place a provider terminal.** It creates your provider on placement. It needs
   rotation into its bottom shaft and a server touching its side.
2. **Build a server.** One block gives base capacity; a full square footprint of
   3×3 with layers above grows the same multiblock up to 32 blocks tall.
3. **Connect the server to the main transceiver** with stretched Data Cable spans
   and switches.
   No command is needed: the terminal automatically adopts a wired transceiver
   that reaches one of its provider servers as the main tower.
4. **Place a signal transceiver directly on a Create shaft.** It creates coverage;
   antenna, amplifier and generation modules improve it.
5. **Create tariffs** in the terminal with «Create tariff…»; pick an item price,
   name, duration and amount.
6. **Sell SIM cards and connect homes.** Players buy mobile tariffs with a phone
   in hand; fibre brings internet to routers and home computers. An owner-managed
   router on the provider's fibre auto-links when scanned, or staff can use the
   router's screen.

> [!TIP]
> Developer and verification commands are collected in
> [PROGRESS.md](PROGRESS.md).

## 🧱 Blocks (7)

| Block | What it does |
|---|---|
| 🖥️ **Provider Terminal** `provider_terminal` | Provider control: tariffs, staff, cash desk, SIM sales and network statistics. Kinetic, wrench-rotatable. |
| 🗄️ **Provider Server** `provider_server` | Capacity, load, overload, failure and manual restart. Formed as a 3×3 (max) × 32 multiblock with one stretched screen per side and no GUI. |
| 📡 **Signal Transceiver** `signal_transceiver` | Tower head: level, generation, antenna, amplifier and coverage. Sits directly on a shaft, bottom input. |
| 🔀 **Network Switch** `network_switch` | Branching and routing node for stretched data cables. |
| 🪵 **Fibre Pole** `fiber_pole` | Support and routing point for overhead fibre. |
| 📶 **Home Router** `router` | Fibre endpoint and Wi-Fi access point for phones and home computers. |
| 💻 **Home Computer** `home_computer` | Laptop client: Wi-Fi or cabled Ethernet, network status, speed test and traffic-generating downloads. |

## 🎒 Items and recipes

- `phone` — opens the phone UI; holds SIM and communication module.
- `sim_card` — provider, number, tariff and expiry.
- `data_cable` — copper cable item; stretches sagging data spans between any telecom network blocks.
- `fiber_cable` — green fibre cable item; stretches sagging fibre spans between any telecom network blocks.
- `antenna_upgrade` — increases transmitter range.
- `amplifier_upgrade` — strengthens signal.
- `server_upgrade` — raises server level and capacity.
- `network_module_2g` … `network_module_6g` — generation module for the transceiver.
- `phone_module_2g` … `phone_module_6g` — generation module for the phone.

All 7 blocks and main items have recipes — **23 recipes** in total.

## 🧬 Network generations

The mod supports **2G → 3G → 4G → 5G → 6G**. A tower serves every generation up to
its installed module, while a phone uses the best generation shared with the tower.
Higher generations give more speed and capacity and lower latency; their range may
be reduced by config multipliers.

## 🛠️ Build and run

Requirements: **JDK 21** and **Git**. Gradle Wrapper is included; Create 6.0.10
and its compile-time dependencies are vendored in `libs/`.

```powershell
git clone https://github.com/YaroslavPetrushenko/create-telecom.git
cd create-telecom

.\gradlew.bat build
.\gradlew.bat runServer
.\gradlew.bat runClient
```

The built jar appears in `build/libs/`. To launch a client directly into a local
server:

```powershell
.\gradlew.bat runClient '-PquickPlay=127.0.0.1:25567'
```

The dev server listens on `127.0.0.1:25567`; game directories are `run/` and
`run-server/`. On Linux and macOS use `./gradlew` with the same tasks.

> The first Gradle run may download Minecraft/NeoForge artifacts and ModDevGradle
> dependencies. After that, `--offline` works as well.

## 🧰 Tech stack

| Component | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 |
| Create | 6.0.10 |
| Java | 21 |
| Gradle | 9.2.1 |
| ModDevGradle | 2.0.148 |
| Parchment | 2024.11.17 |
| JUnit | 5.11.3 |

## 🗺️ Project layout

```text
src/main/java/com/createtelecom/
├─ block/          block states, interactions and wrench support
├─ blockentity/    kinetic and network block entities
├─ client/         screens, renderers and client payload handlers
├─ network/        topology, load, multiblock grouping and packets
├─ provider/       providers, tariffs and SavedData persistence
├─ telecom/        signal, messages, billing and UI services
├─ registry/       blocks, items, block entities and data components
└─ config/         server configuration

src/main/resources/assets/createtelecom/
├─ blockstates/    cable connections and server model states
├─ models/         block and item models
├─ textures/       block textures
└─ lang/           English and Russian localization
```

## 📚 Documentation

- [BLOCKS.md](BLOCKS.md) — block catalog, block entities and their purpose.
- [ROADMAP.md](ROADMAP.md) — long-term development plan.
- [PROGRESS.md](PROGRESS.md) — implemented features and verification notes.
- [TODO.md](TODO.md) — prioritized tasks for the next iteration.
- [Create-Provider-Mod.md](Create-Provider-Mod.md) — original concept document.
- [art-source](art-source/README.md) — Blockbench projects and source textures.

## 🧭 Status and plans

Create: Telecom is in active development. Provider management, tariffs, phones,
SIM, towers, fibre, Wi-Fi, kinetic power, the 3×3×32 server multiblock with
whole-face rendering, wrench and goggle integration are in place.

Next: Ponder scenes, state indicators, more automated tests, sounds/particles and
overall polish. Details are in
[TODO.md](TODO.md).

## 📄 License

Source-available, all rights reserved; see [LICENSE](LICENSE). The code is public for viewing only; reuse requires prior written permission. Releases published before this license change remain under MIT for those releases. Create remains the work of its authors;
the vendored Create jar in `libs/` is only used for local builds.

<div align="center">
  <sub>Built on Create and for Create · Minecraft 1.21.1 · NeoForge · Java 21</sub>
</div>

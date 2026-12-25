# Create: Telecom — implementation status

The development server starts with Create 6.0.10 and NeoForge 21.1.268, and the
project builds with 8 green JUnit tests. The core loop is playable; see the
remaining work in [TODO.md](TODO.md).

## Implemented

- **Registry:** 7 blocks, matching block items, standalone `data_cable` and
  `fiber_cable` items, `phone`, `sim_card`, antenna, amplifier and server upgrades,
  and 2G–6G modules for network and phone.
- **Block entities (5):** terminal, server, transceiver, router, home computer.
- **Custom block art:** author textures for the terminal, server and the new
  `signal_transceiver`, `router` and `network_switch` (with facing and shapes);
  the author's copper/green drawings are the cable item icons and span textures;
  the redundant optical splitter was removed.
- **Data components:** SIM data (provider, number, tariff, expiry) and phone data
  (generation, inserted SIM, saved Wi-Fi router).
- **Providers:** `ProviderData` + `ProviderSavedData` in overworld SavedData —
  owner, managers, offers, cash desk, servers, main transceiver, messages, routers,
  computers, transceivers, phone/message counters.
- **Terminal:** first placed terminal creates or reuses a provider for its owner.
  Owner has a Staff screen and manages online players; tariffs are mobile-only.
- **Cables and topology:** all wiring is point-to-point stretched spans between
  telecom blocks; there are no block-grid cable blocks. Network switches and fibre
  poles are multi-span junction nodes. BFS treats every span as an edge and checks
  reachability from the main transceiver; `BackhaulNetwork` adds fibre/wireless
  backhaul between towers.
- **Stretched cables:** right-click a telecom network block with a Data/Fibre
  Cable, walk up to 32 blocks, right-click a second telecom block. One
  `CableSpanEntity` is created with a sagging 3D tube renderer. Allowed endpoints:
  provider server, signal transceiver, router, network switch, fibre pole. A pole
  can terminate one span and start another without removing the first, extending
  routes. Left-click or empty-hand right-click cuts a span and drops one item.
- **Automatic network setup:** when no main tower is assigned, `ProviderNetwork`
  discovers a transceiver whose data-cable network reaches a server touching a
  terminal of that provider. Placed transceivers/router self-register even when
  inserted by commands or loaded from old saves. An unlinked router owned by a
  provider manager auto-links when fibre from an assigned provider reaches it.
  Live check: mobile 2G 42% signal and Wi-Fi scan/connect work.
- **Cable span art:** the author's 16×16 curved copper/green drawings are the
  inventory icons; matching seamless tiles cover the 4-sided span tubes. Spans
  have a generous selection box (so they are easy to cut) and a thin rendered
  profile (radius 0.046/0.034 blocks).
- **Signal and generations:** level, RPM, height above terrain, antenna, amplifier
  and generation 2G–6G; range/strength; best common generation for phone/tower.
- **Server load:** capacity from level × RPM × generation, load from phones,
  queued messages and PC downloads; overload timer and fault state.
- **Phones and messages:** SIM insert/eject, generation upgrades, status, inbox/
  outbox, message queue with signal/load-dependent delay, Wi-Fi delivery.
- **Chat lock:** server blocks vanilla player chat and `/msg`, `/tell`, `/w`,
  `/me`, `/say`, `/teammsg`, `/tm`, `/tellraw` (including nested `/execute`).
- **Economy:** `BillingService` charges vanilla items into the terminal cash desk;
  buys mobile tariffs/SIM access and withdraws cash.
- **Home internet:** router links to a provider over fibre only; password, SSID,
  radius and co-owners; phone Wi-Fi without mobile tariff; PC `small`, `medium`
  and `heavy` downloads add server traffic.
- **Create kinetics:** terminal, server and transceiver are kinetic blocks; terminal
  input is its bottom shaft; a server touching the terminal receives rotation
  through the terminal's virtual shaft output. Server has no own shaft.
- **Server multiblock:** `IMultiBlockEntityContainer` + `ConnectivityHandler` —
  complete square cuboid, width 1–3, height 1–32. Extra/partial blocks stay standalone.
  Capacity and stress scale with group size; work live-verified:
  terminal at 16 RPM → server 16 RPM, 3×3×1 = 72 SU → 3×3×2 = 144 SU.
- **Whole-face server rendering:** `ProviderServerRenderer` draws the whole cuboid
  once. One `provider_server_panel.png` texture is stretched over each visible
  side; `provider_server_casing.png` covers the top and bottom. No per-block seams
  and no repeated 3×3 screens. Render bounds cover the whole group.
- **Stale state repair:** on load/reformation `standalone` is normalised for every
  group member, fixing overlapping old single-block models after updates.
- **No server GUI:** `DeviceUiService` has no server page; empty-hand click restarts
  a faulted multiblock. Stats remain in the terminal; transceiver, router and PC
  still have device screens.
- **Wrench and goggles:** every block implements `IWrenchable`; wrench rotates the
  terminal and sneak-wrench picks up blocks. Terminal/server/transceiver add
  kinetic/provider lines to goggle tooltips.
- **Config:** `config/createtelecom-server.toml` controls RPM, range, antenna/
  amplifier bonuses, height, capacity, load weights, overload grace and Wi-Fi radius.
- **Chunk loading:** private `TicketType` keeps main transceiver, registered servers
  and transceivers loaded; refreshed every 40 ticks.
- **Recipes:** 23 JSON recipes for 7 blocks, 2 cable items, phone, 3 upgrades and
  10 generation modules.
- **Localisation:** `en_us`/`ru_ru` name and message files; all hard-coded Java
  UI/status strings are now English, with `ru_ru` kept as an optional translation.
- **Docs/media:** English README, English banner, current in-game 3×3×3 screenshot.

## Useful developer commands

```text
/createtelecom status
/createtelecom settower
/createtelecom rename <name>
/createtelecom tariff add mobile 30 minecraft:diamond 5 Starter
/createtelecom tariff list
/createtelecom sim issue
/createtelecom phone insert
/createtelecom phone status
/createtelecom phone signal
/createtelecom phone upgrade
/createtelecom phone send <number> <text>
/createtelecom phone inbox
/createtelecom phone outbox
/createtelecom offers
/createtelecom buy <offerId>
/createtelecom cash take
/createtelecom server restart
/createtelecom home download <profile>
/createtelecom home wifi
```

## Build and run

```powershell
.\gradlew.bat build --offline
.\gradlew.bat runServer --offline
.\gradlew.bat runClient '-PquickPlay=127.0.0.1:25567' --offline
```

`run-server/` is local test data and ignored by git.

## Not done

See [TODO.md](TODO.md) for the prioritized list: Ponder scenes, remaining block
and item art, the rest of the English pass, GUI polish and broader automated tests.

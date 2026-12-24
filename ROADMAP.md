# Create: Telecom — roadmap

Goal: a Create-native telecom company: kinetic power, real coverage, infrastructure,
a player economy, phones and home internet.

## Foundations — done

- [x] Register 10 blocks and 5 block entities.
- [x] Global provider records in SavedData; owner, staff, offers, cash desk.
- [x] Kinetic terminal, server and transceiver; terminal supplies server rotation;
  transceiver stands directly on a shaft.
- [x] Create connectivity handler for 3×3×32 server multiblocks.
- [x] Wrench support for all mod blocks; goggle summaries for the main kinetic blocks.
- [x] Data cable/switch topology and fibre/splitter/pole topology.
- [x] Router, Wi-Fi, PC downloads and provider traffic.
- [x] Phone, SIM, mobile tariffs, message queue and chat lock.
- [x] Config, chunk-loading tickets and JUnit coverage of pure balance/message math.

## Current focus

- [ ] Ponder scenes and tags for terminal, server and transceiver.
- [ ] Finish English localisation of hard-coded Java UI/status strings.
- [ ] Next block art: `signal_transceiver` (side, top emitter, bottom gearbox).
- [ ] Remaining block models/textures: data cable, network switch, fibre cable,
  optical splitter, fibre pole, router, home computer.
- [ ] Item icons: phone, SIM, upgrades and 2G–6G modules.
- [ ] Server/transceiver state indicators and final sound/particle pass.

## Later

- [ ] Tariff editing and router settings via GUI.
- [ ] Main tower selection via GUI.
- [ ] Data-driven generation list and balancing through config.
- [ ] Advancements, richer Ponder scenes, GameTests for multiblocks and persistence.
- [ ] Release packaging and a public media/demo pass.

## Done criteria for release

- A player can create a provider, sell a SIM, connect phones and send messages.
- A full 3×3×N server behaves as one Create-style multiblock and looks like one block.
- Rotation is supplied only to the terminal; the attached server transmits capacity.
- Wrench, goggles, Ponder and basic Create conventions work on the main blocks.
- Build, unit tests and an in-game smoke test pass.

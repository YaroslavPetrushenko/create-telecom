# Create: Telecom — task list

> Working memory for the project. Updated 24.12.2026 after the kinetic and
> rendering pass. Order = priority.

## Completed user requests — 25.12.2026

- [x] **Cables as stretched spans:** right-click a block, walk away `X` blocks,
  right-click again — draw one continuous cable between the two points with
  natural sag (like a zip-line / hanging wire), not only adjacent block pieces.
  Max 32 blocks; `CableSpanEntity` + tube renderer; left-click / empty-hand
  right-click cuts. Cables attach only to telecom network blocks; poles relay and
  extend spans. Block-grid cable blocks and Shift-place were removed.
- [x] **Internet / phone radio is currently not working:** the phone shows no
  mobile signal and cannot find any nearby Wi-Fi networks. Verify the provider
  network, SIM/tariff signal path, transceiver coverage and router/Wi-Fi scan
  end-to-end, then fix.
  Fixed: automatic main-tower discovery from the wired terminal/server/transceiver
  topology, self-registration of placed transceivers/routers, auto-link of a
  router owned by a provider manager when fibre reaches it. Live-verified:
  terminal + 3×3×3 server + wired transceiver + router → network online, phone
  shows mobile 2G 42%, Wi-Fi scan lists "Telecom Wi-Fi 67% [open]" and connects.

## Completed user requests — 28.12.2026

- [x] **Phone like a real smartphone on right-click:** instead of a text form,
  the phone opens a portrait phone shell with a launcher (clock, wallpaper, app
  icons, dock) and separate **Calls**, **Chat**, **Settings** and **Wi-Fi**
  screens. Chat compose uses self-drawn scaled text fields, sends messages and
  shows delivered/waiting bubbles; Settings keeps SIM, generation and Wi-Fi
  actions; the phone item keeps the author's Blockbench model/texture.
  Voice calls are not implemented by the server yet (Calls app shows readiness
  and an empty call history).

## User requests — do not lose

- [ ] **PC / Home Computer interface — later pass (requested 01.01.2027):**
  remake the current simple terminal-style `DeviceScreen` for the laptop into a
  truly beautiful, phone-quality custom interface built like a desktop OS,
  **with more functions than the phone** (status, network/Wi-Fi/Ethernet,
  browser-like/home-internet info, downloads/speed-test, settings and other
  desktop apps). The temporary green terminal panel is not the final design.
  Keep the author's `PC.json` laptop model and `pc.png`/`pc2.png` textures.
- [x] Use the author's own Blockbench textures for terminal and server.
- [x] 3×3 server is one whole 3×3 cuboid, like a Create fluid tank. A full layer
  placed one block at a time merges once all 3×3 blocks are present.
- [x] Rotation enters only through the terminal. The terminal must touch the
  server and passes rotation to it.
- [x] Full Create integration: wrench and goggles are working; Ponder and polish remain.
- [x] Public repository with a rich README; English version required now.
- [x] Remove the tower mast block: the transceiver stands directly on a shaft.
- [x] Server has no GUI. Right-click empty hand restarts only a faulted group.

## Done — reference

- **Textures:** custom terminal (casing, screen, gearbox) and server (casing, panel)
  PNGs in `src/main/resources/.../textures/block/`. Terminal screen is mapped to
  `north` of the game model, following `FACING`.
- **Multiblock:** `ProviderServerBlockEntity` implements `IMultiBlockEntityContainer`
  and uses Create's `ConnectivityHandler`; maximum width 3, maximum height 32.
  A complete square layer grows height. Incomplete shapes stay separate.
- **Whole-cuboid rendering:** `ProviderServerRenderer` draws the formed group as
  one object. `ProviderServerCTModel` / connected sheets were removed.
  `provider_server_panel.png` is stretched over each visible side;
  `provider_server_casing.png` covers top and bottom.
- **Culling:** renderer `getRenderBoundingBox` covers the whole cuboid, so the wall
  no longer vanishes when the controller block leaves the frustum.
- **State normalisation:** after load/reformation all group members get the right
  `standalone` state, preventing a stale baked block model from overlapping the
  large render.
- **Rotation:** terminal shaft is `DOWN`; terminal has virtual shaft output on any
  touching horizontal server face; server `hasShaftTowards` accepts only a terminal.
  Verified live: terminal 16 RPM reaches the server, stress 72 → 144 SU when a
  3×3×1 becomes 3×3×2.
- **Wrench:** all mod blocks implement `IWrenchable`; wrench rotates the terminal
  and sneak-wrench picks up blocks.
- **Goggles:** terminal, server and transceiver add provider/kinetic summary lines
  to the goggle tooltip.
- **No server GUI:** server page removed from `DeviceUiService`; empty-hand click
  on a faulted server restarts its whole group.

## P1 — Create integration still to do

- [x] **Ponder:** scenes and tags for terminal, server and transceiver; explain
  terminal → server rotation, 3×3×32 multiblock and standing on a shaft.
  `TelecomPonderPlugin` registers the `createtelecom:telecom` tag and three
  storyboards (with minimal schematic containers); they build their demo
  blocks programmatically.
- [ ] Finish/check wrench behaviour for every block; verify no duplication or
  provider-data loss when sneak-wrenching terminal/server groups.
- [x] Goggle overlay polish/localisation for new provider/kinetic lines
  (`goggle.createtelecom.*` in `en_us` and `ru_ru`).
- [ ] Verify Create shaft rendering/sounds/particles on terminal and transceiver;
  terminals need no visible rotating shaft model unless the art calls for it.
- [ ] Optional comparator/redstone output where useful.

## P1 — content and UI

- [x] Draw/model **signal_transceiver** — new signal-bar texture on sides/top and
  bottom gearbox, custom model integrated.
- [x] Draw/model **router** — low half-block body, two antennas, 32×32 atlas,
  FACING, collision/outline shape; custom model and cutout render layer.
- [x] Draw/model **network_switch** — low 14×4×10 box, Ethernet LEDs on the back,
  32×32 atlas, FACING, shape and cutout layer.
- [x] `data_cable` and `fiber_cable`: standalone cable items with author icons,
  seamless copper/green span textures, 32-block sagging spans, pole relays,
  one-hit cut, and anchors limited to telecom network blocks.
- [x] Removed old block-grid cable blocks and Shift+right-click placement; optical
  splitter was removed earlier as redundant.
- [x] Custom models/textures for `fiber_pole` and `home_computer` — both use
  32×32 atlases in the author's Create palette; fibre pole has a pole shape,
  home computer has `FACING` and a matching shape. Generators in
  `art-source/blocks`.
- [x] Item icons/models: phone and SIM card — author's 3D Blockbench boxes and
  painted atlases (32×32 phone, 16×16 SIM), integrated as item models with display
  transforms and textures in `textures/item/`.
- [x] Item icons/models: antenna, amplifier, server upgrade, 2G–6G network and
  phone modules — 16×16 pixel art in the mod palette, generator in
  `art-source/item_icons`. All item icons are now custom.
- [x] State indicators for terminal/server (working / overloaded / fault) and
  transmitter activity: `NodeStatus` block property with idle/active/warning/
  fault LED texture variants for terminal, server and transceiver; servers
  also use their state texture in the whole-cuboid renderer.
- [x] English pass: all hard-coded UI/status strings in Java are translated;
  `ru_ru.json` remains as an optional localisation.
- [x] Tariff rename/price editing via GUI (`E` button on each offer opens the
  tariff editor prefilled; price item can be replaced or kept).
- [x] Router co-owners via GUI (owner gets Make/Remove co-owner buttons).
- [x] Router Wi-Fi settings in the router screen: SSID, password and per-router radius.
- [x] SIM card redrawn as a simple 32×32 pixel-art atlas in the mod's palette;
  number is allocated automatically by the provider when issuing a SIM.
- [x] Phone item texture redrawn as a 32×32 pixel-art atlas in the author's
  Create style: brass frame, dark screen with teal app pixels, wooden/brass
  back with camera. SIM, icons and phone GUI art use the same palette.
- [x] Cables: holding a cable suppresses block GUIs and takes priority for anchoring;
  only Create's wrench removes a stretched span.
- [x] Phone Wi-Fi flow: SSID-aware status, password validation, live scan updates and
  router-side configuration. Voice calls remain for later.
- [x] All new block/item/GUI art aligned with the author's original block style
  (brass frames, dark slate, teal display pixels, chunky pixel art).
- [x] Pick main tower via GUI: `Main tower...` in the terminal lists connected
  transceivers and lets the owner/manager select one.

## P2 — gameplay and quality

- [ ] Move 2G–6G out of `NetworkGenerations` into data/config.
- [ ] Advancement chain, final sounds and particles.
- [ ] Automated GameTests for formation, removal, reload, resize and terminal link.
- [ ] More provider-data/chunk-loading persistence tests.
- [ ] Balance pass: loads, tariffs, capacity, Wi-Fi radius.

## Definition of “works fully with Create”

- [x] Server is a true 1..3 × height cuboid, formed with Create's connectivity logic.
- [x] One large stretched texture per side; no repeated per-block frames.
- [x] Terminal-only rotation; terminal must touch the server.
- [x] Wrench works on every mod block; goggles show kinetic status.
- [ ] Ponder scenes exist and are linked from the Ponder index.
- [x] Build, JUnit tests and client visual checks pass for the current pass.

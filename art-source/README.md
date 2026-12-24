# Art source files

Author-created source art for the provider terminal and provider server.

## Blockbench projects

- [`provider_terminal/provider_terminal.bbmodel`](provider_terminal/provider_terminal.bbmodel)
  — terminal project with embedded PNG textures.
- [`provider_server/provider_server.bbmodel`](provider_server/provider_server.bbmodel)
  — server project with embedded PNG textures.

These files were recovered from Blockbench compressed backups (`<lz>` + lzutf8)
and expanded. The textures are also extracted next to them.

### Terminal

| File | Face / use |
|---|---|
| `provider_terminal_casing.png` | brass casing: north, east, west, up |
| `provider_terminal_screen.png` | screen on `south` in the `.bbmodel`; mapped to `north` in game to follow `FACING` |
| `provider_terminal_gearbox.png` | bottom `down` face |

### Server

| File | Face / use |
|---|---|
| `provider_server_casing.png` | top and bottom casing; stretched over whole top/bottom of a formed cuboid |
| `provider_server_panel.png` | screen panel on side faces; stretched over every visible side of a formed cuboid. Updated 24.12.2026 from `brass_casing_server.png` |

## Large server texture

The formed 3×3×N cuboid is one rendered object. `ProviderServerRenderer` stretches
one `provider_server_panel.png` over the whole visible side and one
`provider_server_casing.png` over top and bottom — not a 3×3 grid of small screens.
No connected-texture sheets are used.

## Signal transceiver

- [`signal_transceiver/signal_transceiver.json`](signal_transceiver/signal_transceiver.json)
  — author's Blockbench export for the transceiver.
- `signal_transceiver/textures/signal_transceiver_side.png` — signal-bar panel
  (sides and top).
- `signal_transceiver/textures/signal_transceiver_bottom.png` — bottom gearbox.

## Large Blockbench sketch

`provider_server/provider_server_casing_connected.json` is an author-supplied
Blockbench export dated 24.12.2026: a cube from `[0,0,0]` to `[32,32,32]` with
`texture_size: [64,64]` but UVs `[0,0,16,16]`. It is kept as an art sketch, not a
runtime model. The updated side panel from it (`brass_casing_server.png`) became
`provider_server_panel.png`.

## Older export

`provider_terminal/provider_terminal.json` and `provider_terminal.png` are an
older terminal iteration kept for history.

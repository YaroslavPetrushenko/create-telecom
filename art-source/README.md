# Исходники графики

Здесь лежат авторские исходники для терминала и сервера провайдера.

## Актуальные Blockbench-проекты

- [`provider_terminal/provider_terminal.bbmodel`](provider_terminal/provider_terminal.bbmodel)
  — проект терминала с встроенными PNG.
- [`provider_server/provider_server.bbmodel`](provider_server/provider_server.bbmodel)
  — проект сервера с встроенными PNG.

Файлы восстановлены из Blockbench-бэкапов в распакованном виде: оригинальный
бэкап сжат lzutf8 и начинается с `<lz>`. Извлекать текстуры заново не нужно:
они уже лежат рядом в папках `textures`.

### Терминал

| Файл | Назначение |
|---|---|
| `provider_terminal_casing.png` | латунный корпус: `north`, `east`, `west`, `up` |
| `provider_terminal_screen.png` | экран на `south` в `.bbmodel`; в игровой модели перенесён на `north` под `FACING` |
| `provider_terminal_gearbox.png` | нижняя грань `down` |

### Сервер

| Файл | Назначение |
|---|---|
| `provider_server_casing.png` | корпус: `north`, `east`, `south`, `up`, `down` |
| `provider_server_panel.png` | экран-панель на боковых гранях; у мультиблока растягивается на всю видимую сторону. Обновлена 24.12.2026 из `brass_casing_server.png` (новый график на экране) |

## Большая текстура сервера

Для собранного мультиблока используется не сетка из повторяющихся панелей, а
одна текстура на всю видимую сторону: `ProviderServerRenderer` растягивает
`provider_server_panel.png` на весь бок кубоида, а `provider_server_casing.png`
— на верх и низ. Поэтому 3×3×3 показывает один большой экран, а не девять
одинаковых. Отдельные connected-листы для этого не нужны.

## Крупный эскиз `provider_server_casing_connected.json`

Этот Blockbench-экспорт прислан 24.12.2026: куб `from: [0,0,0]` —
`to: [32,32,32]` с текстурой `texture_size: [64,64]`, но UV-гранями
`[0,0,16,16]`. Это **не** CT-лист 4×4 и не Minecraft block model; в игре он бы
просто растянул один сервер на два блока по каждой оси. Файл оставлен как
авторский эскиз. Новая боковая панель из него (`brass_casing_server.png`)
перенесена в `provider_server_panel.png`; большая версия теперь получается
растягиванием этой текстуры на весь кубоид в `ProviderServerRenderer`.

## Старый экспорт

`provider_terminal/provider_terminal.json` и `provider_terminal.png` — более
ранний вариант терминала с отдельным экранным PNG. Он сохранён только для
истории и не является актуальным источником.

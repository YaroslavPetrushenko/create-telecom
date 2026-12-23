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
| `provider_terminal_screen.png` | экран на `south` |
| `provider_terminal_gearbox.png` | нижняя грань `down` |

### Сервер

| Файл | Назначение |
|---|---|
| `provider_server_casing.png` | корпус: `north`, `east`, `south`, `up`, `down` |
| `provider_server_panel.png` | панель на `west` |

## Старый экспорт

`provider_terminal/provider_terminal.json` и `provider_terminal.png` — более
ранний вариант терминала с отдельным экранным PNG. Он сохранён только для
истории и не является актуальным источником.

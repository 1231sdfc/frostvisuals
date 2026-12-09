<div align="center">

# ❄️ FrostVisuals

**СНГ PvP-визуалы, 3D-косметика, HUD-виджеты и Liquid Frost ClickGUI для Minecraft Fabric 1.21.11**

[![Release](https://img.shields.io/github/v/release/1231sdfc/frostvisuals?style=for-the-badge&color=64B5F6&label=%D0%A0%D0%B5%D0%BB%D0%B8%D0%B7)](https://github.com/1231sdfc/frostvisuals/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/1231sdfc/frostvisuals/total?style=for-the-badge&color=4DD0E1&label=%D0%A1%D0%BA%D0%B0%D1%87%D0%B8%D0%B2%D0%B0%D0%BD%D0%B8%D0%B9)](https://github.com/1231sdfc/frostvisuals/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-55FF55?style=for-the-badge)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=for-the-badge)](https://adoptium.net/)
[![License](https://img.shields.io/github/license/1231sdfc/frostvisuals?style=for-the-badge&color=9575CD)](LICENSE)

**[⬇️ Скачать последний JAR](https://github.com/1231sdfc/frostvisuals/releases/latest)** · **[🇬🇧 English README](README.md)** · **[🐛 Сообщить о баге](https://github.com/1231sdfc/frostvisuals/issues/new?template=bug_report.md)**

</div>

---

## ✨ Главные особенности

- **100% Open Source** — чистый клиентский мод только на визуалы, HUD и оптимизацию FPS. Весь исходный код открыт: любой может проверить каждый файл и собрать `.jar` самостоятельно.
- **Target ESP по СНГ-стандарту (`v4.0.2`)** — все 11 режимов переведены на единый бархатный плазменный рендер Призраков (`glow.png` + яркое `wisp`-ядро). Прицелы **Square**, **Marker** и **Quad** используют чёткие PNG-текстуры и рисуются **поверх модели цели** (не клипаются внутри тела и брони).
- **2 стиля ClickGUI и 4 дизайна HUD** — переключайся между **Liquid Frost** и **Sidebar Grid**, выбирай оформление HUD (**Glass**, **Glossy**, **Hard**, **Maximalism**) и настраивай **двухцветные анимированные градиенты** (`Static`, `Wave`, `Breathing`, `Rainbow`).
- **Мощный Optimizer** — готовые пресеты (`Balanced`, `PvP`, `Max FPS`, `Ultra`), умный куллинг частиц, мусора, сундуков/табличек, голограмм, дальней брони и автозащита **Auto Low-FPS Guard**.
- **Удобство для PvP** — авто-профили под каждый сервер (`.config bind`), редактор HUD с `Ctrl+Z` / `Ctrl+Y`, встроенный **Media Player** с PvP-триггерами (Kill, Totem Pop, Low HP, Crit), макросы, метки мира (`Waypoints`), навигатор и полный перевод интерфейса (`Русский` / `English`).

---

## 🎯 Режимы Target ESP (11 стилей)

Все режимы работают на едином батчевом спрайт-рендере с предвычисленными LUT-таблицами и адаптивным LOD на дистанции:

| Режим | Описание |
| :--- | :--- |
| **Square** *(по умолчанию)* | СНГ-квадрат из PNG (`512×512`) поверх цели, 4-угловой градиент, плавное вращение с хит-импульсом и спутниками. |
| **Ghosts** | 3–6 наклонных 3D-орбит из плазменных лент `glow.png` с объёмным ореолом и яркими `wisp`-головами. |
| **Marker** | Ромбовидный прицел-маркер (`512×512` PNG) поверх модели, эхо глубины, звёздная вспышка при ударе. |
| **Quad** | Встречно вращающийся 4-дуговой квад-прицел (`quadstapple.png`) поверх цели. |
| **Jello** | Скользящее вверх-вниз кольцо из `glow.png`-сфер, 5-слойный призрачный шлейф и бегущие `wisp`-головы. |
| **Souls** | Спиральные восходящие души с плотным 18-сэмпловым хвостом. |
| **Bloom** | 2–4 плавающих плазменных кольца, дыхание ядра и напольная неоновая аура. |
| **Spiral** | 2–4 ДНК-спирали из светящихся сфер с головами на обоих концах. |
| **Vortex** | 3–7 расширяющихся вверх вихревых рукавов. |
| **Chains** | Гироскопические наклонные орбиты из плазменных звеньев с быстрыми кометами. |
| **Box** | 3D-бокс из плазменных бусин по всем 12 рёбрам, 8 светящихся углов и сканер-рамка. |

---

## 📦 Установка

1. Установите **Minecraft `1.21.11`**, **[Fabric Loader ≥ 0.16.0](https://fabricmc.net/use/installer/)** и **[Fabric API](https://modrinth.com/mod/fabric-api)**.
2. Скачайте `frostvisuals-4.0.2.jar` со страницы **[Releases](https://github.com/1231sdfc/frostvisuals/releases/latest)**.
3. Скопируйте `.jar` в папку `.minecraft/mods/`.
4. Зайдите в игру и нажмите **`Right Shift`**, чтобы открыть ClickGUI.

---

## 🎮 Управление и команды

- **`Right Shift`** — открыть/закрыть ClickGUI
- **HUD Editor:** перетаскивание виджетов мышью, **`Ctrl+Z` / `Ctrl+Y`** — отмена/повтор
- **`.help`** в чате — список всех команд (`.friend`, `.way`, `.navigation`, `.config`, `.hudstyle`, `.gui`, `.smooth`, `.lang`, `.toggle`, `.bind`, `.music`)

Полный список всех **68 модулей** и команд смотрите в [README.md](README.md).

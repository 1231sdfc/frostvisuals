<div align="center">

# ❄️ FrostVisuals

**Liquid Frost PvP visuals, 3D cosmetics, adaptive HUD overlays & ClickGUI for Minecraft Fabric 1.21.11**  
<sub>СНГ PvP-визуалы, 3D-косметика, HUD-виджеты и Liquid Frost ClickGUI для Minecraft Fabric 1.21.11</sub>

[![Release](https://img.shields.io/github/v/release/1231sdfc/frostvisuals?style=for-the-badge&color=64B5F6&label=Release)](https://github.com/1231sdfc/frostvisuals/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/1231sdfc/frostvisuals/total?style=for-the-badge&color=4DD0E1&label=Downloads)](https://github.com/1231sdfc/frostvisuals/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-55FF55?style=for-the-badge)](https://fabricmc.net/)
[![Loader](https://img.shields.io/badge/Fabric-Loader%20%E2%89%A50.16.0-DBD0B4?style=for-the-badge)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=for-the-badge)](https://adoptium.net/)
[![License](https://img.shields.io/github/license/1231sdfc/frostvisuals?style=for-the-badge&color=9575CD)](LICENSE)

**[⬇️ Download Latest JAR / Скачать JAR](https://github.com/1231sdfc/frostvisuals/releases/latest)** · **[🇷🇺 Полное описание на русском](README.ru.md)** · **[🐛 Report a Bug](https://github.com/1231sdfc/frostvisuals/issues/new?template=bug_report.md)**

</div>

---

> 🇷🇺 **Русское описание:** **FrostVisuals** — полностью открытый визуальный мод для **Minecraft Fabric 1.21.11**. Включает **Target ESP** по СНГ-стандарту (`Square`, `Ghosts`, `Marker`, `Quad` и ещё 7 режимов с единым плазменным рендером и прицелами поверх модели цели), **3D-косметику** (плащ с физикой ткани, крылья, нимб, круги прыжка, следы, частицы ударов), **22 HUD-виджета** в 4 стилях (`Glass`, `Glossy`, `Hard`, `Maximalism`), двухцветные градиенты темы, **Optimizer** для повышения FPS и встроенный **Media Player**.  
> 👉 **[Читать подробную инструкцию, список всех 68 модулей и команд на русском →](README.ru.md)**

---

## ✨ Why FrostVisuals?

- **100% Open Source & Client-Side Visuals (GPL-3.0)** — pure visual enhancements, 3D cosmetics, HUD widgets, and FPS optimization. Inspect every class, fork it, or compile your own `.jar` — any distributed fork/modification must remain open source under **GNU GPL-3.0**.
- **CIS-Standard Target ESP (`v4.0.2`)** — unified velvety Gaussian plasma renderer across all 11 modes (`glow.png` + `wisp` cores), native 512×512 PNG reticles (`Square`, `Marker`, `Quad`) rendered **on top of the target model** when visible, with hurt flash and hit spin pulse.
- **Two ClickGUI Layouts & 4 HUD Themes** — switch live between **Liquid Frost** and **Sidebar Grid**, style all 22 HUD widgets in **Glass**, **Glossy**, **Hard**, or **Maximalism**, and customize **2-color animated gradients** (`Static`, `Wave`, `Breathing`, `Rainbow`).
- **Built-in FPS Optimizer** — presets (`Balanced`, `PvP`, `Max FPS`, `Ultra`), particle/clutter/block-entity/label/distant-armor culling, and Auto Low-FPS Guard.
- **Zero-Friction QoL** — Server Auto-Profiles (`.config bind`), HUD Editor with `Ctrl+Z` / `Ctrl+Y` undo/redo, built-in OpenAL **Media Player** with PvP triggers (Kill / Totem Pop / Low HP / Crit), Macros, Waypoints, and Bilingual UI (`Русский` / `English`).

---

## 🎯 Target ESP Modes (11 Styles)

All modes share a single batched sprite-plasma pipeline with precomputed LUT easing and adaptive distance LOD:

| Mode | Visual Description |
| :--- | :--- |
| **Square** *(Default)* | Iconic CIS 4-bracket PNG (`512×512`) reticle rendered cleanly on top of visible targets, dual-tone 4-corner gradient, hit spin punch & plasma orbiters. |
| **Ghosts** | 3–6 inclined 3D orbital plasma ribbons (`glow.png`) with outer volumetric halos and white-hot wisp heads. |
| **Marker** | Rotating 512×512 diamond-chevron PNG reticle with depth echo, star-flare hit pulse & plasma satellites. |
| **Quad** | Counter-rotating 4-arc lock-on PNG reticle (`quadstapple.png`) with inner rings & plasma core. |
| **Jello** | Gliding velocity-reactive plasma ring woven from overlapping `glow.png` orbs + 5-layer trailing ghost veil. |
| **Souls** | Spiraling rising plasma wisps with smooth 18-sample comet tails and star flares. |
| **Bloom** | Breathing dual-layer volumetric plasma core, ground aura sprite & 2–4 floating orb rings. |
| **Spiral** | 2–4 DNA helices of glowing plasma orbs capped with wisp heads on both ends. |
| **Vortex** | 3–7 upward-expanding tornado plasma arms. |
| **Chains** | Inclined 3D gyroscopic orbits of glowing plasma links with racing comet heads. |
| **Box** | 12 wireframe plasma-bead edges, 8 corner wisp heads & animated scan frame. |

> **Compatibility:** Legacy config values (`Crown`, `Rhombus`, `Pentagram`, `Runes`, `Ring`) automatically map to modern styles via built-in aliases.

---

## 📦 Installation

1. Install **Minecraft `1.21.11`**, **[Fabric Loader ≥ 0.16.0](https://fabricmc.net/use/installer/)**, and **[Fabric API](https://modrinth.com/mod/fabric-api)**.
2. Download `frostvisuals-4.0.2.jar` from the **[Releases](https://github.com/1231sdfc/frostvisuals/releases/latest)** page.
3. Drop the `.jar` into your `.minecraft/mods/` folder.
4. Launch the game and press **`Right Shift`** to open the ClickGUI (`.lang` switches between Russian and English).

---

## 🎮 Controls & Chat Commands

### Hotkeys
- **`Right Shift`** — Open / Close ClickGUI (`Liquid Frost` or `Sidebar Grid`)
- **HUD Editor:** Drag & drop any HUD module, **`Ctrl+Z`** / **`Ctrl+Y`** Undo/Redo
- **`M`** *(configurable)* — Play / Pause Media Player

### Chat Commands (`.help`)

| Command | Description |
| :--- | :--- |
| `.friend add\|del\|list\|clear <nick>` | Manage friends list (friend badge, green highlight, ignored by Target ESP/HUD) |
| `.way add\|del\|list\|clear <name> [x y z]` | Manage 3D world waypoints |
| `.navigation <x> <z>` / `<x> <y> <z>` / `off` | Toggle 3D GPS navigation beam & compass marker |
| `.config save\|load\|list\|export\|import\|bind\|unbind [name]` | Save/share profiles & bind configs to server IPs |
| `.hudstyle <1-4\|name>` | Switch HUD theme (`Glass` / `Glossy` / `Hard` / `Maximalism`) |
| `.gui <frost\|grid>` | Switch ClickGUI layout (`Liquid Frost` / `Sidebar Grid`) |
| `.smooth` | Toggle Smooth anti-aliased UI & TrueType font mode |
| `.lang` | Toggle interface language (`Русский` / `English`) |
| `.toggle <module>` | Toggle any module from chat |
| `.bind <module> <key\|none>` | Bind module to keyboard or mouse button (`MB4`, `MB5`, `RSHIFT`, etc.) |
| `.music play\|pause\|next\|prev\|stop` | Control the built-in Media Player |

---

## 🧩 Full Module Catalog (68 Modules)

<details>
<summary><b>⚔️ Visuals (23 modules)</b> — Click to expand</summary>

- **Click GUI** — Interface language, GUI style, smooth TrueType fonts, corner radius, opacity & HUD theme
- **Target ESP** — 11 CIS-grade 3D target visual styles
- **NameTags** — 2D/3D Glass player cards with live HP, absorption, armor, durability %, enchants, totem pops & friend badges
- **Kill Effects** — Lightning, Shockwaves, Nova, Snowflakes, Star Burst & Soul Rise on kill
- **Swing Animations** — Smooth custom 1st-person item swing & block-hit animations
- **Target Arrows** — Smooth HUD directional arrows pointing toward off-screen combat targets
- **Totem Pop Chams** — Anatomical 3D glowing player silhouette & particles on totem pop
- **FT Helper** — FunTime / PvP consumable timers & cooldown helper
- **QuickSwap** — Animated toast & hotkey item/armor swapper
- **Block Overlay** — Pulsing dual-gradient outline & scanner ring on aimed blocks
- **Hand Glow** — Subtle theme-synced glow aura around held items
- **No Fire** — Removes obstructive 1st-person fire/water overlay
- **Custom Totem** — Custom texture / scale / particles on totem pop animation
- **Motion Blur** — Smooth camera movement accumulation blur
- **Hitbox Customizer** — Custom entity hitboxes with `Hurt Flash`, friend highlights & `Eye Line & Look` ray
- **Predictions** — 3D trajectory arcs & impact markers for pearls, bows, crossbows, tridents, potions & enemy projectiles
- **Mace Indicator** — Fall distance, Density/Breach smash damage preview & lethal highlight
- **Combat Effects** — 3D sword slash arcs (`Frost Arc`, `Katana`, `Cross Crit`, `Plasma`) & projectile shot tracers
- **Blast Radius** — 3D danger rings & countdown timers for TNT, End Crystals & Respawn Anchors
- **FullBright** — Clean full brightness toggle
- **Custom Hand** — First-person hand X/Y/Z offset, scale & rotation tweaks
- **Aspect Ratio** — Custom stretch/cinematic aspect ratio
- **Hit Color** — Custom entity hurt tint color

</details>

<details>
<summary><b>✨ Cosmetics (10 modules)</b> — Click to expand</summary>

- **Wings** — Animated 3D glowing wings on yourself & friends
- **Cape** — Cloth-physics 3D cape (`8×14` mesh) with HD PNG/GIF & friend support
- **Orbit Pet** — Floating 3D companion orbited by plasma trails (`Snowflake`, `Star`, `Wisp`)
- **Footprints** — Dual-gradient ground ripples & rising sparks under steps
- **Jump Circles** — Expanding luminous dual-gradient rings & bloom waves on jump
- **Item Physics** — Realistic 3D rotation & ground-resting dropped items
- **China Hat** — Dual-theme gradient conical hat with luminous brim
- **Hit Particles** — 3D impact bursts (`Stars`, `Snowflakes`, `Wisps`, `Orbs`, golden crits)
- **Trails** — Smooth 3D ribbon & plasma orb movement trail behind player
- **Halo** — Floating dual-gradient halo & orbiting motes above head

</details>

<details>
<summary><b>🖥️ HUD (22 modules)</b> — Click to expand</summary>

- **Target HUD** — Combat target card (`Liquid Frost`, `Compact`, `Pulse` + Glass variant) with damage trail & armor
- **Watermark** — Client branding pill with FPS, ping, coordinates, time & server chips
- **Active Modules** — Animated sorted module list with flow-gradient caps
- **Toggle Sprint** — Persistent Sprint/Sneak toggle with HUD indicator
- **Scoreboard** — Custom frosted scoreboard with red score removal
- **Hotbar** — Frosted glass hotbar with smooth sliding selection & attack cooldown bar
- **Notifications** — Slide-in toast alerts for module toggles, configs & totem pops
- **Potions HUD** — Active status effects with icons, Roman numerals & low-duration blink
- **Armor HUD** — Vertical/horizontal armor durability bars & totem counter
- **Cooldowns HUD** — Live PvP item cooldowns (`Ender Pearl`, `Shield`, `Wind Charge`, `Chorus`, `Gapples`)
- **Consumables HUD** — Live inventory counts for Totems, Gapples, Pearls, XP, Crystals, Chorus, Wind Charges + Low HP glow
- **Combo & Graph** — Live FPS/CPS sparkline chart, PvP combo counter & hit reach
- **Armor Alert** — Pulsing HUD warning & chime when armor durability drops below threshold
- **Hit Sound** — Custom crisp synthesized/custom audio feedback on hits & crits
- **Media Player** — In-game audio player (`.mp3`, `.flac`, `.ogg`, `.wav`, etc.) with Dynamic Island / Card HUD & PvP triggers
- **Keystrokes** — Animated WASD / Space / LMB / RMB / CPS tiles
- **Crosshair** — Dynamic crosshair (`Cross`, `Dot`, `Circle`, `Corners`) with enemy highlight & cooldown bar
- **Compass HUD** — Top cardinal compass bar with World Waypoints & GPS Navigation markers
- **Keybinds HUD** — Compact list of bound modules & macros with live active status
- **Nearby Players** — Radar list of nearby players with live HP, distance, friends & direction arrows
- **Session Stats** — Live Kills, Deaths, K/D, Killstreak, Totem Pops & session timer
- **Shulker Peek** — Frosted glass hover preview for Shulker Boxes & Bundles inside inventories

</details>

<details>
<summary><b>🌍 World & Utility (13 modules)</b> — Click to expand</summary>

- **Custom Sky** — Custom sky gradients, aurora & twinkling stars
- **NoRender** — Disable hurt cam, blindness/darkness, nausea, powder snow, underwater overlay, weather & armor
- **Zoom** — Smooth animated camera zoom
- **FreeLook** — Free 360° camera rotation without turning player head
- **Camera Tweaks** — Custom F5 distance, smooth F5 zoom, Camera NoClip & strafe roll tilt
- **Waypoints** — Named world beacons + automatic Death Waypoint & auto-GPS
- **Particle World** — Ambient falling Snowflakes, Sakura, Hearts, Crystals & Fireflies
- **Light Volume** — Volumetric atmospheric lighting accents
- **Optimizer** — Multi-preset FPS booster, entity/particle/block-entity/armor culling, RAM cleanup & Auto Low-FPS Guard
- **Fake Player** — Spawn a local client-side dummy player to test Target ESP, NameTags & cosmetics
- **Damage Numbers** — Floating 3D damage popups with spring animation & crit styling
- **Custom Time** — Client-side world time override
- **Custom Fog** — Custom horizon fog color & distance

</details>

---

## 🛠️ Building from Source

Requirements: **Java 21 JDK** and internet access on first run (to cache Fabric / Minecraft dependencies).

```bash
git clone https://github.com/1231sdfc/frostvisuals.git
cd frostvisuals
gradle build
```

Or on Windows with the bundled local toolchain script:

```cmd
run-gradle.cmd build --offline
```

Output JARs will be generated in `build/libs/`:
- `frostvisuals-<version>.jar` (release mod JAR)
- `frostvisuals-<version>-sources.jar` (sources JAR)

---

<div align="center">
Made with ❄️ for the Minecraft PvP community · Licensed under <a href="LICENSE">GNU GPL-3.0</a> (Forks &amp; modified versions must stay open source)
</div>

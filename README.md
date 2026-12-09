# Douluo Dalu III: Legend of the Dragon King (Unofficial Fan Mod)

**English** | [简体中文](README_zh.md)

[![Build](https://github.com/ICFY0722/dragon-king-mc-mod/actions/workflows/build.yml/badge.svg)](https://github.com/ICFY0722/dragon-king-mc-mod/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-brightgreen)
![Fabric](https://img.shields.io/badge/Loader-Fabric-blue)

> **Unofficial Open-Source Fan Project / Intellectual Property Disclaimer**
>
> This is an **unofficial, non-commercial, open-source fan-made Minecraft mod** inspired by the webnovel *Douluo Dalu III: Legend of the Dragon King* (`《斗罗大陆Ⅲ：龙王传说》`). All rights to the original novel, characters, plotlines, and franchise trademarks belong to **Tang Jia San Shao (`唐家三少`)**, **Yuewen (`阅文集团`)**, and their respective rightsholders. Minecraft is a trademark of **Mojang AB / Microsoft Corporation**. This repository has no official affiliation with or endorsement from either entity.

---

## Requirements

| Component | Requirement |
|---|---|
| **Minecraft** | `1.20.1` |
| **Fabric Loader** | `>= 0.20.1` |
| **Fabric API** | `>= 0.92.12+1.20.1` (required in `mods/`) |
| **Java** | `17` or newer |
| **Bundled (Jar-in-Jar)** | `Pehkui 3.8.3` & `Player Animation Lib 1.0.2-rc1+1.20` (no separate install needed) |

---

## Key Features

- **Dual Martial Soul Systems (18 Active Skills)**
  - **Blue Silver Grass / Blue Silver Emperor (`9` skills `bs-1`..`bs-9`)**: crowd-control vines, Blue Silver Spikes, Golden Array, Overlord Armor, Nature Blessing, Blue Silver Emperor awakening (`rank` progression).
  - **Golden Dragon King Bloodline (`9` skills `dg-1`..`dg-9`)**: 18 progressive Bloodline Seals, Golden Dragon Claw, Tyrant Barrier, Berserk Halo, Dragon Wings, Cataclysm, and **Dragon God Transformation**.
- **26 Natural Spirit Beast Species & Ring Absorption**
  - Naturally spawning wild Spirit Beasts across forests, meadows, Extreme North ice plains, highlands, wetlands, caves, Deep Dark fringes, and deep oceans via custom habitat weights, initial chunk generation, and `SpiritBeastEcologySpawner` (strictly keeping urban sanctuaries safe).
  - Scaled from 10-year to 100k+ fierce beast tiers with custom 3D Java models, emissive masks, elemental auras, signature special attacks, and absorbable **Spirit Ring Orbs** + Spirit Souls (`Jin Yu`, `Tyrant Rex`, `Qiluo Tulip`, `Thunder Vine`, `Demon White Shark`).
- **Soul Bones, 1–4 Word Battle Armor, Mecha & Spirit Forging**
  - **9 Soul Bone types** across 7 slots (`HEAD`, `TORSO`, `LEFT_ARM`, `RIGHT_ARM`, `LEFT_LEG`, `RIGHT_LEG`, `EXTERNAL`), **4 tiers of Battle Armor** (`龙 / 龙月 / 龙月语 / 金龙月语`), and **3 tiers of Mecha** (Black, Red, Dragon King).
  - Interactive timing-based **Spirit Forging** anvil minigame, Blacksmith Rank progression, and **5 Tang Sect Arts** (`Xuan Tian Gong`, `Purple Demon Eyes`, `Mysterious Jade Hand`, `Ghost Shadow Step`, `Crane Capture`).
- **15+1 Chapter Story & Douluo Continent Worldgen**
  - Custom `douluo_continent` **World Preset** & standalone **Dimension** featuring **18 landmarks** (Aolai City, Donghai Academy, Shrek City, Sea God Lake, Star Dou Core, Ice-Fire Yin-Yang Well, Dragon Valley, Abyssal Rift, etc.), NPC dialogue quests, and interactive guidance HUD.
- **Custom GLSL Shaders & VFX**
  - 5 custom shader programs with additive bloom (`VfxBloomPipeline`), first-person sightline corridor protection, melee slash arcs, hit impact sparks, and standard/high VFX presets.

---

## Default Keybinds

| Key | Action | Modifier (`Shift + Key`) |
|---|---|---|
| `Z` / `X` / `C` / `V` | Cast Hotbar Soul Skill `1–4` | Cast counterpart system skill |
| `R` | Cast currently selected skill | — |
| `B` | Cycle selected skill | Switch Blue Silver / Golden Dragon system |
| `N` | Cast Tang Sect Art | Cycle unlocked Tang Sect Art |
| `M` | Open Martial Soul & Gear Panel | — |
| `U` | Open Story Chronicle & Landmark Map | — |
| `J` | Toggle Cultivation Meditation | — |
| `O` | Toggle Battle Armor Manifestation | — |
| `Y` | Summon / Cycle Contracted Spirit Soul | — |
| `G` | Reset player soul state | — |
| `H` | Toggle High / Standard VFX preset | — |
| `K` | Toggle Screen Shake | — |

---

## Quick Start & Commands

1. Install **Fabric Loader `>= 0.20.1`** and **Fabric API `>= 0.92.12+1.20.1`** for Minecraft `1.20.1`.
2. Drop `dragonking-<version>.jar` into `.minecraft/mods/`.
3. Select the **Douluo Continent** world preset on world creation, or open the **Story Chronicle (`U`)** to begin the age-6 Aolai City storyline / travel directly into the Douluo dimension.
4. Useful utility/admin commands under `/dragonking`:
   - `/dragonking` — Show command overview
   - `/dragonking training [true|false]` — Toggle training mode (unlocks preview access to all seals/skills)
   - `/dragonking story ...` / `/dragonking travel ...` — Inspect or jump to story chapters & landmarks
   - `/dragonking beast <species> [years]` / `/dragonking orb <tier>` — Summon Spirit Beasts or Spirit Ring Orbs (OP level 2)
   - `/dragonking rank <1..100>` / `/dragonking seal <0..18>` / `/dragonking armor <0..4>` — Adjust realm, seals, and Battle Armor (OP level 2)

---

## Building from Source & Testing

This project uses Loom split environment source sets:
- `src/main` — common gameplay, worldgen, entities, networking, server logic
- `src/client` — models, renderers, shaders, VFX, screens, keybinds
- `src/test` — headless verification entry points

```bash
# Requires JDK 17
./gradlew check build --no-daemon
```

Running `./gradlew check` automatically runs both headless verification suites:
- **`cameraCorridorSmokeTest`**: verifies first-person & third-person camera corridor occlusion safety across both High and Standard VFX presets.
- **`douluoWorldgenSmokeTest`**: verifies Douluo landmark biomes, urban sanctuary spawn protection, all 26 Spirit Beast spawn rules/placements, Spirit Ring serialization, landmark architecture, and story guidance.

On Windows PowerShell / CMD, replace `./gradlew` with `.\gradlew.bat`.

---

## License, Credits & Contributing

- **Code License**: [MIT License](LICENSE) — Copyright (c) 2026 ICFY.
- **Third-Party Notices**: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) (details bundled `playerAnimator`, `Pehkui`, `KanosConfig`, Fabric, and Mojang Mappings terms).
- **Asset Provenance**: [ASSET_CREDITS.md](ASSET_CREDITS.md).
- **Contributing & Security**: See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md).

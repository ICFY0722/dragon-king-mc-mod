# Douluo Dalu III: Legend of the Dragon King (`dragonking`)

**English** | [简体中文](README_zh.md)

[![CI](https://github.com/ICFY0722/dragon-king-mc-mod/actions/workflows/build.yml/badge.svg)](https://github.com/ICFY0722/dragon-king-mc-mod/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Minecraft 1.20.1](https://img.shields.io/badge/Minecraft-1.20.1-brightgreen.svg)](https://fabricmc.net/)
[![Fabric Loader](https://img.shields.io/badge/Loader-Fabric%200.20.1-blue.svg)](https://fabricmc.net/)
[![Java 17](https://img.shields.io/badge/Java-17-orange.svg)](https://adoptium.net/)

> Unofficial fan-made Fabric mod inspired by **《斗罗大陆Ⅲ：龙王传说》 (*Douluo Dalu III: Legend of the Dragon King*)** for **Minecraft 1.20.1**, featuring twin-soul combat, 18 soul skills, 26 natural-spawning Spirit Beasts, rhythmic Spirit Forging, 1–4 Word Battle Armor, 5 Spirit Souls, 7 Soul Bone slots, custom Bloom VFX shaders, and a 16-stage story adventure across 18 hand-crafted landmarks.

![Shrek City and Sea God Lake Panorama](docs/screenshots/01_shrek_seagod_lake.png)
*Aerial view over Shrek City courtyard, Sea God Lake, and the Golden Ancient Tree while wielding the Golden Dragon Spear in Four-Word Battle Armor「金龙月语」with 9 absorbed Spirit Rings.*

---

## Table of Contents

1. [Visual Showcase](#-visual-showcase)
2. [World Generation & 18 Landmarks](#-world-generation--18-landmarks)
3. [16-Stage Storyline Adventure](#-16-stage-storyline-adventure)
4. [Twin Martial Souls & 18 Soul Skills](#-twin-martial-souls--18-soul-skills)
5. [26 Spirit Beasts & Ring Hunting](#-26-spirit-beasts--ring-hunting)
6. [Spirit Forge, Blacksmithing & Battle Armor](#-spirit-forge-blacksmithing--battle-armor)
7. [Tang Sect Arts, Soul Bones, Spirit Souls & Artifacts](#-tang-sect-arts-soul-bones-spirit-souls--artifacts)
8. [Controls & Commands Reference](#-controls--commands-reference)
9. [Installation & Building from Source](#-installation--building-from-source)
10. [Disclaimer & Credits](#-disclaimer--credits)

---

## Visual Showcase

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/02_aolai_city.png" alt="Aolai City" />
      <br />
      <strong>Aolai City Awakening Hub</strong> — Tang Home, Mang Tian's smoking Smithy, and Red Mountain Academy at Chapter 1.
    </td>
    <td width="50%">
      <img src="docs/screenshots/03_spirit_beasts_star_dou.png" alt="Star Dou Forest Spirit Beasts" />
      <br />
      <strong>Star Dou Forest &amp; Lake of Life</strong> — 120k Azure Bull Python, 45k Dark Gold Bear, Emerald Swan, and a 100k crimson Spirit Ring orb.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/04_battle_armor_rings.png" alt="Four-Word Battle Armor and Spirit Rings" />
      <br />
      <strong>Golden Dragon Awakening &amp; 4-Word Battle Armor</strong> — Orbiting Spirit Rings, Golden Light Array, and live bloodline aura.
    </td>
    <td width="50%">
      <img src="docs/screenshots/05_combat_vfx.png" alt="Real-time Bloom Combat VFX" />
      <br />
      <strong>Real-Time Bloom VFX Combat</strong> — Casting high-tier Blue Silver &amp; Golden Dragon skills against constructs with live damage popups.
    </td>
  </tr>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/06_martial_soul_panel.png" alt="Martial Soul Panel" />
      <br />
      <strong>Martial Soul Panel (<code>M</code>)</strong> — 3D avatar with Spirit Soul projection, 9 ring slots, skill inspector, Soul Bones, and VFX controls.
    </td>
    <td width="50%">
      <img src="docs/screenshots/07_story_chronicle_map.png" alt="Story Chronicle and Map" />
      <br />
      <strong>Tang Wulin Chronicle &amp; Map (<code>U</code>)</strong> — Track all 16 chapters from age 6 to 25 and fast-travel between unlocked landmarks.
    </td>
  </tr>
  <tr>
    <td colspan="2" align="center">
      <img src="docs/screenshots/08_ice_fire_well.png" alt="Ice-Fire Yin-Yang Well" width="75%" />
      <br />
      <strong>Sunset Forest · Ice-Fire Yin-Yang Well</strong> — Twin thermal springs guarded by immortal herbs, shown with the Sea God Trident and full 9-ring HUD.
    </td>
  </tr>
</table>

---

## World Generation & 18 Landmarks

Select the **`Douluo Dalu III: Legend of the Dragon King`** (`dragonking:douluo_continent`) world type when creating a world (or set `level-type=dragonking\:douluo_continent` in `server.properties`).

The custom continent places **18 interconnected landmarks** linked by paved highways, bridges, and piers inside protected urban zones where hostile mob patrols and natural monsters cannot spawn:

| Region / Milestone | Landmarks (`travel` IDs) | Key Activities & NPCs |
| --- | --- | --- |
| **Aolai Starter Zone** | `aolai_city`, `red_mountain_academy`, `mang_tian_smithy` | Awakening ceremony, Tang parents, Lin Ximeng, Mang Tian forging apprenticeship |
| **Donghai Coastal Hub** | `donghai_city`, `donghai_academy`, `donghai_pagoda`, `donghai_forge_guild` | Class Zero with Wu Changkong & Gu Yue, Donghai Spirit Pagoda, Forge Guild promotions |
| **Shrek & Star Dou Core** | `shrek_city`, `sea_god_lake`, `tang_sect_hall`, `star_dou_forest` | Shrek Academy plaza, Sea God Pavilion & Golden Ancient Tree, Tang Sect Hall, Star Dou Lake of Life (`Di Tian`) |
| **Xingluo & Exploration** | `devil_island`, `xingluo_arena`, `ice_fire_well`, `ming_du_pagoda`, `dragon_valley` | Body Sect military training, Five Gods Arena, Ice-Fire Immortal Herbs, Mingdu Spirit Pagoda HQ, Dragon Valley |
| **Northern Frontline** | `blood_god_fortress`, `abyssal_rift` | Blood God Legion garrison, Abyssal Rift two-wave invasions, endgame Golden-Silver Dragon duel |

---

## 16-Stage Storyline Adventure

Craft the **Douluo Destiny Map** (`dragonking:story_chronicle`) or press **`U`** to open the Chronicle UI. You can start fresh from age 6 (`0.64x` body scale via Pehkui, growing dynamically through age 25!) or keep your existing cultivation while playing through the 16 stages:

| # | Age | Chapter Title | Milestone Landmark |
| --- | --- | --- | --- |
| 1 | 6 | Morning in Aolai & Awakening | `aolai_city` |
| 2 | 6 | Mang Tian's Forging Apprentice | `mang_tian_smithy` |
| 3 | 8 | Silver-Haired Sister & Farewell | `aolai_city` |
| 4 | 10 | Donghai Academy & Wu Changkong | `donghai_academy` |
| 5 | 11 | Ascension Platform & First Seal | `donghai_pagoda` |
| 6 | 13 | Tianhai League & Ye Xinglan | `shrek_city` |
| 7 | 14 | Devil's Archipelago · Body Sect Tempering | `devil_island` |
| 8 | 15 | Shrek Seven Monsters Reborn | `sea_god_lake` |
| 9 | 16 | Sunset Forest · Ice-Fire Well | `ice_fire_well` |
| 10 | 17 | Mingdu Spirit Pagoda Showdown | `ming_du_pagoda` |
| 11 | 19 | Fall of Shrek · Sea God Vow | `shrek_city` |
| 12 | 21 | Blood God Legion · Abyssal Breach | `blood_god_fortress` |
| 13 | 22 | Sea God Trident Inheritance | `sea_god_lake` |
| 14 | 23 | Golden Dragon Moon · Silver Scale | `sea_god_lake` |
| 15 | 24 | Far North Finale · Eternal Ice Seal | `abyssal_rift` |
| 16 | 25 | Epilogue · Twin Dragons Reborn | `sea_god_lake` |

---

## Twin Martial Souls & 18 Soul Skills

Players cultivate two complementary martial systems simultaneously:
- **Soul Power (Ranks 1–99)** across 9 Spirit Ring slots, Spirit Cores (`1–3`, including Dragon Core), and **Spiritual Realms** up to Spirit God Realm.
- **Golden Dragon Bloodline (`18 Seals`)**, each seal requiring increasing breakthrough power — mitigated by **Ice-Fire Immortal Herbs**, **Millennium Whale Glue**, or **Life Gold**.

### Golden Blue Silver Grass (`bs-1` to `bs-9`)

| Slot | Skill Name | Canonical Ring Tier | Combat Role & Effects |
| --- | --- | --- | --- |
| 1 (`bs-1`) | **Entangle** (*缠绕*) | 100k Crimson | Ranged AoE vine snare (`14m`, inflicts *Entangled*) |
| 2 (`bs-2`) | **Blue Silver Spike Array** (*蓝银突刺阵*) | 100k Crimson | Spawns crystalline Blue Silver spikes (`Paralysis`) |
| 3 (`bs-3`) | **Blue Silver Golden Array** (*蓝银金光阵*) | 100k Crimson | 5s expanding Golden Light Domain (`7m`, *Dragon Rend*) |
| 4 (`bs-4`) | **Blue Silver Tyrant Transformation** (*蓝银霸王变*) | 100k Crimson | 10s *Strength* + Overlord burst (`9.5` base damage) |
| 5 (`bs-5`) | **Child of Nature** (*自然之子*) | Green Gold | 6s Nature blessing & crowd-control *Entangled* aura |
| 6 (`bs-6`) | **Devour Heaven and Earth** (*吞食天地*) | Orange Gold | Life-drain & *Weakness* suppression field (`8m`) |
| 7 (`bs-7`) | **Blue Silver True Form** (*蓝银真身*) | Orange Gold | 15s Martial Soul True Body transformation & sustained domain |
| 8 (`bs-8`) | **Beautiful Silk Life Concerto** (*绮罗生命协奏*) | Orange Gold | High-damage radiant life-resonance AoE (`23.0` scaled damage) |
| 9 (`bs-9`) | **Blue Emperor Thunder Prison / Thunder God's Whip** (*蓝皇森罗雷狱*) | Orange Gold | Ultimate lightning prison (`16m` range, massive *Paralysis* burst) |

### Golden Dragon King Bloodline (`dg-1` to `dg-9`)

| Slot | Required Seal | Skill Name | Combat Role & Effects |
| --- | --- | --- | --- |
| 1 (`dg-1`) | Seal 1 | **Golden Dragon Body · Golden Dragon Claw** (*黄金龙爪*) | Piercing melee cleave (`10m` lunge, *Dragon Rend*) |
| 2 (`dg-2`) | Seal 2 | **Golden Dragon Tyrant Body** (*金龙霸体*) | 6s *Resistance* super-armor state |
| 3 (`dg-3`) | Seal 4 | **Golden Dragon Roar** (*黄金龙吼*) | Shockwave cone inflicting *Paralysis* (`9m`) |
| 4 (`dg-4`) | Seal 6 | **Golden Dragon Berserk Domain** (*金龙狂暴领域*) | 12s Bloodline overdrive & *Strength* aura |
| 5 (`dg-5`) | Seal 8 | **Golden Dragon Shockburst** (*金龙震爆*) | Close-range explosive eruption (*Dragon Rend* for 5s) |
| 6 (`dg-6`) | Seal 10 | **Prison-Breaker · Blood Dragon** (*金龙镇狱杀*) | Heavy bloodline execution strike |
| 7 (`dg-7`) | Seal 13 | **True Golden Dragon Body** (*黄金真龙体*) | 14s *Regeneration* + colossal Golden Dragon aura |
| 8 (`dg-8`) | Seal 15 | **Golden Dragon Cascade** (*黄金龙瀑*) | 8s sweeping Golden Dragon cascade & *Resistance* |
| 9 (`dg-9`) | Seal 17 | **Dragon Emperor Forbidden Art: World-Sunder** (*龙皇禁法·破界寂灭*) | Supreme bloodline finisher (`14m`, massive burst) |

> **Dual Fusion — Dragon God Transformation:** At Seal 18 & Chapter 14 (refining the **Silver Dragon Scale** / facing Gu Yuena), unlock Silver Dragon 7-Element Resonance and trigger the **Golden-Silver Dragon God Transformation** combo!

---

## 26 Spirit Beasts & Ring Hunting

Spirit Beasts dynamically populate matching biomes via `SpiritBeastEcologySpawner`, scaling in size (Pehkui), stats, BossBars, and dropped **Spirit Ring Orbs** (`10` years up to `999,999` years) alongside **Beast Soul Crystals**, **Raw Star Mithril**, and **Raw Astral Titanium**:

- **Forests, Jungles & Star Dou:** Mandala Serpent (*曼陀罗蛇*), Man-Faced Spider (*人面魔蛛*), Thunder Vine (*雷鸣阎狱藤*), Dark Gold Bear (*暗金恐爪熊*), Nether Wolf (*幽冥魔狼*), Earth King Scorpion (*大地之王*), Emerald Falcon (*疾风魔雕*), Blood Bat (*血红魔蝠*), Shadow Evil Tiger (*暗魔邪神虎*), Crested Phoenix Serpent (*凤尾鸡冠蛇*), Demon-Eye Evil Tree (*妖眼魔树*), Thousand-Ton Emperor Ant (*千钧蚁皇*), Emerald Swan (*翡翠天鹅*), Titan Ape (*泰坦巨猿*), Azure Bull Python (*天青牛蟒*), Verdant Kirin (*翡翠瑞兽·碧灵兽*)
- **Oceans & Coastal Waters:** Demon White Shark (*魔魂大白鲨*), Evil Orca King (*邪魔虎鲸王*)
- **Far North & High Peaks:** Frost Rhino (*冰霜魔犀*), Ice Jade Scorpion (*冰碧蝎*), Titan Snow Demon (*泰坦雪魔王*), Arctic Spirit Silkworm (*天梦冰蚕*), Golden Saint Tiger (*黄金圣虎*), Golden Crocodile Sovereign (*金鳄王*)
- **Caves, Volcanic & Rare:** Crimson Wyrm (*赤王亚龙*), Three-Headed Crimson Mastiff (*三头赤魔獒*)

**Ascension Platform Trials (`/dragonking trial start <1..6>` or `Spirit Trial Totem`)** summon timed waves of beasts to earn **Ascension Energy** for upgrading existing Spirit Rings directly from the Martial Soul Panel (`M`)!

---

## Spirit Forge, Blacksmithing & Battle Armor

Craft and place a **Spirit Forge (`dragonking:spirit_forge`)** and wield a **Forging Hammer** (`百锻精铁锤` or `天锻龙纹锤`) to advance from **Rank 1 Blacksmith** to **Rank 9 Divine Craftsman**:

1. **Rhythmic Sweet-Zone Forging:** Time your hammer strikes (`Space` or click) when the cursor crosses the glowing golden center zone to trigger **Chaos Wind Hammer (乱披风锤法)** chain combos up to 81 hits for bonus progress and extra ingots.
2. **Four Forging Tiers & Battle Armor Progression:**
   - **Thousand-Forged (`千锻`)**: *Deep Silver* + *Beast Soul Crystal* → **1-Word Battle Armor「龙」**
   - **Spirit-Forged (`灵锻`)**: *Star Mithril / Fine Gold* + *Beast Soul Crystal* → **2-Word Battle Armor「龙月」**
   - **Soul-Forged (`魂锻`)**: *Astral Titanium / Meteor Iron* + *Dragon Seal Crystal* (or twin alloys → *Living Soul Alloy*) → **3-Word Battle Armor「龙月语」**
   - **Heaven-Forged (`天锻`)**: *Living Soul Alloy* + *Life Gold / Dragon Seal Crystal / Spirit Ring Core* at **Rank 90 + Spirit Domain Realm**. Survive the **7-Color Heaven Tribulation**, engrave a custom Battle Armor name (up to 12 chars), and awaken a living trait: *Dragon Resonance*, *Living Guard*, *Soul Sharpness*, or *Thunder Spirit* → **4-Word Battle Armor「金龙月语」** (includes flight + autonomous fatal-blow guard!).
3. **Battle Armor Vault (`O`) & Mecha Cores:** Store full armor sets inside your Soul Core vault (`O` manifests/recalls instantly) and pair with **Black**, **Red**, or **Dragon King God-Tier Mecha Cores**.

---

## Tang Sect Arts, Soul Bones, Spirit Souls & Artifacts

- **5 Tang Sect Arts (`N` / `Shift+N`):**
  - *Xuan Tian Gong* (Rank 1 — accelerates Soul Power regen & `+18%` Hidden Weapon damage)
  - *Mysterious Jade Hand* (Rank 5 — toggle defensive palm hardening)
  - *Purple Demon Eyes* (Rank 12 — mental shock & detection)
  - *Ghost Shadow Step* (Rank 20 — high-speed combat dash)
  - *Crane Capture* (Rank 28 — kinetic pull/control)
- **Tang Sect Hidden Weapons:** *Rain of Pear Blossoms* (`暴雨梨花针`) & single-use *Buddha Fury Tang Lotus* (`佛怒唐莲`).
- **7 Soul Bone Slots (6 Core + Outer Soul Bone):** Including *Wisdom Skull*, *Mountain Dragon King Torso*, *Frost Torso*, *Dragon Right Arm*, *Titan Left Arm*, *Shadow Right Leg*, *Nether Left Leg*, and iconic Outer Soul Bones (*Eight Spider Lances* & *Dark Gold Terror Claws*).
- **5 Spirit Souls (`Y`):** *Jin Yu* (`金光`), *Tyrant Rex* (`霸王龙`), *Qiluo Tulip* (`绮罗郁金香`), *Thunder Vine* (`雷鸣阎狱藤`), and *Demon White Shark* (`魔魂大白鲨`).
- **Super Divine Weapons:** *Golden Dragon Spear* (absorbs/purifies *Evil Soul Cores* held in offhand), *Silver Dragon Spear*, *Qingtian Spear*, and *Sea God Trident* (`Shift+Right-Click` switches across **Golden Thirteen Styles** stances 1, 2, 3, and 13; `+20%` Blue Silver & Thunder damage!).

---

## Controls & Commands Reference

### Default Keybindings

| Key | Action | Modifier |
| --- | --- | --- |
| `Z` / `X` / `C` / `V` | Cast Hotbar Soul Skills 1–4 | Hold `Shift` to cast counterpart Golden Dragon / Blue Silver skill |
| `R` | Cast currently selected Soul Skill | — |
| `B` | Cycle selected Soul Skill | `Shift + B`: Switch between Blue Silver / Golden Dragon systems |
| `N` | Cast selected Tang Sect Art | `Shift + N`: Cycle unlocked Tang Sect Arts |
| `M` | Open Martial Soul Cultivation Panel | — |
| `U` | Open Douluo Story Chronicle & Continent Map | — |
| `O` | Manifest / Recall Battle Armor Vault | — |
| `Y` | Summon / Cycle Spirit Soul | — |
| `J` | Begin / Stop Xuan Tian Meditation | — |
| `G` | Quick reset cooldowns (Training Mode) | — |
| `H` | Toggle VFX Preset (`High` / `Standard`) | — |
| `K` | Toggle Camera Shake (`On` / `Off`) | — |

### Operator & Player Commands (`/dragonking ...`)

Run `/dragonking` in-game for syntax help. Key commands include:
- **Progression:** `awaken [true|false]`, `rank <1..99>`, `seal <0..18>`, `spiritpower <0..20000>`, `core <0..3>`, `ascension <amount>`, `blacksmith <1..9>`, `silver <true|false>`, `training <true|false>`, `reset`
- **Rings & Gear:** `ring <1..9> <years> [tier] [thunder <true|false>]`, `clearrings`, `orb <years> [tier]`, `armor <0..4>`, `spear`, `bone <type|clear>`, `spirit [none|jin_yu|tyrant_rex|qiluo_tulip|thunder_vine|demon_white_shark]`
- **World, Story & Combat:** `story [start|reset|chapter <1..16>]`, `travel <landmark_id>`, `trial <start <1..6>|stop>`, `breach`, `dummy`, `shrine <awakening|altar>`, `beast <species> [years]`, `summon_hostile <evil_soul_master|abyssal_fiend>`

---

## Installation & Building from Source

### For Players

1. Install **Minecraft 1.20.1** with **Fabric Loader 0.20.1+** and **Fabric API (`0.92.12+1.20.1`)** on **Java 17**.
2. Download `dragonking-0.1.0.jar` from [GitHub Releases](https://github.com/ICFY0722/dragon-king-mc-mod/releases) and place it in `.minecraft/mods/` (both `playerAnimator` and `Pehkui` + `KanosConfig` are already bundled via Jar-in-Jar — do not install conflicting versions).
3. When creating a new world, choose **World Type → `Douluo Dalu III: Legend of the Dragon King`** (or set `level-type=dragonking\:douluo_continent` on dedicated servers).

### For Developers

```bash
git clone https://github.com/ICFY0722/dragon-king-mc-mod.git
cd dragon-king-mc-mod

# Run unit tests, worldgen & camera smoke tests, and build mod JARs:
./gradlew clean check build        # Linux / macOS
.\gradlew.bat clean check build    # Windows PowerShell

# Launch local Fabric dev client or server:
.\gradlew.bat runClient
.\gradlew.bat runServer
```

- Built artifacts are output to `build/libs/dragonking-0.1.0.jar`.
- Automated checks in `check` include `test`, `cameraCorridorSmokeTest`, and `douluoWorldgenSmokeTest`.

---

## Disclaimer & Credits

- **License:** Original source code and mod assets in this repository are licensed under the [MIT License](LICENSE).
- **Third-Party Bundled Libraries:** Bundles MIT-licensed `player-animation-lib-fabric` (`1.0.2-rc1+1.20`), `Pehkui` (`3.7.8+1.14.4-1.20.1`), and `KanosConfig` (`0.4.1`). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [ASSET_CREDITS.md](ASSET_CREDITS.md).
- **IP Notice:** *Douluo Dalu* (*Soul Land*) / *Legend of the Dragon King* (*龙王传说*), its characters, Spirit Beasts, and world lore are the intellectual property of their respective copyright holders (Tang Jia San Shao / China Literature). This is a **non-commercial, unofficial fan project** with no affiliation or endorsement.

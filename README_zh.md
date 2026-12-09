# 《斗罗大陆Ⅲ：龙王传说》Minecraft 模组（非官方开源同人版）

[English](README.md) | **简体中文**

[![Build](https://github.com/ICFY0722/dragon-king-mc-mod/actions/workflows/build.yml/badge.svg)](https://github.com/ICFY0722/dragon-king-mc-mod/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-brightgreen)
![Fabric](https://img.shields.io/badge/Loader-Fabric-blue)

> **非官方开源同人声明 / 知识产权声明**
>
> 本项目为基于小说《斗罗大陆Ⅲ：龙王传说》开发的**非商业、非官方开源粉丝同人 Minecraft 模组**。原著小说、角色名称、剧情体系与相关商标版权均归**唐家三少**、**阅文集团**及原权利人所有；Minecraft 归 **Mojang AB / Microsoft Corporation** 所有。本项目与任何官方版权方无隶属或授权关系，严禁用于商业用途。

---

## 运行前置条件

| 组件 | 版本要求 |
|---|---|
| **Minecraft** | `1.20.1` |
| **Fabric Loader** | `>= 0.20.1` |
| **Fabric API** | `>= 0.92.12+1.20.1`（需手动放入 `mods/`） |
| **Java** | `17` 及以上 |
| **内置依赖（已打包）** | `Pehkui 3.8.3` 与 `Player Animation Lib 1.0.2-rc1+1.20`（无需单独下载） |

---

## 核心玩法特性

- **双生武魂与 18 项主动魂技**
  - **蓝银草 / 蓝银皇（`bs-1`–`bs-9`）**：缠绕、蓝银突刺阵、金色阵域、霸王铠甲、自然庇佑及蓝银皇觉醒。
  - **金龙王血脉（`dg-1`–`dg-9`）**：18 道血脉封印逐步解锁、黄金龙爪、狂暴光环、真龙双翼、灭世龙劫与**龙神变**。
- **26 种自然生成魂兽与魂环吸收**
  - 覆盖森林、草甸、极北冰原、高地、湿地、洞穴、深暗边缘与深海等群系，具备区块初生填充与动态野外生态刷新（`SpiritBeastEcologySpawner`），同时严格保护主城安全区。
  - 十年至凶兽（十万年/十万年以上）分级体型缩放、独立 3D 模型与发光蒙版、元素灵压光环、专属特技与魂环光球吸收、五大魂灵契约。
- **魂骨、1–4 字斗铠、机甲、锻造与唐门绝学**
  - 7 部位 9 类魂骨、一字至四字斗铠（`龙 / 龙月 / 龙月语 / 金龙月语`）、黑级/红级/龙王级机甲、节奏判定打铁锻造（百锻至天锻）以及玄天功等 5 项唐门绝学。
- **15+1 章主线剧情与斗罗大陆世界**
  - 提供独立世界预设与维度 `douluo_continent`，自动生成 **18 处斗罗地标**（傲来城、东海学院、史莱克城、海神湖、星斗核心、冰火两仪眼、龙谷、深渊裂隙等）及 NPC 剧情交互。
- **自定义着色器与全链路视觉特效**
  - 5 套自定义 GLSL 着色器与泛光管线（`VfxBloomPipeline`）、第一人称准心防遮挡保护、挥砍光弧、命中爆发火花与标准/高特效实时切换。

---

## 默认按键一览

| 按键 | 主功能 | 组合键（`Shift + 按键`） |
|---|---|---|
| `Z` / `X` / `C` / `V` | 释放快捷栏魂技 `1–4` | 释放另一体系对应魂技 |
| `R` | 释放当前选中魂技 | — |
| `B` | 切换选中魂技 | 切换蓝银皇 / 金龙王武魂 |
| `N` | 施放唐门绝学 | 切换已解锁唐门绝学 |
| `M` | 打开武魂与装备修炼面板 | — |
| `U` | 打开斗罗剧情志与地标地图 | — |
| `J` | 开启 / 关闭打坐冥想 | — |
| `O` | 显化 / 收起斗铠 | — |
| `Y` | 召唤 / 切换魂灵 | — |
| `G` | 重置当前武魂状态 | — |
| `H` | 切换高特效 / 标准特效 | — |
| `K` | 开关屏幕震动 | — |

---

## 快速游玩与常用指令

1. 为 Minecraft `1.20.1` 安装 **Fabric Loader `>= 0.20.1`** 与 **Fabric API `>= 0.92.12+1.20.1`**。
2. 将构建好的 `dragonking-<version>.jar` 放入 `.minecraft/mods/` 目录。
3. 新建存档时可选择 **斗罗大陆（Douluo Continent）** 世界预设，或进入游戏后按 `U` 打开剧情志，点击“重历完整人生”或“保留修为跳转斗罗大陆”。
4. 常用测试与管理员指令（`/dragonking`）：
   - `/dragonking`：查看指令帮助
   - `/dragonking training [true|false]`：开关训练体验模式（解锁全部封印/魂技预览）
   - `/dragonking story ...` / `/dragonking travel ...`：查看、跳转剧情章节与地标
   - `/dragonking beast <species> [years]` / `/dragonking orb <tier>`：生成指定魂兽或魂环（需 OP 权限）
   - `/dragonking rank <1..100>` / `/dragonking seal <0..18>` / `/dragonking armor <0..4>`：设置魂力等级、血脉封印与斗铠阶位（需 OP 权限）

---

## 本地编译与自动化测试

项目采用 Fabric Loom 分离源码集架构：
- `src/main`：核心玩法、实体生态、世界生成、网络同步与服务端逻辑
- `src/client`：客户端模型、渲染器、GLSL 着色器、粒子特效与界面 HUD
- `src/test`：无头自动化冒烟测试入口

```bash
# 需要 JDK 17
# Windows:
.\gradlew.bat check build --no-daemon

# Linux / macOS:
./gradlew check build --no-daemon
```

执行 `check` 将自动运行两套无头验证：
- **`cameraCorridorSmokeTest`**：检验高/标准两档特效及第一/第三人称视角下摄像机视野通道不被特效遮挡；
- **`douluoWorldgenSmokeTest`**：检验斗罗 18 处地标地形、主城安全区防刷怪规则、全 26 种魂兽生成条件、魂环序列化与剧情指引分支。

---

## 开源协议与致谢

- **代码许可证**：[MIT License](LICENSE) — Copyright (c) 2026 ICFY
- **第三方声明**：[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
- **资产来源登记**：[ASSET_CREDITS.md](ASSET_CREDITS.md)
- **贡献与安全反馈**：见 [CONTRIBUTING.md](CONTRIBUTING.md) 与 [SECURITY.md](SECURITY.md)

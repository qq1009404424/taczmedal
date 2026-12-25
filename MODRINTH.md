# TaczMedal

> Wear WW2 hero medals, complete gun-specific quests, and unlock real gun attribute bonuses powered by TaczAttributeAdd.

**Minecraft:** 1.20.1 · **Mod Loader:** Forge (47.x)

---

## Overview

TaczMedal adds 7 hero medals based on famous World War II soldiers, one for each TACZ gun type:

| Medal | Gun Type |
| --- | --- |
| Patton's Medal | Pistol |
| Häyhä's Medal | Rifle |
| Puller's Medal | Shotgun |
| Zaitsev's Medal | Sniper |
| Skorzeny's Medal | SMG |
| Basilone's Medal | LMG |
| Murphy's Medal | Launcher |

Each medal is a Curios accessory with **4 common quests + 3 exclusive quests**. Complete them while using the matching gun type to permanently unlock attribute bonuses such as damage, magazine capacity, armor penetration, reload speed, headshot multiplier and more.

Finish **every** enabled quest on a medal to unlock its hidden rewards:

- Forced automatic fire mode (only when the gun cannot switch to AUTO and is currently semi-auto)
- Chance to not consume ammo (base 20%, +1% per Luck point, max 90%)
- +50% movement speed while holding a gun
- Epic purple name color + enchantment glint

## Ultimate Medal

Craft it from **7 fully-completed medals + 1 Basic Medal + 1 Dragon Egg**. It grants huge all-gun bonuses:

- +100% all gun damage · +100% magazine capacity · +40% armor penetration
- +70% reload speed · +60% headshot multiplier · +50% move speed
- -100% recoil · +40% fire rate · +50% effective range · +1 bullet per shot
- Every hit counts as a headshot · forced automatic mode · 90% chance to not consume ammo
- **Melee penalty (configurable):** -99% attack damage and -99% attack speed

All values and toggles can be edited in the server config file.

## Getting Started

1. Craft a **Basic Medal**:

```
Diamond | Iron Ingot | Diamond
Iron Ingot | Nether Star | Iron Ingot
Diamond | Iron Ingot | Diamond
```

2. **Right-click** the Basic Medal to convert it into a hero medal (prioritizes unowned types; hold any TACZ gun in your other hand to deterministically convert into that gun's medal!). Any 2 hero medals can also be crafted back into 1 Basic Medal.
3. Equip it in the Curios **medal** slot (only one medal at a time).
4. Hold the matching gun type and complete quests — progress is saved on the medal item itself, with Toast popups, sounds, and vanilla Advancements.
5. When every quest is done, combine all 7 completed medals with a Basic Medal and a Dragon Egg to craft “Not the Gun God!”.

## HUD, Integration & Quality of Life

- Customizable quest HUD: configurable corner anchor, offset, scale, opacity, live streak/window countdown badges, and `\` hotkey toggle.
- Scope distance HUD: `Target distance: xxm` and `Advantage range: xxm` with block occlusion and 20Hz client-tick caching.
- Optional JEI integration (conversion recipe category & item info pages) and Touhou Little Maid support (including owner action-bar notifications).
- Modpack-friendly: Datapack quest JSON overrides (`data/<namespace>/taczmedal/quests/*.json`, auto-synced) and Forge/KubeJS events (`MedalQuestProgressEvent`, `MedalQuestCompleteEvent`, `MedalAllQuestsCompleteEvent`).

## Commands

- `/taczmedal complete [player]` (OP, permission level 2): instantly complete all enabled quests on the target player’s equipped medal.
- `/taczmedal reload` (OP, permission level 2): immediately refresh medal attributes for all online players and loaded maids.

## Configuration

### `<world>/serverconfig/taczmedal-server.toml` (auto-synced to clients)

- `[general]`: targeted offhand conversion, anti-duplicate pity, maid owner alerts
- Per-medal and per-quest toggles, target values and rewards
- `[hidden]` section: hero medal hidden reward toggles and values
- `[master]` section: all ultimate-medal attributes, special effect toggles, and the melee penalty (`melee_penalty_enabled`, `attack_damage_penalty`, `attack_speed_penalty`)

### `config/taczmedal-client.toml`

- `[hud]`: `medalHudEnabled`, `hudAnchor`, `hudOffsetX`, `hudOffsetY`, `hudScale`, `hudBgAlpha`, `rangeDisplayEnabled`
- `[feedback]`: `toastEnabled`, `soundEnabled`

## Dependencies

Required:

- [TACZ — Timeless and Classics Zero](https://github.com/MCModderAnchor/TACZ) 1.1.6 – 1.1.7
- [Curios API](https://github.com/TheIllusiveC4/Curios) 5.11.0 – 5.14.1
- [TaczAttributeAdd](https://github.com/xlxyvergil/TaczAttributeAdd)

Optional:

- JEI (conversion recipe category & info pages)
- Touhou Little Maid (maid medal & owner alert support)

## Screenshots

*Add screenshots in the Modrinth gallery.*

---

## 中文简介

**TaczMedal（TACZ 勋章）** 为 1.20.1 Forge 添加了 7 枚二战英雄勋章（手枪/步枪/霰弹枪/狙击枪/冲锋枪/轻机枪/发射器）。佩戴勋章并使用对应枪械完成任务，即可解锁 TaczAttributeAdd 属性加成；全部完成还能激活隐藏奖励（强制自动模式、概率不耗弹、持枪移速 +50%）。

- 基础勋章：钻石×4 + 铁锭×4 + 下界之星合成；右键防重复随机转换，另一只手持对应枪械右键**必定定向转换**，任意 2 枚英雄勋章可重铸为基础勋章
- 终极勋章“我不是枪神！”：7 枚全部完成的勋章 + 基础勋章 + 龙蛋合成，提供全枪械大额加成（全部可配置）
- 可定制任务 HUD（四角锚点/偏移/缩放/透明度、`\` 开关、实时连中/连杀进度）、20Hz 缓存防透视开镜测距、任务完成 Toast 弹窗/音效与原版进度
- 可选 JEI 联动、车万女仆佩戴与主人提示、Datapack JSON 自定义任务与 Forge/KubeJS 事件钩子
- OP 命令 `/taczmedal complete [玩家]` 一键完成全部任务、`/taczmedal reload` 刷新全服勋章属性

所有任务目标、奖励与隐藏/终极效果均可在 `<存档目录>/serverconfig/taczmedal-server.toml` 中调整（多人自动同步）。

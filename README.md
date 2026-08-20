# TaczMedal

> **中文说明:** [README_CN.md](README_CN.md)

A Minecraft 1.20.1 Forge mod: wear WW2 hero medals, complete quests with the matching gun type, and unlock real gun attribute bonuses powered by TaczAttributeAdd.

## Features

- 7 WW2 hero medals (Pistol / Rifle / Shotgun / Sniper / SMG / LMG / Launcher), each with 4 common quests + 2~3 exclusive quests.
- Right-click a Basic Medal to convert it into a random hero medal.
- Completing every quest unlocks hidden rewards; the medal name changes color and the icon gets an enchantment glint.
- Ultimate medal “I’m Not the Gun God!”: crafted from 7 fully-completed medals, granting huge all-gun bonuses.
- Left-top quest HUD with medal status and live quest progress, toggleable with a hotkey.
- Scope HUD shows “Target distance / Advantage range”.
- Touhou Little Maid support: maids can wear medals and complete quests too.
- Every number (quest targets, rewards, hidden effects) is configurable.

## Requirements

| Dependency | Version |
| --- | --- |
| Minecraft | 1.20.1 |
| Forge | 47.4.x |
| TACZ (Timeless and Classics Zero) | 1.1.7 (compatible with 1.16 ~ 1.1.7) |
| Curios API | 5.14.1 (compatible with 5.11.0 ~ 5.14.1) |
| TaczAttributeAdd | version matching TACZ 1.1.7 |

## Installation

1. Install Forge 1.20.1 and launch once to create the `mods` folder.
2. Put `taczmedal-0.1.0.jar` and the dependencies above into `.minecraft/versions/<version>/mods`.
3. Launch the game. All medals are available in the “TACZ Medals” creative tab.

## Obtaining Medals

### Basic Medal (crafting material)

Shaped recipe:

```
Diamond  Iron Ingot  Diamond
Iron Ingot  Nether Star  Iron Ingot
Diamond  Iron Ingot  Diamond
```

Right-click a Basic Medal to consume 1 and convert it into a **random hero medal**.

### Hero Medals

| Medal | Gun Type | Hero |
| --- | --- | --- |
| Patton Medal | Pistol | Patton |
| Hayes Medal | Rifle | Hayes |
| Puller Medal | Shotgun | Puller |
| Zaytsev Medal | Sniper | Zaytsev |
| Skorzeny Medal | SMG | Skorzeny |
| Basilone Medal | LMG | Basilone |
| Murphy Medal | Launcher | Murphy |

Hero medals are Curios accessories worn in the **medal** slot (only one medal at a time, for players and maids alike).

### “I’m Not the Gun God!” (Ultimate Medal)

3×3 shaped recipe: **7 fully-completed hero medals + 1 Basic Medal + 1 Dragon Egg**:

```
Patton   Hayes    Puller
Zaytsev  Dragon Egg  Skorzeny
Basilone Basic Medal Murphy
```

The ultimate medal has no quests; it grants fixed bonuses directly.

## Quest System

Quest progress is stored in the medal’s NBT, so progress stays with the item. Completing a quest shows “Attributes unlocked” in chat.

### Common Quests (all medals, different numbers per gun type)

| Quest | Condition | Reward Attribute |
| --- | --- | --- |
| No Shot Wasted | Hit targets N times with the matching gun | +N% matching gun damage |
| Full Firepower | Fire the matching gun N times | +N% magazine capacity |
| Hunting Time | Kill N targets with the matching gun | +N armor penetration |
| Fluid Reload | Reload the matching gun N times | +N% reload speed |

Default values:

| Gun Type | Hits | Fires | Kills | Reloads |
| --- | --- | --- | --- | --- |
| Pistol | 150 | 300 | 60 | 20 |
| Rifle | 200 | 700 | 60 | 15 |
| Shotgun | 80 | 150 | 60 | 30 |
| Sniper | 60 | 120 | 30 | 20 |
| SMG | 250 | 600 | 60 | 30 |
| LMG | 400 | 1200 | 80 | 30 |
| Launcher | 15 | 25 | 25 | 20 |

### Exclusive Quests

| Medal | Quest | Condition | Reward |
| --- | --- | --- | --- |
| Patton (Pistol) | One Shot Dignity | 50 pistol headshot kills | +20% pistol damage |
| Patton (Pistol) | Iron-blood Veteran | 20 pistol kills at low HP | +30% move speed while holding gun |
| Patton (Pistol) | Decisive Raid | 15 double kills within 3s | +30% headshot multiplier |
| Hayes (Rifle) | Bolt Rhythm | 200 hits in semi-auto mode | +20% effective range |
| Hayes (Rifle) | Snow Hunter | 50 rifle kills beyond 30m | +30% magazine capacity |
| Hayes (Rifle) | White Death | 100 rifle kills without aiming | +20% rifle damage |
| Puller (Shotgun) | Two Birds One Shot | 20 single-shot double kills | +20% shotgun damage |
| Puller (Shotgun) | Trench Clearance | 50 shotgun kills within 5m | +10% armor penetration |
| Puller (Shotgun) | Leading Charge | 200 shotgun hits while moving | +30% move speed while holding gun |
| Zaytsev (Sniper) | Rubble Duel | 30 sniper kills beyond 70m | +50% sniper damage |
| Zaytsev (Sniper) | One Shot One Kill | 30 first-shot kills | +30% headshot multiplier |
| Zaytsev (Sniper) | Steady Breath | 40 kills while scoped | +20% effective range |
| Skorzeny (SMG) | Eagle Nest Raid | 15 double kills within 3s | +20% SMG damage |
| Skorzeny (SMG) | Lightning Maneuver | 300 SMG hits while moving | +30% move speed while holding gun |
| Skorzeny (SMG) | Behind Enemy Lines | 20 kills within 3s of reloading | +20% reload speed |
| Basilone (LMG) | Night on Guadalcanal | 1 streak of 100 hits without reloading | +20% magazine capacity |
| Basilone (LMG) | Belt of Fury | 15 streaks of 4 kills without reloading | +20% LMG damage |
| Basilone (LMG) | Hold the Line | 10 rounds of 5 kills in 10s | -40% recoil |
| Murphy (Launcher) | Three Kills One Shell | 10 single-explosion triple kills | +80% launcher damage |
| Murphy (Launcher) | Burning Deck | 10 launcher kills at low HP | +30% explosion damage |
| Murphy (Launcher) | One-Man Army | 15 kills beyond 30m by explosion | +30% explosion radius |

### Hidden Rewards

Unlocked when every quest on a medal is completed (shown in gold on the tooltip):

- Forced automatic fire mode (only when the gun cannot switch to AUTO and is currently semi-auto)
- Chance to not consume ammo: base 20%, +1% per Luck point, max 90%
- +50% movement speed while holding a gun

When fully completed, the medal name turns into enchanted-golden-apple color with an enchantment glint.

### “I’m Not the Gun God!” Effects

- +100% all gun damage · +100% magazine capacity · +40% armor penetration
- +70% reload speed · +60% headshot multiplier · +50% move speed
- -100% recoil (target multiplier 0.01) · +40% fire rate · +50% effective range · +1 bullet per shot
- Every hit counts as a headshot · forced automatic mode · 90% chance to not consume ammo
- Melee penalty (default): -99% attack damage and -99% attack speed (configurable)

All values can be changed in the `[master]` section of `config/taczmedal.toml`.

## HUD & Hotkeys

### Left-top Quest HUD

Shown while wearing a medal and holding the matching gun:

- Medal name (white) + status: `Activated` (green) / `In Progress` (yellow) / `Wrong gun type` (red)
- Only unfinished quests are shown: `★Quest: condition (done/total)` with progress in green and total in white
- Default hotkey `\` toggles the HUD (rebindable under Options → Controls → TACZ Medals)

### Scope Distance Display

While scoped with any medal and the matching gun (any gun for the ultimate medal), the HUD shows:

```
Target distance: xxm Advantage range: xxm
```

The advantage range is read from the TACZ/TAA-calculated cache (includes attribute bonuses).

## Configuration

### `config/taczmedal.toml`

- Per-medal `enabled` toggles, and per-quest `enabled` / `target` / `reward`
- `[master]`: all ultimate-medal attributes
- `[master]` melee penalty: `melee_penalty_enabled`, `attack_damage_penalty`, `attack_speed_penalty`

Changes can be reloaded via the in-game Mod config screen or on restart.

### `config/taczmedal-client.toml`

- `medalHudEnabled`: quest HUD toggle (default true; when false the hotkey is ignored)
- `rangeDisplayEnabled`: scope distance display toggle (default true)

## OP Commands

`/taczmedal complete [player]`: instantly complete all quests on the target player’s equipped medal and refresh attributes (permission level 2; defaults to the executor).

## Touhou Little Maid Support

- Maids have a Curios medal slot and can wear medals.
- Quest progress is stored on the medal NBT, so maids complete quests normally.
- Maid quest-completion chat messages are suppressed (logged only); the left-top HUD is client-only for players.

## Building & Deployment

```bat
gradlew.bat build --no-daemon --console=plain
```

Artifact: `build/libs/taczmedal-0.1.0.jar`. Deploy to `D:\我的世界\.minecraft\versions\1.20.1-Forge_47.4.21\mods\taczmedal-0.1.0.jar` (make sure the game is closed first).

## Notes

- Changing a quest `id` resets its progress; changing target/reward values does not.
- Only one medal can be equipped at a time (the ultimate medal conflicts with normal medals).
- Hit-based quests rely on TACZ events; progress missed before a fix will not be backfilled.

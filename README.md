# TaczMedal

> **中文说明:** [README_CN.md](README_CN.md)

A Minecraft 1.20.1 Forge mod: wear WW2 hero medals, complete quests with the matching gun type, and unlock real gun attribute bonuses powered by TaczAttributeAdd.

## Features

- 7 WW2 hero medals (Pistol / Rifle / Shotgun / Sniper / SMG / LMG / Launcher), each with 4 common quests + 3 exclusive quests.
- **Smart Basic Medal conversion & reforge**: right-click to roll an unowned hero medal first (anti-duplicate pity); hold a matching TACZ gun in your other hand to **deterministically convert** into that gun's medal; craft any 2 hero medals back into 1 Basic Medal.
- **Completion feedback & Advancements**: custom Toast popups, tiered sounds, vanilla Advancements, plus enchanted glint & hidden rewards on mastery.
- Ultimate medal “Not the Gun God!”: crafted from 7 fully-completed medals, granting huge all-gun bonuses.
- **Customizable Quest HUD**: configurable corner anchor, X/Y offset, scale, opacity, hotkey toggle, and live synced streak/window countdown badges.
- Scope HUD shows “Target distance / Advantage range” with block occlusion and 20Hz client-tick caching.
- **Optional JEI integration**: conversion recipe category & item info pages when JEI is installed.
- **Datapack & Modpack API**: customize or add quests via `data/<namespace>/taczmedal/quests/*.json` (auto-synced to clients), plus Forge/KubeJS events (`MedalQuestProgressEvent`, `MedalQuestCompleteEvent`, `MedalAllQuestsCompleteEvent`).
- Touhou Little Maid support: maids can wear medals, complete quests, and notify their owner's action bar.
- Every number (quest targets, rewards, hidden effects, master effects) is configurable and hot-reloadable.

## Requirements

| Dependency | Version |
| --- | --- |
| Minecraft | 1.20.1 |
| Forge | 47.4.x |
| TACZ (Timeless and Classics Zero) | 1.1.7 (compatible with 1.1.6 ~ 1.1.7) |
| Curios API | 5.14.1 (compatible with 5.11.0 ~ 5.14.1) |
| TaczAttributeAdd | version matching TACZ 1.1.7 |
| JEI (optional) | 15.20.x |
| Touhou Little Maid (optional) | Maid medal & owner notification support |

## Installation

1. Install Forge 1.20.1 and launch once to create the `mods` folder.
2. Put `taczmedal-0.2.0.jar` and the dependencies above into `.minecraft/versions/<version>/mods`.
3. Launch the game. All medals are available in the “TACZ Medals” creative tab.

## Obtaining Medals

### Basic Medal (crafting material)

Shaped recipe:

```
Diamond  Iron Ingot  Diamond
Iron Ingot  Nether Star  Iron Ingot
Diamond  Iron Ingot  Diamond
```

- **Random conversion (pity)**: right-click a Basic Medal to consume 1 and roll a hero medal, prioritizing types you don't own yet.
- **Targeted conversion**: hold any TACZ gun in your other hand and right-click a Basic Medal to **deterministically convert** into that gun type's hero medal.
- **Reforge**: place any 2 hero medals in a crafting grid to reforge them back into 1 Basic Medal.

### Hero Medals

| Medal | Gun Type | Hero |
| --- | --- | --- |
| Patton's Medal | Pistol | Patton |
| Häyhä's Medal | Rifle | Häyhä |
| Puller's Medal | Shotgun | Puller |
| Zaitsev's Medal | Sniper | Zaitsev |
| Skorzeny's Medal | SMG | Skorzeny |
| Basilone's Medal | LMG | Basilone |
| Murphy's Medal | Launcher | Murphy |

Hero medals are Curios accessories worn in the **medal** slot (only one medal at a time, for players and maids alike).

### “Not the Gun God!” (Ultimate Medal)

3×3 shaped recipe: **7 fully-completed hero medals + 1 Basic Medal + 1 Dragon Egg**:

```
Patton   Häyhä    Puller
Zaitsev  Dragon Egg  Skorzeny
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
| Hunting Time | Kill N targets with the matching gun | +N% armor penetration |
| Flowing Reload | Reload the matching gun N times | +N% reload speed |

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
| Patton (Pistol) | One Shot Authority | 50 pistol headshot kills | +20% pistol damage |
| Patton (Pistol) | Old Blood and Guts | 20 pistol kills at low HP | +30% move speed while holding gun |
| Patton (Pistol) | Decisive Assault | 15 double kills within 3s | +30% headshot multiplier |
| Häyhä (Rifle) | Bolt-Action Rhythm | 200 hits in semi-auto mode | +20% effective range |
| Häyhä (Rifle) | Snowfield Hunter | 50 rifle kills beyond 30m | +30% magazine capacity |
| Häyhä (Rifle) | White Death | 100 rifle kills without aiming | +20% rifle damage |
| Puller (Shotgun) | Two Birds One Shot | 20 single-shot double kills | +20% shotgun damage |
| Puller (Shotgun) | Bunker Sweep | 50 shotgun kills within 5m | +10% armor penetration |
| Puller (Shotgun) | Lead the Charge | 200 shotgun hits while moving | +30% move speed while holding gun |
| Zaitsev (Sniper) | Rubble Duel | 30 sniper kills beyond 70m | +50% sniper damage |
| Zaitsev (Sniper) | One Shot One Kill | 30 first-shot kills | +30% headshot multiplier |
| Zaitsev (Sniper) | Steady Breath | 40 kills while scoped | +20% effective range |
| Skorzeny (SMG) | Eagle Nest Raid | 15 double kills within 3s | +20% SMG damage |
| Skorzeny (SMG) | Lightning Maneuver | 300 SMG hits while moving | +30% move speed while holding gun |
| Skorzeny (SMG) | Behind Enemy Lines | 20 kills within 3s of reloading | +20% reload speed |
| Basilone (LMG) | Night on Guadalcanal | 1 streak of 100 hits without reloading | +20% magazine capacity |
| Basilone (LMG) | Belt of Fury | 15 streaks of 4 kills without reloading | +20% LMG damage |
| Basilone (LMG) | Hold the Line | 10 rounds of 5 kills in 10s | -40% recoil |
| Murphy (Launcher) | Three Birds One Rocket | 10 single-explosion triple kills | +80% launcher damage |
| Murphy (Launcher) | Burning Deck | 10 launcher kills at low HP | +30% explosion damage |
| Murphy (Launcher) | One-Man Army | 15 kills beyond 30m by explosion | +30% explosion radius |

### Hidden Rewards

Unlocked when every enabled quest on a medal is completed (shown in blue on the tooltip, configurable in `[hidden]`):

- Forced automatic fire mode (only when the gun cannot switch to AUTO and is currently semi-auto)
- Chance to not consume ammo: base 20%, +1% per Luck point, max 90%
- +50% movement speed while holding a gun

When fully completed, the medal name turns into enchanted-golden-apple color (Epic purple) with an enchantment glint.

### “Not the Gun God!” Effects

- +100% all gun damage · +100% magazine capacity · +40% armor penetration
- +70% reload speed · +60% headshot multiplier · +50% move speed
- -100% recoil (target multiplier 0.01) · +40% fire rate · +50% effective range · +1 bullet per shot
- Every hit counts as a headshot · forced automatic mode · 90% chance to not consume ammo
- Melee penalty (default): -99% attack damage and -99% attack speed (configurable)

All values and toggles can be changed in the `[master]` section of `<world>/serverconfig/taczmedal-server.toml` (automatically synced to multiplayer clients).

## HUD & Hotkeys

### Quest HUD (Customizable & Live Streaks)

Shown while wearing a medal and holding the matching gun:

- Medal name (white) + status: `Activated` (green) / `In Progress` (yellow) / `Gun type does not match` (red)
- Only unfinished quests are shown: `★Quest: condition (done/total)` with live cyan streak/window badges when active (e.g., `[Streak 63/100]`, `[Window 3/5 · 6.2s]`)
- Default hotkey `\` toggles the HUD (rebindable under Options → Controls → TACZ Medal); anchor corner, offset, scale, and opacity are configurable

### Scope Distance Display

While scoped with any medal and the matching gun (any gun for the ultimate medal), the HUD shows:

```
Target distance: xxm Advantage range: xxm
```

The advantage range is read from the TACZ/TAA-calculated cache (includes attribute bonuses), respects block occlusion, and caches raycasts at 20Hz on `ClientTickEvent`.

## Configuration

### `<world>/serverconfig/taczmedal-server.toml` (server config, auto-synced to clients)

- `[general]`: `basic_targeted_convert_enabled`, `basic_avoid_duplicates`, `notify_maid_owner`
- Per-medal `enabled` toggles, and per-quest `enabled` / `target` / `reward`
- `[hidden]`: hero medal hidden reward toggles and values (`forced_auto_enabled`, `move_speed_bonus`, `no_ammo_base_chance`, `no_ammo_luck_bonus`, `no_ammo_max_chance`)
- `[master]`: all ultimate-medal attributes, special effect toggles (`always_headshot_enabled`, `forced_auto_enabled`, `no_ammo_chance`), and melee penalty (`melee_penalty_enabled`, `attack_damage_penalty`, `attack_speed_penalty`)

Changes reload live and refresh all online players and loaded maids automatically (or run `/taczmedal reload`). Place defaults for new worlds in `defaultconfigs/taczmedal-server.toml`.

### `config/taczmedal-client.toml`

- `[hud]`: `medalHudEnabled`, `hudAnchor` (`TOP_LEFT`/`TOP_RIGHT`/`BOTTOM_LEFT`/`BOTTOM_RIGHT`), `hudOffsetX`, `hudOffsetY`, `hudScale`, `hudBgAlpha`, `rangeDisplayEnabled`
- `[feedback]`: `toastEnabled`, `soundEnabled`

## Modpack Extensibility (Datapacks & Forge / KubeJS Events)

- **Datapack Quests**: place JSON files under `data/<namespace>/taczmedal/quests/<gun_type>.json` to override or append quests (`"replace": false` merges by `id`; `"replace": true` replaces all quests for that medal). Synced automatically to clients.
- **Forge / KubeJS Events** (`com.aiproject.taczmedal.api.event`):
  - `MedalQuestProgressEvent` (cancelable; mutable `amount`)
  - `MedalQuestCompleteEvent` (fired on single quest completion)
  - `MedalAllQuestsCompleteEvent` (fired when a medal first reaches 100% completion)

## OP Commands

- `/taczmedal complete [player]`: instantly complete all enabled quests on the target player’s equipped medal and refresh attributes (permission level 2; defaults to the executor).
- `/taczmedal reload`: immediately re-apply attributes for all online players and loaded medal-wearing entities including maids (permission level 2).

## Touhou Little Maid Support

- Maids have a Curios medal slot and can wear medals.
- Quest progress is stored on the medal NBT, so maids complete quests normally.
- Maid quest completions and masteries show a lightweight action-bar notification to the maid's owner (`notify_maid_owner`).

## Building & Deployment

```bash
./gradlew clean test build --no-daemon --console=plain
```

Artifact: `build/libs/taczmedal-0.2.0.jar`. Copy it into `.minecraft/versions/<version>/mods/` (make sure the game is closed first).

> **Automated Releases**: `.github/workflows/release.yml` builds, tests, and publishes GitHub Releases on `v*` tags (and optionally publishes to Modrinth when `MODRINTH_TOKEN` secret and `MODRINTH_PROJECT_ID` variable are configured).

## Notes

- Changing a quest `id` resets its progress; changing target/reward values does not.
- Only one medal can be equipped at a time (the ultimate medal conflicts with normal medals).
- Hit-based quests rely on TACZ events; progress missed before a fix will not be backfilled.

# TaczMedal（TACZ 勋章）开发计划

> 状态：初版已开发（v0.1.0），构建通过；数值/任务条件仍在实机测试中。
> 目标：Minecraft 1.20.1 Forge 的 TACZ 勋章模组，玩家通过佩戴勋章完成枪械任务，获得 TaczAttributeAdd（TAA）属性奖励。

## 1. 项目概述

- 模组名：TaczMedal（TACZ 勋章）
- 游戏版本：Minecraft `1.20.1`
- 加载器：Forge `47.x`（开发基线 `47.4.21`，与工作区其他模组一致）
- Java：`17`
- 模组 ID：`taczmedal`
- 包名建议：`com.aiproject.taczmedal`
- 玩法：7 种枪械勋章（Curios 饰品），每种勋章含 4 个通用任务 + 2~3 个专属任务；完成任务获得对应枪械属性加成；勋章物品动态显示任务进度；卸载饰品时自动移除属性。

## 2. 前置依赖（全部走 Maven，禁止本地 jar / flatDir）

| 前置 | 版本 | Maven 坐标 | 仓库 |
| --- | --- | --- | --- |
| TACZ | `1.1.7`（兼容 1.1.6~1.1.7） | `maven.modrinth:timeless-and-classics-zero:1.1.7` | Modrinth Maven |
| Curios API | `5.14.1+1.20.1`（兼容 5.11.0~5.14.1） | `top.theillusivec4.curios:curios-forge:5.14.1+1.20.1` | `https://maven.theillusivec4.top/` |
| TaczAttributeAdd | `1.3.7-hotfix2`（最低 `1.0.8`，首个支持 TACZ 1.1.7 的版本） | `maven.modrinth:taczattributeadd:1.3.7-hotfix2` | Modrinth Maven |

`build.gradle` 的 `repositories` 只添加上述两个 Maven 仓库（Curios、Modrinth），`dependencies` 全部使用 `implementation fg.deobf(...)` 引用 Maven 坐标，不出现 `flatDir`、`libs/` 本地 jar。

`mods.toml` 依赖声明（参考 GlobalQualityTacz 现有写法）：

```toml
[[dependencies.taczmedal]]
modId="tacz"
mandatory=true
versionRange="[1.1.6,1.2.0)"
ordering="AFTER"
side="BOTH"

[[dependencies.taczmedal]]
modId="curios"
mandatory=true
versionRange="[5.11.0,5.15.0)"
ordering="AFTER"
side="BOTH"

[[dependencies.taczmedal]]
modId="taczattributeadd"
mandatory=true
versionRange="[1.0.8,)"
ordering="AFTER"
side="BOTH"
```

> TaczAttributeAdd 的 modid 以实际 jar 内 `mods.toml` 为准，开发时核实（其注册属性代码位于 `com.xlxyvergil.taa`）。

## 3. 勋章设计（统一命名）

7 种勋章，均为 Curios 饰品，占用自定义槽位 `medal`（由本模组注册，并用 `data/curios/tags/items/medal.json` 绑定）。

| 枪械类型 | 物品 ID | 中文名 | 英文名 | 主题 |
| --- | --- | --- | --- | --- |
| 手枪 | `taczmedal:medal_pistol` | 迅捷勋章 | Swift Medal | 拔枪即战，灵活迅捷 |
| 步枪 | `taczmedal:medal_rifle` | 制胜勋章 | Triumph Medal | 精准制敌，决胜千里 |
| 霰弹枪 | `taczmedal:medal_shotgun` | 雷霆勋章 | Thunder Medal | 近距离火力倾泻 |
| 狙击枪 | `taczmedal:medal_sniper` | 鹰眼勋章 | Eagle Eye Medal | 一枪定音，千里索敌 |
| 冲锋枪 | `taczmedal:medal_smg` | 疾风勋章 | Gale Medal | 高速压制，弹如雨下 |
| 轻机枪 | `taczmedal:medal_lmg` | 钢铁勋章 | Iron Medal | 持续火力，钢铁防线 |
| 发射器 | `taczmedal:medal_launcher` | 毁灭勋章 | Ruin Medal | 爆炸轰鸣，夷平战场 |

> 名称均为建议稿，最终以语言文件 `zh_cn.json` / `en_us.json` 为准，可随时调整。

## 4. 任务系统设计

### 4.1 通用任务（每种勋章都有，阈值 N 按勋章类型单独配置）

| 任务名 | 目标 | 监听事件（服务端） | 奖励 |
| --- | --- | --- | --- |
| 弹无虚发 | 使用对应类型枪械命中目标 N 次 | `EntityHurtByGunEvent.Post` | 对应枪械伤害加成 N%（`taa:bullet_gundamage_<type>`） |
| 火力全开 | 使用对应类型枪械开火 N 次 | `GunFireEvent` | 对应枪械弹匣容量提升 N%（`taa:magazine_capacity`） |
| 猎杀时刻 | 使用对应类型枪械击杀 N 个目标 | `EntityKillByGunEvent` | 对应枪械护甲穿透 N（`taa:armor_ignore`，语义见 5.3） |
| 行云流水 | 使用对应类型枪械换弹 N 次 | `GunReloadEvent` | 换弹速度提升 N%（`taa:reload_time`） |

判定流程：

1. 事件回调中先判断 `logicalSide.isServer()`，只在服务端计数；
2. 从事件取得 `gunId` / `gunItemStack`；
3. 通过 `CommonAssetsManager.getInstance().getGunIndex(gunId).getType()` 得到枪械类型字符串（`pistol` / `rifle` / `shotgun` / `sniper` / `smg` / `lmg` / `launcher`），与勋章类型匹配；
4. 查找玩家已装备的对应勋章（Curios 槽 `medal`），命中则累加 NBT 进度；
5. 进度达到阈值 → 标记完成 → 结算/更新属性奖励。

### 4.2 专属任务（每种 2~3 个，数值为建议默认值，全部可配置）

#### 手枪 · 迅捷勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 爆头艺术家 | 手枪爆头击杀 50 个目标 | 手枪伤害 +5% |
| 绝境反击 | 生命值低于 50% 时用手枪击杀 20 个目标 | 持枪移动速度 +3%（`taa:move_speed`） |
| 速射连击 | 3 秒内连续击杀 2 个目标，累计 15 次 | 爆头倍率 +5%（`taa:headshot_multiplier`） |

#### 步枪 · 制胜勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 点射如风 | 半自动模式下命中 200 次 | 步枪伤害 +5% |
| 远射破阵 | 50 米外击杀 30 个目标 | 有效射程 +5%（`taa:effective_range`） |
| 一弹双杀 | 单颗子弹击杀 2 名目标，累计 10 次 | 弹匣容量 +5% |

#### 霰弹枪 · 雷霆勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 一石二鸟 | 单次开火击杀 ≥2 名目标，累计 20 次 | 霰弹枪伤害 +5% |
| 贴脸轰杀 | 5 米内击杀 50 个目标 | 护甲穿透 +2% |

#### 狙击枪 · 鹰眼勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 千米一枪 | 100 米外击杀 30 个目标 | 狙击枪伤害 +10% |
| 一发入魂 | 单发命中直接击杀目标，累计 30 次 | 爆头倍率 +10% |
| 屏息凝神 | 开镜（瞄准）状态下击杀 40 个目标 | 有效射程 +5% |

#### 冲锋枪 · 疾风勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 弹雨风暴 | 10 秒内击杀 5 名目标，累计 10 次 | 冲锋枪伤害 +5% |
| 边跑边打 | 移动状态下命中 300 次 | 持枪移动速度 +5% |
| 速战速决 | 换弹完成后 3 秒内击杀 20 个目标 | 换弹速度 +5% |

#### 轻机枪 · 钢铁勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 火力压制 | 单次换弹前连续命中 100 发 | 弹匣容量 +10% |
| 弹链不息 | 不换弹击杀 4 名目标，累计 15 次 | 轻机枪伤害 +5% |
| 扫射专家 | 单次开火命中 ≥3 名目标，累计 20 次 | 后坐力降低 +5%（`taa:recoil`） |

#### 发射器 · 毁灭勋章

| 任务名 | 目标 | 奖励 |
| --- | --- | --- |
| 一炮三杀 | 单次爆炸击杀 ≥3 名目标，累计 10 次 | 发射器伤害 +10% |
| 夷平战场 | 爆炸击杀 30 名目标 | 爆炸半径 +5%（`taa:explosion_radius`） |
| 精准轰击 | 30 米外爆炸击杀 15 个目标 | 爆炸伤害 +5%（`taa:explosion_damage`） |

> “米”指游戏内方块距离；瞄准/移动/低血量等状态条件实现时细化（瞄准状态可查 TACZ `IGunOperator`，方法名开发时核实）。

## 5. 奖励与属性实现

### 5.1 使用的 TAA 属性（已核实注册代码）

| 用途 | 属性 ID | 默认值 | 加成语义 |
| --- | --- | --- | --- |
| 通用枪械伤害 | `taa:bullet_gundamage` | 1.0 | 倍率 |
| 手枪/步枪/霰弹枪/狙击枪/冲锋枪/轻机枪/发射器伤害 | `taa:bullet_gundamage_{pistol,rifle,shotgun,sniper,smg,lmg,launcher}` | 1.0 | 倍率 |
| 弹匣容量 | `taa:magazine_capacity` | 1.0 | 倍率 |
| 换弹速度 | `taa:reload_time` | 1.0 | 倍率 |
| 护甲穿透 | `taa:armor_ignore` | 1.0 | 倍率 |
| 持枪移动速度 | `taa:move_speed` | 1.0 | 倍率 |
| 爆头倍率 | `taa:headshot_multiplier` | 1.0 | 倍率 |
| 有效射程 | `taa:effective_range` | 1.0 | 倍率 |
| 后坐力 | `taa:recoil` | 1.0 | 倍率 |
| 爆炸半径 / 爆炸伤害 | `taa:explosion_radius` / `taa:explosion_damage` | 1.0 | 倍率 |

### 5.2 属性修饰符

- 用 `AttributeModifier` + `Operation.ADDITION`：+5% 加成 = amount `0.05`（TAA 基础值 1.0，加 0.05 后为 1.05）。
- 每枚勋章在 NBT 中生成固定 `UUID`，所有奖励修饰符共用该 UUID，避免重复装备时叠加冲突。
- 同一类型的多个完成奖励合并计算后统一应用，保证卸载时一次清除干净。

### 5.3 装备 / 卸载处理（重点）

- 装备：监听 `CurioChangeEvent`，槽位为 `medal` 时，把该勋章当前已完成任务的属性修饰符应用到玩家实体属性上。
- 卸载：同一个事件在饰品被取下时触发，**必须移除该勋章 UUID 对应的全部修饰符**，确保卸载后属性不残留。
- 任务完成时：若勋章仍装备，先移除旧修饰符，再按最新完成状态重算并重新应用。
- 作用范围：勋章只强化对应枪种。任务计数严格按“事件中的枪械类型 == 勋章类型”匹配；由于 TAA 的弹匣容量、换弹速度、护甲穿透等是全局属性，本模组会在玩家主手持有匹配枪种时才挂载该勋章的修饰符，换枪/收枪时自动移除并重算（每 0.5 秒检测主手枪种变化）。
- 附加保障：记录该勋章曾应用的修饰符列表（UUID + 属性），卸载/重算时按列表逐项清理，防止遗漏。
- 玩家登出/死亡重生：属性修饰符随实体销毁自动清除，无需额外处理（重生后由装备事件重新应用）。

> 待核实：`taa:reload_time` 数值增大是“换弹更快”还是“更慢”、`taa:armor_ignore` 的精确计算方式，开发时以 TAA 源码（`PropertyCalculator` / `EntityAttributeHelper`）和游戏内实测为准；默认按“+N% 倍率”配置。

## 6. 进度存储与动态显示

### 6.1 存储

- 进度保存在勋章物品的 NBT 中（服务端为唯一事实来源）：

```text
taczmedal:
  uuid: <UUID>
  progress:
    <questId>:
      progress: <int>
      completed: <bool>
```

- 勋章物品在 Curios 槽中持续存在，NBT 随之保留；配置重载不改动已完成标记。

### 6.2 动态显示

- 在 `MedalItem#appendHoverText` 中绘制任务面板：
  - 每行一个任务：名称 + 进度条/数值（如 `弹无虚发 ██████░░░░ 60/100`）；
  - 未开始灰色、进行中白色、已完成金色 + ✔；
  - 名称颜色/完成状态随 NBT 实时变化（客户端读取同步后的 ItemStack NBT）。
- 完成时提示：聊天消息/音效（可选，配置开关）。
- 进阶（可选，后续版本）：装备时在 HUD 显示当前勋章任务进度。

### 6.3 隐藏奖励（全部任务完成后激活）

- 只有当该勋章**全部已启用任务完成**后，隐藏奖励才会生效并显示（tooltip 金色粗体）。
- 隐藏奖励内容：
  - 强制自动模式：Mixin 强制对应枪械 `FireMode` 为 `AUTO`（客户端连发 + 服务端射速按自动计算）；
  - 自动换弹：客户端检测空弹匣且背包有弹药时自动调用换弹；若玩家已开启 TACZ 自带 `AutoReload`，则跳过本模组逻辑，交给 TACZ，避免双重触发；
  - 概率不消耗子弹：基础 20%，每点幸运 +1%，最高 90%（tooltip 动态显示当前概率）；Mixin 拦截 TACZ 三条弹药消耗路径（脚本 API、换弹前装填、弹匣扣减）；
  - 持枪移动速度 +50%：应用 `taa:move_speed` +0.5 修饰符。
- 约束：任务完成后计数不再累加（`QuestProgress` 完成态拦截 + 监听器跳过已完成任务），隐藏奖励的自动射击/换弹不会刷任务进度。
- 隐藏奖励同样只在手持对应枪种时生效，卸载勋章或换枪即失效。

## 7. 配置设计

- 使用 Forge 原生 TOML 配置（`ForgeConfigSpec`，COMMON 类型），文件生成在外层 `config/taczmedal-common.toml`（不随存档）。
- 游戏内直接配置：Mods 界面 → TaczMedal → Config，所有数值无需改文件、无需重启即可修改（服务端配置，服务端生效）。
- 结构：每种勋章一个分组，每组包含 `enabled` 开关，以及每个任务（通用 4 个 + 专属）的：
  - `enabled`：任务开关；
  - `target`：目标次数/数量；
  - `reward`：奖励加成数值（0.05 = +5%）。
- 奖励绑定的属性固定（如手枪伤害任务固定绑 `taa:bullet_gundamage_pistol`），只开放数值与开关，避免误配。
- 配置值在每次任务事件时实时读取，修改后立即生效。
- 命令：`/taczmedal reload`（OP 权限）用于把新配置重新应用到在线玩家身上（已完成任务奖励重算）。

## 8. 项目结构规划

```text
TaczMedal/
├─ build.gradle / settings.gradle / gradle.properties / gradlew(.bat)
├─ src/main/java/com/aiproject/taczmedal/
│  ├─ TaczMedalMod.java                 # @Mod 主类
│  ├─ item/
│  │  ├─ ModItems.java                  # 7 个勋章物品注册
│  │  └─ MedalItem.java                 # 勋章物品（NBT 进度、tooltip 显示）
│  ├─ curio/
│  │  ├─ CurioSlots.java                # 注册 medal 槽位
│  │  └─ MedalCurioHandler.java         # ICurio 实现/装备卸载事件
│  ├─ quest/
│  │  ├─ QuestType.java                 # 任务类型（通用 4 + 专属）
│  │  ├─ QuestProgress.java             # NBT 读写
│  │  └─ QuestManager.java              # 进度累加、完成判定、奖励结算
│  ├─ attribute/
│  │  └─ TaaAttributes.java             # TAA 属性 ID 常量（软引用，按 modid 检查）
│  ├─ event/
│  │  └─ GunQuestEventListener.java     # 命中/开火/击杀/换弹事件监听
│  ├─ config/
│  │  └─ MedalConfig.java               # TOML 配置加载/重载
│  └─ command/
│     └─ TaczMedalCommand.java          # /taczmedal reload
├─ src/main/resources/
│  ├─ META-INF/mods.toml
│  ├─ assets/taczmedal/
│  │  ├─ lang/zh_cn.json, en_us.json
│  │  ├─ models/item/medal_*.json
│  │  └─ textures/item/medal_*.png
│  └─ data/curios/tags/items/medal.json # 勋章物品绑定 medal 槽
└─ PLAN.md
```

> 初版设计不引入 Mixin（纯事件 + Curios API 即可覆盖）；仅当“移动中/开镜中”等状态判定需要 TACZ 内部状态时才加最小化 Mixin。

## 9. 开发里程碑

| 阶段 | 内容 | 验收标准 |
| --- | --- | --- |
| M0 环境搭建 | Forge MDK 1.20.1-47.4.21；三个前置全部从 Maven 引入；mods.toml 依赖声明 | 客户端/服务端可启动，无前置缺失 |
| M1 物品与槽位 | 注册 7 个勋章物品 + `medal` Curios 槽 + 标签 + 中英文语言文件 + 占位图标 | 创造模式可见 7 枚勋章，可装备/卸下 |
| M2 任务进度核心 | 事件监听（命中/开火/击杀/换弹）、枪种判定、NBT 进度 | 四类通用任务可正常计数并持久化 |
| M3 奖励系统 | TAA 属性应用/重算/卸载（重点：卸载必清） | 完成奖励立即生效；卸下勋章后属性完全消失 |
| M4 专属任务与配置 | 7 类专属任务、TOML 配置、`/taczmedal reload` | 每类 2~3 个专属任务可完成；配置可热重载 |
| M5 打磨与测试 | tooltip 动态进度、完成提示、全量测试 | 兼容 TACZ 1.1.6~1.1.7、Curios 5.11.0~5.14.1 |

## 10. 风险与待确认点

1. TAA 属性语义：`reload_time`、`armor_ignore` 的实际计算方式需源码核实 + 游戏内实测。
2. TACZ 事件兼容：`EntityHurtByGunEvent` / `EntityKillByGunEvent` 在 1.1.6~1.1.7 的触发时机与可用性；如 Post 不可用，备选方案为 `LivingHurtEvent` + 子弹实体（`EntityKineticBullet`）判定。
3. 枪械类型判定：`CommonAssetsManager` 为服务端资源，客户端不需要判定；自定义枪包中未知类型字符串需做兜底（忽略或映射）。
4. Curios 版本差异：5.11.0~5.14.1 间槽位注册/事件 API 名称可能变化，开发时统一用稳定入口（`CurioChangeEvent` + Curios tag）。
5. 多枚勋章：默认同类型只允许装备一枚，避免属性重复叠加；由 `max_stack_duplicates` 配置控制。
6. 属性刷新时机：任务完成瞬间若勋章正在装备，需先移除旧修饰符再重算，防止叠加或残留。

## 11. 已核实的技术依据（2026-08-14）

- TACZ `1.1.7` 确认存在于 Modrinth（`tacz-1.20.1-1.1.7-release.jar`），另有 `1.1.7-hotfix` / `1.1.7-hotfix2`。
- TACZ 公共事件包：`com.tacz.guns.api.event.common`，包含 `GunFireEvent`（每发）、`GunReloadEvent`（换弹开始）、`EntityHurtByGunEvent`（命中）、`EntityKillByGunEvent`（击杀，含 `getGunId()` / `getAttacker()` / `isHeadShot()`）。
- 枪械类型判定：`CommonAssetsManager.getInstance().getGunIndex(gunId).getType()` 返回字符串类型（`pistol` 等 7 种）。
- TaczAttributeAdd：Modrinth 最新 `1.3.7-hotfix2`；属性注册类 `com.xlxyvergil.taa.attribute.EntityAttributeRegistry`，`taa:` 前缀属性全部注册到所有实体且 `setSyncable(true)`。
- Curios：`5.14.1+1.20.1` 坐标与本地 GlobalQuality/GlobalQualityTacz 一致；依赖仓库 `https://maven.theillusivec4.top/`。

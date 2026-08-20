# TaczMedal 项目记忆（持久规则）

本文件用于在上下文压缩后保留本项目的关键实现决定，所有代理都须遵守。

## 子代理与 Git 规则

- 继承根目录 `AGENTS.md`：子代理须指明工作边界、禁止嵌套、仅在有可并行任务时使用。
- 每次修改代码/配置/文档必须提交 Git，提交信息写明改了什么、为什么。
- 只提交本次任务相关文件；`design/` 下用户遗留改动与未跟踪备份不提交。

## 关键实现决定

- 勋章同一时间只能佩戴一个（玩家和车万女仆都一样）：Curios medal 槽 `size: 1` + `MedalSlotHelper.canEquipMedal` 双重限制。
- 车万女仆支持：`data/taczmedal/curios/entities/maid.json` 给 `touhou_little_maid:maid` 注册 medal 槽（带 `forge:mod_loaded` 条件，不装女仆模组不受影响）；属性应用、Curio 变更事件、任务监听、持枪刷新全部按 `LivingEntity` 通用处理，不写死玩家。
- 任务进度存在勋章 ItemStack NBT 上，女仆佩戴同一枚勋章时进度照常累计；女仆完成任务的聊天提示不弹，仅写日志。
- 左上角任务 HUD（`MedalQuestOverlay`）**只读本地玩家 Curios，只在玩家客户端渲染；女仆没有 GUI，天然跳过该 HUD**，不要为女仆做任何 HUD 逻辑。
- “我不是枪神！”没有任务，是合成产物；固定属性全部在 `MedalConfig` 的 `[master]` 段可配置。
- `taa:recoil` 是目标倍率（1.0 = 原始后坐力，0.6 = 降低 40%，0.01 ≈ 无后坐力），应用时转换为 ADDITION（值 - 1.0）。
- `bullet_count` 配置直接写“+N 发”（默认 1.0 = 单发枪每枪多打 1 发）。
- “我不是枪神！”效果：击中必定爆头（Mixin 强制 `TacHitResult.isHeadshot()`）、90% 不耗弹、强制自动模式（仅当枪械本身无法切 AUTO 且当前为半自动时）。
- “我不是枪神！”佩戴惩罚：近战攻击伤害与攻击速度各 -99%（原版 ATTACK_DAMAGE/ATTACK_SPEED，MULTIPLY_TOTAL -0.99），Tooltip 红色显示；卸载时随 removeAll 移除。
- TACZ 事件特性：致命一击**不触发** `EntityHurtByGunEvent.Post`，只发 `Pre` + `EntityKillByGunEvent`；因此所有命中类任务计数（弹无虚发、一枪一命等）必须监听 `EntityHurtByGunEvent.Pre`，禁止用 Post 计数。
- TACZ 爆炸范围伤害**不触发** `EntityKillByGunEvent`；发射器爆炸击杀需在 `LivingDeathEvent` 里按 `DamageSource.isExplosion() + 直接来源是 EntityKineticBullet` 补计，否则发射器专属任务（一炮三杀等）无法生效。
- 客户端配置 `config/taczmedal-client.toml`：`medalHudEnabled` 控制左上角任务 HUD、`rangeDisplayEnabled` 控制开镜距离/优势射程显示，两个参数默认开启。
- OP 命令：`/taczmedal complete [玩家]` 直接完成目标玩家当前佩戴勋章的全部任务并刷新属性（权限等级 2）。

## 构建与部署

- 构建：`.\gradlew.bat build --no-daemon --console=plain`，代理 127.0.0.1:7890（直连也可用）。
- 部署目录：`D:\我的世界\.minecraft\versions\1.20.1-Forge_47.4.21\mods\taczmedal-0.1.0.jar`，部署前确认游戏 Java 进程未运行。
- 用户要求：每次改动完成并构建后，必须立即部署到 mods 目录，不要等用户提醒。

# 1.5.31 兼容排查记录

## 智能阻挡

迁移参考：[GaLicn/ExtendedAE_Plus](https://github.com/GaLicn/ExtendedAE_Plus/tree/f47161b4991513a3e8097028f5efc9a50bfa0fcf)。实现 AE2、ExtendedAE 和 AdvancedAE 大/小供应器的智能阻挡；默认关闭，还需开启原版阻挡。匹配的是当前样板每个输入槽的合法候选种类，沿用上游忽略次级数据的语义，不校验数量。服务端处理当前菜单操作，GuiSync 同步开关，NBT/内存卡保留设置。所有新增供应器 mixin 都位于现有 EAEP 条件禁用前缀下；安装 extendedae_plus 时全部停用。

## GTNN 化工厂

通过 [AutoJS SKILL.md](https://github.com/MerrySnow404/AutoJS/blob/main/SKILL.md) 连接运行中的客户端和服务端进行排查。控制器位于主世界 (72, 0, -25)，GTNN 版本 1.3.9，初始已成型、启用且空闲。

现场配方为 gtceu:chemical_plant/crude_light_pyridine，输入舱 (72, 0, -24) 中有编程电路 5、2000 mB 氨水、1000 mB 轻油馏分、2000 mB 稀硫酸。原料匹配及配方条件均成功，但 doModifyRecipe 返回 null。配方需要 HV（288 EU/t），能源仓为 HV（512 EU/t），内部机器方块却为 MV；GTNN 在 getRealRecipe 中按内部机器方块等级拒绝配方。

单次服务器主线程查询中，仅临时将缓存等级从 2 改为 3，doModifyRecipe 随即返回有效配方；finally 中恢复为 2，未替换现场方块。用户选择保留等级规则、自行升级现场结构。因此修复仅补充拒绝原因：写入 GTCEu 原有失败原因列表，并在空闲控制器面板显示红色等级提示。

随后只读回查已发现用户把内部方块升级为 HV；输入流体已消耗，ME 输出缓存 (72, 0, -27) 出现 2000 mB gtceu:crude_light_pyridine。确认当前配方可运行；未据此声称所有其他配方均已实测。

结构改动只移除四种物品/流体输入输出能力的最低数量检测，仍保留其预览和合法端口位置，以及能源仓、维护仓、催化剂仓原有要求。

## ExtendedAE 精确输出总线

现场总线在 (73, 1, -17) 的上表面。实际运行 ExtendedAE 1.20-1.4.22-forge；本地旧参考源码为 1.4.12，尚无第三个按钮。对照实际 JAR 与 [GlodBlock/ExtendedAE 1.20.1-forge](https://github.com/GlodBlock/ExtendedAE/tree/35d6c1030ba8fa791b4b22771443a4e889fe4840) 确认：第三个按钮切换 EXACT（精确数量）与 BATCH（批量输出）。EXACT 每次按配置数量输出；BATCH 在吞吐量允许时输出其整数倍，不是目标库存维持数量。脉冲模式始终按一次精确数量处理。

已在现场复现：安装红石卡并使升级缓存刷新后，按钮为 EXACT 时，IGNORE/HIGH_SIGNAL/LOW_SIGNAL 三种红石设置的 useExactAmount 都返回 false，只有 SIGNAL_PULSE 返回 true。原因是红石卡分支直接返回“是否为脉冲”，覆盖了按钮设置；当前上游分支仍存在这一逻辑。检查期间升级卡与红石设置均在 finally 中恢复，未配置输出过滤器或放置测试容器。

修复为仅当安装红石卡且选择脉冲模式时覆盖按钮；其他情况尊重 EXACT/BATCH。旧版没有 useExactAmount 时无需此补丁。补齐该按钮缺失的中文“精确数量 / 批量输出”。编译依赖和字节码核对改用实际 1.4.22 JAR。

## 验证

- AutoJS：现场根因查询、HV 等级对照、实际产出回查、红石卡冲突复现及临时设置恢复。
- verifySmartBlocking：空目标、部分/完整输入、物品与流体、替代候选、次级数据和重复输入。
- verifyMachineCompat：执行实际原版与补丁布尔字节码的 16 种组合，确认基线 BUG、脉冲行为和两个供应器重定向调用点；核对 GTNN 结构及等级拦截位置。
- verifyEaepContent：核对 96 个实际依赖注入点，并通过原有资源、配方及迁移检查。
- Gradle Wrapper 的 build、check、reobfJar 全部通过。原有上传集成测试需用已支持的 jeiRuntimeJar 参数指定游戏实际 JEI 15.74.0.232；默认本地 JEI 15.20 缺少该测试针对的 IngredientListRenderer 类。

运行中的游戏仍加载旧 Core。新 JAR 的新增 mixin、按钮显示、完整客户端/服务端交互需要重启后验证；构建与字节码检查不等同于新 JAR 游戏实测。未重启或关闭用户游戏。

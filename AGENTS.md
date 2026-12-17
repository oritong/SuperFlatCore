# 工作区约定

## 默认项目

- 后续模组源码修改只在 `D:\MCMOD\SuperFlatCore` 中进行。参考模组与整合包目录可用于查阅、验证和按下文安装产物。
- SuperFlatCore 面向 Minecraft 1.20.1 / Forge，模组 ID 和产物名前缀均为 `superflatcore`。
- 保留项目中已有的未提交修改，不覆盖或回退用户的工作。
- 常用前置模组的本地 JAR 和源码位于 `D:\MCMOD\参考模组\1.20.1`（源码通常在其 `源码` 子目录）；需要联动时优先查阅，缺失的源码可查对应模组仓库。
- 除非用户明确指定其他路径，否则涉及 GTLCore 时默认以 `D:\MCMOD\参考模组\1.20.1\源码\GTLCore-gtl-1431-skyblock` 作为 GTLCore 的参考源码。
- SuperFlatCore 是整合包核心模组，玩家只在配套模组齐全的整合包中使用。实现功能用到新的前置模组时，直接在 `src/main/resources/META-INF/mods.toml` 声明必需依赖，不必为该模组缺失设计降级或可选兼容逻辑。

## 版本规则

- 每次新增功能，将基础版本号增加 `0.0.1`，并清除上一基础版本的 hotfix 后缀。例如 `1.3.31-hotfix1` -> `1.3.32`。
- 修复已有功能时保留基础版本号，添加或递增 `-hotfixN`。例如 `1.3.31` -> `1.3.31-hotfix1` -> `1.3.31-hotfix2`。
- 同步更新 `build.gradle`、`src/main/resources/META-INF/mods.toml` 及其他声明当前版本的文件。
- 仅确认项目、记录约定或重新打包，未变更模组功能时，不递增模组版本。

## 打包与安装

- 每次完成工作后，除非用户明确说不需要打包，否则必须重新打包。
- 在 SuperFlatCore 项目中使用 Gradle Wrapper 构建，并确保执行 Forge 的 `reobfJar`，产物可用于实际游戏。
- 打包完成后，同一个发布 JAR 必须在以下两个位置各有一份：
  - `D:\MCMOD\SuperFlatCore\build\libs`
  - `D:\MC\PCL2\.minecraft\versions\1.20.1 forge 钻石大陆嘉豪版\mods`
- 将新 JAR 复制到游戏 mods 目录，并将其中上一版本的 SuperFlatCore 模组 JAR 改名为 `.jar.disabled`，随后执行下述清理脚本；不再直接删除旧 JAR。仅处理 SuperFlatCore，不能处理其他模组。
- 用户已更新旧版清理约定：旧版先改成 `.disabled`，再由清理脚本清理。保留当前发布版，不能扩大清理到其他模组或源码。
- 用户已授权无论游戏是否运行都直接替换，无须检查游戏进程或再次请求确认，也不要主动关闭游戏。如果操作系统阻止替换，如实报告具体失败。
- 复制完成后核对两处 JAR 的文件名、版本及 SHA-256，确认游戏 mods 目录中只保留一个启用的 SuperFlatCore JAR。
- 完成时报告版本、构建结果及两处产物位置。不要把仅通过编译描述为已经过游戏实测。

## 每次工作结束后的脚本

- 每次工作完成后，执行一次 `D:\MC\PCL2\.minecraft\versions\1.20.1 forge 钻石大陆嘉豪版\cleanup_superflatcore_disabled.py`，作为收尾步骤；打包安装时在新 JAR 复制完成后执行。
- 用户明确要求不要查看该脚本内容。直接使用可用的 Python 解释器运行，不读取、展示或修改脚本源码。
- 检查脚本退出状态，并在运行后核对当前发布版 JAR 仍存在、两处 SHA-256 一致，且 mods 目录仅启用当前版本。
- 如果脚本无法执行或执行失败，如实报告；不能将未完成的清理描述为成功。

## Git 提交与远程仓库

- 用户要求每次完成新功能或已有功能的修复后，都提交到本地 Git，并推送到远程仓库。这是持续授权，日常提交和推送无须再次确认。
- SuperFlatCore 已配置远程 `origin`：`https://github.com/oritong/SuperFlatCore.git`。执行前确认当前分支及其上游，默认推送到当前分支已配置的上游。
- 默认完成流程：实现功能或修复、更新版本、完成验证、打包并替换游戏目录 JAR、提交本次相关修改、推送远程仓库并核实成功。
- 提交应包含本次相关的源码、资源、版本和必要文档，提交说明应清楚描述功能或修复及版本。
- 提交前检查差异，保留无关的已有修改；不要把构建目录、缓存、临时文件或本地依赖 JAR 混入功能提交。
- 推送使用正常提交历史，不擅自强制推送或重写已有提交。若推送失败，应如实报告具体原因及本地提交状态。
- 完成时同时报告 Git 提交号和远程推送结果。

## 游戏故障排查

- 游戏出现问题时，优先查看 `D:\MC\PCL2\.minecraft\versions\1.20.1 forge 钻石大陆嘉豪版\logs` 中的日志。

## 整合包与注册约束

- 整合包中没有 `GTLCore` 和 `GTOCore`，不得把它们当作可用依赖或目标模组。
- 注册任何机器时，必须同时提供对应的方块状态、方块模型和物品模型资源，不能只完成 Java 注册。
- 注册配方类型、配方或机器时，必须同时补齐对应的中文汉化（配方名称和机器名称）。
- 未经用户明确要求，不得自行添加额外 tooltip；只实现用户明确指定的 tooltip。

## 格雷“混沌值”机制

- **按需启用与计数规则**：默认不对普通格雷机器生效，仅显式启用的机器才追踪与衰减混沌值（归 `0` 且非运行时自动退订 tick，保持零空载开销）。
- **增减与状态规则**（`MachineSoulActivityRules` / `RecipeLogicMixin`）：底层以 `tick` 计数（`20 ticks = 1.0` 混沌值，界面直接显示数值而不带“秒”单位，如 `混沌值：12.5` / `混沌值：12.5 / 120.0`），通过 `RecipeLogic` 上的 `@Persisted(key = "superflatcoreRunningDuration")` 与 `@DescSynced` 持久化及服务端/客户端同步（沿用原持久化 NBT 键以保持旧存档向后兼容）。仅在 `RecipeLogic` 处于 `WORKING`（多方块还需 `isFormed()`）时按机器每 tick 增量累加（默认 `+1`）；进入任意非工作状态（`IDLE`、`WAITING`、`SUSPEND`、结构未成型等）时按每 tick `-5` 快速掉回 `0`。默认无全局上限，由各机器或修饰器按需封顶。
- **Java 机器接入**：
  - 机器类实现 `com.oritong.superflatcore.machine.IMachineSoulActivityMachine`（可按需重写 `getMaxMachineSoulActivityTicks()`、`getMachineSoulActivityGainPerTick()`、`getMachineSoulActivityDecayPerTick()`、`shouldDisplayMachineSoulActivity()`），或在机器定义中使用 `SFRecipeModifiers.MACHINE_SOUL_ACTIVITY` / `machineSoulActivityWithMaxTicks(long)` / `machineSoulActivityWithMaxValue(double)`。
  - 通过 `com.oritong.superflatcore.machine.MachineSoulActivityAccess` 读写、重置和计算比例（`isEnabled`、`getActivityTicks`、`getActivity`、`getActivityProgress`、`setActivityTicks`、`addActivityTicks`、`resetActivity`、`appendDisplayText`）。
- **KubeJS 机器接入**（`GTRecipeModifiersBridge`，脚本中绑定为 `GTRecipeModifiers`）：
  - 在 `.recipeModifiers([...])` 加入 `GTRecipeModifiers.MACHINE_SOUL_ACTIVITY`、`machineSoulActivityWithMaxTicks(maxTicks)` 或 `machineSoulActivityWithMaxValue(maxActivity)` 启用追踪。
  - 在修饰器、`.beforeWorking`、`.additionalDisplay` 等回调中可调用 `GTRecipeModifiers.getMachineSoulActivityTicks(machine)`、`getMachineSoulActivity(machine)`、`getMachineSoulActivityProgress(machine, maxTicks)`、`setMachineSoulActivityTicks(machine, ticks)`、`addMachineSoulActivityTicks(machine, deltaTicks)`、`resetMachineSoulActivity(machine)`、`appendMachineSoulActivityDisplay(machine, textList)`。
- **面板与 Jade 显示**：继承 `WorkableElectricMultiblockMachine` 且调用 `super.addDisplayText` 的多方块会自动在控制器面板显示混沌值（未调 `super` 时需自行调用 `MachineSoulActivityAccess.appendDisplayText`）；`MachineSoulActivityJadePlugin` 会为所有启用且允许显示的格雷单方块/多方块显示 Jade 混沌值行。

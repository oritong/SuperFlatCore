# EAEP 兼容与移植功能说明

SuperFlatCore 内置了一套针对 ExtendedAE Plus（EAEP）核心常用功能的兼容实现，移植基准为 `extendedae_plus` 1.6.4，并参考上游仓库 `GaLicn/ExtendedAE_Plus`（提交 `f47161b` 以及 v1.5.5 分页倍率实现 `3a02575`）。

当整合包中额外安装了 `extendedae_plus` 时，SuperFlatCore 会自动停用自身对应的注册项、Mixin 与客户端钩子，避免冲突。

## 已实现功能

| 功能 | 游戏内入口与行为 | 安装 EAEP 时的行为 |
| --- | --- | --- |
| 样板上传 | 样板编码终端编码按钮左侧的上传箭头。先编码，再点击箭头选择目标供应器；Shift 点击箭头可取回上一个上传的样板。 | 自动停用，交给 EAEP 处理。 |
| 配方类型搜索与映射 | 从 JEI/EMI 填入配方后自动带入分类作为搜索词；窗口内可编辑“配方类型 ID → 供应器搜索词”并管理映射，重名类型使用完整 ID。 | 使用 EAEP 实现。 |
| 唯一匹配自动上传 | 上传窗口中的“唯一匹配自动上传”开关（默认开启）。填入配方后直接编码，若仅匹配一个供应器名称组则自动上传；Shift 编码仅保留在终端内。 | 使用 EAEP 实现。 |
| 供应器置顶 | 上传窗口每行右侧的星标按钮。映射与置顶配置保存于 `config/superflatcore/pattern_upload.json`。 | 使用 EAEP 实现。 |
| 收藏材料优先填入 | 在 JEI/EMI 收藏物品或流体后，填入包含可替代材料的样板配方时会按收藏顺序优先选择，并保留 NBT。 | 由 EAEP 控制优先级，仅保留 JEMI 兼容桥接。 |
| AE 网络库存显示 | 携带已充能并接入网络的 AE 无线终端（支持 Curios 槽位）时，JEI/EMI 列表显示网络库存量与可合成标记。EMI 左下角图标可快捷开关，配置项为 `superflatcore-common.toml` 中的 `ae2NetworkStockOverlay`。 | 自动停用，交给 EAEP 处理。 |
| 扩展样板供应器分页倍率 | 通过 `superflatcore-common.toml` 中的 `eaepExtendedPatternProviderPageMultiplier` 调整方块与面板形态 ME 扩展样板供应器的页数（每页 36 格，范围 1–64，默认 2 页 / 72 格），镜像供应器同步容量随之缩放。超过 1 页时左侧工具栏显示翻页按钮，标题旁显示 `第X页/Y页`。修改后需重启游戏或重载世界，联机需双端一致。 | 自动停用，交给 EAEP 处理。 |
| 样板供应器智能阻挡 | 在 AE2、ExtendedAE（方块/面板）及 AdvancedAE 大/小供应器左侧工具栏提供“智能阻挡”开关（默认关闭，需配合原版阻挡启用）。目标已包含当前样板各输入槽至少一种合法候选材料时允许继续发配（仅匹配种类，不校验数量，忽略次级数据）。状态使用 `eap_advanced_blocking` NBT 键存储，支持内存卡复制。 | 自动停用，交给 EAEP 处理。 |
| 通用电路优先填入 | JEI/EMI 向样板终端填入配方时，若网络可合成对应等级的 `kubejs:general_circuit_*`（ULV–MAX），则优先选用该电路。 | 保持启用（整合包通用规则）。 |

> 库存覆盖显示仅在携带已联网的无线终端时启用，普通有线终端不会触发全局列表库存显示；列表中仅对网络内有库存或可合成的物品绘制数量和标记。

## 注册物品与方块

以下 11 项注册于 `superflatcore:` 命名空间下。未安装 EAEP 时，旧存档中的 `extendedae_plus:*` ID 会通过 Forge 别名与缺失映射自动迁移到对应对象并保留原有 NBT（含容器、已放置方块实体及升级卡数据）；无线标签数据继续兼容读取 `extendedae_plus_label_networks.dat`。

| ID（省略 `superflatcore:`） | 说明 |
| --- | --- |
| `wireless_transceiver` | 无线收发器。右键切换主/从端；潜行右键加频道，潜行左键减频道（手持红石火把/木棍步长为 10）；扳手右键锁定/解锁，潜行左键打开频道输入框，潜行右键拆卸。 |
| `labeled_wireless_transceiver` | 标签无线收发器。右键打开标签管理界面，同所有者/队伍且同标签的节点自动互联。 |
| `channel_card` | 频道卡。空中右键加频道、潜行右键减频道、潜行左键绑定或清除玩家/队伍信息；装入接口、供应器或总线升级槽后接入对应无线主端。 |
| `virtual_crafting_card` | 虚拟合成卡。装入 AE2/ExtendedAE 样板供应器升级槽后，CPU 发完最后一次样板即结束合成任务，不等待产物返回（兼容 AdvancedAE CPU）。 |
| `mirror_pattern_provider` | 镜像样板供应器。只读同步源供应器的样板、名称、优先级和设置，拆除不掉落镜像样板。 |
| `mirror_pattern_binding_tool` | 镜像绑定工具。潜行右键选中源供应器，右键镜像供应器绑定/解绑，潜行右键两端镜像批量框选绑定（支持 AE2、ExtendedAE、AdvancedAE）。 |
| `4x_crafting_accelerator` | 4 线程合成加速器。 |
| `16x_crafting_accelerator` | 16 线程合成加速器。 |
| `64x_crafting_accelerator` | 64 线程合成加速器。 |
| `256x_crafting_accelerator` | 256 线程合成加速器。 |
| `1024x_crafting_accelerator` | 1024 线程合成加速器。 |

无线传输相关配置位于 `superflatcore-common.toml`：默认允许跨维度（`eaepWirelessCrossDimension`），关闭后按 `eaepWirelessRange` 限制距离（默认 256 格）；基础待机能耗为 `eaepWirelessIdlePower`（默认 100 AE/t）。

## 范围说明

- 不包含 EAEP 的样板倍增/除法、供应器智能倍增、网络样板控制器、超级装配矩阵、超级切割机、实体速度卡、装配矩阵上传核心及通用无限大整数存储元件。
- `superflatcore:infinite_programmed_circuit_cell` 是专用于提供 GregTech 0–32 号编程电路的独立元件，与 EAEP 的通用无限存储元件无关。
- 普通样板上传仍遵循目标容器的过滤规则，可手动上传至允许该样板的装配矩阵样板仓。

# EAEP 功能核对

当前版本：`1.5.32-hotfix1`。

移植基准是整合包里的 `extendedae_plus-1.6.4.jar.disabled`，已用 CFR 0.152 反编译核对。
SHA-256：`d917d5c7ed095ce974a1b8135f1ebfd0dff65bb1e67b2504567afad03ec8d2ae`。
GitHub 主分支 `f47161b` 仅用于可读源码交叉核对，最终配方、模型、贴图和语言文本取自整合包 JAR。ME 扩展样板供应器的配置式页数倍率（`pageMultiplier`）移植自上游仓库 `GaLicn/ExtendedAE_Plus` 在改用扩容卡前的提交 `3a02575`（v1.5.5），并结合 `f47161b` 的分页处理适配。

## Core 实际实现的项目

| 功能 | 游戏中的入口和条件 | 安装 EAEP 后 |
| --- | --- | --- |
| 样板上传 | 样板编码终端的编码按钮左侧向上箭头。先编码，再点击箭头选择供应器；Shift 点击箭头取回上一个上传的样板。 | Core 的按钮、相关 mixin 和服务端操作停用，交给 EAEP。 |
| 配方类型搜索与映射 | 从 JEI/EMI 填入配方后，上传窗口自动带入分类。窗口内可编辑“配方类型 ID → 供应器搜索词”，或进入“映射管理”。同名类型来自多个模组时使用完整 ID。 | 使用 EAEP 的界面和配置。 |
| 唯一匹配自动上传 | 上传窗口中的“唯一匹配自动上传”开关，默认开启。填入配方后点击编码，只有一个供应器名称组匹配时上传；Shift 编码仅保留样板。 | 使用 EAEP 的实现。 |
| 供应器置顶 | 上传窗口每行右侧的星号。映射和置顶保存在 `config/superflatcore/pattern_upload.json`。 | 使用 EAEP 的实现。 |
| 收藏物品/流体优先填入样板 | 在 JEI/EMI 收藏材料，再将包含可替代材料的配方填入样板终端；按收藏顺序优先选择。原来的版本只有 EAEP 兼容补丁，1.5.5-hotfix1 补上 Core 单独运行时的实现。 | EAEP 决定优先级；Core 保留其 JEMI 兼容补丁。 |
| AE 网络库存显示 | 携带有电、已连接网络的 AE 无线终端（含 Curios 槽），约一秒后 JEI/EMI 的物品列表直接显示库存量和可制作标记。EMI 左下角、徽标和配方树按钮右侧的图标可即时开关，保存到 `superflatcore-common.toml` 的 `ae2NetworkStockOverlay`。 | Core 的同步和绘制停用，交给 EAEP。 |
| ME 扩展样板供应器可配置页数 | 通过 `superflatcore-common.toml` 的 `eaepExtendedPatternProviderPageMultiplier` 调整方块与面板形态 ME 扩展样板供应器的总页数（每页 36 格，范围 1–64，默认 2 页即 72 格）；镜像样板供应器同步容量随之缩放。超过 1 页时左侧工具栏显示翻页箭头，界面“样板”标题旁显示 `第X页/Y页`。修改后需重启游戏或重新加载世界，多人游戏需双端一致。 | Core 的容量与分页 mixin 停用，交给 EAEP。 |
| 样板供应器智能阻挡 | 在 AE2、ExtendedAE（含方块与面板）及 AdvancedAE 大/小供应器左侧工具栏切换“智能阻挡”，默认关闭；还需开启原版阻挡。目标含当前样板每个输入槽至少一种合法候选材料时，允许继续发配；只比较材料种类，不比较数量，沿用上游忽略次级数据的规则。开关保存到 NBT，并随内存卡导入/导出设置。 | Core 的逻辑、菜单同步和按钮 mixin 全部停用，交给 EAEP。 |
| 通用电路优先填入 | JEI/EMI 向样板终端填配方时，在合法候选中优先选择网络可制作的 `kubejs:general_circuit_*`，ULV 至 MAX。没有单独物品或开关。 | 仍生效，这是整合包额外规则。 |

库存显示不是单独的方块、物品或终端。只有网络中有库存或存在制作样板的物品才显示数字/标记；只有普通有线终端、没有携带无线终端时，不会启用这个全局列表显示。

## 1.5.6 新增的物品和方块

下面 11 个注册 ID 从 1.5.7 起使用 `superflatcore:` 命名空间。不安装 EAEP 时，旧 `extendedae_plus:*` 名称通过 Forge 别名和缺失映射转为对应的 SFC 对象；背包、容器、已放置方块、方块实体及升级卡的 NBT 保持原样。保存后使用 SFC 注册名。旧名称仅作为兼容查询别名，不额外注册重复物品。安装 EAEP 时 Core 不注册这些内容、不启用转换，也不挂载对应资源包或应用移植 mixin。可在 JEI/EMI 搜索中文名、完整 ID，或从原版“功能方块”及 GT 物品分页取得。

| ID（省略 `superflatcore:`） | 功能/使用方法 |
| --- | --- |
| `wireless_transceiver` | 无线收发器。右键切换主从；潜行右键加频道，潜行左键减频道；红石火把/木棍步长为 10。扳手右键锁定/解锁，潜行左键打开频道输入框，潜行右键拆卸。 |
| `labeled_wireless_transceiver` | 标签无线收发器。右键打开标签管理界面，同所有者/队伍、同标签加入同一网络。 |
| `channel_card` | 频道卡。空中右键加频道、潜行右键减频道，潜行左键绑定/清除玩家和队伍信息。放入接口、供应器或支持的总线升级槽后连接对应无线主端。 |
| `virtual_crafting_card` | 虚拟合成卡。放入 AE2/ExtendedAE 样板供应器的升级槽，当前 CPU 成功发出最后一次样板后完成任务，不等待最终产物返回。兼容 AdvancedAE CPU。 |
| `mirror_pattern_provider` | 镜像样板供应器。只读同步源供应器的样板、名称、优先级和设置；拆除不会掉落复制的样板。 |
| `mirror_pattern_binding_tool` | 镜像绑定工具。潜行右键源供应器选中；右键镜像供应器绑定/解绑；潜行右键两端镜像选择区域批量绑定。支持 AE2、ExtendedAE 和 AdvancedAE 供应器。 |
| `4x_crafting_accelerator` | 4 线程合成加速器，加入 AE2 合成 CPU 多方块。 |
| `16x_crafting_accelerator` | 16 线程合成加速器。 |
| `64x_crafting_accelerator` | 64 线程合成加速器。 |
| `256x_crafting_accelerator` | 256 线程合成加速器。 |
| `1024x_crafting_accelerator` | 1024 线程合成加速器。 |

原来的 `extendedae_plus_label_networks.dat` 文件名保持兼容，已有无线标签、频道和绑定继续使用；只有以上 11 个物品、8 个方块及对应的 3 个方块实体参与转换，其他 EAEP 内容不映射。

无线默认允许跨维度；关闭 `eaepWirelessCrossDimension` 后使用 `eaepWirelessRange`（默认 256 格）。`eaepWirelessIdlePower` 默认 100 AE/t。

适配时修正了构造器注入选择、无线区块卸载清理、相邻收发器连接类型递归；虚拟合成在成功下发后、CPU 本轮计数更新完成后结算，避免失败下发提前完成或结束其他 CPU 的同配方任务。

## 不能当作已移植的功能

Core 没有实现 EAEP 的样板倍增/除法按钮、供应器智能倍增、网络样板控制器、超级装配矩阵、超级切割机、实体速度卡、无限大整数存储元件等。

Core 的 `infinite_programmed_circuit_cell` 是只提供 GT 编程电路 0–32 的独立元件，并不是 EAEP 的通用无限存储元件。
Core 的样板数量输入上限修改也不是 EAEP 的样板倍增界面。

按本次要求不增加装配矩阵上传核心，也不增加需要该核心的自动上传路线。普通上传仍尊重目标容器过滤规则，可手动选择允许该样板的矩阵样板仓。

## 1.5.5-hotfix1 的修复

- 上传按钮只使用 AE2 的 tooltip 渲染，移除同时显示的原版 tooltip。
- 补齐映射、唯一匹配自动上传、置顶和收藏优先的 Core 实现。
- JEI 15.74 的原渲染方法会复用局部变量槽 0，不能使用原来的实例方法末尾注入；改为保留原方法、再调用库存覆盖绘制的包装方法。
- 检查实际 AE2 15.4.10 的按钮构造器、JEI/EMI 配方转移及优先级注入位置，避免把只通过 Java 编译误当成注入有效。

验证范围：构建、规则测试、实际 AE2/ExtendedAE/AdvancedAE/EMI 依赖字节码检查，以及资源引用/汉化/升级面板布局检查。没有以这些检查替代游戏内视觉/交互实测。

## 1.5.31 智能阻挡迁移

参考 `GaLicn/ExtendedAE_Plus` 的 `f47161b4991513a3e8097028f5efc9a50bfa0fcf` 中 AE2/AdvancedAE 的 `PatternProviderLogicAdvancedMixin`，迁移智能阻挡；不包含智能倍增、网络控制器全局开关等功能。NBT 继续使用上游的 `eap_advanced_blocking` 键，缺失时默认关闭。客户端只发送当前菜单的切换动作，显示状态由服务端 `GuiSync` 回传；检测到 `extendedae_plus` 时，全部新增 mixin 由现有插件停用。

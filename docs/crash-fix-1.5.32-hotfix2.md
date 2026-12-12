# 1.5.32-hotfix2 登录失败与再次进入世界闪退修复

## 日志证据

检查整合包 `logs/latest.log`、`logs/debug.log` 和 2026-12-12 两份服务端崩溃报告：

- 20:03:03 首个内置服务器启动；20:03:13 登录在 Forge 握手阶段以 `ConcurrentModificationException` 断开，客户端尚未创建 `ClientLevel`。
- 此后没有停止首个服务器的记录；20:04:01 读取该存档锁时出现 `OverlappingFileLockException`，旧服务器仍保存并运行。
- 20:04:17 再次启动内置服务器，20:04:19 XaeroLib 拒绝同时运行两个服务器：`Multiple servers running at once is not supported!`。
- 新服务器崩溃后的全局清理又使旧服务器在 20:04:23 触发 FTB Essentials `FTBEWorldData.instance` 空指针。

## 修复

实际 Forge 47.4.10 的 `HandshakeHandler.sentMessages` 是普通 `ArrayList`：服务器线程在 `tickServer` 中 `add`，Netty 线程在 `handleIndexedMessage` 中 `removeIf`，另有 `isEmpty`、`contains` 读取。并发增加和删除可使 `removeIf` 抛出上述异常。构造完成时改用同步列表，让这些操作共享同一把锁，保留消息索引及确认语义。

原版登录监听器断开时只显示错误页面；`Minecraft.clearLevel(Screen)` 又仅在 `level != null` 时等待内置服务器停止。补丁在本地登录失败时调用清理，并在尚无客户端世界时、清空服务器引用前调用正常 `halt(false)`、通过 `managedBlock` 等待保存和 `ServerStoppedEvent` 完成，再重置本地服务器标记。原断开原因及错误页面继续显示。已进入的世界仍走原有清理流程，远程登录失败不触发本地登录清理。

## 验证边界

`verifyLoginCrash` 执行编译后的三个注入方法，并核对开发依赖及可指定的实际 Forge JAR 的调用点：

- 用线程屏障确定性复现旧列表的 `ConcurrentModificationException`。
- 修复后的列表进行 10,000 次跨线程发送、查找及确认，检查无索引丢失且最终清空。
- 以不访问真实存档的替身执行登录失败清理，确认等待保存和停止完成后才释放引用，并覆盖连续两次失败、无服务器、远程连接及已有客户端世界。

运行示例：`gradlew.bat verifyLoginCrash -PforgeRuntimeJar=<实际 Forge universal.jar> --offline`。

本次使用游戏实际 Forge 47.4.10 universal JAR 运行该验证，并执行 Gradle Wrapper 的 `build`、`check`、`reobfJar`，全部通过。原有上传集成验证通过 `jeiRuntimeJar` 参数使用游戏实际 JEI 15.74.0.232。

这些检查覆盖线程竞争、注入方法行为及依赖调用点；不等同于完整整合包进入游戏实测。

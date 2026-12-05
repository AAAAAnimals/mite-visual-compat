# 构建与测试

需要 64 位 JDK 25，首次构建需联网获取 Gradle 与 Fabric / Minecraft 开发依赖。使用仓库附带的 Gradle Wrapper 9.7.1、Fabric Loom 1.18.3。

Windows 构建：`.\gradlew.bat --no-daemon --max-workers=2 assemble`；Linux / macOS 使用 `sh ./gradlew`。

视觉兼容现有测试需要合法取得的 Nanke 资源包、Kappa_v5.3.zip、对应诊断对照包、原版 26.3 JAR 和 MITE JAR。它们不随仓库分发；构建产物不包含这些资源。运行测试任务 `visualCompatibilityTest` 时必须同时提供五个参数：`-PnankePack=... -PkappaPack=... -PkappaFixture=... -PvanillaJar=... -PmiteJar=...`，缺失时明确失败。普通 assemble 不代表该资源集成测试通过。

本次从原模块源码执行 Java 25 编译，核对类集合与现用 JAR 的代码指令、签名和资源；现有离线测试通过 1 项。公开 Gradle 导出配置未在全新环境执行完整构建，不宣称已验证全新环境构建成功；本轮未启动游戏。

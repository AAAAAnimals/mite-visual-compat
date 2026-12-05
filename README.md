# MITE Visual Compatibility · 视觉兼容

**作者与维护：Animal** · 版本 **0.2.1** · Minecraft **26.3** · **仅客户端**

MITE 客户端视觉兼容补丁。针对已核对的 Kappa 5.3、Iris 1.11.7+mc26.3 和 Nanke 本地材质包，使用版本及资源哈希门禁修正透明裁剪、草地材质与特定折射路径。不是任意光影或材质包的通用修复器。

## 下载与安装

从本仓库 [Releases](https://github.com/AAAAAnimals/mite-visual-compat/releases) 下载 `[视觉兼容]mite-visual-compat-0.2.1.jar`，放入游戏实例的 `mods` 目录。同一模组只保留一个版本，替换前先备份。

需要 Minecraft Java 26.3、64 位 Java 25 和 Fabric Loader 0.19.5 或兼容版本。Iris 钩子只在 `1.11.7+mc26.3` 启用，Kappa / Nanke 适配受代码中指定版本、文件名及 SHA-256 门禁约束；其他版本会跳过对应修复。

这些依赖不随本项目 JAR 打包，独立下载并遵守各自许可。本 Mod 不应安装到专用服务器上。

## 源码、网站与问题反馈

- 源码：https://github.com/AAAAAnimals/mite-visual-compat
- 网站：https://github.com/AAAAAnimals/mite-visual-compat
- 问题反馈：https://github.com/AAAAAnimals/mite-visual-compat/issues

发布 JAR 内的 `fabric.mod.json` 已包含 `contact.sources`、`contact.homepage` 和 `contact.issues`，供 Mod Menu 等模组菜单识别。作者为 Animal，许可标识为 `LicenseRef-Animal-Noncommercial`。

## 许可与禁止售卖

**未经 Animal 另行明确书面许可，禁止出售、转售、兜售本 Mod，禁止搭配本 Mod 制作收费整合包、付费下载或以其他形式捆绑售卖，也禁止以整理费、打包费等名义变相收费。**

适用范围及完整条款见 [LICENSE](LICENSE)，第三方权利见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。此许可允许个人非商业使用和按条款免费分享，不是标准 MIT 许可。它仅覆盖 Animal 有权许可的贡献，不改变 MITE 本体及其他第三方的许可。

## 构建与验证

构建依赖和测试方式见 [BUILDING.md](BUILDING.md)，本次验证范围见 [RELEASE_NOTES.md](RELEASE_NOTES.md)。源码从对应模块导出，未包含账号、存档、日志、缓存、完整 Minecraft 或其他第三方资源包。

[English](README.md) | **简体中文**

# Yumehub

> **Yumehub** 取自 **@YumeYuka** 的 **Yume** 和 **GitHub** 的 **hub**

Yumehub 是一个为了解决 GitHub Mobile For Android (Github 官方应用) 的缺点而开发的开源第三方客户端。支持Github Mobile 的所有功能，
目标是完全替代官方客户端,除了客户端基本功能外,未来将考虑加入一些扩展性功能

## 背景

长期以来，官方 GitHub Android 客户端的体验一直是一坨垃圾，但官方似乎根本没有修复的打算。甚至为了推销 Copilot，直接把原本应该放在导航栏的功能替换成了 Copilot Chat。这种破坏原有导航逻辑的行为几乎在每个页面都能看到。

UI 上的倒退还只是一部分，更难以接受的是性能问题。打开任何一个仓库或 PR，比内容先出现的永远是转圈。与其等待官方的修复优化,不如就此彻底重写一切.

## 状态

v1.0.0 是首个公开版本，覆盖下列日常使用功能。与 GitHub Mobile 功能完全对齐是长期目标，不是 v1 的承诺。
各版本内容见 [CHANGELOG.md](../CHANGELOG.md)。

## 功能

- GitHub OAuth 登录，支持两步验证确认和多账号
- 主页（收藏与我的工作项）、探索动态、发现与搜索
- 仓库：文件、分支、提交历史、带应用内下载的 Releases、Actions 与讨论
- Issue 与 Pull Request：列表、筛选、详情、评论、元数据、检查、diff 与提交
- 通知、个人资料、关注者与星标仓库
- 原生 Markdown 渲染与代码查看/编辑器
- 英文和简体中文界面，支持接管 github.com 链接

## 安装

从 [Releases](https://github.com/YumeYuka/Yumehub/releases) 下载已签名的 `arm64-v8a` APK，并用
`SHA256SUMS.txt` 校验。需要 Android 13（API 33）或更高版本。

## 构建

```bash
git clone --recurse-submodules https://github.com/YumeYuka/Yumehub.git
cd Yumehub
bash ./gradlew :app:assembleDebug
```

来自 GitHub Packages 的依赖（Miuix、Lucide）需要令牌：在 `local.properties` 中设置 `gpr.user` 和
`gpr.key`，或导出 `GITHUB_ACTOR` 和 `GITHUB_TOKEN`。验证方式见 [CONTRIBUTING.md](../CONTRIBUTING.md)，
发布流程见 [RELEASING.md](RELEASING.md)。

## 许可证

[AGPLv3](../LICENSE)


# 创意工坊上传器

**在 Android 手机上上传和管理 Steam 创意工坊内容。**

![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Steam Workshop](https://img.shields.io/badge/Steam-Workshop-1B2838?logo=steam&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow)

> 非 Valve 官方项目，与 Valve、Facepunch 及相关游戏开发商没有隶属关系。
>
> 本文介绍的是项目本身，不绑定某一个版本。具体更新内容请查看 `CHANGELOG.md` 和 Releases。

## 中文

### 项目简介

创意工坊上传器是一款原生 Android 应用，用来把模组直接上传到 Steam 创意工坊，并在手机上管理已经发布的内容。

它不需要打开电脑，不需要安装 SteamCMD，也不需要借助 Windows 模拟器或网页套壳。登录 Steam 账号后，选择目标游戏、选中模组文件和预览图、填写标题与简介，就可以发布到该游戏的创意工坊。

项目的目标很直接：把原本分散在桌面客户端、命令行和网页之间的上传流程，压缩成手机上几步就能完成的操作。

### 为什么做这个

到了 2026 年，Steam 创意工坊的官方主流上传方式仍然围绕桌面 Steam 客户端和 SteamCMD 展开。作者通常需要先打开电脑，准备好游戏要求的目录结构，处理预览图，再通过客户端表单或命令行上传、填写信息、发布。SteamCMD 的步骤更多，对不熟悉命令行的人也不友好；桌面客户端的界面同样不是为移动端准备的。

很多模组作者并不总在电脑前。有时只是想改一个标题、换一张封面、把可见性从私密改成公开，或者临时上传一个小更新，却必须重新回到电脑上走一遍完整流程。

这个项目就是为了解决这个断层：让创意工坊的日常上传和维护可以在手机上完成，界面尽量简洁，操作尽量少绕路。

### 主要功能

- **Steam 账号登录**：使用 Steam 客户端协议登录，支持保存登录态，减少重复输入账号密码。
- **多游戏支持**：登录后可以按 App ID、中文名或英文名搜索目标游戏，选择要发布到的创意工坊，不再局限于 Garry's Mod。
- **工坊上传与发布**：选择模组文件，填写工坊标题、简介和可见性，上传到 Steam Cloud 后发布到当前选择的游戏。
- **GMod 文件夹打包**：在 Garry's Mod 下可以直接选择文件夹，自动打包为 `.gma`；其他游戏则上传已经打包好的模组文件。
- **集中管理已发布内容**：按账号读取所有游戏下的已发布工坊物品，支持按游戏分类、按可见性筛选、按标题或物品 ID 搜索。
- **数据查看与排序**：查看封面、标题、简介、浏览量、订阅量、收藏量等数据，并可按更新时间、创建时间、浏览量或订阅量排序。
- **详情页快速打开**：先用列表中已有的标题、封面、简介和统计数据打开详情，完整数据与图片在点击“刷新”后再拉取，评论区异步加载，减少等待。
- **所有者控制**：可修改标题、简介、可见性、标签和内容描述词；支持删除物品、回复评论和删除评论。
- **网页端功能入口**：图片/视频、贡献者、相关链接、允许留言开关、关联 DLC/必需物品等属于 Steam 网页端私有功能，App 内保留入口并明确标注，点击后跳转系统浏览器，不做“只在本地显示、实际不同步”的假功能。
- **轻量原生界面**：使用 Android 原生界面，不依赖大型网页框架；当前 APK 约 11MB，适合在手机上日常使用。

### 使用流程

1. 登录 Steam 账号。
2. 搜索并选择目标游戏。
3. 选择模组文件；GMod 可以直接选择文件夹自动打包。
4. 选择 512×512 预览图，填写标题、简介和可见性。
5. 上传并发布到该游戏的创意工坊。
6. 在“管理模组”里查看、筛选、编辑或删除已发布内容。

### 适用人群

- Garry's Mod、Left 4 Dead 2 等支持创意工坊的游戏模组作者。
- 经常不在电脑前，但需要临时更新工坊内容的作者。
- 想快速修改标题、简介、可见性或封面的维护者。
- 希望有一个比 SteamCMD 更轻量的移动端工具的用户。
- 想参与 Android / Steam 客户端协议相关开发的开源贡献者。

### 使用前提

- Android 8.0（API 26）及以上。
- 一个可以正常登录 Steam 的账号。
- 目标游戏已经在你自己的 Steam 账号库中，并且该游戏启用了 Steam 创意工坊。Steam 的发布权限绑定到游戏；没有拥有该游戏时，发布会失败并可能返回 `AccessDenied`。
- 网络能够连接 Steam 客户端服务和商店。部分地区需要配合加速器使用。
- 非 GMod 游戏需要自行准备该游戏支持的模组格式；App 只负责原样上传，不转换文件格式。

### 安装

1. 在 Releases 页面下载最新的 APK。
2. 在 Android 设置中允许当前文件管理器或浏览器“安装未知应用”。
3. 安装并打开 App，使用自己的 Steam 账号登录。

如果之前安装的是不同签名的修改版，需要先卸载旧版再安装；同签名版本可以直接覆盖升级。

### 从源码构建

环境要求：JDK 17、Android SDK 34、Gradle。

```bash
git clone <你的仓库地址>
cd <仓库目录>
./gradlew assembleDebug
```

构建完成后，APK 通常位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

项目所需的部分 JavaSteam、protobuf 和 Kotlin 依赖存放在 `libs/`。仓库不包含签名密钥；正式发布时请使用自己的 release keystore，并妥善保管。

### 隐私、限制与说明

- 账号密码只用于连接 Steam 客户端协议，不会上传到开发者自建的第三方服务器。仍建议只在可信的构建版本中输入账号。
- 本项目不绕过 Steam 的游戏拥有校验和创意工坊权限，也不提供任何“无游戏强行发布”的能力。
- App 只上传用户选中的文件，不对模组格式做转换；文件是否符合游戏要求由作者自己负责。
- Steam 的客户端接口和网页端能力可能变化，部分功能可能随平台更新而失效。
- 图片/视频、贡献者、相关链接等网页端私有功能无法通过公开客户端接口写入，因此只提供跳转入口，不伪造同步。
- 本项目是非官方工具，使用风险由使用者自行承担。

### 参与贡献

欢迎提交 Issue、功能建议和 Pull Request。提交前请尽量说明复现步骤、Android 版本、目标游戏和 Steam 返回的错误信息。不要在仓库、日志或截图中暴露账号密码、Steam Guard 验证码、会话令牌或签名密钥。

### 许可证

本项目使用 MIT License，允许修改、分发和商用。Steam、Valve 及各游戏相关的商标和内容权利归各自权利人所有，详见 `NOTICE.md`。

---

## English

### What it is

Steam Workshop Uploader is a native Android app for publishing mods to the Steam Workshop and managing published items from a phone.

It does not require a PC, SteamCMD, a Windows emulator, or a web-wrapper. After signing in with a Steam account, you choose the target game, pick the mod file and preview image, fill in the title and description, and publish to that game's Workshop.

The goal is simple: compress the upload flow that is normally split across a desktop client, a command line, and a website into a few steps on a phone.

### Why this exists

As of 2026, the main official way to publish to the Steam Workshop still revolves around the desktop Steam client and SteamCMD. Authors usually need to open a computer, prepare the folder structure required by the game, handle preview images, and then upload, fill in metadata, and publish through a desktop form or a set of command-line steps. SteamCMD is especially unfriendly to people who do not work with terminals every day, and the desktop client was not designed for mobile use.

Mod authors are not always at a computer. Sometimes they only want to change a title, replace a cover, switch visibility from private to public, or push a small update. Yet they still have to go back to a PC and repeat the whole flow.

This project closes that gap: routine Workshop publishing and maintenance can be done on a phone, with a simple interface and fewer detours.

### Features

- **Steam sign-in**: signs in through the Steam client protocol and can remember the session.
- **Multiple games**: search for a target game by App ID, Chinese name, or English name, then publish to its Workshop instead of being limited to Garry's Mod.
- **Workshop upload and publish**: choose a mod file, enter a title, description, and visibility, upload to Steam Cloud, and publish to the selected game.
- **Garry's Mod folder packing**: for GMod, select a folder and let the app pack it into `.gma`; for other games, upload an already-packed mod file.
- **Unified library**: read published Workshop items across all games on the account, with game filters, visibility filters, and search by title or item ID.
- **Stats and sorting**: view covers, titles, descriptions, views, subscriptions, and favorites; sort by update time, creation time, views, or subscriptions.
- **Fast detail view**: open a detail page immediately with the data already shown in the list, refresh full details and images on demand, and load comments asynchronously.
- **Owner controls**: edit title, description, visibility, tags, and content descriptors; delete items; reply to and delete comments.
- **Web-only entries are labelled**: images/videos, contributors, related links, the comments toggle, and DLC/required-item links are private Steam web features. The app keeps an entry point and clearly marks it, opening the item page in the system browser instead of pretending to sync.
- **Lightweight native UI**: built with native Android views rather than a heavy web framework. The current APK is about 11 MB.

### Typical flow

1. Sign in to Steam.
2. Search for and select the target game.
3. Pick the mod file; for GMod, pick a folder and let the app pack it.
4. Pick a 512×512 preview image, then enter a title, description, and visibility.
5. Upload and publish to that game's Workshop.
6. Open "Manage mods" to view, filter, edit, or delete published items.

### Who it is for

- Mod authors for Garry's Mod, Left 4 Dead 2, and other Workshop-enabled games.
- Authors who are away from their PC but need to update a Workshop item.
- Maintainers who want to change a title, description, visibility, or cover quickly.
- Users who want a lighter mobile alternative to SteamCMD.
- Open-source contributors interested in Android and the Steam client protocol.

### Requirements

- Android 8.0 (API 26) or newer.
- A Steam account that can sign in normally.
- The target game must be in your own Steam library and must have Steam Workshop enabled. Publishing permission is tied to the game; without owning it, publishing will fail and may return `AccessDenied`.
- Network access to Steam's client service and store. An accelerator may be required in some regions.
- For games other than GMod, prepare a mod file in the format the game expects. The app uploads the file as-is and does not convert formats.

### Install

1. Download the latest APK from Releases.
2. Allow "install unknown apps" for the browser or file manager you use.
3. Install, open the app, and sign in with your Steam account.

If a previous build was signed with a different key, uninstall it first. Builds with the same signature can be installed over each other.

### Build from source

Requirements: JDK 17, Android SDK 34, and Gradle.

```bash
git clone <your-repository-url>
cd <repository-directory>
./gradlew assembleDebug
```

The APK is normally written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Some JavaSteam, protobuf, and Kotlin dependencies are kept in `libs/`. The repository does not include a signing key. Use your own release keystore for distribution and keep it safe.

### Privacy, limits, and notes

- Credentials are used only to connect to the Steam client protocol and are not sent to a developer-operated third-party server. Still, only enter your account in a build you trust.
- The project does not bypass Steam's game-ownership check or Workshop permissions, and it does not offer "publish without owning the game".
- The app uploads the selected file as-is and does not convert mod formats. It is the author's responsibility to provide a file the game accepts.
- Steam client APIs and web features can change; some functionality may break after platform updates.
- Images/videos, contributors, related links, and other private web features cannot be written through public client APIs. The app only provides a browser entry point and does not fake synchronization.
- This is an unofficial tool. Use it at your own risk.

### Contributing

Issues, feature requests, and pull requests are welcome. Please include reproduction steps, Android version, target game, and the Steam error message when reporting a bug. Never expose passwords, Steam Guard codes, session tokens, or signing keys in issues, logs, or screenshots.

### License

MIT License. You may modify, distribute, and use it commercially. Steam, Valve, and game-related trademarks and content remain the property of their respective owners. See `NOTICE.md` for details.

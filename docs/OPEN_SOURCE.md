# 开源发布清单

## 1. 先确认这三件事

- 仓库名：建议 `workshop-uploader-android` 或 `gmod-workshop-uploader`。
- 许可证：本仓库默认 MIT；如果你要改，先改 `LICENSE` 和 `README`。
- 作者署名：把 `README` 和 `LICENSE` 里的“Workshop Uploader contributors”改成你的名字/ID。

## 2. 上传前检查

不要把以下内容提交到公开仓库：

- `local.properties`（含本机 SDK 路径）
- `*.jks` / `*.keystore` / `keystore.properties`
- `.gradle/`、`build/`、`app/build/`
- 含账号、密码、token、SteamID 的日志和截图

本目录已经通过 `.gitignore` 排除这些内容；`APK/创意工坊上传器_v2.6.apk` 是特意保留的成品，可以提交或放到 Release。

## 3. GitHub / Gitee 发布步骤

```bash
cd 创意工坊上传器_v2.6_开源
git init
git add .
git commit -m "创意工坊上传器 v2.6 开源"
git branch -M main
git remote add origin <你的仓库地址>
git push -u origin main
```

然后在仓库页面：

1. 新建 Release，标签建议 `v2.6`。
2. 上传 `APK/创意工坊上传器_v2.6.apk` 作为 Release 附件。
3. Release 说明直接复制 `CHANGELOG.md` 的 v2.6 段落。
4. 仓库简介写清楚：Android / Steam 多游戏创意工坊 / JavaSteam / 非官方。
5. 不要上传签名密钥；让贡献者用自己的 debug 签名构建。

## 4. 建议开启的仓库设置

- Issues：开启，用于收 bug。
- Discussions：可选，用于功能讨论。
- Security：开启私密漏洞报告。
- Actions：可选，加一个 Android CI 只做 `assembleDebug` 编译检查，不发布签名包。

## 5. 不建议做的事

- 不要承诺“所有 Steam 网页端功能都能改”；接口层面做不到。
- 不要把“需要加速器”说成 App 的 bug。
- 不要在仓库里放真实账号密码或 token 截图。

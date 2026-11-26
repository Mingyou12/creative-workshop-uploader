# 第三方组件与许可证

本项目自身以 MIT License 发布。以下为随 APK/源码一起分发的第三方组件及许可证说明。

| 组件 | 用途 | 许可证 | 项目地址 |
|---|---|---|---|
| JavaSteam 1.6.0 | Steam 客户端协议（CM/TCP、登录、上传、UGC） | MIT | https://github.com/Longi94/JavaSteam |
| protobuf-java 4.29.2 | Steam protobuf 消息序列化 | BSD-3-Clause | https://github.com/protocolbuffers/protobuf |
| Kotlin stdlib / kotlinx-coroutines | JavaSteam 运行时依赖 | Apache-2.0 | https://kotlinlang.org |
| Ktor client / IO | JavaSteam HTTP/WebSocket 相关依赖 | Apache-2.0 | https://ktor.io |
| OkHttp / Okio | HTTP 客户端依赖 | Apache-2.0 | https://square.github.io/okhttp |
| BouncyCastle | 加密算法 | MIT | https://www.bouncycastle.org |
| Apache Commons / slf4j | 通用工具与日志 | Apache-2.0 / MIT | https://commons.apache.org |

## 说明

- `libs/javasteam-1.6.0-full.jar` 是把 JavaSteam 1.6.0 与 Steam 官方 protobuf 生成类合并后的可离线构建包，避免首次构建时再去拉取 protobuf 生成源码。
- 原始 JavaSteam 的 MIT 许可证全文见 `third_party/JavaSteam-LICENSE.txt`。
- fastgmad 的 MIT/Apache 许可证见 `third_party/` 目录；本项目没有直接复制 fastgmad 源码，仅保留许可证以备参考。
- 发布 APK 或再分发时，请保留本 NOTICE 与对应许可证文件。

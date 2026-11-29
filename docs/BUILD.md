# 构建与常见问题

## 1. 最快构建方式

用 Android Studio 打开项目，Gradle Sync 后直接 Run。

命令行构建：

```bash
echo "sdk.dir=/你的/Android/Sdk" > local.properties
./gradlew assembleDebug
```

产物：

```
app/build/outputs/apk/debug/app-debug.apk
```

## 2. 依赖说明

`libs/` 里已经放了 JavaSteam 1.6.0 及其运行时依赖，`app/build.gradle` 使用：

```gradle
implementation fileTree(dir: 'libs', include: ['*.jar'])
```

不需要再写 `in.dragonbra:javasteam` 的 Maven 坐标。若删除 `libs/javasteam-1.6.0-full.jar` 改用 Maven 依赖，必须确认该版本是否包含 `SteamUnifiedMessages` 所需的 protobuf 生成类，否则会出现 `ClassNotFound` 或 protobuf builder 找不到。

## 3. 常见错误

### `SDK location not found`

没有 `local.properties` 或路径不对。创建一个：

```properties
sdk.dir=/path/to/Android/Sdk
```

### `Duplicate class ... protobuf`

不要把原始 `javasteam-1.6.0.jar` 和合并后的 `javasteam-1.6.0-full.jar` 同时放进 `libs/`。本仓库只保留后者。

### 安装失败 / 签名冲突

v2.6 成品使用调试签名。若你本地重新构建，签名不同，必须先卸载旧版再安装。正式发布请生成自己的 release keystore，并妥善保管。

### 登录失败 `InvalidPassword`

- 确认账号密码正确，且没有触发 Steam 的登录保护。
- 国内网络先开加速器；Steam CM 连接不稳定时会表现为认证失败。
- 不要在公开仓库/截图里暴露账号、密码、refresh token。

### 上传失败 `TooManyPending` / HTTP 403

Steam 对同一时间待处理上传数量有限制，等几分钟再试；403 通常是 Cloud 上传地址或网络问题，换网络/加速器后重试。

## 4. 发布 release APK

在 `app/build.gradle` 中添加自己的 `signingConfigs`，不要提交密钥。示例：

```gradle
android {
    signingConfigs {
        release {
            storeFile file("../keystore/release.jks")
            storePassword System.getenv("STORE_PASSWORD")
            keyAlias System.getenv("KEY_ALIAS")
            keyPassword System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
            minifyEnabled false
        }
    }
}
```

## 5. 版本号

- `versionCode` 必须递增，否则不能覆盖安装。
- `versionName` 仅展示用。
- v2.6 基线：`versionCode 16`、`versionName 2.6`、`applicationId com.gmod.workshop2`。

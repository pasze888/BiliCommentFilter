# BiliCommentFilter

一个面向 Bilibili Android 客户端的 LSPosed 模块，用于按用户名、评论关键词和用户等级隐藏评论。

> 本项目与哔哩哔哩官方无关。使用风险自负。

## 功能

- **按用户名过滤**：每行一个用户名，不区分大小写，用户名包含该文本即隐藏
- **按评论内容过滤**：每行一个关键词，内容包含关键词即隐藏
- **按用户等级过滤**：隐藏等级低于设定值的评论及其楼中楼
- **单页设置界面**：保存后约 1 秒生效

## 兼容性

- Bilibili 9.11.0（`tv.danmaku.bili`）已测试
- `scope.list` 同时声明了 `tv.danmaku.bilj` 和 `com.bilibili.app.in`，未验证
- Android 8.0+（`minSdk 26`）
- LSPosed / libxposed API 102（LSPosed 2.2.1 已测试）

## 安装

1. 从 [Releases](https://github.com/pasze888/BiliCommentFilter/releases) 下载并安装 APK。
2. 在 LSPosed 管理器中启用模块，作用域勾选 Bilibili。
3. 强制停止 Bilibili 后重新打开。
4. 打开 BiliCommentFilter 设置页配置规则并保存。

> 如果设备上已有不同签名的旧版本，请先卸载再安装。

## 配置

设置同时保存在模块 App 的本地 SharedPreferences 和 LSPosed 远程偏好存储中，钩子进程通过 libxposed API 读取，因此修改后无需重启 Bilibili 即可在约 1 秒内生效。

三种过滤器相互独立，可以同时启用；关闭总开关后所有规则都不生效。

## 构建

需要 Android SDK 36 和 JDK 17+。

```bash
./gradlew :app:assembleDebug
```

Debug APK 输出：

```text
app/build/outputs/apk/debug/app-debug.apk
```

Release 构建：

```bash
./gradlew :app:assembleRelease
```

Release 签名从根目录的 `keystore.properties` 读取，keystore 文件由其中的 `storeFile` 指定。`keystore.properties` 和 `keystore/` 均已加入 `.gitignore`；没有这些文件时 release 产物为 unsigned。

## 隐私

- 模块不申请网络权限，不上传任何数据
- 用户名、关键词和等级设置只保存在本地及 LSPosed 配置中

## 许可证

[MIT](LICENSE)

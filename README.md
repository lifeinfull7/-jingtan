# VaultGram 密匣 (Android Native Kotlin) — v1.0.01

类 Telegram / Signal 交互体验的**100% 纯离线本地聊天与原图原视频归档 App**。

## 核心特性
- **系统级纯离线**：`AndroidManifest.xml` 未申请 `INTERNET` 权限，从操作系统层面保证零网络访问。
- **无限新建聊天 / 群组**：支持自定义名称、Emoji 图标、主题色与备注，支持置顶、搜索、编辑与删除。
- **无损原图 / 原视频 / 任意文件**：通过系统文件选择器多选发送，按原始字节直存本机 `filesDir/vault_media/`，零压缩；支持全屏缩放看原图、内置播放器看原视频、一键导出原文件到手机。
- **全量 `.vgram` 备份与恢复**：将所有聊天数据库记录与原始媒体打包为 `.vgram` 归档文件，支持**合并导入**与**覆盖恢复**两种模式。

## 版本信息
- `versionName`: `1.0.01`
- `versionCode`: `10001`
- `applicationId`: `com.vaultgram.app`
- `minSdk`: 26 (Android 8.0+) / `targetSdk`: 34

## GitHub Actions 自动打包 APK 步骤
1. 在 GitHub 创建一个新仓库（公开或私有均可）。
2. 解压本压缩包，将所有文件推送到仓库的 `main` 分支：
   ```bash
   git init
   git add .
   git commit -m "Release VaultGram v1.0.01"
   git branch -M main
   git remote add origin https://github.com/<你的用户名>/<你的仓库名>.git
   git push -u origin main
   ```
3. 打开 GitHub 仓库的 **Actions** 页面，等待 `Build VaultGram APK (v1.0.01)` 运行完成（约 2~4 分钟）。
4. 在运行结果的 **Artifacts** 中即可直接下载：
   - `VaultGram-v1.0.01-debug.apk`
   - `VaultGram-v1.0.01-release.apk`
5. 如需自动创建 GitHub Release，可推送标签：`git tag v1.0.01 && git push origin v1.0.01`。

### （可选）配置正式签名 Keystore
默认情况下，CI 会在未配置正式签名时自动回退签名，确保生成的 Release APK 可直接安装到手机。如需使用自己的正式签名，在 GitHub 仓库 **Settings → Secrets and variables → Actions** 中添加以下 4 个 Secret：
- `KEYSTORE_BASE64`（你的 `.jks` 文件经 Base64 编码后的字符串）
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

# KTools 发版指南

## 概述

本文档说明如何为 KTools 应用发版。发版流程包括构建 Release APK、创建 Git Tag、发布到 GitHub Releases。

## 前置条件

### 1. 安装 GitHub CLI

访问 https://cli.github.com/ 下载并安装 GitHub CLI。

### 2. 登录 GitHub CLI

```bash
gh auth login
```

按照提示完成登录授权。

### 3. 确认仓库配置

- **源码仓库**：`MorningZengJ/ktools`（私有仓库）
- **发版仓库**：`MorningZengJ/ktools-res`（公共仓库）

### 4. 确保代码已提交

发版前确保所有更改已提交到 Git：

```bash
git status
git add .
git commit -m "your commit message"
git push
```

## 发版步骤

### 方式一：使用发版脚本（推荐）

#### Windows 环境

```bash
# 基本用法
release.bat v1.0.0

# 带发布说明
release.bat v1.0.0 "修复了一些 bug，新增更新功能"
```

#### Git Bash / Linux / macOS 环境

```bash
# 添加执行权限（首次使用）
chmod +x release.sh

# 基本用法
./release.sh v1.0.0

# 带发布说明
./release.sh v1.0.0 "修复了一些 bug，新增更新功能"
```

### 方式二：手动发版

#### 步骤 1：构建 Release APK

```bash
# 清理旧构建
./gradlew clean

# 构建 Release APK
./gradlew assembleRelease
```

构建完成后，APK 文件位于：
```
app/build/outputs/apk/release/app-release.apk
```

#### 步骤 2：创建 Git Tag

```bash
# 创建 tag
git tag -a v1.0.0 -m "Release v1.0.0"

# 推送 tag
git push origin v1.0.0
```

#### 步骤 3：创建 GitHub Release

1. 访问发版仓库：https://github.com/MorningZengJ/ktools-res/releases
2. 点击 "Draft a new release"
3. 选择刚创建的 tag（如 v1.0.0）
4. 填写标题：`Release v1.0.0`
5. 填写发布说明
6. 上传 APK 文件（重命名为 `ktools-v1.0.0.apk`）
7. 点击 "Publish release"

或者使用 GitHub CLI：

```bash
gh release create v1.0.0 \
    --repo MorningZengJ/ktools-res \
    --title "Release v1.0.0" \
    --notes "发布说明" \
    app/build/outputs/apk/release/app-release.apk#ktools-v1.0.0.apk
```

## 版本号规范

采用语义化版本：`v主版本.次版本.修订版本`

- **主版本**：重大功能更新或不兼容变更
- **次版本**：新功能添加
- **修订版本**：Bug 修复

示例：
- `v1.0.0` - 首个正式版本
- `v1.1.0` - 新增功能
- `v1.1.1` - Bug 修复
- `v2.0.0` - 重大更新

## 文件命名规范

- **Git Tag**：`v1.0.0`
- **Release 标题**：`Release v1.0.0`
- **APK 文件**：`ktools-v1.0.0.apk`

## 发版检查清单

发版前请确认：

- [ ] 所有代码已提交并推送
- [ ] 版本号已更新（`app/build.gradle.kts` 中的 `versionCode` 和 `versionName`）
- [ ] 测试通过
- [ ] 更新日志已准备
- [ ] Release Notes 已准备

## 更新版本号

在 `app/build.gradle.kts` 中更新版本号：

```kotlin
defaultConfig {
    applicationId = "com.morningzeng.ktools"
    minSdk = 26
    targetSdk = 37
    versionCode = 2  // 递增
    versionName = "1.1.0"  // 更新版本名
}
```

## 常见问题

### Q: Tag 已存在怎么办？

如果 tag 已存在，脚本会询问是否删除并重新创建。也可以手动删除：

```bash
# 删除本地 tag
git tag -d v1.0.0

# 删除远程 tag
git push origin :refs/tags/v1.0.0
```

### Q: GitHub CLI 未登录怎么办？

```bash
gh auth login
```

按照提示选择 GitHub.com，然后选择 HTTPS 或 SSH 方式完成认证。

### Q: 构建失败怎么办？

1. 检查 Gradle 版本：`./gradlew --version`
2. 清理缓存：`./gradlew clean`
3. 检查依赖：`./gradlew dependencies`
4. 查看详细日志：`./gradlew assembleRelease --stacktrace`

### Q: 如何撤回已发布的 Release？

1. 访问 GitHub Release 页面
2. 找到要撤回的 Release
3. 点击 "Edit"
4. 选择 "Delete this release" 或 "Mark as draft"

## 自动化发版（可选）

### GitHub Actions

可以配置 GitHub Actions 实现自动发版。创建 `.github/workflows/release.yml`：

```yaml
name: Release

on:
  push:
    tags:
      - 'v*'

jobs:
  release:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      
      - name: Build APK
        run: ./gradlew assembleRelease
      
      - name: Create Release
        uses: softprops/action-gh-release@v1
        with:
          repo: MorningZengJ/ktools-res
          files: app/build/outputs/apk/release/app-release.apk
          name: Release ${{ github.ref_name }}
        env:
          GITHUB_TOKEN: ${{ secrets.RELEASE_TOKEN }}
```

## 发版流程图

```
┌─────────────────────────────────────────────────────────────┐
│                     发版流程                                 │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  准备代码    │
                    │  提交更改    │
                    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  更新版本号  │
                    │  build.gradle│
                    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  运行发版脚本│
                    │  release.bat │
                    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  构建 APK    │
                    │  assemble    │
                    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  创建 Tag    │
                    │  git tag     │
                    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  上传 Release│
                    │  gh release  │
                    └──────────────┘
                           │
                           ▼
                    ┌──────────────┐
                    │  完成发版    │
                    │  通知用户    │
                    └──────────────┘
```

## 相关链接

- [GitHub CLI 文档](https://cli.github.com/manual/)
- [语义化版本](https://semver.org/lang/zh-CN/)
- [GitHub Releases 文档](https://docs.github.com/en/repositories/releasing-projects-on-github)

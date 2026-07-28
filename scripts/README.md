# KTools 发版脚本

## 概述

本目录包含 KTools 项目的自动化发版脚本，支持问答式交互完成版本更新、APK 构建、Git 标签创建和 GitHub Release 发布。

## 脚本说明

### publish.ps1

主发版脚本，采用问答式交互引导完成发版流程。

**功能特性：**
- 问答式交互，逐步引导用户完成发版
- 智能默认值：版本号和 Release Notes 默认从 CHANGELOG.md 读取
- 自动更新 `build.gradle.kts` 中的版本号
- 执行 Gradle 构建生成 Release APK
- 生成 APK 校验和（SHA256）
- 创建 Git 标签并推送
- 在发版仓库创建 GitHub Release

**使用方法：**

```powershell
# 交互式模式（推荐）- 问答式引导
.\scripts\publish.ps1

# 指定版本号（仍会询问 Release Notes）
.\scripts\publish.ps1 -Version "1.1.0"

# 指定版本号和 Release Notes
.\scripts\publish.ps1 -Version "1.1.0" -ReleaseNotes "新增功能 A，修复 Bug B"

# 无人值守模式（需指定版本号）
.\scripts\publish.ps1 -Version "1.1.0" -SkipConfirm

# 本地测试（不推送、不创建 Release）
.\scripts\publish.ps1 -SkipPush

# 允许工作区有未提交更改
.\scripts\publish.ps1 -AllowDirty
```

**参数说明：**

| 参数 | 类型 | 说明 |
|------|------|------|
| `-Version` | String | 发布版本号（语义化版本，如 1.1.0）。省略时进入交互式选择 |
| `-ReleaseNotes` | String | Release Notes 文本。省略时从 CHANGELOG.md 读取或交互式输入 |
| `-SkipBuild` | Switch | 跳过 Gradle 构建 |
| `-SkipPush` | Switch | 跳过 Git 推送和 Release 创建 |
| `-SkipConfirm` | Switch | 跳过所有确认提示（无人值守模式） |
| `-AllowDirty` | Switch | 允许工作区有未提交更改 |

**交互式流程：**

```
=== KTools 发版脚本 ===
    问答式交互模式

[1/8] 检查前置条件...
  ✓ 前置条件检查通过
  ✓ GitHub CLI 已认证
  ✓ Gradle Wrapper: C:\...\gradlew.bat

[2/8] 检查工作区状态...
  ✓ 工作区干净

[3/8] 确定版本号...
  当前 build.gradle.kts 版本: 1.0 (code: 1)
  CHANGELOG.md 最新版本: 1.0.0 (2026-07-28)

  请选择版本号:
    [1] 使用 CHANGELOG.md 最新版本: 1.0.0 (推荐)
    [2] 使用 build.gradle.kts 当前版本: 1.0
    [3] 手动输入新版本号

  请选择 [1]: 1
  ✓ 版本号: 1.0.0 (code: 10000)

[4/8] 确定 Release Notes...
  从 CHANGELOG.md 读取版本 1.0.0 的说明:
  ──────────────────────────────────────────────
  ### 新增
  - 节假日管理功能
  - 标签管理系统
  - Just My Socks 流量监控
  - 跨设备数据同步（WiFi + 蓝牙）
  - 应用分享功能
  - 个人资料管理
  - 节假日报表
  - AI 服务配置
  - TMDB 影视清单
  - 每日签到功能
  ──────────────────────────────────────────────

  请选择:
    [1] 使用以上 Release Notes (推荐)
    [2] 手动输入 Release Notes
    [3] 从其他文件读取

  请选择 [1]: 1
  ✓ 使用 CHANGELOG.md Release Notes

[5/8] 更新 build.gradle.kts...
  ✓ 版本已更新: 1.0.0 (code: 10000)

[6/8] 构建 Release APK...
  ✓ 清理完成
  ✓ Release APK 构建完成: 15.2 MB
  ✓ APK: KTools-v1.0.0.apk
  ✓ SHA256: abc123...

[7/8] Git 操作...
  ✓ 已提交
  ✓ 标签 v1.0.0 已创建

[8/8] 发布...
  ✓ 提交已推送
  ✓ 标签已推送
  ✓ Release 已创建: https://github.com/MorningZengJ/ktools-res/releases/tag/v1.0.0
  ✓ 标签已同步到发版仓库

=== 发版完成: KTools v1.0.0 ===
  ✓ 版本: 1.0.0 (code: 10000)
  ✓ APK: KTools-v1.0.0.apk
  ✓ SHA256: abc123...
  ✓ 源码: https://github.com/MorningZengJ/ktools/releases/tag/v1.0.0
  ✓ 发版: https://github.com/MorningZengJ/ktools-res/releases/tag/v1.0.0
```

### check-version.ps1

版本一致性检查脚本。

**功能：**
- 验证 versionName 格式（语义化版本）
- 检查 versionCode 是否存在
- 验证 versionCode 与 versionName 的对应关系

**使用方法：**

```powershell
.\scripts\check-version.ps1
```

**输出示例：**

```
=== KTools 版本一致性检查 ===

版本信息:
  versionName: 1.0.0
  versionCode: 10000

✓ 版本一致性检查通过
  versionName: 1.0.0
  versionCode: 10000
```

## 环境要求

使用发版脚本前，请确保已安装以下工具：

### 1. GitHub CLI

```powershell
# 安装
winget install GitHub.cli

# 登录
gh auth login

# 验证
gh auth status
```

### 2. Java JDK 17

```powershell
# 安装
winget install Microsoft.OpenJDK.17

# 验证
java -version
```

### 3. Git

```powershell
# 安装
winget install Git.Git

# 验证
git --version
```

### 4. Android SDK

通常随 Android Studio 一起安装，确保以下环境变量已设置：
- `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`

## 版本管理策略

### 语义化版本

KTools 遵循语义化版本规范（SemVer）：

```
v主版本.次版本.修订版本

示例：
- v1.0.0 - 首个正式版本
- v1.1.0 - 新增功能
- v1.1.1 - Bug 修复
- v2.0.0 - 重大更新（可能不兼容）
```

### 版本号规则

- **主版本**：重大功能更新或不兼容变更
- **次版本**：新功能添加，向后兼容
- **修订版本**：Bug 修复，向后兼容

### versionCode 计算

```kotlin
versionCode = 主版本 * 10000 + 次版本 * 100 + 修订版本

示例：
- v1.0.0 = 10000
- v1.2.3 = 10203
- v2.0.0 = 20000
```

### build.gradle.kts 配置

```kotlin
defaultConfig {
    applicationId = "com.morningzeng.ktools"
    minSdk = 26
    targetSdk = 37
    versionCode = 10000    // 必须递增
    versionName = "1.0.0"  // 语义化版本
}
```

## 仓库架构

### 源码仓库（ktools）

- **地址**：https://github.com/MorningZengJ/ktools
- **类型**：私有仓库
- **内容**：完整源码、构建脚本、文档
- **用途**：开发、测试、版本管理

### 发版仓库（ktools-res）

- **地址**：https://github.com/MorningZengJ/ktools-res
- **类型**：公共仓库
- **内容**：APK 文件、校验和、Release Notes
- **用途**：用户下载、应用更新检查

### 数据流

```
源码仓库 (ktools)
    │
    │ git push
    ▼
GitHub
    │
    │ gh release create
    ▼
发版仓库 (ktools-res)
    │
    │ GitHub Releases API
    ▼
用户设备 (KTools App)
```

## 发版流程

### 标准发版（推荐）

1. **准备代码**
   ```bash
   # 完成开发和测试
   git add .
   git commit -m "feat: 新功能"
   git push
   ```

2. **更新 CHANGELOG.md**
   ```markdown
   ## [未发布]
   ### 新增
   - 新功能 A
   - 新功能 B

   ## [1.1.0] - 2026-08-01
   ### 新增
   - 之前的功能
   ```

3. **执行发版**
   ```powershell
   # 交互式模式
   .\scripts\publish.ps1
   ```

4. **验证发布**
   - 访问 https://github.com/MorningZengJ/ktools-res/releases
   - 在应用中检查更新

### 快速补丁

```powershell
# 修复 Bug 后快速发版
git commit -m "fix: 修复某个问题"
git push

# 更新 CHANGELOG.md 后
.\scripts\publish.ps1
```

### 测试发版

```powershell
# 本地测试（不实际推送）
.\scripts\publish.ps1 -SkipPush
```

## CHANGELOG.md 管理

### 格式规范

脚本会自动解析 CHANGELOG.md 中的版本信息，推荐使用以下格式：

```markdown
# Changelog

本文件记录 KTools 的所有重要更改。

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [未发布]

### 新增
- 新功能 A

### 变更
- 无

### 修复
- 无

## [1.1.0] - 2026-08-01

### 新增
- 新功能 B
- 新功能 C

### 变更
- 优化 X 功能

### 修复
- 修复 Bug #123

## [1.0.0] - 2026-07-28

### 新增
- 初始版本
```

### 解析规则

- 版本标题格式：`## [X.Y.Z] - YYYY-MM-DD` 或 `## [X.Y.Z]`
- 自动跳过 `[未发布]` 部分
- 取第一个匹配的版本作为最新版本（最新版本在前）
- 提取版本标题后的所有内容，直到下一个版本标题或文件结束

### 版本号选择

脚本运行时会显示：
1. **CHANGELOG.md 最新版本**：自动解析，推荐使用
2. **build.gradle.kts 当前版本**：项目中配置的版本
3. **手动输入**：自定义版本号

### Release Notes 选择

脚本会按以下优先级获取 Release Notes：
1. **CHANGELOG.md 对应版本**：自动解析，推荐使用
2. **手动输入**：临时编写
3. **从文件读取**：指定其他文件
4. **Git 提交历史**：自动生成（兜底方案）

## 故障排除

### 构建失败

```powershell
# 清理并重新构建
.\gradlew clean
.\gradlew assembleRelease --stacktrace
```

### 标签已存在

```powershell
# 删除本地标签
git tag -d v1.1.0

# 删除远程标签
git push origin :refs/tags/v1.1.0
```

### GitHub CLI 未认证

```powershell
gh auth login
gh auth status
```

### 版本号不一致

```powershell
# 检查版本
.\scripts\check-version.ps1

# 手动修复 build.gradle.kts 后重新发版
```

### 发版中途失败

```powershell
# 回滚版本号
git checkout -- app/build.gradle.kts

# 删除标签（如果已创建）
git tag -d v1.1.0
git push origin :refs/tags/v1.1.0

# 删除 Release（如果已创建）
gh release delete v1.1.0 --repo MorningZengJ/ktools-res --yes
```

## CI/CD 集成

项目配置了 GitHub Actions 工作流（`.github/workflows/quality.yml`），在每次推送和 PR 时自动运行：

- **构建验证**：确保 Debug APK 可以构建
- **单元测试**：运行所有单元测试
- **版本检查**：验证版本号一致性
- **代码检查**：运行 Android Lint

## 最佳实践

1. **发版前**
   - 确保所有测试通过
   - 更新 CHANGELOG.md
   - 检查版本号是否正确

2. **发版时**
   - 使用交互式模式
   - 仔细确认每个步骤
   - 保留发版日志

3. **发版后**
   - 验证 APK 可下载
   - 测试应用内更新
   - 记录发版信息

## 相关文档

- [CHANGELOG.md](../CHANGELOG.md) - 版本更新日志
- [CLAUDE.md](../CLAUDE.md) - 项目开发规范
- [README.md](../README.md) - 项目说明

<#
.SYNOPSIS
    KTools 一键发版脚本（问答式交互）
.DESCRIPTION
    自动完成版本号更新、APK 构建、Git 标签创建、GitHub Release 发布等全流程。
    支持源码仓库（ktools）和发版仓库（ktools-res）的双仓库发布架构。
    默认从 CHANGELOG.md 读取最新版本号和发版说明。
.PARAMETER Version
    发布版本号（语义化版本，如 "1.1.0"）。省略时进入交互式选择。
.PARAMETER ReleaseNotes
    发布说明文本。省略时从 CHANGELOG.md 读取或交互式输入。
.PARAMETER SkipBuild
    跳过 Gradle 构建（手动构建后使用）。
.PARAMETER SkipPush
    跳过 Git 推送和 Release 创建（本地测试）。
.PARAMETER SkipConfirm
    跳过所有确认提示（无人值守模式，需配合 -Version 使用）。
.PARAMETER AllowDirty
    允许工作区有未提交的更改。
.EXAMPLE
    # 交互式模式（推荐）
    .\scripts\publish.ps1
.EXAMPLE
    # 指定版本号（仍会询问 Release Notes）
    .\scripts\publish.ps1 -Version "1.1.0"
.EXAMPLE
    # 无人值守模式
    .\scripts\publish.ps1 -Version "1.1.0" -SkipConfirm
.EXAMPLE
    # 本地测试
    .\scripts\publish.ps1 -SkipPush
#>

param(
    [string]$Version,
    [string]$ReleaseNotes,
    [switch]$SkipBuild,
    [switch]$SkipPush,
    [switch]$SkipConfirm,
    [switch]$AllowDirty
)

$ErrorActionPreference = "Stop"

# UTF-8 编码设置（支持中文字符）
$OutputEncoding = [System.Text.UTF8Encoding]::new()
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8

$RepoRoot = Resolve-Path "$PSScriptRoot/.."

# ==================== 项目配置 ====================
$ProductName   = "KTools"
$SourceOwner   = "MorningZengJ"
$SourceRepo    = "ktools"
$ReleaseOwner  = "MorningZengJ"
$ReleaseRepo   = "ktools-res"
$RemoteName    = "origin"
$TotalSteps    = 8

# ==================== 文件路径 ====================
$BuildGradle     = "$RepoRoot/app/build.gradle.kts"
$ApkReleaseDir   = "$RepoRoot/app/build/outputs/apk/release"
$ChangelogFile   = "$RepoRoot/CHANGELOG.md"

# ==================== 辅助函数 ====================

function Write-Step {
    param([int]$Num, [string]$Desc)
    Write-Host "`n[$Num/$TotalSteps] $Desc" -ForegroundColor Cyan
}

function Write-Info {
    param([string]$Msg)
    Write-Host "  ✓ $Msg" -ForegroundColor Green
}

function Write-Warn {
    param([string]$Msg)
    Write-Host "  ⚠ $Msg" -ForegroundColor Yellow
}

function Write-Err {
    param([string]$Msg)
    Write-Host "  ✗ $Msg" -ForegroundColor Red
}

function Write-Preview {
    param([string]$Msg)
    Write-Host "  $Msg" -ForegroundColor White
}

function Confirm-Action {
    param([string]$Prompt, [bool]$DefaultYes = $true)
    if ($SkipConfirm) { return $true }
    $suffix = if ($DefaultYes) { "[Y/n]" } else { "[y/N]" }
    $resp = Read-Host "$Prompt $suffix"
    if ($resp -eq '') { return $DefaultYes }
    return ($resp -eq 'y' -or $resp -eq 'Y')
}

function Get-CurrentVersion {
    $content = Get-Content $BuildGradle -Raw -Encoding UTF8
    if ($content -match 'versionName\s*=\s*"([^"]+)"') {
        return $matches[1]
    }
    throw "无法从 build.gradle.kts 提取 versionName"
}

function Get-CurrentVersionCode {
    $content = Get-Content $BuildGradle -Raw -Encoding UTF8
    if ($content -match 'versionCode\s*=\s*(\d+)') {
        return [int]$matches[1]
    }
    throw "无法从 build.gradle.kts 提取 versionCode"
}

function Get-LatestVersionFromChangelog {
    if (-not (Test-Path $ChangelogFile)) {
        return $null
    }

    $content = Get-Content $ChangelogFile -Raw -Encoding UTF8
    if (-not $content) {
        return $null
    }

    # 匹配所有版本标题：## [X.Y.Z] - YYYY-MM-DD 或 ## [X.Y.Z]
    $versionPattern = '(?m)^##\s+\[(\d+\.\d+\.\d+)\]\s*(?:-\s*(\d{4}-\d{2}-\d{2}))?'
    $matches = [regex]::Matches($content, $versionPattern)

    if ($matches.Count -eq 0) {
        return $null
    }

    # 取第一个匹配（CHANGELOG 中最新版本在前）
    $latestMatch = $matches[0]
    $versionNumber = $latestMatch.Groups[1].Value
    $releaseDate = if ($latestMatch.Groups[2].Success) { $latestMatch.Groups[2].Value } else { "" }

    # 提取该版本的 Release Notes
    $notes = Get-ReleaseNotesFromChangelog -Version $versionNumber

    return @{
        Version = $versionNumber
        Date    = $releaseDate
        Notes   = $notes
    }
}

function Get-ReleaseNotesFromChangelog {
    param([string]$Version)

    if (-not (Test-Path $ChangelogFile)) {
        return $null
    }

    $lines = Get-Content $ChangelogFile -Encoding UTF8
    $versionLineIndex = -1
    $escapedVersion = [regex]::Escape($Version)

    # 查找版本标题所在行
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -match "^##\s+\[$escapedVersion\](?:\s|$)") {
            $versionLineIndex = $i
            break
        }
    }

    if ($versionLineIndex -eq -1) {
        return $null
    }

    # 收集内容行，直到下一个 ## 标题（任意二级标题）
    $contentLines = @()
    for ($i = $versionLineIndex + 1; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -match '^##\s+') {
            break
        }
        $contentLines += $lines[$i]
    }

    # 去除分隔线（---）
    $contentLines = $contentLines | Where-Object { $_ -notmatch '^\s*---\s*$' }

    $notes = $contentLines -join "`r`n"
    $notes = $notes.Trim()

    if ($notes) {
        $notes = Remove-EmptySections -Notes $notes

        if ($notes) {
            return $notes
        }
    }

    return $null
}

function Remove-EmptySections {
    param([string]$Notes)

    if (-not $Notes) {
        return $null
    }

    $lines = $Notes -split '\r?\n'
    $result = @()
    $i = 0

    while ($i -lt $lines.Count) {
        $line = $lines[$i]

        if ($line -match '^###\s+(.+)$') {
            # 进入一个节：收集所有行直到下一个 ### 或 ##
            $sectionLines = @($line)
            $j = $i + 1

            while ($j -lt $lines.Count -and $lines[$j] -notmatch '^###\s+' -and $lines[$j] -notmatch '^##\s+') {
                $sectionLines += $lines[$j]
                $j++
            }

            # 检查该节是否有实际内容（排除空行、"- 无"、"无"）
            $contentLines = $sectionLines | Select-Object -Skip 1 | Where-Object {
                $_.Trim() -ne '' -and $_ -notmatch '^\s*-\s*无\s*$' -and $_.Trim() -ne '无'
            }

            if ($contentLines.Count -gt 0) {
                $result += $sectionLines
            }
            # 节为空则整体跳过

            $i = $j
        } else {
            # 非节内容（如版本标题下的 preamble），非空则保留
            if ($line.Trim()) {
                $result += $line
            }
            $i++
        }
    }

    $resultStr = $result -join "`r`n"

    # 折叠连续空行为最多一个空行
    $cleaned = @()
    $prevBlank = $false
    foreach ($line in $result) {
        $isBlank = ($line.Trim() -eq '')
        if ($isBlank -and $prevBlank) { continue }
        $cleaned += $line
        $prevBlank = $isBlank
    }
    $resultStr = $cleaned -join "`r`n"

    return $resultStr.Trim()
}

function Get-ReleaseNotesFromGit {
    $prevTag = git tag --sort=-version:refname | Select-Object -First 1
    if (-not $prevTag) {
        return "Initial release"
    }

    $log = (git log "$prevTag..HEAD" --pretty=format:"- %s" --reverse 2>$null | Out-String).TrimEnd()
    if (-not $log) {
        return "No changes since $prevTag"
    }

    return "Changes since ${prevTag}:`r`n`r`n${log}"
}

function Test-GradleWrapper {
    if (Test-Path "$RepoRoot/gradlew.bat") {
        return "$RepoRoot/gradlew.bat"
    }
    if (Test-Path "$RepoRoot/gradlew") {
        return "$RepoRoot/gradlew"
    }
    throw "未找到 Gradle Wrapper（gradlew.bat 或 gradlew）"
}

function Calculate-VersionCode {
    param([string]$Version)
    $parts = $Version -split '\.'
    $major = [int]$parts[0]
    $minor = [int]$parts[1]
    $patch = [int]$parts[2]
    return $major * 10000 + $minor * 100 + $patch
}

function Get-FileChecksum {
    param([string]$Path)
    $hash = Get-FileHash -Path $Path -Algorithm SHA256
    return $hash.Hash.ToLower()
}

function Select-Version {
    param([string]$CurrentVersion, [int]$CurrentVersionCode)

    # 从 CHANGELOG.md 读取最新版本
    $changelogLatest = Get-LatestVersionFromChangelog

    Write-Host ""
    Write-Host "  当前 build.gradle.kts 版本: $CurrentVersion (code: $CurrentVersionCode)" -ForegroundColor Gray

    if ($changelogLatest) {
        $dateInfo = if ($changelogLatest.Date) { " ($($changelogLatest.Date))" } else { "" }
        Write-Host "  CHANGELOG.md 最新版本: $($changelogLatest.Version)$dateInfo" -ForegroundColor Gray
        Write-Host ""
        Write-Host "  请选择版本号:" -ForegroundColor Yellow
        Write-Host "    [1] 使用 CHANGELOG.md 最新版本: $($changelogLatest.Version) (推荐)" -ForegroundColor White
        Write-Host "    [2] 使用 build.gradle.kts 当前版本: $CurrentVersion" -ForegroundColor White
        Write-Host "    [3] 手动输入新版本号" -ForegroundColor White
        Write-Host ""

        if ($SkipConfirm) {
            Write-Info "无人值守模式：使用 CHANGELOG.md 版本 $($changelogLatest.Version)"
            return $changelogLatest.Version
        }

        $choice = Read-Host "  请选择 [1]"
        switch ($choice) {
            "2" { return $CurrentVersion }
            "3" {
                $inputVersion = Read-Host "  请输入版本号 (格式: X.Y.Z)"
                if ($inputVersion -notmatch '^\d+\.\d+\.\d+$') {
                    throw "版本号格式错误: '$inputVersion'，应为 X.Y.Z 格式"
                }
                return $inputVersion
            }
            default { return $changelogLatest.Version }
        }
    } else {
        Write-Host ""
        Write-Host "  请选择版本号:" -ForegroundColor Yellow
        Write-Host "    [1] 使用 build.gradle.kts 当前版本: $CurrentVersion (推荐)" -ForegroundColor White
        Write-Host "    [2] 手动输入新版本号" -ForegroundColor White
        Write-Host ""

        if ($SkipConfirm) {
            if (-not $Version) {
                throw "无人值守模式需要指定版本号或 CHANGELOG.md 中有版本记录"
            }
            return $Version
        }

        $choice = Read-Host "  请选择 [1]"
        switch ($choice) {
            "2" {
                $inputVersion = Read-Host "  请输入版本号 (格式: X.Y.Z)"
                if ($inputVersion -notmatch '^\d+\.\d+\.\d+$') {
                    throw "版本号格式错误: '$inputVersion'，应为 X.Y.Z 格式"
                }
                return $inputVersion
            }
            default { return $CurrentVersion }
        }
    }
}

function Select-ReleaseNotes {
    param([string]$SelectedVersion)

    # 从 CHANGELOG.md 读取对应版本的 Release Notes
    $changelogNotes = Get-ReleaseNotesFromChangelog -Version $SelectedVersion

    if ($changelogNotes) {
        Write-Host ""
        Write-Host "  从 CHANGELOG.md 读取版本 $SelectedVersion 的说明:" -ForegroundColor Gray
        Write-Host "  ──────────────────────────────────────────────" -ForegroundColor DarkGray
        $changelogNotes -split "`n" | ForEach-Object { Write-Preview "  $_" }
        Write-Host "  ──────────────────────────────────────────────" -ForegroundColor DarkGray
        Write-Host ""
        Write-Host "  请选择:" -ForegroundColor Yellow
        Write-Host "    [1] 使用以上 Release Notes (推荐)" -ForegroundColor White
        Write-Host "    [2] 手动输入 Release Notes" -ForegroundColor White
        Write-Host "    [3] 从其他文件读取" -ForegroundColor White
        Write-Host ""

        if ($SkipConfirm) {
            Write-Info "无人值守模式：使用 CHANGELOG.md Release Notes"
            return $changelogNotes
        }

        $choice = Read-Host "  请选择 [1]"
        switch ($choice) {
            "2" {
                return Read-ManualReleaseNotes
            }
            "3" {
                $filePath = Read-Host "  请输入文件路径"
                if (-not (Test-Path $filePath)) {
                    throw "文件不存在: $filePath"
                }
                $fileContent = Get-Content $filePath -Raw -Encoding UTF8
                if (-not $fileContent) {
                    throw "文件为空: $filePath"
                }
                Write-Info "从文件读取 Release Notes: $filePath"
                return $fileContent.Trim()
            }
            default { return $changelogNotes }
        }
    } else {
        Write-Host ""
        Write-Host "  未在 CHANGELOG.md 中找到版本 $SelectedVersion 的说明" -ForegroundColor Yellow
        Write-Host ""
        Write-Host "  请选择:" -ForegroundColor Yellow
        Write-Host "    [1] 手动输入 Release Notes" -ForegroundColor White
        Write-Host "    [2] 从文件读取" -ForegroundColor White
        Write-Host "    [3] 使用 Git 提交历史自动生成" -ForegroundColor White
        Write-Host ""

        if ($SkipConfirm) {
            Write-Info "无人值守模式：使用 Git 提交历史"
            return Get-ReleaseNotesFromGit
        }

        $choice = Read-Host "  请选择 [1]"
        switch ($choice) {
            "2" {
                $filePath = Read-Host "  请输入文件路径"
                if (-not (Test-Path $filePath)) {
                    throw "文件不存在: $filePath"
                }
                $fileContent = Get-Content $filePath -Raw -Encoding UTF8
                if (-not $fileContent) {
                    throw "文件为空: $filePath"
                }
                Write-Info "从文件读取 Release Notes: $filePath"
                return $fileContent.Trim()
            }
            "3" {
                Write-Info "从 Git 提交历史自动生成 Release Notes"
                return Get-ReleaseNotesFromGit
            }
            default { return Read-ManualReleaseNotes }
        }
    }
}

function Read-ManualReleaseNotes {
    Write-Host ""
    Write-Host "  请输入 Release Notes（输入空行结束）:" -ForegroundColor Yellow
    Write-Host "  提示: 可以直接粘贴多行文本" -ForegroundColor Gray
    Write-Host ""

    $lines = @()
    while ($true) {
        $line = Read-Host "  "
        if ($line -eq '') {
            if ($lines.Count -eq 0) {
                # 用户直接按回车，使用 Git 自动生成
                Write-Info "使用 Git 提交历史自动生成 Release Notes"
                return Get-ReleaseNotesFromGit
            }
            break
        }
        $lines += $line
    }

    if ($lines.Count -gt 0) {
        Write-Info "使用手动输入的 Release Notes"
        return $lines -join "`r`n"
    }

    Write-Info "使用 Git 提交历史自动生成 Release Notes"
    return Get-ReleaseNotesFromGit
}

# ==================== 主流程 ====================

Write-Host "=== KTools 发版脚本 ===" -ForegroundColor Cyan
Write-Host "    问答式交互模式" -ForegroundColor Gray

try {
    # ==================== Step 1: 环境检查 ====================
    Write-Step -Num 1 -Desc "检查前置条件..."

    $required = @(
        @{cmd="gh";   name="GitHub CLI"},
        @{cmd="java"; name="Java JDK"},
        @{cmd="git";  name="Git"}
    )
    $missing = @()
    foreach ($req in $required) {
        $null = Get-Command $req.cmd -ErrorAction SilentlyContinue
        if (-not $?) { $missing += $req.name }
    }
    if ($missing.Count -gt 0) {
        throw "缺少必要工具: $($missing -join ', ')"
    }
    Write-Info "前置条件检查通过"

    if (-not $SkipPush) {
        $null = gh auth status 2>&1 | Out-Null
        if ($LASTEXITCODE -ne 0) {
            throw "GitHub CLI 未登录，请先运行: gh auth login"
        }
        Write-Info "GitHub CLI 已认证"
    }

    $gradleCmd = Test-GradleWrapper
    Write-Info "Gradle Wrapper: $gradleCmd"

    # ==================== Step 2: 工作区状态检查 ====================
    Write-Step -Num 2 -Desc "检查工作区状态..."
    if (-not $AllowDirty) {
        $status = git status --porcelain | Where-Object { $_ -notmatch '^.. scripts/' }
        if ($status) {
            throw "工作区有未提交的更改，请先提交或使用 -AllowDirty 参数`n$status"
        }
        Write-Info "工作区干净"
    } else {
        Write-Warn "跳过工作区检查"
    }

    # ==================== Step 3: 确定版本号 ====================
    Write-Step -Num 3 -Desc "确定版本号..."

    $currentVersion = Get-CurrentVersion
    $currentVersionCode = Get-CurrentVersionCode

    # 如果命令行指定了版本号，直接使用；否则进入交互式选择
    if ($Version) {
        $selectedVersion = $Version
        Write-Info "使用命令行指定的版本: $selectedVersion"
    } else {
        $selectedVersion = Select-Version -CurrentVersion $currentVersion -CurrentVersionCode $currentVersionCode
    }

    # 验证版本号格式
    if ($selectedVersion -notmatch '^\d+\.\d+\.\d+$') {
        throw "版本号格式错误: '$selectedVersion'，应为 X.Y.Z 格式"
    }

    # 计算 versionCode
    $newVersionCode = Calculate-VersionCode $selectedVersion
    if ($newVersionCode -le $currentVersionCode) {
        $newVersionCode = $currentVersionCode + 1
        Write-Warn "版本号 $selectedVersion 计算的 versionCode ($newVersionCode) 将自动递增"
    }

    Write-Info "版本号: $selectedVersion (code: $newVersionCode)"

    # ==================== Step 4: 确定 Release Notes ====================
    Write-Step -Num 4 -Desc "确定 Release Notes..."

    # 如果命令行指定了 Release Notes，直接使用；否则进入交互式选择
    if ($ReleaseNotes) {
        $selectedReleaseNotes = $ReleaseNotes
        Write-Info "使用命令行指定的 Release Notes"
    } else {
        $selectedReleaseNotes = Select-ReleaseNotes -SelectedVersion $selectedVersion
    }

    # 显示最终确认的 Release Notes
    Write-Host ""
    Write-Host "  最终 Release Notes:" -ForegroundColor Yellow
    Write-Host "  ──────────────────────────────────────────────" -ForegroundColor DarkGray
    $selectedReleaseNotes -split "`n" | ForEach-Object { Write-Preview "  $_" }
    Write-Host "  ──────────────────────────────────────────────" -ForegroundColor DarkGray

    if (-not (Confirm-Action "  Release Notes 是否正确?")) {
        throw "用户取消操作"
    }

    # ==================== Step 5: 更新配置文件 ====================
    Write-Step -Num 5 -Desc "更新 build.gradle.kts..."

    $content = Get-Content $BuildGradle -Raw -Encoding UTF8
    $content = $content -replace '(versionCode\s*=\s*)\d+', "`${1}$newVersionCode"
    $content = $content -replace '(versionName\s*=\s*")[^"]+(")', "`${1}$selectedVersion`${2}"
    [System.IO.File]::WriteAllText($BuildGradle, $content, (New-Object System.Text.UTF8Encoding $false))

    Write-Info "版本已更新: $selectedVersion (code: $newVersionCode)"
    git diff $BuildGradle

    if (-not (Confirm-Action "  版本号更新是否正确?")) {
        git checkout -- $BuildGradle
        throw "用户取消操作"
    }

    # ==================== Step 6: 构建 APK ====================
    $apkPath = "$ApkReleaseDir/app-release.apk"
    $releaseApkName = "${ProductName}-v${selectedVersion}.apk"
    $releaseApkPath = "$ApkReleaseDir/$releaseApkName"
    $checksum = ""

    if (-not $SkipBuild) {
        Write-Step -Num 6 -Desc "构建 Release APK..."

        if (Confirm-Action "  是否构建 Release APK?" $true) {
            # 清理
            Write-Host "  清理旧构建..." -ForegroundColor Gray
            & $gradleCmd clean
            if ($LASTEXITCODE -ne 0) { throw "Gradle clean 失败" }
            Write-Info "清理完成"

            # 构建
            Write-Host "  构建 Release APK..." -ForegroundColor Gray
            & $gradleCmd assembleRelease
            if ($LASTEXITCODE -ne 0) { throw "Release 构建失败" }

            if (-not (Test-Path $apkPath)) {
                throw "未找到 Release APK: $apkPath"
            }
            $apkSize = [math]::Round((Get-Item $apkPath).Length / 1MB, 2)
            Write-Info "Release APK 构建完成: $apkSize MB"
        } else {
            Write-Warn "跳过构建步骤"
            if (-not (Test-Path $apkPath)) {
                throw "未找到 Release APK (构建已跳过)"
            }
        }
    } else {
        Write-Step -Num 6 -Desc "检查 Release APK..."
        Write-Warn "跳过构建步骤"
        if (-not (Test-Path $apkPath)) {
            throw "未找到 Release APK (构建已跳过)"
        }
    }

    # 准备发布产物
    Copy-Item $apkPath $releaseApkPath -Force
    $checksum = Get-FileChecksum $releaseApkPath
    $checksumFile = "$ApkReleaseDir/${ProductName}-v${selectedVersion}.sha256"
    "$checksum  $releaseApkName" | Out-File -FilePath $checksumFile -Encoding UTF8

    Write-Info "APK: $releaseApkName"
    Write-Info "SHA256: $checksum"

    # ==================== Step 7: Git 操作 ====================
    Write-Step -Num 7 -Desc "Git 操作..."

    # 提交版本更新
    if (Confirm-Action "  提交版本更新 (release: v${selectedVersion})?") {
        git add $BuildGradle
        git commit -m "release: v${selectedVersion}"
        if ($LASTEXITCODE -ne 0) { throw "Git commit 失败" }
        Write-Info "已提交"
    } else {
        Write-Warn "跳过提交"
    }

    # 创建标签
    if (Confirm-Action "  创建标签 v${selectedVersion}?") {
        $existingTag = git tag -l "v${selectedVersion}"
        if ($existingTag) {
            Write-Warn "标签 v${selectedVersion} 已存在"
            if (Confirm-Action "  删除并重新创建标签?" $false) {
                git tag -d "v${selectedVersion}"
                git push $RemoteName ":refs/tags/v${selectedVersion}" 2>$null
            } else {
                throw "标签已存在"
            }
        }

        git tag -a "v${selectedVersion}" -m "Release v${selectedVersion}"
        if ($LASTEXITCODE -ne 0) { throw "标签创建失败" }
        Write-Info "标签 v${selectedVersion} 已创建"
    }

    # ==================== Step 8: 发布 ====================
    if (-not $SkipPush) {
        Write-Step -Num 8 -Desc "发布..."

        # 推送源码仓库
        if (Confirm-Action "  推送到源码仓库 ${SourceOwner}/${SourceRepo}?") {
            git push $RemoteName HEAD
            if ($LASTEXITCODE -ne 0) { throw "Git push 失败" }
            Write-Info "提交已推送"

            git push $RemoteName "v${selectedVersion}"
            if ($LASTEXITCODE -ne 0) { throw "标签推送失败" }
            Write-Info "标签已推送"
        } else {
            Write-Warn "跳过推送"
        }

        # 创建 GitHub Release
        if (Confirm-Action "  在 ${ReleaseOwner}/${ReleaseRepo} 创建 Release?") {
            $notesTmp = [System.IO.Path]::GetTempFileName()
            try {
                [System.IO.File]::WriteAllText($notesTmp, $selectedReleaseNotes, (New-Object System.Text.UTF8Encoding $false))

                $artifacts = @($releaseApkPath, $checksumFile) | Where-Object { Test-Path $_ }

                & gh release create "v${selectedVersion}" `
                    --repo "${ReleaseOwner}/${ReleaseRepo}" `
                    --title "KTools v${selectedVersion}" `
                    --notes-file $notesTmp `
                    @artifacts

                if ($LASTEXITCODE -ne 0) { throw "GitHub Release 创建失败" }
                Write-Info "Release 已创建: https://github.com/${ReleaseOwner}/${ReleaseRepo}/releases/tag/v${selectedVersion}"
            } finally {
                Remove-Item $notesTmp -Force -ErrorAction SilentlyContinue
            }
        } else {
            Write-Warn "跳过 Release 创建"
        }

        # 同步标签到发版仓库
        if (Confirm-Action "  同步标签到发版仓库 ${ReleaseOwner}/${ReleaseRepo}?") {
            $releaseRepoDir = "$env:TEMP\ktools-res-sync"
            if (Test-Path $releaseRepoDir) {
                Remove-Item $releaseRepoDir -Recurse -Force
            }

            try {
                git clone "https://github.com/${ReleaseOwner}/${ReleaseRepo}.git" $releaseRepoDir
                Push-Location $releaseRepoDir
                git tag -a "v${selectedVersion}" -m "Release v${selectedVersion}"
                git push origin "v${selectedVersion}"
                Write-Info "标签已同步到发版仓库"
            } finally {
                Pop-Location
                Remove-Item $releaseRepoDir -Recurse -Force -ErrorAction SilentlyContinue
            }
        } else {
            Write-Warn "跳过发版仓库同步"
        }
    } else {
        Write-Step -Num 8 -Desc "跳过发布..."
        Write-Warn "跳过发布步骤（本地测试模式）"
    }

    # ==================== 完成 ====================

    Write-Host "`n=== 发版完成: KTools v${selectedVersion} ===" -ForegroundColor Green
    Write-Host ""
    Write-Info "版本: $selectedVersion (code: $newVersionCode)"
    Write-Info "APK: $releaseApkName"
    Write-Info "SHA256: $checksum"
    if (-not $SkipPush) {
        Write-Info "源码: https://github.com/${SourceOwner}/${SourceRepo}/releases/tag/v${selectedVersion}"
        Write-Info "发版: https://github.com/${ReleaseOwner}/${ReleaseRepo}/releases/tag/v${selectedVersion}"
    }
    Write-Host ""
    Write-Info "用户可在应用设置中检查更新并下载此版本"

} catch {
    Write-Host "`n=== 发版失败 ===" -ForegroundColor Red
    Write-Err $_.Exception.Message
    Write-Host ""
    Write-Warn "恢复方法:"
    Write-Warn "  回滚版本号: git checkout -- app/build.gradle.kts"
    try {
        if (git rev-parse --verify "v${selectedVersion}" 2>$null) {
            Write-Warn "  删除本地标签: git tag -d v${selectedVersion}"
        }
    } catch {}
    exit 1
}

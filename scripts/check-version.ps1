<#
.SYNOPSIS
    检查 KTools 项目版本一致性
.DESCRIPTION
    验证 build.gradle.kts 中的 versionName 和 versionCode 是否一致且格式正确。
.EXAMPLE
    .\scripts\check-version.ps1
#>

$ErrorActionPreference = "Stop"

$RepoRoot = Resolve-Path "$PSScriptRoot/.."
$BuildGradle = "$RepoRoot/app/build.gradle.kts"

function Read-BuildGradleVersion {
    $content = Get-Content $BuildGradle -Raw -Encoding UTF8

    $versionName = $null
    $versionCode = $null

    if ($content -match 'versionName\s*=\s*"([^"]+)"') {
        $versionName = $matches[1]
    }

    if ($content -match 'versionCode\s*=\s*(\d+)') {
        $versionCode = [int]$matches[1]
    }

    return @{
        VersionName = $versionName
        VersionCode = $versionCode
    }
}

function Test-SemVer {
    param([string]$Version)
    return $Version -match '^\d+\.\d+\.\d+$'
}

function Calculate-ExpectedVersionCode {
    param([string]$Version)
    $parts = $Version -split '\.'
    $major = [int]$parts[0]
    $minor = [int]$parts[1]
    $patch = [int]$parts[2]
    return $major * 10000 + $minor * 100 + $patch
}

Write-Host "`n=== KTools 版本一致性检查 ===" -ForegroundColor Cyan
Write-Host ""

# 读取版本信息
$versions = Read-BuildGradleVersion
$versionName = $versions.VersionName
$versionCode = $versions.VersionCode

# 显示版本信息
Write-Host "版本信息:" -ForegroundColor Yellow
Write-Host "  versionName: $versionName"
Write-Host "  versionCode: $versionCode"
Write-Host ""

$issues = @()

# 检查 versionName 格式
if (-not $versionName) {
    $issues += "未找到 versionName"
} elseif (-not (Test-SemVer $versionName)) {
    $issues += "versionName '$versionName' 格式错误，应为 X.Y.Z"
}

# 检查 versionCode 存在
if (-not $versionCode) {
    $issues += "未找到 versionCode"
}

# 检查版本号一致性
if ($versionName -and $versionCode) {
    $expectedCode = Calculate-ExpectedVersionCode $versionName

    if ($versionCode -lt $expectedCode) {
        $issues += "versionCode ($versionCode) 小于预期最小值 ($expectedCode)"
    }

    # 检查 versionCode 是否合理（不超过预期值太多）
    $maxReasonableCode = $expectedCode + 100
    if ($versionCode -gt $maxReasonableCode) {
        Write-Host "警告: versionCode ($versionCode) 相对于 versionName ($versionName) 偏高" -ForegroundColor Yellow
    }
}

# 输出结果
if ($issues.Count -gt 0) {
    Write-Host "--- 发现问题 ---" -ForegroundColor Red
    foreach ($issue in $issues) {
        Write-Host "  - $issue" -ForegroundColor Red
    }
    Write-Host ""
    exit 1
} else {
    Write-Host "✓ 版本一致性检查通过" -ForegroundColor Green
    Write-Host "  versionName: $versionName" -ForegroundColor Green
    Write-Host "  versionCode: $versionCode" -ForegroundColor Green
    Write-Host ""
    exit 0
}

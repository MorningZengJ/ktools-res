@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

REM ============================================================
REM KTools 发版脚本 (Windows)
REM
REM 使用方法：
REM   release.bat <version> [release_notes]
REM
REM 示例：
REM   release.bat v1.0.0
REM   release.bat v1.0.0 "修复了一些 bug，新增更新功能"
REM
REM 前置条件：
REM   1. 已安装 GitHub CLI (gh) 并登录
REM   2. 已配置发版仓库 ktools-res
REM   3. 当前在源码仓库 ktools 根目录
REM
REM @author Morning Zeng
REM @since 2026-07-28
REM ============================================================

REM ==================== 配置 ====================
set "SOURCE_REPO=MorningZengJ/ktools"
set "RELEASE_REPO=MorningZengJ/ktools-res"
set "APK_NAME_PREFIX=ktools"
set "BUILD_TYPE=release"

REM ==================== 参数检查 ====================
if "%~1"=="" (
    echo [ERROR] 请提供版本号！
    echo.
    echo 使用方法：release.bat ^<version^> [release_notes]
    echo 示例：release.bat v1.0.0 "Release notes"
    exit /b 1
)

set "VERSION=%~1"
set "RELEASE_NOTES=%~2"
if "%RELEASE_NOTES%"=="" set "RELEASE_NOTES=Release %VERSION%"

REM 验证版本号格式
echo %VERSION% | findstr /r "^v[0-9]*\.[0-9]*\.[0-9]*$" >nul
if errorlevel 1 (
    echo [ERROR] 版本号格式错误！应为 vX.Y.Z 格式，如 v1.0.0
    exit /b 1
)

echo [INFO] 发版版本：%VERSION%
echo [INFO] 发布说明：%RELEASE_NOTES%

REM ==================== 环境检查 ====================
echo [INFO] 检查环境...

REM 检查是否在正确的目录
if not exist "app\build.gradle.kts" (
    echo [ERROR] 请在 KTools 源码仓库根目录运行此脚本！
    exit /b 1
)

REM 检查 GitHub CLI
where gh >nul 2>&1
if errorlevel 1 (
    echo [ERROR] 未安装 GitHub CLI！请先安装：https://cli.github.com/
    exit /b 1
)

REM 检查 GitHub CLI 登录状态
gh auth status >nul 2>&1
if errorlevel 1 (
    echo [ERROR] GitHub CLI 未登录！请先运行：gh auth login
    exit /b 1
)

REM 检查是否有未提交的更改
git status --porcelain | findstr /r "." >nul
if not errorlevel 1 (
    echo [WARNING] 检测到未提交的更改！
    set /p "CONTINUE=是否继续发版？(y/N): "
    if /i not "!CONTINUE!"=="y" (
        echo [INFO] 已取消发版
        exit /b 0
    )
)

echo [SUCCESS] 环境检查通过

REM ==================== 构建 APK ====================
echo [INFO] 开始构建 Release APK...

REM 清理旧构建
call gradlew.bat clean
if errorlevel 1 (
    echo [ERROR] 清理失败！
    exit /b 1
)

REM 构建 Release APK
call gradlew.bat assembleRelease
if errorlevel 1 (
    echo [ERROR] 构建失败！
    exit /b 1
)

set "APK_PATH=app\build\outputs\apk\release\app-release.apk"

if not exist "%APK_PATH%" (
    echo [ERROR] APK 构建失败！未找到：%APK_PATH%
    exit /b 1
)

echo [SUCCESS] APK 构建完成：%APK_PATH%

REM ==================== 准备发版文件 ====================
echo [INFO] 准备发版文件...

REM 创建临时目录
set "TEMP_DIR=%TEMP%\ktools_release_%RANDOM%"
mkdir "%TEMP_DIR%"

set "RELEASE_APK_NAME=%APK_NAME_PREFIX%-%VERSION%.apk"
set "RELEASE_APK_PATH=%TEMP_DIR%\%RELEASE_APK_NAME%"

REM 复制并重命名 APK
copy "%APK_PATH%" "%RELEASE_APK_PATH%" >nul
echo [SUCCESS] APK 已复制到：%RELEASE_APK_PATH%

REM ==================== 创建 Git Tag ====================
echo [INFO] 创建 Git Tag：%VERSION%

REM 检查 tag 是否已存在
git tag -l "%VERSION%" | findstr /r "." >nul
if not errorlevel 1 (
    echo [WARNING] Tag %VERSION% 已存在！
    set /p "DELETE_TAG=是否删除并重新创建？(y/N): "
    if /i "!DELETE_TAG!"=="y" (
        git tag -d "%VERSION%"
        git push origin ":refs/tags/%VERSION%" 2>nul
    ) else (
        echo [ERROR] Tag 已存在，无法继续
        exit /b 1
    )
)

REM 创建 tag
git tag -a "%VERSION%" -m "Release %VERSION%"
git push origin "%VERSION%"
if errorlevel 1 (
    echo [ERROR] 推送 Tag 失败！
    exit /b 1
)

echo [SUCCESS] Git Tag 已创建并推送

REM ==================== 创建 GitHub Release ====================
echo [INFO] 创建 GitHub Release...

REM 使用 GitHub CLI 创建 Release 并上传 APK
gh release create "%VERSION%" ^
    --repo "%RELEASE_REPO%" ^
    --title "Release %VERSION%" ^
    --notes "%RELEASE_NOTES%" ^
    "%RELEASE_APK_PATH%"

if errorlevel 1 (
    echo [ERROR] 创建 Release 失败！
    exit /b 1
)

echo [SUCCESS] GitHub Release 已创建

REM ==================== 清理 ====================
echo [INFO] 清理临时文件...
rd /s /q "%TEMP_DIR%" 2>nul

REM ==================== 完成 ====================
echo.
echo ==========================================
echo [SUCCESS] 发版完成！
echo ==========================================
echo.
echo [INFO] 版本：%VERSION%
echo [INFO] Release 页面：https://github.com/%RELEASE_REPO%/releases/tag/%VERSION%
echo [INFO] APK 文件：%RELEASE_APK_NAME%
echo.
echo [INFO] 用户现在可以在应用中检查更新并下载此版本。
echo.

endlocal

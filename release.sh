#!/bin/bash
#
# KTools 发版脚本
#
# 使用方法：
#   ./release.sh <version> [release_notes]
#
# 示例：
#   ./release.sh v1.0.0
#   ./release.sh v1.0.0 "修复了一些 bug，新增更新功能"
#
# 前置条件：
#   1. 已安装 GitHub CLI (gh) 并登录
#   2. 已配置发版仓库 ktools-res
#   3. 当前在源码仓库 ktools 根目录
#
# @author Morning Zeng
# @since 2026-07-28

set -e

# ==================== 配置 ====================
SOURCE_REPO="MorningZengJ/ktools"
RELEASE_REPO="MorningZengJ/ktools-res"
APK_NAME_PREFIX="ktools"
BUILD_TYPE="release"

# ==================== 颜色输出 ====================
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# ==================== 辅助函数 ====================
print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
    exit 1
}

# ==================== 参数检查 ====================
if [ -z "$1" ]; then
    print_error "请提供版本号！\n\n使用方法：./release.sh <version> [release_notes]\n示例：./release.sh v1.0.0 \"Release notes\""
fi

VERSION="$1"
RELEASE_NOTES="${2:-Release $VERSION}"

# 验证版本号格式
if [[ ! "$VERSION" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
    print_error "版本号格式错误！应为 vX.Y.Z 格式，如 v1.0.0"
fi

print_info "发版版本：$VERSION"
print_info "发布说明：$RELEASE_NOTES"

# ==================== 环境检查 ====================
print_info "检查环境..."

# 检查是否在正确的目录
if [ ! -f "app/build.gradle.kts" ]; then
    print_error "请在 KTools 源码仓库根目录运行此脚本！"
fi

# 检查 GitHub CLI
if ! command -v gh &> /dev/null; then
    print_error "未安装 GitHub CLI！请先安装：https://cli.github.com/"
fi

# 检查 GitHub CLI 登录状态
if ! gh auth status &> /dev/null; then
    print_error "GitHub CLI 未登录！请先运行：gh auth login"
fi

# 检查是否有未提交的更改
if [ -n "$(git status --porcelain)" ]; then
    print_warning "检测到未提交的更改！"
    read -p "是否继续发版？(y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        print_info "已取消发版"
        exit 0
    fi
fi

print_success "环境检查通过"

# ==================== 构建 APK ====================
print_info "开始构建 Release APK..."

# 清理旧构建
./gradlew clean

# 构建 Release APK
./gradlew assemble${BUILD_TYPE^}

APK_PATH="app/build/outputs/apk/${BUILD_TYPE}/app-${BUILD_TYPE}.apk"

if [ ! -f "$APK_PATH" ]; then
    print_error "APK 构建失败！未找到：$APK_PATH"
fi

APK_SIZE=$(du -h "$APK_PATH" | cut -f1)
print_success "APK 构建完成：$APK_PATH ($APK_SIZE)"

# ==================== 准备发版文件 ====================
print_info "准备发版文件..."

# 创建临时目录
TEMP_DIR=$(mktemp -d)
RELEASE_APK_NAME="${APK_NAME_PREFIX}-${VERSION}.apk"
RELEASE_APK_PATH="${TEMP_DIR}/${RELEASE_APK_NAME}"

# 复制并重命名 APK
cp "$APK_PATH" "$RELEASE_APK_PATH"
print_success "APK 已复制到：$RELEASE_APK_PATH"

# ==================== 创建 Git Tag ====================
print_info "创建 Git Tag：$VERSION"

# 检查 tag 是否已存在
if git tag -l "$VERSION" | grep -q "$VERSION"; then
    print_warning "Tag $VERSION 已存在！"
    read -p "是否删除并重新创建？(y/N): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        git tag -d "$VERSION"
        git push origin ":refs/tags/$VERSION" 2>/dev/null || true
    else
        print_error "Tag 已存在，无法继续"
    fi
fi

# 创建 tag
git tag -a "$VERSION" -m "Release $VERSION"
git push origin "$VERSION"

print_success "Git Tag 已创建并推送"

# ==================== 创建 GitHub Release ====================
print_info "创建 GitHub Release..."

# 使用 GitHub CLI 创建 Release 并上传 APK
gh release create "$VERSION" \
    --repo "$RELEASE_REPO" \
    --title "Release $VERSION" \
    --notes "$RELEASE_NOTES" \
    "$RELEASE_APK_PATH"

print_success "GitHub Release 已创建"

# ==================== 清理 ====================
print_info "清理临时文件..."
rm -rf "$TEMP_DIR"

# ==================== 完成 ====================
echo
echo "=========================================="
print_success "发版完成！"
echo "=========================================="
echo
print_info "版本：$VERSION"
print_info "Release 页面：https://github.com/${RELEASE_REPO}/releases/tag/${VERSION}"
print_info "APK 文件：${RELEASE_APK_NAME}"
echo
print_info "用户现在可以在应用中检查更新并下载此版本。"
echo

# Coding Rules

Before writing code:

1. Check project dependency versions
2. Prefer current stable APIs
3. Avoid deprecated APIs
4. Use Context7 when library APIs are involved
5. Follow existing project patterns


# KTools

个人工具类 Android 应用（Jetpack Compose + Hilt + Room + Retrofit）。

## 会话启动要求

**每次会话必须按顺序先读取以下文件：**

1. `.claude/system.md` — 系统架构、模块边界、技术栈、数据流
2. `.claude/policy.md` — 开发规范、代码组织、依赖管理
3. `.claude/rule.md` — Agent 行为规则、禁止事项、不确定性处理

这些文件是权威的项目上下文。遇到不确定时，先搜索源码和配置，仍无法确认则向用户询问。
\r

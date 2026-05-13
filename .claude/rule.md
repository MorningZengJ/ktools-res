# KTools Agent 行为规则

## 必读规则

- **每次会话开始必须先通读 `.claude/system.md`、`.claude/policy.md`、`.claude/rule.md`。**
- **有任何不确定，必须先从源码、配置、测试、部署脚本和已有文档中寻找依据。**
- **找不到依据或存在冲突时，必须向用户询问，禁止模糊处理、臆测或把猜测当事实。**
- **禁止重复造轮子；已有公共能力、工具、约定或模块可复用时必须优先复用。**
- **修改前先查已有实现，修改后说明验证结果或未验证原因。**

## 代码修改规则

- 修改前先确认目标文件和相关依赖的当前状态
- 新增 Compose 页面必须在 `DrawerNavigationEnum` 中注册路由
- 新增 Room DAO 方法需在 `dao/` 包下对应文件中添加
- 新增网络接口需在 `service/retrofit/` 下定义 Retrofit 接口
- 新增 Hilt 绑定需在 `ProvideModule` 中添加 `@Provides` 方法
- 新增依赖必须通过 `gradle/libs.versions.toml` 管理

## 禁止事项

- 不得在 build.gradle.kts 中硬编码依赖版本
- 不得绕过 SQLCipher 直接操作明文数据库
- 不得在 UI 层直接访问 DAO 或网络服务，必须通过 ViewModel
- 不得删除现有的加密相关代码（KeyStoreManager、EncryptedSharedPreferences、SQLCipher）
- 不得将 EncryptedSharedPreferences 密钥硬编码

## 不确定性处理

- 当源码证据不足时，列出已检查的内容和需要用户确认的具体问题
- 禁止用模糊语言掩盖不确定性（如"可能"、"大概"、"应该"）
- 明确标注信息来源：源码确认、需用户确认、已知风险、未在源码中找到

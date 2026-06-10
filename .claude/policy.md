# KTools 开发规范

## 文件与函数限制

- 单文件尽量 <= 500 行
- 超过 300 行时优先考虑拆分
- 单函数尽量 <= 50 行

## 构建与依赖

- 使用 Gradle Kotlin DSL，依赖版本统一在 `gradle/libs.versions.toml` 管理
- 新增依赖必须通过 version catalog 引用，禁止在 build.gradle.kts 中硬编码版本号
- KSP 用于 Room 和 Moshi 的注解处理；KSP 用于 Hilt 的注解处理
- JVM target 为 11，不得降低

## 包结构与代码组织

- 所有代码位于 `com.morningzeng.ktools` 包下
- 分层约定：`ui/view`（Compose 页面）→ `vm`（ViewModel）→ `service/repository`（Repository）→ `dao`/`service`（数据层）→ `config`（配置）
- 自定义 Compose 组件放 `ui/compose/`
- 日历组件放 `ui/compose/calendar/`
- 同步相关组件放 `ui/compose/sync/`
- 工具类放 `utils/`
- 日历工具放 `utils/calendar/`
- 枚举放 `enums/`
- 数据模型：`model/dto`（网络传输对象）、`model/entity`（Room 实体）、`model/seal`（密封类）
- Hilt 模块放 `di/`，限定符注解放 `di/annotations/`
- 通知相关放 `notification/`
- 服务层按职责分包：`service/repository`（Repository）、`service/retrofit`（Retrofit 接口）、`service/sync`（同步协议）、`service/sync/bluetooth`（BLE 传输）、`service/sync/wifi`（WiFi 传输）、`service/transfer`（应用传输）

## 依赖注入

- 所有全局单例通过 `ProvideModule`（`@InstallIn(SingletonComponent::class)`）提供
- Retrofit 实例按服务区分，使用自定义限定符注解（如 `@JustMySocksRetrofit`、`@TestOkHttpClient`）
- ViewModel 使用 `@HiltViewModel` + `@Inject constructor`

## 导航

- 路由统一定义在 `Route` sealed class 中（`ui/navigation/Route.kt`）
- 主页面通过 `showInDrawer` 和 `showInBottomBar` 控制导航位置
- 子页面通过 `createRoute()` 方法生成带参数的路由
- 新增主页面需在 `Route` 中添加 data object 并设置 `showInDrawer = true`

## 数据持久化

- Room 数据库通过 SQLCipher 加密，密钥由 `KeyStoreManager` 生成并存入 EncryptedSharedPreferences
- 简单键值配置使用 DataStore Preferences
- 敏感信息（如数据库密码、AI API Key）使用 EncryptedSharedPreferences

## 网络

- Retrofit 接口定义在 `service/retrofit/` 下
- JSON 序列化使用 Moshi（配合 `@JsonClass(generateAdapter = true)` 代码生成）
- 工具方法在 `utils/MoshiUtils` 中

## UI 与 Compose

- 使用 Material3 组件和主题
- 支持动态取色（Android 12+）和暗色主题
- 主题预设在 `ThemePreset` 枚举中定义
- 自定义可复用组件放 `ui/compose/`
- 字符串资源放 `res/values/strings.xml`，支持英文翻译在 `res/values-en/strings.xml`

## 测试

- 单元测试：`app/src/test/`
- 仪器化测试：`app/src/androidTest/`
- 测试框架：MockK + Coroutines Test
- 当前测试覆盖 ViewModel、Repository、DTO、Calendar 工具层

## 代码风格

- Kotlin 官方代码风格（`kotlin.code.style=official` in gradle.properties）
- 作者注释使用 `@author Morning Zeng` + `@since YYYY-MM-DD` 格式

## 禁止魔法值与硬编码

- 禁止使用魔法值。所有业务含义明确的数字、字符串、布尔值、枚举值、路径、键名、状态码、时间间隔、尺寸、阈值、正则表达式和协议字段都必须命名化。
- 禁止硬编码业务规则、环境差异、第三方协议、权限、角色、路由、接口地址、存储 key、错误码、文案、格式、单位和默认配置。
- 必须优先使用常量、枚举、配置对象、schema、类型定义、领域对象、资源文件或集中配置来表达可复用值。
- 接收参数、传递参数和返回结果时，必须根据具体语言定义清晰的对象、结构体、DTO、类型、接口、schema 或值对象；禁止用散落的裸参数、位置参数列表、未命名 tuple/map、临时字典或未建模 JSON 在模块间传递业务数据。
- 跨模块、跨层、跨进程或对外 API 的数据契约必须显式建模，并保持字段命名、默认值、校验规则和错误结构可追踪。
- 只有语言或框架约定本身要求的字面量可以保留；一旦字面量承载业务含义，必须抽取并命名。
- 发现现有魔法值或硬编码时，新增代码不得继续扩散；涉及修改区域时应优先局部收敛，无法立即处理的必须标记为 `Known risk` 或 `TODO`。

## 技术方案决策流程

新增功能时：

1. 当前项目是否已有现成能力
2. 是否已有可复用公共模块
3. 是否存在成熟稳定的第三方生态方案
4. 是否可以通过轻量封装实现需求
5. 最后才允许从零实现

禁止默认直接手写完整功能。优先保证可维护性、一致性、可扩展性、长期演进能力和 AI 后续协作稳定性，而不是短期"能运行"。

## 依赖治理规则

- 引入依赖前必须评估是否已有同类依赖
- 优先复用现有技术栈，避免功能重叠
- 评估包体积、社区活跃度、维护状态、生态兼容性、长期维护成本和安全风险
- 存在更轻量方案且能满足需求时，优先选择更轻量方案
- 避免无节制引入依赖

## 代码生成前检查

在生成代码前：

1. 先分析影响范围
2. 给出模块拆分方案
3. 判断是否需要新增文件
4. 避免造成架构膨胀

拿到需求后：

1. 必须先制定 plan。
2. 必须在用户明确同意后才执行。

Do not sacrifice architecture quality for speed.

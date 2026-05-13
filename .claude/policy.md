# KTools 开发规范

## 构建与依赖

- 使用 Gradle Kotlin DSL，依赖版本统一在 `gradle/libs.versions.toml` 管理
- 新增依赖必须通过 version catalog 引用，禁止在 build.gradle.kts 中硬编码版本号
- KSP 用于 Room 和 Moshi 的注解处理；KAPT 用于 Hilt 的注解处理
- JVM target 为 11，不得降低

## 包结构与代码组织

- 所有代码位于 `com.morningzeng.ktools` 包下
- 分层约定：`ui/view`（Compose 页面）→ `vm`（ViewModel）→ `dao`/`service`（数据层）→ `config`（配置）
- 自定义 Compose 组件放 `ui/compose/`
- 工具类放 `utils/`
- 枚举放 `enums/`
- 数据模型：`model/dto`（网络传输对象）、`model/entity`（Room 实体）、`model/seal`（密封类）
- Hilt 模块放 `di/`，限定符注解放 `di/annotations/`

## 依赖注入

- 所有全局单例通过 `ProvideModule`（`@InstallIn(SingletonComponent::class)`）提供
- Retrofit 实例按服务区分，使用自定义限定符注解（如 `@JustMySocksRetrofit`）
- ViewModel 使用 `@HiltViewModel` + `@Inject constructor`

## 导航

- 路由定义在 `DrawerNavigationEnum` 枚举中，每个枚举项对应一个抽屉页面
- 子页面（如编辑页）通过 `childrenNav()` 方法注册
- 新增页面需在 `DrawerNavigationEnum` 中添加枚举项并实现 `childrenNav()`

## 数据持久化

- Room 数据库通过 SQLCipher 加密，密钥由 `KeyStoreManager` 生成并存入 EncryptedSharedPreferences
- 简单键值配置使用 DataStore Preferences
- 敏感信息（如数据库密码）使用 EncryptedSharedPreferences

## 网络

- Retrofit 接口定义在 `service/retrofit/` 下
- JSON 序列化使用 Moshi（配合 `@JsonClass(generateAdapter = true)` 代码生成）
- 工具方法在 `utils/MoshiUtils` 中

## UI 与 Compose

- 使用 Material3 组件和主题
- 支持动态取色（Android 12+）和暗色主题
- 自定义可复用组件放 `ui/compose/`
- 字符串资源放 `res/values/strings.xml`，硬编码中文字符串应避免（当前存在部分硬编码）

## 测试

- 单元测试：`app/src/test/`
- 仪器化测试：`app/src/androidTest/`
- 当前测试覆盖极低，新增功能应附带测试

## 代码风格

- Kotlin 官方代码风格（`kotlin.code.style=official` in gradle.properties）
- 作者注释使用 `@author Morning Zeng` + `@since YYYY-MM-DD` 格式

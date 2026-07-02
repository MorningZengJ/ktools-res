# Repository Guidelines

## Required Context

- At the start of every task, read `.claude/system.md`, `.claude/policy.md`, and `.claude/rule.md`.
- Treat those files as the authoritative project context for architecture, development policy, and agent behavior.
- If those files conflict with source or Gradle configuration, prefer the checked-in source/configuration and call out the discrepancy.
- Search source, configuration, tests, scripts, and existing documentation before asking the user.

## Project Overview

KTools is a single-module personal Android tools app.

- Package: `com.morningzeng.ktools`
- Module: `:app`
- UI: Jetpack Compose + Material3
- Navigation: Navigation Compose, routes centralized in `ui/navigation/Route.kt`
- Dependency injection: Dagger Hilt
- Persistence: Room with SQLCipher, DataStore Preferences, EncryptedSharedPreferences
- Networking: Retrofit, Moshi, OkHttp
- Background work: WorkManager
- Build: Gradle Kotlin DSL with version catalog at `gradle/libs.versions.toml`

Current Gradle configuration confirms:

- `compileSdk = 37`
- `minSdk = 26`
- `targetSdk = 37`
- Java/Kotlin JVM target: 17

## Common Commands

Use the Windows Gradle wrapper in this workspace unless the environment supports `./gradlew`.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat installDebug
adb shell am start -n com.morningzeng.ktools/.MainActivity
```

## Code Organization

- Production code: `app/src/main/java/com/morningzeng/ktools/`
- Unit tests: `app/src/test/`
- Instrumented tests: `app/src/androidTest/`
- Resources: `app/src/main/res/`
- Version catalog: `gradle/libs.versions.toml`

Follow the existing layering:

```text
Compose View -> ViewModel -> Repository -> DAO / Service -> Room / Retrofit / Platform APIs
```

Important package conventions:

- `ui/view/`: feature screens
- `ui/compose/`: reusable Compose components
- `ui/navigation/`: navigation routes and app navigation UI
- `vm/`: ViewModels
- `service/repository/`: repositories
- `service/retrofit/`: Retrofit interfaces
- `service/sync/`: sync protocol and transports
- `dao/`: Room DAOs
- `model/dto/`: network/import/export DTOs
- `model/entity/`: Room entities
- `model/seal/`: sealed UI/domain states
- `di/`: Hilt modules and bindings
- `utils/calendar/`: calendar and lunar calendar logic

## Development Rules

- Prefer existing project patterns and reusable components before adding new abstractions.
- Keep dependencies in `gradle/libs.versions.toml`; do not hardcode dependency versions in `build.gradle.kts`.
- Use KSP for Room, Moshi, and Hilt annotation processing as already configured.
- Add global singletons through `ProvideModule` with appropriate Hilt scopes and qualifiers.
- Keep UI code in Compose and route new main pages through `Route`.
- Put user-facing strings in resources, with English translations under `res/values-en/`.
- Do not access DAO or Retrofit services directly from UI; go through ViewModel and Repository layers.
- Do not bypass SQLCipher or remove encryption-related code.
- Avoid magic values. Use constants, enums, configuration objects, DTOs, or resources for business-significant values.
- Model cross-layer data explicitly instead of passing unstructured maps, unnamed tuples, or loose parameter clusters.
- Keep files preferably under 500 lines; when touching files over 300 lines, consider local extraction if it reduces complexity.
- New or modified files should use CRLF line endings.

## Testing Expectations

- For production logic changes, add or update focused unit tests under `app/src/test/`.
- For DAO/database behavior, use instrumented tests under `app/src/androidTest/` when required.
- For Compose UI behavior, prefer targeted tests where the project already has test support.
- If tests cannot be run, report the exact command that was skipped or failed and why.

## Agent Workflow

1. Read required context files and inspect relevant source before planning changes.
2. State the impact area and intended file changes before editing.
3. Keep edits scoped to the request and avoid unrelated refactors.
4. Preserve user changes in the working tree.
5. After changes, run the narrowest useful verification command available.
6. Summarize changed files, verification, and any known risk.


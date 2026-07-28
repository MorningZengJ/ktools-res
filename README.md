# KTools

> [**English**](./README.md) | [中文](./README.zh.md)

A personal Android toolbox app built with Jetpack Compose and Material 3.

<p float="left">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white" alt="Compose" />
  <img src="https://img.shields.io/badge/Material_3-6750A4?style=flat" alt="Material3" />
  <img src="https://img.shields.io/badge/Dagger_Hilt-1784D2?style=flat" alt="Hilt" />
  <img src="https://img.shields.io/badge/Room-2D3748?style=flat" alt="Room" />
  <img src="https://img.shields.io/badge/SQLCipher-4A5568?style=flat" alt="SQLCipher" />
  <img src="https://img.shields.io/badge/Retrofit-3DDC84?style=flat&logo=square&logoColor=white" alt="Retrofit" />
</p>

## Features

| Module | Description |
|---|---|
| **Holiday Tracker** | Create, edit, and track all kinds of events (birthdays, festivals, memorials, subscription renewals, etc.). Supports bidirectional conversion between Gregorian and lunar calendars. Recurrence rules: yearly / monthly / weekly / daily / custom. Swipe gestures and draggable FAB. |
| **Tag Manager** | Tag CRUD with 10 emotion types (TagType). Custom tag colors. Many-to-many association between holidays and tags via `HolidayTagRelation`. Batch tag assignment. |
| **TMDB Watchlist** | Search TMDB (movies & TV shows), browse trending and discover pages, add to local watchlist. Mark watched / unwatched, add notes and personal ratings. Detail pages include cast, season info, and similar recommendations. TMDB v4 OAuth login for authenticated API access. |
| **Just My Socks** | Monitor bandwidth usage via the JustMySocks API. Progress bar showing percentage, total, used, and reset day countdown. |
| **Check-in** | Daily check-in with thousand-points-to-CNY conversion. |
| **App Share** | Scan local APKs, share and install apps across devices. App usage stats (today / this week). BLE + WiFi dual transport channels. |
| **Sync** | Cross-device data sync via WiFi LAN and Bluetooth. Supports incremental or overwrite merge modes. |
| **AI Assistant** | Multi-provider AI configuration (OpenAI, Anthropic, Gemini, DeepSeek, Qwen, Wenxin, Kimi, custom). Connection test and model fetching. Auto-select the best available provider. API keys stored in EncryptedSharedPreferences. |
| **Calendar Tools** | Full lunar calendar system (Gregorian-lunar conversion, 16 traditional festivals, 24 solar terms). |
| **Holiday Report** | Statistical charts (Vico): overview, emotion distribution, monthly distribution, calendar type, recurrence type, yearly timeline. |
| **Profile** | Avatar cropping, nickname, email, and signature editing. |
| **Notifications** | WorkManager-based holiday reminders with emotion-toned notification text. |

## Tech Stack

| Layer | Technology |
|---|---|
| UI | Jetpack Compose + Material 3 (dynamic color, dark theme, glass effects) |
| Navigation | Navigation Compose + drawer + bottom bar (routes defined in `Route` sealed class) |
| DI | Dagger Hilt (singleton scope, `ProvideModule`) |
| Database | Room + SQLCipher (static encryption) |
| Networking | Retrofit 2 + Moshi + OkHttp |
| Key Storage | AndroidX Security (EncryptedSharedPreferences, MasterKey AES-256-GCM) |
| Preferences | DataStore Preferences |
| Charts | Vico |
| Images | Coil 3 + Image Cropper |
| Background | WorkManager |
| Build | Gradle Kotlin DSL + Version Catalog |

## Architecture

```
Compose View  →  ViewModel  →  Repository  →  DAO / Service  →  Room / Retrofit
```

- **`ui/view/`** — Feature screens
- **`ui/compose/`** — Reusable Compose components
- **`ui/navigation/`** — Route definitions and navigation UI
- **`vm/`** — ViewModels (`@HiltViewModel`)
- **`service/repository/`** — Repository layer
- **`service/retrofit/`** — Retrofit interfaces
- **`service/sync/`** — Sync protocol and transport layer (BLE / WiFi)
- **`dao/`** — Room DAOs
- **`model/dto/`** — Network and import/export DTOs
- **`model/entity/`** — Room entities
- **`model/seal/`** — Sealed UI/domain states
- **`di/`** — Hilt modules and qualifier annotations
- **`utils/calendar/`** — Lunar calendar and solar term logic

## Security

- **Database Encryption**: Room database is encrypted via SQLCipher. The key is generated on first launch and stored in `EncryptedSharedPreferences` (AES-256-SIV key encryption, AES-256-GCM value encryption).
- **AI API Keys**: Stored in a separate `EncryptedSharedPreferences` file (`k_tools_ai_keys`), isolated from the database key.
- **TMDB Tokens**: OAuth access tokens are stored in the same encrypted preferences as AI keys.
- **Network Auth**: TMDB v4 Bearer tokens are injected via OkHttp interceptor (`TmdbAuthInterceptor`).

## Data Flow

```
View (Compose)
  → ViewModel (@HiltViewModel, holds Repository reference)
    → Repository (business logic, API calls)
      → DAO (Room, Flow-driven)
      → Retrofit Service (network requests)
      → SyncManager (BLE / WiFi transfer)
```

## Project Structure

```
app/src/main/java/com/morningzeng/ktools/
├── AppApplication.kt                    # Hilt Application entry
├── MainActivity.kt                      # Single Activity, hosts Compose + drawer navigation
├── config/
│   ├── AppDataStore.kt                  # DataStore preference helpers
│   ├── DatabaseConfig.kt                # Room database + SQLCipher configuration
│   ├── KeyStoreManager.kt              # EncryptedSharedPreferences wrapper
│   └── SyncDataInitializer.kt          # Sync seed data
├── dao/
│   ├── HolidayDAO.kt
│   ├── TagDAO.kt
│   ├── HolidayTagRelationDAO.kt
│   ├── JustMySocksHistoryDAO.kt
│   ├── CheckinSiteDAO.kt
│   ├── CheckinAuthDAO.kt
│   ├── SyncHistoryDAO.kt
│   └── WatchlistDAO.kt
├── di/
│   ├── ProvideModule.kt                 # Hilt singleton bindings
│   ├── DynamicBaseUrlInterceptor.kt
│   ├── CheckinCookieInterceptor.kt
│   ├── TmdbAuthInterceptor.kt          # TMDB Bearer token injection
│   └── annotations/
│       ├── JustMySocksRetrofit.kt
│       ├── CheckinRetrofit.kt
│       ├── TestOkHttpClient.kt
│       └── TmdbRetrofit.kt
├── enums/
│   ├── AIProvider.kt
│   ├── CalendarType.kt
│   ├── MediaType.kt                     # MOVIE / TV
│   ├── WatchlistTab.kt                  # ALL / UNWATCHED / WATCHED
│   └── ... (ThemeMode, ThemePreset, TagType, etc.)
├── model/
│   ├── Constants.kt                     # Global constants
│   ├── ProfileData.kt
│   └── TopBarTitleData.kt
├── model/dto/
│   ├── tmdb/
│   │   ├── ConfigurationResponse.kt
│   │   ├── GenreListResponse.kt
│   │   ├── MovieDetail.kt
│   │   ├── TvDetail.kt
│   │   ├── SeasonDetail.kt
│   │   ├── PersonDetail.kt
│   │   ├── TmdbSearchResponse.kt
│   │   ├── TmdbAuthDTO.kt              # Request / access token DTOs
│   │   └── TmdbImages.kt
│   ├── AIServiceConfigDTO.kt
│   ├── BackupData.kt
│   └── ...
├── model/entity/
│   ├── Holiday.kt
│   ├── HolidayTag.kt
│   ├── HolidayTagRelation.kt
│   ├── JustMySocksHistory.kt
│   └── WatchlistItem.kt
├── model/seal/
│   ├── OperationResult.kt               # Sealed Result<T> for API calls
│   ├── SyncState.kt
│   ├── UiMessage.kt
│   └── ...
├── notification/
│   ├── HolidayReminderWorker.kt         # WorkManager periodic check
│   ├── NotificationConstants.kt
│   └── NotificationInitializer.kt
├── service/
│   ├── AIService.kt
│   ├── CalendarService.kt
│   ├── CalendarCalculator.kt
│   ├── DataExportService.kt
│   ├── DataImportService.kt
│   ├── HolidayDescriptionBuilder.kt
│   ├── repository/
│   │   ├── HolidayRepository.kt
│   │   ├── TagRepository.kt
│   │   ├── JustMySocksRepository.kt
│   │   ├── PreferencesRepository.kt
│   │   ├── AIServiceRepository.kt
│   │   └── WatchlistRepository.kt      # TMDB API + local CRUD
│   ├── retrofit/
│   │   ├── JustMySocksService.kt
│   │   └── TmdbService.kt              # TMDB v3 data + v4 OAuth
│   ├── sync/                           # SyncManager, SyncProtocol, SyncTransport
│   ├── sync/bluetooth/                 # BLE scan, advertise, transfer
│   ├── sync/wifi/                      # NSD, WiFi LAN transfer
│   └── transfer/                       # App transfer connections
├── ui/
│   ├── compose/
│   │   ├── CalendarComponents.kt
│   │   ├── CalendarDayCell.kt
│   │   ├── CalendarGrid.kt
│   │   ├── CalendarPicker.kt
│   │   ├── BatchTagSheet.kt
│   │   ├── TagChip.kt
│   │   ├── TagColorSelector.kt
│   │   └── ...
│   ├── navigation/
│   │   ├── Route.kt                    # Centralized route definitions
│   │   ├── AppNavGraph.kt              # NavHost composition
│   │   ├── AppNavigationBar.kt         # Bottom navigation bar
│   │   └── ModernTopBar.kt
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Type.kt
│   │   ├── Theme.kt
│   │   ├── GlassEffect.kt
│   │   └── Dimens.kt
│   └── view/
│       ├── HolidayView.kt
│       ├── HolidayEditorView.kt
│       ├── holiday/
│       │   ├── HolidayCard.kt
│       │   ├── HolidayFilterComponents.kt
│       │   ├── SwipeItem.kt
│       │   └── report/                  # HolidayReportView + chart cards
│       ├── TagManagerView.kt
│       ├── JustMySocksView.kt
│       ├── WatchlistView.kt            # TMDB watchlist main screen
│       ├── watchlist/
│       │   └── WatchlistDetailView.kt  # Movie / TV details + cast + seasons
│       ├── tmdb/
│       │   └── TmdbLoginView.kt        # TMDB OAuth WebView login
│       ├── SettingsView.kt
│       ├── settings/                    # ThemeSettingsCard, AISettingsCard, etc.
│       ├── SyncView.kt
│       ├── AppShareView.kt
│       ├── ProfileView.kt
│       └── checkin/
├── utils/
│   ├── MoshiUtils.kt
│   ├── HumanUtils.kt
│   ├── NumberUtils.kt
│   └── calendar/
│       ├── BaseCalendar.kt
│       ├── ChineseCalendar.kt          # Full lunar calendar conversion
│       ├── Lunar.kt
│       ├── Solar.kt
│       ├── ChineseFestival.kt          # 16 traditional festivals
│       └── SolarTermCalculator.kt      # 24 solar terms
└── vm/
    ├── HolidayViewModel.kt
    ├── HolidayReportViewModel.kt
    ├── HolidayEditorViewModel.kt
    ├── HolidayDetailViewModel.kt
    ├── TagViewModel.kt
    ├── TagHolidayListViewModel.kt
    ├── JustMySocksViewModel.kt
    ├── CheckinViewModel.kt
    ├── WatchlistViewModel.kt           # TMDB watchlist + search + trending
    ├── TmdbLoginViewModel.kt           # OAuth flow
    ├── SyncViewModel.kt
    ├── AppShareViewModel.kt
    ├── SettingsViewModel.kt
    ├── AISettingsViewModel.kt
    ├── ProfileViewModel.kt
    └── MainViewModel.kt
```

## Navigation

All routes are defined centrally in the `Route` sealed class. Each route declares its title, icon, and whether it appears in the bottom bar and/or drawer.

| Route | Bottom Bar | Drawer |
|---|---|---|
| `Holiday` | Yes | Yes |
| `AppShare` | Yes | Yes |
| `Watchlist` | Yes | Yes |
| `Checkin` | Yes | Yes |
| `JustMySocks` | Yes | Yes |
| `TagManager` | No | Yes |
| `Sync` | No | Yes |
| `Settings` | No | Yes |
| `TmdbLogin` | No | No (fullscreen) |
| `ImageCrop` | No | No (fullscreen) |

## Build

```powershell
# Windows (PowerShell)
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat installDebug

# Launch the app
adb shell am start -n com.morningzeng.ktools/.MainActivity
```

### Build Configuration

| Property | Value |
|---|---|
| compileSdk | 37 |
| minSdk | 26 (Android 8.0) |
| targetSdk | 37 |
| JVM Target | 17 |
| Version Catalog | `gradle/libs.versions.toml` |
| Annotation Processing | KSP (Room, Moshi, Hilt) |

### Key Dependencies

| Component | Library | Version |
|---|---|---|
| DI | Dagger Hilt | 2.60.1 |
| Networking | Retrofit 2 + Moshi | 3.0.0 / 1.15.2 |
| Database | Room + SQLCipher | 2.8.4 / 4.17.0 |
| Crypto | AndroidX Security Crypto | 1.1.0 |
| Storage | DataStore Preferences | 1.2.1 |
| Compose BOM | androidx.compose | 2026.06.01 |
| Navigation | Navigation Compose | 2.9.8 |
| Charts | Vico | 3.2.3 |
| Images | Coil 3 + Image Cropper | 3.5.0 / 4.7.0 |
| Background | WorkManager | 2.11.2 |
| Lunar Calendar | 6tail/lunar | 1.7.7 |

## Testing

- **Unit Tests** (`app/src/test/`): ViewModel, Repository, DTO, calendar utility, and service tests. Frameworks: MockK + Coroutines Test.
- **Instrumented Tests** (`app/src/androidTest/`): HolidayDAO database tests.

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugUnitTest
```

## Internationalization (i18n)

- User-facing strings are defined in `res/values/strings.xml` (Chinese).
- English translations are in `res/values-en/strings.xml`.
- TMDB API language preference is stored in DataStore (`Constants.Tmdb.languageKey`), default `zh-CN`, fallback `en-US`.

## Development Guidelines

- **No magic values**: All business-significant literals must be named via constants, enums, or configuration objects.
- **Explicit data contracts**: Cross-layer data is modeled via DTOs, entities, or sealed classes. Raw maps or unnamed tuples are prohibited.
- **Layer separation**: The UI layer must not access DAO or Retrofit directly. All data access goes through `ViewModel → Repository`.
- **Dependency versions**: Managed uniformly in `gradle/libs.versions.toml`.
- **Single source of truth for routes**: All routes defined in `ui/navigation/Route.kt`.
- **File size**: Target under 500 lines; prefer splitting when exceeding 300 lines.
- **Line endings**: CRLF for all source files.

## Permissions

| Permission | Purpose |
|---|---|
| `QUERY_ALL_PACKAGES` | Enumerate installed apps (App Share) |
| `PACKAGE_USAGE_STATS` | App usage statistics |
| `INTERNET` / `ACCESS_NETWORK_STATE` | TMDB, JustMySocks, check-in APIs |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_MULTICAST_STATE` | WiFi LAN sync (NSD) |
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` / `BLUETOOTH_ADVERTISE` | BLE sync |
| `POST_NOTIFICATIONS` | Holiday reminder notifications |
| `REQUEST_INSTALL_PACKAGES` | Install APKs via PackageInstaller |

## License

Private project — All rights reserved.

## Author

Morning Zeng

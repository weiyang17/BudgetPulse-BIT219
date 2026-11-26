# BudgetPulse — BIT219 Project Rules & Architecture

## Tech Stack (Mandatory — Do Not Deviate)
- **Language:** Kotlin
- **UI Framework:** Jetpack Compose with Material Design 3 (NO legacy XML layouts)
- **Architecture:** Clean Architecture with Unidirectional Data Flow (UDF) and Manual Dependency Injection via `AppContainer` (`DefaultAppContainer`) — DO NOT use Hilt or Dagger.
- **Navigation:** Jetpack Navigation Compose (`NavHost`, `NavController`) with type-safe route arguments and `WindowSizeClass` adaptive layouts (Phone vs. Tablet).
- **Networking (Part 3):** Retrofit + Kotlin Serialization (or Gson) + Coroutines (`suspend`, `viewModelScope`) + Coil (`AsyncImage`) for remote images.
- **Local Persistence (Part 4):** Room Database (`@Entity`, `@Dao`, `@Database` with `Flow`) + Jetpack Preferences DataStore.
- **Testing & Debugging (Part 5):** `android.util.Log` with descriptive tags, JUnit4 unit tests (`src/test/`), and Compose UI tests (`createComposeRule()` in `src/androidTest/`).

## Package Structure
- `data/local/` — Room entities, DAOs, Database, and DataStore preferences repository
- `data/remote/` — Retrofit API interfaces and DTOs
- `data/repository/` — Repository interfaces and implementations
- `di/` — `AppContainer.kt`
- `ui/theme/` — Material 3 `Color.kt`, `Type.kt`, `Theme.kt` (Light & Dark modes)
- `ui/navigation/` — Navigation routes and `BudgetPulseNavHost`
- `ui/screens/` — Screen composables (`WelcomeScreen`, `DashboardScreen`, `TransactionHistoryScreen`, `AddEditTransactionScreen`, `AnalyticsScreen`, `SettingsScreen`)
- `ui/viewmodel/` — ViewModels and ViewModelFactories

## Coding Rules
1. Never reference `Context`, `Activity`, or `@Composable` inside a `ViewModel`.
2. Always expose immutable `StateFlow` from ViewModels; collect in Compose using `collectAsStateWithLifecycle()`.
3. Include `contentDescription` on all icons/images and support both Light and Dark themes consistently.
4. Keep `MainActivity` clean—delegate navigation and screen rendering to `BudgetPulseApp()`.
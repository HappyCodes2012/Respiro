# Respiro architecture

Clean Architecture split into Gradle modules, wired with Hilt.

```
:app                 Application, MainActivity, Navigation 3 shell, AppViewModel
 ├─ :feature:timer   :feature:plates   :feature:onerm   :feature:log   :feature:settings   :feature:paywall
 │     screens + @HiltViewModels; see only :core:domain, :core:ui, :core:designsystem, :core:common
 ├─ :core:datastore  SettingsRepository over Preferences DataStore
 ├─ :core:database   LogRepository over Room (+ schemas, migration tests), CSV LogExporter
 ├─ :core:billing    EntitlementRepository + PurchaseLauncher over Play Billing
 ├─ :core:ads        AdsConsent (UMP + AdMob) and the GatedBanner composable
 ├─ :core:timer      RestTimerController: alarm, foreground service, notifications, receivers
 ├─ :core:ui         Shared UI helpers: formatting, lift labels/chips, WeightStepper, ProFeature
 ├─ :core:designsystem  Theme, motion, components, fonts, icons
 ├─ :core:common     DI qualifiers, app scope/dispatchers/clock, Activity-bound contracts,
 │                   AppInitializer, notification channel ids
 ├─ :core:domain     Pure Kotlin: models, calculators, repository interfaces, use cases
 └─ :core:testing    Test fakes (domain test fixtures), MainDispatcherRule, FakeAdsConsent
build-logic/         Convention plugins (respiro.*)
```

## Rules

- **Dependencies point inwards.** `:core:domain` depends on nothing in the project. Data
  modules (`datastore`, `database`, `billing`, `ads`, `timer`) implement domain contracts
  and bind them with Hilt `@Binds` in their own `di/` module.
- **Features never depend on data modules or on each other.** `respiro.android.feature`
  fails the build if one does. A feature that needs something new gets a contract in
  `:core:domain` (or `:core:common` when it needs an `Activity`), implemented in a core module.
- **Only `:app` sees everything.** It is where the graph is assembled and where features are
  connected through navigation callbacks.

## Navigation

Navigation 3, owned by `:app` (`ui/navigation`). Routes are `@Serializable` `NavKey`s, so the
back stack survives process death. The stack is always one `TabRoute` at the bottom with
overlays (Settings, Pro, Bars, Warm-up scheme, Lifts) above it; `RespiroNavigator` holds the
rules: switching tabs replaces the bottom entry, overlays push, Back pops overlays and leaves
the app from a tab. Features never see routes: screens take callbacks, and the shell maps them
to navigator calls.

`NavDisplay` decorates entries with saved state and a per-entry `ViewModelStore`, so an
overlay's ViewModel is cleared when it closes. Tab entries leave the stack when you switch, so
tab UI state (scroll, typed inputs) is kept in a shell-level `SaveableStateHolder` instead.
Transitions live in `NavTransitions.kt`: tabs slide towards the picked tab (direction from
entry metadata), overlays rise in and sink out, the same for predictive Back.

## Layers inside a feature

- `XScreen(..., viewModel = hiltViewModel())` collects one `StateFlow<XUiState>` with
  `collectAsStateWithLifecycle()`; sub-composables take state and callbacks only.
- `XViewModel` combines repository flows with `stateInUi()` (WhileSubscribed 5 s) and exposes
  plain intent functions that write through `viewModelScope`.
- One-shot results (snackbars, the PR moment) are events on a `Channel`, collected once by the shell.
- Use cases exist only where there is logic to own (`LogSetsUseCase`); no pass-through use cases.

## Start-up

Modules contribute `AppInitializer`s with `@IntoSet` (billing connects to Play, the timer
creates notification channels and refreshes their names whenever an activity is created, so they
follow an in-app language change); `RespiroApplication` runs them all in `onCreate`.

## Resources

Each module's Kotlin package and resource namespace are the same:
`com.happy.codes.respiro.<core|feature>.<name>` (sub-packages such as `.di`, `.theme`,
`.repository` inside it), and `com.happy.codes.respiro` for the app shell. A file using another
module's resources imports that module's R with an alias:
`import com.happy.codes.respiro.core.designsystem.R as DesignR`.

Strings the system or the user's data keep are not tied to packages and must not follow a
rename: the database and DataStore names, notification channel ids, intent actions and the
FileProvider authority. Room's exported schemas live in a folder named after the database
class (`core/database/schemas/<package>.LogDatabase`), so that folder moves with the class.

Every Android module applies the translation lint rules (`MissingTranslation`,
`ExtraTranslation`, `MissingQuantity` as errors): each string must exist in English and Spanish
in the module that owns it.

## Tests

| Where | What |
|---|---|
| `:core:domain` `src/test` | Calculators and use cases (JUnit 4) |
| `:core:domain` `src/testFixtures` | In-memory fakes for every repository contract |
| `:feature:*`, `:app` `src/test` | ViewModels with fakes, `MainDispatcherRule`, Turbine |
| `:core:datastore` `src/test` | Settings encoding |
| `:core:database` `src/androidTest` | Room repository and migrations (in-memory DB) |

Library modules without `src/androidTest` build no test APK.

## Static analysis

Every module runs detekt (`respiro.detekt`, applied by the module conventions) with
`config/detekt/detekt.yml` on top of the defaults: Compose-friendly naming and size rules, and
`MagicNumber` off (weight tables and formula coefficients). Findings that predate detekt are in
each module's `detekt-baseline.xml`; new code must pass. Fixing an old finding? Regenerate that
module's baseline with `./gradlew :<module>:detektBaseline`.

```bash
./gradlew test lint detekt assembleDebug
./gradlew connectedDebugAndroidTest
```

# Android Development Agents - Rules & Skill Set

This document defines the rules and standards for AI Agents and developers working on the **BasePhamThang** project.

## 1. Core Architecture & Tech Stack
- **Architecture**: Strict MVVM (Model-View-ViewModel) + Clean Architecture.
- **Language**: Kotlin 100%. Follow idiomatic Kotlin (immutability, data classes, extension functions).
- **Dependency Injection**: Hilt (`@HiltViewModel`, `@Inject`, `@Module`, `@InstallIn`).
- **Asynchronous / Stream**: Kotlin Coroutines & StateFlow/SharedFlow. **DO NOT** use LiveData, RxJava, or Callbacks.
- **UI Framework**:  XML with ViewBinding if explicitly requested.

---

## 2. Package Structure & Dependency Boundaries

```text
com.phamthang.base
├── App.kt
├── core/               # Shared by every screen
│   ├── ads/            # AdsHelper, NativeType
│   ├── base/           # BaseActivity, BaseFragment, BaseDialogFragment, BaseAdapter, ...
│   ├── di/             # Hilt modules (RepositoryModule binds the implementations in data/)
│   ├── extension/      # Kotlin/Android extensions (clickWithBounce, collectLifecycleFlow, ...)
│   ├── network/        # NetworkReceiver
│   ├── preferences/    # SharePrefApp
│   ├── ui/
│   │   ├── component/  # Reusable custom views (GradientStrokeTextView, LoadingView, ...)
│   │   ├── dialog/     # Shared dialogs and bottom sheets
│   │   └── rate/       # In-app rating
│   └── util/           # Constants (AdsKey, RemoteKeys), SystemUtil, AboutApp
├── domain/             # Pure Kotlin: game rules, models, repository interfaces
│   ├── game/           # GameEngine, GameStatus, GameEvent, GameRepository
│   │   ├── belt/       # Conveyor belt and passengers: Belt, RingPair, Walker
│   │   ├── bus/        # Bus, BusSpec, BusSize, BusColor
│   │   ├── intro/      # Intro (things introduced once, on first sight) and what shows each of them on the board
│   │   ├── geometry/   # Layout (board dimensions), Vec, Box, Path
│   │   ├── level/      # Level, Fence
│   │   └── skill/      # Skill, SkillError, RefreshPlan, TowTruck
│   ├── profile/        # Avatar, Badge, ProfileName (naming rule), PlayerProfile, ProfileRepository
│   └── skin/           # BusSkin and MapSkin, each with its Collection and Repository
├── data/               # Repository implementations and data sources
│   ├── game/           # GameRepositoryImpl, LevelJson (reads assets/game/levels.json)
│   ├── profile/        # ProfileRepositoryImpl
│   ├── skin/           # SkinRepositoryImpl, MapSkinRepositoryImpl
│   └── wallpaper/      # Left over from the base template: model/, local/ (Room), remote/ (Retrofit)
├── engine/             # The 3D board drawn with libGDX, and its sounds
│   ├── scene/          # GameScene and what it draws on top: Backdrop, SceneLabels, DockBadges, Effects, GuideTarget, IntroGuide, TowChoice
│   ├── control/        # Callbacks between the board and the screens: SlotController, SkillController
│   ├── model/          # 3D models: Models (board), GroundModel (roads and belt), IceModel, PavingModel (road patterns), MapTheme (map skins), PropModels and PropSpot (map decorations), ClassicModels, SkinModels (buses)
│   │   └── design/     # Skins drawn in Figma: DesignSkin, shared meshes; one file per body style in skins/
│   ├── render/         # ToonShader, MeshBuilder, RoofArt
│   └── sound/          # GameSound, GameSoundPlayer
└── presentation/       # Activities, Fragments, Dialogs, Adapters, UiStates, ViewModels
    ├── default_ui/     # splash, language, tutorial, no_internet, setting, welcome, welcome_back
    ├── home/           # HomeActivity
    ├── game/           # GameActivity, GameFragment, GameViewModel, GameUiState
    │   ├── dialog/     # Win, Failed, Quit, Settings, SkillHelp, MoreSlot
    │   ├── level/      # Level list: LevelsDialog, LevelAdapter, LevelItem
    │   └── view/       # Views on top of the board: GameGuideView, GameIntroView, TowSelectView
    ├── profile/        # EditProfileActivity, EditProfileViewModel (name, avatar, badge)
    └── skin/           # BusSkinsActivity (Buses and Maps tabs), SkinViewModel, MapSkinViewModel
```

- `domain/` is pure Kotlin: **no** `android.*`, `androidx.*`, `dagger.*`, or any other layer.
- `data/` -> `domain/`, `core/`. **NEVER** `engine/` or `presentation/`.
- `engine/` -> `domain/` only (plus the Android and libGDX SDKs and `R`).
- `presentation/` -> `domain/`, `engine/`, `core/`. **NEVER** `data/`: use the interfaces in `domain/`.
- Unit tests mirror the package of the class they test. The level generator and test bot live in `levelgen/` under `src/test`.
- One feature per package. When a package grows past about ten files, split it by role instead of adding more.

---

## 3. ViewModel & State Management Guidelines
- Every ViewModel MUST use `@HiltViewModel` and inject dependencies via constructor `@Inject`.
- State management strictly follows **Unidirectional Data Flow (UDF)**:
  - Expose UI State as a single `StateFlow<UiState>` (using `.asStateFlow()`).
  - Keep mutable state private (`private val _uiState = MutableStateFlow(...)`).
  - Represent UI states using `sealed interface` or `sealed class` (e.g., `Idle`, `Loading`, `Success`, `Error`).
- Handle Coroutines using `viewModelScope.launch` and appropriate Dispatchers (`Dispatchers.IO` for background, `Dispatchers.Main` for UI).

---

## 4. Data & Repository Layer Rules
- Repositories must be defined as `interface` with concrete implementations (e.g., `FeatureRepository` and `FeatureRepositoryImpl`).
- Bind implementations using `@Binds` in a Hilt `@Module` installed in `SingletonComponent` (or `ViewModelComponent`).
- Always wrap API or Database operations in Kotlin `Result<T>` or a custom `NetworkResult<T>` to safely catch and handle Exceptions.
- Never expose raw DTOs / Network Entities directly to the UI layer; always map them to Domain Models first.

---

## 5. Coding Standards & Best Practices
- **Null Safety**: Strictly avoid non-null assertions (`!!`). Use safe calls (`?.`), Elvis operator (`?:`), or `let`.
- **String Resources**: Do not hardcode strings in UI / Compose components. Always use `stringResource(id)` or Context string resources.
- **Unit Testing**:
  - Write testable code without static calls or direct object instantiations inside ViewModels.
  - When generating Unit Tests, use `MockK` for mocking and `Turbine` for testing `Flow` / `StateFlow`.
- **Code Style**: Keep functions concise and single-responsibility. Follow official Kotlin Coding Conventions.


---

## 6. Specialized Agent Skill Files
- **Ads Integration (`AGENT_ADS.md`)**: Whenever the task involves integrating ads, reading an Ads Google Sheet, updating `AdsKey` / `RemoteKeys`, or using `AdsHelper`, you MUST read and follow `AGENT_ADS.md`.
- **Figma to Android XML UI (`AGENT_FIGMA_UI.md`)**: Whenever the task involves building or updating Android XML layouts, drawables, colors, or assets from a Figma URL/design, you MUST read and follow `AGENT_FIGMA_UI.md`.

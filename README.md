# NexChess

A native Android chess analysis application, built with Kotlin and Jetpack Compose.

[![Android build](https://github.com/kaeldev55/NexChess/actions/workflows/android-build.yml/badge.svg)](https://github.com/kaeldev55/NexChess/actions/workflows/android-build.yml)

**Current stage: Phase 0 (foundation).** There is no chess engine in the app yet, so it
shows no evaluations, best moves or mate detection.

## What works now

- Interactive board with full legal move validation, including castling, en passant,
  promotion, check, checkmate, stalemate and the draw rules
- Move list in algebraic notation, undo, reset and board flip
- FEN import (validated) and copy
- Dark, light and system themes; board display settings are saved
- Animated piece movement
- Portrait and landscape layouts, with a side navigation rail in landscape
- Home, Chessboard, Analysis, History and Settings screens

## Not implemented yet

Stockfish analysis, best and safe moves, move arrows, Multi-PV, mate search, threat
detection, saved history, screenshot import and the floating window. The current game
is held in memory and is lost when Android ends the app process.

## Get the APK

Open the [Actions tab](https://github.com/kaeldev55/NexChess/actions/workflows/android-build.yml),
select a successful run and download `nexchess-debug-apk` under **Artifacts** (sign-in
required). Unzip it and install the APK on Android 10 (API 29) or newer. Each CI run signs
with its own debug key, so uninstall an older build before installing a newer one.

Each run also uploads `ui-screenshots`: the main screens rendered on the JVM with
Robolectric at several sizes. They help review layout but do not replace a device test.

## Build locally

Requires JDK 17+ and the Android SDK with platform 36.

```bash
./gradlew :app:assembleDebug                      # app/build/outputs/apk/debug/
./gradlew :domain:test :app:testDebugUnitTest     # unit and smoke tests
./gradlew :app:lintDebug
```

## Architecture

Clean Architecture with MVVM. Dependencies point inwards: `app` depends on `domain`,
and `domain` is plain Kotlin that cannot import Android.

```
domain/                       Pure Kotlin (JVM)
  chess/                      Position, FEN, legal moves, SAN, game status
  position/                   The game currently on the board
  engine/                     ChessEngine contract and analysis models
  history/                    HistoryRepository contract
  overlay/                    FloatingWindowController contract
  settings/                   User settings contract
app/                          Android application
  data/                       Repository and controller implementations
  di/                         AppContainer (manual dependency injection)
  ui/<feature>/               Screen and ViewModel per feature
  ui/components/              Board, pieces, shared layout
  ui/theme/                   Colours, typography, shapes
  ui/navigation/              Bottom bar and navigation graph
```

State flows one way: repositories expose `Flow`, ViewModels expose `StateFlow`, and
Compose screens send events back.

## Extension points

**Stockfish.** Implement `ChessEngine` in a new module (for example `:engine:stockfish`)
holding the C++ sources, CMake setup and JNI bridge, then change the binding in
`AppContainer`. `AnalysisViewModel` and the Analysis screen still need the search action
and result rendering.

**History.** Implement `HistoryRepository` with Room and add save operations to the contract.

**Floating window.** Implement `FloatingWindowController` with a service that owns the
overlay window and its permission. Phase 0 declares no permissions.

## Fair play

NexChess is for study, post-game review and other permitted analysis. Using engine help
during a live game against another person is cheating and breaks the rules of chess
platforms. Features such as the floating window must be designed around this.

## Licensing notes

- Stockfish is licensed under GPL-3.0. Distributing an app that includes it requires
  releasing the app's source under compatible terms. Decide this before integrating it.
- No licence has been chosen for this repository yet.
- Bundled fonts Manrope and JetBrains Mono use the SIL Open Font License; the texts are
  in `app/src/main/assets/licenses/`.

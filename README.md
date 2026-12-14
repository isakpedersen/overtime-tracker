# Overtid

An offline Android app for tracking overtime. Log extra hours and see what's left to take as time off or pay. Built for my aunt, so the interface is in Norwegian.

<p align="center">
  <img src="docs/screenshots/timer.png" width="32%" alt="Running overtime timer">
  <img src="docs/screenshots/log.png" width="32%" alt="Monthly overtime log">
  <img src="docs/screenshots/bank.png" width="32%" alt="Hour balance and withdrawals">
</p>

## Features

- **Timer:** Start and stop with an ongoing notification. Only the start time is saved, so it survives app restarts.
- **Manual entries:** Add and edit sessions directly, with overlap warnings.
- **Monthly log:** View sessions and totals month by month.
- **Hour bank:** Withdraw hours as time off (*avspasering*) or pay (*utbetaling*).
- **CSV backup:** Semicolon-delimited for Norwegian Excel. Re-importing ignores duplicates, and malformed files fail without partial changes.
- **Offline only:** No account, no server, and no internet permission.

## Build

Requires the Android SDK and an Android 14+ device or emulator.

```sh
./gradlew installDebug  # build and install on a connected device
./gradlew test          # run unit tests
```

Built with Kotlin, Jetpack Compose, Material 3, and Room. Visual design notes are in [DESIGN.md](DESIGN.md) (in Norwegian).

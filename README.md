# FooTube

A personal, ad-free Android player for videos, music and podcasts from a public video platform.
Private learning and portfolio project. See [SPEC.md](SPEC.md) for the plan.

> **Disclaimer.** For educational use only. This project is not affiliated with, endorsed by,
> or connected to any video platform. It is not distributed: no APK, no store listing,
> no download link. "FooTube" is a placeholder name.

## Build

Requirements: Android Studio (bundles the JDK), Android SDK with API 37.

```powershell
.\gradlew assembleDebug        # build the debug APK
.\gradlew testDebugUnitTest    # JVM unit tests, including Compose UI tests on Robolectric
.\gradlew installDebug         # install on a connected device or emulator
```

## License

GPL-3.0, see [LICENSE](LICENSE). Required because NewPipe Extractor is GPL-licensed.

## Credits

- [Flow](https://github.com/Flow-Tube/Flow), Copyright © 2025-2026 A-EDev, GPL-3.0. The recovery from
  refused stream links (`StreamLinkSwapper`, `RefusedStreamDataSource`) is adapted from its code.

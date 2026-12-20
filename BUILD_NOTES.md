# Build notes / environment limitation

This workspace did not contain the Android toolchain (no `java`, `javac`, `gradle`, Android SDK, or `adb`). Because of that, the app was **not compiled** or run here.

What was done instead:
- Implemented the full native Android app source (Kotlin + Jetpack Compose, Room, DataStore, OkHttp SSE, SAF, encrypted secrets).
- Added Gradle build files and a wrapper properties/script stub.

To produce a runnable APK:
1. Install Android Studio + JDK 17 + Android SDK 34.
2. From the project root run:
   - `gradle wrapper` (generates `gradle/wrapper/gradle-wrapper.jar`)
   - `./gradlew assembleDebug`
3. The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

Quick smoke test checklist on device:
- Open app (landscape dashboard renders, animated core visible).
- Settings: add provider + base URL + model + API key; confirm key shows as masked/set.
- Dashboard chat: send message and see streaming response (or a clear error if key/network missing).
- Tasks: add / start / complete / delete.
- Files: pick a SAF folder, create/open/edit a file, confirm save dialog shows diff summary, save and reopen.
- Research: run a query, view results, "Summarize with AI".
- Terminal: propose `ls -la`, review risk, confirm run, see output; verify destructive command is blocked under Safe Mode.

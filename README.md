# Smart calendar

scaning of email text massage whatsapp massage every application and create reminders events every thing

## Build & Test (Isolated CI / Local Gradle)
- Toolchain: Gradle 8.14.9 · AGP 8.13.2 · JDK 17 · Kotlin 2.1.21 · SDK 35
- Run unit tests: `gradle :app:testDebugUnitTest`
- Run Android lint: `gradle :app:lintDebug`
- Build debug APK: `gradle :app:assembleDebug`
- Build unsigned release APK: `gradle :app:assembleRelease`
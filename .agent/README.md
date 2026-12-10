# .agent

Knowledge base for AI agents working on `locked-in-dungeon` (Android app-and-URL blocker with NFC lock/unlock, usage tracking, and social accountability).

## Index

- [codebase-structure.md](codebase-structure.md) — Read when navigating packages, modifying blocking/NFC/auth/FCM/WorkManager flows, touching DI/Room/DataStore, or debugging build/OpenAPI codegen.
- [naming-conventions.md](naming-conventions.md) — Read before creating or renaming files, ViewModels, state classes, composables, repositories, DAOs, or variables; includes existing typos and casing inconsistencies you must watch out for.

## Quick Project Facts

- **Package / Namespace**: `com.example.lockedindungeon`
- **Platform & SDK**: Android, Kotlin `2.3.10`, AGP `9.2.1`, Java 17, `minSdk = 35`, `compileSdk = 37`, `targetSdk = 37`
- **Stack**: Jetpack Compose (Material 3) + Type-safe Navigation Compose + Hilt (KSP) + Room (v5, destructive migration) + DataStore Preferences + WorkManager (`HiltWorkerFactory`) + Retrofit/OkHttp (OpenAPI-generated) + Firebase (FCM via Installation ID, Analytics, Crashlytics) + DotLottie
- **OpenAPI Codegen**: `app/build.gradle.kts` runs `openApiGenerate` against `${api.baseUrl}/v3/api-docs` (from `local.properties`) with `outputs.upToDateWhen { false }`, generating `com.example.lockedindungeon.api.*` and `com.example.lockedindungeon.dto.*` under `app/build/generated/openapi/src/main/kotlin`.

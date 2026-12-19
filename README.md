# Remnant Box (Android)

Kotlin + Jetpack Compose. Package / application ID: `com.remnantbox.app`. Min SDK 24, target SDK 35.
Current version: **0.2.0** (Stage 2: offline data foundation).

## Open and run
1. Android Studio: **File > Open** and choose the folder that contains `settings.gradle.kts`.
2. Let Gradle sync, then run `app` on an emulator or phone.

Flow: landing -> Log in / Create account (or Skip) -> Home with the five-section floating bottom bar.

## Structure
```
app/src/main/java/com/remnantbox/app/
  MainActivity.kt, RemnantBoxApp.kt, RemnantBoxApplication.kt
  core/
    database/   Room: CourseEntity, StudySessionEntity, DAOs, Converters, RemnantDatabase
    di/         AppContainer (builds the database and repositories), AppViewModelFactory
    update/     In-app "update available" check (GitHub Releases) and banner
    util/       TimeWindows (today / this week), formatting
    ui/         theme + reusable components
    navigation/ Routes, MainDestination, RbBottomBar, MainShell
  data/
    model/      Course, StudySession, SaveResult, validation limits
    repository/ CourseRepository, StudySessionRepository (+ Offline implementations)
  feature/
    onboarding/ authentication/ home/ mybox/ planner/ ai/ profile/
app/src/test/          JVM tests (version compare, time windows, update repo check)
app/src/androidTest/   Database tests that need a phone or emulator
docs/                  UPDATING.md, offline-file-storage-plan.md
```

## Data flow
Screen -> ViewModel (StateFlow) -> Repository (interface) -> DAO -> Room database on the phone.
Nothing in the UI talks to Room directly, so a server can be added later without touching screens.

## Photos and logo
Landing photos are in `app/src/main/res/drawable-nodpi/` (`landing_campus.jpg`, `landing_graduate.jpg`,
`landing_together.jpg`). Replace them with 1080 x 1920 or larger images using the same names.

## Updates
See `docs/UPDATING.md`. Set `updateGithubRepo` in `app/build.gradle.kts` once to turn the update notice on.

## Notes
- Login and sign-up validate the form only; real authentication comes with the backend stage.
- The app is locked to portrait for now.
- Commit the generated `app/schemas/` folder: it is needed for database migrations.

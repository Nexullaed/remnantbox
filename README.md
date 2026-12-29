# Remnant Box (Android)

Kotlin + Jetpack Compose. Package / application ID: `com.remnantbox.app`. Min SDK 24, target SDK 35.
Current version: **0.3.0** (Stage 3: accounts and guest mode).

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
    session/    SessionManager (encrypted tokens), JWT reader, AccountGate and the guest prompt
    update/     In-app "update available" check (GitHub Releases) and banner
    util/       TimeWindows (today / this week), formatting
    ui/         theme + reusable components
    navigation/ Routes, MainDestination, RbBottomBar, MainShell
  data/
    model/      Course, StudySession, SaveResult, validation limits
    remote/     AuthApiClient (HTTP + JSON), AuthContract (field names), error mapping
    repository/ CourseRepository, StudySessionRepository (+ Offline), AuthRepository
  feature/
    onboarding/ authentication/ home/ mybox/ planner/ ai/ profile/
app/src/test/          JVM tests (version compare, time windows, update repo check)
app/src/androidTest/   Database tests that need a phone or emulator
docs/                  UPDATING.md, auth-api-contract.md, offline-file-storage-plan.md
```

## Data flow
Screen -> ViewModel (StateFlow) -> Repository (interface) -> DAO -> Room database on the phone.
Nothing in the UI talks to Room directly, so a server can be added later without touching screens.

## Photos and logo
Landing photos are in `app/src/main/res/drawable-nodpi/` (`landing_campus.jpg`, `landing_graduate.jpg`,
`landing_together.jpg`). Replace them with 1080 x 1920 or larger images using the same names.

## Settings
Your own settings live in `remnantbox.properties` (project root): the GitHub repo for update notices and the
server address for debug and release builds. Update packages never overwrite this file.
For testing on a phone also put your computer's IP in `app/src/debug/res/xml/network_security_config.xml`.

## Accounts and guests
Anyone can open the app and look around as a guest. Adding or changing anything (courses, sessions) needs an
account: the app shows a "create an account" prompt instead. Each account has its own database file on the phone.
See `docs/auth-api-contract.md` for the server calls the app makes.

## Updates
See `docs/UPDATING.md`.

## Notes
- The app is locked to portrait for now.
- Commit the generated `app/schemas/` folder: it is needed for database migrations.

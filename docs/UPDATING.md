# Shipping an update (0.2.0 onwards)

Every change from here on is an update to the installed app. The app tells students when one exists.

## How students are notified
On Home, the app asks GitHub for the latest published **Release** of your repository (HTTPS only,
`api.github.com`). If the release tag is newer than the installed version, an "Update available" card
appears. **Update now** opens the release page in the browser, where the student downloads the APK and
installs it over the existing app. **Later** hides the card until the next start.
Offline, or if GitHub cannot be reached, nothing is shown and the app works as normal.

One-time setup: in `app/build.gradle.kts` set `val updateGithubRepo = "owner/repository"`.

## Release checklist
1. In `app/build.gradle.kts` raise `versionCode` (always +1) and `versionName` (for example `0.2.1`).
2. If you changed a Room entity: raise `version` in `RemnantDatabase`, add a `Migration`, commit the new
   JSON in `app/schemas/`. Never use `fallbackToDestructiveMigration()`: it erases student data.
3. Build a **signed release APK** with your release key (Android Studio: Build > Generate Signed App Bundle / APK > APK).
4. On GitHub: Releases > Draft a new release. Tag it `v` + versionName (for example `v0.2.1`), write one line of notes,
   attach the APK, and press **Publish** (not draft, not pre-release).
5. Students with the app open will see the card the next time Home starts.

## Rules that keep updates installable
- The APK must be signed with the **same key** as the installed app, or Android refuses it
  ("App not installed"). Create one release keystore, back it up in two places, never commit it.
  If your first install was a debug build, installing a release-signed build once needs an uninstall first,
  which erases local data: do this before real students use the app.
- `versionCode` must go up every time.
- The tag must be a plain number like `v0.2.1`; the app ignores anything else.

## Where later features plug in
- Sync (backend stage): add a repository implementation next to the `Offline...` ones; screens and ViewModels do not change.
- System notification when an update exists while the app is closed: add WorkManager in the reminders stage and reuse `GitHubUpdateChecker`.

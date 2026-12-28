# Chromosort 0.1.0 (offline single player)

## Get the APK without a computer
1. Create a repository on github.com and upload the *contents* of this folder, including `.github`.
2. Open the Actions tab, pick "Build APK" and wait for it to finish.
3. Download `Chromosort-fast-apk`, unzip it and install the APK (allow installs from your browser or file manager).

## Firebase config
Put `google-services.json` in the project root, next to `settings.gradle.kts`. It must be for the
Android package `app.waterrush.gamev1`. The build stops if it is missing. For GitHub Actions,
commit it to the repository root.

## Multiplayer setup (Firebase console)
1. Authentication > Sign-in method: enable **Anonymous**.
2. Firestore Database: create it, then paste `firestore.rules` into the Rules tab and publish.

## Or build locally
Android Studio, or with JDK 17 and Android SDK 35: `./gradlew testDebugUnitTest assembleDebug`.
Release: `./gradlew assembleRelease`, then sign with your own key using `apksigner`. Never commit the key.

## Status
- Verified: 21 engine unit tests, including a solution replay for all 3,000 levels.
- Not verified: the Android layer has not been compiled or run on a device. There are no UI,
  instrumentation or performance tests.

## In this version
Splash, lobby, 3,000 levels (classic, one-spare-tube, move limit, deep tubes up to 12 layers), daily challenge, stars, coins,
daily login reward, hint, undo, restart, extra tube, tap and drag pouring, saved games, settings.

## Not built yet
- Quick Race, Elimination, leaderboards, profiles. Private rooms are built; results are reported by each device.
- Missions, achievements, cosmetics, ads, ambience, languages, notifications, account management.
- Hilt and Room (progress is in DataStore for now).

Coins and stars are stored on the device and can be edited by a determined user; move them
server-side along with multiplayer.

Mascot and logo images are cut from the supplied reference art. Check you have the rights to
ship them, and consider having clean, high-resolution versions made.

## Start.io release-ad integration
- Start.io uses a single code-based initialization path in `MainActivity` with app ID `211174818`.
- Test mode is configured before initialization (`true` in `fast`, `false` in `release`).
- `INTERNET` and `ACCESS_NETWORK_STATE` are declared explicitly.
- The manifest auto-init provider is removed to prevent double initialization.
- Release R8 rules retain Start.io SDK classes. Check Logcat tag `ChromoAds` for SDK initialization, load, and display failures.
- A successful SDK integration cannot guarantee a live ad on every request; live inventory, account/app approval, and regional demand remain controlled by Start.io.

# Scenery of Japan, the Android app

Pick a month and see what is in season in Japan, with the photos of [@lim.karhong](https://www.instagram.com/lim.karhong/). A companion to the [website](https://karhonglim.github.io/scenery-of-japan/).

- **Seasons:** what is usually in season each month, and the photos taken in it.
- **Map:** every photographed place, by season.
- **Trip list:** saved places, kept on the phone, soonest season first.
- **Reminders:** a notification 1 week, 2 weeks or 1 month before a season usually starts at a saved place.

Everything works offline. The app has no internet permission, no account, no ads and no tracking.

## Build

Needs JDK 17 or newer and the Android SDK (platform 37.1).

    ./gradlew :app:assembleDebug            # app/build/outputs/apk/debug
    ./gradlew :app:testDebugUnitTest        # logic, data and every screen
    ./gradlew :app:recordRoborazziDebug     # the same, and saves pictures to app/screens

Release builds and publishing: [docs/RELEASE.md](docs/RELEASE.md). Progress and decisions: [PROGRESS.md](PROGRESS.md).

## New photos from the site

    python3 tools/import_site.py ../scenery-of-japan

This rewrites `app/src/main/assets`. Raise `versionCode` in `app/build.gradle.kts` before publishing the update.

## Code

`app/src/main/java/io/github/karhonglim/japanseasons`: `Data.kt` reads the bundle, `Seasons.kt` holds the date rules, `Store.kt` the trip list, `Reminders.kt` the daily check, and `AppUi.kt` the navigation. Each screen is in `Screens.kt`, `MapScreen.kt`, `TripScreen.kt` or `PhotoScreen.kt`.

## Rights

The photos are © Lim Kar Hong, all rights reserved. Fonts: Shippori Mincho B1 and M PLUS 2, SIL Open Font License (`docs/OFL-*.txt`). Map outline: Natural Earth, public domain.

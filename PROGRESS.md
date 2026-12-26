# Progress

| Item | Status |
|---|---|
| Offline bundle from the site (photos, places, seasons) | Done |
| Pick a month, season pages, place pages, full-screen photos | Done |
| Photo map with season filter | Done |
| Trip list and season reminders | Done |
| Automatic tests of the logic, the data and every screen | Done |
| Store listing, screenshots, privacy policy, form answers | Done |
| Signed release file | Done, version 1.0.0 (1) |
| Try it on a real phone | **Owner** |
| Play Console account, 12 testers for 14 days, review | **Owner** |

# Decisions

- **Everything is in the app.** No internet permission, so it works on a mountain and there is no data to declare. New photos arrive with an app update.
- **Android 8.0 and newer** (minSdk 26).
- **Package name** `io.github.karhonglim.japanseasons`. It can't change after the first upload to Google Play.
- **Dates are typical weeks, not forecasts,** as on the site, and the app says so.
- **Reminders** are checked once a day at about 9:00. Each season is announced once a year. Android may delay the check to save battery.
- **Look:** the site's papers, inks and lettering. The app takes the colours of the season being looked at.
- **Photos** are at most 1200 x 1440. The repository is public, so the photos in it are too, as they already are on the site.
- **Exact photo positions** are rounded to about 100 m.

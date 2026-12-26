# Releasing

## The signing key

The upload key is **not** in this repository and must never be: the repository is public. Gradle reads it from a file named by the environment variable `JAPAN_SEASONS_KEYSTORE_PROPERTIES`, or from `keystore.properties` in the project folder, which git ignores:

    storeFile=/full/path/upload.jks
    storePassword=…
    keyAlias=upload
    keyPassword=…

Keep the key and its password in a password manager, and one more copy somewhere offline. With Play App Signing (the default for new apps) Google holds the key that signs what people install. If the upload key is lost or leaks, the account owner can ask for a reset in Play Console.

    ./gradlew :app:bundleRelease     # app/build/outputs/bundle/release/app-release.aab

## Before each release

1. Raise `versionCode` (always) and `versionName` in `app/build.gradle.kts`.
2. Run `./gradlew :app:recordRoborazziDebug` and look at the pictures in `app/screens`.
3. Install the build on a real phone and try saving a place, a reminder and the map.

## First time on Google Play (only the account owner can do this)

1. Open a Play Console account: a one-time US$25 fee and an identity check.
2. Create the app. The package name `io.github.karhonglim.japanseasons` can never change once it is uploaded.
3. Upload the `.aab` to internal testing and install it on your own phone.
4. Fill in the listing and forms from [store/LISTING.md](../store/LISTING.md).
5. Run a closed test. New personal accounts have needed at least 12 testers opted in for 14 days in a row. Check the current rule in Play Console.
6. Apply for production access and send the app for review.

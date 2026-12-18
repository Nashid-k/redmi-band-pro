# Release signing

Release signing credentials are no longer stored in `app/build.gradle.kts`. Set these environment variables before building a signed release:

- `BAND_RELEASE_STORE_FILE`
- `BAND_RELEASE_STORE_PASSWORD`
- `BAND_RELEASE_KEY_ALIAS`
- `BAND_RELEASE_KEY_PASSWORD`

The same values can be supplied as Gradle project properties with the same names. Without all four values, Gradle produces an unsigned release APK. Keep the existing keystore and alias backed up securely: an update to an already installed app must use the same signing key.

On Windows PowerShell, set the variables for the current terminal session, then run `./gradlew.bat :app:assembleRelease`. Clear the variables after the build if the terminal will remain open.

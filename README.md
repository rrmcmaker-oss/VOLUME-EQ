# Volume Boost (Android 12-16)
1. Open this folder in Android Studio and let it sync.
2. Connect your phone with USB debugging on, then press Run.
3. Tap Start boost, set a level for an app, then fully close and reopen that app and play.

Only apps that announce their audio session can be boosted.
Java only, so it runs on arm64-v8a (ARMv8-A) and armeabi-v7a (ARMv7-A).

## Build the APK on GitHub (no Android Studio)
1. Put these files at the top level of a new GitHub repository (not inside another folder).
2. Push to `main`. The workflow in `.github/workflows/build.yml` starts by itself.
3. Open the Actions tab > Build APK > the latest run > Artifacts, download VolumeBoost-debug-apk, unzip it and install the APK.

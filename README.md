<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/38965edd-83df-4975-a48c-616f6e6e2c9c

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.
8. Or build from the command line: `.\gradlew.bat assembleDebug` — the APK is produced at `app/build/outputs/apk/debug/app-debug.apk`

## Privacy Policy

FrameShift is local-only: it holds no `INTERNET` permission, makes no network
requests, and contains no ads, analytics, or trackers. All processing happens
on-device.

Privacy Policy: [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) ·
https://priyanshu00007.github.io/Frameshift/privacy-policy.html
(HTML version in [`docs/privacy-policy.html`](docs/privacy-policy.html), published via
GitHub Pages from the `/docs` folder on the `main` branch).

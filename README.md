# Cartoon Audio Studio

Android application project for a 2D Professional Cartoon workflow.

## Selected workflow
- Animation style: 2D Professional Cartoon
- Character generation: Both (AI automatic generation + user-uploaded character reference)
- Voiceover input: MP3/WAV
- Target output formats: 9:16, 16:9, and 1:1

## Android MVP currently included
- Voiceover file selection, duration detection, and playback preview
- 2D animation style selection
- AI + uploaded-reference character mode selection
- Character reference image picker
- Video aspect ratio and story/scene notes
- Local project settings save

## Not implemented yet
Speech-to-text, automatic scene planning, AI character generation, animation rendering, lip sync, cloud rendering, and MP4 export require backend/API integration. This MVP does not claim those features are active. API keys must never be embedded in the Android APK.

## Build
Open the CartoonAudioStudioAndroid folder in Android Studio, install Android SDK 35, sync Gradle, then select Build > Build Bundle(s) / APK(s) > Build APK(s).

GitHub Actions workflow: .github/workflows/build-android-apk.yml.

Package: com.srx.cartoonstudio
Minimum Android: 6.0 (API 23)
Compile/Target SDK: 35

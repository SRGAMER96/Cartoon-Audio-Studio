# Cartoon Audio Studio

Android application project for a 2D Professional Cartoon workflow.

## Selected workflow
- Animation style: 2D Professional Cartoon
- Character generation: Both (AI automatic generation + user-uploaded character reference)
- Voiceover input: MP3/WAV
- Target output formats: 9:16, 16:9, and 1:1

## Development status
This repository is being prepared for the Android MVP. The initial app shell supports voiceover selection/preview, project settings, character reference selection, and local project configuration.

AI script generation, automatic scene planning, AI character generation, 2D animation rendering, lip sync, and MP4 export are backend-dependent features and are not yet implemented. No API keys are stored in the Android app.

## Build
The Android project will be located in `CartoonAudioStudioAndroid/`. A GitHub Actions workflow will build a debug APK and upload it as an artifact once the source files and workflow are committed.

## Security
Store all AI provider credentials on a backend server. Never embed API keys in the APK.

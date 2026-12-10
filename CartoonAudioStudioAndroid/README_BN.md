# Cartoon Audio Studio — Android 2D Workflow MVP

এই Native Android (Kotlin) project-এ 2D Professional Cartoon workflow-এর project setup যুক্ত করা হয়েছে।

## এই build-এ যা আছে
- MP3/WAV voiceover picker, duration detection এবং audio preview/pause
- 2D Professional Cartoon, 2D Cinematic Cartoon, 2D Storybook এবং 2D Bold Outline style
- Character generation mode: Both (AI + uploaded reference), AI Automatic Only, Uploaded Character Only
- Character reference image picker
- 9:16, 16:9 এবং 1:1 video format selection
- Story/scene instruction field
- Voiceover URI, character image URI এবং project settings device-এ save

## গুরুত্বপূর্ণ সীমাবদ্ধতা
এই build project configuration save করে; এটি এখনো AI animation render করে না। Speech-to-text, automatic scene detection, AI character generation, character consistency, frame animation, lip sync, cloud rendering এবং MP4 export-এর জন্য backend/API integration পরবর্তী ধাপ। কোনো fake render progress দেখানো হয় না।

## Android Studio দিয়ে APK build
1. ZIP extract করুন।
2. Android Studio → Open → `CartoonAudioStudioAndroid` folder নির্বাচন করুন।
3. Android SDK 35 install করে Gradle sync করুন।
4. Build → Build Bundle(s) / APK(s) → Build APK(s)।
5. APK: `app/build/outputs/apk/debug/app-debug.apk`।

## GitHub Actions দিয়ে build
1. Repository-এর Actions tab খুলুন।
2. **Build Android APK** workflow চালান।
3. সফল হলে `CartoonAudioStudio-debug-apk` artifact download করুন।

Package: `com.srx.cartoonstudio`  
Minimum Android: 6.0 (API 23)  
Compile/Target SDK: 35

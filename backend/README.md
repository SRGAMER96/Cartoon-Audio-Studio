# Cartoon Audio Studio API

FastAPI backend foundation for the Android application.

## Endpoints
- `GET /health` — health check
- `GET /api/v1/status` — backend and AI configuration status
- `POST /api/v1/scenes/plan` — reserved for AI scene planning (not implemented)
- `POST /api/v1/characters/generate` — reserved for AI character generation (not implemented)

## Environment
- `GEMINI_API_KEY` — optional; store it only in Render Environment settings, never in the Android APK.

This service currently provides health/status endpoints only. AI generation, speech recognition, lip sync and video rendering are not implemented yet.

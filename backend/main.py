import os
import json
import httpx
from fastapi import FastAPI, HTTPException, UploadFile, File, Form
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(
    title="Cartoon Audio Studio API",
    version="0.3.0",
    description="AI planning backend for Cartoon Audio Studio."
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["Authorization", "Content-Type"],
)


class ScenePlanRequest(BaseModel):
    story: str = Field(min_length=3, max_length=12000)
    voiceover_transcript: str = Field(default="", max_length=20000)
    target_duration_seconds: int = Field(default=60, ge=5, le=1800)
    aspect_ratio: str = Field(default="9:16")
    animation_style: str = Field(default="2D Professional Cartoon", max_length=100)
    character_description: str = Field(default="", max_length=2000)
    animation_type: str = Field(default="2D", max_length=40)
    texture_quality: str = Field(default="Detailed", max_length=40)
    render_quality: str = Field(default="Full HD", max_length=40)
    lighting_style: str = Field(default="Cinematic", max_length=60)
    camera_motion: str = Field(default="Professional Dynamic", max_length=60)
    frame_rate: int = Field(default=30, ge=12, le=60)
    project_id: str = Field(default="", max_length=100)
    user_id: str = Field(default="", max_length=100)


def ai_config():
    provider = os.getenv("AI_PROVIDER", "meta").strip().lower()
    if provider == "meta":
        key = os.getenv("META_MODEL_API_KEY", "").strip()
        base = os.getenv("META_MODEL_API_BASE_URL", "https://api.meta.ai/v1").strip().rstrip("/")
        model = os.getenv("META_CHAT_MODEL", "muse-spark-1.3").strip()
        return provider, key, base, model
    if provider in ("aimlapi", "aiml"):
        key = os.getenv("AIML_API_KEY", "").strip()
        base = os.getenv("AIML_API_BASE_URL", "https://api.aimlapi.com/v1").strip().rstrip("/")
        model = os.getenv("AIML_CHAT_MODEL", "gpt-4o-mini").strip()
        return "aimlapi", key, base, model
    return provider, "", "", ""


def provider_message(provider):
    if provider == "meta":
        return "Add META_MODEL_API_KEY in Render environment settings."
    if provider == "aimlapi":
        return "Add AIML_API_KEY in Render environment settings."
    return "Set AI_PROVIDER to meta or aimlapi."


@app.get("/")
def root():
    provider, key, _, model = ai_config()
    return {
        "name": "Cartoon Audio Studio API",
        "status": "online",
        "api_version": app.version,
        "ai_provider": provider if key else None,
        "ai_features": "chat_scene_planning" if key else "not_configured",
        "speech_to_text_configured": bool(os.getenv("GEMINI_API_KEY", "").strip()),
        "chat_model": model if key else None
    }


@app.get("/health")
def health():
    return {"status": "healthy"}


@app.get("/api/v1/status")
def status():
    provider, key, base, model = ai_config()
    return {
        "backend": "ready",
        "ai_provider": provider if key else None,
        "ai_chat_configured": bool(key and base and model),
        "chat_model": model if key else None,
        "api_base_configured": bool(base),
        "message": "AI provider configured." if key else provider_message(provider)
    }


async def cloud_data_request(path, method="GET", payload=None, query=None):
    base = os.getenv("CLOUD_DATA_API_URL", "").strip().rstrip("/")
    token = os.getenv("CLOUD_DATA_API_TOKEN", "").strip()
    if not base or not token:
        return None
    async with httpx.AsyncClient(timeout=20.0) as client:
        response = await client.request(
            method, base + path, params=query,
            headers={"X-App-Token": token, "Content-Type": "application/json"},
            json=payload
        )
    if response.status_code >= 400:
        raise HTTPException(status_code=502, detail="Cloud database request failed.")
    return response.json()


@app.post("/api/v1/audio/transcribe")
async def transcribe_audio(file: UploadFile = File(...), language: str = Form(default="")):
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    audio_model = os.getenv("GEMINI_TRANSCRIBE_MODEL", "gemini-3.5-transcribe").strip()
    if not api_key:
        raise HTTPException(status_code=503, detail="Speech-to-Text is not configured. Add GEMINI_API_KEY in Render environment settings.")

    filename = (file.filename or "voiceover.wav").replace("\\", "_").replace("/", "_")
    extension = filename.lower().rsplit(".", 1)[-1] if "." in filename else ""
    mime_types = {
        "mp3": "audio/mpeg", "wav": "audio/wav", "m4a": "audio/mp4",
        "ogg": "audio/ogg", "oga": "audio/ogg", "flac": "audio/flac",
        "mpeg": "audio/mpeg", "mpga": "audio/mpeg", "aac": "audio/aac",
        "amr": "audio/amr", "opus": "audio/opus", "3gp": "audio/3gpp",
        "mp4": "video/mp4", "webm": "video/webm", "mov": "video/quicktime",
        "mpg": "video/mpg", "mpegvideo": "video/mpeg", "wmv": "video/wmv",
        "flv": "video/x-flv"
    }
    if extension not in mime_types:
        raise HTTPException(status_code=415, detail="Unsupported file. Choose MP3, WAV, M4A, OGG, FLAC, MP4, MOV or WEBM.")
    mime_type = file.content_type or mime_types[extension]
    if not (mime_type.startswith("audio/") or mime_type.startswith("video/")):
        mime_type = mime_types[extension]
    is_video = mime_type.startswith("video/")
    model = "gemini-3.8-flash" if is_video else audio_model

    content = await file.read()
    if not content:
        raise HTTPException(status_code=400, detail="The selected media file is empty.")
    if len(content) > 18 * 1024 * 1024:
        raise HTTPException(status_code=413, detail="Media file is larger than 18 MB. Please choose a smaller file.")

    import base64
    if is_video:
        prompt = "Transcribe only the spoken dialogue and audible speech from this video. Ignore visual events, music, and sound effects. Preserve the original spoken language and script. Do not translate, summarize, or add commentary."
    else:
        prompt = "Transcribe the spoken words in this audio accurately. Preserve the original language and script. Do not translate, summarize, or add commentary."
    language_hint = language.strip()
    language_names = {"bn-IN": "Bengali as spoken in India", "hi-IN": "Hindi", "en-IN": "English as spoken in India"}
    if language_hint:
        prompt += f" The spoken language is {language_names.get(language_hint, language_hint)}. Write the transcript in its original script."
    payload = {
        "contents": [{
            "parts": [
                {"text": prompt},
                {"inline_data": {"mime_type": mime_type, "data": base64.b64encode(content).decode("ascii")}}
            ]
        }],
        "generationConfig": {"temperature": 0}
    }
    try:
        async with httpx.AsyncClient(timeout=240.0) as client:
            response = await client.post(
                f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
                params={"key": api_key},
                headers={"Content-Type": "application/json"},
                json=payload
            )
        if response.status_code == 400:
            raise HTTPException(status_code=400, detail=f"Gemini could not process this media. Check its format and model access: {response.text[:400]}")
        if response.status_code in (401, 403):
            raise HTTPException(status_code=response.status_code, detail="Gemini rejected the API key or model access. Check GEMINI_API_KEY and model availability in Google AI Studio.")
        if response.status_code == 429:
            raise HTTPException(status_code=429, detail="Gemini free-tier quota or rate limit reached. Try again later.")
        if response.status_code >= 400:
            raise HTTPException(status_code=502, detail=f"Gemini transcription failed ({response.status_code}): {response.text[:400]}")

        result = response.json()
        candidates = result.get("candidates", [])
        parts = candidates[0].get("content", {}).get("parts", []) if candidates else []
        transcript = "\n".join(part.get("text", "") for part in parts if isinstance(part, dict)).strip()
        if not transcript:
            raise HTTPException(status_code=422, detail="No speech was detected in this media.")
        return {"status": "success", "model": model, "media_type": "video" if is_video else "audio", "text": transcript, "language": language_hint or "auto"}
    except HTTPException:
        raise
    except httpx.TimeoutException:
        raise HTTPException(status_code=504, detail="Gemini transcription timed out. Try a shorter media file.")
    except httpx.RequestError:
        raise HTTPException(status_code=502, detail="Could not connect to Gemini Speech-to-Text.")


@app.post("/api/v1/projects")
async def save_project(payload: dict):
    try:
        result = await cloud_data_request("/v1/projects", "POST", payload)
        if result is None:
            raise HTTPException(status_code=503, detail="Cloud database is not configured.")
        return result
    except HTTPException:
        raise
    except Exception:
        raise HTTPException(status_code=502, detail="Could not save project to cloud database.")


@app.get("/api/v1/projects")
async def list_projects(user_id: str):
    try:
        result = await cloud_data_request("/v1/projects", "GET", query={"user_id": user_id})
        if result is None:
            raise HTTPException(status_code=503, detail="Cloud database is not configured.")
        return result
    except HTTPException:
        raise
    except Exception:
        raise HTTPException(status_code=502, detail="Could not load projects from cloud database.")


@app.post("/api/v1/scenes/plan")
async def plan_scenes(request: ScenePlanRequest):
    provider, key, base, model = ai_config()
    if not key:
        raise HTTPException(status_code=503, detail=f"AI provider key is missing. {provider_message(provider)}")

    prompt = f"""
Create a production-ready scene plan for a professional animated video. Support both 2D cartoon and 3D Pixar-style animation as requested.
Return valid JSON only, with this shape:
{{
  "title": "string",
  "style": "string",
  "aspect_ratio": "string",
  "estimated_duration_seconds": 60,
  "scenes": [
    {{
      "scene_number": 1,
      "duration_seconds": 8,
      "voiceover_segment": "exact relevant narration or concise segment",
      "visual_description": "detailed 2D animation description",
      "character_action": "what the character does",
      "camera": "shot and camera movement",
      "background": "environment and props",
      "lip_sync_text": "spoken words for this scene"
    }}
  ]
}}
Rules: Follow the requested animation type exactly. For 3D Pixar-style, describe polished 3D modeling, expressive facial animation, detailed materials and cinematic depth. For 2D, describe clean professional 2D illustration and consistent linework. Keep the same character appearance in every scene. Split narration in chronological order. Scene durations must approximately add up to target duration. Do not claim to render images or video. Avoid subtitles and on-screen text unless the story requires them.

Story: {request.story}
Voiceover transcript: {request.voiceover_transcript or "Not provided"}
Target duration: {request.target_duration_seconds} seconds
Aspect ratio: {request.aspect_ratio}
Animation style: {request.animation_style}
Character description: {request.character_description or "Create an original character suitable for the story."}
Animation type: {request.animation_type}
Texture quality: {request.texture_quality}
Render quality target: {request.render_quality}
Lighting: {request.lighting_style}
Camera movement: {request.camera_motion}
Frame rate target: {request.frame_rate} FPS
"""
    payload = {
        "model": model,
        "messages": [
            {
                "role": "system",
                "content": "You are a professional animation director and storyboard artist for both 2D and 3D productions. Follow the requested JSON schema exactly."
            },
            {"role": "user", "content": prompt}
        ],
        "temperature": 0.4
    }

    try:
        async with httpx.AsyncClient(timeout=90.0) as client:
            response = await client.post(
                f"{base}/chat/completions",
                headers={
                    "Authorization": f"Bearer {key}",
                    "Content-Type": "application/json"
                },
                json=payload
            )

        if response.status_code == 401:
            raise HTTPException(
                status_code=401,
                detail=f"{provider} rejected the API key. Check the key in Render environment settings."
            )
        if response.status_code == 403:
            raise HTTPException(
                status_code=403,
                detail=f"{provider} denied access. Check team permissions, model access, and billing."
            )
        if response.status_code == 429:
            raise HTTPException(
                status_code=429,
                detail=f"{provider} rate limit or usage quota reached. Check the provider account."
            )
        if response.status_code >= 400:
            raise HTTPException(
                status_code=502,
                detail=f"{provider} request failed ({response.status_code}): {response.text[:1000]}"
            )

        data = response.json()
        content = data["choices"][0]["message"]["content"]
        if isinstance(content, list):
            content = "".join(
                part.get("text", "")
                for part in content
                if isinstance(part, dict)
            )
        if not isinstance(content, str):
            raise ValueError("Unexpected message content type")

        cleaned = content.strip()
        if cleaned.startswith("```"):
            cleaned = cleaned.split("\n", 1)[-1]
            if cleaned.endswith("```"):
                cleaned = cleaned[:-3].strip()
            if cleaned.lower().startswith("json"):
                cleaned = cleaned[4:].strip()

        try:
            plan = json.loads(cleaned)
        except json.JSONDecodeError:
            plan = {"raw_plan": content}

        saved_to_cloud = False
        if request.project_id and request.user_id:
            try:
                cloud_result = await cloud_data_request("/v1/plans", "POST", {
                    "project_id": request.project_id, "user_id": request.user_id,
                    "provider": provider, "model": model, "plan": plan
                })
                saved_to_cloud = cloud_result is not None
            except Exception:
                saved_to_cloud = False
        return {
            "status": "success",
            "provider": provider,
            "model": model,
            "cloud_saved": saved_to_cloud,
            "plan": plan
        }

    except HTTPException:
        raise
    except (httpx.TimeoutException, httpx.RequestError) as exc:
        raise HTTPException(
            status_code=504,
            detail=f"AI provider connection error: {str(exc)[:300]}"
        )
    except (KeyError, IndexError, TypeError, ValueError):
        raise HTTPException(
            status_code=502,
            detail=f"{provider} returned an unexpected response format."
        )


@app.post("/api/v1/characters/generate")
def generate_character():
    raise HTTPException(
        status_code=501,
        detail="Image generation is not connected yet. Configure a compatible image-generation provider before enabling this endpoint."
    )

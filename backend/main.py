import os
import json
import httpx
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(
    title="Cartoon Audio Studio API",
    version="0.2.0",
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

def aiml_config():
    key = os.getenv("AIML_API_KEY", "").strip()
    base = os.getenv("AIML_API_BASE_URL", "https://api.aimlapi.com/v1").strip().rstrip("/")
    model = os.getenv("AIML_CHAT_MODEL", "gpt-4o-mini").strip()
    return key, base, model

@app.get("/")
def root():
    key, _, _ = aiml_config()
    return {
        "name": "Cartoon Audio Studio API",
        "status": "online",
        "api_version": app.version,
        "ai_provider": "aimlapi" if key else None,
        "ai_features": "chat_scene_planning" if key else "not_configured"
    }

@app.get("/health")
def health():
    return {"status": "healthy"}

@app.get("/api/v1/status")
def status():
    key, base, model = aiml_config()
    return {
        "backend": "ready",
        "ai_provider": "aimlapi" if key else None,
        "ai_chat_configured": bool(key and model),
        "chat_model": model if key else None,
        "api_base_configured": bool(base),
        "message": "AIMLAPI chat integration configured." if key else "Add AIML_API_KEY in Render environment settings."
    }

@app.post("/api/v1/scenes/plan")
async def plan_scenes(request: ScenePlanRequest):
    key, base, model = aiml_config()
    if not key:
        raise HTTPException(status_code=503, detail="AIML_API_KEY is missing from Render environment.")
    prompt = f"""
Create a production-ready scene plan for a 2D animated cartoon video.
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
Rules: Keep the same character appearance in every scene. Split narration in chronological order. Scene durations must approximately add up to target duration. Do not claim to render images or video. Avoid subtitles and on-screen text unless the story requires them.

Story: {request.story}
Voiceover transcript: {request.voiceover_transcript or "Not provided"}
Target duration: {request.target_duration_seconds} seconds
Aspect ratio: {request.aspect_ratio}
Animation style: {request.animation_style}
Character description: {request.character_description or "Create an original character suitable for the story."}
"""
    payload = {
        "model": model,
        "messages": [
            {"role": "system", "content": "You are a professional 2D animation director and storyboard artist. Follow the requested JSON schema exactly."},
            {"role": "user", "content": prompt}
        ],
        "temperature": 0.4
    }
    try:
        async with httpx.AsyncClient(timeout=90.0) as client:
            response = await client.post(
                f"{base}/chat/completions",
                headers={"Authorization": f"Bearer {key}", "Content-Type": "application/json"},
                json=payload
            )
        if response.status_code in (401, 403):
            raise HTTPException(status_code=402, detail="AIMLAPI rejected the request because the API key is invalid or the account has insufficient credits. Check the provider account billing and API key.")
        if response.status_code >= 400:
            raise HTTPException(status_code=502, detail=f"AIMLAPI request failed ({response.status_code}): {response.text[:1200]}")
        data = response.json()
        content = data["choices"][0]["message"]["content"]
        if isinstance(content, list):
            content = "".join(part.get("text", "") for part in content if isinstance(part, dict))
        try:
            plan = json.loads(content)
        except (TypeError, json.JSONDecodeError):
            plan = {"raw_plan": content}
        return {"status": "success", "provider": "aimlapi", "model": model, "plan": plan}
    except HTTPException:
        raise
    except (httpx.TimeoutException, httpx.RequestError) as exc:
        raise HTTPException(status_code=504, detail=f"AI provider connection error: {str(exc)[:300]}")
    except (KeyError, IndexError, TypeError, ValueError):
        raise HTTPException(status_code=502, detail="AIMLAPI returned an unexpected response format.")

@app.post("/api/v1/characters/generate")
def generate_character():
    raise HTTPException(
        status_code=501,
        detail="Image generation is not connected yet. Configure a compatible AIMLAPI image model before enabling this endpoint."
    )

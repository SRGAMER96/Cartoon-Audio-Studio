import os
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware

app = FastAPI(
    title="Cartoon Audio Studio API",
    version="0.1.0",
    description="Secure backend foundation for Cartoon Audio Studio."
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["Authorization", "Content-Type"],
)

@app.get("/")
def root():
    return {
        "name": "Cartoon Audio Studio API",
        "status": "online",
        "api_version": app.version,
        "ai_features": "not_configured"
    }

@app.get("/health")
def health():
    return {"status": "healthy"}

@app.get("/api/v1/status")
def status():
    configured = bool(os.getenv("GEMINI_API_KEY"))
    return {
        "backend": "ready",
        "ai_provider": "gemini" if configured else None,
        "ai_features_enabled": configured,
        "message": (
            "AI provider configured."
            if configured
            else "Backend is online. Add GEMINI_API_KEY in Render environment settings to enable AI features."
        )
    }

@app.post("/api/v1/scenes/plan")
def plan_scenes():
    if not os.getenv("GEMINI_API_KEY"):
        raise HTTPException(
            status_code=503,
            detail="AI scene planning is not configured. Add GEMINI_API_KEY to the Render service environment."
        )
    raise HTTPException(
        status_code=501,
        detail="Scene planning integration is the next backend development step."
    )

@app.post("/api/v1/characters/generate")
def generate_character():
    if not os.getenv("GEMINI_API_KEY"):
        raise HTTPException(
            status_code=503,
            detail="AI character generation is not configured. Add GEMINI_API_KEY to the Render service environment."
        )
    raise HTTPException(
        status_code=501,
        detail="Character image generation provider integration is not implemented yet."
    )

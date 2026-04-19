from fastapi import FastAPI, UploadFile, File, Form
import shutil
import os
import tempfile
from .model_service import SpamModelService
from .audio_model_service import AudioModelService
from .schemas import (
    HealthResponse,
    MetricsResponse,
    PredictRequest,
    PredictResponse,
    TranscriptPredictRequest,
    TranscriptPredictResponse,
    AudioPredictResponse,
)
from .transcript_model_service import TranscriptModelService


app = FastAPI(title="Spam Call Detection API", version="1.0.0")
model_service = SpamModelService()
audio_model_service = AudioModelService()
transcript_model_service = TranscriptModelService(model_service)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(
        status="ok",
        model_loaded=model_service.is_loaded,
        audio_model_loaded=audio_model_service.is_loaded,
        model_name=model_service.model_name,
        audio_model_name=audio_model_service.model_name,
        decision_threshold=model_service.threshold,
        dataset_source=model_service.dataset_source,
    )


@app.get("/metrics", response_model=MetricsResponse)
def metrics() -> MetricsResponse:
    return MetricsResponse(
        status="ok",
        model_name=model_service.model_name,
        decision_threshold=model_service.threshold,
        dataset_source=model_service.dataset_source,
        metrics=model_service.metrics,
        explainability=model_service.explainability,
    )


@app.post("/predict", response_model=PredictResponse)
def predict(payload: PredictRequest) -> PredictResponse:
    label, confidence, features = model_service.predict(
        phone_number=payload.phone_number,
        recent_call_count=payload.recent_call_count,
        user_report_count=payload.user_report_count,
        in_contacts=payload.in_contacts,
        last_seen_days=payload.last_seen_days,
    )
    return PredictResponse(
        label=label,
        confidence=confidence,
        model_name=model_service.model_name,
        threshold_used=model_service.threshold,
        features=features,
    )


@app.post("/predict_transcript", response_model=TranscriptPredictResponse)
def predict_transcript(payload: TranscriptPredictRequest) -> TranscriptPredictResponse:
    result = transcript_model_service.predict(
        phone_number=payload.phone_number,
        transcript=payload.transcript,
        recent_call_count=payload.recent_call_count,
        user_report_count=payload.user_report_count,
        in_contacts=payload.in_contacts,
        last_seen_days=payload.last_seen_days,
    )
    return TranscriptPredictResponse(**result)


@app.post("/predict_audio", response_model=AudioPredictResponse)
async def predict_audio(file: UploadFile = File(...)) -> AudioPredictResponse:
    with tempfile.NamedTemporaryFile(delete=False, suffix=os.path.splitext(file.filename)[1]) as tmp:
        shutil.copyfileobj(file.file, tmp)
        tmp_path = tmp.name

    try:
        label, confidence, features = audio_model_service.predict(tmp_path)
        return AudioPredictResponse(
            label=label,
            confidence=confidence,
            model_name=audio_model_service.model_name,
            features=features
        )
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)

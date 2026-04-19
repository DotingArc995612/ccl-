from typing import Any, Dict, List, Literal, Optional

from pydantic import BaseModel, Field


class PredictRequest(BaseModel):
    phone_number: str = Field(..., min_length=3, max_length=32)
    recent_call_count: int = Field(default=0, ge=0, le=500)
    user_report_count: int = Field(default=0, ge=0, le=500)
    in_contacts: bool = False
    last_seen_days: float = Field(default=30.0, ge=0.0, le=3650.0)


class PredictResponse(BaseModel):
    label: Literal["spam", "safe"]
    confidence: float
    model_name: str
    threshold_used: float
    features: Dict[str, float]


class TranscriptPredictRequest(PredictRequest):
    transcript: str = Field(..., min_length=3, max_length=5000)


class TranscriptPredictResponse(BaseModel):
    label: Literal["spam", "safe", "review"]
    confidence: float
    recommended_action: Literal["accept", "reject", "block", "report_spam", "review"]
    model_name: str
    metadata_label: Literal["spam", "safe"]
    metadata_confidence: float
    transcript_score: float
    combined_score: float
    reasons: list[str]
    transcript_features: Dict[str, Any]
    metadata_features: Dict[str, float]


class AudioPredictResponse(BaseModel):
    label: Literal["spam", "safe", "error", "unknown"]
    confidence: float
    model_name: str
    features: Dict[str, float]


class HealthResponse(BaseModel):
    status: str
    model_loaded: bool
    audio_model_loaded: bool
    model_name: str
    audio_model_name: str
    decision_threshold: float
    dataset_source: str


class MetricsResponse(BaseModel):
    status: str
    model_name: str
    decision_threshold: float
    dataset_source: str
    metrics: Dict[str, Any]
    explainability: Dict[str, Any] = Field(default_factory=dict)

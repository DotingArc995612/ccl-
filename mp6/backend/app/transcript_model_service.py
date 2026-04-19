from __future__ import annotations

from typing import Any, Literal

from .model_service import SpamModelService
from .text_features import extract_text_features
from .transcript_rules import TranscriptRuleResult, score_transcript


class TranscriptModelService:
    def __init__(self, metadata_model: SpamModelService) -> None:
        self.metadata_model = metadata_model
        self.model_name = "metadata_plus_transcript_rules"

    def predict(
        self,
        phone_number: str,
        transcript: str,
        recent_call_count: int,
        user_report_count: int,
        in_contacts: bool,
        last_seen_days: float,
    ) -> dict[str, Any]:
        metadata_label, metadata_confidence, metadata_features = self.metadata_model.predict(
            phone_number=phone_number,
            recent_call_count=recent_call_count,
            user_report_count=user_report_count,
            in_contacts=in_contacts,
            last_seen_days=last_seen_days,
        )
        text_features = extract_text_features(transcript)
        transcript_result = score_transcript(text_features)
        metadata_score = _metadata_spam_score(metadata_label, metadata_confidence)
        combined_score = _combined_score(
            metadata_score=metadata_score,
            transcript_score=transcript_result.score,
            in_contacts=in_contacts,
        )
        label = _label_from_score(combined_score)
        confidence = _confidence_from_score(label, combined_score)

        return {
            "label": label,
            "confidence": confidence,
            "recommended_action": _combined_action(combined_score, transcript_result),
            "model_name": self.model_name,
            "metadata_label": metadata_label,
            "metadata_confidence": metadata_confidence,
            "transcript_score": transcript_result.score,
            "combined_score": combined_score,
            "reasons": _combined_reasons(
                metadata_label=metadata_label,
                metadata_confidence=metadata_confidence,
                transcript_reasons=transcript_result.reasons,
                combined_score=combined_score,
            ),
            "transcript_features": text_features,
            "metadata_features": metadata_features,
        }


def _metadata_spam_score(label: str, confidence: float) -> float:
    return confidence if label == "spam" else 1.0 - confidence


def _combined_score(metadata_score: float, transcript_score: float, in_contacts: bool) -> float:
    score = (metadata_score * 0.40) + (transcript_score * 0.60)
    if transcript_score >= 0.85:
        score += 0.08
    if in_contacts and transcript_score < 0.55:
        score -= 0.10
    return round(max(0.0, min(score, 0.99)), 4)


def _label_from_score(score: float) -> Literal["spam", "safe", "review"]:
    if score >= 0.65:
        return "spam"
    if score >= 0.40:
        return "review"
    return "safe"


def _confidence_from_score(label: str, score: float) -> float:
    if label == "spam":
        return round(score, 4)
    if label == "safe":
        return round(1.0 - score, 4)
    distance_from_center = abs(score - 0.525)
    return round(max(0.5, 0.75 - distance_from_center), 4)


def _combined_action(score: float, transcript_result: TranscriptRuleResult) -> str:
    if score >= 0.85:
        return "block"
    if score >= 0.70:
        return "reject"
    if score >= 0.55:
        return "report_spam"
    if score >= 0.40:
        return "review"
    return transcript_result.recommended_action if transcript_result.score >= 0.35 else "accept"


def _combined_reasons(
    metadata_label: str,
    metadata_confidence: float,
    transcript_reasons: list[str],
    combined_score: float,
) -> list[str]:
    reasons = [
        f"Metadata model says {metadata_label} with {round(metadata_confidence * 100)}% confidence.",
        f"Combined metadata and transcript spam score is {round(combined_score * 100)}%.",
    ]
    reasons.extend(transcript_reasons)
    return reasons

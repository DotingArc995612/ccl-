from __future__ import annotations

import pickle
from pathlib import Path
from typing import Tuple

from .features import build_feature_map, feature_vector


MODEL_PATH = Path(__file__).resolve().parent.parent / "artifacts" / "spam_model.pkl"


class SpamModelService:
    def __init__(self) -> None:
        self.model = None
        self.model_name = "rule_based_fallback"
        self.threshold = 0.5
        self.dataset_source = "fallback_rules"
        self.metrics: dict[str, object] = {}
        self.explainability: dict[str, object] = {}
        self._load_model()

    def _load_model(self) -> None:
        if not MODEL_PATH.exists():
            return

        try:
            with MODEL_PATH.open("rb") as model_file:
                payload = pickle.load(model_file)
        except (pickle.UnpicklingError, EOFError, OSError):
            self.model = None
            self.model_name = "rule_based_fallback"
            self.threshold = 0.5
            self.dataset_source = "fallback_rules"
            self.metrics = {}
            self.explainability = {}
            return
        self.model = payload["model"]
        self.model_name = payload.get("model_name", "unknown_model")
        self.threshold = float(payload.get("threshold", 0.5))
        self.dataset_source = payload.get("dataset_source", "unknown_dataset")
        self.metrics = payload.get("metrics", {})
        self.explainability = payload.get("explainability", {})

    @property
    def is_loaded(self) -> bool:
        return self.model is not None

    def predict(
        self,
        phone_number: str,
        recent_call_count: int,
        user_report_count: int,
        in_contacts: bool,
        last_seen_days: float,
    ) -> Tuple[str, float, dict[str, float]]:
        features = build_feature_map(
            phone_number=phone_number,
            recent_call_count=recent_call_count,
            user_report_count=user_report_count,
            in_contacts=in_contacts,
            last_seen_days=last_seen_days,
        )

        if self.model is None:
            return self._fallback_predict(features)

        vector = [feature_vector(features)]
        probability = float(self.model.predict_proba(vector)[0][1])
        label = "spam" if probability >= self.threshold else "safe"
        confidence = probability if label == "spam" else 1.0 - probability
        return label, round(confidence, 4), features

    def _fallback_predict(
        self, features: dict[str, float]
    ) -> Tuple[str, float, dict[str, float]]:
        spam_score = 0.0
        spam_score += min(features["recent_call_count"] / 15.0, 0.35)
        spam_score += min(features["user_report_count"] / 8.0, 0.4)
        spam_score += 0.15 if features["has_repeated_tail"] else 0.0
        spam_score += 0.10 if not features["in_contacts"] else -0.20
        spam_score += 0.05 if features["last_seen_days"] < 2 else 0.0
        spam_score = max(0.0, min(spam_score, 0.99))
        label = "spam" if spam_score >= 0.5 else "safe"
        confidence = spam_score if label == "spam" else 1.0 - spam_score
        return label, round(confidence, 4), features

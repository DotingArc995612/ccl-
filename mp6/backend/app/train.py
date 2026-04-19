from __future__ import annotations

import json
import os
import pickle
import random
from pathlib import Path

import numpy as np
from sklearn.ensemble import ExtraTreesClassifier, RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    confusion_matrix,
    f1_score,
    precision_recall_curve,
    precision_score,
    recall_score,
    roc_auc_score,
)
from sklearn.model_selection import train_test_split
from sklearn.naive_bayes import GaussianNB

from .dataset import load_real_dataset
from .features import FEATURE_ORDER, build_feature_map, feature_vector


ARTIFACTS_DIR = Path(__file__).resolve().parent.parent / "artifacts"
MODEL_PATH = ARTIFACTS_DIR / "spam_model.pkl"
METRICS_PATH = ARTIFACTS_DIR / "model_metrics.json"
ENABLE_ADVANCED_MODELS = os.getenv("ENABLE_ADVANCED_MODELS", "0") == "1"
ENABLE_SHAP = os.getenv("ENABLE_SHAP", "0") == "1"


def generate_sample(sample_count: int = 1200) -> tuple[list[list[float]], list[int]]:
    random.seed(7)
    x_rows: list[list[float]] = []
    y_rows: list[int] = []

    for _ in range(sample_count):
        is_spam = random.random() < 0.48
        phone_number = _random_number(spam_like=is_spam)
        recent_call_count = random.randint(0, 30 if is_spam else 10)
        user_report_count = random.randint(0, 12 if is_spam else 2)
        in_contacts = False if is_spam else random.random() < 0.45
        last_seen_days = round(random.uniform(0, 5 if is_spam else 90), 2)

        features = build_feature_map(
            phone_number=phone_number,
            recent_call_count=recent_call_count,
            user_report_count=user_report_count,
            in_contacts=in_contacts,
            last_seen_days=last_seen_days,
        )

        x_rows.append(feature_vector(features))
        y_rows.append(1 if is_spam else 0)

    return x_rows, y_rows


def _random_number(spam_like: bool) -> str:
    prefix = "+91" if random.random() < 0.7 else "+1"
    if spam_like and random.random() < 0.35:
        tail = random.choice(["0000", "1111", "1212", "9999"])
        middle = "".join(str(random.randint(0, 9)) for _ in range(6))
        return f"{prefix}{middle}{tail}"
    return f"{prefix}{''.join(str(random.randint(0, 9)) for _ in range(10))}"


def load_training_data() -> tuple[list[list[float]], list[int], str]:
    dataset = load_real_dataset()
    if dataset is not None:
        x_rows, y_rows, dataset_source = dataset
        if min(sum(1 for item in y_rows if item == 0), sum(1 for item in y_rows if item == 1)) >= 5:
            return x_rows, y_rows, dataset_source
    x_rows, y_rows = generate_sample()
    return x_rows, y_rows, "synthetic_generator"


def evaluate_threshold(y_true: list[int], probabilities: np.ndarray) -> tuple[float, dict[str, object]]:
    precisions, recalls, thresholds = precision_recall_curve(y_true, probabilities)
    best_threshold = 0.5
    best_f1 = -1.0

    for precision, recall, threshold in zip(precisions[:-1], recalls[:-1], thresholds):
        if precision + recall == 0:
            continue
        f1 = (2 * precision * recall) / (precision + recall)
        if precision >= 0.80 and f1 > best_f1:
            best_f1 = f1
            best_threshold = float(threshold)

    if best_f1 < 0:
        f1_scores = []
        for precision, recall in zip(precisions[:-1], recalls[:-1]):
            if precision + recall == 0:
                f1_scores.append(0.0)
            else:
                f1_scores.append((2 * precision * recall) / (precision + recall))
        if f1_scores:
            best_index = int(np.argmax(f1_scores))
            best_threshold = float(thresholds[best_index])

    predicted = (probabilities >= best_threshold).astype(int)
    return best_threshold, metric_summary(y_true, probabilities, predicted)


def metric_summary(
    y_true: list[int],
    probabilities: np.ndarray,
    predicted: np.ndarray,
) -> dict[str, object]:
    tn, fp, fn, tp = confusion_matrix(y_true, predicted, labels=[0, 1]).ravel()
    return {
        "accuracy": round(float(accuracy_score(y_true, predicted)), 4),
        "precision": round(float(precision_score(y_true, predicted, zero_division=0)), 4),
        "recall": round(float(recall_score(y_true, predicted, zero_division=0)), 4),
        "f1": round(float(f1_score(y_true, predicted, zero_division=0)), 4),
        "roc_auc": round(float(roc_auc_score(y_true, probabilities)), 4),
        "confusion_matrix": {
            "tn": int(tn),
            "fp": int(fp),
            "fn": int(fn),
            "tp": int(tp),
        },
    }


def train() -> None:
    x_rows, y_rows, dataset_source = load_training_data()
    x_temp, x_test, y_temp, y_test = train_test_split(
        x_rows, y_rows, test_size=0.2, random_state=42, stratify=y_rows
    )
    x_train, x_val, y_train, y_val = train_test_split(
        x_temp, y_temp, test_size=0.25, random_state=42, stratify=y_temp
    )

    candidates = {
        "logistic_regression": LogisticRegression(max_iter=1000, class_weight="balanced"),
        "naive_bayes": GaussianNB(),
        "random_forest": RandomForestClassifier(
            n_estimators=300, max_depth=10, random_state=42, class_weight="balanced_subsample"
        ),
        "extra_trees": ExtraTreesClassifier(
            n_estimators=300, max_depth=12, random_state=42, class_weight="balanced"
        ),
    }
    candidates.update(_optional_candidates())

    best_name = ""
    best_model = None
    best_threshold = 0.5
    best_metrics: dict[str, object] = {}
    best_explainability: dict[str, object] = {}
    best_score = -1.0

    for name, model in candidates.items():
        model.fit(x_train, y_train)
        validation_probabilities = model.predict_proba(x_val)[:, 1]
        threshold, validation_metrics = evaluate_threshold(y_val, validation_probabilities)
        score = float(validation_metrics["f1"])
        if score > best_score:
            best_name = name
            best_model = model
            best_score = score
            best_threshold = threshold
            best_metrics = {
                "validation": validation_metrics,
            }
            best_explainability = {}

    if best_model is None:
        raise RuntimeError("Model training failed to produce a candidate model.")

    test_probabilities = best_model.predict_proba(x_test)[:, 1]
    test_predicted = (test_probabilities >= best_threshold).astype(int)
    best_metrics["test"] = metric_summary(y_test, test_probabilities, test_predicted)
    best_metrics["selection_metric"] = "validation_f1"
    best_metrics["dataset_size"] = len(x_rows)
    best_metrics["candidate_models"] = list(candidates.keys())
    best_explainability = build_explainability_summary(best_model, x_test)

    ARTIFACTS_DIR.mkdir(parents=True, exist_ok=True)
    model_payload = {
        "model_name": best_name,
        "model": best_model,
        "threshold": best_threshold,
        "dataset_source": dataset_source,
        "metrics": best_metrics,
        "explainability": best_explainability,
    }
    _save_artifact_bytes(MODEL_PATH, pickle.dumps(model_payload))
    _save_artifact_text(
        METRICS_PATH,
        json.dumps(
            {
                "metrics": best_metrics,
                "explainability": best_explainability,
            },
            indent=2,
        ),
    )

    test_f1 = best_metrics["test"]["f1"]
    test_precision = best_metrics["test"]["precision"]
    test_recall = best_metrics["test"]["recall"]
    print(
        f"Saved {best_name} to {MODEL_PATH} "
        f"with threshold={best_threshold:.4f}, "
        f"test_f1={test_f1:.4f}, precision={test_precision:.4f}, recall={test_recall:.4f}, "
        f"dataset={dataset_source}"
    )


def _optional_candidates() -> dict[str, object]:
    candidates: dict[str, object] = {}
    if not ENABLE_ADVANCED_MODELS:
        return candidates
    try:
        from catboost import CatBoostClassifier

        candidates["catboost"] = CatBoostClassifier(
            iterations=250,
            depth=6,
            learning_rate=0.08,
            loss_function="Logloss",
            eval_metric="F1",
            verbose=False,
            random_seed=42,
        )
    except ImportError:
        pass
    return candidates


def build_explainability_summary(model: object, x_rows: list[list[float]]) -> dict[str, object]:
    if not ENABLE_SHAP:
        return {
            "status": "skipped",
            "reason": "Set ENABLE_SHAP=1 to generate SHAP explanations during training.",
        }
    try:
        import shap
    except ImportError:
        return {
            "status": "unavailable",
            "reason": "Install shap to generate feature explanations.",
        }

    try:
        sample_rows = np.array(x_rows[: min(len(x_rows), 64)])
        explainer = shap.Explainer(model, sample_rows)
        shap_values = explainer(sample_rows)
        values = np.asarray(shap_values.values)
        if values.ndim == 3:
            values = values[:, :, 1]
        mean_abs_values = np.abs(values).mean(axis=0)
        ranked = sorted(
            zip(FEATURE_ORDER, mean_abs_values.tolist()),
            key=lambda item: item[1],
            reverse=True,
        )
        return {
            "status": "available",
            "method": explainer.__class__.__name__,
            "top_features": [
                {"feature": feature, "mean_abs_shap": round(float(score), 6)}
                for feature, score in ranked
            ],
        }
    except Exception as exc:
        return {
            "status": "failed",
            "reason": str(exc),
        }


def _save_artifact_bytes(target_path: Path, content: bytes) -> None:
    temp_path = target_path.with_suffix(".tmp")
    temp_path.write_bytes(content)
    try:
        temp_path.replace(target_path)
    except PermissionError:
        pending_path = target_path.with_suffix(".pending" + target_path.suffix)
        pending_path.write_bytes(content)
        temp_path.unlink(missing_ok=True)
        print(
            f"Active artifact is locked, wrote pending artifact to {pending_path}. "
            f"Stop the API and rename it to {target_path.name} if needed."
        )


def _save_artifact_text(target_path: Path, content: str) -> None:
    temp_path = target_path.with_suffix(".tmp")
    temp_path.write_text(content, encoding="utf-8")
    try:
        temp_path.replace(target_path)
    except PermissionError:
        pending_path = target_path.with_suffix(".pending" + target_path.suffix)
        pending_path.write_text(content, encoding="utf-8")
        temp_path.unlink(missing_ok=True)


if __name__ == "__main__":
    train()

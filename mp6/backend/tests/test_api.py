from fastapi.testclient import TestClient

from app.main import app


client = TestClient(app)


def test_health_endpoint() -> None:
    response = client.get("/health")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert "model_name" in payload
    assert "decision_threshold" in payload
    assert "dataset_source" in payload


def test_metrics_endpoint_returns_metadata() -> None:
    response = client.get("/metrics")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert "decision_threshold" in payload
    assert "metrics" in payload
    assert "explainability" in payload


def test_predict_endpoint_returns_valid_shape() -> None:
    response = client.post(
        "/predict",
        json={
            "phone_number": "+919876543210",
            "recent_call_count": 9,
            "user_report_count": 4,
            "in_contacts": False,
            "last_seen_days": 1.0,
        },
    )
    assert response.status_code == 200
    payload = response.json()
    assert payload["label"] in {"spam", "safe"}
    assert 0.0 <= payload["confidence"] <= 1.0
    assert "threshold_used" in payload
    assert "features" in payload


def test_predict_transcript_endpoint_returns_explainable_shape() -> None:
    response = client.post(
        "/predict_transcript",
        json={
            "phone_number": "+919876543210",
            "transcript": "This is bank support. Share your OTP immediately or your account will be blocked.",
            "recent_call_count": 9,
            "user_report_count": 4,
            "in_contacts": False,
            "last_seen_days": 1.0,
        },
    )
    assert response.status_code == 200
    payload = response.json()
    assert payload["label"] in {"spam", "safe", "review"}
    assert payload["recommended_action"] in {"accept", "reject", "block", "report_spam", "review"}
    assert 0.0 <= payload["confidence"] <= 1.0
    assert 0.0 <= payload["transcript_score"] <= 1.0
    assert 0.0 <= payload["combined_score"] <= 1.0
    assert payload["metadata_label"] in {"spam", "safe"}
    assert "reasons" in payload
    assert "transcript_features" in payload
    assert "metadata_features" in payload

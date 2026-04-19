from fastapi.testclient import TestClient

from app.main import app


client = TestClient(app)


def test_clear_spam_transcript_returns_spam_recommendation() -> None:
    response = client.post(
        "/predict_transcript",
        json={
            "phone_number": "+919999990000",
            "transcript": (
                "This is bank support. Share your OTP immediately, install AnyDesk, "
                "and pay now or your account will be blocked."
            ),
            "recent_call_count": 12,
            "user_report_count": 5,
            "in_contacts": False,
            "last_seen_days": 1.0,
        },
    )

    assert response.status_code == 200
    payload = response.json()
    assert payload["label"] == "spam"
    assert payload["recommended_action"] in {"reject", "block", "report_spam"}
    assert payload["transcript_score"] >= 0.7
    assert payload["combined_score"] >= 0.65
    assert payload["reasons"]


def test_clear_genuine_transcript_returns_safe_or_review() -> None:
    response = client.post(
        "/predict_transcript",
        json={
            "phone_number": "+919876543210",
            "transcript": "Hi, my name is Priya. I am calling from City Dental about your appointment reminder.",
            "recent_call_count": 0,
            "user_report_count": 0,
            "in_contacts": True,
            "last_seen_days": 30.0,
        },
    )

    assert response.status_code == 200
    payload = response.json()
    assert payload["label"] in {"safe", "review"}
    assert payload["recommended_action"] in {"accept", "review"}
    assert payload["transcript_score"] <= 0.35
    assert payload["transcript_features"]["has_self_introduction"] == 1.0
    assert payload["transcript_features"]["has_clear_purpose"] == 1.0


def test_empty_transcript_is_rejected() -> None:
    response = client.post(
        "/predict_transcript",
        json={
            "phone_number": "+919876543210",
            "transcript": "",
            "recent_call_count": 0,
            "user_report_count": 0,
            "in_contacts": False,
            "last_seen_days": 30.0,
        },
    )

    assert response.status_code == 422


def test_suspicious_metadata_but_genuine_transcript_needs_review_or_safe() -> None:
    response = client.post(
        "/predict_transcript",
        json={
            "phone_number": "+919111111111",
            "transcript": "My name is Ravi. I am calling from the clinic to confirm your appointment tomorrow.",
            "recent_call_count": 20,
            "user_report_count": 8,
            "in_contacts": False,
            "last_seen_days": 0.5,
        },
    )

    assert response.status_code == 200
    payload = response.json()
    assert payload["metadata_label"] == "spam"
    assert payload["label"] in {"safe", "review", "spam"}
    assert payload["recommended_action"] in {"accept", "review", "report_spam", "reject"}
    assert payload["transcript_score"] <= 0.35
    assert "Caller gives a recognizable purpose." in payload["reasons"]


def test_weak_metadata_but_spam_transcript_returns_spam() -> None:
    response = client.post(
        "/predict_transcript",
        json={
            "phone_number": "+919812345678",
            "transcript": (
                "Final warning. Install AnyDesk now, share the security code, "
                "give your password, and pay now to stop legal action."
            ),
            "recent_call_count": 0,
            "user_report_count": 0,
            "in_contacts": False,
            "last_seen_days": 120.0,
        },
    )

    assert response.status_code == 200
    payload = response.json()
    assert payload["metadata_label"] == "safe"
    assert payload["label"] == "spam"
    assert payload["recommended_action"] in {"reject", "block", "report_spam"}
    assert payload["transcript_score"] >= 0.7

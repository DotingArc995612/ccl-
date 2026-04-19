from __future__ import annotations

import re
import string
from typing import Any


SUSPICIOUS_KEYWORDS = {
    "otp": ["otp", "one time password", "verification code", "security code"],
    "credentials": ["password", "pin", "cvv", "card number", "account number", "login"],
    "payment": ["pay now", "transfer", "upi", "wallet", "bank transfer", "wire"],
    "threat": ["arrest", "legal action", "police", "case filed", "account blocked"],
    "reward": ["lottery", "prize", "winner", "cashback", "free gift", "reward"],
    "impersonation": ["bank", "income tax", "irs", "government", "support team", "courier"],
    "remote_access": ["anydesk", "teamviewer", "remote access", "screen share", "install app"],
}

URGENCY_TERMS = [
    "urgent",
    "immediately",
    "right now",
    "today only",
    "within 24 hours",
    "last chance",
    "final warning",
    "act now",
]

SELF_INTRO_PATTERNS = [
    r"\bmy name is\b",
    r"\bi am calling from\b",
    r"\bthis is\b",
    r"\bi'm calling from\b",
    r"\bi m calling from\b",
    r"\bcalling on behalf of\b",
]

CLEAR_PURPOSE_TERMS = [
    "appointment",
    "delivery",
    "order",
    "reservation",
    "interview",
    "follow up",
    "reminder",
    "confirmation",
    "service request",
    "support ticket",
]


def normalize_transcript(transcript: str) -> str:
    lowered = transcript.lower().strip()
    without_punctuation = lowered.translate(str.maketrans(string.punctuation, " " * len(string.punctuation)))
    return re.sub(r"\s+", " ", without_punctuation).strip()


def extract_text_features(transcript: str) -> dict[str, Any]:
    normalized = normalize_transcript(transcript)
    keyword_hits = extract_suspicious_keyword_features(normalized)
    urgency_hits = detect_urgency(normalized)
    has_self_introduction = detect_self_introduction(normalized)
    has_clear_purpose = detect_clear_purpose(normalized)

    return {
        "normalized_transcript": normalized,
        "suspicious_keyword_count": float(sum(len(values) for values in keyword_hits.values())),
        "suspicious_category_count": float(sum(1 for values in keyword_hits.values() if values)),
        "urgency_count": float(len(urgency_hits)),
        "has_urgency": 1.0 if urgency_hits else 0.0,
        "has_self_introduction": 1.0 if has_self_introduction else 0.0,
        "has_clear_purpose": 1.0 if has_clear_purpose else 0.0,
        "keyword_hits": keyword_hits,
        "urgency_hits": urgency_hits,
    }


def extract_suspicious_keyword_features(normalized_transcript: str) -> dict[str, list[str]]:
    return {
        category: [term for term in terms if _contains_phrase(normalized_transcript, term)]
        for category, terms in SUSPICIOUS_KEYWORDS.items()
    }


def detect_urgency(normalized_transcript: str) -> list[str]:
    return [term for term in URGENCY_TERMS if _contains_phrase(normalized_transcript, term)]


def detect_self_introduction(normalized_transcript: str) -> bool:
    return any(re.search(pattern, normalized_transcript) for pattern in SELF_INTRO_PATTERNS)


def detect_clear_purpose(normalized_transcript: str) -> bool:
    return any(_contains_phrase(normalized_transcript, term) for term in CLEAR_PURPOSE_TERMS)


def _contains_phrase(text: str, phrase: str) -> bool:
    normalized_phrase = normalize_transcript(phrase)
    return re.search(rf"\b{re.escape(normalized_phrase)}\b", text) is not None

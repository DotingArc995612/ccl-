from __future__ import annotations

from typing import Dict


def _digits_only(phone_number: str) -> str:
    return "".join(ch for ch in phone_number if ch.isdigit())


def build_feature_map(
    phone_number: str,
    recent_call_count: int,
    user_report_count: int,
    in_contacts: bool,
    last_seen_days: float,
) -> Dict[str, float]:
    digits = _digits_only(phone_number)
    digit_count = float(len(digits))
    unique_digit_ratio = float(len(set(digits)) / len(digits)) if digits else 0.0
    starts_with_plus = 1.0 if phone_number.startswith("+") else 0.0
    repeated_tail = 0.0
    if len(digits) >= 4:
        repeated_tail = 1.0 if len(set(digits[-4:])) <= 2 else 0.0

    return {
        "digit_count": digit_count,
        "unique_digit_ratio": unique_digit_ratio,
        "starts_with_plus": starts_with_plus,
        "has_repeated_tail": repeated_tail,
        "recent_call_count": float(recent_call_count),
        "user_report_count": float(user_report_count),
        "in_contacts": 1.0 if in_contacts else 0.0,
        "last_seen_days": float(last_seen_days),
    }


FEATURE_ORDER = [
    "digit_count",
    "unique_digit_ratio",
    "starts_with_plus",
    "has_repeated_tail",
    "recent_call_count",
    "user_report_count",
    "in_contacts",
    "last_seen_days",
]


def feature_vector(feature_map: Dict[str, float]) -> list[float]:
    return [feature_map[name] for name in FEATURE_ORDER]

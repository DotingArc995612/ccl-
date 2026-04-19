from __future__ import annotations

from dataclasses import dataclass
from typing import Any, Literal


RecommendedAction = Literal["accept", "reject", "block", "report_spam", "review"]


@dataclass(frozen=True)
class TranscriptRuleResult:
    score: float
    reasons: list[str]
    recommended_action: RecommendedAction


def score_transcript(features: dict[str, Any]) -> TranscriptRuleResult:
    score = 0.0
    reasons: list[str] = []
    keyword_hits = features.get("keyword_hits", {})
    urgency_hits = features.get("urgency_hits", [])

    sensitive_hits = _count_hits(keyword_hits, ["otp", "credentials"])
    money_hits = _count_hits(keyword_hits, ["payment"])
    threat_hits = _count_hits(keyword_hits, ["threat"])
    reward_hits = _count_hits(keyword_hits, ["reward"])
    impersonation_hits = _count_hits(keyword_hits, ["impersonation"])
    remote_access_hits = _count_hits(keyword_hits, ["remote_access"])

    if sensitive_hits:
        score += 0.35
        reasons.append("Caller asks for OTP, password, PIN, or other sensitive credentials.")
    if money_hits:
        score += 0.22
        reasons.append("Caller pushes payment or money transfer language.")
    if threat_hits:
        score += 0.22
        reasons.append("Caller uses legal, police, or account-blocking threats.")
    if reward_hits:
        score += 0.18
        reasons.append("Caller mentions prizes, lottery, rewards, or free gifts.")
    if impersonation_hits:
        score += 0.14
        reasons.append("Caller claims affiliation with a bank, government, courier, or support team.")
    if remote_access_hits:
        score += 0.28
        reasons.append("Caller asks for remote access, screen sharing, or app installation.")
    if urgency_hits:
        score += min(0.18, 0.08 * len(urgency_hits))
        reasons.append("Caller uses urgency or pressure tactics.")

    if not bool(features.get("has_self_introduction")):
        score += 0.08
        reasons.append("Caller does not clearly introduce themselves.")
    else:
        score -= 0.06

    if not bool(features.get("has_clear_purpose")):
        score += 0.08
        reasons.append("Caller purpose is unclear or vague.")
    else:
        score -= 0.08
        reasons.append("Caller gives a recognizable purpose.")

    score = round(max(0.0, min(score, 0.99)), 4)
    return TranscriptRuleResult(
        score=score,
        reasons=reasons or ["No strong spam signals found in the transcript."],
        recommended_action=_recommended_action(score),
    )


def _count_hits(keyword_hits: dict[str, list[str]], categories: list[str]) -> int:
    return sum(len(keyword_hits.get(category, [])) for category in categories)


def _recommended_action(score: float) -> RecommendedAction:
    if score >= 0.85:
        return "block"
    if score >= 0.70:
        return "reject"
    if score >= 0.55:
        return "report_spam"
    if score >= 0.35:
        return "review"
    return "accept"

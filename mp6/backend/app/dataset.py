from __future__ import annotations

import csv
from pathlib import Path

from .features import build_feature_map, feature_vector


DATA_DIR = Path(__file__).resolve().parent.parent / "data"
REAL_DATASET_PATH = DATA_DIR / "real_call_dataset.csv"
REQUIRED_COLUMNS = {
    "phone_number",
    "label",
    "recent_call_count",
    "user_report_count",
    "in_contacts",
    "last_seen_days",
}


def load_real_dataset() -> tuple[list[list[float]], list[int], str] | None:
    if not REAL_DATASET_PATH.exists():
        return None

    with REAL_DATASET_PATH.open("r", encoding="utf-8", newline="") as dataset_file:
        reader = csv.DictReader(dataset_file)
        columns = set(reader.fieldnames or [])
        missing_columns = REQUIRED_COLUMNS - columns
        if missing_columns:
            missing_text = ", ".join(sorted(missing_columns))
            raise ValueError(f"Dataset missing required columns: {missing_text}")

        x_rows: list[list[float]] = []
        y_rows: list[int] = []

        for row in reader:
            features = build_feature_map(
                phone_number=row["phone_number"],
                recent_call_count=int(row["recent_call_count"]),
                user_report_count=int(row["user_report_count"]),
                in_contacts=_parse_bool(row["in_contacts"]),
                last_seen_days=float(row["last_seen_days"]),
            )
            x_rows.append(feature_vector(features))
            y_rows.append(_parse_label(row["label"]))

    if len(set(y_rows)) < 2:
        raise ValueError("Dataset must contain both spam and safe labels.")

    return x_rows, y_rows, str(REAL_DATASET_PATH)


def _parse_bool(value: str) -> bool:
    return value.strip().lower() in {"1", "true", "yes", "y"}


def _parse_label(value: str) -> int:
    normalized = value.strip().lower()
    if normalized in {"1", "spam", "true", "yes"}:
        return 1
    if normalized in {"0", "safe", "ham", "false", "no"}:
        return 0
    raise ValueError(f"Unsupported label value: {value}")

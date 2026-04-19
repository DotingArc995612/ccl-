# Real-Time Spam Call Detector

This repository contains a two-part starter for a real-time spam call detection system:

- `backend/`: FastAPI + scikit-learn service for spam prediction
- `android/`: Kotlin Android app using `CallScreeningService` to screen calls in real time

## Model logic

The backend currently uses number and behavior features, including:

- digit count and digit repetition patterns
- recent call frequency for the same number
- user spam report count
- whether the number exists in contacts
- recency of the last seen interaction

The trainer now supports:

- loading a real labeled CSV dataset from `backend/data/real_call_dataset.csv`
- comparing multiple classifiers
- optionally adding `CatBoost` when the dependency is installed
- selecting a decision threshold on validation data instead of always using `0.5`
- reporting `accuracy`, `precision`, `recall`, `f1`, and `roc_auc`
- generating SHAP-based feature explainability summaries for report/PPT use

## What this project does

When an incoming call is detected, the Android app:

1. Extracts the phone number.
2. Looks up local metadata such as whether the caller is in contacts or has been reported before.
3. Sends that data to the FastAPI backend.
4. Receives a spam prediction and confidence score.
5. Logs and displays the result in the app UI.
6. Optionally rejects the call automatically when the score is above a chosen threshold.

## Important Android limitation

Android real-time call screening is supported through `CallScreeningService`, but the user must grant the app the call screening role and the exact behavior can vary by Android version and OEM. Audio capture during a live call is heavily restricted and should be treated as a separate, permission-sensitive extension, not part of the core real-time screening flow.

## Backend quick start

```bash
cd backend
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python -m app.train
uvicorn app.main:app --reload
```

The API will start on `http://127.0.0.1:8000`.

## Backend test

```bash
cd backend
pytest
```

## Advanced ML Extras

The default backend install stays lightweight for faster setup and retraining.

If you want CatBoost and SHAP:

```bash
cd backend
pip install -r requirements-advanced.txt
set ENABLE_ADVANCED_MODELS=1
set ENABLE_SHAP=1
python -m app.train
```

## Real dataset format

If you want to improve accuracy with your own labels, replace or extend `backend/data/real_call_dataset.csv` using this header:

```csv
phone_number,label,recent_call_count,user_report_count,in_contacts,last_seen_days
```

Accepted `label` values include `spam`, `safe`, `1`, and `0`.

## Model metrics

After training, inspect:

- `GET /health` for the active threshold and dataset source
- `GET /metrics` for validation and test metrics plus explainability output

## Android app quick start

1. Open `android/` in Android Studio.
2. Let Gradle sync.
3. Update `BASE_URL` in `NetworkModule.kt` so the device can reach your FastAPI server.
4. Install on a real Android device.
5. Launch the app and grant the requested role/permissions.

## API example

`POST /predict`

```json
{
  "phone_number": "+919876543210",
  "recent_call_count": 8,
  "user_report_count": 3,
  "in_contacts": false,
  "last_seen_days": 1.5
}
```

Example response:

```json
{
  "label": "spam",
  "confidence": 0.91,
  "model_name": "random_forest",
  "threshold_used": 0.73,
  "features": {
    "digit_count": 12.0,
    "unique_digit_ratio": 0.75,
    "starts_with_plus": 1.0,
    "has_repeated_tail": 0.0,
    "recent_call_count": 8.0,
    "user_report_count": 3.0,
    "in_contacts": 0.0,
    "last_seen_days": 1.5
  }
}
```

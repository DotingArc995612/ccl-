import kagglehub
import os
import pandas as pd
import librosa
import numpy as np
import pickle
from pathlib import Path
from sklearn.model_selection import train_test_split
from sklearn.ensemble import RandomForestClassifier, ExtraTreesClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.naive_bayes import GaussianNB
from sklearn.metrics import f1_score, accuracy_score
from .audio_processor import extract_audio_features, AUDIO_FEATURE_ORDER

ARTIFACTS_DIR = Path(__file__).resolve().parent.parent / "artifacts"
AUDIO_MODEL_PATH = ARTIFACTS_DIR / "audio_spam_model.pkl"

def download_and_prepare_data():
    print("Downloading dataset...")
    # Attempt download or use cached
    try:
        path = kagglehub.dataset_download("ashishgoraniya/audio-dataset-1-robocall-dataset")
    except Exception:
        path = r"C:\Users\DELL\.cache\kagglehub\datasets\ashishgoraniya\audio-dataset-1-robocall-dataset\versions\1"

    print("Path to dataset files:", path)

    features = []
    labels = []

    target_dir = os.path.join(path, 'audio-wav', 'audio-wav-16khz')
    if not os.path.exists(target_dir):
        target_dir = path # Fallback

    files = [f for f in os.listdir(target_dir) if f.endswith('.wav')]
    print(f"Found {len(files)} total files.")

    # In this dataset, 'Robocall' in filename indicates spam.
    # Others (mostly numeric IDs) seem to be normal.
    for file in files:
        file_path = os.path.join(target_dir, file)
        label = 1 if 'robocall' in file.lower() else 0

        feat = extract_audio_features(file_path)
        if feat:
            vector = [feat[k] for k in AUDIO_FEATURE_ORDER]
            features.append(vector)
            labels.append(label)

            if len(features) % 100 == 0:
                print(f"Processed {len(features)} files...")

        # Limit dataset size for speed if needed, but here we take all
        if len(features) >= 2000:
            break

    return np.array(features), np.array(labels)

def train_audio_models():
    X, y = download_and_prepare_data()
    if len(X) == 0:
        print("No audio data found!")
        return

    print(f"Dataset labels: {np.unique(y, return_counts=True)}")

    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42, stratify=y)

    models = {
        "logistic_regression": LogisticRegression(max_iter=1000),
        "naive_bayes": GaussianNB(),
        "random_forest": RandomForestClassifier(n_estimators=100),
        "extra_trees": ExtraTreesClassifier(n_estimators=100)
    }

    best_model = None
    best_f1 = -1
    best_name = ""

    results = {}

    for name, model in models.items():
        model.fit(X_train, y_train)
        y_pred = model.predict(X_test)
        f1 = f1_score(y_test, y_pred, zero_division=0)
        acc = accuracy_score(y_test, y_pred)
        results[name] = {"f1": f1, "accuracy": acc}
        print(f"Model {name}: F1={f1:.4f}, Acc={acc:.4f}")

        if f1 > best_f1:
            best_f1 = f1
            best_model = model
            best_name = name

    print(f"Best Audio Model: {best_name} with F1: {best_f1}")

    ARTIFACTS_DIR.mkdir(parents=True, exist_ok=True)
    with open(AUDIO_MODEL_PATH, 'wb') as f:
        pickle.dump({
            "model_name": best_name,
            "model": best_model,
            "features": AUDIO_FEATURE_ORDER,
            "results": results
        }, f)
    print(f"Saved audio model to {AUDIO_MODEL_PATH}")

if __name__ == "__main__":
    train_audio_models()

import pickle
import os
import numpy as np
from pathlib import Path
from .audio_processor import extract_audio_features, AUDIO_FEATURE_ORDER

ARTIFACTS_DIR = Path(__file__).resolve().parent.parent / "artifacts"
AUDIO_MODEL_PATH = ARTIFACTS_DIR / "audio_spam_model.pkl"

class AudioModelService:
    def __init__(self):
        self.model = None
        self.model_name = "None"
        self.is_loaded = False
        self.load_model()

    def load_model(self):
        if AUDIO_MODEL_PATH.exists():
            try:
                with open(AUDIO_MODEL_PATH, 'rb') as f:
                    data = pickle.load(f)
                    self.model = data['model']
                    self.model_name = data['model_name']
                    self.is_loaded = True
                print(f"Loaded audio model: {self.model_name}")
            except Exception as e:
                print(f"Error loading audio model: {e}")

    def predict(self, audio_file_path: str):
        if not self.is_loaded:
            return "unknown", 0.0, {}

        features_dict = extract_audio_features(audio_file_path)
        if not features_dict:
            return "error", 0.0, {}

        vector = [features_dict[k] for k in AUDIO_FEATURE_ORDER]
        X = np.array([vector])

        # Some models don't have predict_proba
        if hasattr(self.model, "predict_proba"):
            probs = self.model.predict_proba(X)[0]
            confidence = float(np.max(probs))
            label_idx = np.argmax(probs)
            label = "spam" if label_idx == 1 else "safe"
        else:
            label_idx = self.model.predict(X)[0]
            label = "spam" if label_idx == 1 else "safe"
            confidence = 1.0

        return label, confidence, features_dict

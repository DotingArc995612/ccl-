import librosa
import numpy as np
import os

def extract_audio_features(file_path):
    try:
        y, sr = librosa.load(file_path, duration=30)

        # MFCCs
        mfccs = librosa.feature.mfcc(y=y, sr=sr, n_mfcc=13)
        mfccs_mean = np.mean(mfccs, axis=1)

        # Spectral Centroid
        spectral_centroid = librosa.feature.spectral_centroid(y=y, sr=sr)
        centroid_mean = np.mean(spectral_centroid)

        # Zero Crossing Rate
        zcr = librosa.feature.zero_crossing_rate(y)
        zcr_mean = np.mean(zcr)

        # RMS Energy
        rms = librosa.feature.rms(y=y)
        rms_mean = np.mean(rms)

        return {
            "mfcc_1": float(mfccs_mean[0]),
            "mfcc_2": float(mfccs_mean[1]),
            "mfcc_3": float(mfccs_mean[2]),
            "spectral_centroid": float(centroid_mean),
            "zcr": float(zcr_mean),
            "rms_energy": float(rms_mean)
        }
    except Exception as e:
        print(f"Error processing {file_path}: {e}")
        return None

AUDIO_FEATURE_ORDER = [
    "mfcc_1", "mfcc_2", "mfcc_3", "spectral_centroid", "zcr", "rms_energy"
]

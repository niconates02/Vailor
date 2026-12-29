"""Synthesises the thrumhorn's voice from scratch. Needs numpy and soundfile.
Run from mods/wilds: python art/make_sounds.py"""
from pathlib import Path
import numpy as np
import soundfile as sf

OUT = Path(__file__).parent.parent / "src/main/resources/assets/vailor_wilds/sounds/entity/thrumhorn"
RATE = 44100
rng = np.random.default_rng(26)


def voice(seconds, pitch, harmonics, attack, release, breath=0.02, flutter=0.0, flutter_hz=7.0):
    """pitch: list of frequencies glided through over the sound."""
    t = np.arange(int(seconds * RATE)) / RATE
    freq = np.interp(t / seconds, np.linspace(0, 1, len(pitch)), pitch)
    phase = 2 * np.pi * np.cumsum(freq) / RATE
    wave = sum(a * np.sin((i + 1) * phase + i) for i, a in enumerate(harmonics))
    noise = np.convolve(rng.standard_normal(len(t)), np.ones(24) / 24, "same")
    wave = wave * (1 - flutter + flutter * np.sin(2 * np.pi * flutter_hz * t)) + breath * noise * 5
    envelope = np.minimum(1, t / attack) * np.minimum(1, (seconds - t) / release)
    return wave * envelope


def save(name, wave, peak):
    wave = np.tanh(wave / np.max(np.abs(wave)) * 1.3)
    wave = wave / np.max(np.abs(wave)) * peak
    with sf.SoundFile(OUT / f"{name}.ogg", "w", RATE, 1, format="OGG", subtype="VORBIS") as f:
        for i in range(0, len(wave), 4096):
            f.write(wave[i:i + 4096].astype("float32"))


if __name__ == "__main__":
    hum = [1, 0.55, 0.3, 0.08, 0.12]
    save("hum1", voice(2.4, [98, 104, 102, 96], hum, 0.5, 0.9, flutter=0.2, flutter_hz=5), 0.5)
    save("hum2", voice(2.9, [88, 92, 110, 108], hum, 0.6, 1.0, flutter=0.25, flutter_hz=4), 0.5)
    save("hum3", voice(1.8, [116, 110, 98], hum, 0.35, 0.8, flutter=0.15, flutter_hz=6), 0.5)
    blare = [0.6, 1, 0.8, 0.6, 0.5, 0.35, 0.25, 0.2]
    save("alarm", voice(0.9, [150, 235, 225, 170], blare, 0.03, 0.35, 0.05, 0.25, 24), 0.8)
    save("hurt", voice(0.4, [230, 190, 140], blare, 0.01, 0.2, 0.08, 0.3, 31), 0.7)
    save("death", voice(1.5, [190, 150, 105, 62], blare[:5], 0.02, 0.9, 0.06, 0.3, 14), 0.7)

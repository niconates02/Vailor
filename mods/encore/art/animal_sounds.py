"""Synthesises the voices of the real animals of the votes. Needs numpy and soundfile: python animal_sounds.py"""
import numpy as np
import soundfile as sf

from canvas import ART

RATE = 44100
SOUNDS = ART.parent / "src/main/resources/assets/vailor_encore/sounds/entity"
GRUFF = [1, 0.8, 0.7, 0.5, 0.4, 0.25]
BRASS = [0.5, 0.8, 1, 0.9, 0.8, 0.65]
rng = np.random.default_rng(7)


def voice(seconds, pitch, harmonics, attack, release, breath=0.02, flutter=0.0, flutter_hz=7.0):
    """pitch: frequencies it glides through over the sound."""
    t = np.arange(int(seconds * RATE)) / RATE
    phase = 2 * np.pi * np.cumsum(np.interp(t / seconds, np.linspace(0, 1, len(pitch)), pitch)) / RATE
    wave = sum(loud * np.sin((i + 1) * phase + i) for i, loud in enumerate(harmonics))
    hiss = np.convolve(rng.standard_normal(len(t)), np.ones(24) / 24, "same")
    wave = wave * (1 - flutter + flutter * np.sin(2 * np.pi * flutter_hz * t)) + breath * hiss * 5
    return wave * np.minimum(1, t / attack) * np.minimum(1, (seconds - t) / release)


def noise(seconds, smooth, attack, release, rough=0.0, rough_hz=30):
    """Breath or hiss. smooth: samples averaged, so more is duller."""
    t = np.arange(int(seconds * RATE)) / RATE
    wave = np.convolve(rng.standard_normal(len(t)), np.ones(smooth) / smooth, "same")
    wave = wave - np.convolve(wave, np.ones(smooth * 12) / (smooth * 12), "same")
    wave *= 1 - rough + rough * np.sin(2 * np.pi * rough_hz * t)
    return wave / np.max(np.abs(wave)) * np.minimum(1, t / attack) * np.minimum(1, (seconds - t) / release)


def snap(at, seconds, weight=1.0):
    """Something hard closing: a dull knock with a click on top."""
    t = np.arange(int(seconds * RATE)) / RATE
    after = np.maximum(0, t - at)
    knock = np.sin(2 * np.pi * (70 + 130 * np.exp(-after * 40)) * after) * np.exp(-after * 26)
    return (t >= at) * (knock * weight + rng.standard_normal(len(t)) * np.exp(-after * 160) * 0.7)


def together(*waves):
    out = np.zeros(max(map(len, waves)))
    for wave in waves:
        out[:len(wave)] += wave
    return out


def in_turn(pause, waves):
    return np.concatenate([np.pad(wave, (0, int(pause * RATE))) for wave in waves])


def save(animal, name, wave, peak):
    wave = np.tanh(wave / np.max(np.abs(wave)) * 1.3)
    wave = wave / np.max(np.abs(wave)) * peak
    (SOUNDS / animal).mkdir(parents=True, exist_ok=True)
    with sf.SoundFile(SOUNDS / animal / f"{name}.ogg", "w", RATE, 1, format="OGG", subtype="VORBIS") as file:
        for i in range(0, len(wave), 4096):
            file.write(wave[i:i + 4096].astype("float32"))


def penguin():
    for i, pitch in enumerate(([210, 260, 230], [190, 250, 280], [240, 220])):
        save("penguin", f"bray{i + 1}", in_turn(0.05, [voice(0.16 + 0.05 * n, pitch, GRUFF, 0.02, 0.06, 0.1, 0.6, 52) for n in range(3)]), 0.4)
    for i in range(2):
        save("penguin", f"cheep{i + 1}", in_turn(0.08, [voice(0.12, [2300 + 200 * i, 3000, 2600], [1, 0.2], 0.01, 0.06) for _ in range(2 + i)]), 0.3)
    save("penguin", "hurt", voice(0.3, [380, 260], GRUFF, 0.01, 0.15, 0.1, 0.6, 60), 0.5)
    save("penguin", "death", voice(0.7, [300, 200, 130], GRUFF, 0.02, 0.4, 0.1, 0.6, 40), 0.5)


def ostrich():
    boom = [voice(0.36, [92, 104, 82], [1, 0.3, 0.1], 0.08, 0.2) for _ in range(3)]
    save("ostrich", "boom", in_turn(0.06, boom), 0.6)
    save("ostrich", "hiss", noise(1.0, 3, 0.08, 0.5, 0.2, 27), 0.5)
    save("ostrich", "hurt", voice(0.4, [340, 280, 190], BRASS, 0.01, 0.2, 0.15, 0.4, 41), 0.6)
    save("ostrich", "death", voice(1.2, [300, 220, 130, 80], BRASS, 0.02, 0.8, 0.12, 0.4, 23), 0.6)


def vulture():
    save("vulture", "hiss", noise(0.8, 4, 0.05, 0.4, 0.5, 31), 0.4)
    save("vulture", "hurt", voice(0.35, [480, 390, 300], BRASS[:5], 0.01, 0.2, 0.25, 0.5, 52), 0.55)
    save("vulture", "death", voice(0.9, [420, 300, 200, 130], BRASS[:5], 0.02, 0.6, 0.2, 0.5, 30), 0.55)


def crab():
    for i in range(3):
        clicks = [snap(0.03 + 0.07 * n + 0.02 * (n * i % 2), 0.5, 0.2 + 0.2 * (n % 2)) for n in range(3 + i)]
        save("crab", f"click{i + 1}", together(*clicks), 0.3)
    save("crab", "pinch", together(snap(0.01, 0.35, 0.5), 0.7 * snap(0.06, 0.35, 0.3)), 0.5)
    save("crab", "hurt", together(snap(0.01, 0.3), 0.5 * noise(0.15, 5, 0.01, 0.1, 0.5, 60)), 0.5)
    save("crab", "death", together(*[snap(0.02 + 0.09 * n, 0.6, 1 - 0.2 * n) for n in range(4)]), 0.5)


if __name__ == "__main__":
    penguin()
    ostrich()
    vulture()
    crab()

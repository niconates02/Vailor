"""Synthesises the voices of the animals. Needs numpy and soundfile.
Run from mods/wilds: python art/animal_sounds.py"""
import numpy as np
import make_sounds as ms

RATE, rng = ms.RATE, np.random.default_rng(7)
ROOT = ms.OUT.parent


def noise(seconds, smooth, attack, release, rough=0.0, rough_hz=30):
    """Breath, hiss or splash. smooth: samples averaged, so more is duller."""
    t = np.arange(int(seconds * RATE)) / RATE
    raw = rng.standard_normal(len(t))
    wave = np.convolve(raw, np.ones(smooth) / smooth, "same")
    wave = wave - np.convolve(wave, np.ones(smooth * 12) / (smooth * 12), "same")
    wave *= 1 - rough + rough * np.sin(2 * np.pi * rough_hz * t)
    return wave / np.max(np.abs(wave)) * np.minimum(1, t / attack) * np.minimum(1, (seconds - t) / release)


def snap(at, seconds, weight=1.0):
    """Jaws closing: a dull knock with a click on top."""
    t = np.arange(int(seconds * RATE)) / RATE
    after = np.maximum(0, t - at)
    on = t >= at
    knock = np.sin(2 * np.pi * (70 + 130 * np.exp(-after * 40)) * after) * np.exp(-after * 26)
    click = rng.standard_normal(len(t)) * np.exp(-after * 160)
    return on * (knock * weight + click * 0.7)


def add(*waves):
    out = np.zeros(max(map(len, waves)))
    for wave in waves:
        out[:len(wave)] += wave
    return out


def save(animal, name, wave, peak):
    ms.OUT = ROOT / animal
    ms.OUT.mkdir(parents=True, exist_ok=True)
    ms.save(name, wave, peak)


if __name__ == "__main__":
    growl = [1, 0.8, 0.6, 0.45, 0.35, 0.25, 0.2, 0.12]
    for i, pitch in enumerate(([46, 58, 56, 44], [42, 50, 54, 40])):
        save("alligator", f"bellow{i + 1}", add(
            ms.voice(2.2 + 0.4 * i, pitch, growl, 0.3, 0.9, 0.03, 0.45, 19 - 3 * i)), 0.6)
    save("alligator", "hiss", noise(1.3, 3, 0.15, 0.6, 0.15, 23), 0.45)
    save("alligator", "bite", add(snap(0.05, 0.4), 0.35 * noise(0.12, 4, 0.02, 0.06)), 0.8)
    save("alligator", "hurt", ms.voice(0.45, [120, 92, 60], growl, 0.01, 0.25, 0.12, 0.5, 37), 0.7)
    save("alligator", "death", ms.voice(1.6, [96, 78, 52, 32], growl, 0.03, 1.0, 0.1, 0.5, 21), 0.7)
    save("shark", "bite", add(snap(0.08, 0.5, 1.2), 0.5 * noise(0.45, 14, 0.03, 0.35)), 0.8)
    save("shark", "hurt", add(noise(0.4, 18, 0.01, 0.3), 0.5 * snap(0.0, 0.3)), 0.6)
    save("shark", "death", noise(1.3, 26, 0.02, 1.0, 0.4, 9), 0.6)

    # The sea. Orcas whistle and squeal over a rattle of clicks; the whale moans in long slides.
    reed = [1, 0.5, 0.35, 0.2, 0.12]
    for i, pitch in enumerate(([620, 980, 1240, 760], [900, 700, 1100, 1420], [540, 1300, 1180])):
        save("orca", f"call{i + 1}", add(ms.voice(0.9 + 0.2 * i, pitch, reed, 0.05, 0.3, 0.02, 0.15, 38 + 9 * i),
                                         0.3 * noise(0.5, 2, 0.01, 0.2, 1.0, 45)), 0.45)
    save("orca", "hurt", ms.voice(0.5, [1500, 900, 1250], reed, 0.01, 0.25, 0.05, 0.4, 60), 0.55)
    save("orca", "death", ms.voice(1.5, [1100, 700, 420, 260], reed, 0.03, 0.9, 0.05, 0.3, 30), 0.55)
    moan = [1, 0.35, 0.22, 0.1, 0.06]
    for i, phrases in enumerate((([92, 128, 180, 150], [210, 320, 180], [120, 84, 70]),
                                 ([140, 110, 230, 260], [96, 90, 130], [300, 420, 210]))):
        song = np.concatenate([np.pad(ms.voice(2.2 + 0.3 * n, p, moan, 0.5, 0.9, 0.01, 0.12, 5), (0, RATE // 3))
                               for n, p in enumerate(phrases)])
        echo = np.concatenate([np.zeros(RATE // 3), song])
        save("whale", f"song{i + 1}", add(song, 0.35 * echo), 0.7)
    save("whale", "blow", noise(1.6, 6, 0.05, 1.3, 0.1, 11), 0.6)
    save("whale", "hurt", ms.voice(1.2, [170, 120, 96], moan, 0.05, 0.6, 0.04, 0.3, 16), 0.7)
    save("whale", "death", ms.voice(3.0, [150, 110, 70, 44], moan, 0.1, 1.8, 0.04, 0.2, 7), 0.7)
    gruff = [1, 0.8, 0.7, 0.5, 0.4, 0.25]
    for i, count in enumerate((1, 2, 3)):
        barks = [np.pad(ms.voice(0.28, [260 + 20 * n, 330, 210], gruff, 0.01, 0.16, 0.12, 0.35, 34), (0, RATE // 14)) for n in range(count)]
        save("seal", f"bark{i + 1}", np.concatenate(barks), 0.5)
    save("seal", "hurt", ms.voice(0.4, [420, 300], gruff, 0.01, 0.2, 0.15, 0.4, 40), 0.55)
    save("seal", "death", ms.voice(1.0, [330, 240, 130], gruff, 0.02, 0.6, 0.15, 0.4, 25), 0.55)
    save("stingray", "sting", add(noise(0.3, 3, 0.005, 0.2, 0.2, 20), snap(0.03, 0.3)), 0.5)
    for i, pitch in enumerate(([95, 120, 84], [80, 104, 90], [110, 88])):
        save("walrus", f"grunt{i + 1}", ms.voice(0.6 + 0.15 * i, pitch, gruff, 0.04, 0.3, 0.15, 0.6, 22), 0.5)
    for i, pitch in enumerate(([110, 190, 170, 100], [100, 160, 200, 120])):
        save("walrus", f"bellow{i + 1}", ms.voice(1.5, pitch, gruff, 0.08, 0.6, 0.18, 0.7, 27), 0.75)
    save("walrus", "hurt", ms.voice(0.5, [170, 110], gruff, 0.01, 0.25, 0.15, 0.6, 30), 0.6)
    save("walrus", "death", ms.voice(1.6, [160, 110, 60], gruff, 0.04, 1.0, 0.15, 0.6, 18), 0.6)

    # The sperm whale only clicks, ever faster. Narwhals chirp in short slides over a purr.
    for i, (count, first, last) in enumerate(((9, 0.34, 0.14), (7, 0.42, 0.22), (14, 0.2, 0.06))):
        gaps = np.linspace(first, last, count)
        save("sperm_whale", f"click{i + 1}", np.concatenate(
            [np.pad(snap(0.0, 0.03, 0.7), (0, int(RATE * gap))) for gap in gaps]), 0.6)
    save("sperm_whale", "hurt", ms.voice(1.0, [130, 96, 80], moan, 0.03, 0.5, 0.06, 0.4, 24), 0.7)
    save("sperm_whale", "death", ms.voice(2.8, [120, 84, 52, 36], moan, 0.1, 1.7, 0.05, 0.3, 9), 0.7)
    for i, pitch in enumerate(([900, 1350, 1100], [1250, 820, 980], [760, 1120, 1480])):
        save("narwhal", f"chirp{i + 1}", add(ms.voice(0.5 + 0.1 * i, pitch, reed, 0.03, 0.2, 0.02, 0.2, 52),
                                             0.25 * noise(0.45, 2, 0.02, 0.2, 1.0, 38)), 0.4)
    save("narwhal", "hurt", ms.voice(0.4, [1300, 860], reed, 0.01, 0.2, 0.05, 0.4, 55), 0.5)
    save("narwhal", "death", ms.voice(1.2, [980, 640, 380], reed, 0.03, 0.7, 0.05, 0.3, 28), 0.5)

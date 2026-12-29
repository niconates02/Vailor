"""Synthesises the voices of the jungle animals. Needs numpy and soundfile.
Run from mods/wilds: python art/jungle_sounds.py"""
import numpy as np
import make_sounds as ms
from animal_sounds import RATE, add, noise, save

THROAT = [1, 0.8, 0.6, 0.45, 0.35, 0.25, 0.2, 0.12]
CLEAR = [1, 0.4, 0.15]


def after(gap, wave):
    return np.concatenate([np.zeros(int(gap * RATE)), wave])


def calls(count, gap, make):
    """The same call several times, each a little different."""
    return add(*[after(i * gap, make(i)) for i in range(count)])


def thump(pitch):
    t = np.arange(int(0.16 * RATE)) / RATE
    return np.sin(2 * np.pi * pitch * (1 + 0.6 * np.exp(-t * 60)) * t) * np.exp(-t * 34)


if __name__ == "__main__":
    # Monkeys: short rising whoops, a shriek when they get away with something.
    for n in (1, 2):
        save("monkey", f"chatter{n}", calls(4 + n, 0.13, lambda i: ms.voice(
            0.11, [520 + 60 * i * n, 900 + 70 * i, 640], CLEAR, 0.01, 0.05, 0.03)), 0.5)
    save("monkey", "snatch", calls(3, 0.16, lambda i: ms.voice(0.15, [900, 1500 - 90 * i, 1100], CLEAR, 0.01, 0.06, 0.05, 0.3, 40)), 0.6)
    save("monkey", "hurt", ms.voice(0.28, [1300, 1650, 900], CLEAR, 0.01, 0.12, 0.08, 0.4, 45), 0.6)
    save("monkey", "death", ms.voice(0.8, [1200, 900, 480], CLEAR, 0.01, 0.4, 0.06, 0.35, 28), 0.6)

    # Macaws: harsh, rough screams.
    rough = [0.7, 1, 0.9, 0.7, 0.6, 0.4, 0.3]
    for n in (1, 2):
        save("macaw", f"squawk{n}", calls(n, 0.34, lambda i: ms.voice(0.3, [620, 780, 540], rough, 0.02, 0.1, 0.12, 0.45, 70)), 0.5)
    save("macaw", "alarm", calls(3, 0.13, lambda i: ms.voice(0.11, [900, 1100, 800], rough, 0.005, 0.04, 0.1, 0.4, 90)), 0.6)
    save("macaw", "hurt", ms.voice(0.25, [1000, 1250, 700], rough, 0.005, 0.1, 0.14, 0.5, 80), 0.6)
    save("macaw", "death", ms.voice(0.7, [900, 640, 320], rough, 0.01, 0.35, 0.12, 0.5, 48), 0.6)

    # Toucans croak like frogs.
    for n in (1, 2):
        save("toucan", f"croak{n}", calls(3 + n, 0.22, lambda i: ms.voice(0.16, [330, 420 + 20 * n, 300], THROAT[:5], 0.015, 0.07, 0.03, 0.55, 55)), 0.5)
    save("toucan", "hurt", ms.voice(0.25, [560, 700, 380], THROAT[:5], 0.01, 0.1, 0.05, 0.5, 60), 0.6)
    save("toucan", "death", ms.voice(0.7, [520, 380, 190], THROAT[:5], 0.01, 0.35, 0.05, 0.5, 40), 0.6)

    # Tiger.
    save("tiger", "growl", add(ms.voice(1.6, [62, 74, 70, 52], THROAT, 0.25, 0.6, 0.05, 0.5, 26), 0.25 * noise(1.6, 9, 0.3, 0.6, 0.4, 26)), 0.6)
    save("tiger", "roar", add(ms.voice(1.4, [105, 170, 150, 80], THROAT, 0.05, 0.6, 0.12, 0.45, 33), 0.5 * noise(1.3, 6, 0.05, 0.7, 0.3, 33)), 0.85)
    for n in (1, 2):
        save("tiger", f"chuff{n}", calls(3, 0.12, lambda i: noise(0.1, 12 + 4 * n, 0.02, 0.05)), 0.35)
    save("tiger", "hurt", ms.voice(0.45, [190, 240, 130], THROAT, 0.01, 0.2, 0.12, 0.5, 38), 0.7)
    save("tiger", "death", ms.voice(1.5, [170, 120, 74, 46], THROAT, 0.03, 0.9, 0.1, 0.5, 24), 0.7)

    # Gorilla: cupped hands on a barrel chest.
    save("gorilla", "chest_beat", calls(6, 0.11, lambda i: thump(118 if i % 2 else 132)), 0.8)
    save("gorilla", "roar", add(ms.voice(0.9, [120, 210, 180, 110], THROAT, 0.03, 0.35, 0.1, 0.4, 36), 0.3 * noise(0.9, 8, 0.03, 0.4)), 0.8)
    for n in (1, 2):
        save("gorilla", f"grunt{n}", calls(n + 1, 0.3, lambda i: ms.voice(0.22, [84, 100, 76], THROAT, 0.03, 0.1, 0.06, 0.3, 30)), 0.45)
    save("gorilla", "hurt", ms.voice(0.4, [170, 230, 120], THROAT, 0.01, 0.2, 0.1, 0.45, 34), 0.7)
    save("gorilla", "death", ms.voice(1.4, [150, 110, 70, 42], THROAT, 0.03, 0.8, 0.08, 0.4, 20), 0.7)

    # Anaconda.
    for n in (1, 2):
        save("anaconda", f"hiss{n}", noise(1.1 + 0.4 * n, 2, 0.2, 0.7, 0.1, 13), 0.4)
    save("anaconda", "squeeze", add(noise(0.7, 20, 0.1, 0.4, 0.6, 14), 0.4 * ms.voice(0.6, [70, 58, 50], THROAT[:4], 0.08, 0.3, 0.02, 0.6, 17)), 0.6)
    save("anaconda", "hurt", noise(0.3, 2, 0.01, 0.2, 0.3, 30), 0.5)
    save("anaconda", "death", noise(1.2, 3, 0.02, 0.9, 0.3, 11), 0.5)

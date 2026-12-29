"""Synthesises the voices of the pets. Needs numpy and soundfile. Run from mods/wilds: python art/pets_sounds.py"""
import numpy as np
import make_sounds as ms
from animal_sounds import RATE, add, noise, save

CHEST = [1, 0.9, 0.75, 0.6, 0.5, 0.4, 0.3, 0.22, 0.15, 0.1]
CLEAR = [1, 0.4, 0.15]


def after(gap, wave):
    return np.concatenate([np.zeros(int(gap * RATE)), wave])


def bark(pitch, seconds, rough):
    """A burst of throat that jumps up and falls, with a puff of breath in front."""
    throat = ms.voice(seconds, [pitch * 0.8, pitch * 1.35, pitch, pitch * 0.7], CHEST, 0.012, seconds * 0.55, 0.12, rough, 46)
    return add(throat, 0.5 * noise(seconds * 0.6, 7, 0.008, seconds * 0.4))


def dogs():
    for breed, pitch, seconds, times, gap in (("sheepdog", 420, 0.17, 2, 0.26), ("terrier", 640, 0.11, 3, 0.17), ("mountain_dog", 190, 0.27, 2, 0.42)):
        for n in (1, 2):
            save(breed, f"bark{n}", add(*[after(i * gap, bark(pitch * (1 + 0.05 * n - 0.04 * i), seconds, 0.3)) for i in range(times - n + 1)]), 0.6)
        save(breed, "hurt", ms.voice(0.3, [pitch * 1.6, pitch * 2.3, pitch * 1.4], CLEAR, 0.01, 0.16, 0.05, 0.2, 30), 0.55)
        save(breed, "death", ms.voice(1.0, [pitch * 1.7, pitch * 1.3, pitch * 0.7], CLEAR, 0.02, 0.5, 0.05, 0.25, 16), 0.5)
    # A hound does not bark, it sings.
    for n, tune in ((1, [250, 390, 410, 400, 330]), (2, [270, 360, 440, 430, 420, 300])):
        save("hound", f"bark{n}", ms.voice(1.1 + 0.3 * n, tune, CHEST, 0.05, 0.4, 0.05, 0.12, 6), 0.6)
    save("hound", "hurt", ms.voice(0.32, [600, 900, 520], CLEAR, 0.01, 0.16, 0.05, 0.2, 30), 0.55)
    save("hound", "death", ms.voice(1.1, [560, 420, 230], CLEAR, 0.02, 0.5, 0.05, 0.25, 14), 0.5)
    for n in (1, 2):
        save("dog", f"whine{n}", ms.voice(0.55, [900, 1150 + 90 * n, 820], CLEAR, 0.08, 0.2, 0.03, 0.15, 9), 0.3)
        save("dog", f"pant{n}", add(*[after(i * (0.24 - 0.03 * n), noise(0.17, 9, 0.05, 0.1)) for i in range(5)]), 0.2)


def small_ones():
    # A ferret's dook: a run of soft low clucks.
    for n in (1, 2):
        save("ferret", f"chuckle{n}", add(*[after(i * 0.085, ms.voice(0.07, [300 + 40 * n, 420 + 30 * (i % 3), 280], CLEAR, 0.01, 0.04, 0.06)) for i in range(4 + n)]), 0.4)
    save("ferret", "hurt", ms.voice(0.25, [1100, 1500, 900], CLEAR, 0.01, 0.1, 0.12, 0.4, 50), 0.5)
    save("ferret", "death", ms.voice(0.7, [1100, 800, 420], CLEAR, 0.01, 0.35, 0.1, 0.3, 26), 0.5)
    for n in (1, 2):
        save("hedgehog", f"snuffle{n}", add(*[after(i * 0.13, noise(0.09, 5 + n, 0.02, 0.05, 0.4, 38)) for i in range(3 + n)]), 0.3)
    save("hedgehog", "huff", noise(0.35, 6, 0.01, 0.28, 0.5, 60), 0.45)
    save("hedgehog", "hurt", ms.voice(0.22, [900, 1200, 760], CLEAR, 0.01, 0.1, 0.16, 0.4, 44), 0.5)
    save("hedgehog", "death", ms.voice(0.6, [900, 620, 340], CLEAR, 0.01, 0.3, 0.14, 0.3, 24), 0.5)


if __name__ == "__main__":
    dogs()
    small_ones()

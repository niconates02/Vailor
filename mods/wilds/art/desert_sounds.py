"""Synthesises the voices of the desert animals and small life. Needs numpy and soundfile.
Run from mods/wilds: python art/desert_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import CLEAR, after


def ticks(count, every, weight=0.6):
    """Hard little shells knocking together."""
    return add(*[after(every * n, weight * snap(0.004, 0.05, 0.8)) for n in range(count)])


def hiss(seconds, smooth=2):
    return noise(seconds, smooth, 0.03, seconds * 0.5)


if __name__ == "__main__":
    save("scorpion", "click", ticks(5, 0.07), 0.4)
    save("scorpion", "sting", add(snap(0.01, 0.12, 1.2), 0.3 * hiss(0.15)), 0.5)
    save("scorpion", "hurt", add(ticks(3, 0.04), 0.3 * hiss(0.2)), 0.45)
    save("scorpion", "death", add(ticks(9, 0.09), 0.3 * hiss(0.7)), 0.45)
    save("rattlesnake", "rattle1", noise(1.1, 2, 0.06, 0.2, 0.85, 48), 0.6)
    save("rattlesnake", "rattle2", noise(1.1, 2, 0.06, 0.2, 0.85, 54), 0.6)
    save("rattlesnake", "bite", add(snap(0.05, 0.2, 1.2), 0.5 * hiss(0.25)), 0.6)
    save("rattlesnake", "hurt", hiss(0.45), 0.5)
    save("rattlesnake", "death", hiss(1.1, 3), 0.5)

    def coos(pitch, count):
        """Each lower than the one before."""
        return add(*[after(0.42 * n, ms.voice(0.32, [pitch * (1 - 0.07 * n), pitch * (0.9 - 0.07 * n)], CLEAR, 0.04, 0.14, 0.03)) for n in range(count)])
    save("roadrunner", "coo1", coos(470, 5), 0.4)
    save("roadrunner", "coo2", coos(430, 3), 0.4)
    save("roadrunner", "hurt", add(ms.voice(0.25, [700, 900, 520], CLEAR, 0.01, 0.12, 0.12, 0.5, 60), 0.6 * ticks(3, 0.05)), 0.5)
    save("roadrunner", "death", ms.voice(0.9, [640, 520, 360, 240], CLEAR, 0.02, 0.5, 0.12, 0.4, 36), 0.5)

    save("lizard", "snap", add(snap(0.01, 0.1, 0.9), 0.25 * hiss(0.12)), 0.45)
    save("lizard", "hurt", ms.voice(0.18, [1500, 1900, 1200], CLEAR, 0.01, 0.1, 0.12, 0.4, 70), 0.35)
    save("lizard", "death", ms.voice(0.45, [1400, 1000, 600], CLEAR, 0.01, 0.3, 0.12, 0.4, 50), 0.35)

    save("snail", "hurt", 0.6 * noise(0.2, 12, 0.01, 0.15), 0.35)
    save("snail", "death", add(snap(0.01, 0.12, 0.9), 0.5 * noise(0.35, 12, 0.02, 0.25)), 0.4)
    for i, hum in enumerate((150, 175)):
        save("beetle", f"fly{i + 1}", ms.voice(1.3, [hum * 0.8, hum, hum * 1.05, hum * 0.9], [1, 0.7, 0.5, 0.4], 0.1, 0.4, 0.12, 0.5, 38), 0.3)
    save("beetle", "hurt", ticks(3, 0.03), 0.35)
    save("beetle", "death", ticks(6, 0.06), 0.35)

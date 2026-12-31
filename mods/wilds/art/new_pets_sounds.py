"""Synthesises the voices of budgie and cockatiel, and the thump of a rabbit. Needs numpy and soundfile. Run from mods/wilds: python art/new_pets_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save
from pets_sounds import CLEAR, after


def cries(animal, pitch):
    save(animal, "hurt", ms.voice(0.14, [pitch, pitch * 1.4, pitch * 0.9], CLEAR, 0.006, 0.07, 0.06, 0.4, 60), 0.4)
    save(animal, "death", ms.voice(0.45, [pitch * 1.2, pitch * 0.9, pitch * 0.55], CLEAR, 0.01, 0.25, 0.06, 0.3, 34), 0.4)


def main():
    # A budgie babbles: short notes up and down.
    for n, notes in enumerate(((0, 3, 1), (2, 0, 4, 1, 3), (1, 1, 5, 2)), 1):
        save("budgie", f"chirp{n}", add(*[after(i * 0.095, ms.voice(0.07, [2300 + 170 * k, 2800 + 190 * k, 2200 + 120 * k], CLEAR, 0.006, 0.035, 0.04, 0.3, 70))
             for i, k in enumerate(notes)]), 0.32)
    # A cockatiel calls in two long rising notes.
    for n in (1, 2):
        save("cockatiel", f"chirp{n}", add(ms.voice(0.16, [1500, 1950 + 90 * n], CLEAR, 0.012, 0.06, 0.03),
             after(0.2, ms.voice(0.24, [1650, 2300 + 120 * n, 2050], CLEAR, 0.015, 0.1, 0.03))), 0.38)
    # One plain note, F sharp like the middle of a note block, so that it can be played at any pitch.
    save("cockatiel", "whistle", ms.voice(0.28, [1470, 1480, 1480], CLEAR, 0.02, 0.12, 0.02), 0.5)
    cries("budgie", 2300)
    cries("cockatiel", 1700)
    for n in (1, 2):
        save("pet_rabbit", f"thump{n}", noise(0.14, 14 + 4 * n, 0.003, 0.09), 0.6)


if __name__ == "__main__":
    main()

"""Synthesises the voices of the pets of house and garden. Needs numpy and soundfile. Run from mods/wilds: python art/home_pets_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save
from pets_sounds import CLEAR, after


def cries(animal, pitch, loud=0.5):
    save(animal, "hurt", ms.voice(0.2, [pitch * 0.9, pitch * 1.35, pitch * 0.8], CLEAR, 0.01, 0.1, 0.1, 0.35, 44), loud)
    save(animal, "death", ms.voice(0.65, [pitch * 1.1, pitch * 0.8, pitch * 0.45], CLEAR, 0.01, 0.32, 0.1, 0.3, 24), loud)


def main():
    for n in (1, 2):
        # A huff, then the red panda's high twitter.
        save("red_panda", f"huff{n}", add(noise(0.22, 6, 0.01, 0.16, 0.4, 50),
             *[after(0.25 + i * 0.11, ms.voice(0.08, [900 + 80 * n, 1150, 950], CLEAR, 0.01, 0.05, 0.05)) for i in range(1 + n)]), 0.4)
        save("fennec", f"yip{n}", add(*[after(i * 0.15, ms.voice(0.1, [1000, 1750 + 120 * n, 1200], CLEAR, 0.01, 0.05, 0.08, 0.2, 40)) for i in range(n + 1)]), 0.45)
        save("tortoise", f"hiss{n}", noise(0.5 + 0.15 * n, 5, 0.06, 0.35), 0.3)
        save("chameleon", f"hiss{n}", noise(0.3 + 0.1 * n, 9, 0.03, 0.2, 0.3, 24), 0.22)
        save("gecko", f"chirp{n}", add(*[after(i * 0.12, ms.voice(0.06, [1900, 2500 + 150 * n, 1500], CLEAR, 0.004, 0.03, 0.12, 0.5, 90)) for i in range(2 + n)]), 0.35)
        # The guinea pig's whistle climbs, again and again.
        save("guinea_pig", f"squeak{n}", add(*[after(i * 0.24, ms.voice(0.2, [900, 1300, 2100 + 120 * n], CLEAR, 0.03, 0.05, 0.03)) for i in range(1 + n)]), 0.42)
        save("hamster", f"squeak{n}", add(*[after(i * 0.13, ms.voice(0.07, [2300, 2900 + 150 * n, 2500], CLEAR, 0.008, 0.04, 0.03)) for i in range(1 + n)]), 0.3)
    save("tortoise", "dig", add(*[after(i * 0.2, noise(0.18, 3, 0.02, 0.12, 0.5, 30)) for i in range(4)]), 0.45)
    save("hamster", "hide", add(*[after(i * 0.07, noise(0.05, 6, 0.005, 0.03)) for i in range(5)]), 0.25)
    cries("red_panda", 1000)
    cries("fennec", 1500)
    cries("tortoise", 260, 0.4)
    cries("chameleon", 700, 0.35)
    cries("gecko", 1900, 0.4)
    cries("guinea_pig", 1500)
    cries("hamster", 2300, 0.4)


if __name__ == "__main__":
    main()

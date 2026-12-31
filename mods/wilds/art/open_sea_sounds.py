"""Synthesises the voices of the manta ray, whale shark, jellyfish, octopus and the two great squids. Needs numpy and soundfile.
Run from mods/wilds: python art/open_sea_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import CLEAR, DEEP, after

if __name__ == "__main__":
    # A broad flat body falls on the water: one slap, then spray.
    for i in range(2):
        save("manta_ray", f"splash{i + 1}", add(0.8 * snap(0.01, 0.3, 1.1), noise(1.1 + 0.2 * i, 8 + 3 * i, 0.015, 0.95, 0.25, 14)), 0.6)
    save("manta_ray", "hurt", add(noise(0.35, 16, 0.01, 0.28), 0.4 * ms.voice(0.25, [210, 150, 90], DEEP, 0.01, 0.15, 0.1, 0.4, 24)), 0.5)
    save("manta_ray", "death", add(noise(1.0, 22, 0.02, 0.8, 0.35, 10), 0.4 * ms.voice(0.7, [150, 100, 60], DEEP, 0.02, 0.5, 0.1, 0.4, 16)), 0.5)

    # Water streaming into a very large mouth.
    for i in range(2):
        save("whale_shark", f"feed{i + 1}", add(noise(1.7 + 0.3 * i, 34, 0.35, 0.9, 0.35, 5), after(0.25, 0.5 * ms.voice(0.9, [58, 82, 50], DEEP, 0.2, 0.5, 0.06, 0.3, 9))), 0.55)
    save("whale_shark", "hurt", add(noise(0.5, 26, 0.01, 0.4), 0.6 * snap(0.0, 0.35, 1.2)), 0.6)
    save("whale_shark", "death", add(noise(1.8, 40, 0.03, 1.4, 0.4, 6), 0.5 * ms.voice(1.5, [90, 64, 38], DEEP, 0.05, 1.0, 0.08, 0.4, 9)), 0.6)

    # Small and wet.
    save("jellyfish", "sting", add(noise(0.22, 2, 0.004, 0.18, 0.9, 62), 0.3 * snap(0.0, 0.08, 0.1)), 0.35)
    for i in range(2):
        save("jellyfish", f"hurt{i + 1}", add(ms.voice(0.2, [240 + 40 * i, 130, 190], CLEAR, 0.005, 0.12), 0.5 * noise(0.22, 9, 0.005, 0.17)), 0.4)
    save("jellyfish", "death", add(ms.voice(0.45, [250, 140, 80], CLEAR, 0.005, 0.3), 0.6 * noise(0.5, 12, 0.01, 0.4)), 0.4)

    for i in range(2):
        save("octopus", f"hurt{i + 1}", add(ms.voice(0.28, [190 + 30 * i, 120, 160], DEEP, 0.008, 0.16, 0.08, 0.3, 30), 0.6 * noise(0.3, 10, 0.008, 0.22)), 0.45)
    save("octopus", "death", add(ms.voice(0.7, [190, 120, 64], DEEP, 0.01, 0.45, 0.08, 0.3, 20), 0.6 * noise(0.8, 14, 0.01, 0.6)), 0.45)

    # Many wet arms closing, one after the other.
    for i in range(2):
        save("giant_squid", f"wrap{i + 1}", add(noise(0.7, 10, 0.03, 0.5, 0.4, 12), *(after(0.07 * k, 0.5 * snap(0.0, 0.14, 0.4 + 0.1 * i)) for k in range(4))), 0.5)
        save("giant_squid", f"hurt{i + 1}", add(ms.voice(0.4, [150 + 24 * i, 92, 124], DEEP, 0.01, 0.24, 0.08, 0.3, 22), 0.6 * noise(0.4, 16, 0.01, 0.3)), 0.5)
    save("giant_squid", "death", add(ms.voice(1.0, [150, 94, 48], DEEP, 0.02, 0.7, 0.08, 0.3, 14), 0.6 * noise(1.1, 20, 0.02, 0.8)), 0.5)

    # A long swelling groan with clicks in it, to be heard before anything happens.
    for i in range(2):
        save("colossal_squid", f"warn{i + 1}", add(ms.voice(1.8, [52 + 6 * i, 74 + 6 * i, 58], DEEP, 0.4, 0.8, 0.1, 0.45, 11), 0.35 * noise(1.8, 34, 0.5, 1.0, 0.3, 8), *(after(0.3 + 0.13 * k, 0.3 * snap(0.0, 0.05, 0.1)) for k in range(8))), 0.65)
        save("colossal_squid", f"hurt{i + 1}", add(ms.voice(0.5, [104 + 16 * i, 66, 88], DEEP, 0.01, 0.3, 0.08, 0.35, 16), 0.6 * noise(0.5, 24, 0.01, 0.35)), 0.55)
    save("colossal_squid", "grab", add(noise(0.6, 14, 0.01, 0.4, 0.4, 12), 0.8 * snap(0.0, 0.3, 1.1), after(0.12, 0.5 * snap(0.0, 0.2, 0.6))), 0.6)
    save("colossal_squid", "death", add(ms.voice(1.6, [104, 66, 34], DEEP, 0.03, 1.1, 0.08, 0.4, 10), 0.6 * noise(1.7, 30, 0.03, 1.2, 0.4, 6)), 0.6)

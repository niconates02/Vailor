"""Synthesises the voices of the animals of the coast. Needs numpy and soundfile.
Run from mods/wilds: python art/coast_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import BRASS, CLEAR, DEEP, after

if __name__ == "__main__":
    # A sea otter squeals like a small child, and its shell clacks on a stone.
    for i, pitch in enumerate(([880, 1240, 1060], [980, 1320, 900], [820, 1100, 1180])):
        save("sea_otter", f"squeak{i + 1}", ms.voice(0.32 + 0.06 * i, pitch, CLEAR, 0.02, 0.14, 0.05, 0.35, 32), 0.32)
    for i in range(3):
        save("sea_otter", f"knock{i + 1}", add(snap(0.004, 0.09, 0.5 + 0.1 * i), 0.5 * ms.voice(0.07, [900 + 90 * i, 640], CLEAR, 0.002, 0.05)), 0.42)
    save("sea_otter", "hurt", ms.voice(0.3, [1180, 1420, 820], CLEAR, 0.01, 0.15, 0.12, 0.5, 48), 0.42)
    save("sea_otter", "death", ms.voice(0.85, [1050, 860, 560, 380], CLEAR, 0.02, 0.55, 0.12, 0.5, 34), 0.42)

    # A gull: one long cry, or a run of short ones that fall in pitch.
    def cry(high, seconds, at=0.0):
        return after(at, ms.voice(seconds, [high * 0.72, high, high * 0.93, high * 0.66], BRASS, 0.02, 0.4 * seconds, 0.05, 0.4, 40))
    save("seagull", "call1", cry(1180, 0.62), 0.4)
    save("seagull", "call2", add(cry(1240, 0.42), cry(1150, 0.34, 0.46), cry(1080, 0.3, 0.84)), 0.4)
    save("seagull", "call3", add(*[cry(1220 - 45 * n, 0.2, 0.23 * n) for n in range(5)]), 0.4)
    save("seagull", "hurt", ms.voice(0.28, [1100, 1450, 900], BRASS, 0.01, 0.14, 0.12, 0.5, 56), 0.45)
    save("seagull", "death", ms.voice(0.75, [1180, 900, 620, 420], BRASS, 0.02, 0.5, 0.14, 0.5, 38), 0.45)

    save("pelican", "grunt1", ms.voice(0.34, [150, 190, 128], DEEP, 0.03, 0.18, 0.09, 0.5, 24), 0.42)
    save("pelican", "grunt2", add(ms.voice(0.24, [160, 200, 140], DEEP, 0.02, 0.12, 0.09, 0.5, 26), after(0.3, ms.voice(0.28, [150, 178, 120], DEEP, 0.02, 0.15, 0.09, 0.5, 22))), 0.42)
    save("pelican", "hurt", add(ms.voice(0.32, [260, 340, 190], DEEP, 0.01, 0.16, 0.12, 0.5, 34), 0.4 * snap(0.01, 0.12)), 0.5)
    save("pelican", "death", ms.voice(0.95, [250, 200, 130, 84], DEEP, 0.02, 0.6, 0.12, 0.5, 22), 0.5)

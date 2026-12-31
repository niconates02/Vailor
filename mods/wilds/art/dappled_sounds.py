"""Synthesises the voices of the animals of the dappled forest. Needs numpy and soundfile.
Run from mods/wilds: python art/dappled_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import BRASS, CLEAR, DEEP, after

if __name__ == "__main__":
    # A lynx yowls, long and falling, and hisses like any cat.
    save("lynx", "call1", ms.voice(1.1, [330, 520, 470, 300], BRASS, 0.08, 0.5, 0.08, 0.5, 26), 0.45)
    save("lynx", "call2", ms.voice(0.8, [300, 440, 330], BRASS, 0.06, 0.4, 0.1, 0.5, 30), 0.45)
    save("lynx", "hiss", noise(0.8, 3, 0.05, 0.45, 0.25, 34), 0.45)
    save("lynx", "hurt", ms.voice(0.4, [620, 760, 430], BRASS, 0.01, 0.2, 0.18, 0.5, 52), 0.55)
    save("lynx", "death", ms.voice(1.1, [560, 430, 270, 160], BRASS, 0.02, 0.7, 0.15, 0.5, 34), 0.55)

    def gobble(count):
        return add(*[after(0.062 * n, ms.voice(0.085, [560 - 14 * n, 700 - 20 * n, 460 - 14 * n], BRASS, 0.006, 0.05, 0.08, 0.5, 60)) for n in range(count)])
    save("turkey", "gobble1", gobble(11), 0.5)
    save("turkey", "gobble2", gobble(8), 0.5)
    for i, beats in enumerate((1, 2, 3)):
        save("turkey", f"cluck{i + 1}", add(*[after(0.24 * n, ms.voice(0.12, [420, 560, 340], BRASS, 0.005, 0.07, 0.08, 0.4, 50)) for n in range(beats)]), 0.35)
    save("turkey", "hurt", ms.voice(0.3, [620, 820, 460], BRASS, 0.01, 0.15, 0.14, 0.5, 58), 0.5)
    save("turkey", "death", ms.voice(0.8, [600, 460, 300, 190], BRASS, 0.02, 0.5, 0.14, 0.5, 38), 0.5)

    # A goose breaks its voice: low, then all at once high.
    def honk(low, at=0.0):
        return add(after(at, ms.voice(0.16, [low, low * 1.05], BRASS, 0.01, 0.05, 0.06, 0.4, 44)),
                   after(at + 0.11, 0.9 * ms.voice(0.26, [low * 1.5, low * 1.62, low * 1.3], BRASS, 0.01, 0.14, 0.06, 0.4, 44)))
    save("goose", "honk1", honk(300), 0.5)
    save("goose", "honk2", add(honk(290), honk(320, 0.42)), 0.5)
    save("goose", "honk3", honk(265), 0.5)
    save("goose", "hiss", noise(1.0, 4, 0.08, 0.5, 0.1, 15), 0.5)
    save("goose", "hurt", honk(400), 0.55)
    save("goose", "death", ms.voice(0.9, [460, 380, 250, 150], BRASS, 0.02, 0.55, 0.14, 0.5, 34), 0.55)

    save("giant_salamander", "grunt1", ms.voice(0.5, [74, 96, 62], DEEP, 0.04, 0.25, 0.06, 0.4, 20), 0.4)
    save("giant_salamander", "grunt2", add(ms.voice(0.35, [80, 104, 70], DEEP, 0.03, 0.18, 0.06, 0.4, 22), 0.3 * noise(0.5, 12, 0.03, 0.3)), 0.4)
    save("giant_salamander", "gulp", add(ms.voice(0.3, [100, 200, 70], [1, 0.3], 0.01, 0.15), 0.5 * noise(0.35, 10, 0.02, 0.2), 0.4 * snap(0.02, 0.2)), 0.6)
    save("giant_salamander", "hurt", ms.voice(0.45, [150, 200, 96], DEEP, 0.01, 0.22, 0.12, 0.5, 30), 0.55)
    save("giant_salamander", "death", ms.voice(1.3, [130, 96, 60, 40], DEEP, 0.03, 0.8, 0.1, 0.4, 16), 0.55)

    save("crayfish", "click", add(*[after(0.05 * n, 0.5 * snap(0.003, 0.05, 0.08)) for n in range(3)]), 0.35)
    save("crayfish", "pinch", add(snap(0.01, 0.12, 0.4), 0.2 * noise(0.08, 3, 0.005, 0.04)), 0.5)
    save("crayfish", "hurt", add(snap(0.005, 0.1, 0.2), 0.4 * noise(0.18, 6, 0.005, 0.12)), 0.45)
    save("crayfish", "death", add(snap(0.005, 0.12, 0.3), after(0.09, snap(0.005, 0.1, 0.2)), 0.4 * noise(0.35, 7, 0.01, 0.25)), 0.45)

    for i in range(2):
        save("red_salmon", f"leap{i + 1}", add(noise(0.55 + 0.1 * i, 9 + 2 * i, 0.02, 0.4, 0.3, 18), after(0.05, 0.25 * ms.voice(0.2, [160, 300, 210], CLEAR, 0.01, 0.12))), 0.5)

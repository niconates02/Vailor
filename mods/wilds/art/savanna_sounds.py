"""Synthesises the voices of the savanna animals. Needs numpy and soundfile.
Run from mods/wilds: python art/savanna_sounds.py"""
import numpy as np
import make_sounds as ms
from animal_sounds import add, noise, save

DEEP = [1, 0.8, 0.6, 0.45, 0.35, 0.25, 0.2, 0.12]
BRASS = [0.5, 0.8, 1, 0.9, 0.8, 0.65, 0.5, 0.4, 0.3, 0.22]
CLEAR = [1, 0.35, 0.18, 0.08]


def after(seconds, wave):
    return np.concatenate([np.zeros(int(seconds * ms.RATE)), wave])


def laugh(start, count, rise, seed):
    """Short yelps, each a little higher and closer than the last."""
    rng = np.random.default_rng(seed)
    parts, at = [], 0.0
    for i in range(count):
        pitch = start * (1 + rise * i / count) * rng.uniform(0.95, 1.06)
        parts.append(after(at, ms.voice(0.13, [pitch * 0.8, pitch * 1.25, pitch * 0.9], CLEAR, 0.02, 0.06, 0.03, 0.2, 46)))
        at += 0.17 - 0.05 * i / count
    return add(*parts)


if __name__ == "__main__":
    save("elephant", "rumble1", ms.voice(2.2, [38, 46, 44, 34], DEEP, 0.5, 0.9, 0.02, 0.35, 13), 0.5)
    save("elephant", "rumble2", ms.voice(2.8, [44, 40, 50, 36], DEEP, 0.6, 1.1, 0.02, 0.4, 11), 0.5)
    save("elephant", "trumpet", add(ms.voice(1.3, [330, 520, 610, 560, 380], BRASS, 0.05, 0.4, 0.12, 0.3, 34),
                                    0.25 * noise(1.3, 4, 0.05, 0.6, 0.3, 40)), 0.75)
    save("elephant", "hurt", ms.voice(0.6, [420, 360, 240], BRASS, 0.02, 0.3, 0.1, 0.35, 29), 0.7)
    save("elephant", "death", ms.voice(2.2, [300, 220, 110, 48], BRASS, 0.04, 1.3, 0.08, 0.35, 17), 0.7)

    for i, pitch in enumerate(([88, 122, 112, 70], [78, 116, 96, 62])):
        call = ms.voice(1.7 + 0.2 * i, pitch, DEEP, 0.2, 0.8, 0.14, 0.45, 27)
        grunts = [after(1.8 + 0.55 * n, 0.5 * ms.voice(0.4, [92, 70], DEEP, 0.05, 0.25, 0.14, 0.45, 27)) for n in range(3)]
        save("lion", f"roar{i + 1}", add(call, *grunts), 0.75)
    save("lion", "growl", ms.voice(1.4, [62, 74, 66], DEEP, 0.2, 0.5, 0.12, 0.6, 24), 0.6)
    save("lion", "hurt", ms.voice(0.45, [150, 120, 84], DEEP, 0.01, 0.25, 0.14, 0.5, 33), 0.7)
    save("lion", "death", ms.voice(1.6, [120, 100, 66, 42], DEEP, 0.03, 1.0, 0.12, 0.5, 21), 0.7)

    def bark(high):
        yelps = [after(0.24 * n, ms.voice(0.2, [high * 0.7, high, high * 0.6], BRASS[:6], 0.02, 0.08, 0.08, 0.3, 38)) for n in range(4)]
        return add(*yelps)
    save("zebra", "bark1", bark(560), 0.55)
    save("zebra", "bark2", bark(490), 0.55)
    save("zebra", "hurt", ms.voice(0.5, [620, 540, 380], BRASS[:6], 0.01, 0.25, 0.1, 0.35, 31), 0.65)
    save("zebra", "death", ms.voice(1.3, [560, 420, 240, 130], BRASS[:6], 0.02, 0.8, 0.1, 0.35, 19), 0.65)

    save("giraffe", "snort", noise(0.45, 6, 0.02, 0.3, 0.4, 38), 0.6)
    save("giraffe", "hum", ms.voice(2.4, [86, 92, 90, 84], [1, 0.4, 0.15], 0.6, 0.9, 0.02, 0.1, 5), 0.35)
    save("giraffe", "hurt", add(ms.voice(0.5, [210, 170, 130], DEEP[:5], 0.02, 0.3, 0.12, 0.3, 27), 0.4 * noise(0.4, 6, 0.02, 0.3)), 0.6)
    save("giraffe", "death", ms.voice(1.6, [180, 140, 90, 60], DEEP[:5], 0.03, 1.0, 0.1, 0.3, 14), 0.6)

    save("rhino", "grunt1", ms.voice(0.7, [70, 84, 58], DEEP, 0.06, 0.35, 0.1, 0.5, 22), 0.5)
    save("rhino", "grunt2", ms.voice(0.9, [62, 70, 50], DEEP, 0.08, 0.45, 0.1, 0.5, 19), 0.5)
    save("rhino", "snort", add(noise(0.5, 7, 0.02, 0.35, 0.35, 34), after(0.55, noise(0.6, 9, 0.02, 0.4, 0.35, 30))), 0.75)
    save("rhino", "hurt", ms.voice(0.5, [170, 130, 90], DEEP, 0.01, 0.3, 0.14, 0.5, 31), 0.7)
    save("rhino", "death", ms.voice(1.7, [140, 100, 66, 40], DEEP, 0.03, 1.1, 0.1, 0.5, 18), 0.7)

    for i, pitch in enumerate(([88, 76, 62], [74, 82, 58], [96, 70, 64, 56])):
        save("bison", f"grunt{i + 1}", ms.voice(0.5 + 0.15 * i, pitch, DEEP, 0.04, 0.25, 0.14, 0.6, 24), 0.5)
    save("bison", "snort", add(noise(0.4, 6, 0.01, 0.3, 0.3, 36), 0.4 * ms.voice(0.5, [92, 64], DEEP, 0.02, 0.3, 0.12, 0.5, 26)), 0.75)
    save("bison", "hurt", ms.voice(0.5, [190, 150, 104], DEEP, 0.01, 0.3, 0.14, 0.5, 30), 0.7)
    save("bison", "death", ms.voice(1.6, [160, 118, 76, 46], DEEP, 0.03, 1.0, 0.12, 0.5, 19), 0.7)

    save("gazelle", "grunt1", ms.voice(0.28, [250, 220, 180], BRASS[:6], 0.01, 0.14, 0.1, 0.3, 33), 0.35)
    save("gazelle", "grunt2", ms.voice(0.34, [280, 230, 200], BRASS[:6], 0.01, 0.16, 0.1, 0.3, 30), 0.35)
    save("gazelle", "snort", add(noise(0.25, 7, 0.01, 0.15, 0.3, 40), after(0.3, noise(0.3, 8, 0.01, 0.2, 0.3, 40))), 0.6)
    save("gazelle", "hurt", ms.voice(0.4, [520, 610, 420], BRASS[:6], 0.01, 0.2, 0.1, 0.35, 36), 0.6)
    save("gazelle", "death", ms.voice(1.0, [560, 430, 300, 170], BRASS[:6], 0.02, 0.6, 0.1, 0.35, 22), 0.6)

    save("warthog", "grunt1", ms.voice(0.42, [118, 96, 82], DEEP, 0.02, 0.2, 0.16, 0.6, 27), 0.5)
    save("warthog", "grunt2", add(ms.voice(0.3, [126, 100], DEEP, 0.02, 0.15, 0.16, 0.6, 29), after(0.38, ms.voice(0.36, [112, 88], DEEP, 0.02, 0.2, 0.16, 0.6, 26))), 0.5)
    save("warthog", "snort", add(noise(0.4, 7, 0.01, 0.25, 0.35, 32), 0.5 * ms.voice(0.5, [260, 340, 210], BRASS, 0.02, 0.25, 0.14, 0.5, 34)), 0.7)
    save("warthog", "hurt", ms.voice(0.42, [480, 560, 330], BRASS, 0.01, 0.22, 0.14, 0.5, 39), 0.65)
    save("warthog", "death", ms.voice(1.2, [520, 400, 220, 96], BRASS, 0.02, 0.7, 0.14, 0.5, 24), 0.65)

    save("hyena", "whoop", ms.voice(1.5, [230, 260, 330, 620, 540], CLEAR, 0.1, 0.35, 0.03, 0.08, 9), 0.5)
    save("hyena", "laugh1", laugh(520, 8, 0.5, 1), 0.55)
    save("hyena", "laugh2", laugh(600, 11, 0.35, 2), 0.55)
    save("hyena", "hurt", ms.voice(0.35, [780, 640, 420], CLEAR, 0.01, 0.2, 0.06, 0.3, 44), 0.6)
    save("hyena", "death", ms.voice(1.1, [700, 520, 330, 160], CLEAR, 0.02, 0.7, 0.05, 0.3, 24), 0.6)



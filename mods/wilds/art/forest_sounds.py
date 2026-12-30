"""Synthesises the voices of the forest and mountain animals. Needs numpy and soundfile.
Run from mods/wilds: python art/forest_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import BRASS, CLEAR, DEEP, after


def grunts(count, pitch, gap, rough):
    return add(*[after(gap * n, ms.voice(0.2, [pitch * 1.2, pitch, pitch * 0.8], DEEP, 0.02, 0.1, 0.12, 0.6, rough)) for n in range(count)])


if __name__ == "__main__":
    save("bear", "growl1", ms.voice(1.3, [58, 70, 54], DEEP, 0.2, 0.5, 0.12, 0.55, 26), 0.5)
    save("bear", "growl2", ms.voice(1.0, [66, 60, 74, 56], DEEP, 0.15, 0.4, 0.15, 0.55, 22), 0.5)
    save("bear", "roar", add(ms.voice(1.6, [96, 150, 138, 80], DEEP, 0.08, 0.7, 0.18, 0.5, 31), 0.35 * noise(1.5, 6, 0.1, 0.7, 0.4, 31)), 0.8)
    save("bear", "hurt", ms.voice(0.5, [170, 140, 96], DEEP, 0.01, 0.3, 0.15, 0.5, 34), 0.7)
    save("bear", "death", ms.voice(1.7, [140, 112, 70, 44], DEEP, 0.03, 1.1, 0.12, 0.5, 22), 0.7)

    save("deer", "bleat1", ms.voice(0.55, [420, 520, 430], BRASS[:6], 0.05, 0.25, 0.05, 0.3, 24), 0.4)
    save("deer", "bleat2", ms.voice(0.7, [380, 460, 400, 350], BRASS[:6], 0.05, 0.3, 0.05, 0.3, 21), 0.4)
    save("deer", "snort", noise(0.35, 4, 0.01, 0.25, 0.3, 44), 0.65)
    save("deer", "clack1", add(snap(0.01, 0.2), after(0.07, 0.6 * snap(0.01, 0.15))), 0.6)
    save("deer", "clack2", add(snap(0.01, 0.15), after(0.05, snap(0.01, 0.2)), after(0.16, 0.5 * snap(0.01, 0.1))), 0.6)
    save("deer", "hurt", ms.voice(0.4, [640, 560, 400], BRASS[:6], 0.01, 0.2, 0.08, 0.35, 33), 0.6)
    save("deer", "death", ms.voice(1.1, [560, 420, 260, 150], BRASS[:6], 0.02, 0.7, 0.08, 0.3, 20), 0.6)

    save("boar", "grunt1", grunts(2, 92, 0.24, 28), 0.5)
    save("boar", "grunt2", grunts(3, 80, 0.2, 31), 0.5)
    save("boar", "squeal", ms.voice(0.9, [420, 760, 690, 480], BRASS, 0.03, 0.3, 0.12, 0.45, 38), 0.7)
    save("boar", "hurt", ms.voice(0.4, [560, 640, 380], BRASS, 0.01, 0.2, 0.12, 0.45, 41), 0.65)
    save("boar", "death", ms.voice(1.2, [620, 480, 260, 110], BRASS, 0.02, 0.7, 0.12, 0.45, 26), 0.65)

    def chitter(high, count):
        return add(*[after(0.09 * n, ms.voice(0.08, [high, high * 1.25, high * 0.9], CLEAR, 0.01, 0.04, 0.06, 0.4, 70)) for n in range(count)])
    save("raccoon", "chitter1", chitter(620, 6), 0.45)
    save("raccoon", "chitter2", chitter(540, 9), 0.45)
    save("raccoon", "hurt", ms.voice(0.35, [760, 900, 520], BRASS[:6], 0.01, 0.2, 0.12, 0.5, 48), 0.6)
    save("raccoon", "death", ms.voice(1.0, [800, 620, 360, 170], BRASS[:6], 0.02, 0.6, 0.1, 0.45, 30), 0.6)

    def hoot(pitch, beats):
        return add(*[after(at, ms.voice(long, [pitch, pitch * 1.04, pitch * 0.97], [1, 0.12, 0.05], 0.05, long * 0.5, 0.015)) for at, long in beats])
    save("owl", "hoot1", hoot(330, [(0, 0.3), (0.5, 0.18), (0.75, 0.18), (1.05, 0.6)]), 0.5)
    save("owl", "hoot2", hoot(300, [(0, 0.35), (0.65, 0.7)]), 0.5)
    save("owl", "hurt", ms.voice(0.35, [900, 1150, 700], CLEAR, 0.01, 0.2, 0.2, 0.4, 55), 0.55)
    save("owl", "death", ms.voice(0.9, [850, 640, 420, 260], CLEAR, 0.02, 0.6, 0.15, 0.35, 34), 0.55)

    save("moose", "bellow1", ms.voice(1.6, [150, 210, 240, 170], DEEP, 0.15, 0.6, 0.06, 0.25, 19), 0.55)
    save("moose", "bellow2", ms.voice(1.2, [130, 180, 150], DEEP, 0.12, 0.5, 0.06, 0.3, 17), 0.55)
    save("moose", "snort", add(noise(0.5, 6, 0.02, 0.35, 0.35, 32), after(0.5, noise(0.45, 8, 0.02, 0.3, 0.3, 28))), 0.7)
    save("moose", "hurt", ms.voice(0.5, [260, 220, 150], DEEP, 0.01, 0.3, 0.12, 0.4, 30), 0.65)
    save("moose", "death", ms.voice(1.7, [230, 170, 110, 60], DEEP, 0.03, 1.1, 0.1, 0.4, 18), 0.65)

    def scream(high):
        return add(*[after(0.28 * n, ms.voice(0.32, [high, high * 1.2, high * 0.82], CLEAR, 0.02, 0.18, 0.08, 0.2, 60)) for n in range(4)])
    save("eagle", "cry1", scream(1500), 0.45)
    save("eagle", "cry2", scream(1350), 0.45)
    save("eagle", "hurt", ms.voice(0.35, [1500, 1250, 900], CLEAR, 0.01, 0.2, 0.15, 0.3, 55), 0.5)
    save("eagle", "death", ms.voice(1.0, [1450, 1050, 700, 400], CLEAR, 0.02, 0.7, 0.12, 0.3, 32), 0.5)

    save("skunk", "snuffle", add(*[after(0.16 * n, noise(0.12, 4, 0.02, 0.07)) for n in range(5)]), 0.35)
    save("skunk", "stamp", add(snap(0.01, 0.1), after(0.02, 0.8 * ms.voice(0.12, [120, 70], [1, 0.3], 0.005, 0.09))), 0.5)
    save("skunk", "spray", noise(0.8, 2, 0.01, 0.6, 0.15, 60), 0.6)
    save("skunk", "hurt", ms.voice(0.3, [980, 1100, 760], BRASS[:5], 0.01, 0.18, 0.12, 0.4, 50), 0.55)
    save("skunk", "death", ms.voice(0.8, [950, 700, 420, 240], BRASS[:5], 0.02, 0.5, 0.12, 0.4, 32), 0.55)

    save("snake", "hiss", noise(1.4, 2, 0.1, 0.7, 0.12, 31), 0.5)
    save("snake", "hurt", noise(0.35, 2, 0.01, 0.25, 0.3, 45), 0.5)
    save("snake", "death", noise(1.0, 3, 0.02, 0.8, 0.25, 26), 0.5)

    def quack(pitch, count):
        return add(*[after(0.2 * n, (1 - 0.15 * n) * ms.voice(0.17, [pitch * 1.1, pitch, pitch * 0.8], BRASS, 0.01, 0.07, 0.1, 0.55, 58)) for n in range(count)])
    save("duck", "quack1", quack(300, 1), 0.5)
    save("duck", "quack2", quack(280, 3), 0.5)
    save("duck", "hurt", ms.voice(0.25, [420, 360, 260], BRASS, 0.01, 0.12, 0.12, 0.55, 62), 0.55)
    save("duck", "death", ms.voice(0.7, [400, 310, 210, 140], BRASS, 0.02, 0.45, 0.12, 0.55, 40), 0.55)

    def chatter(pitch, gaps):
        at, parts = 0, []
        for gap in gaps:
            parts.append(after(at, add(ms.voice(0.06, [pitch, pitch * 1.3, pitch * 0.8], CLEAR, 0.004, 0.035, 0.12, 0.45, 80), 0.3 * noise(0.04, 2, 0.002, 0.03))))
            at += gap
        return add(*parts)
    save("squirrel", "chatter1", chatter(1250, [0.09, 0.09, 0.09, 0.14, 0.09, 0.09]), 0.4)
    save("squirrel", "chatter2", chatter(1100, [0.16, 0.16, 0.1, 0.1]), 0.4)
    save("squirrel", "hurt", ms.voice(0.2, [1500, 1900, 1200], CLEAR, 0.005, 0.1, 0.12, 0.35, 60), 0.5)
    save("squirrel", "death", ms.voice(0.6, [1500, 1150, 700, 450], CLEAR, 0.01, 0.4, 0.1, 0.35, 36), 0.5)

    def knock(pitch, loud):
        # Hollow wood: a click and two short tones that die at once.
        return loud * add(0.5 * snap(0.002, 0.03), ms.voice(0.07, [pitch, pitch * 0.92], [1, 0.1, 0.35], 0.002, 0.06, 0.0))

    def drum(pitch, count, gap):
        # Loud at first, then fading and a little faster.
        return add(*[after(gap * n * (1 - 0.008 * n), knock(pitch, min(1, 0.6 + 0.2 * n) * (1 - 0.6 * n / count))) for n in range(count)])
    save("woodpecker", "drum1", drum(520, 15, 0.054), 0.7)
    save("woodpecker", "drum2", drum(440, 13, 0.06), 0.7)
    save("woodpecker", "call1", ms.voice(0.09, [2100, 2400, 1900], CLEAR, 0.004, 0.05, 0.05, 0.25, 70), 0.4)
    save("woodpecker", "call2", add(*[after(0.17 * n, ms.voice(0.09, [2000, 2300, 1800], CLEAR, 0.004, 0.05, 0.05, 0.25, 70)) for n in range(3)]), 0.4)
    save("woodpecker", "hurt", ms.voice(0.25, [1900, 2300, 1500], CLEAR, 0.005, 0.15, 0.15, 0.35, 60), 0.5)
    save("woodpecker", "death", ms.voice(0.7, [1900, 1400, 900, 600], CLEAR, 0.01, 0.45, 0.12, 0.35, 36), 0.5)

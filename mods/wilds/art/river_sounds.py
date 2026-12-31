"""Synthesises the voices of the river animals. Needs numpy and soundfile.
Run from mods/wilds: python art/river_sounds.py"""
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import BRASS, CLEAR, DEEP, after


def wheeze(pitch, honks):
    """A long wheezing honk with shorter ones tumbling after it."""
    parts = [ms.voice(1.0, [pitch * 0.8, pitch, pitch * 0.9], DEEP, 0.08, 0.35, 0.08, 0.35, 29)]
    parts += [after(0.9 + 0.3 * n, (0.8 - 0.12 * n) * ms.voice(0.26, [pitch, pitch * 0.75], DEEP, 0.02, 0.12, 0.1, 0.45, 27)) for n in range(honks)]
    return add(*parts)


if __name__ == "__main__":
    save("hippo", "grunt1", wheeze(88, 2), 0.45)
    save("hippo", "grunt2", add(noise(0.5, 9, 0.02, 0.35, 0.3, 24), after(0.35, ms.voice(0.7, [70, 82, 60], DEEP, 0.05, 0.3, 0.08, 0.4, 22))), 0.45)
    save("hippo", "bellow1", add(wheeze(120, 4), 0.25 * noise(1.1, 7, 0.1, 0.5, 0.4, 29)), 0.8)
    save("hippo", "bellow2", add(wheeze(104, 3), 0.25 * noise(1.1, 8, 0.1, 0.5, 0.4, 25)), 0.8)
    save("hippo", "bite", add(snap(0.04, 0.5, 1.4), 0.4 * noise(0.3, 10, 0.02, 0.2)), 0.85)
    save("hippo", "hurt", ms.voice(0.6, [170, 130, 84], DEEP, 0.01, 0.3, 0.12, 0.45, 31), 0.7)
    save("hippo", "death", ms.voice(1.9, [140, 104, 66, 38], DEEP, 0.03, 1.2, 0.1, 0.45, 19), 0.7)

    def chirps(pitch, count):
        return add(*[after(0.13 * n, ms.voice(0.12, [pitch * 0.8, pitch * 1.3, pitch], CLEAR, 0.01, 0.06, 0.05, 0.25, 55)) for n in range(count)])
    save("otter", "chirp1", chirps(900, 4), 0.4)
    save("otter", "chirp2", chirps(1050, 2), 0.4)
    save("otter", "hurt", ms.voice(0.3, [1000, 1300, 800], CLEAR, 0.01, 0.15, 0.12, 0.4, 60), 0.55)
    save("otter", "death", ms.voice(0.9, [1000, 760, 480, 300], CLEAR, 0.02, 0.55, 0.12, 0.35, 34), 0.55)

    def purr(pitch, clicks):
        return add(*[after(0.075 * n, ms.voice(0.09, [pitch, pitch * 1.5, pitch * 1.2], CLEAR, 0.01, 0.05, 0.03, 0.2, 40)) for n in range(clicks)])
    save("capybara", "purr1", purr(240, 9), 0.4)
    save("capybara", "purr2", purr(210, 6), 0.4)
    save("capybara", "hurt", ms.voice(0.35, [520, 780, 600], CLEAR, 0.01, 0.18, 0.1, 0.35, 45), 0.55)
    save("capybara", "death", ms.voice(1.0, [560, 430, 280, 170], CLEAR, 0.02, 0.6, 0.1, 0.3, 28), 0.55)

    save("heron", "croak1", ms.voice(0.6, [210, 260, 190], BRASS, 0.02, 0.2, 0.12, 0.6, 46), 0.5)
    save("heron", "croak2", add(ms.voice(0.35, [230, 270, 200], BRASS, 0.02, 0.12, 0.12, 0.6, 52), after(0.42, ms.voice(0.4, [220, 250, 170], BRASS, 0.02, 0.15, 0.12, 0.6, 48))), 0.5)
    save("heron", "hurt", ms.voice(0.35, [330, 390, 240], BRASS, 0.01, 0.15, 0.15, 0.6, 58), 0.55)
    save("heron", "death", ms.voice(0.9, [330, 260, 170, 110], BRASS, 0.02, 0.5, 0.15, 0.55, 40), 0.55)

    save("snapping_turtle", "hiss", noise(1.0, 4, 0.08, 0.5, 0.2, 18), 0.45)
    save("snapping_turtle", "snap", add(snap(0.02, 0.25, 0.7), 0.3 * noise(0.08, 3, 0.01, 0.04)), 0.7)
    save("snapping_turtle", "hurt", noise(0.35, 6, 0.01, 0.22, 0.4, 34), 0.5)
    save("snapping_turtle", "death", add(noise(1.2, 7, 0.02, 0.9, 0.3, 14), 0.3 * ms.voice(1.0, [130, 90, 50], DEEP, 0.03, 0.7)), 0.5)

    def mumble(pitch, count):
        return add(*[after(0.17 * n, ms.voice(0.2, [pitch, pitch * 1.25, pitch * 0.9], CLEAR, 0.03, 0.1, 0.06, 0.35, 32)) for n in range(count)])
    save("beaver", "mumble1", mumble(300, 3), 0.4)
    save("beaver", "mumble2", mumble(260, 4), 0.4)
    for i in range(2):
        save("beaver", f"gnaw{i + 1}", add(*[after(0.085 * n, add(0.8 * snap(0.006, 0.07, 0.2), 0.35 * noise(0.06, 5, 0.004, 0.04))) for n in range(7 + i)]), 0.45)
    save("beaver", "slap", add(snap(0.03, 0.4, 1.2), 0.6 * noise(0.5, 6, 0.005, 0.3, 0.2, 20)), 0.85)
    save("beaver", "hurt", ms.voice(0.35, [480, 640, 380], CLEAR, 0.01, 0.18, 0.12, 0.45, 44), 0.55)
    save("beaver", "death", ms.voice(1.0, [460, 340, 220, 140], CLEAR, 0.02, 0.6, 0.12, 0.4, 28), 0.55)

    def whistle(count, gap):
        return add(*[after(gap * n, ms.voice(0.13, [2700, 3100, 2500], CLEAR, 0.006, 0.07, 0.03, 0.15, 60)) for n in range(count)])
    save("kingfisher", "call1", whistle(2, 0.2), 0.35)
    save("kingfisher", "call2", whistle(5, 0.12), 0.35)
    save("kingfisher", "hurt", ms.voice(0.22, [2500, 2900, 1900], CLEAR, 0.005, 0.13, 0.12, 0.3, 60), 0.45)
    save("kingfisher", "death", ms.voice(0.7, [2500, 1800, 1100, 700], CLEAR, 0.01, 0.45, 0.1, 0.3, 36), 0.45)

    for fish, weight in (("catfish", 1.0), ("piranha", 0.5)):
        save(fish, "hurt", add(noise(0.25, 10, 0.01, 0.18), weight * 0.5 * snap(0.01, 0.2)), 0.5)
        save(fish, "death", add(noise(0.6, 14, 0.01, 0.45, 0.3, 12), weight * 0.5 * snap(0.02, 0.3)), 0.5)
    save("catfish", "gulp", add(ms.voice(0.3, [90, 180, 60], [1, 0.3], 0.02, 0.15), 0.4 * noise(0.35, 12, 0.03, 0.2)), 0.6)
    for i in range(2):
        save("piranha", f"nibble{i + 1}", add(*[after(0.045 * n, snap(0.005, 0.09, 0.15)) for n in range(2 + i)], 0.25 * noise(0.2, 5, 0.01, 0.12)), 0.45)

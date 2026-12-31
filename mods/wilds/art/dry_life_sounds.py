"""Synthesises the voices of coyote, jackal and bighorn. Needs numpy and soundfile.
Run from mods/wilds: python art/dry_life_sounds.py"""
import numpy as np
import make_sounds as ms
from animal_sounds import add, noise, save, snap
from savanna_sounds import CLEAR, DEEP, after

# A dog's voice: a strong octave above a clear tone.
HOLLOW = [1, 0.42, 0.2, 0.07, 0.03]
ROUGH = [1, 0.85, 0.7, 0.6, 0.45, 0.35, 0.25, 0.18]


def far_off(wave, delay=0.19, much=0.22):
    """The same once more, softer and duller, from the other side of the valley."""
    dull = np.convolve(wave, np.ones(9) / 9, "same")
    return add(wave, much * after(delay, dull), much * 0.5 * after(delay * 2.1, dull))


def yip(high, at, seconds=0.11):
    return after(at, ms.voice(seconds, [high * 0.7, high * 1.15, high * 0.78], HOLLOW, 0.012, 0.06, 0.03, 0.15, 40))


def growl(seconds, low, hz):
    return add(ms.voice(seconds, [low, low * 1.25, low * 1.1, low * 0.9], ROUGH, 0.05, 0.3, 0.16, 0.6, hz), 0.3 * noise(seconds, 5, 0.05, 0.3, 0.6, hz))


def bleat(low, seconds, hz):
    """A sheep's tremble, but deeper and drier."""
    return add(ms.voice(seconds, [low * 0.92, low * 1.08, low, low * 0.86], ROUGH, 0.03, 0.18, 0.07, 0.42, hz), 0.12 * noise(seconds, 8, 0.03, 0.2, 0.5, hz))


if __name__ == "__main__":
    # Up in one sweep, held with a slow tremble, and down again. The third breaks into yaps first.
    for i, pitch in enumerate(([330, 640, 742, 735, 745, 700, 560, 400], [360, 560, 690, 820, 806, 770, 610, 430], [420, 780, 850, 835, 800, 640, 450])):
        howl = ms.voice(2.3 + 0.25 * (i % 2), pitch, HOLLOW, 0.12, 0.75, 0.018, 0.1, 5.5)
        lead = add(yip(700, 0), yip(760, 0.17)) if i == 2 else np.zeros(1)
        save("coyote", f"howl{i + 1}", far_off(add(lead, after(0.36 if i == 2 else 0, howl))), 0.5)
    save("coyote", "snarl1", growl(1.1, 104, 27), 0.45)
    save("coyote", "snarl2", add(growl(0.8, 118, 31), after(0.72, snap(0.0, 0.09, 0.5))), 0.45)
    save("coyote", "hurt", ms.voice(0.3, [620, 980, 700], HOLLOW, 0.01, 0.15, 0.06, 0.3, 44), 0.45)
    save("coyote", "death", ms.voice(0.95, [760, 640, 420, 230], HOLLOW, 0.02, 0.6, 0.06, 0.3, 24), 0.45)

    # A jackal: a whine that rises and breaks into yips.
    for i, (high, count) in enumerate(((980, 4), (1060, 3), (920, 5))):
        whine = ms.voice(0.42, [high * 0.55, high * 0.8, high], HOLLOW, 0.05, 0.1, 0.02, 0.12, 9)
        save("jackal", f"yip{i + 1}", far_off(add(whine, *[yip(high * (1 + 0.05 * n), 0.44 + 0.15 * n) for n in range(count)]), 0.13, 0.15), 0.42)
    save("jackal", "snarl1", growl(0.8, 146, 34), 0.4)
    save("jackal", "snarl2", growl(0.95, 158, 38), 0.4)
    save("jackal", "hurt", ms.voice(0.24, [820, 1240, 900], HOLLOW, 0.01, 0.13, 0.06, 0.3, 50), 0.42)
    save("jackal", "death", ms.voice(0.8, [980, 800, 520, 300], HOLLOW, 0.02, 0.5, 0.06, 0.3, 28), 0.42)

    for i, (low, seconds, hz) in enumerate(((172, 0.62, 13), (158, 0.75, 12), (190, 0.5, 14))):
        save("bighorn", f"bleat{i + 1}", bleat(low, seconds, hz), 0.42)
    save("bighorn", "snort", add(noise(0.32, 5, 0.012, 0.22, 0.35, 34), 0.4 * ms.voice(0.2, [150, 96], DEEP, 0.01, 0.12, 0.1, 0.4, 30)), 0.42)
    # Horn on horn: a hard crack, a hollow knock, and the rocks give it back.
    for i, tone in enumerate((430, 380)):
        knock = ms.voice(0.16, [tone, tone * 0.86], CLEAR, 0.001, 0.15)
        save("bighorn", f"clash{i + 1}", far_off(add(snap(0.0, 0.3, 0.9), 0.7 * knock, 0.35 * after(0.012, ms.voice(0.07, [tone * 2.7, tone * 2.2], CLEAR, 0.001, 0.06))), 0.16, 0.2), 0.62)
    save("bighorn", "hurt", bleat(236, 0.32, 21), 0.45)
    save("bighorn", "death", ms.voice(0.95, [220, 184, 130, 84], ROUGH, 0.02, 0.6, 0.1, 0.45, 15), 0.45)

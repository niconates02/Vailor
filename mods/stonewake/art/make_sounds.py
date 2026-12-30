"""Synthesises every sound of this mod from scratch: python make_sounds.py. Needs numpy and soundfile.

Also writes sounds.json. Peaks are low on purpose: these golems are about all day.
"""
import json

import numpy as np
import soundfile as sf

from canvas import ASSETS

OUT = ASSETS / "sounds/entity"
RATE = 44100
rng = np.random.default_rng(1229)
made = {}


def times(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def swell(t, attack, release):
    return np.minimum(1, t / attack) * np.minimum(1, np.maximum(0, t[-1] - t) / release)


def tone(seconds, pitch, harmonics, attack=.03, release=.1, tremble=0., hz=6):
    """pitch: frequencies glided through over the sound."""
    t = times(seconds)
    phase = 2 * np.pi * np.cumsum(np.interp(t / seconds, np.linspace(0, 1, len(pitch)), pitch)) / RATE
    wave = sum(a * np.sin((i + 1) * phase + i) for i, a in enumerate(harmonics))
    return wave * (1 - tremble + tremble * np.sin(2 * np.pi * hz * t)) * swell(t, attack, release)


def noise(seconds, low, high, attack=.01, release=.1):
    """Noise between two frequencies."""
    t = times(seconds)
    spectrum = np.fft.rfft(rng.standard_normal(len(t)))
    freq = np.fft.rfftfreq(len(t), 1 / RATE)
    spectrum *= np.exp(-np.maximum(0, low - freq) / (low * .3)) * np.exp(-np.maximum(0, freq - high) / (high * .3))
    wave = np.fft.irfft(spectrum, len(t))
    return wave / np.abs(wave).max() * swell(t, attack, release)


def ring(pitch, seconds, partials):
    """Struck and left alone. partials: (times the pitch, loudness, how fast it dies)"""
    t = times(seconds)
    return sum(a * np.sin(2 * np.pi * pitch * r * t) * np.exp(-t * d) for r, a, d in partials) * swell(t, .002, seconds * .3)


def stone(pitch, seconds=.16):
    wave = ring(pitch, seconds, ((1, 1, 38), (1.71, .6, 55), (2.93, .4, 80), (4.3, .2, 120)))
    wave[:200] += rng.standard_normal(200) * .4 * np.linspace(1, 0, 200)
    return wave


def glass(pitch, seconds=.7):
    return ring(pitch, seconds, ((1, 1, 6), (2.76, .35, 11), (5.4, .12, 20)))


def thud(pitch, seconds=.2):
    """Something soft and heavy."""
    t = times(seconds)
    return np.sin(2 * np.pi * np.cumsum(pitch * (1 + 1.2 * np.exp(-t * 40))) / RATE) * np.exp(-t * 20) + .25 * noise(seconds, 80, 500, .003, seconds * .8)


def bubble(pitch, seconds=.09):
    return tone(seconds, [pitch * .6, pitch, pitch * 1.7], [1, .2], .008, seconds * .5)


def grind(seconds, low=120, high=700, grain=26):
    t = times(seconds)
    count = int(seconds * grain) + 2
    return noise(seconds, low, high, .05, seconds * .4) * (.35 + .65 * np.interp(t * grain, np.arange(count), rng.random(count)))


def rustle(seconds, strokes=3, low=1800, high=6000):
    return together(*[(i * seconds / strokes, .5 + .5 * rng.random(), noise(seconds / strokes * 1.4, low, high, .02, .07)) for i in range(strokes)])


def together(*parts):
    """parts: (start in seconds, loudness, wave)"""
    out = np.zeros(max(int(start * RATE) + len(wave) for start, _, wave in parts))
    for start, loud, wave in parts:
        at = int(start * RATE)
        out[at:at + len(wave)] += loud * wave
    return out


def save(golem, what, peak, *waves):
    """One sound event; each wave is one of the takes the game picks from."""
    for i, wave in enumerate(waves, 1):
        name = f"{golem}/{what}{i if len(waves) > 1 else ''}"
        path = OUT / f"{name}.ogg"
        path.parent.mkdir(parents=True, exist_ok=True)
        wave = np.concatenate([wave / np.abs(wave).max() * peak, np.zeros(400)])
        with sf.SoundFile(path, "w", RATE, 1, format="OGG", subtype="VORBIS") as file:
            for at in range(0, len(wave), 4096):
                file.write(wave[at:at + 4096].astype("float32"))
        made.setdefault(f"entity.{golem}.{what}", []).append(f"vailor_stonewake:entity/{name}")


def hay():
    creak = lambda a, b: tone(.35, [a, b, a * .9], [1, .6, .4, .3], .05, .15, .5, 31)
    save("hay_golem", "ambient", .3, rustle(.5), together((0, .8, rustle(.6, 4)), (.15, .16, creak(210, 260))), rustle(.35, 2))
    save("hay_golem", "step", .28, *[noise(.12, 1200 + 200 * i, 4500, .01, .08) for i in range(3)])
    save("hay_golem", "hurt", .45, *[together((0, 1, noise(.14, 900, 5000, .003, .1)), (0, .6, thud(130 + 20 * i, .14))) for i in range(2)])
    save("hay_golem", "death", .5, together((0, .9, rustle(.9, 5, 1200)), (.05, .3, creak(240, 170)), (.6, .8, thud(95, .25))))
    # A stalk snaps, and the ears are gathered in.
    save("hay_golem", "harvest", .38, *[together((0, .9, noise(.03, 2200, 7000, .001, .025)), (.04, .7, rustle(.28, 2 + i))) for i in range(2)])


def clay():
    pat = lambda p: together((0, 1, thud(p)), (.01, .35, noise(.08, 300, 1600, .004, .06)))
    low = [1, .5, .2, .08]
    save("clay_golem", "ambient", .32, tone(.7, [92, 104, 88], low, .12, .35, .1), tone(.55, [84, 80, 96], low, .1, .3, .1), together((0, .8, pat(100)), (.2, .5, pat(115))))
    save("clay_golem", "step", .4, *[pat(p) for p in (78, 86, 72)])
    save("clay_golem", "hurt", .5, *[together((0, 1, pat(p)), (.02, .4, tone(.22, [140, 100], low, .02, .12))) for p in (125, 112)])
    save("clay_golem", "death", .55, together((0, .5, tone(.8, [120, 95, 60], low, .04, .5)), *[(.1 + .15 * i, .9 - .1 * i, pat(110 - 9 * i)) for i in range(5)]))
    save("clay_golem", "swing", .45, together((0, .6, noise(.3, 150, 900, .16, .12)), (.24, 1, pat(66))))


def mossy():
    low = [1, .55, .3, .12]
    hum = lambda *pitch: tone(1.1, list(pitch), low, .25, .55, .08, 5)
    save("mossy_golem", "ambient", .3, hum(98, 110, 98), hum(110, 104, 87), together((0, .7, grind(.6)), (.45, .5, stone(170))))
    save("mossy_golem", "step", .33, *[together((0, .8, grind(.22, 100, 600)), (.12, .7, stone(p))) for p in (130, 145, 120)])
    save("mossy_golem", "hurt", .48, *[together((0, 1, stone(p)), (.03, .5, stone(p * .7))) for p in (330, 290)])
    save("mossy_golem", "death", .55, together((0, .6, grind(1, 90, 900)), *[(.08 + .12 * i, .8, stone(120 + 220 * rng.random())) for i in range(7)]))
    # Warm and slow, a fifth and an octave, with leaves in it.
    save("mossy_golem", "heal", .26, *[together((0, .7, tone(1.3, [r, r], [1, .2, .05], .35, .7)), (.15, .5, tone(1.2, [r * 1.5] * 2, [1, .15], .35, .7)),
                                               (.3, .3, tone(1.1, [r * 2] * 2, [1, .1], .3, .7)), (.1, .07, noise(1.1, 2500, 6000, .5, .5))) for r in (196, 220)])


def amethyst():
    chimes = lambda pitches, gap: together(*[(gap * i, .8 - .08 * i, glass(p)) for i, p in enumerate(pitches)])
    save("amethyst_golem", "ambient", .24, chimes((1175, 1568), .18), chimes((1319, 988), .22), glass(1175, .9))
    save("amethyst_golem", "step", .16, *[glass(p, .22) for p in (1568, 1760, 1397)])
    save("amethyst_golem", "hurt", .4, *[together((0, .5, noise(.04, 3000, 9000, .001, .03)), (0, .9, glass(p, .35)), (.02, .6, glass(p * 1.19, .3))) for p in (1040, 930)])
    save("amethyst_golem", "death", .45, together(*[(.05 * i + .03 * rng.random(), .7, glass(700 + 1500 * rng.random(), .6)) for i in range(11)], (0, .3, noise(.3, 3000, 8000, .003, .25))))

    def hum(*melody):
        return together(*[(.55 * i, .7, tone(1, [p, p], [1, .22, .06], .22, .5, .12, 5.5)) for i, p in enumerate(melody)], *[(.55 * i, .06, glass(p * 4, .8)) for i, p in enumerate(melody)])
    save("amethyst_golem", "hum", .24, hum(294, 349, 392), hum(392, 349, 440), hum(349, 294, 262))
    save("amethyst_golem", "chime", .42, chimes((1175, 1480, 1760, 2349), .12))


def swamp():
    belly = [1, .8, .6, .4, .25, .12]

    def squelch(seconds=.25):
        return together((0, 1, noise(seconds, 180, 1300, .03, seconds * .6)), (.04, .7, bubble(170 + 60 * rng.random())), (seconds * .6, .5, bubble(260 + 80 * rng.random())))
    bubbles = lambda n: together(*[(.13 * i + .06 * rng.random(), .5 + .5 * rng.random(), bubble(130 + 190 * rng.random())) for i in range(n)])
    save("swamp_golem", "ambient", .38, bubbles(5), together((0, .8, tone(1, [58, 70, 52], belly, .2, .5, .35, 17)), (.4, .5, bubbles(3))), together((0, .5, bubbles(4)), (.1, .6, tone(.8, [66, 54], belly, .2, .4, .35, 15))))
    save("swamp_golem", "step", .42, *[together((0, .9, thud(p, .25)), (.05, .6, squelch())) for p in (58, 64, 53)])
    save("swamp_golem", "hurt", .52, *[together((0, 1, squelch(.2)), (0, .7, tone(.35, [p, p * .7], belly, .02, .2, .3, 23))) for p in (110, 96)])
    save("swamp_golem", "death", .6, together((0, .9, tone(1.4, [95, 70, 38], belly, .05, .8, .35, 14)), (.2, .5, bubbles(8)), (.9, .8, thud(48, .35)), (.9, .7, squelch(.4))))
    save("swamp_golem", "rise", .58, together((0, .7, noise(1.6, 90, 700, .7, .6)), (.2, .7, bubbles(9)), (.5, .7, tone(1.3, [45, 62, 78], belly, .5, .5, .35, 13)), (1.4, .8, squelch(.35))))
    # As the arm swings: a groan while it goes up, and the blow half a second later.
    save("swamp_golem", "attack", .6, together((0, .6, tone(.45, [60, 88], belly, .15, .1, .3, 19)), (.32, .5, noise(.18, 150, 800, .12, .05)), (.5, 1.2, thud(46, .4)), (.5, .8, squelch(.3))))


def obsidian():
    """Stone with glass in it: lower than the amethyst, clearer than the clay."""
    heavy = lambda p: together((0, 1, thud(p, .24)), (.005, .35, stone(p * 3.1)), (.01, .1, glass(p * 9, .3)))
    low = [1, .45, .25, .1]
    drop = lambda p: tone(.12, [p, p * 1.5], [1, .15], .004, .09)
    save("obsidian_golem", "ambient", .28, together((0, .8, tone(.9, [65, 73, 62], low, .2, .45, .1)), (.35, .14, glass(392, .8))),
         together((0, .6, grind(.5, 90, 420, 18)), (.4, .45, stone(150))), together((0, .5, tone(.6, [73, 69], low, .15, .3, .1)), (.5, .3, drop(620))))
    save("obsidian_golem", "step", .4, *[heavy(p) for p in (56, 62, 52)])
    save("obsidian_golem", "hurt", .48, *[together((0, 1, stone(p)), (0, .35, glass(p * 2.3, .35)), (.01, .5, thud(90))) for p in (260, 225)])
    save("obsidian_golem", "death", .55, together((0, .7, grind(1, 70, 600)), *[(.06 + .1 * i, .7, stone(110 + 160 * rng.random())) for i in range(7)],
                                                  *[(.1 + .09 * i, .25, glass(420 + 800 * rng.random(), .5)) for i in range(8)]))
    # Up and down again within half a second, as its arm goes.
    save("obsidian_golem", "swing", .52, together((0, .4, noise(.24, 110, 700, .12, .08)), (.2, 1.2, heavy(46)), (.21, .5, stone(120, .25))))


if __name__ == "__main__":
    for each in (hay, clay, mossy, amethyst, swamp, obsidian):
        each()
    events = {event: {"subtitle": f"subtitles.vailor_stonewake.{event}", "sounds": sounds} for event, sounds in made.items()}
    (ASSETS / "sounds.json").write_text(json.dumps(events, indent="\t") + "\n", newline="\n")

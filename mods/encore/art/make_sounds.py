"""Synthesises every sound of this mod from scratch: python make_sounds.py. Needs numpy and soundfile."""
from pathlib import Path

import numpy as np
import soundfile as sf

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/vailor_encore/sounds/entity"
RATE = 44100
rng = np.random.default_rng(2022)


def times(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def swell(t, attack, release):
    return np.minimum(1, t / attack) * np.minimum(1, np.maximum(0, t[-1] - t) / release)


def voice(seconds, pitch, harmonics, attack=.03, release=.1, breath=.02, flutter=0, flutter_hz=20):
    """pitch: frequencies glided through over the sound."""
    t = times(seconds)
    phase = 2 * np.pi * np.cumsum(np.interp(t / seconds, np.linspace(0, 1, len(pitch)), pitch)) / RATE
    wave = sum(a * np.sin((i + 1) * phase + i) for i, a in enumerate(harmonics))
    wave = wave * (1 - flutter + flutter * np.sin(2 * np.pi * flutter_hz * t)) + breath * rng.standard_normal(len(t))
    return wave * swell(t, attack, release)


def noise(seconds, low, high, attack=.01, release=.1):
    """Noise between two frequencies."""
    t = times(seconds)
    spectrum = np.fft.rfft(rng.standard_normal(len(t)))
    freq = np.fft.rfftfreq(len(t), 1 / RATE)
    spectrum *= np.exp(-np.maximum(0, low - freq) / (low * .3)) * np.exp(-np.maximum(0, freq - high) / (high * .3))
    wave = np.fft.irfft(spectrum, len(t))
    return wave / np.abs(wave).max() * swell(t, attack, release)


def knock(pitch, seconds=.14):
    """Stone on stone: a few tones that do not fit together and die at once."""
    t = times(seconds)
    wave = sum(a * np.sin(2 * np.pi * pitch * r * t) * np.exp(-t * d) for r, a, d in ((1, 1, 38), (1.71, .6, 55), (2.93, .4, 80), (4.3, .2, 120)))
    wave[:200] += rng.standard_normal(200) * .5 * np.linspace(1, 0, 200)
    return wave


def grind(seconds, low=140, high=900, grain=34):
    t = times(seconds)
    grains = .45 + .55 * np.interp(t * grain, np.arange(int(seconds * grain) + 2), rng.random(int(seconds * grain) + 2))
    return noise(seconds, low, high, .04, seconds * .4) * grains


def together(*parts):
    """parts: (start in seconds, loudness, wave)"""
    out = np.zeros(max(int(start * RATE) + len(wave) for start, _, wave in parts))
    for start, loud, wave in parts:
        at = int(start * RATE)
        out[at:at + len(wave)] += loud * wave
    return out


def save(name, wave, peak=.6):
    path = OUT / f"{name}.ogg"
    path.parent.mkdir(parents=True, exist_ok=True)
    wave = np.tanh(wave / np.abs(wave).max() * 1.2)
    wave = np.concatenate([wave / np.abs(wave).max() * peak, np.zeros(400)])
    with sf.SoundFile(path, "w", RATE, 1, format="OGG", subtype="VORBIS") as file:
        for i in range(0, len(wave), 4096):
            file.write(wave[i:i + 4096].astype("float32"))


def golem():
    hum = [1, .4, .25, .1]
    save("tuff_golem/wake1", together((0, .8, grind(.5)), (.18, .5, knock(310)), (.42, .5, voice(.3, [210, 330], hum))))
    save("tuff_golem/wake2", together((0, .8, grind(.6, 120, 700)), (.3, .5, knock(270)), (.5, .5, voice(.32, [190, 260, 340], hum))))
    save("tuff_golem/settle", together((0, .7, grind(.35)), (.3, 1, knock(150, .25)), (.02, .35, voice(.35, [280, 170], hum))))
    save("tuff_golem/nod", together((0, .5, voice(.14, [260, 300], hum)), (.17, .5, voice(.18, [320, 280], hum)), (0, .4, knock(420))))
    save("tuff_golem/take", together((0, .6, knock(480)), (.08, .6, voice(.13, [300, 330], hum)), (.22, .7, voice(.22, [400, 470], hum))))
    save("tuff_golem/give", together((0, .7, voice(.13, [420, 390], hum)), (.14, .6, voice(.2, [330, 290], hum)), (.3, .4, knock(380))))
    for i, pitch in enumerate((190, 215, 170), 1):
        save(f"tuff_golem/step{i}", together((0, 1, knock(pitch)), (.02, .3, grind(.1))), .45)
    save("tuff_golem/hurt1", together((0, 1, knock(520)), (.03, .7, knock(350)), (.03, .4, voice(.2, [340, 250], hum))))
    save("tuff_golem/hurt2", together((0, 1, knock(470)), (.04, .7, knock(610)), (.03, .4, voice(.2, [310, 230], hum))))
    save("tuff_golem/death", together((0, .7, grind(.9, 100, 1200)), *[(.05 + .11 * i + .03 * rng.random(), .8, knock(150 + 350 * rng.random())) for i in range(7)],
                                     (0, .4, voice(.6, [300, 210, 120], hum))))


def glare():
    def rustle(seconds, times_=3):
        return together(*[(i * seconds / times_, .5 + .5 * rng.random(), noise(seconds / times_ * 1.3, 2500, 7500, .02, .06)) for i in range(times_)])
    mumble = [1, .7, .5, .35, .2, .1]
    save("glare/ambient1", together((0, .5, rustle(.4)), (.1, .4, voice(.3, [300, 380, 340], mumble[:3]))), .4)
    save("glare/ambient2", together((0, .6, rustle(.5, 4)), (.2, .35, voice(.25, [360, 320], mumble[:3]))), .4)
    save("glare/ambient3", rustle(.45, 5), .35)
    save("glare/grumble1", together((0, .3, rustle(.6, 6)), (0, .8, voice(.65, [170, 140, 165, 120], mumble, flutter=.35, flutter_hz=23))))
    save("glare/grumble2", together((0, .3, rustle(.5, 5)), (0, .8, voice(.2, [180, 150], mumble, flutter=.3, flutter_hz=26)), (.24, .8, voice(.4, [160, 115], mumble, flutter=.4, flutter_hz=21))))
    save("glare/grumble3", together((0, .3, rustle(.5, 5)), (0, .8, voice(.55, [130, 175, 125], mumble, flutter=.35, flutter_hz=19))))
    save("glare/eat", together(*[(.13 * i, 1, noise(.09, 900, 3500, .005, .05)) for i in range(4)]))
    save("glare/hurt1", together((0, .5, rustle(.25, 2)), (0, .8, voice(.22, [420, 300], mumble))))
    save("glare/hurt2", together((0, .5, rustle(.25, 2)), (0, .8, voice(.22, [390, 340, 260], mumble))))
    save("glare/death", together((0, .6, rustle(.8, 6)), (0, .8, voice(.7, [380, 300, 160], mumble, release=.4))))


def moobloom():
    low = [1, .9, .7, .5, .35, .25, .15, .1]
    save("moobloom/ambient1", voice(1.1, [165, 215, 205, 160], low, .12, .4, .03, .08, 17))
    save("moobloom/ambient2", voice(1.3, [150, 195, 200, 185, 140], low, .15, .5, .03, .08, 15))
    save("moobloom/ambient3", voice(.8, [180, 225, 190], low, .1, .3, .03, .08, 18))
    bell = lambda pitch: voice(.4, [pitch, pitch], [1, .15, .08], .005, .39, 0)
    save("moobloom/bloom", together((0, .5, noise(.25, 2500, 7000, .05, .15)), (.05, .6, bell(880)), (.14, .6, bell(1109)), (.23, .6, bell(1319))), .45)
    save("moobloom/shear", together(*[(.14 * i, .8, noise(.07, 3000, 9000, .003, .05)) for i in range(3)], (.05, .5, noise(.4, 1500, 5000, .05, .3))))
    save("moobloom/hurt1", voice(.4, [250, 230, 170], low, .02, .2, .05, .12, 28))
    save("moobloom/hurt2", voice(.35, [225, 240, 180], low, .02, .2, .05, .12, 26))
    save("moobloom/death", voice(1.1, [230, 200, 150, 95], low, .03, .6, .05, .12, 20))


def rascal():
    throat = [1, .55, .3, .2, .08]

    def giggle(pitches, gap=.11):
        return together(*[(gap * i, .9 - .08 * i, voice(.1, [pitch * .94, pitch * 1.08, pitch * .9], throat, .012, .05, .03)) for i, pitch in enumerate(pitches)])
    save("rascal/giggle1", giggle([620, 680, 640, 720, 660]))
    save("rascal/giggle2", giggle([560, 640, 700, 760], .12))
    save("rascal/giggle3", giggle([700, 650, 600, 650, 700, 760], .095))
    # Three short calls going up: over there.
    save("rascal/tell", together((0, .8, voice(.13, [430, 520], throat)), (.18, .8, voice(.13, [520, 620], throat)), (.36, 1, voice(.3, [640, 860, 820], throat, release=.15))))
    save("rascal/found1", together((0, 1, voice(.22, [480, 900, 760], throat)), (.26, .7, giggle([720, 660, 620]))))
    save("rascal/found2", together((0, 1, voice(.18, [540, 980], throat)), (.22, .7, giggle([680, 740, 640]))))
    bell = lambda pitch: voice(.35, [pitch, pitch], [1, .2, .1], .005, .33, 0)
    save("rascal/present", together((0, .5, noise(.2, 900, 4000, .03, .1)), (.08, .7, giggle([600, 700, 800])), (.3, .4, bell(988)), (.4, .4, bell(1319)), (.5, .5, bell(1568))))
    save("rascal/hurt1", voice(.25, [760, 520], throat, .01, .12, .06))
    save("rascal/hurt2", voice(.22, [820, 600, 560], throat, .01, .1, .06))
    save("rascal/death", together((0, 1, voice(.6, [720, 560, 330], throat, .01, .35, .06)), (.35, .4, noise(.3, 300, 1200))))


def meerkat():
    chirp = [1, .3, .15]
    save("meerkat/ambient1", together((0, .8, voice(.07, [1100, 1350], chirp)), (.12, .8, voice(.08, [1150, 1300], chirp))), .35)
    save("meerkat/ambient2", voice(.16, [900, 1150, 1050], chirp, flutter=.3, flutter_hz=38), .35)
    save("meerkat/ambient3", together(*[(.09 * i, .7, voice(.06, [1000 + 60 * i, 1180 + 60 * i], chirp)) for i in range(3)]), .35)
    # A bark, over and over: nothing else in the desert sounds like it.
    bark = lambda pitch: voice(.11, [pitch, pitch * 1.5, pitch * .8], [1, .8, .6, .4, .25], .006, .05, .09)
    save("meerkat/alarm1", together(*[(.17 * i, 1, bark(820)) for i in range(5)]), .75)
    save("meerkat/alarm2", together(*[(.16 * i, 1, bark(880 - 20 * (i % 2))) for i in range(5)]), .75)
    for i in (1, 2):
        save(f"meerkat/dig{i}", together(*[(.09 * j, .7 + .3 * rng.random(), noise(.09, 700, 5000, .01, .06)) for j in range(3)]), .4)
    save("meerkat/eat", together(*[(.1 * i, 1, noise(.06, 1200, 5000, .004, .04)) for i in range(4)]), .4)
    save("meerkat/hurt1", voice(.18, [1300, 800], chirp, .008, .08, .06))
    save("meerkat/hurt2", voice(.16, [1200, 1400, 900], chirp, .008, .08, .06))
    save("meerkat/death", voice(.5, [1250, 900, 500], chirp, .01, .3, .06))


def iceologer():
    nose = [1, .9, .5, .6, .25, .15]
    save("iceologer/ambient1", together((0, .8, voice(.3, [150, 175, 160], nose, .04, .1, .05)), (.34, .8, voice(.35, [170, 140, 125], nose, .04, .15, .05))), .5)
    save("iceologer/ambient2", voice(.7, [135, 160, 145, 170, 130], nose, .05, .2, .05, .12, 9), .5)
    save("iceologer/ambient3", together((0, .8, voice(.22, [180, 150], nose, .03, .1, .05)), (.27, .8, voice(.22, [160, 185], nose, .03, .1, .05)), (.55, .8, voice(.3, [150, 120], nose, .03, .15, .05))), .5)
    save("iceologer/hurt1", voice(.3, [210, 260, 170], nose, .01, .15, .08))
    save("iceologer/hurt2", voice(.28, [240, 180], nose, .01, .15, .08))
    save("iceologer/death", voice(1, [230, 200, 140, 80], nose, .02, .5, .08, .15, 14))
    glass = lambda pitch, seconds=.5: voice(seconds, [pitch, pitch * .995], [1, 0, .35, 0, .2], .004, seconds - .01, 0)
    save("iceologer/cast", together((0, .8, voice(.8, [120, 150, 220, 300], nose, .08, .25, .05)), *[(.12 * i, .3, glass(1200 + 210 * i)) for i in range(5)]))
    save("iceologer/ice_rise", together((0, .9, grind(1.3, 200, 1600, 26)), *[(.2 * i, .25, glass(700 + 130 * i, .7)) for i in range(5)]))
    save("iceologer/ice_crack", together(*[(at, loud, knock(pitch, .1)) for at, loud, pitch in ((0, 1, 1900), (.05, .8, 2600), (.11, 1, 1500), (.24, .9, 2200), (.29, .7, 3000))],
                                         (0, .3, noise(.4, 2500, 9000, .002, .3))), .8)
    save("iceologer/ice_fall", voice(.55, [1500, 900, 480], [1, .1], .05, .1, .25), .6)
    for i in (1, 2):
        save(f"iceologer/ice_break{i}", together((0, 1, noise(.5, 90, 900, .002, .45)), (0, .9, noise(.7, 2500, 11000, .002, .6)),
                                                 *[(.03 + .4 * rng.random(), .35, glass(1500 + 2500 * rng.random(), .25)) for _ in range(12)]), .8)


def wildfire():
    iron = lambda pitch, seconds=.7: together((0, .8, voice(seconds, [pitch, pitch * .99], [1, 0, .5, 0, .35, 0, .25], .003, seconds - .01, 0)), (0, .4, voice(seconds, [pitch * 1.47, pitch * 1.46], [1, .3], .003, seconds - .01, 0)), (0, .6, knock(pitch * 2)))
    roar = [1, .9, .8, .6, .5, .35, .25, .2]
    crackle = lambda seconds, count: together((0, .35, noise(seconds, 200, 1500, .1, seconds * .4)), *[(rng.random() * seconds * .8, .5 + .5 * rng.random(), noise(.03, 1500, 8000, .001, .025)) for _ in range(count)])
    save("wildfire/ambient1", together((0, .8, crackle(1.2, 14)), (.1, .35, voice(.9, [70, 90, 65], roar, .3, .4, .1))), .45)
    save("wildfire/ambient2", together((0, .8, crackle(1.4, 18)), (.2, .35, voice(.9, [85, 65, 75], roar, .3, .4, .1))), .45)
    save("wildfire/ambient3", crackle(1.1, 20), .45)
    save("wildfire/call", together((0, 1, voice(1.3, [90, 160, 190, 130], roar, .1, .5, .15, .2, 24)), (0, .3, iron(330, 1.2))), .8)
    save("wildfire/clang1", iron(520))
    save("wildfire/clang2", iron(466))
    save("wildfire/shield_break", together((0, 1, iron(392, 1)), (0, 1, noise(.4, 300, 4000, .002, .35)), *[(.1 + .09 * i, .5, iron(700 + 300 * rng.random(), .35)) for i in range(5)]), .85)
    save("wildfire/reel", together((0, 1, voice(1.4, [220, 170, 120, 70], roar, .05, .7, .15, .3, 13)), (.2, .3, iron(262, 1)), (0, .4, crackle(1.4, 16))), .8)
    save("wildfire/warn_wave", together(*[(.32 * i, .5 + .17 * i, iron(294 * 1.19 ** i, .5)) for i in range(4)], (0, .7, noise(1.5, 100, 900, 1.3, .1))), .8)
    save("wildfire/wave", together((0, 1, noise(.9, 50, 400, .002, .8)), (0, .7, noise(1.1, 400, 3000, .05, .9)), (0, .5, iron(196, .8))), .9)
    save("wildfire/warn_volley", together((0, .9, noise(1.2, 700, 3500, 1.1, .08)), (0, .7, voice(1.2, [150, 200, 330], roar, .9, .1, .1))), .75)
    for i in (1, 2):
        save(f"wildfire/shoot{i}", together((0, 1, noise(.45, 250, 2200, .01, .4)), (0, .5, voice(.3, [260, 120 - 10 * i], roar, .01, .25))), .6)
    save("wildfire/hurt1", together((0, 1, voice(.4, [210, 150], roar, .01, .25, .2)), (0, .3, crackle(.4, 6))))
    save("wildfire/hurt2", together((0, 1, voice(.4, [180, 220, 140], roar, .01, .25, .2)), (0, .3, crackle(.4, 6))))
    save("wildfire/death", together((0, 1, voice(1.9, [230, 190, 110, 50], roar, .03, 1.1, .2, .3, 15)), (.3, .8, noise(1.6, 500, 6000, .4, 1.1)), *[(.3 + .25 * i, .4, iron(500 - 70 * i, .5)) for i in range(4)]), .85)


def barnacle():
    wet = [1, .8, .6, .3, .2]
    bubbles = lambda seconds, count: together((0, .05, noise(seconds, 100, 500)), *[(rng.random() * seconds * .85, .4 + .6 * rng.random(), voice(.07, [p, p * 1.9], [1, .1], .008, .04, 0)) for p in 180 + 420 * rng.random(count)])
    for i in (1, 2, 3):
        save(f"barnacle/ambient{i}", together((0, .8, bubbles(.8, 5 + i)), (.1, .3, voice(.5, [70, 95 - 8 * i, 60], wet, .1, .2, .05, .3, 11))), .45)
    save("barnacle/gape", together((0, .9, grind(1.4, 80, 600, 18)), (.2, .8, voice(1.2, [55, 80, 105], wet, .3, .2, .08, .4, 9)), (.3, .5, bubbles(1, 10))), .8)
    save("barnacle/lash", together((0, 1, noise(.35, 400, 3000, .01, .3)), (0, .7, voice(.25, [160, 480], wet, .01, .12, .1))), .7)
    save("barnacle/catch", together((0, 1, noise(.12, 200, 1800, .002, .1)), (.03, .7, voice(.3, [320, 130], wet, .005, .2, .1)), (.1, .4, bubbles(.5, 6))), .7)
    save("barnacle/snap", together((0, 1, noise(.08, 900, 6000, .001, .07)), (.02, .8, voice(.35, [700, 180, 240, 120], wet, .004, .2, .08))), .7)
    save("barnacle/bite", together((0, 1, knock(130, .3)), (.02, .8, noise(.2, 200, 2500, .002, .18)), (.05, .5, knock(210))), .8)
    save("barnacle/hurt1", together((0, .6, knock(260)), (.02, .9, voice(.35, [150, 95], wet, .01, .2, .1, .3, 24))))
    save("barnacle/hurt2", together((0, .6, knock(230)), (.02, .9, voice(.35, [120, 160, 90], wet, .01, .2, .1, .3, 22))))
    save("barnacle/death", together((0, .9, voice(1.2, [140, 110, 45], wet, .02, .7, .1, .3, 14)), (.2, .7, bubbles(1.2, 16)), (.8, .8, knock(110, .4))))


def great_hunger():
    gut = [1, .9, .6, .5, .3, .2, .1]
    for i in (1, 2):
        save(f"great_hunger/ambient{i}", voice(1.1 + .2 * i, [48, 62, 44, 58 + 4 * i, 42], gut, .15, .5, .04, .6, 8 + 2 * i), .45)
    save("great_hunger/gape", together((0, .8, grind(.9, 100, 900, 22)), (.1, .8, voice(.8, [60, 85, 120], gut, .15, .2, .08, .4, 12))), .7)
    for i in (1, 2):
        save(f"great_hunger/snap{i}", together((0, 1, knock(120 + 15 * i, .3)), (0, .7, noise(.15, 200, 3000, .001, .13)), (.03, .5, knock(260))), .7)
        save(f"great_hunger/chew{i}", together((0, 1, noise(.14, 250, 2200, .02, .1)), (.16, .8, noise(.12, 350, 2800, .02, .08)), (0, .3, voice(.25, [70, 60 + 8 * i], gut))), .5)
    save("great_hunger/burp", voice(.6, [75, 98, 84, 60], gut, .02, .25, .1, .7, 31), .7)
    save("great_hunger/hurt1", voice(.4, [130, 85], gut, .01, .2, .12, .3, 26))
    save("great_hunger/hurt2", voice(.38, [105, 140, 80], gut, .01, .2, .12, .3, 24))
    save("great_hunger/death", together((0, 1, voice(1.4, [120, 95, 70, 35], gut, .03, .8, .1, .4, 13)), (.7, .5, grind(.8, 90, 700))))


def termite():
    tick = lambda pitch: noise(.018, pitch, pitch * 2.2, .001, .015)
    for i, beats in enumerate(((0, .05, .1, .22, .27), (0, .06, .19, .24, .29, .34), (0, .09, .14)), 1):
        save(f"termite/ambient{i}", together(*[(at, .6 + .4 * rng.random(), tick(2400 + 900 * rng.random())) for at in beats]), .3)
    for i in (1, 2):
        save(f"termite/gnaw{i}", together(*[(.07 * j, .6 + .4 * rng.random(), noise(.06, 600, 3200, .004, .045)) for j in range(5)], (0, .3, grind(.4, 300, 1500, 40))), .4)
    save("termite/store", together((0, .8, noise(.16, 200, 1400, .01, .12)), (.12, .7, knock(300)), *[(.25 + .05 * i, .4, tick(3000)) for i in range(4)]), .4)
    save("termite/hurt1", together((0, 1, voice(.16, [1700, 1100], [1, .6, .5, .3], .004, .1, .2, .4, 60)), (0, .5, tick(2500))), .5)
    save("termite/hurt2", together((0, 1, voice(.15, [1500, 1800, 1200], [1, .6, .5, .3], .004, .1, .2, .4, 66)), (0, .5, tick(2700))), .5)
    save("termite/death", together((0, 1, voice(.45, [1600, 900, 500], [1, .6, .5, .3], .004, .3, .2, .5, 40)), *[(.1 + .09 * i, .4, tick(2200)) for i in range(4)]), .5)


def firefly():
    chime = lambda pitch, seconds=.6: voice(seconds, [pitch, pitch], [1, .1], .08, seconds * .7, 0)
    save("firefly/ambient1", together(*[(.35 * i, .5, chime(p, .9)) for i, p in enumerate((1568, 1760, 1319))], (0, .06, noise(1.6, 3000, 7000, .5, .8))), .2)
    save("firefly/ambient2", together(*[(.4 * i, .5, chime(p, .9)) for i, p in enumerate((1319, 1976))], (0, .06, noise(1.4, 3000, 7000, .5, .7))), .2)
    save("firefly/hurt", together(*[(.03 * i, .6, chime(2100 - 170 * i, .2)) for i in range(5)]), .35)
    pop = lambda: together((0, 1, voice(.09, [420, 900], [1, .3], .003, .05, 0)), (0, .5, noise(.03, 800, 4000, .001, .025)))
    save("firefly/catch", together((0, .5, noise(.15, 1200, 5000, .05, .08)), (.14, .9, pop()), *[(.25 + .07 * i, .4, chime(p, .4)) for i, p in enumerate((1319, 1568, 2093))]), .5)
    save("firefly/release", together((0, .9, pop()), *[(.1 + .08 * i, .4, chime(p, .5)) for i, p in enumerate((2093, 1760, 1568, 2349))]), .5)


if __name__ == "__main__":
    golem()
    glare()
    moobloom()
    rascal()
    meerkat()
    iceologer()
    wildfire()
    barnacle()
    great_hunger()
    termite()
    firefly()

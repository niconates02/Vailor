"""The four voices of the house elves, made from nothing: a throat, the shape of a mouth, and breath. What they say is no language.
Each noise is a file of its own, a second long at most. Needs numpy, scipy and soundfile. Run it from anywhere: python elf_voice.py"""
import json
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import soundfile
from scipy.ndimage import gaussian_filter1d
from scipy.signal import butter, lfilter, resample_poly, sosfilt

RATE = 88200  # twice what is written, so that the throat does not whistle
STEP = 128  # samples for which the mouth holds still

# Where the mouth rings, how loud the throat is, how loud the breath, and how closed the nose leaves it (0 open to 1 only the nose).
SHAPES = {
    "a": (730, 1090, 2440, 1, 0, 0), "A": (660, 1500, 2450, 1, 0, 0), "e": (530, 1750, 2480, .9, 0, 0), "i": (300, 2200, 2950, .75, 0, 0),
    "o": (520, 850, 2400, .95, 0, 0), "u": (330, 850, 2240, .8, 0, 0), "x": (560, 1200, 2400, .85, 0, 0), "r": (440, 1250, 1650, .7, 0, 0),
    "l": (360, 1250, 2700, .6, 0, 0), "w": (310, 680, 2200, .6, 0, 0), "y": (280, 2150, 2900, .6, 0, 0),
    "m": (260, 950, 2200, .55, 0, 1), "n": (270, 1450, 2350, .55, 0, 1), "N": (280, 1900, 2500, .5, 0, 1),
    "b": (250, 750, 2200, .16, 0, 0), "d": (260, 1650, 2600, .16, 0, 0), "g": (260, 1500, 2000, .16, 0, 0),
    "h": (560, 1300, 2450, .12, .8, 0), "z": (300, 1700, 2600, .4, .35, 0), "_": (500, 1300, 2400, 0, 0, 0), "?": (560, 1200, 2400, 0, 0, 0),
}
BURSTS = {"p": (900, .5), "t": (3800, .7), "k": (1900, .8)}
HISSES = {"s": (5200, 7600, .3), "S": (2600, 4600, .35), "f": (1500, 7000, .14)}


@dataclass(frozen=True)
class Throat:
    pitch: float
    mouth: float  # how much higher than a grown man's it rings: small mouths ring high
    breath: float
    rasp: float  # a second, uneven flutter over the first
    creak: float  # how much weaker every other beat is
    nose: float  # how much of everything goes through it
    dull: float  # Hz above which the throat is weak
    shake: float  # an old voice does not hold its pitch
    pace: float = 1
    slow: float = 28  # ms the mouth takes from one shape to the next


def say(t: Throat, words: str, seed=1, loud=1.0):
    """words: sounds as "m80 o200^1.2 k60": which, how many ms, and how high against its usual pitch (kept until changed)."""
    rnd = np.random.default_rng(seed)
    tracks, bursts, high, at = [], [], 1.0, 0
    for word in words.split():
        name, rest = word[0], word[1:]
        ms, _, height = rest.partition("^")
        high = float(height) if height else high
        frames = max(1, round(float(ms) / t.pace / 1000 * RATE / STEP))
        if name in BURSTS or name in HISSES:
            bursts.append((name, at, frames))
            row = (*SHAPES["_"][:3], 0, .1 if name in BURSTS else 0, 0, high)
        else:
            row = (*SHAPES[name], high)
        tracks += [row] * frames
        at += frames
    tail = round(.12 * RATE / STEP)
    tracks += [(*tracks[-1][:3], 0, 0, tracks[-1][5], high * .92)] * tail
    m = np.array(tracks, float)
    # The mouth is slow, the throat quicker.
    ms = RATE / STEP / 1000
    for i in (0, 1, 2, 5):
        m[:, i] = gaussian_filter1d(m[:, i], t.slow * ms, mode="nearest")
    m[:, 3] = gaussian_filter1d(m[:, 3], 16 * ms, mode="constant")
    m[:, 4] = gaussian_filter1d(m[:, 4], 10 * ms, mode="constant")
    m[:, 6] = gaussian_filter1d(m[:, 6], 45 * ms, mode="nearest")
    n = len(m) * STEP
    wide = lambda column: np.interp(np.arange(n), np.arange(len(m)) * STEP + STEP / 2, column)
    voiced, breathy = wide(m[:, 3]), wide(m[:, 4])

    # The throat: every beat opens slowly and shuts at once, and no two are alike.
    time = np.arange(n) / RATE
    drift = gaussian_filter1d(rnd.standard_normal(n // 200 + 9), 5)[: n // 200 + 9]
    drift = np.interp(np.arange(n) / 200, np.arange(len(drift)), drift / (np.abs(drift).max() + 1e-9))
    pitch = t.pitch * wide(m[:, 6]) * (1 + t.shake * (.6 * drift + .5 * np.sin(2 * np.pi * 5.6 * time + rnd.uniform(0, 6))))
    beats = np.cumsum(pitch / RATE)
    which = beats.astype(int)
    lots = which[-1] + 2
    jitter = 1 + (.012 + .05 * t.rasp) * rnd.standard_normal(lots)
    force = (1 + (.05 + .22 * t.rasp) * rnd.standard_normal(lots)) * np.where(np.arange(lots) % 2, 1 - t.creak, 1)
    part = np.clip((beats - which) * jitter[which], 0, 1)
    open_for = .62 - .22 * t.creak
    shut = np.where(part < open_for, 0, np.exp(-(part - open_for) / .035))
    pulse = np.where(part < open_for, part / open_for * (2 - 3 * part / open_for), -shut) * force[which]
    source = lfilter(*butter(1, t.dull / (RATE / 2)), pulse)
    if t.rasp:
        flutter = lfilter(*butter(2, 95 / (RATE / 2)), rnd.standard_normal(n))
        source *= 1 + 1.1 * t.rasp * np.clip(flutter / flutter.std(), -1.4, 1.4) * .6
    air = lfilter(*butter(1, [500 / (RATE / 2), 7000 / (RATE / 2)], "band"), rnd.standard_normal(n))
    source = source * voiced + air * (.22 * t.breath * voiced * (.35 + .65 * (part < open_for)) + .22 * breathy)

    # The mouth: five places where it rings, one after the other.
    nose = np.clip(m[:, 5] + t.nose * (1 - m[:, 5]), 0, 1)
    out = source
    for k, (base, width) in enumerate(((None, 75), (None, 100), (None, 150), (3500, 240), (4500, 320))):
        states, piece = np.zeros(2), np.empty(n)
        for f in range(len(m)):
            hz = min((m[f, k] if base is None else base) * (1 + (t.mouth - 1) * (.55 if k == 0 else 1)), RATE * .42)
            bw = width * t.mouth * (1 + 1.3 * nose[f] + .5 * t.breath)
            r = np.exp(-np.pi * bw / RATE)
            a1, a2 = -2 * r * np.cos(2 * np.pi * hz / RATE), r * r
            span = slice(f * STEP, (f + 1) * STEP)
            piece[span], states = lfilter([1 + a1 + a2], [1, a1, a2], out[span], zi=states)
        out = piece
    # Through the nose there is a hum below and a hole in the middle.
    hum = sosfilt(butter(2, [200, 420 * t.mouth], "band", fs=RATE, output="sos"), source)
    hole = sosfilt(butter(1, [750 * t.mouth, 1150 * t.mouth], "band", fs=RATE, output="sos"), out)
    share = wide(nose)
    out = out - .75 * share * hole + .5 * share * hum
    out = np.diff(out, prepend=0) * 9 + out * .35  # lips
    level = np.abs(out).max() + 1e-9
    out = out / level
    for name, start, frames in bursts:
        a, length = start * STEP, frames * STEP
        if name in BURSTS:
            centre, much = BURSTS[name]
            size, begin = int(.022 * RATE), a + max(0, length - int(.022 * RATE))
            band = [centre * .6 * t.mouth, min(centre * 1.7 * t.mouth, RATE * .45)]
            shape = np.exp(-np.arange(size) / (.006 * RATE))
        else:
            low, top, much = HISSES[name]
            size, begin, band = length, a, [low, min(top * t.mouth, RATE * .45)]
            shape = np.sin(np.pi * np.arange(size) / size) ** .7
        puff = sosfilt(butter(2, band, "band", fs=RATE, output="sos"), rnd.standard_normal(size + 400))[400:] * shape
        out[begin:begin + size] += (puff / (np.abs(puff).max() + 1e-9) * much * .4)[: n - begin]
    out = np.tanh(1.5 * out / np.abs(out).max())
    out = sosfilt(butter(2, 110, "high", fs=RATE, output="sos"), out)
    fade = int(.012 * RATE)
    out[:fade // 3] *= np.linspace(0, 1, fade // 3); out[-fade:] *= np.linspace(1, 0, fade)
    return out / np.abs(out).max() * .8 * loud


OLD = Throat(pitch=104, mouth=1.1, breath=.5, rasp=.28, creak=.3, nose=.35, dull=1100, shake=.04, slow=36)
VOICES = {
    5: ("hummer", Throat(pitch=150, mouth=1.2, breath=.25, rasp=.1, creak=.08, nose=.75, dull=1500, shake=.03, slow=40), {
        "mutter1": "N150^1.05 m200^1.2 m180^.95", "mutter2": "m110^1 x170^1.12 m260^.9", "mutter3": "x120^1.15 m120^1 _60 m300^1.08 m80^.9",
        "job1": "m90^1 m190^1.35", "job2": "h40^1.1 m240^1.1 m60^.95", "unhappy1": "m180^1.05 x260^.95 m240^.72", "content1": "m220^1 m200^1.25 m380^1.12",
        "hurt1": "m30^1.5 x140^1.75 m70^1.2", "hurt2": "x40^1.6 u150^1.5 m60^1.1", "death": "x140^1.6 u260^1.2 m380^.7"}),
    6: ("mumbler", OLD, {
        "mutter1": "m120^1 u130^1.1 m90^1 x140^.98 w60 u180^.84", "mutter2": "x110^1.08 m70 _50 m80^.98 o150^1.06 m200^.82", "mutter3": "h60^1 u150^1.12 l60 x120^.95 m220^.8",
        "job1": "h50^1 m70^1.05 x210^1.2 m60^1.05", "job2": "x70^1.1 _50 x220^.92", "unhappy1": "x260^1.05 r140^.92 u320^.7", "content1": "m260^1 x120^1.15 m420^1.02",
        "hurt1": "h20^1.6 x170^1.85 h90^1.3", "hurt2": "u40^1.5 o170^1.7 h110^1.15", "death": "o220^1.6 x320^1.1 h260^.7"}),
    7: ("gremlin", Throat(pitch=235, mouth=1.42, breath=.55, rasp=.5, creak=.35, nose=.25, dull=1900, shake=.06, slow=20), {
        "mutter1": "x70^1 _45 x65^1.12 _40 x110^.92", "mutter2": "y40^1.1 e120^1.25 w40 x110^.9", "mutter3": "h45^1.2 x60^1.25 _35 h40 x60^1.12 _35 h40 x90^.95",
        "job1": "e60^1.1 y30 i100^1.5", "job2": "x55^1.1 _35 e130^1.3", "unhappy1": "n60^1.1 e190^1.15 r120^.9 x200^.72", "content1": "h45^1.1 i60^1.3 _30 h45 i60^1.4 _30 h45 i120^1.2",
        "hurt1": "i50^1.6 A130^1.9 h60^1.3", "hurt2": "e35^1.7 i120^1.85 x60^1.2", "death": "i110^1.8 e220^1.4 x260^.75"}),
    8: ("wheezer", Throat(pitch=170, mouth=1.28, breath=1.9, rasp=.4, creak=.2, nose=.2, dull=800, shake=.08, slow=36), {
        "mutter1": "h140^1.05 x200^1.1 h180^.85", "mutter2": "o150^1.12 h90 _60 x140^.98 h160^.85", "mutter3": "h110^1 u220^1.15 m140^.95 h120",
        "job1": "h70^1.05 A190^1.3 h70", "job2": "x90^1.1 h50 _40 x150^1.18 h80", "unhappy1": "h160^1.1 a260^1.05 x220^.8 h260^.65", "content1": "h90^1 m240^1.12 a160^1.2 h220^1",
        "hurt1": "h30^1.6 a120^1.8 h140^1.3", "hurt2": "o50^1.6 A140^1.7 h130^1.2", "death": "a180^1.6 h160^1.2 x260^.9 h360^.6"}),
}


def written(sound, loud=-19):
    """Clear enough for small speakers: less of the hum, and more of what makes it a voice. All of them are equally loud."""
    low = sosfilt(butter(1, 420, "low", fs=RATE, output="sos"), sound)
    clear = sosfilt(butter(2, [600, 3800], "band", fs=RATE, output="sos"), sound)
    out = resample_poly(sound - .6 * low + 3.2 * clear, 1, 2)
    level = np.sqrt((out[: len(out) // 882 * 882].reshape(-1, 882) ** 2).mean(1))
    out *= 10 ** (loud / 20) / np.sqrt((level[level > level.max() * .1] ** 2).mean())
    return np.where(np.abs(out) > .6, np.sign(out) * (.6 + .3 * np.tanh((np.abs(out) - .6) / .3)), out)


if __name__ == "__main__":
    assets, events = Path(__file__).resolve().parents[1] / "src/main/resources/assets/vailor_household", {}
    for number, (voice, throat, words) in VOICES.items():
        folder = assets / "sounds/entity/elf" / voice
        folder.mkdir(parents=True, exist_ok=True)
        for i, (name, said) in enumerate(words.items()):
            soundfile.write(folder / f"{name}.ogg", written(say(throat, said, seed=10 * number + i), -23 if "content" in name else -19).astype("float32"), RATE // 2, format="OGG", subtype="VORBIS")
            what = name.rstrip("0123456789")
            events.setdefault(f"entity.elf.{voice}.{what}", {"subtitle": f"subtitles.vailor_household.entity.elf.{what}", "sounds": []})["sounds"].append(f"vailor_household:entity/elf/{voice}/{name}")
    (assets / "sounds.json").write_text(json.dumps(events, indent="\t") + "\n", encoding="utf8", newline="\n")

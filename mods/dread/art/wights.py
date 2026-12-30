"""The wights and the Latchwight with a face: skin, rags and hair on one texture each, and what glows on a second. Run: python wights.py [sheets]

Cloth and hair are drawn almost white: the game colours them for every creature anew (Attire). The boxes come from the models through
WightDump.java, so run this again after changing any of them. With "sheets" it also draws, without the game: wights_many.png (twelve of
each kind), wights_moves.png (how they move) and wights_scale.png (beside a player). Needs the classpath that preview.py leaves behind.
"""
import os
import random
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import preview as p
from canvas import ART, box, save

SIZE = 128
KINDS = ("tall_wight", "crawling_wight", "squatting_wight", "faced_latchwight")
SOURCES = ("Attire", "WightRenderState", "Cut", "WightBody", "WightModel", "TallWightModel", "CrawlingWightModel", "SquattingWightModel", "FacedLatchwightModel")

FLESH = [(104, 68, 47), (134, 92, 63), (162, 118, 82), (184, 141, 100), (201, 162, 119), (215, 181, 139)]
HIDE = [(100, 69, 48), (122, 87, 60), (142, 104, 73), (160, 121, 86)]
EARTH = [(42, 27, 20), (54, 36, 26), (68, 46, 33)]
VEIN = (160, 104, 84)
# . skin, s and d shadow, k black, o the dark of a socket, w the white of an eye, l and r lids and lips, t tooth
INKS = {"s": (158, 113, 79), "d": (124, 82, 57), "k": (34, 20, 15), "o": (82, 48, 36), "w": (232, 218, 184), "l": (184, 112, 94), "r": (146, 78, 66), "t": (208, 188, 140)}
FACES = {
    "tall_wight": {
        "skull": "....... ..ss... ..sss.. ....... ll...ll kw...wk sl...ls .s...s. d.....d",
        "cheeks": ".s.s. d.s.d d...d .s.s.",
        "jaw": ".ll. rkkr .ll. .... s..s .ss."},
    "crawling_wight": {"face": "ll...ll kw...wk sl...ls .s...s. ..lll.. ..rrr.. .s...s."},
    "squatting_wight": {"face": "....... ..s.s.. .ss.ss. ll...ll wk...kw sll.lls .s...s. s.....s ..lll.. ..rrr.. .s...s."},
    "faced_latchwight": {
        "skull": "........ ..s..s.. ...ss... ooo..ooo wkw..wkw lll..lll ........ .s....s. s......s",
        "jaw": "..lllll.. .s.....s. ...s.s... s.......s"},
}
HEAD = {"skull", "cheeks", "jaw", "face", "nose", "brow", "cheekbone", "ear", "chin", "crown", "swelling", "lump", "nape", "tail"}
VEINED = {"crown": .6, "swelling": .9, "lump": .9, "nape": .5, "tail": .4}
# How bright each glows in the dark, out of 255.
EYE_GLOW, FACE_GLOW = 175, 34


def dice(*key):
    return random.Random(repr(key)).random()


# ---- Skin. A paint is asked for each pixel: which side, where on it, and how large that side is.

def flesh(key, tone=0., veins=0.):
    """Skin over bone: broad quiet patches, and in them what age does."""
    def shade(side, x, y, wide, tall):
        if veins and side != "bottom" and x % 4 == int(3 * dice(key, side, x // 4, y // 2)) and dice(key, side, x // 4) < veins and dice(key, side, x // 4, "to") * tall + 2 > y:
            return VEIN
        value = 3 + 1.7 * dice(key, side, x // 3, y // 3) - tone - (side == "bottom") * 2 + (y == 0) * .7 - (y == tall - 1 and tall > 2)
        return FLESH[max(0, min(5, int(value)))]
    return shade


def hide(key, dirt=0., tone=0.):
    """The body: browner, and black with earth at the ends. dirt: from which share of its length."""
    def shade(side, x, y, wide, tall):
        if dirt and y >= tall * (1 - dirt) + (dice(key, side, x) > .5) - .5:
            return EARTH[int(3 * dice(key, side, x, y // 2))]
        return HIDE[max(0, min(3, int(.6 + 2.8 * dice(key, side, x // 2, y // 4) - tone - (side == "bottom"))))]
    return shade


def ribs(key, lying):
    """Each rib a light line over a dark one. On a back that lies flat they run down from the spine."""
    skin = hide(key)

    def shade(side, x, y, wide, tall):
        if lying:
            at = y if side in ("top", "bottom") else x if side in ("left", "right") else None
            return skin(side, x, y, wide, tall) if at is None or side in ("left", "right") and y > tall - 2 else (HIDE[3], HIDE[1], EARTH[2])[at % 3]
        if side == "front" and y == 1 and abs(x - (wide - 1) / 2) >= 1:
            return FLESH[3]  # collarbones
        if side in ("top", "bottom") or not 1 < y < tall - 1:
            return skin(side, x, y, wide, tall)
        if side in ("front", "back") and abs(x - (wide - 1) / 2) < 1:
            return HIDE[2 + (y % 2 and side == "back")]
        return (HIDE[3], HIDE[1], EARTH[2])[y % 3]
    return shade


def beam(side, x, y, wide, tall):
    return EARTH[2] if side in ("front", "top", "back") and (y == 2 and x % 7 < 4) else HIDE[int(2.6 * dice("beam", side, x // 4, y // 2))]


def drawn(key, picture):
    rows, skin = picture.split(), flesh(key)
    return lambda side, x, y, wide, tall: INKS[rows[y][x]] if side == "front" and rows[y][x] != "." else skin(side, x, y, wide, tall)


def nostrils(side, x, y, wide, tall):
    return INKS["r"] if side == "bottom" else INKS["l"] if side == "front" and y == tall - 1 else FLESH[4 if side == "front" else 2 + (y == 0)]


SKIN = {
    "nose": nostrils, "brow": flesh("brow", -.4), "cheekbone": flesh("cheekbone", -.6), "chin": flesh("chin", -.3),
    "ear": lambda side, x, y, wide, tall: INKS["l"] if side in ("left", "right") and 0 < y < tall - 1 else FLESH[3],
    "teeth": lambda side, x, y, wide, tall: INKS["t"] if (x + y) % 3 else INKS["d"],
    "gullet": lambda side, x, y, wide, tall: INKS["k"] if side == "front" else INKS["o"],
    "slack": lambda side, x, y, wide, tall: FLESH[1 if y % 3 == 2 else 2 + int(1.6 * dice("slack", side, y))],
    "neck": lambda side, x, y, wide, tall: FLESH[(1, 3, 2, 3)[(x + len(side)) % 4]] if y % 5 != 4 else FLESH[1],
    "beam": beam, "hips": hide("hips"), "waist": hide("waist"), "spine": hide("spine", tone=-1.2),
    "upper_arm": hide("upper"), "lower_arm": hide("lower", .28), "thigh": hide("thigh"), "shank": hide("shank", .3), "elbow": hide("elbow", tone=-1), "knee": hide("knee", tone=-1),
    "palm": hide("palm", .5), "knuckles": hide("knuckles", tone=-.8), "finger": hide("finger", .8), "finger_tip": hide("tip", 1), "foot": hide("foot", 1),
}
SKIN["throat"] = SKIN["neck"]


# ---- Rags, in greys near white

SHEETS = ("_front", "_back", "_side", "_end", "_tail", "_cloth", "_rag")
TUBES = {"shirt": .16, "sack": .05, "shawl": .07, "hood": .03, "cowl": .05, "sleeve": .1, "sleeve_end": .16, "trouser": .09, "trouser_leg": .12, "seat": .05, "skirt": .06}
BANDS = {"strip", "strip_low", "belt", "string", "arm_wrap", "shin_wrap"}
# Those that lie round the crawling one's trunk: open before and behind instead of above and below.
ROUND = {"shirt", "sack", "string", "strip", "strip_low", "belt", "skirt", "seat", "shawl", "cowl"}


def weave(name, side, x, y, coarse=1):
    folds = 26 * dice(name, side, x // 2, "fold")
    grey = 236 - folds - (5 * coarse if (x + y) % 2 else 0) - 8 * dice(name, side, x, y)
    if dice(name, side, x // 4, y // 4, "patch") < .14:
        grey -= 44 if (x % 4 in (0, 3) or y % 4 in (0, 3)) and (x + y) % 2 else 22
    return (int(grey),) * 3


def sheet(name):
    """Hangs: its lower edge is torn, the same seen from both sides."""
    def shade(side, x, y, wide, tall):
        across = {"front": x, "back": wide - 1 - x, "left": x, "right": wide - 1 - x}.get(side, 0)
        # The edge of the thin sides belongs to the outermost thread.
        thread = across if wide > 1 else 0
        if side == "bottom" or tall > 1 and side != "top" and y >= tall - int((tall * .5 + .9) * dice(name, thread, "torn") ** 1.3 + (dice(name, thread // 2, "tatter") > .6) * 1.4):
            return None
        if side != "top" and 1 < y and dice(name, thread // 2, y // 2, "hole") < .07:
            return None
        grey = weave(name, "front", thread, y)[0]
        return (int(grey * (1 - .16 * y / max(1, tall))),) * 3
    return shade


def tube(name, holes, lying):
    def shade(side, x, y, wide, tall):
        if side in (("front", "back") if lying else ("bottom",)) or side == "top" and name in ("sleeve_end", "trouser_leg"):
            return None
        if not lying and name != "hood" and side != "top":
            torn = int(2.7 * dice(name, side, x, "torn")) if tall > 4 else 0
            if y >= tall - torn:
                return None
        # Long tears rather than round holes.
        if side != "top" and dice(name, side, x, y // 4, "tear") < holes or dice(name, side, x // 2, y // 2, "hole") < holes * .7:
            return None
        return weave(name, side, x, y, 2 if name == "sack" else 1)
    return shade


def band(name, lying):
    def shade(side, x, y, wide, tall):
        if side in (("front", "back") if lying else ("top", "bottom")):
            return None
        if name == "string":
            return (214, 200, 168) if x % 2 else (170, 156, 128)
        if name.endswith("wrap"):
            turn = (y * 2 + x + {"front": 0, "left": 2, "back": 4, "right": 6}[side]) % 9
            return None if turn == 0 or dice(name, side, x, y) < .05 else (int(232 - 34 * (turn in (1, 8)) - 14 * dice(name, side, x, y)),) * 3
        if tall > 2 and y in (0, tall - 1) and dice(name, side, x, y) < .35:
            return None
        return weave(name, side, x, y)
    return shade


def hair(side, x, y, wide, tall):
    """Single strands on a bare skull. From the front only where they begin."""
    if side == "bottom" or dice("hair", side, x) > (.62 if side in ("top", "back") else .5):
        return None
    if side != "top" and y > tall * (.12 if side == "front" else .3 + .7 * dice("hair", side, x, "long")):
        return None
    return (int(225 - 60 * dice("hair", side, x, y // 3)),) * 3


def strands(name):
    def shade(side, x, y, wide, tall):
        thread = x if side in ("front", "left") else wide - 1 - x
        if side == "bottom" or wide > 1 and (dice(name, thread) > .62 or y > tall * (.45 + .6 * dice(name, thread, "long"))) or wide == 1 and side != "top":
            return None
        return (int(225 - 60 * dice(name, thread, y // 3)),) * 3
    return shade


def paint_for(kind, name):
    lying = kind == "crawling_wight" and name in ROUND
    if name in FACES[kind]:
        return drawn(kind + name, FACES[kind][name])
    if name == "hair":
        return hair
    if name.startswith("strands"):
        return strands(name)
    if name == "chest":
        return ribs(kind, kind == "crawling_wight")
    if name in SKIN:
        return SKIN[name]
    if name in TUBES:
        return tube(name, TUBES[name], lying)
    if name in BANDS:
        return band(name, lying)
    if name.endswith(SHEETS):
        return sheet(name)
    if name in HEAD:
        return flesh(kind + name, -.1, VEINED.get(name, 0))
    raise SystemExit(f"nobody has said how to paint {name}")


def boxes(kind):
    for line in (p.WORK / f"{kind}_boxes.txt").read_text().splitlines():
        name, *numbers = line.split()
        yield name, tuple(map(int, numbers))


def textures():
    for kind in KINDS:
        skin, glow = Image.new("RGBA", (SIZE, SIZE)), Image.new("RGBA", (SIZE, SIZE))
        for name, (u, v, w, h, d) in boxes(kind):
            paint = paint_for(kind, name)

            def sized(side, x, y):
                return paint(side, x, y, d if side in ("left", "right") else w, d if side in ("top", "bottom") else h)
            box(skin, u, v, w, h, d, sized)
            if name in HEAD:
                for x in range(u, u + 2 * (w + d)):
                    for y in range(v, v + d + h):
                        r, g, b, there = skin.getpixel((x, y))
                        if there and (r, g, b) not in (INKS["k"], INKS["o"]):
                            glow.putpixel((x, y), (r, g, b, EYE_GLOW if (r, g, b) == INKS["w"] else FACE_GLOW))
        save(skin, f"entity/{kind}.png")
        save(glow, f"entity/{kind}_eyes.png")


# ---- What the models say

def java(*args):
    classes = p.WORK / "wclasses"
    path = p.CLASSPATH.read_text()
    if not args:
        subprocess.run([p.tool("javac"), "-proc:none", "-nowarn", "-cp", path, "-d", str(classes), str(ART / "WightDump.java"),
                        *[str(p.MODELS / f"{name}.java") for name in SOURCES]], check=True)
    subprocess.run([p.tool("java"), "-cp", f"{classes}{os.pathsep}{path}", "com.vailor.dread.client.WightDump", str(p.WORK), *args], cwd=p.WORK, check=True)


class Scene:
    """Pictures of posed models. ask() for all first, then pose() them in one go."""
    def __init__(self):
        self.wanted, self.shapes, self.skins = [], {}, {}
        for kind in KINDS:
            self.skins[kind] = [np.array(Image.open(p.TEXTURES / f"entity/{kind}{end}.png")).astype(float) for end in ("", "_eyes")]

    def ask(self, kind, look=0, walk=0, speed=0, lean=0, hunt=0, strike=0, bend=0, agape=0, age=40):
        name = f"wight_{len(self.wanted)}"
        self.wanted.append((name, kind, f"{name} {kind} {look} {walk} {speed} {lean} {hunt} {strike} {bend} {agape} {age}"))
        return name

    def pose(self):
        orders = p.WORK / "wight_orders.txt"
        orders.write_text("\n".join(line for *_, line in self.wanted))
        java(str(orders))
        for name, kind, _ in self.wanted:
            shapes = []
            for line in (p.WORK / f"{name}.txt").read_text().splitlines():
                words = line.split()
                tint = int(words[20])
                shapes.append((np.array(words[:20], float).reshape(4, 5), np.array([tint >> 16, tint >> 8 & 255, tint & 255]) / 255, "worn" in words[21]))
            self.shapes[name] = kind, shapes

    def height(self, name):
        """Without cloth and hair, which are the later part of the list: how high it is, and how far anything is in the ground."""
        points = np.vstack([polygon[:, :3] for polygon, _, worn in self.shapes[name][1] if not worn])
        return p.GROUND - points[:, 1].min(), p.GROUND - points[:, 1].max()

    def draw(self, things, width, height, scale, foot=30, night=False, black=False, pitch=.12, middle=(0, 24)):
        """things: (name, yaw, aside) or (None, yaw, aside) for a grey player."""
        image = np.full((height, width, 3), (22, 26, 38) if night else (150, 170, 190), float)
        floor = int(height - foot + (p.GROUND - middle[1]) * scale)
        image[max(0, min(height, floor - 10)):] = (16, 22, 18) if night else (96, 120, 80)
        depth = np.full((height, width), 1e9)
        c, s = np.cos(pitch), np.sin(pitch)
        tilt = np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
        for name, yaw, aside in things:
            c, s = np.cos(yaw), np.sin(yaw)
            turn = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
            kind, shapes = self.shapes[name] if name else (None, player())
            skin, glow = self.skins[kind] if name else (np.full((1, 1, 4), (158, 158, 168, 255.)), np.zeros((1, 1, 4)))
            tall, wide = skin.shape[:2]
            for polygon, tint, _ in shapes:
                a, b, d_, e = (polygon[:, :3] - [0, p.GROUND, 0]) @ turn.T
                normal = np.cross(b - a, e - a)
                length = np.linalg.norm(normal)
                if length < 1e-6:
                    continue
                up = abs(normal[1] / length)
                light = .66 + .34 * up if up > .5 else .68 + .24 * abs(normal[2] / length)
                n = int(max(np.linalg.norm(b - a), np.linalg.norm(e - a)) * scale * 1.5) + 2
                grid = (np.arange(n) + .5) / n
                u, v = (part.ravel()[:, None] for part in np.meshgrid(grid, grid))

                def across(one, two, three, four):
                    return one * (1 - u) * (1 - v) + two * u * (1 - v) + three * u * v + four * (1 - u) * v
                at = across(*polygon[:, 3:])
                tx, ty = np.clip((at[:, 0] * wide).astype(int), 0, wide - 1), np.clip((at[:, 1] * tall).astype(int), 0, tall - 1)
                pixels = skin[ty, tx]
                solid = pixels[:, 3] > 25
                colours = pixels[:, :3] * tint * light
                if night:
                    share = glow[ty, tx, 3:] / 255 * (tint.min() >= 0)
                    colours = colours * [.26, .28, .34] * (1 - share) + glow[ty, tx, :3] * share
                if black:
                    colours = np.zeros_like(colours)
                seen = (across(a, b, d_, e) + [aside, 0, 0]) @ tilt.T
                x, y = (width / 2 + (seen[:, 0] - middle[0]) * scale).astype(int), (floor + seen[:, 1] * scale).astype(int)
                keep = solid & (x >= 0) & (x < width) & (y >= 0) & (y < height)
                x, y, z, colours = x[keep], y[keep], seen[keep, 2], colours[keep]
                order = np.argsort(-z)
                x, y, z, colours = x[order], y[order], z[order], colours[order]
                near = z < depth[y, x]
                depth[y[near], x[near]] = z[near]
                image[y[near], x[near]] = colours[near]
        return Image.fromarray(image.astype(np.uint8))


def player():
    k = .9
    out = []
    for x, y, z, w, h, d in ((-4, 0, -4, 8, 8, 8), (-4, 8, -2, 8, 12, 4), (-8, 8, -2, 4, 12, 4), (4, 8, -2, 4, 12, 4), (-4, 20, -2, 4, 12, 4), (0, 20, -2, 4, 12, 4)):
        x, y, z, w, h, d = x * k, p.GROUND - 28.8 + y * k, z * k, w * k, h * k, d * k
        for face in ([(x, y, z), (x + w, y, z), (x + w, y + h, z), (x, y + h, z)], [(x, y, z + d), (x + w, y, z + d), (x + w, y + h, z + d), (x, y + h, z + d)],
                     [(x, y, z), (x, y, z + d), (x, y + h, z + d), (x, y + h, z)], [(x + w, y, z), (x + w, y, z + d), (x + w, y + h, z + d), (x + w, y + h, z)],
                     [(x, y, z), (x + w, y, z), (x + w, y, z + d), (x, y, z + d)]):
            out.append((np.hstack([np.array(face, float), np.array([(0, 0), (1, 0), (1, 1), (0, 1)], float)]), np.ones(3), False))
    return out


def titled(picture, text):
    ImageDraw.Draw(picture).text((10, 6), text, fill=(255, 255, 255), font=ImageFont.truetype("arial.ttf", 17))
    return np.array(picture)


NAMES = {"tall_wight": "Tall Wight", "crawling_wight": "Crawling Wight", "squatting_wight": "Squatting Wight", "faced_latchwight": "Latchwight"}


def sheets():
    scene = Scene()
    many = {kind: [scene.ask(kind, look) for look in range(1, 13)] for kind in KINDS}
    moves = {
        "tall_wight": [("stands", dict()), ("looks round a trunk", dict(lean=1)), ("walks", dict(walk=2.6, speed=.6)), ("hunts", dict(walk=2.6, speed=1, hunt=1)),
                       ("hunts", dict(walk=7.8, speed=1, hunt=1)), ("strikes", dict(hunt=1, strike=.25))],
        "crawling_wight": [("stands", dict()), ("looks round a trunk", dict(lean=1)), ("walks", dict(walk=2, speed=.6)), ("hunts", dict(walk=2, speed=1, hunt=1)),
                           ("hunts", dict(walk=6.2, speed=1, hunt=1)), ("strikes", dict(hunt=1, strike=.25))],
        "squatting_wight": [("squats", dict()), ("looks round a trunk", dict(lean=1)), ("gets up", dict(walk=2.6, speed=.12)), ("lopes", dict(walk=2.6, speed=1, hunt=1)),
                            ("lopes", dict(walk=8.4, speed=1, hunt=1)), ("strikes", dict(hunt=1, strike=.25))],
        "faced_latchwight": [("waits, mouth shut", dict()), ("walks", dict(walk=3, speed=1)), ("knocks", dict(strike=.35)), ("let in, bent", dict(bend=1, agape=1)),
                             ("let in, walks", dict(bend=1, agape=1, walk=3, speed=1)), ("strikes", dict(bend=1, agape=1, strike=.3))],
    }
    asked = {kind: [(text, scene.ask(kind, 20 + i, **how)) for i, (text, how) in enumerate(list_)] for kind, list_ in moves.items()}
    scene.pose()
    scale = {"tall_wight": 6.2, "crawling_wight": 6, "squatting_wight": 7, "faced_latchwight": 6.4}
    rows = []
    for kind, names in many.items():
        for half in (names[:6], names[6:]):
            row = [np.array(scene.draw([(name, (.45, -.5)[i % 2] if kind != "crawling_wight" else (.6, -.6)[i % 2], 0)], 300, 350, 5.4 if kind == "crawling_wight" else scale[kind])) for i, name in enumerate(half)]
            if half == names[:6]:
                row[0] = titled(Image.fromarray(row[0]), NAMES[kind])
            rows.append(np.hstack(row))
    Image.fromarray(np.vstack(rows)).save(ART / "wights_many.png")
    rows = [np.hstack([titled(scene.draw([(name, .7, 0)], 320, 380, scale[kind]), text) for text, name in list_]) for kind, list_ in asked.items()]
    Image.fromarray(np.vstack(rows)).save(ART / "wights_moves.png")
    line = [(many["tall_wight"][1], .3, -62), (many["crawling_wight"][2], .5, -28), (None, 0, 2), (many["squatting_wight"][3], .3, 30), (many["faced_latchwight"][4], .3, 64)]
    big = scene.draw(line, 1500, 560, 8.6, foot=70)
    dark = scene.draw([one for one in line if one[0]], 1500, 560, 8.6, foot=70, night=True)
    backs = scene.draw([(name, yaw + 2.7, aside) for name, yaw, aside in line], 1500, 560, 8.6, foot=70)
    # As large as they are at ten blocks, on a screen of 1080 lines and with the usual field of view.
    far = Image.new("RGB", (1500, 300), (22, 26, 38))
    for i, (name, yaw, _) in enumerate(one for one in line if one[0]):
        far.paste(scene.draw([(name, yaw, 0)], 300, 300, 4.8, night=True), (60 + 360 * i, 0))
    Image.fromarray(np.vstack([np.array(big), np.array(backs), np.array(dark), np.array(far)])).save(ART / "wights_scale.png")
    for kind, list_ in asked.items():
        print(kind, ", ".join("{} {:.1f} ({:.1f})".format(text, *scene.height(name)) for text, name in list_))


if __name__ == "__main__":
    java()
    textures()
    if "sheets" in sys.argv:
        sheets()

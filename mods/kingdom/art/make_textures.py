"""Draws every texture of the kingdom mod. Run from anywhere: python make_textures.py

Layers that are dyed in the game (skin, cloth, hair, tabard) are drawn in light greys here."""
import os
import random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "vailor_kingdom", "textures")
BUILDS = {"slim": (8, 12, 4, 3), "broad": (10, 12, 5, 4)}


class Box:
    """The six painted sides of one box of the model."""

    def __init__(self, img, u, v, w, h, d):
        self.px, self.w, self.h, self.d = img.load(), w, h, d
        self.at = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
                   "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def put(self, side, x, y, c):
        ox, oy, w, h = self.at[side]
        if 0 <= x < w and 0 <= y < h:
            self.px[ox + x, oy + y] = c if len(c) == 4 else (*c, 255)

    def fill(self, side, c, x0=0, y0=0, x1=99, y1=99):
        _, _, w, h = self.at[side]
        for y in range(y0, min(h, y1)):
            for x in range(x0, min(w, x1)):
                self.put(side, x, y, c(x, y) if callable(c) else c)

    def around(self, c, y0=0, y1=99):
        for side in ("right", "front", "left", "back"):
            self.fill(side, c, 0, y0, 99, y1)


def sheet():
    return Image.new("RGBA", (64, 128), (0, 0, 0, 0))


def parts(img, build):
    bw, bh, bd, aw = BUILDS[build]
    return {"head": Box(img, 0, 0, 8, 8, 8), "over": Box(img, 32, 0, 8, 8, 8), "body": Box(img, 16, 16, bw, bh, bd),
            "arm": Box(img, 46, 16, aw, 12, 4), "leg": Box(img, 0, 16, 4, 12, 4), "skirt": Box(img, 0, 34, 10, 8, 6),
            "long": Box(img, 32, 34, 8, 8, 2), "bun": Box(img, 52, 34, 4, 4, 2), "tail": Box(img, 52, 40, 3, 7, 2),
            "beard": Box(img, 32, 44, 6, 4, 1), "nose": Box(img, 46, 44, 2, 2, 1), "brim": Box(img, 0, 50, 13, 1, 13),
            "crown": Box(img, 0, 64, 10, 4, 10), "coat": Box(img, 0, 80, bw, bh, bd), "sleeve": Box(img, 30, 80, aw, 12, 4)}


def grey(v):
    v = max(0, min(255, int(v)))
    return (v, v, v)


def weave(seed, base=232, spread=9, darken=2.2):
    """Cloth: a little uneven, and darker toward the bottom."""
    r = random.Random(seed)
    table = [[r.randint(-spread, spread) for _ in range(16)] for _ in range(16)]
    return lambda x, y: grey(base + table[y % 16][x % 16] - y * darken)


def mix(c, by):
    return tuple(max(0, min(255, int(v * by))) for v in c)


def rough(c, seed, spread=0.07):
    r = random.Random(seed)
    table = [[1 + r.uniform(-spread, spread) for _ in range(16)] for _ in range(16)]
    return lambda x, y: mix(c, table[y % 16][x % 16])


def save(img, *path):
    file = os.path.join(OUT, *path) + ".png"
    os.makedirs(os.path.dirname(file), exist_ok=True)
    img.save(file)


def settler(img, name):
    save(img, "entity", "settler", name)


# ---- People

def skins():
    for build in BUILDS:
        for age in ("young", "grown", "old"):
            img = sheet()
            p = parts(img, build)
            tone = weave(age, 246 if age == "young" else 240, 4, 1.2)
            for name in ("head", "body", "arm", "leg", "nose"):
                p[name].around(tone)
                p[name].fill("top", grey(244))
                p[name].fill("bottom", grey(205))
            head = p["head"]
            # Eye sockets, cheeks, mouth and jaw.
            for x in (1, 2, 5, 6):
                head.put("front", x, 5, (232, 222, 220))
            for x in (1, 6):
                head.put("front", x, 5, (246, 214, 204) if age != "old" else (232, 212, 206))
            for x in (3, 4):
                head.put("front", x, 6, (196, 146, 138))
            head.fill("front", grey(222), 0, 7, 8, 8)
            for side, x in (("right", 4), ("left", 3)):
                head.put(side, x, 4, grey(214))
                head.put(side, x, 5, (226, 200, 192))
            if age == "old":
                for x in (2, 3, 5):
                    head.put("front", x, 2, grey(212))
                for x in (1, 6):
                    head.put("front", x, 5, grey(204))
                for x in (2, 5):
                    head.put("front", x, 6, grey(208))
                for x in (0, 7):
                    head.put("front", x, 4, grey(212))
            if age == "young":
                head.put("front", 1, 5, (250, 206, 194))
                head.put("front", 6, 5, (250, 206, 194))
            p["nose"].around(grey(244))
            p["nose"].fill("front", grey(228), 0, 1, 2, 2)
            p["nose"].fill("top", grey(255))
            settler(img, f"skin_{build}_{age}")


def eyes():
    for name, iris in dict(brown=(86, 52, 30), green=(66, 112, 62), blue=(62, 98, 158), grey=(98, 108, 116), amber=(158, 104, 38)).items():
        img = sheet()
        head = parts(img, "slim")["head"]
        for white, x in ((1, 2), (6, 5)):
            head.put("front", white, 4, (238, 236, 230))
            head.put("front", x, 4, iris)
        settler(img, f"eyes_{name}")
    img = sheet()
    head = parts(img, "slim")["head"]
    for x in (1, 2, 5, 6):
        head.put("front", x, 4, grey(176))
    settler(img, "eyes_closed")


def strands(seed):
    r = random.Random(seed)
    lanes = [r.randint(-20, 14) for _ in range(16)]
    return lambda x, y: grey(226 + lanes[x % 16] + (6 if (x + y) % 5 == 0 else 0) - y * 3)


def hair():
    def cap(p, sides, back, front):
        """Hair painted on the skull itself."""
        c, h = strands(1), p["head"]
        h.fill("top", c)
        h.fill("right", c, 0, 0, 8, sides)
        h.fill("left", c, 0, 0, 8, sides)
        h.fill("back", c, 0, 0, 8, back)
        h.fill("front", c, 0, 0, 8, front)

    def lock(p, sides, back, front, seed, ragged=0):
        """Hair standing off the skull, with an uneven edge if it is ragged."""
        c, h, r = strands(seed), p["over"], random.Random(seed)
        h.fill("top", c)
        for side, length in (("right", sides), ("left", sides), ("back", back), ("front", front)):
            for x in range(8):
                h.fill(side, c, x, 0, x + 1, max(1, length + (r.randint(-ragged, ragged) if ragged else 0)))

    def brows(p, thick=False):
        for x in (1, 2, 5, 6):
            p["head"].put("front", x, 3, grey(196))

    def cropped(p):
        cap(p, 3, 5, 1)
        for side, x in (("right", 6), ("left", 1)):
            p["head"].fill(side, strands(1), x, 3, x + 1, 5)
        for x in (0, 1, 6, 7):
            p["head"].put("front", x, 1, grey(205))

    def parted(p):
        cap(p, 4, 6, 1)
        lock(p, 3, 5, 1, 2)
        o, c = p["over"], strands(2)
        o.fill("front", c, 3, 0, 8, 2)
        o.fill("front", c, 6, 2, 8, 3)
        for y in range(8):
            o.put("top", 2, y, grey(168))
        o.fill("left", c, 0, 0, 3, 4)

    def shaggy(p):
        cap(p, 5, 7, 2)
        lock(p, 5, 7, 2, 3, 1)
        for x in (0, 7):
            p["over"].fill("front", strands(3), x, 0, x + 1, 4)

    def bob(p):
        cap(p, 6, 8, 1)
        lock(p, 7, 7, 1, 4)
        o, c = p["over"], strands(4)
        o.fill("right", (0, 0, 0, 0), 6, 4, 8, 8)
        o.fill("left", (0, 0, 0, 0), 0, 4, 2, 8)
        o.fill("front", c, 0, 0, 1, 7)
        o.fill("front", c, 7, 0, 8, 7)
        o.fill("front", c, 1, 1, 3, 2)
        o.fill("front", c, 5, 1, 7, 2)

    def long(p):
        cap(p, 6, 8, 1)
        lock(p, 8, 8, 1, 5)
        o, c = p["over"], strands(5)
        o.fill("right", (0, 0, 0, 0), 5, 5, 8, 8)
        o.fill("left", (0, 0, 0, 0), 0, 5, 3, 8)
        o.fill("front", c, 0, 0, 1, 5)
        o.fill("front", c, 7, 0, 8, 5)
        o.fill("front", c, 4, 1, 7, 2)
        p["long"].around(c)
        p["long"].fill("bottom", grey(180))
        for x in (0, 3, 7):
            for side in ("back", "front"):
                p["long"].put(side, x, 7, (0, 0, 0, 0))

    def ponytail(p):
        cap(p, 4, 6, 1)
        lock(p, 2, 4, 1, 6)
        p["head"].put("front", 0, 1, grey(205))
        p["head"].put("front", 7, 1, grey(205))
        p["tail"].around(strands(6))
        p["tail"].fill("top", grey(220))
        p["tail"].around(grey(120), 1, 2)
        p["tail"].put("back", 0, 6, (0, 0, 0, 0))

    def bun(p):
        cap(p, 4, 6, 1)
        p["head"].fill("front", strands(7), 0, 1, 2, 2)
        p["head"].fill("front", strands(7), 6, 1, 8, 2)
        c = strands(7)
        for side in ("top", "bottom", "right", "left", "front", "back"):
            p["bun"].fill(side, c)
        p["bun"].fill("back", grey(188), 1, 1, 3, 3)
        p["bun"].put("back", 1, 1, grey(236))

    def curly(p):
        cap(p, 5, 7, 2)
        r, o = random.Random(8), p["over"]
        curl = lambda x, y: grey(236 if (x * 3 + y * 5) % 4 < 2 else 186 + r.randint(-8, 8))
        o.fill("top", curl)
        for side, length in (("right", 5), ("left", 5), ("back", 7), ("front", 2)):
            for x in range(8):
                o.fill(side, curl, x, 0, x + 1, length + (x % 2 if side != "front" else -(x % 3 == 1)))

    def braids(p):
        cap(p, 6, 8, 1)
        p["head"].fill("front", strands(9), 0, 1, 2, 2)
        p["head"].fill("front", strands(9), 6, 1, 8, 2)
        for x in range(3):
            p["head"].put("back", 4, x, grey(170))
        for y in range(8):
            p["head"].put("top", 4, y, grey(170))
        for y in range(8):
            c = grey(232 if y % 2 else 190)
            for x in (0, 1, 6, 7):
                p["long"].put("back", x, y, c if y != 6 else (150, 60, 50))
                p["long"].put("front", x, y, c)
            for x in range(2):
                p["long"].put("right", x, y, c)
                p["long"].put("left", x, y, c)
        for x in (0, 1, 6, 7):
            for y in range(2):
                p["long"].put("top", x, y, grey(220))
                p["long"].put("bottom", x, y, grey(180))

    styles = dict(cropped=cropped, parted=parted, shaggy=shaggy, bob=bob, long=long, ponytail=ponytail, bun=bun, curly=curly, braids=braids,
                  bald=lambda p: None)
    for name, draw in styles.items():
        img = sheet()
        p = parts(img, "slim")
        draw(p)
        brows(p)
        settler(img, f"hair_{name}")


def beards():
    for name in ("stubble", "short", "full", "moustache"):
        img = sheet()
        p = parts(img, "slim")
        head, c = p["head"], strands(12)
        if name == "stubble":
            for x, y in ((0, 6), (2, 7), (4, 7), (6, 7), (7, 6), (1, 7), (5, 7), (3, 7)):
                head.put("front", x, y, grey(236))
            for side, xs in (("right", (6, 4)), ("left", (1, 3))):
                for x in xs:
                    head.put(side, x, 7, grey(236))
        if name in ("short", "full"):
            head.fill("front", c, 0, 6, 8, 8)
            head.fill("front", c, 2, 5, 6, 6)
            for x in (3, 4):
                head.put("front", x, 6, (150, 96, 90))
            head.put("front", 0, 5, grey(210))
            head.put("front", 7, 5, grey(210))
            head.fill("right", c, 5, 5, 8, 8)
            head.fill("left", c, 0, 5, 3, 8)
            head.fill("bottom", grey(190), 0, 0, 8, 3)
        if name == "full":
            for side in ("front", "right", "left", "top", "bottom", "back"):
                p["beard"].fill(side, c)
            for x in (0, 5):
                for side in ("front", "back"):
                    p["beard"].put(side, x, 3, (0, 0, 0, 0))
        if name == "moustache":
            head.fill("front", c, 2, 6, 6, 7)
            head.put("front", 1, 7, grey(205))
            head.put("front", 6, 7, grey(205))
            for x in (3, 4):
                head.put("front", x, 7, (170, 110, 102))
        settler(img, f"beard_{name}")


def bottoms():
    for name in ("trousers", "patched", "breeches", "skirt"):
        img = sheet()
        p = parts(img, "broad")
        leg, c = p["leg"], weave(name)
        length = {"trousers": 10, "patched": 10, "breeches": 7, "skirt": 4}[name]
        leg.around(c, 0, length)
        leg.fill("top", grey(220))
        for y in range(1, length):
            leg.put("left", 1, y, grey(196 - y))
        if name == "patched":
            leg.fill("front", grey(178), 1, 5, 3, 7)
            leg.put("front", 1, 5, grey(250))
            leg.put("front", 2, 6, grey(250))
            leg.fill("back", grey(255), 0, 3, 2, 5)
        if name == "breeches":
            leg.around(grey(180), 6, 7)
        if name == "skirt":
            s = p["skirt"]
            s.around(c)
            s.fill("top", grey(200))
            s.fill("bottom", grey(130))
            for side in ("front", "back"):
                for x in (1, 4, 7):
                    for y in range(1, 8):
                        s.put(side, x, y, grey(204 - y * 2))
            for side in ("right", "left"):
                for y in range(1, 8):
                    s.put(side, 2, y, grey(204 - y * 2))
            s.around(grey(186), 7, 8)
        settler(img, f"bottom_{name}")


BOOT, BOOT_DARK, LEATHER, LINEN = (74, 52, 36), (52, 36, 26), (112, 76, 44), (214, 203, 176)


def tops():
    for build, (bw, bh, bd, aw) in BUILDS.items():
        for name in ("tunic", "vest", "laced", "smock", "wrap"):
            dyed, plain = sheet(), sheet()
            p, t = parts(dyed, build), parts(plain, build)
            body, arm, c, mid = p["body"], p["arm"], weave(name), bw // 2
            body.around(c)
            body.fill("top", grey(230))
            body.fill("bottom", grey(150))
            sleeves = {"tunic": 9, "vest": 0, "laced": 5, "smock": 10, "wrap": 9}[name]
            arm.around(c, 0, sleeves)
            if sleeves:
                arm.fill("top", grey(234))
                arm.around(grey(184), sleeves - 1, sleeves)
            # The hem of a longer top hangs over the hips.
            hem = {"tunic": 3, "smock": 5, "wrap": 2}.get(name, 0)
            if hem:
                p["skirt"].around(c, 0, hem)
                p["skirt"].around(grey(178), hem - 1, hem)
                p["skirt"].fill("top", grey(210))
            belt = t["body"]
            if name == "tunic":
                for x in (mid - 1, mid):
                    body.put("front", x, 0, grey(150))
                belt.around(LEATHER, 8, 9)
                belt.put("front", mid, 8, (196, 164, 84))
            elif name == "vest":
                shirt = rough(LINEN, 3, 0.04)
                t["arm"].around(shirt, 0, 9)
                t["arm"].fill("top", LINEN)
                t["arm"].around(mix(LINEN, 0.8), 8, 9)
                belt.fill("front", shirt, mid - 1, 0, mid + 1, 7)
                for y in (2, 4, 6):
                    body.put("front", mid + 1, y, grey(130))
                belt.around(LEATHER, 10, 11)
            elif name == "laced":
                for y in range(5):
                    belt.put("front", mid - 1, y, LINEN if y % 2 else LEATHER)
                    belt.put("front", mid, y, LEATHER if y % 2 else LINEN)
                t["arm"].around(rough(LINEN, 4, 0.04), 5, 9)
                belt.around(BOOT, 9, 10)
            elif name == "smock":
                body.fill("front", grey(188), 1, 3, bw - 1, 4)
                for x in range(1, bw - 1, 2):
                    body.put("front", x, 2, grey(180))
                    body.put("front", x + 1, 4, grey(200))
                p["skirt"].fill("front", grey(196), 3, 1, 4, 4)
                p["skirt"].fill("front", grey(196), 6, 1, 7, 4)
            elif name == "wrap":
                for y in range(8):
                    x = bw - 2 - y * (bw - 3) // 8
                    body.put("front", x, y, grey(156))
                    body.put("front", x - 1, y, grey(250))
                belt.around(rough((150, 118, 72), 6), 7, 9)
                belt.put("front", 2, 9, (150, 118, 72))
                belt.put("front", 2, 10, (128, 98, 58))
            boot = t["leg"]
            boot.around(rough(BOOT, build), 9, 12)
            boot.around(mix(BOOT, 1.25), 9, 10)
            boot.around(BOOT_DARK, 11, 12)
            boot.fill("bottom", BOOT_DARK)
            settler(dyed, f"top_{name}_{build}")
            settler(plain, f"trim_{name}_{build}")


STRAW, IRON = (212, 178, 92), (150, 152, 158)


def ranks(build, bw):
    """What a guard has earned, on the sleeves and shoulders where helmet and mail do not hide it."""
    cloth, gold, silver, red = (72, 58, 44), (226, 184, 72), (206, 210, 216), (150, 40, 38)

    def stripes(p, c, rows):
        for side in ("right", "left", "front", "back"):
            for y in rows:
                p["sleeve"].fill(side, c, 0, y, 99, y + 1)

    img = sheet()
    p = parts(img, build)
    stripes(p, silver, (3,))
    p["coat"].fill("front", silver, 1, 1, 3, 2)
    settler(img, f"rank_guard_{build}")

    img = sheet()
    p = parts(img, build)
    stripes(p, gold, (3, 5))
    # A sash from shoulder to hip.
    for y in range(9):
        x = bw - 2 - y * (bw - 2) // 9
        p["coat"].fill("front", red, x, y, x + 2, y + 1)
        p["coat"].fill("back", red, bw - 2 - x, y, bw - x, y + 1)
    settler(img, f"rank_sergeant_{build}")

    img = sheet()
    p = parts(img, build)
    # A short cloak, with gold on the shoulders.
    wool = rough(red, 61, 0.08)
    p["coat"].fill("back", wool, 0, 0, bw, 12)
    p["coat"].fill("back", gold, 0, 11, bw, 12)
    p["skirt"].fill("back", wool, 0, 2, 10, 7)
    p["skirt"].fill("back", gold, 0, 7, 10, 8)
    for side in ("right", "left"):
        p["coat"].fill(side, wool, 3 if side == "left" else 0, 0, 99 if side == "left" else 1, 10)
    p["sleeve"].fill("top", gold)
    p["sleeve"].around(gold, 0, 1)
    for x in (0, 2):
        for side in ("right", "left"):
            p["sleeve"].put(side, x, 1, gold)
    p["coat"].fill("front", gold, 1, 0, bw - 1, 1)
    p["coat"].fill("front", gold, bw // 2 - 1, 1, bw // 2 + 1, 2)
    settler(img, f"rank_captain_{build}")


def work_clothes():
    for build, (bw, bh, bd, aw) in BUILDS.items():
        img = sheet()
        p = parts(img, build)
        straw = lambda x, y: mix(STRAW, 1.04 if (x + y) % 3 else 0.86)
        p["crown"].around(straw)
        p["crown"].fill("top", straw)
        p["crown"].around((132, 58, 44), 2, 3)
        for side in ("top", "bottom"):
            p["brim"].fill(side, straw if side == "top" else (lambda x, y: mix(STRAW, 0.72 if (x + y) % 3 else 0.62)))
        p["brim"].around(mix(STRAW, 0.8))
        apron = rough((134, 96, 58), 9)
        p["coat"].fill("front", apron, 1, 3, bw - 1, 12)
        for x in (1, bw - 2):
            p["coat"].fill("front", LEATHER, x, 0, x + 1, 3)
            p["coat"].fill("back", LEATHER, x, 0, x + 1, 9)
        for side in ("right", "left", "back"):
            p["coat"].fill(side, LEATHER, 0, 8, 99, 9)
        p["coat"].fill("front", mix((134, 96, 58), 0.78), 3, 8, bw - 3, 10)
        p["skirt"].fill("front", apron, 1, 2, 9, 6)
        settler(img, f"farmer_{build}")

        img = sheet()
        p = parts(img, build)
        cloth = weave("tabard", 236)
        for side in ("front", "back"):
            p["coat"].fill(side, cloth, 1, 0, bw - 1, 12)
            p["skirt"].fill(side, cloth, 1, 2, 9, 7)
            p["skirt"].fill(side, grey(180), 1, 6, 9, 7)
        p["coat"].fill("top", grey(230), 1, 0, bw - 1, 9)
        settler(img, f"tabard_{build}")

        # Worn by everyone in a realm with a throne: a band of its cloth around both arms, hemmed dark.
        img = sheet()
        p = parts(img, build)
        band = weave("armband", 240)
        p["sleeve"].around(band, 3, 6)
        p["sleeve"].around(grey(168), 6, 7)
        settler(img, f"armband_{build}")

        img = sheet()
        p = parts(img, build)
        mail = lambda x, y: mix(IRON, 0.62 if (x + y) % 2 else 0.86)
        for side in ("right", "left"):
            p["coat"].fill(side, mail)
        p["sleeve"].around(mail, 0, 7)
        p["sleeve"].fill("top", mix(IRON, 0.95))
        p["sleeve"].around(mix(IRON, 1.05), 0, 2)
        p["coat"].around(BOOT, 9, 10)
        mid = bw // 2
        p["coat"].put("front", mid, 9, (200, 170, 90))
        # A flame, for the hearth.
        for x, y in ((0, 3), (-1, 4), (0, 4), (-1, 5), (0, 5), (1, 5), (-1, 6), (0, 6), (1, 6), (0, 7)):
            p["coat"].put("front", mid - (bw == 8) + x, y, (240, 214, 120) if y > 4 else (250, 236, 180))
        settler(img, f"guard_{build}")

        ranks(build, bw)

    img = sheet()
    p = parts(img, "slim")
    iron = rough(IRON, 11, 0.05)
    p["crown"].around(iron)
    p["crown"].fill("top", rough(mix(IRON, 1.12), 12, 0.04))
    for side in ("front", "back"):
        p["crown"].fill(side, mix(IRON, 1.2), 4, 0, 6, 4)
    p["crown"].fill("top", mix(IRON, 1.25), 4, 0, 6, 10)
    for side in ("top", "bottom"):
        shade = 1.0 if side == "top" else 0.6
        p["brim"].fill(side, lambda x, y: mix(IRON, shade), 1, 1, 12, 12)
    settler(img, "guard_helmet")


def trades():
    """What the makers and gatherers wear to work: an outline that can be told from afar, and one colour each."""
    def hat(p, c, band=None, brim=True, seed=21):
        cloth = rough(c, seed, 0.06)
        p["crown"].around(cloth)
        p["crown"].fill("top", rough(mix(c, 1.08), seed + 1, 0.05))
        if band:
            p["crown"].around(band, 2, 4)
        if brim:
            p["brim"].fill("top", rough(mix(c, 0.92), seed + 2, 0.05))
            p["brim"].fill("bottom", mix(c, 0.6))
            p["brim"].around(mix(c, 0.75))

    def cap(p, c, peak=None, seed=31):
        """A crown without a brim, and perhaps a peak over the eyes."""
        hat(p, c, None, False, seed)
        p["crown"].around(mix(c, 0.8), 3, 4)
        if peak:
            p["brim"].fill("top", peak, 3, 10, 10, 13)
            p["brim"].fill("bottom", mix(peak, 0.6), 3, 10, 10, 13)
            p["brim"].fill("front", mix(peak, 0.8), 3, 0, 10, 1)

    def apron(p, bw, c, seed, bib=2):
        cloth = rough(c, seed, 0.05)
        p["coat"].fill("front", cloth, 1, bib, bw - 1, 12)
        p["skirt"].fill("front", cloth, 1, 2, 9, 7)
        p["skirt"].fill("front", mix(c, 0.82), 1, 6, 9, 7)
        strap = mix(c, 0.8)
        for x in (1, bw - 2):
            p["coat"].fill("front", strap, x, 0, x + 1, bib)
            p["coat"].fill("back", strap, x, 0, x + 1, 9)
        for side in ("right", "left", "back"):
            p["coat"].fill(side, strap, 0, 8, 99, 9)

    def vest(p, bw, c, seed, gap=True):
        cloth = rough(c, seed, 0.06)
        for side in ("right", "left", "back", "front"):
            p["coat"].fill(side, cloth, 0, 0, 99, 11)
        p["coat"].fill("top", cloth)
        if gap:
            p["coat"].fill("front", (0, 0, 0, 0), bw // 2 - 1, 0, bw // 2 + 1, 11)
            for x in (bw // 2 - 2, bw // 2 + 1):
                p["coat"].fill("front", mix(c, 0.75), x, 0, x + 1, 11)

    def belt(p, c=LEATHER, y=9, buckle=(200, 170, 90)):
        p["coat"].around(c, y, y + 1)
        if buckle:
            p["coat"].put("front", BUILDS[build][0] // 2, y, buckle)

    for build, (bw, bh, bd, aw) in BUILDS.items():
        def draw(name, paint):
            img = sheet()
            paint(parts(img, build))
            settler(img, f"{name}_{build}")

        def hauler(p):
            cap(p, (112, 92, 70), (92, 72, 54))
            for x in (1, bw - 2):
                p["coat"].fill("front", LEATHER, x, 0, x + 1, 9)
            # A carrying frame, with a sack tied to it.
            wood, sack = (120, 86, 50), rough((176, 150, 106), 41)
            p["coat"].fill("back", sack, 1, 1, bw - 1, 8)
            p["coat"].fill("back", mix((176, 150, 106), 0.7), 1, 4, bw - 1, 5)
            for x in (0, bw - 1):
                p["coat"].fill("back", wood, x, 0, x + 1, 11)
            p["coat"].fill("back", wood, 0, 9, bw, 10)
            belt(p)

        def baker(p):
            white = (232, 228, 216)
            hat(p, white, (206, 200, 186), False, 43)
            for x in range(0, 10, 3):
                for side in ("front", "back", "left", "right"):
                    p["crown"].fill(side, mix(white, 0.88), x, 0, x + 1, 2)
            apron(p, bw, white, 44)
            for x, y in ((3, 5), (5, 8), (2, 9)):
                p["coat"].put("front", x, y, (214, 196, 160))

        def cook(p):
            red = (164, 54, 46)
            cap(p, red, None, 45)
            for x in range(0, 10, 3):
                for side in ("front", "back", "left", "right"):
                    p["crown"].put(side, x, 1, (232, 220, 200))
            apron(p, bw, (206, 190, 158), 46, 4)
            p["coat"].around(red, 0, 1)
            p["coat"].fill("front", red, bw // 2 - 1, 1, bw // 2 + 1, 3)
            p["coat"].fill("front", (150, 104, 60), bw - 4, 8, bw - 2, 10)

        def smith(p):
            hide = (74, 52, 40)
            apron(p, bw, hide, 47, 1)
            p["sleeve"].around(rough((60, 44, 36), 48), 7, 12)
            p["sleeve"].fill("bottom", (60, 44, 36))
            p["sleeve"].around((104, 78, 52), 7, 8)
            p["over"].around((128, 44, 36), 1, 2)
            for x, y in ((2, 6), (bw - 3, 9), (4, 10)):
                p["coat"].put("front", x, y, (38, 28, 24))
            p["coat"].put("front", bw // 2, 8, IRON)

        def lumberjack(p):
            check = lambda x, y: (58, 30, 30) if x % 3 == 0 and y % 3 == 0 else (110, 38, 34) if x % 3 == 0 or y % 3 == 0 else (158, 48, 40)
            vest(p, bw, (158, 48, 40), 49)
            for side in ("right", "left", "back"):
                p["coat"].fill(side, check, 0, 0, 99, 11)
            p["coat"].fill("front", check, 0, 0, bw // 2 - 1, 11)
            p["coat"].fill("front", check, bw // 2 + 1, 0, bw, 11)
            cap(p, (62, 88, 62), None, 50)
            belt(p)

        def fisher(p):
            oil = (206, 164, 54)
            hat(p, oil, mix(oil, 0.7), True, 51)
            vest(p, bw, oil, 52, False)
            p["coat"].fill("front", mix(oil, 0.75), bw // 2, 0, bw // 2 + 1, 11)
            for y in (2, 5, 8):
                p["coat"].put("front", bw // 2 - 1, y, (90, 64, 40))
            p["skirt"].around(rough(mix(oil, 0.95), 53), 1, 6)
            p["sleeve"].around(rough(oil, 54), 0, 6)
            p["sleeve"].fill("top", oil)

        def herder(p):
            hat(p, (124, 92, 60), (78, 56, 38), True, 55)
            fleece = lambda x, y: mix((226, 214, 190), 0.86 if (x * 7 + y * 5) % 4 == 0 else 1.02 if (x + y) % 2 else 0.95)
            vest(p, bw, (226, 214, 190), 56)
            for side in ("right", "left", "back"):
                p["coat"].fill(side, fleece, 0, 0, 99, 11)
            p["coat"].fill("front", fleece, 0, 0, bw // 2 - 1, 11)
            p["coat"].fill("front", fleece, bw // 2 + 1, 0, bw, 11)
            p["coat"].fill("back", LEATHER, 0, 6, bw, 7)

        def miner(p):
            iron = mix(IRON, 0.72)
            cap(p, iron, mix(iron, 0.9), 57)
            p["crown"].fill("front", (90, 66, 44), 3, 0, 7, 4)
            p["crown"].fill("front", (255, 226, 130), 4, 1, 6, 3)
            for x, y in ((i, i) for i in range(12)):
                p["coat"].fill("front", LEATHER, x * bw // 12, y, x * bw // 12 + 2, y + 1)
                p["coat"].fill("back", LEATHER, bw - 2 - x * bw // 12, y, bw - x * bw // 12, y + 1)
            belt(p)
            p["sleeve"].around((70, 62, 58), 9, 12)

        def builder(p):
            blue = (74, 104, 138)
            cap(p, (214, 200, 168), None, 58)
            vest(p, bw, blue, 59)
            belt(p, (122, 82, 46), 9)
            for side in ("right", "left"):
                p["skirt"].fill(side, (122, 82, 46), 1, 0, 5, 4)
            p["skirt"].fill("front", (122, 82, 46), 0, 0, 3, 4)
            p["skirt"].put("front", 1, 0, IRON)
            p["coat"].fill("front", (232, 224, 200), bw - 3, 3, bw - 1, 5)

        def shopkeeper(p):
            green = (52, 92, 66)
            vest(p, bw, green, 60, False)
            gold = (214, 178, 84)
            p["coat"].fill("front", (228, 222, 206), bw // 2 - 1, 0, bw // 2 + 1, 2)
            for y in (3, 5, 7, 9):
                p["coat"].put("front", bw // 2, y, gold)
            p["coat"].fill("front", gold, 1, 6, bw // 2, 7)
            p["over"].fill("top", rough((46, 80, 58), 61, 0.05))
            p["over"].around((40, 70, 52), 0, 2)
            p["sleeve"].around((44, 40, 48), 4, 5)
            p["skirt"].fill("left", (136, 98, 56), 1, 1, 4, 5)
            p["skirt"].put("left", 2, 1, gold)

        def archer(p):
            # A hood, a leather jerkin and bracer, and a quiver on the back.
            green = (66, 84, 48)
            cap(p, green, None, 71)
            hood = rough(green, 72)
            for side in ("right", "left", "back"):
                p["over"].fill(side, hood, 0, 0, 99, 7)
            p["over"].fill("top", hood)
            p["over"].fill("front", hood, 0, 0, 8, 1)
            leather = rough((110, 78, 48), 73)
            for side in ("right", "left"):
                p["coat"].fill(side, leather)
            belt(p)
            p["coat"].fill("back", (92, 60, 36), bw - 4, 1, bw - 1, 9)
            for x in range(bw - 4, bw - 1):
                p["coat"].put("back", x, 0, (226, 222, 210))
            for y in range(9):
                x = y * (bw - 1) // 9
                p["coat"].put("front", x, y, LEATHER)
            p["sleeve"].around(LEATHER, 7, 10)

        for paint in (archer, hauler, baker, cook, smith, lumberjack, fisher, herder, miner, builder, shopkeeper):
            draw(paint.__name__, paint)


# ---- Blocks and items

def tile(draw):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw(img.load())
    return img


STONE = (126, 126, 128)


def stone(px, seed, joints):
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            px[x, y] = (*mix(STONE, 1 + r.uniform(-0.08, 0.08)), 255)
    for x, y, w, h in joints:
        for i in range(w):
            for j in range(h):
                edge = 0.62 if i == w - 1 or j == h - 1 else 1.18 if i == 0 or j == 0 else 1
                if edge != 1:
                    px[x + i, y + j] = (*mix(px[x + i, y + j][:3], edge), 255)


def blocks():
    save(tile(lambda px: stone(px, 1, [(0, 0, 9, 5), (9, 0, 7, 5), (0, 5, 5, 6), (5, 5, 7, 6), (12, 5, 4, 6), (0, 11, 8, 5), (8, 11, 8, 5)])),
         "block", "hearthstone_side")
    save(tile(lambda px: stone(px, 2, [(0, 0, 8, 8), (8, 0, 8, 6), (0, 8, 6, 8), (6, 8, 10, 8), (8, 6, 8, 2)])), "block", "hearthstone_top")

    def rim(px):
        stone(px, 3, [(0, 0, 8, 2), (8, 0, 8, 2), (0, 14, 6, 2), (6, 14, 10, 2), (0, 2, 2, 6), (0, 8, 2, 6), (14, 2, 2, 5), (14, 7, 2, 7)])
        # Copper nails, as in the recipe.
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            px[x, y] = (206, 122, 84, 255)
    save(tile(rim), "block", "hearthstone_rim")

    def bowl(lit):
        def draw(px):
            r = random.Random(5)
            for y in range(16):
                for x in range(16):
                    ash = r.choice([(58, 54, 52), (72, 68, 64), (44, 40, 40), (96, 92, 88)])
                    px[x, y] = (*ash, 255)
            for x0, y0, dx, dy in ((3, 4, 1, 1), (4, 12, 1, -1), (8, 3, 0, 1)):
                for i in range(9):
                    x, y = x0 + dx * i, y0 + dy * i
                    if 2 <= x < 14 and 2 <= y < 14:
                        px[x, y] = (*mix((92, 64, 40), r.uniform(0.7, 1.1)), 255)
                        px[min(13, x + 1), y] = (*mix((66, 46, 30), r.uniform(0.7, 1.1)), 255)
            if lit:
                for y in range(16):
                    for x in range(16):
                        away = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                        if r.random() < 1.05 - away / 7:
                            px[x, y] = (*r.choice([(255, 214, 92), (252, 158, 44), (226, 98, 26), (255, 238, 160)] if away < 4
                                                  else [(226, 98, 26), (186, 58, 20), (252, 158, 44)]), 255)
        return draw
    save(tile(bowl(False)), "block", "hearthstone_bowl")
    save(tile(bowl(True)), "block", "hearthstone_bowl_lit")

    paper, ink = (226, 211, 170), (92, 74, 58)

    def page(px, inset=2):
        r = random.Random(7)
        for y in range(1, 15):
            for x in range(2, 14):
                edge = 0.84 if x in (2, 13) or y == 14 else 1
                px[x, y] = (*mix(paper, edge * r.uniform(0.96, 1.03)), 255)
        for y, a, b in ((4, 4, 12), (6, 4, 11), (8, 4, 12), (10, 4, 9)):
            for x in range(a, b):
                if r.random() < 0.86:
                    px[x, y] = (*mix(ink, r.uniform(0.9, 1.3)), 255)
        for x in range(5, 11):
            px[x, 2] = (*ink, 255)

    def seal(px, x0=4, y0=11):
        for y in range(3):
            for x in range(3):
                px[x0 + x, y0 + y] = (*((176, 52, 44) if (x, y) != (1, 1) else (214, 92, 76)), 255)
    save(tile(page), "block", "charter")
    save(tile(seal), "block", "charter_seal")

    def stake(px):
        r = random.Random(9)
        for y in range(16):
            for x in range(16):
                px[x, y] = (*mix((134, 102, 62), r.uniform(0.86, 1.06) * (0.84 if x % 4 == 3 else 1)), 255)
        for y in range(2, 5):
            for x in range(11, 14):
                px[x, y] = (*mix((168, 54, 48), r.uniform(0.9, 1.1)), 255)
        for y in range(6, 12):
            for x in range(11, 16):
                px[x, y] = (0, 0, 0, 0) if x > 13 and y in (8, 9) or x == 15 and y in (7, 10) else (*mix((182, 60, 52), r.uniform(0.9, 1.1)), 255)
    save(tile(stake), "block", "boundary_stake")

    # Dark wood, so that it is not taken for a stake. The band has the colour of the route and as many notches as its number.
    for route, colour in enumerate(((196, 160, 58), (74, 124, 168), (104, 146, 66), (150, 88, 156)), 1):
        def post(px):
            r = random.Random(12)
            for y in range(16):
                for x in range(16):
                    px[x, y] = (*mix((92, 68, 46), r.uniform(0.86, 1.08) * (0.8 if x % 4 == 3 else 1)), 255)
            for y in range(0, 5):
                for x in range(8, 16):
                    px[x, y] = (*mix(colour, r.uniform(0.92, 1.08)), 255)
            for n in range(route):
                for y in (1, 2, 3):
                    px[8 + 2 * n, y] = (244, 238, 220, 255)
        save(tile(post), "block", f"patrol_post_{route}")

    def post_item(px):
        for y in range(2, 15):
            for x in range(6, 10):
                px[x, y] = (*mix((92, 68, 46), 0.7 if x == 9 else 1.1 if x == 6 else 0.95), 255)
        for y in range(3, 8):
            for x in range(5, 11):
                px[x, y] = (*mix((196, 160, 58), 0.8 if x == 10 or y == 7 else 1.05), 255)
        for y in (4, 5, 6):
            px[7, y] = (244, 238, 220, 255)
    save(tile(post_item), "item", "patrol_post")

    def charter_item(px):
        page(px)
        for x in range(1, 15):
            px[x, 0] = (*mix((134, 102, 62), 1.1), 255)
            px[x, 1] = (*mix((134, 102, 62), 0.75), 255)
        seal(px, 10, 11)
    save(tile(charter_item), "item", "charter")

    def stake_item(px):
        for i in range(12):
            px[3 + i, 14 - i] = (*mix((134, 102, 62), 1.1), 255)
            px[4 + i, 14 - i] = (*mix((134, 102, 62), 0.7), 255)
        for x, y in ((10, 5), (11, 6), (11, 5), (12, 6), (12, 7), (13, 7), (11, 7), (12, 8), (13, 8), (11, 8), (12, 9), (10, 6), (10, 7), (13, 9)):
            px[x, y] = (*mix((182, 60, 52), 0.8 if (x + y) % 3 == 0 else 1.1), 255)
    save(tile(stake_item), "item", "boundary_stake")

    def book(px):
        cover, dark = (128, 52, 44), (84, 32, 30)
        for y in range(2, 14):
            for x in range(3, 13):
                px[x, y] = (*(dark if x in (3, 12) or y in (2, 13) else cover), 255)
        for y in range(3, 15):
            px[13, y] = (*(paper if y % 2 else mix(paper, 0.8)), 255)
        for x in range(4, 14):
            px[x, 14] = (*(mix(paper, 0.85)), 255)
        for y in range(2, 14):
            px[4, y] = (*mix(cover, 0.72), 255)
        for x, y in ((8, 4), (7, 5), (8, 5), (7, 6), (8, 6), (9, 6), (7, 7), (8, 7), (9, 7), (8, 8), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10)):
            px[x, y] = (232, 196, 96, 255)
    save(tile(book), "item", "realm_book")

    def egg(px):
        r = random.Random(4)
        spans = {1: (6, 9), 2: (5, 10), 3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (3, 12), 7: (3, 12), 8: (3, 12), 9: (3, 12), 10: (3, 12), 11: (3, 12),
                 12: (4, 11), 13: (4, 11), 14: (5, 10)}
        for y, (a, b) in spans.items():
            for x in range(a, b + 1):
                c = (224, 178, 140) if y < 7 else (111, 125, 58)
                shade = 0.72 if x == b or y == 14 else 1.1 if x == a + 1 and y < 12 else 1
                px[x, y] = (*mix(c, shade * r.uniform(0.96, 1.04)), 255)
        for x in range(5, 11):
            px[x, 3] = px[x, 2] = (110, 74, 44, 255)
        for x in (6, 9):
            px[x, 5] = (60, 40, 30, 255)
        for x in range(3, 13):
            px[x, 10] = (96, 66, 40, 255)
        px[8, 10] = (206, 170, 90, 255)
    save(tile(egg), "item", "settler_spawn_egg")


if __name__ == "__main__":
    skins(), eyes(), hair(), beards(), bottoms(), tops(), work_clothes(), trades(), blocks()

"""Draws every texture of this mod: python make_textures.py. Needs Pillow."""
import math
import random

from PIL import Image

from canvas import box, save, vary
import eggs


def blend(a, b, part):
    return tuple(round(x + (y - x) * part) for x, y in zip(a, b))


# ---- Tuff golem

STONE = [(108, 109, 102), (122, 122, 114), (94, 96, 91), (134, 134, 124)]
SEAM = (66, 68, 66)
EYE = (255, 196, 84)


def golem():
    rng = random.Random(7)
    img = Image.new("RGBA", (64, 64))
    light, shadow, socket = (158, 166, 156), (68, 72, 70), (30, 34, 34)

    def stone(face, x, y):
        colour = vary(rng, STONE[(x // 2 * 3 + y // 2 * 5 + rng.randint(0, 1)) % 4], 4)
        return blend(colour, shadow, .4) if rng.random() < .05 else colour

    def head(face, x, y):
        colour = stone(face, x, y)
        if face == "front" and y in (3, 4) and not 3 <= x <= 5:
            # Deep sockets. The eyes themselves are boxes of their own.
            return socket
        if face != "front" and face not in ("top", "bottom") and y == 7:
            return blend(colour, shadow, .5)
        if y == 0 and face != "top" or face == "top" and y == 7:
            return blend(colour, light, .6)
        # A crack.
        return shadow if (face, x, y) in (("front", 7, 1), ("front", 8, 1), ("left", 0, 1), ("left", 1, 2), ("back", 3, 3), ("back", 3, 4), ("back", 4, 5)) else colour

    def nose(face, x, y):
        colour = blend(stone(face, x, y), light, .3)
        if face == "front":
            return blend(colour, light, .5) if y == 0 or x == 0 else blend(colour, shadow, .55) if y == 3 or x == 2 else colour
        return blend(colour, shadow, .55) if face != "top" else colour

    def arm(face, x, y):
        colour = stone(face, x, y)
        if y == 0 and face != "bottom":
            return blend(colour, light, .55)
        if y >= 8 and face not in ("top", "bottom"):
            # Fingers.
            return shadow if x % 2 and y == 9 else blend(colour, light, .3)
        return shadow if (x, y) in ((1, 3), (2, 4)) and face != "top" else colour

    gold, dark = [(222, 168, 46), (212, 156, 38), (232, 180, 60)], [(38, 36, 34), (46, 43, 40)]

    def hem(face, x, y):
        if face in ("top", "bottom") or y < 3:
            return None
        point = (x // 2 + (face in ("right", "left"))) % 2 == 0
        if y == 3:
            return vary(rng, rng.choice(gold), 3) if point else None
        return vary(rng, rng.choice(dark if y == 5 and point else gold), 3)

    box(img, 0, 0, 9, 8, 8, head)
    box(img, 34, 0, 3, 4, 2, nose)
    box(img, 34, 8, 4, 2, 5, lambda f, x, y: shadow if f == "front" and y == 1 and x in (1, 3) else stone(f, x, y))
    box(img, 0, 16, 9, 6, 7, stone)
    box(img, 32, 16, 3, 10, 5, arm)
    box(img, 0, 30, 10, 6, 8, hem)
    # The eyes are almost flat, so all of their patch is eye.
    for x in range(4):
        for y in range(3):
            img.putpixel((46 + x, y), (*((112, 208, 246) if y < 1 else (54, 160, 220)), 255))
    save(img, "entity/tuff_golem.png")


def cloak():
    """Greys only: the game multiplies them with the colour of the wool. The hem is on the golem itself."""
    rng = random.Random(11)
    img = Image.new("RGBA", (64, 64))

    def cloth(face, x, y):
        if face == "top":
            return (200, 200, 200)
        if face == "bottom" or y > 3 or y == 3 and (x // 2 + (face in ("right", "left"))) % 2 == 0:
            return None
        return ((178 if y == 0 else 240 if (x + y) % 2 else 226) + rng.randint(-6, 6),) * 3

    box(img, 0, 30, 10, 6, 8, cloth)
    save(img, "entity/tuff_golem_cloak.png")


# ---- Glare

LEAF = [(78, 118, 44), (96, 140, 52), (64, 100, 40), (116, 158, 62)]
SHADE = (38, 58, 30)
FACE = (46, 42, 32)


def glare():
    rng = random.Random(21)
    img = Image.new("RGBA", (64, 64))
    lime, green, moss, black = (198, 240, 44), (112, 160, 28), (50, 76, 18), (18, 24, 10)
    bark = (108, 72, 28)

    def vines(depth, seed):
        """Strands of their own length and brightness, side by side. depth: how much darker they get, from 0 at the top."""
        own = random.Random(seed)
        tones = [[own.random() for _ in range(6)] for _ in range(64)]

        def shade(face, x, y):
            column = (x + {"front": 0, "left": 12, "back": 23, "right": 35}.get(face, 47)) % 64
            tone = tones[column][min(5, y // 3)] * .55 + depth(y) + (-.16 if face == "front" else .16 if face in ("top", "back") else .28)
            colour = blend(lime, green, max(0, min(1, (tone - .22) * 2.6))) if tone < .62 else blend(green, moss, min(1, (tone - .62) * 2.4))
            return vary(rng, colour, 5)
        return shade

    upper, lower, last = vines(lambda y: y * .035, 1), vines(lambda y: .38 + y * .06, 2), vines(lambda y: .55 + y * .08, 3)
    fringe = [random.Random(4 + n).choice((0, 0, 1, 1, 2, 3)) for n in range(64)]

    # What shows through the gap: dark.
    box(img, 0, 0, 11, 9, 10, lambda f, x, y: vary(rng, black, 3))

    def shell(face, x, y):
        if face == "bottom":
            return None
        if face == "top":
            return upper(face, x, y // 2)
        if face == "front" and (4 <= y <= 6 or y == 3 and x % 5 != 1 or y == 7 and x % 4 == 2):
            return None
        # The gap goes on a little around the corners.
        if (face == "right" and x > 8 or face == "left" and x < 2) and y in (4, 5):
            return None
        column = x + {"front": 0, "left": 12, "back": 23, "right": 35}[face]
        return None if y > 10 - fringe[column] else upper(face, x, y)

    box(img, 0, 19, 12, 11, 11, shell)

    def hanging(height, vine, turn):
        def shade(face, x, y):
            if face in ("top", "bottom"):
                return None if face == "bottom" else moss
            column = x + turn + {"front": 0, "left": 10, "back": 19, "right": 29}[face]
            if y > height - 1 - fringe[column % 64]:
                return None
            return vary(rng, bark, 6) if (column * 7 + y // 2 * 5) % 17 == 0 else black if (column * 5 + y // 2 * 3) % 7 == 0 else vine(face, x, y)
        return shade
    box(img, 0, 42, 10, 6, 9, hanging(6, lower, 7))
    box(img, 40, 42, 6, 5, 5, hanging(5, last, 23))
    box(img, 0, 57, 13, 4, 1, lambda f, x, y: None if f == "bottom" or f != "top" and y > (3, 1, 2, 3, 2, 1, 2, 2, 1, 3, 2, 1, 3)[x % 13] else upper("front", x, 0 if f == "top" else y))
    # Almost flat, so all of the patch is eye: white, with an orange pupil in the middle.
    for x in range(7):
        for y in range(3):
            colour = ((216, 124, 34) if y < 1 else (186, 92, 24)) if x in (1, 4) else (244, 250, 246) if y < 1 else (196, 218, 214)
            img.putpixel((44 + x, y), (*colour, 255))
    save(img, "entity/glare.png")


# ---- Moobloom

GOLD = [(244, 186, 44), (250, 200, 62), (234, 170, 34)]
CREAM = (250, 240, 208)
HOOF = (92, 66, 44)


def moobloom():
    rng = random.Random(33)
    img = Image.new("RGBA", (96, 64))
    yellow = [(250, 206, 34), (254, 214, 48), (244, 196, 26)]
    amber = [(222, 148, 26), (230, 158, 34), (214, 138, 20)]
    cream, horn = (244, 224, 142), [(146, 134, 116), (124, 112, 98)]
    muzzle, nostril = [(134, 108, 94), (122, 97, 84)], (56, 38, 34)
    pick = lambda colours, by=4: vary(rng, rng.choice(colours), by)
    patches = [(4, 3, 3.1), (13, 7, 2.9), (8, 9, 1.8)]

    def body(face, x, y):
        if face in ("left", "right"):
            if any((x - a) ** 2 + (y - b) ** 2 < r * r for a, b, r in patches):
                return vary(rng, cream, 4)
            return pick(yellow) if y == 0 else pick(amber)
        if face == "bottom":
            return blend(pick(amber), (150, 92, 20), .3)
        if face == "top" and any((x - a) ** 2 + (y - b) ** 2 < r for a, b, r in ((2, 13, 7), (9, 7, 6), (3, 3, 4))):
            return vary(rng, cream, 4)
        return pick(yellow) if face == "top" else pick(amber)

    def head(face, x, y):
        if face == "front":
            if y in (3, 4) and x in (1, 2, 7, 8):
                return (46, 26, 26) if y == 3 or x in (2, 7) else (74, 42, 34)
            if y == 0 and 1 < x < 8 or y == 1 and x in (3, 4, 5):
                return vary(rng, cream, 4)
            return pick(amber) if y == 2 and 4 <= x <= 5 else pick(yellow)
        if face == "top":
            return vary(rng, cream, 4) if 2 < x < 8 and y > 3 else pick(yellow)
        return vary(rng, cream, 4) if face == "right" and 2 <= x <= 4 and 5 <= y <= 7 else pick(amber)

    box(img, 0, 0, 12, 11, 18, body)
    box(img, 60, 0, 5, 1, 5, lambda f, x, y: vary(rng, (236, 176, 120), 4))
    box(img, 60, 6, 1, 9, 1, lambda f, x, y: pick(amber))
    box(img, 64, 6, 2, 3, 2, lambda f, x, y: vary(rng, cream, 6))
    box(img, 0, 30, 10, 9, 8, head)
    box(img, 40, 30, 6, 4, 1, lambda f, x, y: nostril if f == "front" and y in (1, 2) and x in (1, 4) else blend(pick(muzzle), (176, 150, 132), .4) if y == 0 else pick(muzzle))
    box(img, 56, 30, 2, 3, 2, lambda f, x, y: blend(pick(horn), (196, 186, 168), .5) if y == 0 or f == "top" else pick(horn))
    box(img, 40, 36, 3, 3, 1, lambda f, x, y: (150, 84, 22) if f == "front" and y == 1 and x > 0 else pick(amber))
    box(img, 0, 48, 4, 11, 4, lambda f, x, y: vary(rng, (108, 74, 32), 5) if y > 8 else pick(yellow) if f == "front" else pick(amber))

    def sunflower(left, turn):
        """A round head of petals with a brown rim and a dark heart, over two broad leaves."""
        for x in range(12):
            for y in range(12):
                dx, dy = x - 5.5, y - 4
                far, way = math.hypot(dx, dy), math.atan2(dy, dx) + turn
                edge = 4.25 + .45 * math.cos(way * 8)
                colour = None
                if far < 1.3:
                    colour = (150, 88, 22)
                elif far < 2.2:
                    colour = (206, 126, 28) if (x + y) % 2 else (176, 104, 24)
                elif far < edge - .95:
                    colour = vary(rng, (254, 216, 52), 4) if math.cos(way * 8) > -.5 else (238, 172, 34)
                elif far < edge:
                    colour = (196, 118, 20)
                elif y >= 8 and abs(abs(dx) - 2.8) < 11.6 - y or y >= 8 and abs(dx) < 1:
                    colour = vary(rng, (118, 176, 34) if y < 10 else (78, 128, 28), 5)
                if colour:
                    img.putpixel((left + x, 50 + y), (*colour, 255))
                    img.putpixel((left + 23 - x, 50 + y), (*colour, 255))
    sunflower(20, 0)
    sunflower(44, .39)
    save(img, "entity/moobloom.png")
    moobloom_pollen(img)


def moobloom_pollen(cow):
    """What a bee leaves: pale dust on the petals and along the back, running down the sides in drifts."""
    rng = random.Random(41)
    img = Image.new("RGBA", (96, 64))
    dust = lambda: vary(rng, rng.choice([(255, 244, 164), (255, 236, 128), (255, 228, 104)]), 3)
    # How far it has run down, column by column, all the way round the edge of the back.
    drift = [3, 2, 4, 5, 3, 1, 2, 4, 6, 4, 2, 3, 5, 3, 1, 2, 4, 3]

    def body(face, x, y):
        if face == "top":
            return dust() if rng.random() < .86 else None
        if face == "bottom":
            return None
        deep = drift[x % len(drift)]
        return dust() if y < deep or y == deep + 1 and rng.random() < .35 else None

    def head(face, x, y):
        if face == "top":
            return dust() if rng.random() < .8 else None
        return dust() if face in ("left", "right", "back") and y < drift[(x + 5) % len(drift)] - 2 else None

    box(img, 0, 0, 12, 11, 18, body)
    box(img, 0, 30, 10, 9, 8, head)
    # On the flowers it lies on the petals only: their dark tips turn gold, heart and leaves stay.
    for x in range(20, 68):
        for y in range(50, 62):
            red, green, blue, solid = cow.getpixel((x, y))
            if solid and red > 230 and green > 160:
                img.putpixel((x, y), (*(dust() if green > 200 else (255, 250, 206)), 255))
            elif solid and (red, green) == (196, 118):
                img.putpixel((x, y), (246, 196, 72, 255))
    save(img, "entity/moobloom_pollen.png")


def golden_milk():
    """A pail with a wide rim, golden to the brim, a petal afloat on it."""
    rows = """
................
................
...kkkkkkkkkk...
..kwwllllllssk..
.kwgyyyhyyyygsk.
.kwyhyyyyppyysk.
.kswyyyyppyywsk.
..ksswwwwwwssk..
..klwllllssmdk..
..klwlllsssmdk..
..kklwllssmmdk..
...klwllssmdk...
...klllssmmdk...
....klssmmdk....
.....kkkkkk.....
................""".split()
    colours = {"k": (52, 52, 58), "w": (232, 234, 236), "l": (196, 199, 203), "s": (156, 159, 165), "m": (124, 127, 134), "d": (92, 94, 102),
               "g": (214, 150, 28), "y": (252, 206, 66), "h": (255, 236, 150), "p": (255, 250, 222)}
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                img.putpixel((x, y), (*colours[letter], 255))
    save(img, "item/golden_milk_bucket.png")


# ---- Rascal

MOSS = [(74, 104, 62), (62, 90, 54), (88, 120, 70)]
SKIN = [(116, 142, 158), (106, 132, 150), (126, 152, 166)]
CLOTH = [(92, 66, 88), (82, 58, 80), (102, 76, 96)]
BURLAP = [(168, 132, 84), (156, 120, 74), (180, 146, 96)]
ROPE = (112, 80, 46)
GLOW = (255, 206, 92)


def rascal():
    rng = random.Random(45)
    img = Image.new("RGBA", (128, 64))
    teal = [(30, 118, 100), (36, 130, 110), (25, 106, 91)]
    light, deep, seam = (66, 158, 134), (14, 74, 66), (10, 50, 48)
    pale = [(206, 216, 218), (216, 226, 227), (194, 205, 209)]
    shade_of = (148, 164, 172)
    navy = [(26, 58, 82), (32, 68, 94)]
    brown = [(134, 78, 32), (146, 88, 38), (122, 69, 27)]
    strap = (84, 45, 17)
    gold = [(196, 138, 52), (212, 156, 66), (182, 124, 44)]
    pick = lambda colours, by=3: vary(rng, rng.choice(colours), by)

    def face_of(face, x, y):
        if face == "front":
            # Shadow of the hood, a dark band with the eyes in it, a pale mask, and one bit of pink.
            if x in (0, 8) or y < 3:
                return pick([deep])
            if y in (3, 4):
                if x in (2, 6):
                    return (120, 208, 226) if y == 3 else (232, 242, 244)
                return (24, 44, 62) if y == 3 else (42, 66, 84)
            if y == 6 and x in (4, 5):
                return (208, 112, 130)
            return vary(rng, shade_of, 3) if y == 7 else pick(pale)
        return pick([deep]) if y == 7 and face != "top" else pick(teal)

    def hood(face, x, y):
        if face == "top":
            if 6 <= x <= 8 and 4 <= y <= 6:
                return pick(navy)
            # A long seam with its cross stitches.
            if x == 3:
                return seam
            if x in (2, 4) and y % 3 == 1:
                return seam
            return light if y == 0 or x == 0 else blend(pick(teal), light, .35)
        if face == "bottom":
            return deep
        if y == 0:
            return blend(pick(teal), light, .6)
        if face == "front":
            return seam if x == 3 and y > 0 or x in (2, 4) and y == 2 else deep if y == 3 else pick(teal)
        if face == "left" and 5 <= x <= 7 and y in (1, 2):
            return pick(navy)
        if face == "right" and (y == 2 and 2 <= x <= 6 or y in (1, 3) and x in (3, 5)):
            return seam
        return pick(teal)

    box(img, 0, 0, 9, 8, 8, face_of)
    box(img, 0, 16, 10, 4, 9, hood)
    box(img, 38, 16, 10, 5, 4, lambda f, x, y: deep if f == "bottom" or f != "top" and y == 4 and x % 3 == 0 else pick(teal))
    box(img, 0, 34, 8, 8, 6, lambda f, x, y: seam if f == "front" and x == 4 and y % 2 else pick(teal))
    rags = [5, 4, 5, 3, 5, 5, 4]
    box(img, 0, 48, 9, 5, 7, lambda f, x, y: None if f in ("top", "bottom") or y >= rags[x % 7] else deep if y == rags[x % 7] - 1 else pick(teal))
    box(img, 32, 48, 7, 3, 5, lambda f, x, y: pick(navy))
    box(img, 38, 0, 3, 6, 3, lambda f, x, y: deep if y == 4 and f != "top" else pick(teal))
    box(img, 50, 0, 4, 4, 4, lambda f, x, y: vary(rng, shade_of, 4) if f == "bottom" or y == 3 and f != "top" or f == "back" else pick(pale))
    box(img, 38, 9, 3, 4, 3, lambda f, x, y: pick(navy) if y == 0 and f != "bottom" else vary(rng, shade_of, 3) if y == 1 or x == 2 else pick(pale))

    def pack(face, x, y):
        wide = 11 if face in ("front", "back", "top", "bottom") else 7
        if face in ("front", "back", "top") and x in (2, 8):
            return vary(rng, strap, 4)
        if face != "top" and (y == 10 or x in (0, wide - 1)):
            return blend(pick(brown), strap, .6)
        return blend(pick(brown), (178, 116, 56), .5) if face == "top" or y < 3 and (x * 3 + y) % 5 < 3 else pick(brown)
    box(img, 66, 0, 11, 11, 7, pack)
    box(img, 66, 18, 8, 7, 3, lambda f, x, y: vary(rng, strap, 4) if f != "top" and (y in (2, 6) or x in (0, 7)) else (222, 178, 84) if f == "back" and y == 3 and x in (3, 4) else pick(brown))

    def bedroll(face, x, y):
        if face in ("right", "left"):
            return vary(rng, strap, 4) if x in (0, 3) or y in (0, 3) else (232, 186, 96)
        if x in (3, 10):
            return vary(rng, strap, 4)
        return blend(pick(gold), (238, 192, 104), .6) if face == "top" else blend(pick(gold), strap, .35) if y == 3 else pick(gold)
    box(img, 66, 28, 14, 4, 4, bedroll)
    save(img, "entity/rascal.png")


# ---- Meerkat

FUR = [(196, 158, 108), (186, 148, 98), (206, 170, 120)]
BELLY = [(232, 212, 176), (224, 202, 164)]
DARK = (74, 54, 42)


def meerkat():
    rng = random.Random(58)
    img = Image.new("RGBA", (64, 32))
    fur = [(178, 116, 76), (188, 126, 84), (168, 107, 69)]
    belly = [(240, 206, 172), (248, 218, 186)]
    mask, nose = (72, 38, 28), (40, 20, 18)
    pick = lambda colours, by=3: vary(rng, rng.choice(colours), by)

    def body(face, x, y):
        if face == "bottom":
            return pick(belly)
        if face == "top":
            # Bars across the back, towards the tail.
            return blend(pick(fur), mask, .4) if y in (1, 3, 5) else pick(fur)
        return pick(belly) if y == 3 and face in ("left", "right") else pick(fur)

    def head(face, x, y):
        if face == "front":
            if y == 1:
                return (250, 236, 232) if x in (0, 4) else mask
            return mask if y == 2 and x in (0, 1, 3, 4) else pick(belly) if y == 3 else blend(pick(fur), belly[0], .5)
        if face in ("left", "right"):
            front = x == 3 if face == "right" else x == 0
            return mask if front and y in (1, 2) else pick(belly) if y == 3 else pick(fur)
        return pick(belly) if face == "bottom" else blend(pick(fur), belly[0], .3)

    box(img, 0, 0, 4, 4, 10, body)
    box(img, 28, 0, 5, 4, 4, head)
    box(img, 46, 0, 3, 2, 2, lambda f, x, y: nose if f == "front" and y == 0 or f == "top" and y == 1 else pick(belly))
    box(img, 46, 4, 1, 1, 1, lambda f, x, y: mask)
    box(img, 56, 0, 1, 4, 1, lambda f, x, y: mask if y == 3 or f == "bottom" else pick(fur))
    box(img, 56, 5, 2, 5, 2, lambda f, x, y: mask if f == "bottom" else pick(belly) if y == 4 else pick(fur))
    box(img, 0, 14, 1, 1, 11, lambda f, x, y: nose if f == "back" or f in ("top", "bottom") and y < 3 or f == "right" and x < 3 or f == "left" and x > 7
        else pick(fur))
    save(img, "entity/meerkat.png")


def burrow():
    rng = random.Random(61)
    sand = [(219, 205, 158), (212, 197, 149), (226, 212, 168), (203, 187, 138)]
    img = Image.new("RGBA", (16, 16))
    hole = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            colour = vary(rng, rng.choice(sand), 4)
            if rng.random() < .08:
                colour = blend(colour, (150, 126, 84), .6)
            img.putpixel((x, y), (*colour, 255))
            deep = min(x - 4, 11 - x, y - 3, 12 - y)
            hole.putpixel((x, y), (*blend((150, 126, 84), (28, 20, 16), min(1, max(0, deep + .4) / 2)), 255))
    save(img, "block/meerkat_burrow.png")
    save(hole, "block/meerkat_burrow_hole.png")


# ---- Iceologer

COAT = [(66, 92, 128), (58, 84, 118), (76, 104, 140)]
FURS = [(228, 234, 238), (212, 220, 228), (240, 244, 246)]
GREY = [(150, 160, 160), (142, 152, 153), (158, 168, 167)]
ICE = [(150, 196, 236), (168, 210, 244), (136, 182, 226)]


def iceologer():
    rng = random.Random(70)
    img = Image.new("RGBA", (96, 64))
    blue = [(22, 64, 170), (26, 72, 184), (20, 58, 158)]
    side = [(14, 42, 124), (17, 47, 134), (12, 38, 114)]
    trim, trim_shade = (240, 247, 252), (196, 214, 230)
    skin = [(142, 178, 198), (152, 188, 206), (132, 168, 190)]
    pale, brow = (208, 226, 238), (12, 28, 62)
    pick = lambda colours, by=3: vary(rng, rng.choice(colours), by)

    def cloak(face, x, y):
        if face == "front":
            return look(x - 3, y - 3)
        if face == "top":
            return blend(pick(blue), (60, 118, 226), .4) if x in (0, 15) or y == 11 else pick(blue)
        if face == "bottom":
            return (8, 24, 76)
        if y == 20:
            return (10, 30, 92)
        # Heavy folds.
        return vary(rng, (11, 34, 104), 3) if (x == 4 or x == 9) and y > 5 + x % 5 and face != "front" else pick(side if face != "back" else blue)

    def look(x, y):
        """The face, ten wide, from below the edge of the hood down to the chest."""
        if not 0 <= x < 10 or y < 0:
            return pick(side)
        inner = min(x, 9 - x)
        if y == 0 or y == 1 and inner == 0:
            return brow if y else trim_shade
        if y < 4:
            # A bald pale forehead, and brows that come down to the nose.
            return pick([brow], 2) if y == 3 and inner < 3 else vary(rng, pale, 3) if y < 3 and inner > 1 else pick(skin)
        if y == 4:
            return pick([brow], 2)
        if y in (5, 6):
            return pick([brow], 2) if inner == 0 else (240, 247, 250) if inner == 1 else ((236, 54, 48) if y == 5 else (196, 36, 40)) if inner == 2 else pick(skin)
        if y < 14:
            return (24, 44, 84) if y == 12 and inner > 1 else vary(rng, pale, 4) if inner in (1, 2) and y < 11 else pick(skin)
        return (120, 134, 150) if y % 2 else (150, 164, 178)

    box(img, 0, 0, 16, 21, 12, cloak)
    box(img, 58, 0, 16, 3, 2, lambda f, x, y: trim if f == "front" and y == 2 and 2 <= x <= 13 or f == "bottom" else blend(pick(blue), (60, 118, 226), .5) if f == "front" and y == 0 else pick(blue))
    right = lambda f, x, y: (trim if f == "front" and x == 2 or f == "left" else pick(side) if f == "right" else pick(blue)) if y or f != "front" or x < 2 else trim
    box(img, 58, 5, 3, 18, 2, right)
    box(img, 68, 5, 3, 18, 2, lambda f, x, y: trim if f == "front" and x == 0 or f == "right" else pick(side) if f == "left" else pick(blue))
    def nose(face, x, y):
        # A pale slab with a dark outline, so that it stands out from the front too.
        if face != "front":
            return pick([(92, 134, 162), (84, 124, 152)]) if face != "top" else (222, 238, 246)
        return (70, 108, 138) if x in (0, 3) or y == 6 else (236, 247, 252) if y == 0 else vary(rng, (196, 222, 234) if x == 1 else (178, 208, 224), 3)
    box(img, 78, 5, 4, 7, 3, nose)
    box(img, 0, 34, 8, 9, 6, lambda f, x, y: (trim if x in (0, 7) else (112, 126, 142) if y % 2 else (160, 174, 188)) if f == "front" else pick(side))
    box(img, 28, 34, 4, 11, 4, lambda f, x, y: trim if y == 10 and f not in ("top", "bottom") else pick(blue))
    box(img, 44, 34, 4, 4, 4, lambda f, x, y: vary(rng, (150, 182, 204), 3) if f == "bottom" or y == 3 and f != "top" else vary(rng, pale, 4))
    box(img, 60, 34, 4, 5, 4, lambda f, x, y: (20, 40, 78) if y == 4 and f not in ("top", "bottom") else pick([(38, 128, 182), (46, 140, 194)]) if y > 1 else pick(side))
    save(img, "entity/iceologer.png")


def conjured_ice():
    rng = random.Random(77)
    img = Image.new("RGBA", (144, 98))

    def ice(width, height):
        cracks = {(rng.randrange(24), rng.randrange(24)) for _ in range(14)}

        def shade(face, x, y):
            colour = vary(rng, ICE[(x // 3 + y // 4) % 3], 4)
            if (x - y) % 11 == 0 and (x // 4 + y // 5) % 2:
                return (214, 238, 252)
            if (x, y) in cracks or (x - 1, y - 1) in cracks or (x - 1, y) in cracks:
                return (104, 150, 204)
            if y == 0 or x == 0 or face == "top" and rng.random() < .35:
                return blend(colour, (244, 251, 255), .65)
            return colour
        return shade

    box(img, 0, 0, 20, 18, 20, ice(20, 18))
    box(img, 0, 38, 24, 10, 14, ice(24, 10))
    box(img, 0, 62, 14, 4, 16, ice(14, 4))
    box(img, 60, 62, 12, 11, 24, ice(12, 11))
    box(img, 80, 0, 3, 3, 3, lambda f, x, y: blend(ICE[y % 3], (244, 251, 255), .5))
    box(img, 80, 6, 2, 2, 2, lambda f, x, y: blend(ICE[y % 3], (244, 251, 255), .5))
    save(img, "entity/conjured_ice.png")

    # 32 pixels are two blocks. The dark part is as big as the ice, the pale rim a warning around it.
    shadow = Image.new("RGBA", (128, 32))
    for x in range(32):
        for y in range(32):
            edge = max(abs(x - 15.5), abs(y - 15.5))
            if edge + .3 * min(abs(x - 15.5), abs(y - 15.5)) < 15.5:
                if edge < 12.5:
                    pixel = (18, 26, 56, 205 if edge < 11 else 225)
                elif edge < 14:
                    pixel = (196, 232, 255, 235) if (x + y) % 5 else (255, 255, 255, 255)
                else:
                    pixel = (196, 232, 255, 110) if (x * 3 + y * 5) % 4 else (0, 0, 0, 0)
                shadow.putpixel((32 + x, y), pixel)
    save(shadow, "entity/conjured_ice_shadow.png")


def wildfire():
    rng = random.Random(80)
    img = Image.new("RGBA", (128, 64))
    iron = [(70, 32, 28), (82, 39, 32), (59, 26, 25)]
    pick = lambda colours, by=4: vary(rng, rng.choice(colours), by)

    def glow(heat):
        """From deep orange to nearly white."""
        steps = [(226, 104, 22), (246, 152, 42), (253, 196, 84), (255, 226, 130), (255, 246, 190)]
        at = max(0, min(3.99, heat * 4))
        return vary(rng, blend(steps[int(at)], steps[int(at) + 1], at % 1), 3)

    def flame(height, top, end):
        """Uneven upright streaks, cooler towards the ground."""
        streaks = [rng.uniform(-.16, .16) for _ in range(64)]
        return lambda f, x, y: top + (end - top) * y / height + streaks[(x + 13 * len(f) + y // 7 * 5) % 64]

    def helmet(face, x, y):
        if face in ("top", "bottom"):
            return None
        # Teeth all around the top, over a band with a lighter rim.
        if y < 3:
            tall = x in (0, 1, 4, 7, 8)
            return pick(iron) if tall and (y > 0 or x in (0, 4, 8)) else None
        if face != "front":
            low = 8 + (x * 5 % 3 if face == "back" else 1 if x % 3 else -1)
            return None if y > low else (112, 58, 42) if y == 3 else pick(iron)
        if y == 3:
            return (112, 58, 42)
        if y == 5 and x == 4:
            return (238, 48, 44)
        if y == 4 and x == 4:
            return (255, 122, 92)
        # A frown over narrow eyes, and a guard down to the chin.
        if y == 6 and x in (1, 7):
            return (40, 16, 18)
        if y == 7 and x in (1, 2, 6, 7):
            return (255, 255, 236) if x in (2, 6) else (255, 214, 96)
        if y > 8 and not 2 <= x <= 6 or y == 11 and x != 4 or y == 10 and x in (2, 6):
            return None
        return (40, 16, 18) if y == 9 and 3 <= x <= 5 else pick(iron)

    hair = flame(8, .95, .45)
    box(img, 0, 0, 8, 8, 8, lambda f, x, y: glow(1 if f == "top" else .3 if f == "bottom" else hair(f, x, y)))
    box(img, 32, 0, 9, 12, 9, helmet)
    upper, lower = flame(13, .95, .7), flame(14, .72, .25)
    box(img, 32, 22, 6, 13, 6, lambda f, x, y: glow(1 if f == "top" else upper(f, x, y)))
    box(img, 56, 22, 5, 14, 5, lambda f, x, y: glow(.1 if f == "bottom" else lower(f, x, y)))
    slab = flame(27, 1.05, .62)

    def shield(face, x, y):
        if face == "top":
            return glow(1)
        if face == "bottom":
            return glow(.05)
        if face in ("right", "left"):
            return glow(slab(face, x, y) - .38)
        heat = slab(face, x, y) - (.35 if face == "back" else 0)
        rim = x in (0, 11) or y in (0, 26)
        return glow(heat - .24 if rim else heat - .2 if y > 22 and (x * 7 + y) % 4 == 0 else heat)
    box(img, 0, 22, 12, 27, 4, shield)
    save(img, "entity/wildfire.png")
    # The same without the helmet, to be drawn unshaded.
    img.paste((0, 0, 0, 0), (32, 0, 68, 21))
    save(img, "entity/wildfire_glow.png")

    heart = Image.new("RGBA", (16, 16))
    rows = """
................
................
...ggg....ggg...
..gkkkg..gkkkg..
.gkrrokggkrrrkg.
.gkroyorkroyrkg.
.gkoywyooywyokg.
.gkoywwyywwyokg.
.gkroywwwwyorkg.
..gkoywwwyyokg..
..gkroyywyorkg..
...gkroyyorkg...
....gkrooorg....
.....gkrrkg.....
......gkkg......
.......gg.......""".split()
    colours = {"g": (196, 138, 40), "k": (84, 34, 24), "r": (190, 58, 20), "o": (240, 132, 30), "y": (255, 206, 84), "w": (255, 246, 196)}
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                heart.putpixel((x, y), (*(vary(rng, colours[letter], 6)), 255))
    save(heart, "item/ember_heart.png")


def barnacle():
    rng = random.Random(81)
    img = Image.new("RGBA", (96, 64))
    crust = [(112, 100, 90), (124, 112, 101), (101, 90, 82), (134, 122, 110)]
    dark = [(74, 64, 60), (84, 73, 68)]
    flesh = [(134, 66, 70), (148, 76, 78), (120, 56, 62)]
    pick = lambda colours, by=4: vary(rng, rng.choice(colours), by)

    def slab(length, outer):
        def shade(face, x, y):
            if face == "bottom":
                return pick(flesh) if 0 < x < 7 else pick(dark)
            along = y if face == "top" else x
            # Growth rings across it, and a pale worn edge.
            if along % 4 == 1 and rng.random() < .8:
                return pick(dark)
            if face == "top" and x in (0, 7) or face in ("right", "left") and y == 0:
                return blend(pick(crust), (190, 178, 158), .35)
            return blend(pick(crust), (190, 178, 158), .3) if outer and face in ("front", "back") else pick(crust)
        return shade
    box(img, 0, 19, 8, 4, 17, slab(17, False))
    box(img, 50, 19, 8, 4, 8, slab(8, True))
    size = [3, 1, 3, 2, 0]
    tooth = lambda x, y: ((240, 232, 208) if y == size[x % 5] - 1 else pick([(214, 202, 172), (224, 212, 184)])) if y < size[x % 5] else None
    box(img, 0, 40, 0, 3, 15, lambda f, x, y: tooth(x, y))
    box(img, 30, 40, 8, 3, 0, lambda f, x, y: tooth(x + 1, y))
    box(img, 30, 43, 0, 3, 8, lambda f, x, y: tooth(x + 2, y))

    def core(face, x, y):
        if face == "front":
            far = max(abs(x - 4.5), abs(y - 4.5))
            return (34, 14, 20) if far < 2 else (88, 34, 44) if far < 3 else pick(flesh)
        return pick(dark) if (x + y) % 5 == 0 else pick(crust)
    box(img, 0, 0, 10, 10, 9, core)
    box(img, 38, 0, 7, 7, 3, lambda f, x, y: pick(dark))
    for x in range(58, 82):
        for y in range(12):
            img.putpixel((x, y), (*vary(rng, blend((104, 82, 76), (150, 120, 108), rng.random()), 5), 255))
    save(img, "entity/barnacle.png")

    tongue = Image.new("RGBA", (64, 32))
    pink = [(196, 110, 112), (208, 122, 122), (184, 100, 104)]
    box(tongue, 0, 0, 2, 2, 16, lambda f, x, y: vary(rng, (152, 74, 82), 4) if (y if f in ("top", "bottom") else x) % 4 == 0 else pick(pink))
    box(tongue, 0, 19, 3, 3, 5, lambda f, x, y: (232, 176, 164) if f == "back" else pick(pink))
    save(tongue, "entity/barnacle_tongue.png")


def great_hunger():
    rng = random.Random(82)
    img = Image.new("RGBA", (128, 64))
    sand = [(214, 197, 166), (208, 191, 160), (220, 204, 174)]
    streak, grey, dark = (184, 166, 137), (150, 134, 112), (122, 107, 89)
    maw = [(98, 58, 52), (112, 68, 60), (86, 48, 46)]
    pick = lambda colours, by=3: vary(rng, rng.choice(colours), by)
    # Where the band around its mouth steps up or down: from which row, over which columns, darker or not.
    steps = [(0, 4, -3, grey), (4, 8, -1, dark), (8, 14, 0, grey), (14, 18, -1, dark), (18, 22, -3, grey)]

    def skin(face, x, y):
        """Streaks along the box, as in weathered wood or stone."""
        along, across = (y, x) if face in ("top", "bottom") else (x, y)
        return vary(rng, streak, 3) if (across * 5 + along // 6 * 7) % 13 == 0 and along % 6 != 5 else pick(sand)

    def band(x, row):
        """row: from the line of the mouth, negative above it."""
        for start, end, first, colour in steps:
            if start <= x < end and first <= row < first + 3:
                return vary(rng, colour, 4)
        return None

    def lid(face, x, y):
        if face == "bottom":
            return pick(maw)
        if face in ("right", "left"):
            fore = x if face == "left" else 21 - x
            if y in (1, 2) and 4 <= fore <= 9:
                return (44, 36, 32) if fore in (4, 5) else (250, 247, 238)
            if y in (0, 3) and 3 <= fore <= 10 or y in (1, 2) and fore in (3, 10):
                return vary(rng, streak, 3)
        return face != "top" and band(x, y - 7) or skin(face, x, y)

    def jaw(face, x, y):
        if face == "top":
            far = max(abs(x - 10.5), abs(y - 10.5))
            return vary(rng, dark, 4) if far > 10 else (38, 20, 22) if far < 6 else pick(maw)
        if face != "bottom" and y == 0:
            return (88, 74, 62)
        return face != "bottom" and band(x, y) or skin(face, x, y)

    box(img, 0, 0, 22, 7, 22, lid)
    box(img, 0, 29, 22, 7, 22, jaw)
    box(img, 88, 0, 5, 5, 5, lambda f, x, y: vary(rng, grey, 4) if y >= 3 and f != "top" else pick(sand))
    save(img, "entity/great_hunger.png")

    # Greys for its lid only: the game colours them like the ground it lies in.
    ground = Image.new("RGBA", (128, 64))
    box(ground, 0, 0, 22, 7, 22, lambda f, x, y: None if f == "bottom" else (rng.choice((224, 232, 240, 240, 248, 255)),) * 3)
    save(ground, "entity/great_hunger_ground.png")


def termite():
    rng = random.Random(83)
    img = Image.new("RGBA", (32, 16))
    brown = [(112, 66, 30), (122, 74, 36), (102, 58, 26)]
    pale = [(196, 146, 98), (182, 130, 84)]
    dark = [(70, 38, 16), (80, 45, 20)]
    pick = lambda colours, by=4: vary(rng, rng.choice(colours), by)

    def rear(face, x, y):
        if face in ("front", "back"):
            return pick(pale) if 1 <= x <= 2 and 1 <= y <= 2 else pick(brown)
        ring = y if face in ("top", "bottom") else x
        return pick(dark) if ring % 2 and ring != 2 else pick(pale) if face == "top" and 1 <= x <= 2 else pick(brown)

    box(img, 0, 0, 4, 4, 5, rear)
    box(img, 18, 0, 3, 3, 3, lambda f, x, y: (26, 14, 10) if f == "front" and y == 1 and x != 1 else pick(brown))
    box(img, 18, 6, 1, 1, 1, lambda f, x, y: pick(dark))
    box(img, 0, 9, 1, 1, 3, lambda f, x, y: pick(dark))
    box(img, 8, 9, 5, 1, 1, lambda f, x, y: (196, 178, 150) if f in ("right", "left") else pick([(150, 134, 116), (136, 121, 104)]))
    box(img, 20, 9, 2, 1, 1, lambda f, x, y: pick(dark))
    save(img, "entity/termite.png")

    mound = Image.new("RGBA", (16, 16))
    log = Image.new("RGBA", (16, 16))
    gnawed = Image.new("RGBA", (16, 16))
    end = Image.new("RGBA", (16, 16))
    soil = [(94, 62, 40), (104, 70, 46), (84, 54, 35), (74, 47, 31)]
    wood = [(138, 128, 118), (126, 116, 107), (148, 139, 129)]
    inside = [(190, 172, 144), (178, 160, 132), (200, 184, 156)]
    holes = [(3, 3, 1.6), (11, 2, 1), (7, 9, 2), (13, 11, 1.4), (2, 12, .9), (8, 14, .8)]
    for x in range(16):
        for y in range(16):
            # Pits of any size, darkest under their upper edge, between lumps that catch the light.
            pit = min(math.hypot((x - a + 8) % 16 - 8, (y - b + 8) % 16 - 8) - r for a, b, r in holes)
            lump = math.sin(x * .78 + 1.3 * math.sin(y * .39)) + math.sin(y * .78 + 1.1 * math.sin(x * .39 + 2))
            colour = blend(pick(soil, 6), (134, 96, 64) if lump > 0 else (52, 32, 22), min(.45, abs(lump) * .28))
            if pit < 0:
                colour = vary(rng, (34, 20, 15), 4)
            elif pit < .9:
                colour = blend(colour, (134, 96, 64) if (y + 1) % 16 > 8 else (48, 30, 21), .4)
            mound.putpixel((x, y), (*colour, 255))
            crack = (x * 5 + (y // 5) * 3) % 7 == 0
            log.putpixel((x, y), (*(vary(rng, (88, 80, 74), 4) if crack else pick(wood)), 255))
            tunnel = (x + round(1.6 * math.sin(y * .9))) % 5 == 0
            gnawed.putpixel((x, y), (*(vary(rng, (112, 90, 66), 4) if tunnel else pick(inside)), 255))
            far = int(((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5)
            end.putpixel((x, y), (*(pick(wood) if max(abs(x - 7.5), abs(y - 7.5)) > 7 else (74, 60, 50) if far < 2 else vary(rng, (160, 142, 116), 4) if far % 2 else pick(inside)), 255))
    save(mound, "block/termite_mound.png")
    save(log, "block/dead_log.png")
    save(gnawed, "block/dead_log_gnawed.png")
    save(end, "block/dead_log_end.png")


def firefly():
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), (40, 34, 28, 255) if y < 4 else (238, 255, 132, 255))
    save(img, "entity/firefly.png")

    glass, rim = (188, 220, 226, 255), (232, 246, 248, 255)
    cork, bright, soft = (164, 120, 74, 255), (244, 255, 150, 255), (196, 222, 84, 255)
    bottle = Image.new("RGBA", (16, 16))
    for x in range(6):
        for y in range(7):
            if x in (0, 5) or y in (0, 6):
                bottle.putpixel((x, y), rim if x == 0 or y == 0 else glass)
        for y in range(6):
            bottle.putpixel((6 + x, y), rim if x in (0, 5) or y in (0, 5) else glass)
    bottle.putpixel((4, 1), rim)
    for x in range(4):
        for y in range(8, 10):
            bottle.putpixel((x, y), cork if (x + y) % 2 else (146, 104, 62, 255))
    for x, y, colour in ((9, 9, bright), (12, 10, soft), (10, 12, bright), (12, 13, bright), (8, 12, soft), (11, 8, soft)):
        bottle.putpixel((x, y), colour)
    save(bottle, "block/firefly_bottle.png")

    item = Image.new("RGBA", (16, 16))
    rows = """
................
......kkkk......
......kccd......
......kddk......
.....grrrgg.....
....gr....sg....
...gr..y...sg...
...gr....l.sg...
...g..l.....g...
...g.....y..g...
...g..y.....g...
...g...l..y.g...
...gs......sg...
....gsssssgg....
.....gggggg.....
................""".split()
    letters = {"k": (110, 76, 46, 255), "c": (182, 136, 86, 255), "d": (146, 104, 62, 255), "g": (120, 156, 168, 255), "r": rim, "s": (166, 202, 212, 255), "y": bright, "l": soft}
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                item.putpixel((x, y), letters[letter])
    save(item, "item/firefly_bottle.png")


if __name__ == "__main__":
    golem()
    cloak()
    glare()
    moobloom()
    golden_milk()
    rascal()
    meerkat()
    burrow()
    iceologer()
    conjured_ice()
    wildfire()
    barnacle()
    great_hunger()
    termite()
    firefly()
    eggs.draw()

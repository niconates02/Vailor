"""Draws the textures of the five golems: python make_textures.py.

The amethyst and the swamp golem wear the shape of a golem of the game, so their boxes lie where the game's model
classes look for them; the other three are our own. Everything on them is drawn here, in the colours of the block each golem is made of.
"""
import random

from PIL import Image

from canvas import box, save

SIDES = ("right", "front", "left", "back")
# name: (u, v, width, height, depth)
IRON = {"head": (0, 0, 8, 10, 8), "nose": (24, 0, 2, 4, 2), "chest": (0, 40, 18, 12, 11), "waist": (0, 70, 9, 5, 6),
        "right_arm": (60, 21, 4, 30, 6), "left_arm": (60, 58, 4, 30, 6), "right_leg": (37, 0, 6, 16, 5), "left_leg": (60, 0, 6, 16, 5)}
COPPER = {"head": (0, 0, 8, 5, 10), "nose": (56, 0, 2, 3, 2), "body": (0, 15, 8, 6, 6), "right_arm": (36, 16, 3, 10, 4),
          "left_arm": (50, 16, 3, 10, 4), "right_leg": (0, 27, 4, 5, 4), "left_leg": (16, 27, 4, 5, 4)}
# Each from dark to light.
HAY = [(138, 115, 32), (148, 128, 30), (171, 146, 37), (191, 171, 49), (203, 182, 48)]
HAY_END = [(139, 113, 16), (148, 125, 16), (172, 141, 10), (189, 165, 18)]
BAND = [(146, 65, 35), (164, 81, 43)]
STICK = [(73, 54, 21), (104, 78, 36), (122, 94, 48)]
SACK = [(84, 56, 40), (112, 76, 54), (134, 94, 66), (154, 112, 80)]
CORD = (222, 206, 168)
CLAY = [(118, 124, 138), (137, 143, 156), (150, 156, 169), (159, 165, 177), (168, 173, 187), (178, 184, 202)]
STONE = [(88, 88, 88), (108, 108, 108), (124, 124, 124), (136, 136, 136), (158, 158, 158)]
MOSS = [(66, 85, 40), (80, 102, 44), (98, 118, 52), (110, 134, 52)]
VINE = [(82, 124, 42), (108, 156, 48)]
AMETHYST = [(76, 50, 126), (98, 68, 156), (120, 90, 180), (139, 105, 202), (164, 122, 236), (200, 148, 240), (250, 206, 232)]
MUD = [(44, 41, 44), (55, 51, 55), (64, 60, 62), (73, 68, 66), (82, 77, 73)]
PACKED = [(82, 66, 56), (97, 76, 62), (110, 85, 67), (122, 94, 73)]
ROOT = [(60, 47, 32), (78, 62, 38), (94, 76, 46)]
LEAD = [(88, 62, 42), (122, 90, 60), (146, 112, 78)]
OBSIDIAN = [(20, 15, 31), (32, 25, 48), (45, 36, 67), (61, 49, 89), (82, 67, 117), (112, 95, 152)]


def dice(*key):
    """The same number however often it is asked."""
    return random.Random(repr(key)).random()


def patches(key, x, y, wide, tall):
    """Soft patches about so wide and tall, 0 to 1."""
    x, y = x / wide, y / tall
    i, j = int(x), int(y)
    fx, fy = x - i, y - j
    top = dice(key, i, j) * (1 - fx) + dice(key, i + 1, j) * fx
    low = dice(key, i, j + 1) * (1 - fx) + dice(key, i + 1, j + 1) * fx
    return top * (1 - fy) + low * fy


def pick(tone, colours):
    return colours[max(0, min(len(colours) - 1, int(tone)))]


def streaks(key, face, x, y, spread, middle, colours):
    """Short level strokes of a few tones, the way the game paints its iron golem."""
    start = int(dice(key, face, y) * 5)
    stroke = (x + start) // (3 + int(dice(key, face, y, "long") * 3))
    return pick(middle + (dice(key, face, y, stroke) - .5) * 2 * spread, colours)


def edged(shade, edge, floor, below=None):
    """A darker rim on every side, darkest at the foot: it makes one lump of a box."""
    def shaded(face, x, y, wide, tall):
        if face == "bottom":
            return below or floor
        if face in SIDES and y == tall - 1:
            return floor
        if face in SIDES and (x in (0, wide - 1) and wide > 4 or y == tall - 2 and tall > 6):
            return edge
        return shade(face, x, y, wide, tall)
    return shaded


def marks(shade, where, drawing, inks):
    """Puts a drawing on one face. Each letter is a colour, a dot leaves what is there."""
    rows = drawing.split()

    def drawn(face, x, y, wide, tall):
        if face == where and y < len(rows) and x < len(rows[y]) and rows[y][x] != ".":
            return inks[rows[y][x]]
        return shade(face, x, y, wide, tall)
    return drawn


def creepers(shade, key, share, longest, bright=VINE):
    """Vines that hang from the top edge, one pixel wide, a leaf to the side here and there."""
    def grown(face, x, y, wide, tall):
        if face not in SIDES:
            return shade(face, x, y, wide, tall)
        for stem in (x, x - 1, x + 1):
            if not 0 <= stem < wide or dice(key, face, stem) >= share:
                continue
            reach = int(tall * longest * (.35 + .65 * dice(key, face, stem, "reach")))
            # The stem steps aside every few pixels.
            aside = stem + (1 if dice(key, face, stem, y // 3) > .6 else 0)
            if y < reach and (x == aside or x == aside + 1 and dice(key, face, stem, y, "leaf") > .78):
                return bright[dice(key, face, x, y) > .5]
        return shade(face, x, y, wide, tall)
    return grown


def flat(drawing, inks):
    """A leaf of paper: front and back of a box without depth."""
    rows = drawing.split()
    return lambda face, x, y, wide, tall: inks.get(rows[y][x]) if face in ("front", "back") else None


# ---- Hay, clay, mossy: small and heavy, kin to the copper golem. Their boxes are those of our own models.

def planes(key, colours, middle, wild=1.2, wide_=4, tall_=2.4):
    """A calm face: a light upper edge, a dark foot, big soft patches in between."""
    def shade(face, x, y, wide, tall):
        if face == "bottom":
            return colours[0]
        tone = middle + (patches((key, face), x, y, wide_, tall_) - .5) * 2 * wild
        if face == "top":
            tone += .6
        elif y == 0:
            tone += 1
        elif y == tall - 1 and tall > 2:
            tone -= 1.3
        return pick(tone, colours)
    return shade


def bale(key, bands=(), upright=True):
    def shade(face, x, y, wide, tall):
        if face in ("top", "bottom"):
            ring = min(x, y, wide - 1 - x, tall - 1 - y)
            return pick((2.4 if ring % 2 else .8) + dice(key, face, x, y) * .9, HAY_END)
        along, across = (x, y) if upright else (y, x)
        size = tall if upright else wide
        if across in bands:
            return BAND[dice(key, face, along // 3, across) > .4]
        tone = (1.6, 2.6, 2.2, 3.4, 2.4, 1.4, 3, 2.3, 3.6)[(along + len(key)) % 9] + (dice(key, face, along, across // 4) - .5) * .9
        if across == 0:
            tone += .7
        if across == size - 1:
            tone -= 1.4
        return pick(tone + .3, HAY)
    return shade


def cobble(key, grown=0., drip=0.):
    def cell(face, x, y):
        row = (y + 1) // 4
        return row, (x + row % 2 * 3 + int(dice(key, face, row) * 2)) // 6

    def shade(face, x, y, wide, tall):
        if face == "top" and drip or face in SIDES and (y < drip * (.4 + .9 * patches((key, face), x, 0, 3, 1)) or patches((key, face, "m"), x, y, 4, 3) < grown):
            return moss(key)(face, x, y, wide, tall)
        here = cell(face, x, y)
        if cell(face, x + 1, y) != here or cell(face, x, y + 1) != here:
            return STONE[0]
        tone = 1.8 + dice(key, face, here) * 1.3 + (cell(face, x, y - 1) != here) * .8
        return pick(tone, STONE)
    return shade


def moss(key):
    return lambda face, x, y, wide, tall: pick(1.1 + (patches((key, face, "t"), x, y, 3, 2) - .5) * 2.4 + (face == "top" or y == 0) * .9 + dice(key, face, x, y) * .6, MOSS)


def cap(key, lengths):
    """Moss that hangs over an edge in lobes."""
    def shade(face, x, y, wide, tall):
        if face in SIDES:
            long = lengths[(x + len(face)) % len(lengths)]
            if y >= long:
                return None
            if y == long - 1:
                return MOSS[0]
        elif face == "bottom":
            return None
        return moss(key)(face, x, y, wide, tall)
    return shade


def nose(light, dark):
    return lambda face, x, y, wide, tall: dark if face in ("bottom",) or y == tall - 1 or face in ("left", "right") else light


def hay():
    def stick(face, x, y, wide, tall):
        return pick(dice("stick", face, x, y // 3) * 2.4 + (x == 0) * .6, STICK)

    def sack(key, tie):
        """Darker and redder than any hay, so that it is seen from afar."""
        def shade(face, x, y, wide, tall):
            if y == tie and face in SIDES:
                return CORD
            tone = 1.6 + (patches((key, face), x, y, 3, 2) - .5) * 1.6 + (face == "top" or y == 0) * .8
            return pick(tone - (face == "bottom" or face in SIDES and y == tall - 1) * 1.4, SACK)
        return shade
    face = """
............
............
............
............
.oooo..oooo.
.ooEo..oEoo.
............
"""
    tuft = flat("h.y.h.yh. .yhyhyhy. .hyyhyyh. hyhyyhyhy", {"h": HAY[2], "y": HAY[4]})
    return {"leg": (18, 22, 3, 2, 4), "bale": (0, 0, 12, 12, 10), "nose": (106, 0, 3, 5, 2), "tuft": (32, 22, 9, 4, 0), "arm": (74, 0, 2, 9, 2), "load1": (0, 22, 6, 4, 3), "load2": (82, 0, 8, 6, 4), "load3": (44, 0, 10, 8, 5)}, (128, 64), {
        "leg": stick, "bale": marks(bale("one", (2, 8)), "front", face, {"o": (62, 42, 12), "E": (222, 150, 48)}), "nose": nose(HAY[4], HAY[1]), "tuft": tuft, "arm": stick,
        "load1": sack("one", 1), "load2": sack("two", 1), "load3": sack("three", 2)}, None


def clay():
    def lump(key, middle):
        return planes(key, CLAY, middle, .8)

    def rope(face, x, y, wide, tall):
        return LEAD[2 if (x + y) % 3 == 0 else 1] if face in SIDES else LEAD[0]
    face = """
...........
.oooo.oooo.
.ooEo.oEoo.
...........
...........
...........
"""
    return {"leg": (40, 17, 4, 2, 5), "belly": (0, 0, 14, 7, 10), "chest": (0, 17, 12, 3, 8), "head": (48, 0, 11, 6, 9), "nose": (58, 17, 3, 5, 2), "arm": (88, 0, 3, 10, 5), "lead": (68, 17, 4, 1, 6)}, (128, 64), {
        "leg": lump("leg", 2.4), "belly": lump("belly", 2.8), "chest": lump("chest", 3.1),
        "head": marks(lump("headd", 3.3), "front", face, {"o": (58, 63, 80), "E": (92, 122, 176)}), "nose": nose(CLAY[4], CLAY[1]), "arm": lump("arm", 2.9), "lead": rope}, None


def mossy():
    face = """
...........
...........
.oooo.oooo.
.ooEo.oEoo.
...........
...........
...........
"""
    flower = flat("..p.. .php. ..p.. ..s.. .ls..", {"p": (238, 238, 232), "h": (232, 190, 52), "s": VINE[0], "l": VINE[1]})
    return {"leg": (50, 16, 4, 3, 4), "body": (40, 0, 12, 5, 8), "head": (0, 0, 11, 7, 9), "nose": (66, 16, 3, 5, 2), "cap": (80, 0, 12, 3, 10), "back": (28, 16, 10, 8, 1), "flower": (76, 16, 5, 5, 0), "right_arm": (0, 16, 3, 8, 4), "left_arm": (14, 16, 3, 8, 4)}, (128, 64), {
        "leg": cobble("leg"), "body": cobble("bodyy", .1, 2), "head": marks(cobble("headd", .05), "front", face, {"o": (44, 46, 42), "E": (134, 156, 74)}), "nose": nose(STONE[3], STONE[1]),
        "cap": cap("cap", (2, 2, 3, 2, 3)), "back": cap("back", (8, 6, 7, 5, 8, 7)), "flower": flower, "right_arm": cobble("arm", .1, 3), "left_arm": cobble("arm", .1)}, None


# ---- Swamp: the iron golem

def swamp():
    def mud(key, packed=.3):
        def shade(face, x, y, wide, tall):
            dry = patches((key, face, "dry"), x, y, 5, 3)
            if dry < packed:
                return pick((dry > packed - .06) * -1 + 1 + dice(key, face, x // 2, y) * 2, PACKED)
            return streaks(key, face, x, y, 1.5, 2.6, MUD)
        return edged(shade, MUD[2], MUD[0], MUD[0])

    def rooted(shade, key, share):
        """Roots run down through the mud, wandering a little."""
        def grown(face, x, y, wide, tall):
            if face in SIDES:
                for stem in range(wide):
                    if dice(key, face, stem, "root") < share and x == stem + int(patches((key, face, stem), 0, y, 1, 5) * 3) - 1:
                        return pick(dice(key, face, x, y // 2) * 3, ROOT)
            return shade(face, x, y, wide, tall)
        return grown

    def part(key, packed=.3, roots=.12, vines=.12, longest=.6):
        return creepers(rooted(mud(key, packed), key, roots), key + "v", vines, longest, [(62, 88, 36), (84, 114, 44)])
    face = """
........
........
........
........
.bbbbbb.
.DemmeD.
.dDmmDd.
.m.mm.m.
........
........
"""
    eyes = (158, 168, 66)
    inks = {"b": (30, 26, 28), "D": (26, 22, 24), "e": eyes, "m": PACKED[2], "d": MUD[1]}
    nose = lambda face, x, y, wide, tall: PACKED[1] if face == "front" and y < tall - 1 else PACKED[0]

    vine = flat("v.lv.v vlv..v .v.v.l .l.v.v .v..lv .v..v. ..l... ..v...", {"v": (62, 88, 36), "l": (84, 114, 44)})
    root = lambda face, x, y, wide, tall: pick(dice("branch", face, x, y // 2) * 3, ROOT)
    return {**IRON, "mud": (84, 0, 5, 30, 7), "branch": (84, 40, 2, 9, 2), "twig": (92, 40, 3, 4, 0), "vine": (84, 52, 6, 8, 0)}, (128, 128), {
        "head": marks(part("head", .2, .05, .12, .4), "front", face, inks), "nose": nose, "chest": part("chest", .34, .1, .16, .9), "waist": part("waist", .3, .3),
        "right_arm": mud("right"), "left_arm": part("left", .3, .3, .16, .7), "right_leg": part("rleg", .3, .25, 0), "left_leg": part("lleg", .3, .25, 0),
        "mud": part("mud", .36, .1, .2, .6), "branch": root, "twig": flat("..r .r. rr. r..", {"r": ROOT[1]}), "vine": vine}, eyes


# ---- Amethyst: the copper golem

def amethyst():
    def crystal(key, middle=2.6):
        def shade(face, x, y, wide, tall):
            # Slanting patches; few and small are the bright ones.
            tone = middle + (patches((key, face), x + y * .7, y, 2, 1.7) - .5) * 4.4
            if dice(key, face, x, y) > .955 and face != "bottom":
                return AMETHYST[5]
            return pick(min(tone, 4.4), AMETHYST)

        def shaded(face, x, y, wide, tall):
            if face == "bottom":
                return AMETHYST[0]
            if face in SIDES and y == tall - 1:
                return AMETHYST[1]
            if face == "top" and (x in (0, wide - 1) or y in (0, tall - 1)) or face in SIDES and y == 0:
                return AMETHYST[4] if dice(key, face, x, y, "rim") > .3 else AMETHYST[3]
            return shade(face, x, y, wide, tall)
        return shaded
    face = """
........
.oolloo.
.oEllEo.
..o..o..
........
"""
    eyes = (232, 186, 238)
    inks = {"o": AMETHYST[0], "E": eyes, "l": AMETHYST[4]}
    tones = {"a": AMETHYST[1], "b": AMETHYST[2], "c": AMETHYST[3], "d": (179, 142, 243), "e": (207, 160, 243), "f": (254, 203, 230)}
    cluster = flat("...ff... ..efd... ..eddc.f fe.edc.e edbedcde .dbedbdc ..bdcbb.", tones)
    bud = flat("..f.. .edf. .edcd .bdb.", tones)
    return {**COPPER, "cluster": (0, 40, 8, 7, 0), "bud": (16, 40, 5, 4, 0)}, (64, 64), {
        "head": marks(crystal("head", 2.8), "front", face, inks), "nose": crystal("nose", 3.4), "body": crystal("body", 2.3),
        "right_arm": crystal("right"), "left_arm": crystal("left"), "right_leg": crystal("rleg", 2.1), "left_leg": crystal("lleg", 2.1),
        "cluster": cluster, "bud": bud}, {"cluster", "bud", eyes}


# ---- Obsidian: its own, as tall as a player

def obsidian():
    def glass(key, middle=2.7):
        """It breaks in broad flat planes: a face has two or three, each one tone, with a bright line where they meet."""
        def plane(face, x, y, wide, tall):
            cut = (dice(key, face) * .5 + .3) * (wide + tall * .7)
            return (x + y * .7 > cut) + (x + y * .7 > cut + max(4, wide * .55))

        def shade(face, x, y, wide, tall):
            if face == "bottom":
                return OBSIDIAN[0]
            here = plane(face, x, y, wide, tall)
            tone = middle + (.5, -.8, .4)[here] * (1 if dice(key, face, "way") > .4 else -1)
            if face == "top":
                tone = middle + 1 + (here == 1) * .8
            elif y == 0:
                tone = middle + 2
            elif y == tall - 1:
                tone = .5
            elif min(wide, tall) > 4 and plane(face, x - 1, y, wide, tall) != here and dice(key, face, y // 3) > .35:
                tone += 1.2
            return pick(tone, OBSIDIAN)
        return shade
    look = "........... ........... bbbbb.bbbbb ooooo.ooooo oooEo.oEooo ...t....... ...t....... ........... ..........."
    crack = ".............. ..........s... .........st... .........t.... .......stt.... ......tt.ts... ..sstts...s... ....s.t....... ......ts...... .......s...... .............. .............."
    eyes, tear, seam = (208, 178, 250), (150, 84, 222), (104, 50, 168)
    inks = {"o": (9, 6, 15), "E": eyes, "b": OBSIDIAN[5], "t": tear, "s": seam}

    def nose(face, x, y, wide, tall):
        return OBSIDIAN[2] if face in ("left", "right", "bottom") or y == tall - 1 else OBSIDIAN[5] if y == 0 else OBSIDIAN[4]
    return {"body": (0, 0, 14, 13, 9), "head": (46, 0, 11, 10, 10), "arm": (88, 0, 4, 17, 6), "nose": (108, 0, 3, 6, 2), "leg": (46, 20, 4, 7, 5), "hump": (64, 20, 8, 3, 3)}, (128, 32), {
        "body": marks(glass("body"), "front", crack, inks), "head": marks(glass("head", 3), "front", look, inks), "arm": glass("arm", 2.3), "nose": nose,
        "leg": glass("leg", 1.9), "hump": glass("hump", 3)}, {eyes, tear, seam}, 165


def draw(golem, spots, size, shades, glowing, strength=255):
    """glowing: what shines, by the name of its box or by its colour. strength: how much of it stays in the dark, up to 255."""
    glowing = {glowing} if isinstance(glowing, tuple) else glowing or set()
    img, glow = Image.new("RGBA", size), Image.new("RGBA", size)
    taken = set()
    if set(shades) != set(spots):
        raise SystemExit(f"{golem}: boxes and paint differ: {set(shades) ^ set(spots)}")
    for name, spot in spots.items():
        u, v, w, h, d = spot
        area = {(x, y) for y in range(v, v + d + h) for x in range(u, u + 2 * (w + d)) if y >= v + d or u + d <= x < u + d + 2 * w}
        if area & taken:
            raise SystemExit(f"{golem}: {name} lies on another box")
        taken |= area
        box(img, *spot, shades[name])
        for x, y in area:
            colour = img.getpixel((x, y))
            if colour[3] and (name in glowing or colour[:3] in glowing):
                glow.putpixel((x, y), (*colour[:3], strength))
    save(img, f"entity/{golem}.png")
    if glowing:
        save(glow, f"entity/{golem}_glow.png")


if __name__ == "__main__":
    for each in (hay, clay, mossy, amethyst, obsidian, swamp):
        draw(f"{each.__name__}_golem", *each())

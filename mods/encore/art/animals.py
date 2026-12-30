"""Draws the real animals of the votes, their eggs and their items: python animals.py

Every pixel comes from the rules below. The pictures Mojang showed were only looked at."""
from random import Random

from PIL import Image

from canvas import box, save, vary


def sheet(width, height):
    return Image.new("RGBA", (width, height))


def flat(rng, colour, by=4):
    return lambda face, x, y: vary(rng, colour, by)


def letters(rows, colours):
    """A 16 pixel picture in which each letter is a colour."""
    img = sheet(16, 16)
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter in colours:
                img.putpixel((x, y), (*colours[letter], 255))
    return img


def eggs(name, shell, marks, crack):
    """The shell of eggs in a nest in three stages: whole, cracked, and about to hatch."""
    rng = Random(name)
    for stage, cracks in enumerate(marks):
        img = sheet(16, 16)
        for y in range(16):
            for x in range(16):
                light = rng.uniform(0.97, 1.02) * (1.03 - (y % 8) * 0.024)
                img.putpixel((x, y), (*(min(255, round(part * light)) for part in shell), 255))
        for at in cracks:
            img.putpixel(at, (*crack, 255))
        save(img, f"block/{name}_{stage}.png")


# ---- Penguin ----

NAVY, SLATE, NIGHT = (52, 54, 78), (72, 76, 112), (32, 32, 42)
CREAM, SHADE, FOG = (224, 224, 208), (188, 194, 186), (136, 154, 154)
RED, DARK_RED = (214, 50, 42), (146, 28, 30)
GOLD, OLD_GOLD = (236, 184, 52), (180, 118, 20)
PINK, DARK_PINK = (222, 112, 160), (170, 78, 124)


def penguin():
    rng = Random(45)
    img = sheet(64, 64)

    def body(face, x, y):
        if face == "front" and 1 <= x <= 8 and y >= (1 if x in (1, 8) else 0):
            if y >= 9 + (x in (3, 4, 7)):
                return vary(rng, FOG, 5)
            return vary(rng, SHADE if x in (1, 8) or y == 8 or y == 0 else CREAM, 4)
        if face == "bottom":
            return vary(rng, FOG if y > 1 else NIGHT, 5)
        if face in ("left", "right"):
            front = x if face == "left" else 7 - x
            if y >= 8 and front <= 2 + (y - 8):
                return vary(rng, FOG, 5)
        if y == 0 and face != "top":
            return vary(rng, SLATE, 4)
        return vary(rng, NIGHT if y > 8 or face == "back" and x in (0, 9) else NAVY, 5)

    def head(face, x, y):
        if face == "front":
            # The narrow white eyes lie right under the brows, paler towards the beak.
            if y == 2 and x in (1, 2, 5, 6):
                return (240, 242, 238) if x in (2, 5) else (184, 190, 198)
            return vary(rng, NIGHT, 4)
        if face == "top":
            return vary(rng, SLATE if 1 <= x <= 6 and 1 <= y <= 5 else NAVY, 5)
        return vary(rng, NAVY if y < 2 else NIGHT, 5)

    def wing(face, x, y):
        if face in ("left", "right") and (x in (0, 5) or y == 8):
            return vary(rng, NIGHT, 4)
        return vary(rng, SLATE if y == 0 else NAVY, 5)

    box(img, 0, 0, 10, 11, 8, body)
    box(img, 0, 19, 8, 6, 7, head)
    box(img, 36, 0, 1, 9, 6, wing)
    box(img, 36, 16, 2, 2, 3, lambda face, x, y: vary(rng, DARK_RED if face == "bottom" or face != "top" and y == 1 and face != "front" else RED, 5))
    box(img, 46, 16, 2, 1, 1, flat(rng, DARK_RED))
    box(img, 36, 22, 4, 1, 1, lambda face, x, y: vary(rng, OLD_GOLD if face == "bottom" else GOLD, 5))
    box(img, 36, 25, 1, 2, 1, lambda face, x, y: vary(rng, OLD_GOLD if y == 1 or face == "back" else GOLD, 5))
    box(img, 40, 25, 1, 1, 3, lambda face, x, y: vary(rng, OLD_GOLD if face == "bottom" or face in ("left", "right") and x != 1 else GOLD, 5))
    box(img, 0, 33, 3, 1, 4, lambda face, x, y: vary(rng, DARK_PINK if face != "top" and x % 2 else PINK, 5))
    box(img, 14, 33, 3, 1, 2, flat(rng, NIGHT))
    save(img, "entity/penguin.png")


def penguin_chick():
    rng = Random(46)
    down, dark, pale = (138, 140, 148), (106, 108, 118), (198, 200, 200)
    img = sheet(64, 64)

    def body(face, x, y):
        if face == "front" and 2 <= x <= 7 and y >= 1:
            return vary(rng, pale, 5)
        return vary(rng, dark if y > 8 else down, 7)

    def head(face, x, y):
        if face == "front":
            if y == 2 and x in (1, 2, 5, 6):
                return (238, 240, 236) if x in (1, 6) else (22, 22, 28)
            if 1 <= x <= 6 and y >= 1:
                return vary(rng, pale, 5)
        return vary(rng, dark if y < 1 else down, 7)

    box(img, 0, 0, 10, 11, 8, body)
    box(img, 0, 19, 8, 6, 7, head)
    box(img, 36, 0, 1, 9, 6, flat(rng, dark, 7))
    box(img, 36, 16, 2, 2, 3, flat(rng, (70, 58, 62)))
    box(img, 46, 16, 2, 1, 1, flat(rng, (54, 44, 48)))
    box(img, 0, 33, 3, 1, 4, flat(rng, (178, 124, 146)))
    box(img, 14, 33, 3, 1, 2, flat(rng, dark))
    save(img, "entity/penguin_chick.png")


def penguin_nest():
    """A ring of pebbles with pale green eggs in it."""
    rng = Random(31)
    img = sheet(16, 16)
    stones = [(126, 128, 132), (108, 110, 116), (144, 144, 144), (96, 98, 102), (134, 126, 116)]
    for y in range(16):
        for x in range(16):
            stone = stones[(x // 3 * 7 + y // 2 * 5 + (y // 2 % 2) * x // 4) % 5]
            light = rng.uniform(0.93, 1.05) * (0.86 if x % 3 == 2 or y % 2 else 1)
            img.putpixel((x, y), (*(round(part * light) for part in stone), 255))
    save(img, "block/penguin_nest.png")
    eggs("penguin_eggs", (222, 232, 222),
         [[], [(2, 2), (3, 3), (10, 2)], [(1, 2), (2, 2), (3, 3), (2, 4), (9, 2), (10, 2), (11, 3)]], (96, 108, 104))
    save(letters(["", "", "", "", "",
                  ".....ww..ww.....", "....wwwswwws....", "....wwwswwws....", "....wwwswwws....", "..abwwsbwwsbca..",
                  ".abcabcabcabcab.", ".bcdbcdbcdbcdbd.", "..dcadcadcadcd..", "...dd.dd.dd.d...", "", ""],
                 {"w": (226, 236, 226), "s": (184, 196, 186), "a": (146, 146, 146), "b": (126, 128, 132), "c": (108, 110, 116), "d": (88, 90, 96)}),
         "item/penguin_nest.png")


def penguin_egg():
    save(letters("""
................
......kkkk......
....g.nnnn.g....
....gknnnnkg....
...kggnrrnggk...
...kwpnrrnpwk...
..kknnnrdnnnkk..
..knnnnddnnnnk..
..knnccccccnnk..
..kncccccccsnk..
..kncccccccsnk..
..kncccccccsnk..
...knsccccsnk...
....kfssssfk....
.....kkkkkk.....
................
""".strip("\n").split("\n"), {"k": (28, 28, 36), "n": (54, 56, 80), "g": GOLD, "r": RED, "d": DARK_RED, "w": (240, 242, 238), "p": (18, 18, 24),
                              "c": CREAM, "s": SHADE, "f": FOG}), "item/penguin_spawn_egg.png")


# ---- Ostrich ----

COAL, SOOT, PITCH, ASH = (40, 34, 36), (32, 27, 30), (23, 20, 24), (92, 86, 78)
PLUME, OLD_PLUME = (230, 218, 180), (196, 182, 142)
PEACH, WARM, BRICK = (238, 178, 140), (212, 136, 98), (182, 98, 66)
BEAK, DARK_BEAK = (206, 116, 80), (150, 74, 48)
HIDE, DARK_HIDE, STITCH = (128, 78, 42), (92, 54, 30), (176, 122, 72)


def ostrich():
    rng = Random(12)
    img = sheet(128, 64)

    skin, shade, deep, light = (228, 164, 132), (206, 138, 108), (178, 108, 82), (240, 184, 152)

    def feathers(face, x, y, tall):
        """Soft tufts, two wide and three tall, each row shifted by one. A few dashes catch the light along the back."""
        if face == "bottom":
            return PITCH
        row = y // 3
        tuft = ((x + row) // 2 * 5 + row * 3) % 7
        if face == "top":
            return ASH if tuft == 0 and y % 3 == 0 else SOOT if tuft < 4 else COAL
        return PITCH if y >= tall - 2 else SOOT if tuft < 2 or y == 0 else PITCH if tuft == 6 and y % 3 == 2 else COAL

    def wing(face, x, y):
        """Folded: the long white plumes show at the lower back edge."""
        if face in ("left", "right"):
            along = x if face == "left" else 13 - x
            plumes = {5: 9, 6: 7, 7: 5, 8: 4}.get(y, 99)
            if plumes <= along <= 12 + (y < 8):
                return OLD_PLUME if along == plumes or (along + y) % 4 == 0 or y == 8 else PLUME
            return SOOT if y == 0 or (along + y // 2) % 5 == 0 else ASH if y == 1 and along % 4 == 1 else COAL if y < 7 else PITCH
        return OLD_PLUME if face == "bottom" and y > 4 or face == "back" and y > 4 else SOOT

    def bare(face, x, y, wide, tall):
        """Skin, lit from above, a little darker toward the back."""
        if face in ("left", "right"):
            front = x if face == "left" else wide - 1 - x
            return light if front == 0 and y < tall - 2 else shade if front >= wide - 1 or y == tall - 1 and front % 2 else skin
        return {"front": light if y == 0 or (x == 1 and y < 4) else skin, "back": shade if (x + y // 2) % 3 else deep, "top": skin, "bottom": shade}[face]

    def head(face, x, y):
        if face in ("left", "right"):
            front = x if face == "left" else 5 - x
            if y in (1, 2) and front in (1, 2):
                return (24, 18, 20) if front == 1 else (246, 242, 234)
            return deep if y == 0 and front > 1 else shade if y == 4 or front == 5 else skin
        if face == "front":
            return light if y == 0 else skin
        if face == "top":
            return deep if (x + y) % 3 == 0 and y < 5 else shade
        return shade

    def beak(face, x, y):
        return DARK_BEAK if face == "bottom" or face != "top" and y == 1 or face == "top" and y == 2 and x in (1, 2) else BEAK

    def tail(face, x, y):
        if face == "bottom" or face != "top" and y >= 4 + (x % 2 if face in ("front", "back") else 0):
            return OLD_PLUME if (x + y) % 3 == 0 else PLUME
        return SOOT if (x + y // 2) % 3 == 0 else COAL

    def leg(face, x, y):
        return shade if face in ("back", "bottom") else light if face == "front" and x == 0 else skin

    box(img, 0, 0, 10, 13, 17, lambda face, x, y: feathers(face, x, y, 13))
    box(img, 54, 0, 8, 9, 4, lambda face, x, y: feathers(face, x + 1, y + 1, 10))
    box(img, 78, 0, 5, 9, 6, lambda face, x, y: bare(face, x, y, 6, 9))
    box(img, 100, 0, 4, 7, 4, lambda face, x, y: bare(face, x, y, 4, 8))
    box(img, 78, 15, 5, 5, 6, head)
    box(img, 100, 15, 4, 2, 4, beak)
    box(img, 0, 32, 1, 9, 14, wing)
    box(img, 54, 13, 6, 7, 3, tail)
    box(img, 30, 32, 2, 7, 2, leg)
    box(img, 38, 32, 2, 8, 2, leg)
    box(img, 30, 42, 4, 3, 4, lambda face, x, y: PITCH if y == 2 and x % 2 or face == "bottom" else COAL)
    box(img, 30, 50, 3, 1, 4, lambda face, x, y: deep if face != "top" else shade)

    def saddle(face, x, y):
        if face == "bottom":
            return None
        if face == "top":
            return vary(rng, STITCH if x in (1, 8) else HIDE, 5)
        if face in ("front", "back"):
            return vary(rng, DARK_HIDE, 5) if y < 2 else None
        if y < 4:
            return vary(rng, STITCH if y == 3 else HIDE, 5)
        return vary(rng, DARK_HIDE, 5) if 3 <= x <= 4 else None

    box(img, 52, 36, 10, 6, 8, saddle)
    for v in (51, 56):
        box(img, 52, v, 6, 2, 2, flat(rng, DARK_HIDE))
    save(img, "entity/ostrich.png")


def ostrich_egg():
    """Glossy cream, with pores."""
    first = [(4, 3), (5, 4), (5, 5), (6, 6), (10, 4), (11, 5)]
    more = first + [(7, 6), (8, 7), (11, 6), (12, 7), (2, 6), (3, 7), (9, 8)]
    twice = [[(x, y + down) for x, y in marks for down in (0, 8) if y + down < 16] for marks in ([], first, more)]
    eggs("ostrich_egg", (238, 226, 196), twice, (120, 104, 80))
    rng = Random(9)
    icon = sheet(16, 16)
    for y in range(1, 15):
        for x in range(2, 14):
            dx, dy = (x - 7.5) / 5.6, (y - 8) / (6.9 if y < 8 else 5.9)
            off = dx * dx + dy * dy
            if off <= 1:
                light = 0.66 if off > 0.8 else 1.08 - (x + y) * 0.013
                if off < 0.7 and rng.random() < 0.07:
                    light *= 0.88
                icon.putpixel((x, y), (*(min(255, round(part * light)) for part in (240, 228, 198)), 255))
    save(icon, "item/ostrich_egg.png")


def ostrich_spawn_egg():
    save(letters("""
................
......pppp......
.....ppppnb.....
....bpwkppnb....
....bpwwpprr....
...kbppppprrr...
...kbppnbkkkk...
..kkbppnbcccck..
..kacbppbcccsk..
..kccbbbcccssk..
..kcccccuucssk..
..ksccuuuuussk..
...ksuuuvvssk...
....ksvvvssk....
.....kkkkkk.....
................
""".strip("\n").split("\n"), {"k": PITCH, "c": COAL, "s": SOOT, "a": ASH, "u": PLUME, "v": OLD_PLUME, "p": PEACH, "n": WARM, "b": BRICK,
                              "w": (244, 242, 236), "r": BEAK}), "item/ostrich_spawn_egg.png")


# ---- Vulture ----

RUSSET, UMBER, BARK, PEAT = (106, 66, 47), (82, 49, 35), (63, 38, 29), (45, 28, 23)
DUSK, NIGHT = (56, 50, 50), (42, 38, 41)
RUFF, GREY_RUFF, SHADE_RUFF = (224, 208, 170), (132, 126, 110), (102, 97, 88)
BARE, RAW, FLUSH = (212, 88, 58), (172, 60, 42), (234, 122, 84)
HOOK, HOOK_TIP = (164, 74, 26), (88, 44, 24)
CLAW, DARK_CLAW = (138, 134, 126), (98, 94, 90)


def vulture():
    rng = Random(23)
    img = sheet(128, 64)

    def dark(face, x, y):
        return vary(rng, NIGHT if face == "bottom" or (x // 2 + y // 2) % 3 == 0 else DUSK, 4)

    # One shade to a feather, two pixels wide and three tall, each row shifted by one.
    shades = [[rng.choice((RUSSET, UMBER, UMBER, BARK)) for _ in range(12)] for _ in range(6)]

    def feather(along, down):
        row = down // 3
        return PEAT if down % 3 == 2 and (along + row) % 2 else shades[row][(along + row) // 2]

    def folded(face, x, y):
        """The front is at the left of its left side."""
        if face not in ("left", "right"):
            return vary(rng, UMBER if face == "top" and (x + y // 2) % 2 else BARK if face == "top" else PEAT, 4)
        along = x if face == "left" else 16 - x
        return vary(rng, PEAT if y == 7 or along == 16 else feather(along, y), 4)

    def ruff(face, x, y):
        """Grey, with tufts of cream."""
        if face == "bottom":
            return vary(rng, SHADE_RUFF, 4)
        tuft = (x // 2 * 2 + y // 3 * 3 + (1 if face in ("left", "front") else 0)) % 5
        return vary(rng, RUFF if tuft in (0, 3) else GREY_RUFF if (x + y) % 4 else SHADE_RUFF, 4)

    def head(face, x, y):
        if face in ("left", "right"):
            front = x if face == "left" else 4 - x
            if y == 1 and front in (1, 2):
                return (24, 18, 18) if front == 1 else (246, 242, 232)
            if y == 0:
                return vary(rng, RAW, 4)
        if face == "back":
            return vary(rng, RAW, 4)
        return vary(rng, FLUSH if face == "top" and rng.random() < 0.3 else RAW if face == "bottom" else BARE, 5)

    def spread(face, x, y):
        """The wing seen from above and below: long flight feathers along the back edge."""
        if face in ("top", "bottom"):
            back = y if face == "top" else 10 - y
            if back >= 6:
                return vary(rng, PEAT if x % 3 == 2 else (BARK if face == "top" else (98, 82, 72)), 4)
            return vary(rng, feather(x, back), 5)
        return vary(rng, PEAT, 4)

    def thigh(face, x, y):
        return vary(rng, PEAT if y == 4 and x % 2 else UMBER if y < 3 else BARK, 5)

    box(img, 0, 0, 7, 8, 11, dark)
    box(img, 36, 0, 5, 2, 5, lambda face, x, y: vary(rng, NIGHT if x % 2 else DUSK, 4))
    box(img, 0, 19, 8, 8, 4, ruff)
    box(img, 24, 19, 3, 3, 4, lambda face, x, y: vary(rng, RAW if face == "bottom" or (x + y) % 3 == 0 else BARE, 5))
    box(img, 38, 19, 4, 4, 5, head)
    box(img, 56, 19, 3, 3, 3, lambda face, x, y: vary(rng, HOOK_TIP if face == "bottom" else HOOK, 5))
    box(img, 56, 25, 2, 4, 2, lambda face, x, y: vary(rng, HOOK if face == "top" or y < 2 and face != "bottom" else HOOK_TIP, 4))
    box(img, 0, 31, 2, 8, 17, folded)
    box(img, 38, 32, 13, 1, 11, spread)
    box(img, 38, 46, 12, 1, 11, spread)
    box(img, 64, 0, 3, 5, 3, thigh)
    box(img, 76, 0, 1, 4, 1, flat(rng, CLAW))
    box(img, 80, 0, 3, 1, 4, lambda face, x, y: vary(rng, DARK_CLAW if face == "top" and x == 1 or face == "bottom" else CLAW, 4))
    save(img, "entity/vulture.png")


def vulture_spawn_egg():
    save(letters("""
................
......rrrr......
.....rbbbbr.....
....rbbffbbr....
....rbwkbhhh....
...grbbbbhhhh...
...gcrrbbbthh...
..gcgccrrcgtt...
..dcgcgccgcgtd..
..dugcgcgcgud...
..duugcgcgudud..
..dumuuuuuumdd..
...dumuumuudd...
....ddumuddd....
.....dddddd.....
................
""".strip("\n").split("\n"), {"d": PEAT, "u": UMBER, "m": RUSSET, "b": BARE, "r": RAW, "f": FLUSH, "h": HOOK, "t": HOOK_TIP, "c": RUFF, "g": GREY_RUFF,
                              "k": (24, 18, 18), "w": (246, 242, 232)}), "item/vulture_spawn_egg.png")


# ---- Crab ----

SEA, NAVY, INK, FOAM = (62, 84, 134), (42, 56, 98), (28, 36, 68), (92, 116, 160)
TANG, GLOW, RUST, RIND = (240, 134, 58), (255, 178, 108), (202, 88, 38), (142, 42, 26)
STALK = (44, 22, 24)
MEAT, TENDER = (250, 236, 220), (240, 160, 120)


def crab():
    rng = Random(51)
    img = sheet(64, 32)

    def shell(face, x, y):
        """A checkerboard of blues, two pixels to a square."""
        if face == "bottom":
            return vary(rng, (150, 160, 170), 5)
        if face == "front" and y >= 2 and 4 <= x <= 6:
            return (222, 230, 218) if x != 5 or y == 3 else INK
        if y == 3 and face != "top":
            return vary(rng, INK, 4)
        square = (x // 2 + y // 2) % 2
        return vary(rng, (FOAM if rng.random() < 0.18 else SEA) if square else (INK if rng.random() < 0.18 else NAVY), 4)

    def claw(wide, tall, gape=None):
        """Lit from above, with a dark red rind along the lower edge. gape: the side that shows the inside of the claw."""
        def paint(face, x, y):
            if face == gape:
                return vary(rng, RIND, 5)
            if face == "top":
                return vary(rng, GLOW if (x + y) % 5 < 2 else TANG, 5)
            if face == "bottom" or y == tall - 1:
                return vary(rng, RIND if face != "bottom" else RUST, 5)
            return vary(rng, GLOW if y == 0 or x == 1 and y < 3 else TANG if y < tall - 2 else RUST, 5)
        return paint

    box(img, 0, 0, 11, 4, 8, shell)
    box(img, 0, 0, 1, 4, 1, flat(rng, STALK, 3))
    box(img, 38, 0, 2, 2, 3, flat(rng, RUST))
    box(img, 0, 12, 6, 7, 5, claw(6, 7))
    box(img, 22, 12, 5, 4, 5, claw(5, 4, "bottom"))
    box(img, 42, 12, 4, 2, 5, claw(4, 2, "top"))
    box(img, 0, 24, 3, 3, 3, claw(3, 3))
    box(img, 12, 24, 3, 2, 3, claw(3, 2, "bottom"))
    box(img, 24, 24, 2, 1, 3, flat(rng, RUST))
    box(img, 34, 24, 6, 1, 1, lambda face, x, y: vary(rng, RIND if face == "bottom" else TANG if x < 4 else RUST, 5))
    save(img, "entity/crab.png")


def crab_items():
    claw = {"r": RIND, "o": TANG, "g": GLOW, "d": RUST, "m": MEAT, "p": TENDER, "k": STALK, "s": SEA, "n": NAVY, "i": INK, "f": FOAM}
    save(letters("""
................
.......rrrrr....
.....rrgggoor...
....rgggooooor..
...rggooooooodr.
...rgooooooooor.
..rgoooddrrrror.
..rgoodr....rrr.
..roodr..rr.....
..roodr.rgor....
..rooodrgoor....
...roooooodr....
....rooooddr....
....rrddddr.....
...rdorrrr......
...rrr..........
""".strip("\n").split("\n"), claw), "item/crab_claw.png")
    for name, meat, edge, streak in (("crab_meat", MEAT, (214, 190, 178), TENDER), ("cooked_crab_meat", (250, 214, 160), (196, 128, 74), (224, 108, 58))):
        save(letters("""
................
................
.........eeee...
.......eemmsse..
......emmmsmme..
.....emmsmmmse..
....emmsmmsmme..
....emsmmsmme...
...emmmmsmme....
...emsmmmsee....
..emmmssmee.....
..emsmmmee......
..emmmee........
...eeee.........
................
................
""".strip("\n").split("\n"), {"m": meat, "e": edge, "s": streak}), f"item/{name}.png")
    save(letters("""
................
................
....kk...kk.....
....kksnskk.....
...nsnsnsnsn....
..nsnfnsnsnsn...
..snsnsnrrrns...
.insnsnrggoorn..
.insnsrggooodr..
.irrnnrgooodrr..
.irorirooddr.r..
..rorirodr..rr..
..irriirrrrrr...
...iiiiiidd.....
.....iiii.......
................
""".strip("\n").split("\n"), claw), "item/crab_spawn_egg.png")


if __name__ == "__main__":
    penguin()
    penguin_chick()
    penguin_nest()
    penguin_egg()
    ostrich()
    ostrich_egg()
    ostrich_spawn_egg()
    vulture()
    vulture_spawn_egg()
    crab()
    crab_items()

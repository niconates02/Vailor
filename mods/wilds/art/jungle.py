"""Textures of the jungle animals. Run from mods/wilds: python art/jungle.py"""
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, coat, mix, spawn_egg, tones

SIDES = ("left", "right")
BLACK = (24, 22, 24)


def monkey(name, shades, face, cap, seed):
    skin = (206, 158, 128)
    steps = tones(*shades)
    fur = coat(steps, seed, 0.4, -0.7, tufts=0.5, belly=mix(steps[2], face, 0.6), back=steps[1])
    s = Sheet(seed, 64, even=True)

    def chest(face_, x, y, fw, fh):
        # A pale bib that narrows down the breast.
        if face_ == "front" and 0 < x < fw - 1 and (y < 3 or x == fw // 2):
            return mix(steps[3], face, 0.6)
        return fur(face_, x, y, fw, fh)

    def head(face_, x, y, fw, fh):
        if face_ in ("up", "back"):
            return cap if face_ == "up" or y < 3 else steps[1]
        if face_ == "front":
            out = min(x, fw - 1 - x)
            if y == 0 or y == 1 and out != 1:
                return cap
            if y == 2 and out == 1:
                return PUPIL
            return skin if y in (2, 3) and out == 2 else face
        if face_ == "down":
            return face
        near = ahead(face_, x, fw)
        return cap if y == 0 or y == 1 and near > 0 else face if near < 2 and y > 1 else steps[2]

    def muzzle(face_, x, y, fw, fh):
        if face_ == "front":
            return (96, 58, 48) if y == 0 and x == 1 else (150, 98, 82) if y == 1 else skin
        return mix(skin, face, 0.3)

    def ear(face_, x, y, fw, fh):
        return skin if face_ == "front" else steps[1]

    arm_fur = coat(steps, seed + 1, 0.3, -0.9, tufts=0.4)

    def hand(face_, x, y, fw, fh):
        return mix((92, 64, 52), skin, 0.25 * (x % 2))

    def tail(tip):
        def paint(face_, x, y, fw, fh):
            along = ahead(face_, x, fw) if face_ in SIDES else fh - 1 - y if face_ in ("up", "down") else 0
            return cap if tip and along > 1 else steps[1] if along % 3 == 2 or tip else steps[2]
        return paint

    s.box(0, 0, 5, 5, 5, chest)
    s.box(0, 44, 4, 4, 5, fur)
    s.box(30, 0, 6, 5, 5, head)
    s.box(30, 11, 3, 2, 2, muzzle)
    s.box(42, 11, 2, 2, 1, ear)
    s.box(0, 16, 2, 11, 2, arm_fur)
    s.box(8, 16, 2, 2, 3, hand)
    s.box(20, 16, 2, 5, 3, arm_fur)
    s.box(20, 24, 2, 3, 2, lambda *a: steps[1])
    s.box(30, 18, 2, 1, 4, hand)
    s.box(0, 34, 2, 2, 7, tail(False))
    s.box(18, 34, 2, 2, 6, tail(False))
    s.box(34, 34, 2, 2, 5, tail(True))
    s.save(name)
    s.save_asleep(name, PUPIL)


def bird(s, body, belly, tail_top, tail_tip, wing, legs, bib=None):
    """The parts both birds share. wing lists three colours from shoulder to tip."""
    def trunk(face, x, y, fw, fh):
        if bib and face == "front" and y < 4 and (y < 3 or 0 < x < fw - 1):
            return bib
        if face == "front" or face == "down":
            return mix(belly, body, 0.35 if (x + y) % 3 == 0 else 0)
        return mix(body, BLACK, 0.12 if (x + y) % 3 == 0 else 0)

    def tail(tip):
        def paint(face, x, y, fw, fh):
            at = (y + (7 if tip else 0)) / 14 if face not in ("up", "down") else 1
            return mix(mix(tail_top, tail_tip, at), BLACK, 0.15 if x % 2 else 0)
        return paint

    def feathers(outer):
        def paint(face, x, y, fw, fh):
            at = (y + (7 if outer else 0)) / 13 if face not in ("up", "down") else (1 if outer else 0)
            colour = wing[0] if at < 0.28 else wing[1] if at < 0.5 else wing[2]
            return mix(colour, BLACK, 0.22 if x % 2 and at >= 0.28 else 0)
        return paint

    def leg(face, x, y, fw, fh):
        return legs

    def foot(face, x, y, fw, fh):
        return legs if y >= 1 or x == 0 else mix(legs, BLACK, 0.4)

    s.box(0, 0, 5, 8, 5, trunk)
    s.box(16, 14, 1, 7, 4, feathers(False))
    s.box(28, 14, 1, 6, 3, feathers(True))
    s.box(0, 26, 1, 4, 1, leg)
    s.box(4, 26, 2, 0, 3, foot)
    return tail


def macaw(name, body, belly, tail_tip, wing, patch, beak_top, crown, seed):
    s = Sheet(seed, 64)
    tail = bird(s, body, belly, body, tail_tip, wing, (78, 72, 72))
    dark = (38, 36, 40)

    def head(face, x, y, fw, fh):
        if face in SIDES:
            near = ahead(face, x, fw)
            if near == 1 and y == 1:
                return (20, 18, 20)
            if near < 3 and 1 <= y <= 3:
                return mix(patch, body, 0.4 if y == 3 and near == 2 else 0)
        if face == "up" or face == "front" and y == 0:
            return crown
        return mix(body, BLACK, 0.1 * (x % 2))

    def upper(face, x, y, fw, fh):
        return mix(beak_top, (255, 255, 255), 0.2 if face == "up" else 0)

    s.box(0, 14, 3, 7, 1, tail(False))
    s.box(8, 14, 2, 8, 1, tail(True))
    s.box(20, 0, 4, 5, 5, head)
    s.box(38, 0, 2, 2, 3, upper)
    s.box(38, 5, 2, 2, 1, lambda f, x, y, w, h: mix(beak_top, dark, 0.35 + 0.4 * (y == 1)))
    s.box(46, 5, 2, 1, 2, lambda *a: dark)
    s.save(name)
    s.save_asleep(name, (20, 18, 20))


def toucan():
    s = Sheet(31, 64)
    body, bib = (30, 28, 34), (244, 236, 206)
    tail = bird(s, body, (38, 34, 40), body, (22, 20, 26), [(34, 32, 40), (28, 26, 32), (22, 20, 26)], (86, 118, 148), bib)
    orange, yellow, tip = (240, 134, 30), (250, 192, 58), (34, 26, 28)

    def head(face, x, y, fw, fh):
        if face in SIDES:
            near = ahead(face, x, fw)
            if near == 1 and y == 1:
                return (16, 14, 16)
            if near < 3 and y < 3 and not (near == 2 and y == 0):
                return (72, 150, 196)
            if y >= 3 and near < 4:
                return bib
        if face == "front" and y >= 3 or face == "down":
            return bib
        return body

    def bill(face, x, y, fw, fh):
        along = ahead(face, x, fw) / fw if face in SIDES else 1 - y / fh if face in ("up", "down") else 0
        if face == "up":
            return yellow
        return mix(orange, yellow, max(0, 0.8 - along) * (0.9 if y == 0 else 0.35))

    def lower(face, x, y, fw, fh):
        return mix(orange, (206, 84, 26), 0.6)

    s.box(0, 14, 3, 6, 1, tail(False))
    s.box(20, 0, 4, 5, 5, head)
    s.box(38, 0, 2, 3, 7, bill)
    s.box(38, 10, 2, 1, 6, lower)
    s.box(56, 0, 2, 3, 1, lambda *a: tip)
    s.save("toucan")
    s.save_asleep("toucan", (16, 14, 16))


def tiger(name, shades, white, stripe, eye, nose, seed):
    s = Sheet(seed, even=True)
    steps = tones(*shades)
    orange = steps[2]

    def bands(start, span, top=0):
        """Stripes hang from the back, bent and of uneven length, with short ones between them."""
        fur = coat(steps, seed, 0.7, -0.3, top, span, 0.4, belly=white)

        def paint(face, x, y, fw, fh):
            if face == "down":
                return white
            down = (top + y) / span if face != "up" else 0
            along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face == "up" else x + 1
            along += start
            bend = 1 if face != "up" and (top + y) % 7 > 3 else 0
            n = (along + bend) // 4
            reach = 0.5 + 0.45 * chance(n, seed)
            if (along + bend) % 4 == 0 and down < reach:
                split = face == "up" and x == fw // 2 and n % 3 == 1
                return fur(face, x, y, fw, fh) if split else stripe
            if (along + bend) % 4 == 2 and face in SIDES and 0.25 < down < 0.25 + 0.3 * chance(n, seed, 3):
                return stripe
            if down > 0.82:
                return white
            return fur(face, x, y, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        out = min(x, fw - 1 - x)
        a = ahead(face, x, fw)
        if face == "front":
            if y == 2 and out in (1, 2):
                return PUPIL if out == 1 else eye
            if y == 1 and out in (1, 2) or y == 3 and out in (1, 2):
                return white
            if y == 0 and out in (1, 3) or y == 1 and out == 4 or y == 4 and out == 0:
                return stripe
            return white if y > 3 else orange
        if face == "down":
            return white
        if face == "up":
            return stripe if y % 3 == 1 and 0 < out and out != 4 else steps[3]
        if face in SIDES:
            return white if y > 4 else stripe if a % 3 == 2 and y < 5 else orange
        return orange

    def muzzle(face, x, y, fw, fh):
        if face == "front":
            return nose if y == 0 and 0 < x < fw - 1 else stripe if y == 1 and x == 2 else white
        if face == "up":
            return nose if y == fh - 1 and 0 < x < fw - 1 else orange if 0 < x < fw - 1 else steps[3]
        return mix(white, stripe, 0.45) if face in SIDES and y == 1 and x % 2 else white

    def ear(face, x, y, fw, fh):
        if y == 0 and (face == "up" and x in (0, fw - 1) or face not in ("up", "down") and (fw == 1 or x in (0, fw - 1))):
            return None
        if face == "back":
            return white if x == 1 and y == 1 else stripe
        return mix(white, nose, 0.4) if face == "front" and x == 1 and y else orange

    def ruff(face, x, y, fw, fh):
        edge = min(x, fw - 1 - x) if face in ("front", "back") else 0
        if face in ("front", "back") and y == fh - 1 and edge < 2:
            return None
        return stripe if y % 3 == 1 and edge < 2 and face != "down" else orange if y == 0 or face == "back" else white

    def leg(top, inner):
        fur = coat(steps, seed + 2, 0.2, 0.2, tufts=0.4)

        def paint(face, x, y, fw, fh):
            if face in ("up", "down"):
                return orange
            at = top + y
            if face != "front" and at % 3 == 2 and at < 9 and not (x == 0 and at % 2):
                return stripe
            return mix(white, orange, 0.35) if face == inner or at > 8 else fur(face, x, y, fw, fh)
        return paint

    def paw(face, x, y, fw, fh):
        return mix(white, stripe, 0.45) if face == "front" and y == 1 and x % 2 else (92, 70, 64) if face == "down" else white

    def ring(start):
        def paint(face, x, y, fw, fh):
            along = start + (ahead(face, x, fw) if face in SIDES else fh - 1 - y if face in ("up", "down") else 0 if face == "front" else fh)
            return stripe if along % 4 == 3 or along > 16 else mix(orange, white, 0.6 if face == "down" else 0.04 * start)
        return paint

    s.box(0, 0, 10, 10, 11, bands(0, 10))
    s.box(0, 21, 9, 8, 12, bands(11, 9))
    s.box(92, 0, 8, 3, 8, bands(1, 12))
    s.box(44, 0, 2, 2, 10, ring(0))
    s.box(68, 0, 2, 2, 9, ring(10))
    s.box(44, 22, 9, 7, 7, head)
    s.box(76, 22, 5, 3, 4, muzzle)
    s.box(95, 22, 3, 3, 1, ear)
    s.box(76, 30, 4, 1, 4, lambda f, x, y, w, h: (170, 84, 84) if f == "up" and 0 < x < w - 1 else white)
    s.box(76, 36, 11, 6, 2, ruff)
    s.box(0, 44, 4, 11, 4, leg(0, "front"))
    s.box(16, 44, 5, 2, 6, paw)
    s.box(38, 44, 4, 9, 6, leg(0, "none"))
    s.box(58, 44, 3, 4, 3, leg(8, "front"))
    s.save(name)


def gorilla(name, silver, seed):
    s = Sheet(seed, 128, even=True)
    steps = tones((33, 32, 39), (54, 53, 62), (78, 77, 88))
    grey = tones((104, 106, 114), (146, 149, 156), (176, 180, 186))
    skin, shine = (66, 60, 64), (102, 94, 98)
    hair = coat(steps, seed, 0.6, -0.8, tufts=0.8)
    saddle = coat(grey, seed, 0.4, -0.8, tufts=0.7)

    def chest(face, x, y, fw, fh):
        if face == "front" and 3 <= y <= 9 and 2 <= x <= fw - 3:
            # Two bare plates of muscle.
            return steps[1] if x in (fw // 2, fw // 2 - 1) and y > 3 else shine if y == 4 else mix(skin, shine, 0.3)
        if silver and (face == "up" and y < 4 - (x % 3 == 0) or face == "back" and y < 3):
            return saddle(face, x, y, fw, fh)
        return hair(face, x, y, fw, fh)

    def hips(face, x, y, fw, fh):
        edge = 4 + int(chance(x, seed) * 3)
        if silver and (face == "up" or face in (*SIDES, "back") and y < edge):
            return saddle(face, x, y, fw, fh)
        return hair(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        if face == "front":
            out = min(x, fw - 1 - x)
            if y == 5 and out in (1, 2):
                return PUPIL if out == 2 else (214, 140, 66)
            if y >= 3 and out >= 1:
                return skin
        if face in SIDES and ahead(face, x, fw) == 0 and y > 4:
            return skin
        return hair(face, x, y, fw, fh)

    def muzzle(face, x, y, fw, fh):
        if face == "front":
            if y == 1 and x in (1, 3):
                return (20, 18, 20)
            if y == 3:
                return steps[0] if 0 < x < fw - 1 else skin
            return shine if y < 2 else mix(skin, shine, 0.4)
        return mix(skin, shine, 0.5) if face == "up" else skin

    def crown(face, x, y, fw, fh):
        return mix(hair(face, x, y, fw, fh), (112, 72, 52), 0.45 if silver else 0.15)

    limb = coat(steps, seed + 1, 0.4, -0.5, tufts=0.7)
    s.box(0, 0, 14, 12, 11, chest)
    s.box(0, 23, 12, 10, 9, hips)
    s.box(50, 0, 8, 9, 7, head)
    s.box(50, 16, 10, 4, 9, hair)
    s.box(80, 0, 6, 3, 7, crown)
    s.box(80, 10, 8, 2, 1, lambda f, x, y, w, h: mix(skin, shine, 0.5) if y == 0 else mix(skin, steps[0], 0.6))
    s.box(106, 0, 5, 4, 2, muzzle)
    s.box(106, 6, 1, 2, 2, lambda *a: skin)
    s.box(0, 44, 5, 11, 5, limb)
    s.box(22, 44, 6, 8, 6, limb)
    s.box(48, 44, 5, 3, 5, lambda f, x, y, w, h: mix(skin, steps[0], 0.6) if f == "front" and x % 2 else skin)
    s.box(0, 62, 5, 9, 6, limb)
    s.box(24, 62, 5, 2, 2, lambda f, x, y, w, h: mix(skin, steps[0], 0.6) if f == "front" and x % 2 else skin)
    s.save(name)


def anaconda():
    s = Sheet(47)
    olive, side, belly = (104, 108, 54), (138, 130, 66), (206, 184, 104)
    blotch, eye = (34, 34, 24), (214, 150, 40)
    width, height = [4, 5, 6, 7, 7, 6, 5, 4, 2], [3, 4, 5, 5, 5, 5, 4, 3, 2]
    at = [(0, 14), (28, 14), (58, 14), (0, 30), (34, 30), (68, 30), (0, 46), (30, 46), (58, 46)]

    def scales(x, y, colour):
        return mix(colour, blotch, 0.14 if (x + y) % 2 else 0)

    def trunk(part):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return mix(belly, blotch, 0.6 if (x + y * 2 + part) % 7 == 0 else 0)
            if face == "up":
                # Pairs of dark ovals down the back.
                row, half = (y + part) % 5, fw / 2
                left = x < half
                centre = half * 0.45 if left else half * 1.45
                near = abs(x + 0.5 - centre) <= max(0.9, half * 0.38)
                if near and (row in (1, 2) or row == 3 and not left or row == 0 and left):
                    return blotch
                return scales(x, y, olive)
            if face in SIDES:
                along = ahead(face, x, fw) + part * 2
                if y >= fh - 1:
                    return belly
                if along % 5 in (1, 2) and y in (fh // 2, fh // 2 - (fh > 3)):
                    return blotch if along % 5 == 1 else (212, 172, 74)
                return scales(x, y, mix(olive, side, y / fh))
            return scales(x, y, olive)
        return paint

    def head(face, x, y, fw, fh):
        if face == "up":
            # A dark arrow along the skull.
            return blotch if abs(x - 2.5) < 1 + (fh - y) * 0.12 and y < fh - 2 else olive
        if face in SIDES:
            return blotch if ahead(face, x, fw) > 2 and y == 0 else (212, 160, 66) if y == 0 else side
        return (150, 82, 80) if face == "down" else side

    s.box(0, 0, 6, 2, 8, head)
    s.box(28, 0, 4, 2, 2, lambda f, x, y, w, h: mix(olive, blotch, 0.5) if f == "front" and y == 0 and x in (1, 2) else (150, 82, 80) if f == "down" else olive)
    s.box(40, 0, 1, 1, 2, lambda f, x, y, w, h: blotch if f == "up" else PUPIL if f == "front" or f in SIDES and ahead(f, x, w) == 0 else eye)
    s.box(48, 0, 5, 1, 8, lambda f, x, y, w, h: (190, 116, 108) if f == "up" else belly)
    for i in range(9):
        s.box(*at[i], width[i], height[i], 9, trunk(i))
    s.save("anaconda")


# Each wing is 6 wide (0 at the body) and 9 long (0 at the front). The first five rows are the forewing.
WING = ["..####",
        ".#####",
        "######",
        "######",
        "#####.",
        "####..",
        "#####.",
        "#####.",
        ".###.."]
TAILED = WING[:7] + ["####..", "..##.."]


def butterfly(name, shape, colour, under=None, seed=1):
    s = Sheet(seed, 32, 0.04)

    def wings(paint):
        def draw(face, x, y, fw, fh):
            if face not in ("up", "down"):
                return None
            row = fh - 1 - y
            return paint(x, row) if shape[row][x] == "#" else None
        return draw

    def edge(x, row):
        return x == 5 or row in (0, 8) or shape[row][x + 1] != "#" or shape[min(8, row + 1)][x] != "#"

    top = wings(lambda x, row: colour(x, row, edge(x, row)))
    below = wings(lambda x, row: (under or colour)(x, row, edge(x, row)))
    s.box(0, 0, 1, 1, 5, lambda *a: (44, 36, 32))
    s.box(12, 0, 3, 2, 2, lambda f, x, y, w, h: (30, 26, 24) if f in SIDES and False or f == "front" and x in (0, 2) else None)
    s.box(0, 8, 6, 0, 9, lambda face, *a: (top if face == "up" else below)(face, *a))
    s.save("butterfly_" + name)


def butterflies():
    dark, white = (34, 28, 28), (244, 242, 236)

    def monarch(x, row, edge):
        if edge:
            return white if (x + row) % 3 == 0 else dark
        return dark if row == 4 or x == 2 and row < 4 or x == 3 and row > 5 else (236, 122, 28)

    def morpho(x, row, edge):
        return (24, 28, 52) if edge else mix((44, 128, 232), (110, 206, 250), (x + (row % 5)) / 9)

    def morpho_under(x, row, edge):
        return (232, 196, 90) if (x, row) in ((3, 2), (2, 6), (3, 7)) else (104, 78, 58)

    def swallowtail(x, row, edge):
        if row == 8:
            return dark
        if (x, row) == (1, 7):
            return (206, 60, 44)
        if row == 7:
            return (74, 112, 190)
        return dark if edge or x == 1 and row < 5 or row == 4 else (246, 222, 104)

    def cabbage(x, row, edge):
        return (70, 66, 66) if row < 2 and x > 3 or (x, row) in ((3, 3), (2, 6)) else white

    def peacock(x, row, edge):
        spot = {(4, 1): (246, 220, 110), (4, 2): (66, 96, 190), (3, 1): dark, (3, 2): (246, 220, 110),
                (3, 6): (66, 96, 190), (3, 7): dark, (2, 6): dark, (4, 6): (228, 214, 180)}
        return spot.get((x, row), (92, 62, 50) if edge else (182, 58, 40))

    def brimstone(x, row, edge):
        return (232, 120, 44) if (x, row) in ((3, 2), (3, 6)) else mix((232, 230, 92), (190, 206, 82), 0.5 if edge else 0)

    def admiral(x, row, edge):
        if row < 2 and x > 3:
            return white if (x + row) % 2 else dark
        return (226, 72, 36) if x + row == 6 and row < 5 or row == 7 else (46, 36, 36)

    def birdwing(x, row, edge):
        return (26, 30, 26) if edge or row == 3 or x == 1 and row < 5 else (66, 196, 92) if row < 5 else (240, 206, 60) if x > 1 else (66, 196, 92)

    butterfly("monarch", WING, monarch, seed=1)
    butterfly("morpho", WING, morpho, morpho_under, seed=2)
    butterfly("swallowtail", TAILED, swallowtail, seed=3)
    butterfly("cabbage_white", WING, cabbage, seed=4)
    butterfly("peacock", WING, peacock, lambda x, row, edge: (56, 46, 44) if (x + row) % 3 else (74, 60, 54), seed=5)
    butterfly("brimstone", WING, brimstone, seed=6)
    butterfly("red_admiral", WING, admiral, seed=7)
    butterfly("birdwing", TAILED[:7] + WING[7:], birdwing, seed=8)


def dots(points, colour):
    def draw(img):
        for x, y in points:
            img.putpixel((x, y), tuple(colour) + (255,))
    return draw


if __name__ == "__main__":
    monkey("monkey_brown", ((80, 56, 40), (126, 90, 60), (156, 118, 82)), (226, 200, 160), (54, 38, 30), 11)
    monkey("monkey_golden", ((150, 100, 46), (200, 146, 72), (224, 178, 106)), (240, 222, 184), (120, 72, 34), 12)
    monkey("monkey_dark", ((42, 37, 40), (68, 61, 62), (92, 84, 84)), (214, 204, 192), (28, 24, 26), 13)

    red, blue, yellow, green = (206, 38, 34), (36, 92, 190), (248, 194, 48), (58, 150, 58)
    white, horn = (240, 234, 222), (232, 218, 186)
    macaw("macaw_scarlet", red, (216, 52, 40), (150, 24, 40), [red, yellow, blue], white, horn, red, 21)
    macaw("macaw_blue", (34, 118, 204), yellow, (28, 70, 170), [(34, 118, 204), (30, 104, 192), (32, 62, 156)], white, (52, 50, 54), (84, 170, 88), 22)
    macaw("macaw_green", green, (92, 176, 70), (170, 52, 44), [green, (52, 136, 74), blue], (236, 214, 202), (66, 62, 62), (204, 58, 48), 23)
    macaw("macaw_hyacinth", (44, 58, 178), (54, 72, 196), (30, 38, 130), [(44, 58, 178), (38, 48, 158), (28, 34, 120)], (246, 208, 60), (42, 40, 44), (52, 68, 190), 24)
    toucan()
    tiger("tiger", ((168, 88, 36), (212, 124, 52), (230, 154, 80)), (244, 236, 218), (32, 26, 26), (224, 196, 66), (206, 120, 110), 41)
    tiger("tiger_white", ((196, 192, 186), (226, 222, 214), (242, 240, 234)), (250, 250, 248), (62, 52, 50), (110, 184, 226), (222, 160, 156), 42)
    gorilla("gorilla", False, 43)
    gorilla("gorilla_silverback", True, 44)
    anaconda()
    butterflies()

    spawn_egg("monkey", (122, 86, 56), (226, 200, 160), dots(((6, 6), (9, 6)), (30, 22, 18)))
    spawn_egg("macaw", red, blue, dots([(x, y) for x in range(5, 11) for y in (8, 9)], yellow))
    spawn_egg("toucan", (36, 34, 40), (240, 134, 30), dots([(x, 6) for x in range(6, 10)] + [(7, 7), (8, 7)], (244, 236, 206)))
    spawn_egg("tiger", (226, 128, 42), (32, 26, 26), dots(((6, 13), (7, 13), (8, 13), (9, 13)), (244, 236, 218)))
    spawn_egg("gorilla", (52, 50, 58), (156, 158, 164))
    spawn_egg("anaconda", (104, 108, 54), (34, 34, 24), dots(((5, 10), (8, 11), (11, 9)), (212, 172, 74)))
    spawn_egg("butterfly", (44, 128, 232), (24, 28, 52), dots(((5, 6), (10, 6), (6, 11), (10, 11)), white))

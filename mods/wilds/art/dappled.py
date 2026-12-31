"""Textures of the animals of the dappled forest and its water. Run from mods/wilds: python art/dappled.py"""
import forest
import item_icons
import river
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, coat, mix, tones

SIDES = ("left", "right")
FLAT = ("up", "down")
WHITE, BLACK = (244, 242, 236), (30, 27, 30)


def plain(colour):
    return lambda face, x, y, fw, fh: colour


def lynx(name, shades, pale, spot, iris, seed):
    """Lit from above: light along the spine, full colour on shoulder and haunch, shade behind them, a pale belly."""
    steps = tones(*shades)
    shade = mix(steps[0], steps[1], 0.35)
    # Spots of one or two pixels in loose rows, measured from the front of the body and from its back.
    spots = {(1, 2), (2, 2), (4, 1), (6, 3), (7, 3), (9, 1), (10, 1), (12, 2), (13, 3), (3, 4), (5, 0), (9, 4), (11, 3), (8, 0), (0, 4)}

    def body(face, x, y, fw, fh):
        if face == "down":
            return mix(pale, steps[2], 0.15 if x in (0, fw - 1) else 0)
        if face == "up":
            back = fh - 1 - y
            middle = abs(x - fw // 2)
            if middle == 0:
                return steps[1] if back % 4 else spot
            if middle == 2 and back % 4 == 1 or middle == 1 and back % 5 == 3:
                return spot
            return steps[4] if middle == 1 or chance(x, back // 2, seed) > 0.75 else steps[3]
        if face == "back":
            return mix(pale, steps[2], 0.2) if y > 3 and 1 < x < 5 else steps[2] if y < 3 else steps[1]
        if face == "front":
            return pale if y > 3 and 0 < x < fw - 1 else mix(pale, steps[2], 0.5) if y > 1 else steps[2]
        a = ahead(face, x, fw)
        if (a, y) in spots:
            return spot
        if y == fh - 1:
            return mix(pale, steps[1], 0.25)
        if y == fh - 2:
            return mix(pale, steps[2], 0.5 + 0.2 * (a % 3 == 0))
        # Shoulder in front and haunch behind stand out; the hollow between them lies in shade.
        muscle = min(((a - 2.5) / 3) ** 2 + ((y - 2.5) / 3) ** 2, ((a - 11) / 3.2) ** 2 + ((y - 2.5) / 3.2) ** 2)
        if (a - 1, y) in spots or (a, y - 1) in spots:
            return steps[1]
        if y == 0:
            return steps[3]
        return steps[3] if muscle < 0.3 else steps[2] if muscle < 1 else mix(steps[1], steps[2], 0.4)

    def head(face, x, y, fw, fh):
        out = min(x, fw - 1 - x)
        if face == "front":
            return (
                (steps[2], pale, steps[1], steps[4]),
                (steps[1], iris, PUPIL, steps[3]),
                (pale, steps[1], steps[3], steps[4]),
                (WHITE, pale, pale, pale),
                (pale, WHITE, WHITE, WHITE))[y][out]
        if face == "down":
            return WHITE
        if face == "up":
            back = fh - 1 - y
            return spot if out == 2 and back in (0, 1, 3) else steps[4] if out == 3 else steps[3] if out else steps[2]
        if face == "back":
            return steps[2] if y < 2 else steps[1]
        a = ahead(face, x, fw)
        # A dark line runs from the eye to the cheek.
        if y == 1 and a == 0:
            return steps[1]
        if y == 2 and a in (1, 2) or y == 3 and a == 3:
            return spot
        return WHITE if y == 4 and a < 3 else pale if y > 2 else steps[3] if y == 0 else steps[2]

    def snout(face, x, y, fw, fh):
        if face == "front":
            return ((176, 102, 92) if y == 0 else mix(WHITE, (120, 80, 72), 0.55)) if x == 1 else WHITE
        if face == "up":
            return (150, 84, 76) if y == fh - 1 and x == 1 else steps[3] if x == 1 else mix(pale, steps[3], 0.4)
        return pale if face == "down" or y == 0 else mix(pale, steps[1], 0.35)

    def ear(face, x, y, fw, fh):
        if face == "front" and y:
            return mix(pale, (196, 132, 116), 0.55 if x == 0 else 0.25) if y == 1 else mix(pale, steps[2], 0.3)
        if face == "back":
            return BLACK if y == 0 else mix(BLACK, steps[1], 0.5) if y == 1 else steps[2]
        return steps[1] if face in SIDES and y else steps[2]

    def ruff(face, x, y, fw, fh):
        out = min(x, fw - 1 - x)
        if face in ("front", "back"):
            if y == fh - 1:
                return BLACK if out == 1 else None
            if out == 0:
                return (pale, WHITE, mix(pale, steps[1], 0.4), BLACK)[y]
            return mix(WHITE, pale, 0.5) if face == "front" else steps[2] if y else steps[3]
        if y == fh - 1:
            return None
        return (steps[3], pale, WHITE, mix(pale, steps[1], 0.35))[y]

    def tail(face, x, y, fw, fh):
        far = fh - 1 - y if face == "up" else y if face == "down" else ahead(face, x, fw)
        if face == "back" or face != "front" and far > 1:
            return BLACK
        return pale if face == "down" else steps[3] if face == "up" else steps[2] if y == 0 else steps[1]

    def leg(haunch):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return mix(pale, steps[0], 0.4)
            if face == "up":
                return steps[2]
            foot = fh - 1 - y
            if foot < 2:
                return mix(pale, steps[1], 0.35 if foot == 0 else 0.12 if x in (0, fw - 1) else 0)
            if face == "front":
                return steps[3] if 0 < x < fw - 1 else steps[2]
            if face == "back":
                return shade if foot > 3 else steps[1]
            a = ahead(face, x, fw)
            if (a, y) in ((1, 2), (haunch, 4), (0, 6), (1, 7 + haunch)):
                return spot
            if a == fw - 1:
                return shade if y > 1 else steps[1]
            return steps[3] if a == 0 and y > 1 or y < haunch + 1 and a == 1 else steps[2]
        return paint

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 7, 7, 14, body)
    s.box(0, 21, 7, 5, 5, head)
    s.box(24, 21, 3, 2, 2, snout)
    s.box(24, 26, 9, 5, 2, ruff)
    s.box(34, 21, 2, 3, 1, ear)
    s.box(40, 21, 1, 1, 1, plain(BLACK))
    s.box(46, 21, 2, 2, 4, tail)
    s.box(0, 36, 3, 9, 3, leg(1))
    s.box(12, 36, 3, 11, 4, leg(2))
    s.save(name)


def turkey(name, shades, sheen, band, skin, wattle, seed):
    """Rows of dark feathers with a shine on them that runs from copper on the back to green on the breast."""
    steps = tones(*shades)
    male = name == "turkey"
    green = mix(steps[2], (66, 96, 62), 0.6 if male else 0.2)
    glow = mix(sheen, (232, 164, 84), 0.35)

    def plumage(face, x, y, fw, fh):
        a = ahead(face, x, fw) if face in SIDES else x
        if face == "down":
            return steps[0]
        if face == "up":
            back = fh - 1 - y
            row = back % 3
            middle = abs(x - 2.5) < 1
            return steps[0] if row == 0 and x % 2 == back // 3 % 2 else glow if row == 1 and middle else sheen if row == 1 else steps[3]
        low = y / (fh - 1)
        # Each feather: a lit edge with shade under it, every other row half a feather along.
        place = (a + (y // 2 % 2)) % 2
        if y % 2 == 0:
            edge = mix(glow, green, min(1, low * 1.5)) if male else mix(sheen, steps[4], low)
            return edge if place else steps[3 if low < 0.5 else 2]
        return steps[1] if place else mix(steps[0], steps[1], 0.4)

    def folded(face, x, y, fw, fh):
        if face == "up":
            return steps[3] if x % 2 else sheen
        if face not in SIDES:
            return steps[1]
        a = ahead(face, x, fw)
        if y == 0:
            return glow if a in (1, 2, 4) else sheen
        if y == 1:
            return steps[3] if a % 2 else steps[2]
        if y == 2:
            return steps[0]
        # The long feathers are barred, dimmer towards the breast.
        return mix(band, steps[1], 0.55 - 0.07 * a) if a % 2 else steps[0] if y == 3 else steps[1]

    def bare(face, x, y, fw, fh):
        fold = 0.2 if y % 2 else 0
        if face in ("front", "down") and y > 2:
            return mix(wattle, (90, 14, 20), 0.18 * ((x + y) % 2) + fold)
        if y > 3:
            return mix(skin, wattle, 0.55)
        return mix(skin, (58, 70, 104), fold + (0.25 if face == "back" else 0))

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 1 and a in (0, 1):
                return PUPIL if a == 0 else EYE_LIGHT
            return mix(skin, WHITE, 0.3) if y == 0 else mix(skin, (58, 70, 104), 0.35 if y == 2 else 0.15)
        if face == "up":
            return mix(skin, WHITE, 0.45 if x == 1 else 0.25)
        return mix(skin, (58, 70, 104), 0.12 * y) if face == "front" else mix(skin, (58, 70, 104), 0.35)

    def fan(face, x, y, fw, fh):
        # Half a disc: from the edge inward pale tips, a dark band, and feathers barred with bronze.
        if face in SIDES:
            return None
        if face in FLAT:
            return (band if face == "up" else steps[1]) if 3 < x < 11 else None
        far = (((x - 7) / 7.9) ** 2 + ((fh - y) / 10.4) ** 2) ** 0.5
        if far > 1:
            return None
        if far > 0.9:
            return band
        if far > 0.8:
            return mix(band, sheen, 0.55)
        if far > 0.66:
            return steps[0]
        angle = int((x - 7) * 6 / max(1, fh - y) + 40) % 2
        bar = int(far * 15) % 2
        return mix(glow, steps[2], 0.25 + 0.5 * (0.66 - far)) if bar and angle else sheen if bar else steps[2] if angle else steps[1]

    def tail(face, x, y, fw, fh):
        if face in FLAT:
            tip = y if face == "down" else fh - 1 - y
            return band if tip == fh - 1 else steps[0] if tip == fh - 2 else (sheen if tip % 2 else steps[2]) if x % 3 else steps[1]
        return band if face == "back" else steps[1]

    def wing(face, x, y, fw, fh):
        if face not in FLAT:
            return steps[1]
        back = fh - 1 - y
        if back > 2:
            return mix(band, steps[1], 0.25) if x % 2 else steps[0]
        return glow if back == 0 and face == "up" else steps[1] if back == 2 else steps[3]

    horn, scale = (196, 126, 104), mix((196, 126, 104), steps[0], 0.35)
    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 6, 7, 8, plumage)
    s.box(28, 0, 2, 6, 2, bare)
    s.box(36, 0, 3, 3, 3, head)
    s.box(48, 0, 1, 1, 2, lambda f, x, y, w, h: (238, 212, 146) if f == "up" else (206, 168, 98))
    s.box(54, 0, 1, 3, 1, (lambda f, x, y, w, h: mix(wattle, (90, 14, 20), 0.25 * (y % 2) + (0.15 if f in SIDES else 0))) if male else lambda *a: None)
    s.box(58, 0, 1, 2, 1, plain(mix(wattle, (90, 14, 20), 0.2)) if male else lambda *a: None)
    s.box(36, 8, 1, 3, 1, plain(BLACK) if male else lambda *a: None)
    s.box(42, 8, 1, 5, 1, lambda f, x, y, w, h: scale if y % 2 or f == "back" else horn)
    s.box(46, 8, 3, 1, 3, lambda f, x, y, w, h: scale if x == 1 and f in ("up", "front") or f == "back" else horn)
    s.box(0, 15, 1, 5, 7, folded)
    s.box(16, 15, 4, 1, 6, tail)
    s.box(0, 30, 15, 10, 1, fan)
    s.box(0, 42, 8, 1, 5, wing)
    s.save(name)


def goose(name, shades, breast, neck_colour, cheek, bill, feet, seed):
    steps = tones(*shades)
    young = name == "gosling"
    edge = mix(steps[4], WHITE, 0.35)

    def body(face, x, y, fw, fh):
        if face == "front":
            # Barred across, paler in the middle.
            side = min(x, fw - 1 - x)
            return mix(breast, steps[1], (0 if young else 0.22 if y % 3 == 2 else 0) + (0.2 if side == 0 else 0.08 if side == 1 else 0) + (0.12 if y == 0 else 0))
        if face == "down":
            return mix(breast, WHITE, 0.45)
        if face == "back":
            return steps[2] if young else WHITE if y > 1 else steps[1]
        if face == "up":
            back = fh - 1 - y
            if young:
                return steps[3] if 1 < x < fw - 2 else steps[2]
            row = back % 3
            return edge if row == 2 and (x + back // 3) % 2 else steps[1] if row == 0 else steps[3]
        a = ahead(face, x, fw)
        if young:
            return mix(breast, steps[1], 0.1 + 0.06 * y)
        if y > fh - 3 and a > fw - 5:
            return WHITE
        flank = mix(breast, steps[2], min(1, a / 5))
        return mix(flank, steps[0], 0.3) if (a + y) % 4 == 3 else mix(flank, WHITE, 0.25) if (a + y) % 4 == 2 else flank

    def folded(face, x, y, fw, fh):
        if face not in SIDES:
            return steps[2] if face == "up" else steps[1]
        a = ahead(face, x, fw)
        if young:
            return steps[1] if y in (0, fh - 1) else steps[2]
        if a > 8:
            return steps[0] if y % 2 else mix(steps[0], steps[1], 0.6)
        # Rows of feathers four long, each with a pale rim behind and shade under it.
        along = (a + y // 2 * 2) % 4
        if y % 2:
            return mix(steps[0], steps[1], 0.5) if along == 3 else steps[1]
        return edge if along == 3 else steps[3] if y < 2 else steps[2]

    def base(face, x, y, fw, fh):
        return mix(neck_colour, breast, (0, 0, 0.35, 0.75, 1)[y]) if face not in FLAT else neck_colour

    def neck(face, x, y, fw, fh):
        light = mix(neck_colour, WHITE, 0.13)
        if young or cheek is None:
            # Furrows of a grey goose.
            return mix(neck_colour, steps[0], 0.22) if (x + y // 2) % 2 and face != "front" and not young else neck_colour
        return light if face == "front" or x == 0 and y % 3 else neck_colour

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw) if face in SIDES else 9
        if face in SIDES and y == 1 and a in (1, 2):
            return PUPIL if a == 1 else EYE_LIGHT if cheek is None or young else mix(cheek, neck_colour, 0.1)
        if cheek and (face in SIDES and (y == 2 and 0 < a < 4 or y == 1 and a == 3) or face == "down" and y < 3):
            return cheek if a != 3 else mix(cheek, steps[2], 0.25)
        return mix(neck_colour, WHITE, 0.14) if face == "up" or y == 0 else neck_colour

    def rump(face, x, y, fw, fh):
        if young:
            return steps[2]
        if face == "back":
            return steps[0]
        if face == "up":
            return steps[0] if y < 2 else WHITE
        return WHITE if face == "down" or ahead(face, x, fw) < 3 else steps[0] if y == 0 else WHITE

    def wing(face, x, y, fw, fh):
        if face not in FLAT:
            return steps[1]
        back = fh - 1 - y
        if back > 17 - x and x > 10:
            return None
        if face == "down":
            return mix(steps[3], WHITE, 0.2) if back < 4 else steps[1]
        if back > 3 or x > 11:
            return steps[0] if x % 2 else mix(steps[0], steps[1], 0.6)
        return edge if back == 3 and x % 2 and not young else steps[3] if back < 2 else steps[2]

    s = Sheet(seed, 128, even=True)
    s.img = s.img.crop((0, 0, 128, 48))
    s.box(0, 0, 8, 7, 13, body)
    s.box(42, 0, 5, 3, 5, rump)
    s.box(62, 0, 3, 5, 3, base)
    s.box(74, 0, 2, 10, 2, neck)
    s.box(82, 0, 3, 3, 5, head)
    s.box(98, 0, 2, 1, 3, lambda f, x, y, w, h: mix(bill, BLACK, 0.35) if f == "front" or f == "up" and y == h - 1 else bill)
    s.box(0, 20, 1, 5, 11, folded)
    s.box(24, 20, 15, 1, 7, wing)
    s.box(70, 20, 1, 4, 1, lambda f, x, y, w, h: mix(feet, BLACK, 0.2) if y % 2 else feet)
    s.box(76, 20, 3, 1, 4, lambda f, x, y, w, h: mix(feet, BLACK, 0.25) if f in ("up", "front") and x == 1 else feet)
    s.save(name)


def salamander(name, shades, blotch, belly, seed):
    """Slick skin: mottled on top in soft-edged patches, wet light along the back, wrinkled and paler down the sides."""
    steps = tones(*shades)
    wet = mix(steps[4], WHITE, 0.18)

    def patch(a, b, size=3.2):
        """How deep in a dark patch: 0 outside, 1 at its edge, 2 inside."""
        best = 9
        for i in range(int(a // size) - 1, int(a // size) + 2):
            for j in range(int(b // size) - 1, int(b // size) + 2):
                if chance(i + 50, j + 50, seed) < 0.42:
                    px, py = (i + chance(i, j, seed, 1)) * size, (j + chance(i, j, seed, 2)) * size
                    best = min(best, ((a - px) ** 2 + (b - py) ** 2) ** 0.5)
        return 2 if best < 1.1 else 1 if best < 1.9 else 0

    def hide(start):
        """start is how far behind the snout this box begins, so that the patches run on from box to box."""
        def paint(face, x, y, fw, fh):
            if face == "down":
                return mix(belly, steps[1], 0.2 if y % 4 == 3 else 0)
            if face in ("up", "front", "back"):
                a, b = (start + fh - 1 - y if face == "up" else start), x - fw / 2
                if face != "up":
                    b = x - fw / 2 + 20
                deep = patch(a, b)
                middle = abs(x + 0.5 - fw / 2)
                if deep == 2:
                    return blotch
                if deep == 1:
                    return steps[1]
                if face == "up":
                    return wet if 1 <= middle < 2 and a % 3 else steps[4] if middle < 1 else steps[3] if middle < fw / 2 - 1 else steps[2]
                return steps[2] if y < fh - 1 else mix(belly, steps[1], 0.5)
            a = start + ahead(face, x, fw)
            if y == fh - 1:
                return mix(belly, steps[1], 0.35 if a % 3 else 0.65)
            if a % 4 == 2 and y > 0:
                return steps[1]
            deep = patch(a, y + 10)
            return blotch if deep == 2 else steps[1] if deep == 1 else steps[3] if y == 0 else steps[2]
        return paint

    def snout(face, x, y, fw, fh):
        if face == "front":
            if y == fh - 1:
                return mix(steps[0], (120, 64, 58), 0.35)
            if y == 0 and x in (3, 5):
                return steps[1]
            return steps[3] if y == 0 else steps[2]
        return hide(0)(face, x, y, fw, fh)

    def fold(face, x, y, fw, fh):
        a = ahead(face, x, fw) if face in SIDES else fh - 1 - y
        return steps[4] if face == "up" and a % 3 else steps[3] if a % 3 == 1 else steps[2] if y == 0 else steps[1]

    def fin(face, x, y, fw, fh):
        # A thin edge above and below, lighter than the flesh between.
        if face in ("up", "down", "back"):
            return mix(steps[3], belly, 0.3)
        a = ahead(face, x, fw)
        if y in (0, fh - 1):
            return mix(steps[3], belly, 0.3 if a % 2 else 0.1)
        deep = patch(a + 34, y + 10)
        return blotch if deep == 2 else steps[1] if deep == 1 or a % 4 == 2 else steps[2]

    s = Sheet(seed, 128, even=True)
    s.img = s.img.crop((0, 0, 128, 64))
    s.box(72, 0, 11, 3, 7, hide(2))
    s.box(72, 10, 9, 3, 2, snout)
    s.box(0, 0, 10, 5, 9, hide(9))
    s.box(38, 0, 8, 4, 9, hide(17))
    s.box(0, 15, 4, 4, 8, hide(26))
    s.box(28, 15, 2, 5, 8, fin)
    s.box(72, 16, 9, 1, 8, lambda f, x, y, w, h: ((176, 100, 94) if x in (0, w - 1) or y == h - 1 else (204, 134, 124)) if f == "up" else belly if f == "down" else mix(belly, steps[1], 0.4))
    s.box(0, 31, 1, 2, 8, fold)
    s.box(18, 31, 1, 1, 7, fold)
    s.box(36, 31, 4, 2, 3, lambda f, x, y, w, h: belly if f == "down" else steps[3] if f == "up" and x % 2 else steps[2] if f == "up" or y == 0 else steps[1])
    s.box(36, 37, 3, 1, 3, lambda f, x, y, w, h: mix(belly, steps[2], 0.5) if f == "up" else mix(belly, steps[1], 0.5))
    s.box(36, 42, 1, 1, 1, lambda f, x, y, w, h: PUPIL if f != "up" else (178, 146, 84))
    s.save(name)


def crayfish(name, shades, tip, seed):
    steps = tones(*shades)

    def shell(face, x, y, fw, fh):
        if face == "down":
            return steps[4]
        if face == "up":
            return steps[4] if x == 1 and y != 2 else steps[1] if y == 2 else steps[2]
        return steps[1] if y else steps[2]

    s = Sheet(seed, 32, even=True)
    s.box(0, 0, 3, 2, 5, shell)
    s.box(0, 7, 3, 1, 4, lambda f, x, y, w, h: steps[4] if f == "down" else (steps[1] if y % 2 else steps[3]) if f == "up" else steps[1])
    s.box(0, 12, 5, 1, 2, lambda f, x, y, w, h: steps[1] if x % 2 else steps[3])
    s.box(16, 0, 1, 1, 3, plain(steps[1]))
    s.box(16, 4, 3, 1, 3, lambda f, x, y, w, h: steps[3] if f == "up" and x == 1 else steps[2])
    s.box(24, 8, 1, 1, 2, plain(tip))
    s.box(14, 15, 3, 1, 1, lambda f, x, y, w, h: steps[1] if x % 2 else steps[2])
    s.box(24, 0, 1, 1, 1, plain(PUPIL))
    # Feelers are flat.
    s.box(0, 16, 1, 0, 5, plain(steps[3]))
    s.save(name)


def red_salmon():
    """Laid out as the game's salmon and patterned like it, in rows of chequered scales: deeper red, with a green head."""
    red = tones((112, 22, 28), (174, 34, 36), (226, 66, 56))
    green, low = tones((46, 66, 40), (78, 104, 58), (120, 146, 88)), (206, 150, 140)

    def scales(face, x, y, fw, fh):
        odd = (x + y) % 2
        if face == "down" or face not in FLAT and y == fh - 1:
            return mix(low, red[1], 0.25 if x % 3 == 0 else 0.05)
        if face == "up":
            return red[1] if odd else red[2]
        return ((red[1], red[2]), (red[4], red[2]), (red[0], red[2]), (mix(red[1], low, 0.3), mix(red[2], low, 0.35)))[y][odd]

    def front(face, x, y, fw, fh):
        # Green runs back from the head behind the gills.
        if face == "front" or face in SIDES and ahead(face, x, fw) == 0 and 0 < y < 4:
            return green[1 if y > 2 else 2]
        if face == "up" and y == fh - 1:
            return green[2]
        return scales(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 1 and a == 0:
                return PUPIL
            if y == 2 and a == 0:
                return green[0]
            return low if y == 3 and a < 2 else green[(3, 2, 2, 1)[y]] if a else green[2]
        if face == "front":
            return (green[2], green[2], mix(green[4], low, 0.4), low)[y]
        return low if face == "down" else green[3] if y else green[2]

    s = Sheet(7, 32, even=True)
    s.box(0, 0, 3, 5, 8, front)
    s.box(0, 13, 3, 5, 8, scales)
    s.box(22, 0, 2, 4, 3, head)
    # Darkest where they grow out of the body, lighter to the tips.
    fins = {"1": mix(red[0], (96, 44, 28), 0.4), "2": (148, 44, 36), "3": (180, 70, 50), "4": (204, 100, 68)}

    def flat(at, rows):
        for y, row in enumerate(rows):
            for x, mark in enumerate(row):
                if mark != ".":
                    s.img.putpixel((at[0] + x, at[1] + y), tuple(round(c) for c in fins[mark]) + (255,))
    # Fins without thickness: each side in turn, the first one mirrored. They slope up backwards; the tail forks at its end.
    for at, rows in (((2, 4), ("..3", "123")), ((0, 6), (".343", "1223")), ((20, 16), ("...344", "12334.", "1223..", "12334.", "...344"))):
        flat((at[0] + len(rows[0]), at[1]), rows)
        flat(at, [row[::-1] for row in rows])
    # The small fins at its sides: the same above and below.
    for x in (0, 2, 4, 30):
        flat((x, 0), ("11", "22"))
    s.save("red_salmon")


def wood_duck():
    """The drake: a green crest with white lines, a chestnut breast and buff flanks."""
    green, violet, chestnut, buff = (32, 92, 72), (72, 52, 104), (126, 50, 44), (208, 168, 100)
    steps = tones((34, 40, 56), (52, 62, 84), (84, 104, 122))

    def plumage(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "front" or face in SIDES and a < 3:
            return WHITE if face in SIDES and a == 2 else mix(chestnut, WHITE, 0.45) if (x + y * 2) % 4 == 0 and y > 1 else chestnut
        if face == "up":
            return chestnut if y > fh - 3 else steps[3] if (x + y * 2) % 4 == 0 else steps[2] if y % 2 else steps[1]
        if face == "down":
            return WHITE
        return steps[0] if y == 0 else WHITE if y == 1 and a % 2 else buff

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 1 and a in (1, 2):
                return PUPIL if a == 1 else (206, 58, 44)
            if y == 0 and a > 0 or y == 2 and a == 3:
                return WHITE
            return WHITE if y == 3 and a < 3 else violet if y > 1 else green
        return WHITE if face == "front" and y == 3 else green

    def folded(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            return WHITE if y == 3 and a > 4 else (66, 96, 172) if y == 2 and 2 < a < 7 else steps[4] if (a + y * 2) % 4 == 3 else steps[1] if y else steps[3]
        return steps[1]

    def wing(face, x, y, fw, fh):
        if face not in FLAT:
            return steps[1] if face == "front" else None
        back = fh - 1 - y
        if back == 4 and x in (2, 5, 8) or back > 10 - x and x > 6:
            return None
        return (66, 96, 172) if back == 3 and x < 6 else steps[0] if back > 3 or x > 6 else steps[2] if (x + back) % 3 == 0 else steps[1]

    s = Sheet(91, 64, even=True)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 6, 5, 9, plumage)
    s.box(30, 0, 4, 2, 3, plain(steps[0]))
    s.box(44, 0, 3, 4, 3, lambda f, x, y, w, h: chestnut if y > 1 else WHITE if f == "front" else violet)
    s.box(0, 14, 4, 4, 4, head)
    s.box(16, 14, 3, 1, 3, lambda f, x, y, w, h: BLACK if f == "front" else (236, 178, 66) if f == "up" and y == 0 else (206, 68, 48))
    s.box(28, 14, 1, 4, 8, folded)
    s.box(46, 14, 1, 2, 1, plain((208, 150, 62)))
    s.box(46, 17, 3, 1, 3, plain((208, 150, 62)))
    s.box(0, 26, 9, 1, 5, wing)
    s.save("duck_wood")


if __name__ == "__main__":
    raw = dict(o=(58, 32, 30), n=(94, 50, 40), m=(118, 64, 48), b=(150, 88, 62), l=(190, 126, 92), w=(94, 50, 40), k=PUPIL)
    # Cooked it turns red, as they do.
    boiled = dict(o=(104, 22, 20), n=(158, 34, 28), m=(188, 46, 34), b=(222, 72, 46), l=(246, 122, 78), w=(158, 34, 28), k=PUPIL)
    for name, colors in (("crayfish", raw), ("cooked_crayfish", boiled)):
        item_icons.letters(item_icons.CRAYFISH, colors).save(river.TEXTURES / f"item/{name}.png")
    river.fish_item("turkey", item_icons.TURKEY, dict(o=(142, 74, 70), h=(255, 232, 218), l=(250, 212, 196), b=(240, 186, 170), m=(218, 150, 138), n=(188, 116, 108), w=(244, 238, 226)))
    lynx("lynx", ((122, 74, 44), (176, 116, 70), (206, 152, 102)), (236, 220, 194), (76, 48, 36), (222, 170, 70), 101)
    lynx("lynx_grey", ((104, 98, 94), (150, 142, 134), (186, 178, 168)), (234, 228, 218), (66, 60, 60), (206, 184, 96), 102)
    turkey("turkey", ((40, 28, 28), (74, 50, 40), (110, 74, 50)), (172, 104, 52), (226, 206, 172), (120, 158, 190), (200, 44, 42), 103)
    turkey("turkey_hen", ((74, 56, 44), (116, 90, 68), (150, 122, 94)), (164, 124, 84), (212, 192, 160), (156, 150, 156), (176, 110, 104), 104)
    goose("goose", ((66, 54, 48), (112, 94, 80), (152, 132, 112)), (204, 188, 164), (34, 32, 36), WHITE, (34, 32, 36), (52, 48, 52), 105)
    goose("goose_grey", ((84, 74, 68), (138, 126, 116), (176, 164, 152)), (188, 178, 166), (150, 138, 126), None, (232, 138, 58), (226, 140, 92), 106)
    goose("gosling", ((138, 122, 62), (186, 168, 84), (216, 198, 106)), (230, 212, 118), (218, 200, 104), None, (52, 48, 52), (74, 68, 66), 107)
    salamander("giant_salamander", ((66, 50, 40), (110, 84, 62), (140, 112, 84)), (62, 46, 40), (150, 126, 102), 108)
    salamander("giant_salamander_rust", ((96, 48, 32), (146, 78, 46), (178, 106, 64)), (88, 44, 34), (188, 142, 104), 109)
    crayfish("crayfish", ((84, 38, 30), (142, 66, 44), (186, 108, 72)), (214, 74, 48), 110)
    crayfish("crayfish_blue", ((36, 56, 86), (56, 92, 136), (104, 146, 180)), (198, 210, 214), 111)
    red_salmon()
    wood_duck()
    # Known animals in the colours of the leaves.
    forest.deer("deer_autumn", ((92, 38, 26), (146, 66, 40), (182, 98, 60)), (224, 188, 148), 112)
    forest.deer("deer_autumn_doe", ((112, 54, 36), (164, 86, 54), (196, 122, 80)), (232, 204, 168), 113)
    forest.bear("bear_rust", ((78, 28, 20), (132, 52, 32), (172, 82, 48)), (212, 160, 112), 114, legs=((66, 28, 22), (102, 42, 28), (140, 60, 36)))
    forest.squirrel("squirrel_autumn", ((76, 26, 22), (126, 42, 30), (170, 66, 40)), (240, 214, 178), (232, 138, 56), 115, bushy=True)
    forest.owl("owl_autumn", ((98, 42, 26), (158, 78, 40), (204, 124, 66)), (222, 170, 112), (110, 48, 30), (226, 178, 118), (242, 182, 60), 116)

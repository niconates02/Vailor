"""Textures of the sea animals. Run from mods/wilds: python art/ocean.py"""
from PIL import Image
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, coat, mix, tones

TOOTH, GUM, BLACK = (236, 234, 226), (168, 92, 96), (16, 18, 22)


def shaded(top, belly, line, start=0, span=None, seed=1):
    """Light on the back, darker down the flank in soft patches, then an uneven edge to the pale belly.
    start and span place a box in the whole height, so that the edge runs on from box to box."""
    steps = tones(mix(top, BLACK, 0.3), top, mix(top, belly, 0.32))
    under = mix(belly, top, 0.14)

    def skin(face, x, y, fw, fh):
        patch = chance(x // 2, (start + y) // 2, seed, line) * 2 - 1
        if face == "down":
            return under if patch > 0.6 else belly
        if face == "up":
            return steps[2] if abs(x - (fw - 1) / 2) < 1 else steps[4] if patch > 0.55 else steps[3]
        down = start + y
        at = down - line - (1 if chance(x // 2, seed, 3) > 0.5 else 0)
        if at >= 1:
            return under if at == 1 or patch > 0.7 else belly
        if at >= 0:
            return mix(top, belly, 0.55)
        return steps[max(0, min(4, round(3.2 - 2.6 * down / max(1, line) + 0.55 * patch)))]
    return skin


def fin(top, belly, tip):
    """Flat fins lying in the water: dark above, pale below, dark tips."""
    def paint(face, x, y, fw, fh):
        out = x / fw if face in ("up", "down", "front", "back") else 1
        return mix(belly if face == "down" else top, tip, 1 if out > 0.85 else 0)
    return paint


def upright(top, tip, hanging=False, end=True):
    """Dorsal and tail fins: solid like the dolphin's, lighter in front, darker behind and at the tip.
    A large one is two boxes: a wide foot without an end, and a narrower one that ends it."""
    light = mix(top, (255, 255, 255), 0.1)

    def paint(face, x, y, fw, fh):
        out = fh - 1 - y if hanging else y
        if face in ("left", "right"):
            behind = ahead(face, x, fw)
            if out == 0 and end or behind == fw - 1:
                return mix(top, tip, 0.8)
            return light if behind == 0 else mix(top, tip, 0.3 if behind == fw - 2 or out == 1 and end else 0)
        return mix(top, tip, 0.8) if face in ("up", "down", "back") else light
    return paint


def teeth(upper):
    """A white row with every other tooth a pixel longer, so that they read as points."""
    def paint(face, x, y, fw, fh):
        if face in ("up", "down", "back"):
            return None
        return TOOTH if fh == 1 and x % 2 or fh > 1 and (y == 0 or x % 2 == 0) == upper else None
    return paint


def jaw(belly):
    return lambda face, x, y, fw, fh: GUM if face == "up" else belly


def great_white(name="great_white_shark", top=(108, 122, 134), belly=(222, 225, 222), dark=(66, 76, 88), bars=False):
    plain = shaded(top, belly, 6, 0)

    def barred(along):
        """The bars of a tiger shark: broken, darkest on the back, gone before the belly."""
        def paint(face, x, y, fw, fh):
            base = plain(face, x, y, fw, fh)
            if not bars or face not in ("left", "right", "up"):
                return base
            back = along + (ahead(face, x, fw) if face != "up" else fh - 1 - y)
            down = y if face != "up" else 0
            length = 3 + int(chance(back // 4, 9) * 4)
            wide = back % 4 == 0 or back % 4 == 1 and down < 2
            middle = face == "up" and abs(x - (fw - 1) / 2) < 1.5
            return mix(base, dark, 0.75 - 0.1 * down) if wide and down < length and not middle else base
        return paint
    skin = barred(8)

    def gills(face, x, y, fw, fh):
        if face in ("left", "right") and ahead(face, x, fw) in (3, 5, 7) and 3 <= y <= 7:
            return mix(top, BLACK, 0.5)
        return barred(0)(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        if face in ("left", "right") and ahead(face, x, fw) in (2, 3) and y in (2, 3):
            return PUPIL if ahead(face, x, fw) == 2 else mix(top, belly, 0.55)
        return GUM if face == "down" else shaded(top, belly, 4)(face, x, y, fw, fh)

    def snout(face, x, y, fw, fh):
        if face == "down":
            return belly
        if face in ("left", "right") and ahead(face, x, fw) == 1 and y == 2:
            return dark
        return shaded(top, belly, 2)(face, x, y, fw, fh)

    s = Sheet(11, even=True)
    s.box(0, 0, 10, 11, 14, skin)
    s.box(48, 0, 9, 10, 8, gills)
    s.box(84, 0, 1, 6, 7, upright(top, dark, end=False))
    s.box(102, 0, 1, 4, 4, upright(top, dark))
    s.box(0, 26, 8, 6, 6, head)
    s.box(28, 26, 6, 5, 5, snout)
    s.box(52, 26, 4, 4, 3, shaded(top, belly, 2))
    s.box(84, 26, 7, 2, 6, teeth(True))
    s.box(0, 40, 7, 2, 7, jaw(belly))
    s.box(28, 40, 6, 1, 6, teeth(False))
    s.box(56, 40, 12, 1, 6, fin(top, belly, dark))
    s.box(0, 54, 7, 8, 10, barred(22))
    s.box(34, 54, 3, 4, 8, shaded(top, belly, 3))
    s.box(56, 50, 1, 7, 6, upright(top, dark, end=False))
    s.box(88, 50, 1, 7, 4, upright(top, dark))
    s.box(70, 50, 1, 5, 5, upright(top, dark, True, end=False))
    s.box(100, 50, 1, 5, 3, upright(top, dark, True))
    s.save(name)


def hammerhead():
    top, belly = (146, 132, 98), (226, 219, 198)
    dark = (90, 80, 58)
    skin = shaded(top, belly, 5)

    def gills(face, x, y, fw, fh):
        if face in ("left", "right") and ahead(face, x, fw) in (1, 3, 5) and 2 <= y <= 5:
            return mix(top, BLACK, 0.45)
        return skin(face, x, y, fw, fh)

    def hammer(face, x, y, fw, fh):
        """The front edge has the notch in the middle that scalloped hammerheads have."""
        notch = face in ("front", "up") and x in (3, 4)
        if face == "up":
            return mix(top, dark, 0.5) if notch and y == fh - 1 else shaded(top, belly, 1)(face, x, y, fw, fh)
        if face == "front":
            return mix(top, dark, 0.5) if notch and y < 2 else (mix(top, belly, 0.16), top, belly)[y]
        return belly if face == "down" or y == 2 else top

    def wing(face, x, y, fw, fh):
        if face == "down":
            return belly
        if face == "up":  # darker along the thin edge behind
            return mix(top, dark, 0.35) if y == 0 else mix(top, belly, 0.16)
        return mix(top, belly, 0.55) if y == 1 else top

    def eye(face, x, y, fw, fh):
        if face in ("left", "right"):
            return PUPIL if ahead(face, x, fw) == 1 else (190, 162, 88) if y == 0 else mix(top, belly, 0.3)
        return belly if face == "down" else mix(top, dark, 0.3)

    s = Sheet(12, even=True)
    s.box(0, 0, 8, 9, 14, skin)
    s.box(44, 0, 7, 8, 7, gills)
    s.box(94, 0, 1, 7, 6, upright(top, dark, end=False))
    s.box(94, 40, 1, 7, 4, upright(top, dark))
    s.box(108, 0, 1, 4, 3, upright(top, dark))
    s.box(80, 23, 6, 5, 6, shaded(top, belly, 3))
    s.box(0, 23, 8, 3, 5, hammer)
    s.box(26, 23, 7, 2, 4, wing)
    s.box(50, 23, 1, 2, 3, eye)
    s.box(58, 23, 5, 1, 5, jaw(belly))
    s.box(0, 31, 9, 1, 5, fin(top, belly, dark))
    s.box(0, 37, 5, 7, 10, shaded(top, belly, 4))
    s.box(30, 37, 2, 4, 8, shaded(top, belly, 3))
    s.box(50, 37, 1, 7, 5, upright(top, dark, end=False))
    s.box(76, 40, 1, 8, 3, upright(top, dark))
    s.box(62, 37, 1, 6, 3, upright(top, dark, True))
    s.save("hammerhead_shark")


def orca():
    black, white, grey = (42, 46, 58), (230, 232, 230), (120, 127, 139)
    sheen, deep = (68, 75, 92), (30, 33, 43)

    def dark(face, x, y, fw, fh):
        """Black, with the light of the sky along the back."""
        patch = chance(x // 2, y // 2, fw, fh)
        if face == "up":
            return sheen if patch > 0.25 else mix(black, sheen, 0.5)
        if face == "down":
            return deep
        return sheen if y == 0 else mix(black, sheen, 0.5) if y == 1 or y == 2 and patch > 0.5 else deep if y > fh * 0.7 + (patch > 0.5) else black

    def body(face, x, y, fw, fh):
        if face == "down":
            return white if 3 <= x <= fw - 4 else deep
        if face == "up" and y < 4 and 2 <= x <= fw - 3:
            return grey
        if face in ("left", "right") and y >= fh - 2 and ahead(face, x, fw) < 11:
            return white
        return dark(face, x, y, fw, fh)

    def loins(face, x, y, fw, fh):
        if face == "down":
            return white if 2 <= x <= fw - 3 else deep
        if face == "up":  # the saddle behind the fin
            return grey if y > fh - 5 and 1 <= x <= fw - 2 else sheen
        if face in ("left", "right"):
            back = ahead(face, x, fw)
            # The white lobe that sweeps up its flank.
            if y >= 10 - back * 0.7 and y > 5 and back < 8 or y >= fh - 1:
                return white
            if y < 2 and back < 5 - y:
                return grey
        return dark(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        if face in ("left", "right"):
            back = ahead(face, x, fw)
            if 3 <= back <= 8 and 2 <= y <= 4 and not (back in (3, 8) and y != 3) or back == 7 and y == 2:
                return white
            if back in (1, 2) and y == 6:
                return PUPIL if back == 1 else EYE_LIGHT
            return white if y >= fh - 1 else dark(face, x, y, fw, fh)
        return GUM if face == "down" else dark(face, x, y, fw, fh)

    def melon(face, x, y, fw, fh):
        return GUM if face == "down" else dark(face, x, y, fw, fh)

    def tail(face, x, y, fw, fh):
        return white if face == "down" and y > fh * 0.5 and 2 <= x <= fw - 3 else dark(face, x, y, fw, fh)

    def jaw_paint(face, x, y, fw, fh):
        if face == "up":
            return GUM if 0 < x < fw - 1 and y > 0 else TOOTH if (x + y) % 2 else GUM
        return white if y == 0 or face == "down" else mix(white, grey, 0.3)

    s = Sheet(21, even=True)
    s.box(0, 0, 14, 14, 15, body)
    s.box(58, 0, 12, 12, 10, loins)
    s.box(102, 0, 2, 9, 8, upright(black, deep, end=False))
    s.box(80, 44, 2, 9, 5, upright(black, deep))
    s.box(0, 29, 11, 10, 10, head)
    s.box(42, 29, 9, 8, 5, melon)
    s.box(72, 29, 9, 2, 12, jaw_paint)
    s.box(42, 43, 2, 5, 8, upright(black, deep, end=False))
    s.box(64, 44, 2, 4, 5, upright(black, deep))
    s.box(0, 60, 9, 9, 13, tail)
    s.box(44, 60, 5, 5, 10, dark)
    s.box(74, 60, 12, 1, 8, fin(black, white, deep))
    s.box(44, 82, 12, 2, 8, fin(black, deep, deep))
    s.save("orca")


def whale():
    top, belly, scar = (62, 76, 92), (200, 207, 208), (134, 146, 154)
    dark, pleat = mix(top, BLACK, 0.3), mix(belly, top, 0.45)

    def hide(line, start=0):
        base = shaded(top, belly, line, start)

        def paint(face, x, y, fw, fh):
            # Barnacles sit in small groups, not everywhere.
            group = chance(x // 4, y // 4, line, len(face))
            if group > 0.9 and chance(x, y, 5) > 0.5 and face != "down":
                return scar
            return base(face, x, y, fw, fh)
        return paint

    def grooved(face, x, y, fw, fh):
        """The pleats of the throat run from front to back."""
        if face == "down":
            return pleat if x % 3 == 1 else belly
        if face in ("left", "right"):
            return pleat if y % 3 == 1 else belly if y else mix(top, belly, 0.4)
        return (92, 84, 74) if face == "up" else pleat if x % 3 == 1 else belly

    def body(face, x, y, fw, fh):
        return pleat if face == "down" and x % 3 == 1 else hide(11)(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        # A ridge down the middle with knobs beside it, two blowholes, and a small eye low down.
        if face == "up":
            behind = fh - 1 - y
            if behind in (15, 16) and x in (fw // 2 - 2, fw // 2 + 1):
                return BLACK
            if behind < 13 and behind % 4 == 1 and x in (3, fw // 2, fw - 4):
                return scar
            return dark if x in (fw // 2 - 1, fw // 2) and behind < 14 else mix(top, belly, 0.1)
        if face in ("left", "right"):
            back = ahead(face, x, fw)
            if back in (14, 15, 16) and y in (5, 6):
                return EYE_LIGHT if back == 16 and y == 5 else PUPIL if back < 16 else dark
            if back in (14, 15) and y == 4:
                return mix(top, belly, 0.35)
            return dark if y == fh - 1 else mix(top, belly, 0.1) if y < 2 else top
        return (92, 84, 74) if face == "down" else top

    def snout(face, x, y, fw, fh):
        if face == "up" and y % 3 == 1 and x in (3, 7, 10):
            return scar
        return (92, 84, 74) if face == "down" else dark if y == fh - 1 and face != "up" else mix(top, belly, 0.1) if face == "up" else top

    def flipper(face, x, y, fw, fh):
        # White below and along the knobbed front edge, breaking up into the dark above.
        if face != "up":
            return belly if face != "back" else top
        front = fh - 1 - y
        return belly if front == 0 or x >= fw - 3 else mix(top, belly, 0.5) if front == 1 or x == fw - 4 else top if y else dark

    def fluke(face, x, y, fw, fh):
        edge = x > fw - 3 or face in ("up", "down") and y == 0
        if y == 0 and face in ("up", "down") and x < 2:
            return None
        return dark if edge else belly if face == "down" else top

    s = Sheet(22, size=256, even=True)
    s.box(0, 0, 20, 17, 18, body)
    s.box(76, 0, 17, 15, 11, hide(10))
    s.box(0, 45, 18, 9, 20, head)
    s.box(152, 0, 14, 7, 8, snout)
    s.box(76, 45, 18, 8, 20, grooved)
    s.box(152, 15, 14, 6, 6, grooved)
    s.box(136, 0, 2, 4, 6, upright(top, dark))
    s.box(104, 84, 24, 2, 7, flipper)
    s.box(0, 74, 13, 12, 16, hide(8))
    s.box(60, 74, 7, 6, 14, hide(5))
    s.box(104, 74, 17, 1, 9, fluke)
    s.save("whale")


def seal(name, coat, belly, spots, seed, pup=False):
    light = mix(coat, (255, 255, 255), 0.12)

    def fur(line, start=0):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return belly
            at = start + y - line if face != "up" else -9
            colour = belly if at > 1 else mix(coat, belly, 0.5) if at > 0 else light if face == "up" or start + y == 0 else coat
            # Rings of two or three pixels, thick on the back and few below.
            spot = chance(x // 2, (y + x // 2 % 2) // 2, seed, len(face))
            return mix(colour, spots, 0.75) if not pup and at < 1 and spot > 0.85 and chance(x, y, seed) > 0.3 else colour
        return paint

    def head(face, x, y, fw, fh):
        # Eyes much too large for it.
        out = min(x, fw - 1 - x)
        if face == "front" and y in (2, 3) and out in (0, 1):
            return (226, 228, 226) if y == 2 and out == 1 else PUPIL
        if face in ("left", "right") and y in (2, 3) and ahead(face, x, fw) == 0:
            return PUPIL
        if face == "front" and y == 1 and out == 1:
            return mix(coat, belly, 0.5)
        return light if face == "up" else belly if face == "down" or y > 3 else coat

    def snout(face, x, y, fw, fh):
        if face == "front" and y == 0 and x in (1, 2) or face == "up" and y == fh - 1 and x in (1, 2):
            return (40, 34, 38)
        if face == "front" and y == 1:
            return mix(belly, coat, 0.6) if x in (1, 2) else belly
        return mix(belly, (255, 255, 255), 0.25)

    def whiskers(face, x, y, fw, fh):
        return mix(belly, (255, 255, 255), 0.5) if face in ("front", "back") and x in (0, 1, fw - 2, fw - 1) and y == (x in (0, fw - 1)) else None

    flipper = fin(mix(coat, BLACK, 0.12), mix(belly, coat, 0.6), mix(coat, BLACK, 0.4))
    s = Sheet(seed, even=True)
    s.box(0, 0, 10, 8, 11, fur(4))
    s.box(42, 0, 9, 7, 6, fur(4))
    s.box(72, 0, 8, 7, 5, fur(3))
    s.box(98, 0, 7, 1, 4, flipper)
    s.box(0, 22, 7, 6, 6, head)
    s.box(26, 22, 4, 3, 2, snout)
    s.box(38, 22, 8, 2, 0, whiskers)
    s.box(0, 34, 7, 6, 7, fur(3))
    s.box(32, 34, 4, 3, 3, fur(2))
    s.box(48, 34, 4, 1, 7, flipper)
    s.save(name)


def stingray(name, back, belly, spot, dark, seed, spotted=True):
    steps = tones(mix(back, dark, 0.7), back, mix(back, belly, 0.4))

    def top(face, x, y, fw, fh):
        if face == "down":
            return belly
        if face != "up":
            return mix(back, belly, 0.25)
        # Single round spots in loose rows, each with a darker pixel beside it; the rim stays plain.
        if spotted and 0 < y < fh - 1 and y % 3 == 1:
            at = (x + y // 3 * 2) % 4
            if at == 1:
                return spot
            if at == 2:
                return steps[1]
        patch = chance(x // 2, y // 2, seed, fw)
        ridge = fw == 8 and x in (3, 4)
        return steps[1] if y in (0, fh - 1) else steps[3] if patch > 0.6 or ridge and not spotted else steps[2]

    def eye(face, x, y, fw, fh):
        return PUPIL if face == "front" or face in ("left", "right") and ahead(face, x, fw) == 0 else (214, 180, 92) if face in ("left", "right") else dark

    s = Sheet(seed, even=True)
    s.box(0, 0, 8, 2, 15, top)
    s.box(0, 18, 2, 1, 2, eye)
    s.box(46, 0, 4, 1, 13, top)
    s.box(46, 14, 3, 1, 10, top)
    s.box(80, 0, 2, 1, 6, top)
    s.box(0, 24, 2, 2, 8, lambda f, x, y, w, h: belly if f == "down" else mix(back, dark, 0.4))
    s.box(20, 25, 1, 1, 10, lambda f, x, y, w, h: dark if y % 5 or f != "up" else mix(dark, belly, 0.5))
    s.save(name)


def sperm_whale():
    top, belly, scar = (92, 88, 90), (150, 146, 144), (134, 130, 130)
    dark = mix(top, BLACK, 0.32)

    def hide(start=0, wrinkled=True):
        base = shaded(top, belly, 13, start, seed=7)

        def paint(face, x, y, fw, fh):
            # Long shallow wrinkles run along the flanks.
            if wrinkled and face in ("left", "right") and (start + y) % 4 == 2 and chance(x // 5, y, fw, 3) > 0.45:
                return mix(top, dark, 0.7)
            return base(face, x, y, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        if face == "down":
            return mix(belly, (236, 228, 222), 0.6)
        if face in ("left", "right"):
            back = ahead(face, x, fw)
            if back in (19, 20, 21) and y in (10, 11):
                return EYE_LIGHT if back == 21 and y == 10 else PUPIL if back < 21 else dark
            if y == fh - 1 and back > 3:
                return (222, 214, 208)
            if back + y > 5 and chance(back // 6, y // 5, 12) > 0.8 and (back + y) % 7 == 0:  # old scars from squid
                return scar
        if face == "up" and y == fh - 2 and x == 3:
            return BLACK
        return hide(wrinkled=False)(face, x, y, fw, fh)

    def fluke(face, x, y, fw, fh):
        return dark if x > fw - 3 or face == "up" and y == 0 or face in ("front", "back") else mix(top, dark, 0.3) if chance(x // 3, y // 2, 8) > 0.6 else top

    s = Sheet(31, size=256, even=True)
    s.box(0, 0, 18, 17, 18, hide())
    s.box(76, 0, 15, 14, 11, hide(1))
    s.box(0, 150, 15, 14, 24, head)
    s.box(82, 45, 5, 3, 20, lambda f, x, y, w, h: (222, 214, 208) if f == "up" or y == 0 else top)
    s.box(136, 45, 4, 1, 16, lambda f, x, y, w, h: TOOTH if f in ("left", "right") and x % 2 or f == "front" and x % 3 == 0 else None)
    s.box(136, 0, 3, 3, 7, hide(0, False))
    s.box(104, 84, 11, 2, 7, fluke)
    s.box(0, 86, 11, 11, 16, hide(2))
    s.box(60, 74, 7, 6, 14, hide(4))
    s.box(104, 74, 17, 1, 9, fluke)
    s.save("sperm_whale")


def narwhal():
    top, belly, blotch = (128, 138, 148), (226, 228, 224), (72, 80, 92)
    ivory, groove = (238, 228, 202), (188, 168, 130)

    def mottled(line, start=0):
        base = shaded(top, belly, line, start, seed=5)

        def paint(face, x, y, fw, fh):
            # Dark blotches, close together on the back and few on the flanks.
            thick = 0.55 if face == "up" else 0.72 + 0.05 * (start + y)
            if face != "down" and chance((x + y // 2 % 2) // 2, y // 2, line, len(face)) > thick:
                return mix(base(face, x, y, fw, fh), blotch, 0.6)
            return base(face, x, y, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        if face in ("left", "right") and y == 3 and ahead(face, x, fw) in (2, 3):
            return PUPIL if ahead(face, x, fw) == 2 else EYE_LIGHT
        return mix(blotch, top, 0.45) if face == "up" and y < 4 else mottled(5)(face, x, y, fw, fh)

    dark = fin(mix(top, blotch, 0.5), belly, blotch)
    s = Sheet(33, even=True)
    s.box(0, 0, 11, 10, 13, mottled(6))
    s.box(50, 0, 9, 8, 8, mottled(5))
    s.box(0, 24, 8, 6, 7, head)
    # The groove winds round the tusk.
    s.box(32, 24, 1, 1, 14, lambda f, x, y, w, h: groove if ((y if f in ("up", "down") else x) + {"up": 0, "left": 1, "down": 2, "right": 3}.get(f, 1)) % 4 == 0 else ivory)
    s.box(64, 24, 7, 2, 7, lambda f, x, y, w, h: GUM if f == "up" else belly)
    s.box(94, 24, 1, 1, 8, lambda f, x, y, w, h: blotch)
    s.box(84, 0, 6, 1, 4, dark)
    s.box(0, 42, 6, 6, 9, mottled(4))
    s.box(32, 42, 3, 3, 6, mottled(3))
    s.box(64, 42, 7, 1, 5, dark)
    s.save("narwhal")


def walrus(name, hide, belly, seed, calf=False):
    steps = tones(mix(hide, BLACK, 0.32), hide, mix(hide, belly, 0.6))
    crease = steps[0]

    def skin(start=0, along=0):
        base = coat(steps, seed, top=0.8, low=-0.8, start=start, span=16, tufts=0.55, belly=belly)

        def paint(face, x, y, fw, fh):
            # A few short creases where the fat folds, each with a light roll behind it.
            back = ahead(face, x, fw) if face in ("left", "right") else fh - 1 - y if face == "up" else -1
            if back >= 0:
                piece = x // 4 if face == "up" else (start + y) // 4
                fold = (along + back + int(chance(piece, along, seed) * 2)) % 6
                if fold < 2 and chance(piece, (along + back) // 6, seed, 9) > 0.45 and (face == "up" or start + y < 12):
                    return steps[1] if fold == 0 else steps[3]
            if face not in ("up", "down") and start + y > 13:
                return mix(hide, belly, 0.5)
            return base(face, x, y, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in ("left", "right"):
            if y == 2 and a < 2:
                return PUPIL
            if y == 1 and a < 3 or a == 7 and y in (4, 5):
                return crease
        if face == "front" and y in (1, 2):  # the eyes sit on the corners, under heavy brows
            out = min(x, fw - 1 - x)
            if out < 3:
                return crease if y == 1 else (PUPIL, PUPIL, EYE_LIGHT)[out]
        return skin(0, 3)(face, x, y, fw, fh)

    def muzzle(face, x, y, fw, fh):
        # Rows of stiff bristles on two fat cushions.
        pad = mix(hide, belly, 0.8)
        if face == "front":
            if y == 0 and x in (3, 5):
                return (38, 28, 28)
            if x == 4:
                return crease if y < 5 else pad
            return (242, 234, 212) if y in (2, 4) and x % 2 == 0 else mix(pad, (255, 240, 220), 0.12)
        return mix(pad, hide, 0.3) if face != "down" else pad

    s = Sheet(seed, even=True)
    s.box(0, 0, 18, 16, 15, skin())
    s.box(66, 0, 15, 13, 9, skin(1, 0))
    s.box(0, 31, 10, 9, 9, head)
    s.box(38, 31, 9, 6, 4, muzzle)
    s.box(64, 31, 2, 10, 2, lambda f, x, y, w, h: mix((248, 244, 230), (206, 190, 156), 0.9 if y < 2 else 0.5 if y < 4 else 0.12 if x else 0))
    s.box(72, 31, 14, 12, 6, skin(1, 2))
    s.box(0, 50, 12, 11, 11, skin(4, 2))
    s.box(46, 50, 6, 2, 8, lambda f, x, y, w, h: crease if f != "up" or y == 0 else steps[1])
    s.box(74, 50, 10, 2, 7, lambda f, x, y, w, h: crease if f != "up" or y == 0 or x == w - 1 else steps[1])
    s.save(name)


if __name__ == "__main__":
    great_white()
    great_white("tiger_shark", (122, 128, 116), (226, 224, 206), (58, 62, 58), bars=True)
    hammerhead()
    orca()
    whale()
    sperm_whale()
    narwhal()
    seal("seal", (132, 138, 146), (206, 206, 200), (84, 88, 98), 41)
    seal("seal_spotted", (176, 170, 156), (222, 216, 202), (92, 82, 74), 42)
    seal("seal_dark", (84, 82, 88), (146, 142, 140), (48, 46, 52), 43)
    seal("seal_pup", (240, 238, 228), (250, 249, 244), (240, 238, 228), 44, pup=True)
    stingray("stingray", (166, 142, 98), (232, 226, 210), (74, 142, 196), (112, 92, 62), 61)
    stingray("stingray_grey", (124, 124, 120), (226, 224, 216), (124, 124, 120), (74, 74, 76), 62, spotted=False)
    stingray("stingray_eagle", (62, 74, 98), (232, 232, 228), (222, 228, 232), (36, 42, 58), 63)
    walrus("walrus", (142, 98, 74), (190, 146, 116), 55)
    walrus("walrus_pink", (176, 122, 102), (214, 168, 144), 56)
    walrus("walrus_calf", (104, 74, 62), (140, 104, 86), 57)

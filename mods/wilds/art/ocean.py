"""Textures of the sea animals. Run from mods/wilds: python art/ocean.py"""
import random
from PIL import Image
from animal_canvas import EYE_LIGHT, PUPIL, TEXTURES, Sheet, ahead, chance, mix, spawn_egg, tones

TOOTH, GUM, BLACK = (236, 234, 226), (168, 92, 96), (16, 18, 22)


def shaded(top, belly, line, start=0, span=None, seed=1):
    """Light on the back, then the flank, then a soft wavy edge to the pale belly.
    start and span place a box in the whole height, so that the edge runs on from box to box."""
    light, low = mix(top, belly, 0.16), mix(top, BLACK, 0.12)

    def skin(face, x, y, fw, fh):
        if face == "up":
            return top if abs(x - (fw - 1) / 2) < 1 else light
        if face == "down":
            return belly
        at = start + y - line - (1 if (x // 2 + x // 5) % 3 == 0 else 0)
        return belly if at >= 1 else mix(top, belly, 0.55) if at >= 0 else light if start + y < 2 else low if at > -3 else top
    return skin


def fin(top, belly, tip):
    """Flat fins lying in the water: dark above, pale below, dark tips."""
    def paint(face, x, y, fw, fh):
        out = x / fw if face in ("up", "down", "front", "back") else 1
        return mix(belly if face == "down" else top, tip, 1 if out > 0.85 else 0)
    return paint


def upright(top, tip, hanging=False):
    """Dorsal and tail fins: cut away behind so they taper to a point, darker towards that edge."""
    def paint(face, x, y, fw, fh):
        if face in ("left", "right"):
            behind = ahead(face, x, fw)
            to_root = (fh - 1 - y if hanging else y) / (fh - 1)
            width = 2 + (fw - 2) * to_root ** 0.8
            if behind >= width:
                return None
            return mix(top, tip, 0.5 * behind / width + (0.25 if to_root < 0.15 else 0))
        if face in ("up", "down") and y < fh - 2 or face == "back":
            return None
        return mix(top, tip, 0.3)
    return paint


def teeth(face, x, y, fw, fh):
    return None if face in ("up", "down", "back") or x % 2 else TOOTH


def jaw(belly):
    return lambda face, x, y, fw, fh: GUM if face == "up" else belly


def great_white():
    top, belly = (108, 122, 134), (222, 225, 222)
    dark = (66, 76, 88)
    skin = shaded(top, belly, 6, 0)

    def gills(face, x, y, fw, fh):
        if face in ("left", "right") and ahead(face, x, fw) in (3, 5, 7) and 3 <= y <= 7:
            return mix(top, BLACK, 0.5)
        return skin(face, x, y, fw, fh)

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
    s.box(84, 0, 1, 11, 7, upright(top, dark))
    s.box(0, 26, 8, 6, 6, head)
    s.box(28, 26, 6, 4, 6, snout)
    s.box(52, 26, 4, 3, 3, shaded(top, belly, 1))
    s.box(84, 26, 7, 1, 6, teeth)
    s.box(0, 40, 7, 2, 7, jaw(belly))
    s.box(28, 40, 6, 1, 6, teeth)
    s.box(56, 40, 12, 1, 6, fin(top, belly, dark))
    s.box(0, 54, 7, 8, 10, shaded(top, belly, 5))
    s.box(34, 54, 3, 4, 8, shaded(top, belly, 3))
    s.box(56, 50, 1, 14, 6, upright(top, dark))
    s.box(70, 50, 1, 11, 5, upright(top, dark, True))
    s.save("great_white_shark")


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
    s.box(94, 0, 1, 14, 6, upright(top, dark))
    s.box(108, 0, 1, 4, 3, upright(top, dark))
    s.box(80, 23, 6, 5, 6, shaded(top, belly, 3))
    s.box(0, 23, 8, 3, 5, hammer)
    s.box(26, 23, 7, 2, 4, wing)
    s.box(50, 23, 1, 2, 3, eye)
    s.box(58, 23, 5, 1, 5, jaw(belly))
    s.box(0, 31, 9, 1, 5, fin(top, belly, dark))
    s.box(0, 37, 5, 7, 10, shaded(top, belly, 4))
    s.box(30, 37, 2, 4, 8, shaded(top, belly, 3))
    s.box(50, 37, 1, 15, 5, upright(top, dark))
    s.box(62, 37, 1, 7, 4, upright(top, dark, True))
    s.save("hammerhead_shark")


def orca():
    black, white, grey = (34, 37, 47), (230, 232, 230), (112, 119, 130)
    sheen, deep = (50, 55, 68), (25, 27, 35)

    def dark(face, x, y, fw, fh):
        """Black, with the light of the sky along the back."""
        return sheen if face == "up" and 1 <= x <= fw - 2 or face not in ("up", "down") and y == 0 else deep if face == "down" or y > fh * 0.7 else black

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
                return PUPIL if back == 1 else grey
            return white if y >= fh - 1 else dark(face, x, y, fw, fh)
        return GUM if face == "down" else dark(face, x, y, fw, fh)

    def melon(face, x, y, fw, fh):
        return GUM if face == "down" else white if y == fh - 1 and face != "up" else dark(face, x, y, fw, fh)

    def tail(face, x, y, fw, fh):
        return white if face == "down" and y > fh * 0.5 and 2 <= x <= fw - 3 else dark(face, x, y, fw, fh)

    def jaw_paint(face, x, y, fw, fh):
        if face == "up":
            return GUM if 0 < x < fw - 1 and y > 0 else TOOTH if (x + y) % 2 else GUM
        return white if y == 0 or face == "down" else mix(white, grey, 0.3)

    s = Sheet(21, even=True)
    s.box(0, 0, 14, 14, 15, body)
    s.box(58, 0, 12, 12, 10, loins)
    s.box(102, 0, 2, 18, 8, upright(black, sheen))
    s.box(0, 29, 11, 10, 10, head)
    s.box(42, 29, 9, 8, 6, melon)
    s.box(72, 29, 9, 2, 12, jaw_paint)
    s.box(42, 43, 2, 9, 8, upright(black, sheen))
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
            if group > 0.86 and chance(x, y, 5) > 0.55 and face != "down":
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
            if back in (15, 16) and y in (6, 7):
                return PUPIL if y == 6 and back == 15 else (206, 212, 212) if y == 6 else dark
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
        return belly if front == 0 or front == 1 and x % 5 < 2 or x > 18 and (x // 2 + y) % 3 else top if y else dark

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


def stingray():
    sand, belly, spot, dark = (166, 142, 98), (232, 226, 210), (74, 142, 196), (112, 92, 62)
    rnd = random.Random(61)

    def top(face, x, y, fw, fh):
        if face == "down":
            return belly
        if face == "up" and rnd.random() < 0.1:
            return spot
        return sand if face == "up" else mix(sand, belly, 0.3)

    s = Sheet(61, grain=0.06)
    s.box(0, 0, 8, 3, 15, top)
    s.box(0, 18, 2, 1, 2, lambda f, x, y, w, h: PUPIL if f == "front" or f in ("left", "right") and ahead(f, x, w) == 0 else (214, 180, 92) if f in ("left", "right") else dark)
    s.box(46, 0, 5, 2, 12, top)
    s.box(46, 14, 5, 1, 7, top)
    s.box(0, 24, 2, 2, 8, lambda f, x, y, w, h: belly if f == "down" else mix(sand, dark, 0.4))
    s.box(20, 24, 1, 1, 10, lambda f, x, y, w, h: dark if (x + y) % 5 else belly)
    s.save("stingray")


def walrus(name, hide, belly, seed, calf=False):
    steps = tones(mix(hide, BLACK, 0.32), hide, mix(hide, belly, 0.6))
    crease = steps[0]

    def skin(start=0, along=0):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return belly
            # Loose folds hang round it, a dark line with a light roll behind each, and fade towards the belly.
            back = ahead(face, x, fw) if face in ("left", "right") else fh - 1 - y if face == "up" else -1
            if back >= 0:
                fold = (along + back + (1 if face != "up" and (start + y) % 8 in (4, 5, 6) else 0)) % 5
                if fold == 0 and (face == "up" or start + y < 12):
                    return steps[1]
                if fold == 1:
                    return steps[3]
            if chance(x // 2, y, seed, len(face)) > 0.975:
                return steps[4]
            return mix(hide, belly, 0.5) if start + y > 13 else steps[2] if face != "up" else mix(hide, belly, 0.25)
        return paint

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in ("left", "right"):
            if y == 3 and a in (1, 2):
                return PUPIL if a == 1 else EYE_LIGHT
            if y == 2 and a in (0, 1, 2) or y == 4 and a == 1 or a == 7 and y in (4, 5):
                return crease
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
    s.box(64, 31, 2, 9, 2, lambda f, x, y, w, h: mix((240, 232, 208), (196, 178, 140), 0 if y > 6 else 0.8 if y < 2 else 0.35))
    s.box(72, 31, 14, 12, 6, skin(1, 2))
    s.box(0, 50, 12, 11, 11, skin(4, 2))
    s.box(46, 50, 6, 2, 8, lambda f, x, y, w, h: steps[1] if f == "up" and x % 2 else crease)
    s.box(74, 50, 10, 2, 7, lambda f, x, y, w, h: steps[1] if f == "up" and y % 3 == 1 else crease)
    s.save(name)


if __name__ == "__main__":
    great_white()
    hammerhead()
    orca()
    whale()

    def patch(img):
        for at in ((5, 7), (6, 7), (7, 7), (6, 6)):
            img.putpixel(at, (232, 234, 232, 255))
        for x in range(4, 12):
            img.putpixel((x, 12), (232, 234, 232, 255))
    spawn_egg("orca", (36, 40, 50), (48, 53, 64), patch)

    def grooves(img):
        for x in range(4, 12):
            for y in (10, 11, 12):
                if x % 2 == 0:
                    img.putpixel((x, y), (206, 212, 212, 255))
    spawn_egg("whale", (62, 76, 92), (120, 134, 144), grooves)

    def jaws(img):
        for x in range(4, 12):
            img.putpixel((x, 10), (236, 234, 226, 255) if x % 2 else (150, 70, 76, 255))
    spawn_egg("great_white_shark", (112, 124, 134), (222, 226, 224), jaws)

    def bar(img):
        for x in range(3, 13):
            for y in (5, 6):
                img.putpixel((x, y), (92, 86, 70, 255))
        for x in (3, 12):
            img.putpixel((x, 6), (206, 178, 84, 255))
    spawn_egg("hammerhead_shark", (146, 138, 112), (222, 216, 196), bar)
    seal("seal", (132, 138, 146), (206, 206, 200), (84, 88, 98), 41)
    seal("seal_spotted", (176, 170, 156), (222, 216, 202), (92, 82, 74), 42)
    seal("seal_dark", (84, 82, 88), (146, 142, 140), (48, 46, 52), 43)
    seal("seal_pup", (240, 238, 228), (250, 249, 244), (240, 238, 228), 44, pup=True)

    def seal_face(img):
        for x in (4, 5, 10, 11):
            for y in (6, 7):
                img.putpixel((x, y), (18, 16, 20, 255))
        for x in (7, 8):
            img.putpixel((x, 9), (26, 22, 26, 255))
    spawn_egg("seal", (150, 154, 160), (104, 108, 116), seal_face)


    stingray()

    def eyes(img):
        for x in (6, 9):
            img.putpixel((x, 6), (22, 20, 22, 255))
    spawn_egg("stingray", (172, 148, 104), (74, 142, 196), eyes)
    walrus("walrus", (142, 98, 74), (190, 146, 116), 55)
    walrus("walrus_pink", (176, 122, 102), (214, 168, 144), 56)
    walrus("walrus_calf", (104, 74, 62), (140, 104, 86), 57)

    def tusks(img):
        for x in (6, 9):
            for y in (9, 10, 11, 12):
                img.putpixel((x, y), (242, 234, 212, 255))
        for x in (4, 11):
            img.putpixel((x, 6), (20, 16, 18, 255))
    spawn_egg("walrus", (148, 104, 80), (112, 76, 58), tusks)

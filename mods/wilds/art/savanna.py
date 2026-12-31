"""Textures of the savanna animals. Run from mods/wilds: python art/savanna.py"""
import math
import random
from PIL import Image
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, coat, mix, tones

SIDES = ("left", "right")
BLACK, WHITE = (24, 22, 22), (236, 232, 222)
LEATHER, STRAP, IRON = (132, 78, 42), (92, 52, 28), (168, 168, 172)


def save(sheet, name, height):
    """The models' sheets are wider than they are high."""
    sheet.img = sheet.img.crop((0, 0, sheet.img.width, height))
    sheet.save(name)


def eye(face, x, y, fw, at_x, at_y, white=EYE_LIGHT):
    """Two pixels on each side of the head, the pupil in front."""
    a = ahead(face, x, fw)
    if face in SIDES and y == at_y and a in (at_x, at_x + 1):
        return PUPIL if a == at_x else white
    return None


def blotch(x, y, seed, scale=3.0):
    """Smooth unevenness between -1 and 1, the same for the same numbers."""
    return (math.sin(x / scale + seed) + math.sin(y / scale * 1.3 + seed * 2.1) + math.sin((x + y) / scale * 0.7 + seed)) / 3


def cloth(colour, trim):
    def paint(face, x, y, fw, fh):
        if face == "down":
            return None
        edge = (y >= fh - 2) if face != "up" else x in (0, fw - 1)
        if edge and face != "up":
            return trim if (x + y) % 2 else mix(trim, colour, 0.4)
        return mix(colour, trim, 0.7) if face != "up" and y == fh - 4 else colour
    return paint


def leather(face, x, y, fw, fh):
    return STRAP if x in (0, fw - 1) or y in (0, fh - 1) else LEATHER


def chest(face, x, y, fw, fh):
    if face in ("left", "right", "front", "back") and y == 3 or x in (0, fw - 1):
        return (86, 58, 30)
    if face in SIDES and x in (fw // 2 - 1, fw // 2) and y in (3, 4):
        return IRON
    return (156, 108, 54) if y % 3 else (140, 96, 48)


def elephant(name, shades, seed):
    dark, base, light = shades
    steps = tones(*shades)
    hide_tones = coat(steps, seed, 0.9, -1.3, span=23, tufts=0.45, belly=steps[1])

    def hide(start=0):
        skin = coat(steps, seed, 0.9, -1.3, start, 23, 0.45, belly=steps[1])

        def paint(face, x, y, fw, fh):
            # A few folds that hang, never a grid of them.
            if face in SIDES and (x + 3 * chance(y // 4, seed)) // 1 % 11 == 4 and chance(x, y // 5, seed) > 0.45:
                return steps[1] if y < fh * 0.6 else steps[0]
            return skin(face, x // 2, y, fw, fh) if face != "up" else skin(face, x // 2, y // 2, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 6 and a in (3, 4):
            return PUPIL if a == 3 else EYE_LIGHT
        if face in SIDES and (y == 5 and 2 <= a <= 5 or y == 7 and a in (3, 4)):
            return steps[0]
        if face in SIDES and a > 6 and 3 < y < 10:
            return steps[1]
        return hide_tones(face, x // 2, y, fw, fh)

    def ear(face, x, y, fw, fh):
        # Broad on top and narrowing to a lobe, like the map of Africa.
        out = x if face == "front" else fw - 1 - x
        if face in ("front", "back"):
            if out > (fw - 2 if y in (0, 11, 12) else fw - 1 if y < 11 else fw - 2 - (y - 12) * 1.4):
                return None
            if face == "front":
                return mix(steps[1], (196, 146, 132), 0.35 if out > 2 else 0.1)
            rim = out > fw - 3 or y == 0
            vein = out > 3 and (out - y // 3) % 6 == 0
            return steps[3] if rim else steps[1] if vein or out < 2 else steps[2]
        return steps[2] if face == "up" or face == "right" else None

    def trunk(face, x, y, fw, fh):
        if face in ("up", "down"):
            return mix(steps[1], (178, 128, 120), 0.6)
        return steps[1] if y % 3 == 2 else steps[3] if face == "front" and 0 < x < fw - 1 else steps[2]

    def ivory(face, x, y, fw, fh):
        return (238, 230, 206) if face in ("up", "front") else (218, 206, 174)

    leg_skin = coat(steps, seed + 2, 0, -1.2, tufts=0.5)

    def leg(face, x, y, fw, fh):
        if y in (6, 12) and face not in ("up", "down") and chance(x // 2, y, seed) > 0.3:
            return steps[0]
        return leg_skin(face, x // 2, y, fw, fh)

    def foot(face, x, y, fw, fh):
        if face == "front" and y >= fh - 2 and x % 3 == 1 or face == "front" and y == fh - 1 and x % 3 != 2:
            return (206, 194, 168)
        return steps[0] if face == "down" or y == fh - 1 else steps[1]

    s = Sheet(seed, 256, even=True)
    s.box(0, 0, 24, 23, 27, hide())
    s.box(44, 84, 18, 2, 20, lambda *a: steps[1])
    s.box(102, 0, 18, 5, 13, hide())
    s.box(102, 18, 20, 19, 7, hide())
    s.box(164, 0, 14, 15, 12, head)
    s.box(0, 84, 12, 5, 10, hide())
    s.box(160, 56, 17, 20, 1, ear)
    s.box(216, 0, 7, 11, 7, trunk)
    s.box(164, 27, 5, 9, 5, trunk)
    s.box(184, 27, 4, 9, 4, trunk)
    s.box(200, 27, 2, 14, 1, lambda *a: steps[1])
    s.box(206, 27, 3, 5, 1, lambda f, x, y, w, h: (44, 40, 38) if y < h - 1 or x % 2 == 0 else None)
    s.box(200, 48, 8, 16, 8, leg)
    s.box(200, 72, 9, 4, 9, foot)
    s.box(120, 84, 9, 11, 9, hide(9))
    s.box(214, 27, 2, 2, 7, ivory)
    s.box(214, 36, 2, 2, 6, ivory)
    s.box(232, 27, 1, 1, 6, ivory)
    s.box(0, 56, 25, 12, 14, cloth((150, 44, 40), (222, 176, 72)))
    s.box(78, 56, 14, 3, 11, leather)
    s.box(128, 56, 5, 9, 10, chest)
    save(s, name, 128)


def lion(name, shades, belly, hair_shades, seed):
    dark, base, light = shades
    steps = tones(*shades)
    hair_steps = tones(*hair_shades)
    iris = (222, 160, 52)

    def fur(start=0, span=10):
        return coat(steps, seed, 0.6, -0.4, start, span, 0.6, belly=belly, back=steps[1])

    def side(start, span):
        skin = fur(start, span)

        def paint(face, x, y, fw, fh):
            return mix(belly, base, 0.4) if face not in ("up", "down") and y == fh - 1 else skin(face, x, y, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        out = min(x, fw - 1 - x)
        if face == "front":
            if y == 2 and out in (0, 1):
                return iris if out == 0 else PUPIL
            if y == 1 and out in (0, 1, 2):
                return steps[1]
            if y == 3 and out in (0, 1):
                return mix(belly, WHITE, 0.5)
            return mix(belly, WHITE, 0.3) if y > 4 else steps[3] if out == 3 else steps[2]
        if face in SIDES:
            if y == 2 and a == 0:
                return PUPIL
            return mix(belly, base, 0.4) if y > 4 else steps[1] if y == 2 and a == 1 else steps[2]
        return belly if face == "down" else steps[1] if y % 3 == 1 and 1 < x < fw - 2 else steps[2]

    def muzzle(face, x, y, fw, fh):
        nose = (104, 58, 52)
        white = mix(belly, WHITE, 0.45)
        if face == "front":
            return nose if y == 0 and 0 < x < fw - 1 or y == 1 and x == 2 else white
        if face == "up":
            return nose if y == fh - 1 and 0 < x < fw - 1 else steps[2] if 0 < x < fw - 1 else steps[3]
        if face in SIDES and y == 1 and x % 2:
            return mix(white, dark, 0.55)
        return (120, 60, 56) if face == "down" else white

    def jaw(face, x, y, fw, fh):
        return (150, 72, 68) if face == "up" else mix(belly, WHITE, 0.35)

    def ear(face, x, y, fw, fh):
        if y == 0 and (face == "up" and x in (0, fw - 1) or face not in ("up", "down") and (fw == 1 or x in (0, fw - 1))):
            return steps[1]
        return (58, 42, 34) if face == "back" else mix(belly, dark, 0.4) if face == "front" and x == 1 and y else steps[2]

    def hair(top, low, start=0, span=None):
        """Long locks that hang, two pixels wide, with pale and dark ones between them."""
        def paint(face, x, y, fw, fh):
            lock = chance((x + (y + x // 2) // 6) // 2, seed, len(face)) * 2 - 1
            if face == "up":
                return hair_steps[max(0, min(4, round(2 + top + lock)))]
            if face == "down":
                return hair_steps[0]
            down = (start + y) / ((span or fh) - 1)
            split = -1 if y == fh - 1 and x % 3 == 0 else 0
            return hair_steps[max(0, min(4, round(2 + top + (low - top) * min(1, down) + lock * 0.9 + split)))]
        return paint

    def ring(face, x, y, fw, fh):
        if face == "front":
            near = max(abs(x - (fw - 1) / 2) / (fw / 2), abs(y - (fh - 1) / 2) / (fh / 2))
            lock = chance(x, y // 2, seed) * 2 - 1 if x < 3 or x > fw - 4 else chance(x, seed) * 2 - 1
            return hair_steps[max(0, min(4, round((3.6 if near < 0.8 else 2.3) + lock * 0.7)))]
        return hair(0.8, -0.3)(face, x, y, fw, fh)

    leg_fur = coat(steps, seed + 2, 0.2, 0.2, tufts=0.5)

    def leg(face, x, y, fw, fh):
        return mix(steps[2], belly, 0.45) if face == "back" or y > fh - 4 else leg_fur(face, x, y, fw, fh)

    s = Sheet(seed, even=True)
    s.box(0, 0, 9, 9, 10, side(0, 9))
    s.box(0, 19, 8, 7, 11, side(0, 9))
    s.box(96, 0, 7, 3, 8, fur())
    s.box(40, 0, 8, 7, 7, head)
    s.box(70, 0, 5, 3, 4, muzzle)
    s.box(88, 0, 3, 3, 1, ear)
    s.box(70, 7, 4, 1, 4, jaw)
    s.box(40, 14, 12, 12, 4, ring)
    s.box(72, 14, 13, 14, 6, hair(0.3, -1.6))
    s.box(0, 37, 11, 9, 10, hair(-0.6, -1.5))
    s.box(74, 50, 7, 7, 5, hair(-0.8, -1.8))
    s.box(68, 37, 1, 1, 9, lambda *a: steps[2])
    s.box(88, 37, 2, 2, 4, lambda *a: (56, 38, 28))
    s.box(0, 56, 4, 12, 4, leg)
    s.box(38, 56, 4, 9, 6, fur(1, 12))
    s.box(58, 56, 3, 6, 3, leg)
    save(s, name, 72)


def zebra():
    dark, light, muzzle = (38, 33, 35), (234, 228, 214), (58, 49, 47)
    shade = mix(light, (150, 130, 110), 0.35)

    def stripe(phase, period=4.0):
        return dark if phase % period < period / 2 else light

    def field(z, y):
        """Upright stripes in front that fan out behind the ribs until they lie level on the rump. z and y as in the model."""
        return z + 20 if z < 1 else 21 + 8.5 * math.atan2(z - 1, max(0.5, 6 - y))

    def body(front, top=-5):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return light
            if face == "up":
                return dark if x in (fw // 2, fw // 2 - 1) else stripe(field(front + fh - 1 - y, top))
            if face == "front":
                return stripe(y + abs(x - (fw - 1) / 2) * 0.6 + 1)
            if y == fh - 1 and fh > 9:
                return shade
            return stripe(field(front + (ahead(face, x, fw) if face in SIDES else 3), top + y))
        return paint

    def neck(face, x, y, fw, fh):
        return light if face in ("up", "down") else stripe(y + (ahead(face, x, fw) * 0.3 if face in SIDES else 0.6), 4)

    def neck_base(face, x, y, fw, fh):
        return light if face in ("up", "down") else stripe(y + 7 + (ahead(face, x, fw) * 0.3 - 0.3 if face in SIDES else 0.6), 4)

    def mane(face, x, y, fw, fh):
        # The stripes of the neck run on through it, under a dark edge.
        if face in ("up", "back") or face in SIDES and ahead(face, x, fw) == fw - 1:
            return dark
        return stripe(y - 2 + 1.8, 4)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            # A pale patch round the eye, or it is lost among the stripes.
            if y == 2 and a in (1, 2):
                return PUPIL if a == 1 else (150, 98, 56)
            if y in (1, 2, 3) and a < 4:
                return light
            return stripe(a + y * 0.7 + 1.4, 3)
        return light if face == "down" else dark if x % 2 == 0 else light

    def nose(face, x, y, fw, fh):
        a = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face in ("up", "down") else 0
        if face == "front":
            return (26, 21, 21) if y == 1 and x in (0, fw - 1) else muzzle
        if a < 2 or a == 2 and y % 2:
            return muzzle
        return (dark if x in (0, fw - 1) else light) if face == "up" else light if face == "down" else stripe(y + a * 0.4, 3)

    def leg(start):
        def paint(face, x, y, fw, fh):
            return light if face in ("up", "down") else dark if (start + y) % 3 == 0 else shade if face == "back" else light
        return paint

    def thigh(face, x, y, fw, fh):
        return light if face in ("up", "down") else dark if y % 4 < 2 else light

    hoof = (62, 55, 53)
    s = Sheet(21, even=True)
    s.box(0, 0, 9, 10, 10, body(-10))
    s.box(38, 0, 10, 10, 10, body(-1))
    s.box(78, 0, 9, 9, 4, body(9))
    s.box(0, 20, 8, 1, 12, lambda *a: light)
    s.box(40, 20, 5, 12, 6, neck)
    s.box(62, 20, 6, 8, 8, neck_base)
    s.box(104, 0, 2, 14, 3, mane)
    s.box(90, 17, 5, 6, 7, head)
    s.box(90, 30, 4, 4, 6, nose)
    s.box(114, 0, 2, 4, 1, lambda f, x, y, w, h: dark if y == 0 or f == "back" and y == 2 else (188, 160, 148) if f == "front" and y == 2 else light)
    s.box(114, 5, 2, 3, 3, lambda *a: dark)
    s.box(114, 12, 1, 7, 1, lambda f, x, y, w, h: dark if y % 3 == 0 else light)
    s.box(118, 12, 2, 6, 2, lambda *a: dark)
    s.box(60, 40, 4, 6, 4, leg(1))
    s.box(76, 40, 4, 7, 6, thigh)
    s.box(96, 40, 3, 4, 3, leg(1))
    s.box(108, 40, 3, 2, 3, lambda *a: hoof)
    save(s, "zebra", 64)


def giraffe():
    line, patch, deep, horn = (232, 206, 152), (176, 104, 48), (136, 76, 36), (60, 42, 34)
    rnd = random.Random(8)

    def patches(w, h, gap):
        """Uneven tiles with pale seams, found by which of a set of points is nearest."""
        points = [(cx + rnd.uniform(-1.1, 1.1), cy + rnd.uniform(-1.1, 1.1))
                  for cy in range(-gap, h + gap, gap) for cx in range(-gap, w + gap, gap)]

        def at(x, y):
            near = sorted((math.dist((x, y), p), i) for i, p in enumerate(points))[:2]
            if near[1][0] - near[0][0] < 0.95:
                return line
            return mix(patch, deep, 0.6 if near[0][0] < 1.2 else 0.3 * (near[0][1] % 3))
        return at

    big, small = patches(80, 40, 5), patches(60, 50, 4)

    def body(face, x, y, fw, fh):
        if face == "down":
            return line
        if face not in ("up",) and y >= fh - 2:
            return line
        return big(x + {"left": 0, "right": 7, "up": 30, "front": 50, "back": 60}[face], y)

    def neck(face, x, y, fw, fh):
        return small(x + {"left": 0, "right": 9, "front": 20, "back": 30}.get(face, 40), y)

    def head(face, x, y, fw, fh):
        found = eye(face, x, y, fw, 1, 2)
        if found:
            return found
        if face in SIDES and y == 1 and ahead(face, x, fw) in (1, 2):
            return horn
        return mix(patch, line, 0.35) if face == "up" else mix(line, patch, 0.25 if y < 2 else 0.08)

    def nose(face, x, y, fw, fh):
        if face == "front":
            return mix(horn, line, 0.35) if y == 1 and x in (1, fw - 2) else mix(line, WHITE, 0.3)
        a = ahead(face, x, fw) if face in SIDES else 9
        return mix((150, 116, 92), line, 0.3) if a < 2 or face == "up" and y > fh - 3 else line

    def leg(face, x, y, fw, fh):
        if face == "down" or y >= fh - 2:
            return (74, 56, 46)
        return small(x + 12, y) if y < 12 else mix(line, WHITE, 0.15)

    s = Sheet(22, grain=0.05)
    s.box(0, 0, 11, 12, 20, body)
    s.box(62, 0, 5, 33, 6, neck)
    s.box(84, 0, 1, 31, 2, lambda face, x, y, fw, fh: (126, 66, 34) if y % 3 else (98, 50, 28))
    s.box(90, 0, 6, 6, 7, head)
    s.box(90, 13, 4, 4, 6, nose)
    s.box(110, 13, 1, 4, 1, lambda *a: patch)
    s.box(114, 13, 2, 2, 2, lambda *a: horn)
    s.box(110, 18, 5, 2, 1, lambda *a: line)
    s.box(90, 23, 1, 10, 1, lambda *a: line)
    s.box(94, 23, 2, 6, 2, lambda *a: horn)
    s.box(0, 32, 4, 26, 4, leg)
    save(s, "giraffe", 64)


def rhino():
    steps = tones((92, 85, 81), (146, 138, 130), (184, 174, 160))
    mud = (142, 116, 88)

    def hide(start=0, span=15):
        skin = coat(steps, 23, 0.9, -1.3, start, span, 0.45, belly=steps[1])

        def paint(face, x, y, fw, fh):
            # Dried mud up to where it wallowed.
            wallow = start + y > span * 0.62 + 2 * chance(x // 3, 9) and face not in ("up", "down")
            colour = skin(face, x // 2, y, fw, fh)
            return mix(colour, mud, 0.35) if wallow else colour
        return paint

    def armour(face, x, y, fw, fh):
        # The fold behind the shoulder.
        if face in SIDES and ahead(face, x, fw) == fw - 1:
            return steps[0]
        return hide()(face, x, y, fw, fh)

    def rump(face, x, y, fw, fh):
        return steps[0] if face in SIDES and ahead(face, x, fw) == 2 and y > 1 else hide()(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 3 and a in (1, 2):
            return PUPIL if a == 1 else EYE_LIGHT
        if face in SIDES and (y == 2 and a < 4 or y == 4 and a in (1, 2)):
            return steps[0] if y == 2 else steps[1]
        return hide(0, 10)(face, x, y, fw, fh)

    def snout(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 2 and a == 1:
            return (52, 46, 45)
        if y == 5 and (face in SIDES and a < 5 or face == "front"):
            return steps[0]
        return steps[3] if y < 2 else steps[1] if y == fh - 1 or face == "down" else steps[2]

    def horn(low, high):
        def paint(face, x, y, fw, fh):
            t = y / max(1, fh - 1) if face not in ("up", "down") else 0
            return mix(mix((104, 90, 76), (212, 200, 170), high), mix((104, 90, 76), (212, 200, 170), low), t)
        return paint

    def leg(start):
        skin = coat(steps, 24, 0, -1.4, start, 11, 0.5, belly=steps[0])
        return lambda f, x, y, w, h: mix(skin(f, x // 2, y, w, h), mud, 0.2)

    def foot(face, x, y, fw, fh):
        return (196, 184, 158) if face == "front" and x % 2 == 0 else steps[0]

    s = Sheet(23, even=True)
    s.box(0, 0, 15, 14, 20, hide())
    s.box(44, 34, 16, 13, 8, armour)
    s.box(0, 69, 12, 2, 16, lambda *a: mix(steps[1], mud, 0.35))
    s.box(70, 0, 12, 6, 13, hide())
    s.box(0, 34, 14, 13, 8, rump)
    s.box(92, 19, 8, 8, 9, head)
    s.box(92, 36, 7, 7, 7, snout)
    s.box(0, 55, 3, 4, 4, horn(0, 0.35))
    s.box(14, 55, 2, 5, 3, horn(0.35, 0.75))
    s.box(24, 55, 1, 4, 2, horn(0.75, 1))
    s.box(30, 55, 2, 4, 3, horn(0.1, 0.8))
    s.box(40, 55, 2, 4, 1, lambda f, x, y, w, h: (168, 126, 116) if f == "front" and y else steps[1])
    s.box(46, 55, 1, 8, 1, lambda *a: steps[1])
    s.box(50, 55, 2, 3, 2, lambda *a: BLACK)
    s.box(58, 55, 6, 8, 6, leg(0))
    s.box(82, 55, 5, 5, 5, leg(6))
    s.box(102, 55, 6, 2, 6, foot)
    save(s, "rhino", 88)


def bison(name, wool, hide, horn=(196, 184, 156), calf=False):
    """wool in front and on the head, hide behind and on the hind legs. Each is dark, middle and light."""
    front, back = tones(*wool), tones(*hide)
    hoof = mix(front[0], BLACK, 0.5)

    def woolly(start, span, seed=61):
        """Tufts in staggered rows, lighter along the hump."""
        def paint(face, x, y, fw, fh):
            if face == "down":
                return front[0]
            row = (y + x // 3 % 2) // 3
            tuft = chance(x // 3, row, seed, len(face))
            down = 0 if face == "up" else (start + y) / span
            tone = 3.4 - 2.7 * down + (tuft - 0.5) * 1.3 - (0.6 if (y + x // 3 % 2) % 3 == 2 and tuft > 0.35 else 0)
            return front[max(0, min(4, round(tone)))]
        return paint

    def shoulders(face, x, y, fw, fh):
        # The wool ends in a ragged edge halfway along.
        if face in SIDES and ahead(face, x, fw) > fw - 3 + chance(y // 2, 5) * 3 and y > 3:
            return back[2]
        return woolly(0, 18)(face, x, y, fw, fh)

    rear = coat(back, 62, 0.6, -1.1, 0, 12, 0.5, belly=back[1])

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 4 and a in (1, 2):
            return PUPIL if a == 1 else EYE_LIGHT
        return woolly(5, 17, 63)(face, x, y, fw, fh)

    def muzzle(face, x, y, fw, fh):
        # Low and soft: two dark dots higher up look like eyes.
        if face == "front" and y == 2 and x in (1, fw - 2):
            return mix(front[0], BLACK, 0.7)
        return mix(front[0], BLACK, 0.45 if y < 2 or face == "up" else 0.2)

    def leg(steps, start):
        skin = coat(steps, 64, -0.2, -1.3, start, 14, 0.4, belly=hoof)
        return lambda f, x, y, w, h: hoof if y > 9 and f != "up" else skin(f, x, y, w, h)

    def chaps(face, x, y, fw, fh):
        # Long hair hangs down unevenly.
        if face not in ("up", "down") and y >= fh - 1 - (chance(x, 9, len(face)) > 0.5):
            return None
        return None if face == "down" else woolly(9, 17, 65)(face, x, y, fw, fh)

    def beard(face, x, y, fw, fh):
        if face not in ("up", "down") and y >= fh - 2 + (x % 2):
            return None
        return None if face == "down" else front[0] if (x + y) % 3 else front[1]

    def tip(face, x, y, fw, fh):
        return mix(horn, BLACK, 0.75 if y == 0 or face == "up" else 0.25)

    s = Sheet(61, even=True)
    s.box(0, 0, 14, 18, 12, shoulders)
    s.box(52, 0, 12, 12, 12, rear)
    s.box(52, 24, 10, 3, 10, woolly(-2, 18))
    s.box(0, 30, 8, 9, 8, head)
    s.box(12, 48, 6, 4, 3, muzzle)
    s.box(32, 37, 9, 4, 5, woolly(2 if calf else 7, 18, 66))
    s.box(32, 46, 4, 5, 3, (lambda *a: None) if calf else beard)
    s.box(46, 46, 3, 2, 2, (lambda *a: None) if calf else lambda *a: mix(horn, BLACK, 0.45))
    s.box(46, 50, 2, 3, 2, (lambda *a: None) if calf else tip)
    s.box(46, 55, 3, 2, 1, lambda f, x, y, w, h: (150, 112, 100) if f == "front" and 0 < x < w - 1 else front[1])
    s.box(0, 48, 1, 7, 1, lambda *a: back[1])
    s.box(4, 48, 2, 3, 2, lambda *a: front[0])
    s.box(64, 37, 4, 12, 4, leg(front, 2))
    s.box(80, 37, 4, 12, 4, leg(back, 2))
    s.box(96, 37, 5, 6, 5, (lambda *a: None) if calf else chaps)
    save(s, name, 64)


def gazelle(name, shades, band):
    steps = tones(*shades)
    white = (240, 234, 220)

    def body(face, x, y, fw, fh):
        if face == "down":
            return white
        if face == "up":
            return steps[1] if x in (fw // 2, (fw - 1) // 2) else steps[2]
        if face == "back":
            # A white seat between two dark lines.
            return band if x in (0, fw - 1) and y < 5 else white
        if y >= 5 or face == "front" and y > 2 and 0 < x < fw - 1:
            return white
        return band if y == 4 else steps[3] if y == 3 else steps[2]

    def neck(face, x, y, fw, fh):
        if face in ("up", "down"):
            return steps[2]
        return white if face == "front" and 0 < x < fw - 1 else steps[1] if face == "back" and 0 < x < fw - 1 else steps[2]

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 1 and a in (1, 2):
                return PUPIL if a == 1 else (112, 76, 50)
            if y == 2 and a < 3:
                return band
            return white if y == 3 or y == 0 and a in (1, 2) else steps[2]
        if face == "down":
            return white
        return steps[1] if 0 < x < fw - 1 else steps[2]

    def muzzle(face, x, y, fw, fh):
        nose = (40, 33, 34)
        if face == "front":
            return nose if y == 0 or y == 1 and x == 1 else white
        if face == "up":
            return nose if y == fh - 1 else steps[1] if x == 1 else white
        if face == "down":
            return white
        return band if y == 1 and ahead(face, x, fw) > 0 else white

    def ear(face, x, y, fw, fh):
        if face in ("front", "back"):
            if y == 0 and x == (1 if face == "front" else 0):
                return steps[1]
            return steps[0] if y == 0 else (226, 196, 172) if face == "front" and x == 1 else steps[2]
        return steps[1]

    def horn(top):
        return lambda f, x, y, w, h: (52, 44, 42) if top and y < 3 or y % 2 else (92, 78, 68)

    def leg(face, x, y, fw, fh):
        if face == "down" or face != "up" and y == fh - 1:
            return (48, 41, 41)
        return white if face == "back" and y < 5 else steps[3] if y > 3 and face != "up" else steps[2]

    def thigh(face, x, y, fw, fh):
        return white if face == "back" else steps[1] if y == fh - 1 and face != "up" else steps[2]

    s = Sheet(41, even=True)
    s.box(0, 0, 6, 7, 7, body)
    s.box(26, 0, 5, 6, 8, body)
    s.box(52, 0, 3, 10, 4, neck)
    s.box(52, 14, 4, 5, 4, neck)
    s.box(66, 0, 4, 4, 5, head)
    s.box(84, 0, 3, 3, 3, muzzle)
    s.box(98, 0, 2, 4, 1, ear)
    s.box(106, 0, 1, 4, 1, horn(False))
    s.box(110, 0, 1, 4, 1, horn(True))
    s.box(114, 0, 1, 4, 1, lambda f, x, y, w, h: steps[1] if y == 0 else (46, 38, 38))
    s.box(0, 16, 2, 12, 2, leg)
    s.box(8, 16, 3, 8, 4, thigh)
    s.box(22, 16, 2, 8, 2, leg)
    save(s, name, 32)


def warthog(name, shades, hair, seed, piglet=False):
    dark, base, light = shades
    steps = tones(*shades)
    skin = coat(steps, seed, 0.6, -1.3, tufts=0.5, belly=steps[1])
    face_skin = coat(steps, seed + 1, 0.6, -0.5, tufts=0.4, belly=steps[1])
    whiskers = (222, 210, 190)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 1 and a in (1, 2):
                return PUPIL if a == 1 else (188, 156, 120)
            if y == 2 and a in (1, 2):
                return steps[0]
            if y >= fh - 2 and a > 1:
                # Pale bristles along the jaw.
                return whiskers if y == fh - 1 or chance(a, seed) > 0.4 else steps[2]
        return face_skin(face, x, y, fw, fh)

    def snout(face, x, y, fw, fh):
        disc = mix((150, 108, 98), base, 0.25)
        if face == "front":
            return (62, 42, 42) if y == 1 and x in (1, fw - 2) else mix(disc, dark, 0.35) if y == fh - 1 else disc
        if face in SIDES and ahead(face, x, fw) == 0:
            return mix(disc, dark, 0.25)
        return steps[3] if face == "up" and 0 < x < fw - 1 else steps[1] if face == "down" or y == fh - 1 else steps[2]

    def mane(face, x, y, fw, fh):
        along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face in ("up", "down") else 0
        # The hair hangs in locks of different length.
        if face in SIDES and y == 1 and chance(along // 2, seed, 3) > 0.55:
            return None
        lock = chance(along // 2, x if face == "up" else 9, seed)
        return hair[2] if lock > 0.7 else hair[0] if lock < 0.3 else hair[1]

    def ear(face, x, y, fw, fh):
        if face in ("front", "back") and y == 0 and x == (1 if face == "front" else 0):
            return steps[1]
        return mix(base, (170, 118, 104), 0.6) if face == "front" and y else steps[1]

    leg_skin = coat(steps, seed + 2, 0, -1.4, tufts=0.4)

    def leg(face, x, y, fw, fh):
        return (44, 37, 36) if face == "down" or face != "up" and y == fh - 1 else leg_skin(face, x, y, fw, fh)

    ivory = lambda f, x, y, w, h: None if piglet else (240, 230, 206) if y == 0 else (212, 194, 158)
    s = Sheet(seed, even=True)
    s.box(0, 0, 8, 9, 8, skin)
    s.box(32, 0, 7, 8, 8, skin)
    s.box(62, 0, 3, 2, 14, mane)
    s.box(0, 20, 7, 7, 6, head)
    s.box(28, 20, 5, 4, 6, snout)
    s.box(52, 20, 1, 2, 2, lambda f, x, y, w, h: steps[3] if f == "up" else steps[1])
    s.box(60, 20, 2, 1, 1, ivory)
    s.box(68, 20, 1, 3, 1, ivory)
    s.box(74, 20, 2, 3, 1, ear)
    s.box(82, 20, 1, 6, 1, lambda f, x, y, w, h: steps[1])
    s.box(88, 20, 2, 3, 1, lambda f, x, y, w, h: hair[1] if y < 2 else hair[0])
    s.box(96, 20, 3, 8, 3, leg)
    s.box(108, 20, 3, 9, 3, leg)
    save(s, name, 36)


def hyena():
    steps = tones((128, 100, 68), (182, 150, 104), (210, 182, 134))
    pale, spot, dark = (218, 196, 154), (84, 61, 45), (52, 42, 38)

    def fur(start=0, span=10, spots=0.3):
        skin = coat(steps, 24, 0.4, -0.3, start, span, 0.6, belly=pale)

        def paint(face, x, y, fw, fh):
            # Round spots in staggered rows, thinning out towards the belly.
            if face not in ("down", "front") and (face == "up" or 0 < y < fh - 1):
                row = y // 3
                cell = (x + row % 2 * 2) // 4
                at = (x + row % 2 * 2) % 4
                big = chance(cell, row, start, len(face), 5)
                if big < spots * 2.4 and at in (1, 2) and y % 3 in ((0, 1) if big < spots else (1,)):
                    return spot if big < spots or at == 1 else skin(face, x, y, fw, fh)
            return skin(face, x, y, fw, fh)
        return paint

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        out = min(x, fw - 1 - x)
        if face == "front":
            # Above the muzzle, which hides everything lower down.
            if y == 1 and out in (0, 1):
                return PUPIL if out == 1 else EYE_LIGHT
            return mix(steps[1], dark, 0.45) if y > 1 and out > 0 or y == 0 and out < 2 else steps[2]
        if face in SIDES:
            return mix(steps[1], dark, 0.35) if a < 2 and y > 1 else steps[1] if y == 0 else steps[2]
        return pale if face == "down" else steps[1] if x % 3 == 0 else steps[2]

    def muzzle(face, x, y, fw, fh):
        if face == "front" and y == 0 or face == "up" and y == fh - 1:
            return (28, 24, 25)
        return dark if face in ("front", "down") or y == fh - 1 else mix(dark, steps[1], 0.4 if y else 0.6)

    def ear(face, x, y, fw, fh):
        if y == 0 and (face == "up" and x in (0, fw - 1) or face not in ("up", "down") and (fw == 1 or x in (0, fw - 1))):
            return steps[1]
        return (196, 152, 130) if face == "front" and x == 1 and y else mix(steps[0], dark, 0.35)

    def ridge(face, x, y, fw, fh):
        along = ahead(face, x, fw) if face in SIDES else fh - 1 - y
        return mix(dark, steps[1], 0.35 if along % 3 == 0 else 0.1)

    leg_fur = fur(0, 14, 0.22)

    def leg(face, x, y, fw, fh):
        return mix(dark, steps[1], 0.25) if y > fh - 4 else leg_fur(face, x, y, fw, fh)

    s = Sheet(24, even=True)
    s.box(0, 0, 8, 10, 9, fur())
    s.box(34, 0, 7, 7, 8, fur(1))
    s.box(64, 0, 2, 2, 10, ridge)
    s.box(88, 0, 6, 7, 8, fur(0, 10, 0.12))
    s.box(66, 15, 2, 2, 7, ridge)
    s.box(0, 19, 7, 6, 6, head)
    s.box(26, 19, 4, 4, 4, muzzle)
    s.box(42, 19, 3, 3, 1, ear)
    s.box(50, 19, 3, 1, 5, lambda face, *a: (168, 84, 80) if face == "up" else dark)
    s.box(84, 15, 2, 4, 2, lambda *a: steps[1])
    s.box(92, 15, 3, 5, 3, lambda f, x, y, w, h: steps[0] if y == 0 else mix(dark, steps[0], 0.25 if x % 2 else 0))
    s.box(0, 31, 3, 13, 3, leg)
    s.box(28, 31, 3, 8, 5, fur(1, 12))
    s.box(44, 31, 2, 7, 3, leg)
    save(s, "hyena", 48)


if __name__ == "__main__":
    elephant("elephant", ((92, 85, 84), (140, 132, 128), (178, 166, 154)), 31)
    elephant("elephant_matriarch", ((82, 74, 71), (126, 116, 109), (168, 150, 130)), 32)
    lion("lion", ((162, 116, 64), (206, 160, 92), (228, 188, 120)), (238, 216, 172), ((62, 38, 27), (128, 76, 36), (186, 122, 54)), 33)
    lion("lioness", ((166, 124, 74), (208, 168, 106), (230, 196, 136)), (240, 222, 184), ((166, 124, 74), (208, 168, 106), (230, 196, 136)), 34)
    zebra()
    giraffe()
    rhino()
    hyena()
    bison("bison", ((58, 40, 31), (100, 70, 49), (140, 102, 70)), ((98, 68, 44), (146, 104, 67), (174, 131, 89)))
    bison("bison_dark", ((42, 32, 29), (74, 54, 45), (106, 80, 64)), ((68, 49, 38), (108, 78, 57), (134, 103, 76)))
    bison("bison_white", ((166, 154, 138), (212, 203, 188), (238, 232, 220)), ((178, 166, 148), (222, 213, 198), (240, 235, 225)), (120, 108, 92))
    bison("bison_calf", ((122, 72, 40), (172, 108, 62), (204, 142, 88)), ((130, 80, 46), (182, 118, 70), (210, 150, 96)), calf=True)
    gazelle("gazelle", ((160, 104, 58), (202, 144, 86), (222, 172, 114)), (50, 38, 36))
    gazelle("gazelle_fawn", ((166, 116, 72), (206, 156, 104), (224, 182, 130)), (134, 94, 64))
    warthog("warthog", ((88, 72, 64), (130, 110, 96), (158, 138, 120)), ((66, 42, 32), (100, 64, 44), (134, 90, 60)), 42)
    warthog("warthog_piglet", ((112, 82, 68), (156, 122, 102), (182, 148, 124)), ((66, 42, 32), (100, 64, 44), (134, 90, 60)), 43, piglet=True)

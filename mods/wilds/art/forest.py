"""Textures of the forest and mountain animals. Run from mods/wilds: python art/forest.py"""
import math
from PIL import Image
import item_icons
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, TEXTURES, ahead, chance, coat, mix, tones
from savanna import BLACK, SIDES, WHITE, cloth, leather, save

HORN = (206, 190, 160)
EYE_WHITE = (228, 220, 204)


def plain(colour):
    return lambda *a: colour


def bear(name, shades, muzzle, seed, ears=None, crest=None, legs=None, brow=None):
    """Soft and plain, as the game paints its own bear: light in the middle of each side, darker in wide steps to the edges.
    crest is (rows, colour) of a mark on the chest, legs a darker coat below."""
    dark, base, light = shades
    steps = tones(*shades)

    def fur(start, span, below=steps):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return steps[1]
            if face == "up":
                edge = min(x, fw - 1 - x)
                return steps[3] if edge > 2 + chance(y // 2, seed, x > fw // 2) * 2 else steps[2]
            # How far down the whole animal, in steps that wander a little every few pixels.
            down = (start + y + chance(x // 2, seed, len(face)) * 1.8) / span
            edge = min(x, fw - 1 - x) < 1 + int(chance(y // 2, seed, 5) * 2)
            tone = 4 if down < 0.22 else 3 if down < 0.45 else 2 if down < 0.7 else 1
            return (below if down > 0.6 else steps)[max(0, tone - edge)]
        return paint

    low = tones(*legs) if legs else steps

    def head(face, x, y, fw, fh):
        side = min(x, fw - 1 - x)
        if face == "front":
            if y == 3 and side == 1:
                return PUPIL
            if y == 3 and side == 0:
                return mix(muzzle, WHITE, 0.35)
            if y == 2 and side in (0, 1):
                return brow or steps[1]
            if y > 2 and side > 1 or y > 4 and side > 0:
                return mix(base, muzzle, 0.6)
            return steps[3]
        if face in SIDES and y > 4:
            return steps[1] if ahead(face, x, fw) > 3 else steps[2]
        return steps[1] if face == "down" else steps[3] if face == "up" or ahead(face, x, fw) < 5 else steps[2]

    def snout(face, x, y, fw, fh):
        if face == "front" and 0 < x < fw - 1 and y == 0 or face == "up" and y == fh - 1 and 0 < x < fw - 1 or face == "front" and x == fw // 2:
            return (34, 29, 31)
        return mix(muzzle, base, 0.35) if face == "up" else muzzle

    def ear(face, x, y, fw, fh):
        # Whole on every side: a corner left open shows the inside of the box.
        if face == "front" and x == 1 and y:
            return ears or steps[1]
        return steps[1] if y == fh - 1 or face in SIDES else steps[3] if face == "up" or y == 0 else steps[2]

    def chest(face, x, y, fw, fh):
        if crest and face == "front":
            rows, colour = crest
            if y < len(rows) and rows[y][x] != ".":
                return colour
        return fur(0, 20)(face, x, y, fw, fh)

    def leg(face, x, y, fw, fh):
        if face == "down":
            return low[0]
        return fur(11, 20, low)(face, x, y, fw, fh)

    s = Sheet(seed, even=True)
    s.box(0, 0, 14, 11, 14, fur(0, 20))
    s.box(56, 0, 13, 11, 12, chest)
    s.box(0, 25, 7, 7, 7, head)
    s.box(28, 25, 5, 2, 4, snout)
    s.box(28, 31, 5, 1, 4, lambda face, *a: (150, 74, 68) if face == "up" else mix(muzzle, dark, 0.25))
    s.box(106, 0, 3, 3, 1, ear)
    s.box(106, 4, 3, 3, 1, lambda *a: steps[2])
    s.box(56, 25, 5, 10, 6, leg)
    s.box(78, 25, 5, 10, 8, leg)
    save(s, name, 64)


def bear_armor():
    """Dark plates over red-brown leather, each with a bright upper edge and rivets, and pale spikes."""
    dark, plate, edge, bright = (46, 47, 54), (76, 78, 87), (112, 115, 125), (158, 162, 172)
    strap, stitch = (92, 50, 34), (134, 82, 52)

    def plates(wide):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return dark
            if face == "up":
                return edge if y % wide == 0 else dark if y % wide == wide - 1 else plate
            if y >= fh - 1:
                return stitch if x % 2 else strap
            if y == fh - 2:
                return strap
            along = x % wide if face in SIDES else 1
            if y == 0:
                return edge
            return bright if y == 2 and along == wide // 2 else dark if along == wide - 1 else plate
        return paint

    def spike(face, x, y, fw, fh):
        return bright if face in ("up", "front") or x == 0 else edge

    s = Sheet(47, even=True)
    s.box(0, 0, 14, 6, 14, plates(5))
    s.box(56, 0, 13, 8, 12, plates(4))
    s.box(0, 20, 7, 2, 7, lambda face, x, y, fw, fh: strap if y == fh - 1 and face != "up" else edge if x == fw // 2 else plate)
    s.box(28, 20, 5, 4, 6, lambda face, x, y, fw, fh: edge if y == 0 else strap if y == fh - 1 else plate)
    s.box(50, 20, 2, 2, 2, spike)
    s.box(58, 20, 1, 2, 1, lambda face, x, y, fw, fh: (214, 217, 222) if y == 0 else bright)
    save(s, "bear_armor", 64)

    look = dict(w=(214, 217, 222), l=bright, e=edge, p=plate, d=dark, s=strap, t=stitch)
    item_icons.letters(item_icons.BEAR_ARMOR, look).save(TEXTURES / "item/bear_armor.png")


# On the chest, below the head: the crescent of the moon bear and the rising sun of the sun bear.
MOON = (".............",) * 3 + ("#...........#", "##.........##", "##.........##", ".##.......##.", ".###.....###.", "..#########..", "...#######...", ".....###.....")
SUN = (".............",) * 4 + ("##.........##", "###.......###", "###.......###", "####.....####", ".###########.", "..#########..", "....#####....")


def deer(name, shades, belly, seed, spotted=False):
    dark, base, light = shades
    steps = tones(*shades)
    white = mix(belly, WHITE, 0.6)

    def body(start):
        fur = coat(steps, seed, 0.6, -0.6, span=9, belly=belly, back=mix(dark, base, 0.35))

        def paint(face, x, y, fw, fh):
            # The flank pales towards the belly in two ragged steps.
            if face in SIDES or face == "front":
                rise = y + (chance(ahead(face, x, fw) + start, seed, 9) > 0.55)
                if rise >= fh - 1:
                    return mix(belly, base, 0.25 if y == fh - 1 else 0.5)
                if rise == fh - 2:
                    return mix(base, belly, 0.28)
            if face == "back":
                return white if 1 <= x < fw - 1 and y else steps[1]
            if spotted and face in SIDES and y in (1, 3, 5) and (ahead(face, x, fw) + start + y) % 3 == 0 and y < fh - 2:
                return white
            if spotted and face == "up" and x in (1, fw - 2) and (fh - 1 - y + start) % 3 == 1:
                return white
            return fur(face, x, y, fw, fh)
        return paint

    neck_fur = coat(steps, seed + 1, 0.4, -0.2)

    def neck(face, x, y, fw, fh):
        if face == "front" and y < 3 and 0 < x < fw - 1:
            return white
        return steps[1] if face == "back" and 0 < x < fw - 1 else neck_fur(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 2 and a in (1, 2):
                return PUPIL if a == 1 else (104, 72, 52)
            if y in (1, 3) and a in (1, 2) or y == 2 and a == 0:
                return mix(belly, base, 0.2)
            return steps[1] if y == 0 else steps[2]
        if face == "down":
            return white
        if face == "front":
            return steps[1] if y < 2 and 0 < x < fw - 1 else steps[2]
        return steps[1] if 0 < x < fw - 1 else steps[2]

    def muzzle(face, x, y, fw, fh):
        nose = (38, 32, 34)
        if face == "front":
            return nose if y == 0 or y == 1 and x == 1 else white
        if face == "up":
            return nose if y == fh - 1 else steps[1]
        a = ahead(face, x, fw)
        if face == "down" or a == 1 or y == fh - 1:
            return white
        return nose if a == 0 and y == 0 else steps[1] if y == 0 else steps[2]

    def ear(face, x, y, fw, fh):
        if face in ("front", "back"):
            return steps[0] if y == 0 else mix(belly, (206, 158, 144), 0.45) if face == "front" and x == 1 else steps[2]
        return steps[1]

    def tail(face, x, y, fw, fh):
        # White beneath: it shows when the tail goes up.
        return white if face == "front" or face in SIDES or y == fh - 1 else steps[1] if x == 1 else steps[2]

    hoof = (46, 38, 37)
    shin = mix(dark, base, 0.35)

    def leg(top):
        """From the knee down: dark in front, pale behind, a light band above the hoof. top is how far down it starts."""
        def paint(face, x, y, fw, fh):
            if face == "down" or y >= fh - 2 and face != "up":
                return mix(hoof, base, 0.2) if y == fh - 2 and face != "down" else hoof
            if y == fh - 3 and face != "up":
                return mix(belly, base, 0.35)
            if face == "back":
                return mix(base, belly, 0.55)
            if face == "front":
                return shin if y else steps[1]
            front = ahead(face, x, fw) == 0
            if y == 0:
                return steps[2]
            return mix(steps[1], shin, 0.6) if front else mix(base, belly, 0.18 if (y + top) % 3 else 0.05)
        return paint

    def upper(rows):
        """Shoulder or thigh: lit on the round of the muscle, darker along its edges and where the leg narrows."""
        def paint(face, x, y, fw, fh):
            if face == "down":
                return mix(belly, base, 0.4)
            if face == "back":
                return mix(base, belly, 0.6) if 0 < x < fw - 1 else mix(base, belly, 0.3)
            if face == "front":
                return steps[1] if y == fh - 1 else steps[2]
            if face == "up":
                return steps[2]
            a = ahead(face, x, fw)
            if y >= fh - 1:
                return steps[1] if a < fw - 1 else mix(base, belly, 0.3)
            round_ = abs(a - (fw - 1) / 2) / fw + abs(y - rows) / fh
            tone = 3 if round_ < 0.3 else 2
            if a == 0 and y > 1:
                tone = 1
            return steps[tone]
        return paint

    def shank(face, x, y, fw, fh):
        if face == "back":
            return mix(base, belly, 0.55)
        if face in SIDES:
            a = ahead(face, x, fw)
            return steps[1] if a == 0 else mix(base, belly, 0.3) if a == fw - 1 else steps[2]
        return steps[1]

    def antler(face, x, y, fw, fh):
        return mix(HORN, (122, 96, 68), 0.75 * y / max(1, fh - 1) if fh > 1 else 0.2)

    s = Sheet(seed, even=True)
    s.box(0, 0, 7, 8, 8, body(0))
    s.box(30, 0, 6, 7, 9, body(8))
    s.box(60, 0, 4, 11, 5, neck)
    s.box(60, 16, 5, 6, 5, neck_fur)
    s.box(78, 0, 5, 5, 6, head)
    s.box(100, 0, 3, 3, 4, muzzle)
    s.box(100, 7, 3, 4, 1, ear)
    s.box(108, 7, 3, 5, 1, tail)
    s.box(82, 13, 3, 5, 3, upper(1))
    s.box(0, 17, 2, 9, 2, leg(0))
    s.box(96, 13, 3, 7, 5, upper(2))
    s.box(82, 22, 2, 4, 3, shank)
    s.box(22, 17, 2, 7, 2, leg(1))
    s.box(30, 17, 1, 6, 1, antler)
    s.box(34, 17, 1, 1, 4, antler)
    s.box(44, 17, 1, 1, 3, antler)
    save(s, name, 32)


def boar(name, shades, pale, seed, striped=False):
    dark, base, light = shades
    steps = tones(*shades)
    plain_fur = coat(steps, seed, 0.9, -1.5, belly=dark, back=dark)
    young_fur = coat(steps, seed, 0.3, -0.8, belly=pale)

    def fur(face, x, y, fw, fh):
        if striped and (face in SIDES and y < 7 or face == "up"):
            line = y if face != "up" else abs(2 * x - fw + 1) // 2
            broken = chance(ahead(face, x, fw) // 2, y, seed) > 0.85
            return pale if line % 3 == 1 and not broken else steps[1] if line % 3 == 2 else steps[2]
        return (young_fur if striped else plain_fur)(face, x, y, fw, fh)

    face_fur = coat(steps, seed + 1, 0.5, -0.8, belly=dark)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 2 and a in (1, 2):
            return PUPIL if a == 1 else (196, 160, 118)
        if face in SIDES and y > 3 and a < 4 - (y == 4):
            return mix(base, pale, 0.55)
        return face_fur(face, x, y, fw, fh)

    def snout(face, x, y, fw, fh):
        disc = (164, 112, 102)
        if face == "front":
            return (74, 44, 44) if y == 1 and x in (0, fw - 1) else mix(disc, dark, 0.25) if y == fh - 1 else disc
        if face in SIDES and ahead(face, x, fw) == 0:
            return mix(disc, dark, 0.2)
        return steps[1] if face == "up" else dark if face == "down" else mix(base, pale, 0.3) if y > 1 else steps[2]

    def ear(face, x, y, fw, fh):
        if face in ("front", "back") and y == 0 and x == (1 if face == "front" else 0):
            return steps[1]
        return mix(base, (164, 112, 100), 0.6) if face == "front" and y == 2 else steps[1]

    def mane(face, x, y, fw, fh):
        # Bristles with pale tips, in tufts. Without holes, or it looks like a comb.
        along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face == "up" else 0
        pale_tip = (face == "up" or y == 0) and chance(along // 2, seed) > 0.35
        return mix(dark, pale, 0.45) if pale_tip else mix(dark, pale, 0.12) if along % 3 == 0 else dark

    leg_fur = coat(steps, seed + 2, -0.4, -1.8)

    def leg(face, x, y, fw, fh):
        return (40, 34, 34) if face == "down" or face != "up" and y == fh - 1 else leg_fur(face, x, y, fw, fh)

    s = Sheet(seed, even=True)
    s.box(0, 0, 8, 11, 8, fur)
    s.box(32, 0, 7, 8, 8, fur)
    s.box(62, 0, 2, 3, 13, mane)
    s.box(0, 19, 6, 7, 7, head)
    s.box(26, 19, 4, 4, 5, snout)
    s.box(44, 19, 2, 3, 1, ear)
    s.box(50, 19, 1, 3, 1, lambda f, x, y, w, h: None if striped else (236, 226, 202) if y < 2 else (190, 170, 134))
    s.box(54, 19, 1, 5, 1, lambda f, x, y, w, h: dark if y > 2 else steps[1])
    s.box(58, 19, 3, 8, 3, leg)
    s.box(70, 19, 3, 9, 3, leg)
    save(s, name, 36)


def moose(name, shades, pale, seed):
    dark, base, light = shades
    steps = tones(*shades)
    hide = coat(steps, seed, 1.0, -1.4, belly=dark)
    hump = coat(steps, seed, 1.9, -1.4, belly=dark)
    face_fur = coat(steps, seed + 1, 0.8, -0.6, belly=dark)
    nostril = (38, 32, 32)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 2 and a in (1, 2):
            return PUPIL if a == 1 else mix(pale, WHITE, 0.25)
        if face in SIDES and y == 1 and a in (1, 2):
            return steps[0]
        return face_fur(face, x, y, fw, fh)

    def nose(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        lip = mix(base, pale, 0.6)
        if face == "front":
            return nostril if y == 2 and x in (0, fw - 1) else mix(lip, dark, 0.5) if y == 4 else lip
        if face in SIDES:
            if y == 4 and a < 5:
                return dark
            return nostril if a == 0 and y == 2 else lip if a < 3 else face_fur(face, x, y, fw, fh)
        return lip if face == "down" or y >= fh - 3 else steps[2]

    def ear(face, x, y, fw, fh):
        tip = x if face == "front" else fw - 1 - x
        if face in ("front", "back") and tip == 0 and y != 1:
            return steps[1]
        return mix(pale, base, 0.3) if face == "front" and y == 1 and tip else steps[2]

    def leg(face, x, y, fw, fh):
        if face == "down" or face != "up" and y >= fh - 2:
            return (44, 38, 38)
        return mix(pale, base, 0.55 if y == 0 else 0.15 if chance(x, y // 3, seed) > 0.4 else 0.3)

    def palm(face, x, y, fw, fh):
        if face not in ("up", "down"):
            return mix(HORN, (128, 98, 66), 0.4)
        return mix(HORN, (128, 98, 66), 0.4 if (y + x // 2) % 4 == 0 else 0.12)

    s = Sheet(seed, even=True)
    s.box(0, 0, 11, 13, 15, hide)
    s.box(0, 28, 12, 15, 12, hump)
    s.box(116, 0, 3, 4, 1, plain(steps[1]))
    s.box(52, 0, 7, 9, 11, hump)
    s.box(88, 0, 6, 7, 8, head)
    s.box(52, 20, 5, 6, 7, nose)
    s.box(76, 20, 2, 6, 2, lambda f, x, y, w, h: None if y == h - 1 and x == 0 and f != "down" else steps[0])
    s.box(108, 20, 5, 3, 1, ear)
    s.box(84, 20, 5, 2, 2, plain(mix(HORN, (112, 84, 56), 0.6)))
    s.box(84, 24, 5, 1, 11, palm)
    s.box(98, 15, 3, 1, 4, palm)
    s.box(112, 15, 2, 1, 3, plain(mix(HORN, WHITE, 0.15)))
    s.box(98, 20, 3, 1, 2, plain(mix(HORN, WHITE, 0.25)))
    s.box(48, 36, 4, 9, 4, coat(steps, seed + 2, 0, -1.4))
    s.box(64, 36, 3, 10, 3, leg)
    s.box(76, 36, 4, 10, 5, coat(steps, seed + 3, 0.6, -1.4))
    s.box(48, 51, 11, 9, 9, cloth((120, 48, 44), (214, 190, 140)))
    s.box(88, 51, 8, 3, 8, leather)
    save(s, name, 72)


def raccoon():
    dark, grey, light, pale, mask = (84, 78, 76), (142, 134, 126), (182, 174, 162), (228, 220, 206), (56, 49, 51)
    steps = tones(dark, grey, light)
    fur = coat(steps, 51, 0.2, 0.5, belly=mix(pale, grey, 0.5), back=dark)

    def head(face, x, y, fw, fh):
        if face == "front":
            out = min(x, fw - 1 - x)
            if y == 2 and out in (1, 2):
                return EYE_WHITE if out == 1 else PUPIL
            if y == 2 and out == 0 or y == 3 and out < 2:
                return mask
            if y == 1 and out < 3 or y == 4 and out < 2:
                return pale
            return dark if out == 3 and y < 2 else pale if y > 2 else steps[2]
        if face in SIDES:
            a = ahead(face, x, fw)
            if y in (2, 3) and a < 2:
                return mask
            return pale if y in (1, 4) and a < 2 or a == 2 and y in (2, 3) else steps[1 if y == 0 else 2]
        return steps[1] if face == "up" else pale

    def muzzle(face, x, y, fw, fh):
        return (30, 26, 28) if x == 1 and (face == "front" and y == 0 or face == "up" and y == fh - 1) else pale

    def ringed(offset):
        def paint(face, x, y, fw, fh):
            if face in ("front", "back"):
                return mask if face == "back" and offset else grey
            along = ahead(face, x, fw) if face in SIDES else fh - 1 - y
            return mask if (along + offset) % 4 >= 2 else mix(pale, grey, 0.35)
        return paint

    s = Sheet(51, 64, even=True)
    s.box(0, 0, 7, 7, 10, fur)
    s.box(34, 0, 7, 5, 5, head)
    s.box(34, 10, 3, 2, 2, muzzle)
    s.box(0, 17, 3, 3, 6, ringed(0))
    s.box(18, 17, 4, 4, 6, ringed(2))
    s.box(44, 10, 2, 2, 1, lambda f, x, y, w, h: mask if f == "front" and y == 1 else pale if f != "back" else grey)
    s.box(50, 10, 2, 6, 2, lambda f, x, y, w, h: (48, 42, 43) if y >= h - 3 or f == "down" else dark)
    save(s, "raccoon", 32)
    s.save_asleep("raccoon", PUPIL, EYE_WHITE, lid=(158, 148, 140))


def owl(name, shades, breast, streak, disc, iris, seed):
    base, light = shades[1:]
    steps = tones(*shades)

    def back(face, x, y, fw, fh):
        # Feathers in staggered rows, each with a dark tip under a light one.
        if (x + y // 2 * 2) % 4 == 1:
            return steps[0] if y % 2 else steps[3]
        return steps[2]

    def plumage(face, x, y, fw, fh):
        if face == "front":
            # A few long streaks, no two beside each other.
            return streak if 0 < x < fw - 1 and x % 2 and (y + x) % 4 in (1, 2) and y < fh - 1 else breast
        return breast if face == "down" else back(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        out = min(x, fw - 1 - x)
        if face == "front":
            if y in (2, 3) and out in (1, 2):
                return PUPIL if out == 2 else iris
            if y == 1 and out in (1, 2):
                return steps[0] if out == 1 else steps[1]
            if out == 0 or y == 0 and out < 3:
                return steps[1] if out == 0 and 0 < y < fh - 1 else steps[2]
            return mix(disc, base, 0.35) if y == fh - 1 else disc
        return back(face, x, y, fw, fh)

    def folded(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y > 3:
                return steps[0] if y % 2 == 0 or y == fh - 1 else steps[2]
            return light if y == 2 and a in (1, 3) else steps[1]
        return steps[1]

    def wing(face, x, y, fw, fh):
        if face not in ("front", "back"):
            return steps[1] if face in ("up", "left", "right") else None
        if y == fh - 1 and (x % 3 == 1 or x in (0, fw - 1)):
            return None
        if face == "back":
            return mix(breast, base, 0.45 if y in (3, 5) else 0)
        return steps[0] if y in (3, 5) else steps[3] if y == 2 and x % 3 == 0 else steps[2] if y > 2 else steps[1]

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 7, 7, 6, plumage)
    s.box(26, 0, 4, 4, 1, lambda f, x, y, w, h: steps[0] if y % 2 else steps[2])
    s.box(36, 0, 1, 7, 5, folded)
    s.box(48, 0, 2, 1, 2, plain(breast))
    s.box(48, 3, 2, 1, 3, plain((86, 72, 58)))
    s.box(0, 13, 8, 6, 7, head)
    s.box(30, 13, 2, 2, 1, lambda f, x, y, w, h: (62, 56, 54) if y == 0 else (44, 38, 38))
    s.box(36, 13, 2, 2, 1, plain(steps[1]))
    s.box(30, 19, 11, 6, 1, wing)
    save(s, name, 32)
    s.save_asleep(name, PUPIL, iris)


def eagle(name, shades, head_shades, bill, seed):
    yellow = (222, 174, 58)
    steps = tones(*shades)
    hood = tones(*head_shades)

    def plumage(face, x, y, fw, fh):
        # Long feathers lying backwards in rows.
        along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face in ("up", "down") else y
        across = y if face in SIDES else x
        spot = (along + across % 2 * 2) % 4
        return steps[1] if spot == 3 else steps[3] if spot == 0 and face != "down" else steps[2]

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 2 and a in (0, 1):
            return PUPIL if a == 0 else yellow
        return hood[1] if face != "up" and y == fh - 1 and x % 2 else hood[3] if y == 0 else hood[2]

    def beak(face, x, y, fw, fh):
        return mix(bill, (120, 84, 24), 0.35 if y and face != "up" else 0)

    def folded(face, x, y, fw, fh):
        # Pale shoulder, rows of coverts, dark flight feathers.
        along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face in ("up", "down") else 0
        if along < 2:
            return steps[4] if y % 2 else steps[3]
        if along > 5 or face in SIDES and y == fh - 1:
            return steps[0] if y % 2 or face not in SIDES else mix(steps[0], steps[1], 0.5)
        return steps[1] if along == 5 else steps[3] if (along + y) % 3 == 0 else steps[2]

    def primaries(face, x, y, fw, fh):
        return steps[0] if y % 2 else mix(steps[0], steps[1], 0.4)

    def chest(face, x, y, fw, fh):
        # Hackles in the colour of the head run down into the breast.
        along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face in ("up", "down") else 0
        if along == 0 and chance(x, y, seed, len(face)) > (0.75 if face == "front" else 0.5):
            return mix(hood[1], steps[3], 0.35)
        return plumage(face, x, y, fw, fh)

    def wing(outer):
        def paint(face, x, y, fw, fh):
            if face not in ("up", "down"):
                return steps[1] if face == "front" else None
            back = fh - 1 - y
            # Fingers at the tip, a soft edge everywhere else.
            if outer and x > fw - 5 and (back in (1, 3, 5) or back > 6 - (fw - 1 - x) % 2) or back == 7 and x % 4 == 3:
                return None
            if back > 3 or outer and x > fw - 6:
                return steps[0] if x % 3 else mix(steps[0], steps[1], 0.6)
            return steps[3] if (x + back * 2) % 5 == 0 else steps[2]
        return paint

    def tail(face, x, y, fw, fh):
        if face in ("up", "down") and y == 0 and x in (0, fw - 1):
            return None
        return hood[1] if x in (1, 3) else hood[2]

    s = Sheet(seed, 96, even=True)
    s.box(0, 0, 7, 7, 6, chest)
    s.box(26, 0, 5, 5, 6, plumage)
    s.box(48, 0, 5, 1, 7, tail)
    s.box(72, 0, 2, 5, 9, folded)
    s.box(76, 16, 1, 3, 5, primaries)
    s.box(60, 16, 5, 1, 3, lambda f, x, y, w, h: hood[2] if f == "up" else hood[0])
    s.box(0, 16, 4, 5, 5, head)
    s.box(18, 16, 2, 2, 3, beak)
    s.box(28, 16, 2, 1, 1, beak)
    s.box(34, 16, 2, 3, 2, plain(steps[2]))
    s.box(42, 16, 1, 3, 1, plain(yellow))
    s.box(46, 16, 3, 1, 4, lambda f, x, y, w, h: (44, 38, 36) if f == "front" or f in ("up", "down") and y == h - 1 else yellow)
    s.box(0, 27, 10, 1, 8, wing(False))
    s.box(36, 27, 11, 1, 8, wing(True))
    save(s, name, 48)


def skunk():
    white, shade = (232, 229, 222), (204, 200, 194)
    steps = tones((28, 26, 31), (44, 41, 48), (66, 62, 72))
    fur = coat(steps, 53, 0.4, -0.8, belly=steps[0])

    def body(face, x, y, fw, fh):
        # One white cap at the nape that parts into two stripes.
        if face == "up":
            back = fh - 1 - y
            return white if back < 3 and 0 < x < fw - 1 or back >= 3 and x in (0, 1, fw - 2, fw - 1) else steps[1]
        if face in SIDES and y == 0 and ahead(face, x, fw) > 2 or face == "back" and y < 2 and x in (0, 1, fw - 2, fw - 1):
            return white
        return fur(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        # Black eyes with a white corner, on the front only, as wolves have them.
        if face == "front":
            if y == 1 and x in (0, fw - 1):
                return EYE_LIGHT
            if y == 1 and x in (1, fw - 2):
                return (8, 8, 10)
            return white if x == 2 and y == 0 else steps[3] if y == 0 else steps[2]
        if face == "up":
            return white if x == 2 or y == 0 and 0 < x < fw - 1 else steps[2]
        return steps[2] if y == 0 else steps[1]

    def snout(face, x, y, fw, fh):
        if face == "front":
            return (150, 104, 106) if y == 0 and x == 1 else steps[2]
        return white if face == "up" and x == 1 else steps[3] if face == "up" else steps[2]

    def tail(tip):
        def paint(face, x, y, fw, fh):
            along = ahead(face, x, fw) if face in SIDES else fh - 1 - y
            across = y if face in SIDES else x
            if face == "back":
                return white
            if tip and along >= fw_long - 2 - (across % 2):
                return white if across % 3 else shade
            if face == "up":
                return white if x in (0, fw - 1) else steps[1]
            if face in SIDES and y == 0:
                return white
            return steps[1 + (chance(along // 2, across, 9) > 0.6)]
        fw_long = 7
        return paint

    s = Sheet(53, 64, even=True)
    s.box(0, 0, 6, 6, 10, body)
    s.box(32, 0, 5, 4, 4, head)
    s.box(50, 0, 3, 2, 2, snout)
    s.box(50, 5, 1, 1, 1, plain(steps[3]))
    s.box(0, 16, 3, 3, 5, tail(False))
    s.box(16, 16, 4, 4, 7, tail(True))
    s.box(48, 8, 2, 5, 2, plain(steps[1]))
    save(s, "skunk", 32)


def snake(name, back, side, belly, mark, zigzag, iris, seed):
    def scales(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "down":
            return mix(belly, side, 0.25 if y % 2 else 0)
        if face == "up":
            if zigzag:
                at = (y // 2) % 2 if fw == 2 else (0, 1, 2, 1)[y % 4]
                return mark if x in (at, at + fw - 3) else back
            return mix(back, side, 0.5) if y % 4 == 1 else back
        if zigzag:
            return mark if y == 0 and a % 4 == 1 else side
        # Dark bars down the flanks.
        if y == 0 and a % 4 == 1:
            return mix(back, (30, 34, 24), 0.55)
        return side if y < fh - 1 or fh == 1 else mix(side, belly, 0.5)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 0 and a in (1, 2):
            return PUPIL if a == 1 else iris
        if face == "up":
            marked = y == 0 and x in (0, 4) or y == 1 and x in (1, 3) or y == 2 and x == 2 if zigzag else y == 0
            return mark if marked else back
        if face in SIDES and a == 3:
            return mark
        return belly if face == "down" or y == 2 else side

    s = Sheet(seed, 48, even=True)
    s.box(0, 0, 3, 3, 4, scales)
    s.box(14, 0, 2, 2, 4, scales)
    s.box(26, 0, 1, 1, 4, lambda f, x, y, w, h: belly if f == "down" else side)
    s.box(0, 10, 4, 3, 4, scales)
    s.box(0, 20, 5, 3, 4, head)
    s.box(18, 20, 4, 2, 2, lambda f, x, y, w, h: back if f == "up" else belly if f == "down" or y else side)
    s.box(18, 8, 3, 0, 3, lambda f, x, y, w, h: (150, 38, 48) if (x == 1) != (y == 0) else None)
    save(s, name, 32)


def squirrel(name, shades, belly, tail_tip, seed, bushy=False):
    steps = tones(*shades)
    fur = coat(steps, seed, 0.5, -0.5, belly=belly)

    def body(face, x, y, fw, fh):
        return belly if face in SIDES and y == fh - 1 or face == "front" and 0 < x < fw - 1 and y else fur(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "front":
            if y == 1 and x in (0, fw - 1):
                return PUPIL
            if y == 2 and x in (0, fw - 1) or y == 3:
                return belly
            return steps[3] if y == 0 else steps[2]
        if face in SIDES:
            if a == 0 and y in (0, 1):
                return PUPIL if y else belly
            if a == 1 and y == 1:
                return belly
            return belly if y == 3 and a < 2 else steps[2] if y < 2 else steps[1]
        return belly if face == "down" else steps[3]

    def snout(face, x, y, fw, fh):
        return (142, 88, 78) if face == "front" and y == 0 else steps[2] if face == "up" else belly

    def tail(tip, fw_long=7):
        def paint(face, x, y, fw, fh):
            along = ahead(face, x, fw) if face in SIDES else fh - 1 - y if face != "down" else y
            if face == "back":
                return tail_tip
            edge = (x in (0, fw - 1)) if face in ("up", "down") else y in (0, fh - 1)
            if tip and along >= fw_long - 1 - (x + y) % 2:
                return tail_tip
            return tail_tip if tip and edge and along % 3 == 1 else steps[3] if edge else steps[1 + (chance(along, x + y, seed) > 0.5)]
        return paint

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 4, 4, 7, body)
    s.box(22, 0, 4, 4, 4, head)
    s.box(38, 0, 2, 2, 1, snout)
    s.box(38, 4, 1, 1, 1, lambda f, x, y, w, h: belly if f == "front" else steps[1])
    s.box(44, 0, 1, 3, 1, lambda f, x, y, w, h: steps[1] if y < 2 else steps[0])
    s.box(48, 0, 1, 3, 2, lambda f, x, y, w, h: steps[2] if y < 1 else steps[1] if y < 2 else steps[0])
    s.box(0, 11, 3, 3, 4, tail(False))
    s.box(14, 11, 4, 4, 7, tail(True))
    if bushy:
        s.box(36, 16, 6, 5, 8, tail(True, 8))
    s.box(36, 11, 2, 2, 2, lambda f, x, y, w, h: (112, 78, 46) if f == "up" or y == 0 else (176, 122, 66))
    save(s, name, 32)


def woodpecker(name, back, wing_bars, breast, cheek, vent, seed):
    steps = tones(*back)
    red, dark_red = (206, 44, 38), (160, 32, 32)
    spotted = name == "woodpecker"

    def body(face, x, y, fw, fh):
        if face == "up":
            return steps[2] if (x + y) % 3 else steps[1]
        a = ahead(face, x, fw)
        if face == "back" or face in SIDES and a > fw - 3 and y > 1 or face == "down" and y < 2:
            return vent
        return breast

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "up":
            return red if y < 3 else steps[1]
        if face == "front":
            return steps[1] if y == 0 else steps[1] if y == 3 and x in (0, fw - 1) else cheek
        if face in SIDES:
            if y == 0:
                return red if a else steps[1]
            if y == 1 and a in (1, 2):
                return PUPIL if a == 1 else EYE_LIGHT
            return steps[1] if y == 3 or a == fw - 1 or not spotted and y == 1 else cheek
        return red if face == "back" and y < 2 else steps[1] if face == "back" else breast

    def folded(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if spotted and y == 0 and a in (1, 2, 3):
                return wing_bars
            return wing_bars if a > 2 and (a + y) % 2 == 0 and y else steps[1]
        return steps[1]

    def wing(face, x, y, fw, fh):
        if face not in ("up", "down"):
            return steps[1]
        out = fh - 1 - y if face == "up" else y
        return wing_bars if out > 1 and x % 2 and (out + x // 2) % 2 else steps[1] if out else steps[2]

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 4, 4, 7, body)
    s.box(22, 0, 4, 4, 4, head)
    s.box(38, 0, 1, 1, 3, lambda f, x, y, w, h: (96, 92, 96) if f == "up" else (66, 62, 68))
    s.box(38, 5, 2, 2, 2, lambda f, x, y, w, h: red if y == 0 or f == "up" else dark_red)
    s.box(48, 0, 1, 3, 1, plain((112, 104, 98)))
    s.box(22, 8, 3, 1, 4, lambda f, x, y, w, h: wing_bars if f in ("up", "down") and x != 1 and y % 2 else steps[1])
    s.box(0, 11, 1, 3, 7, folded)
    s.box(16, 13, 8, 1, 5, wing)
    save(s, name, 32)


def duck(name, shades, flank, breast, head_colour, collar, bill, feet, seed):
    blue = (62, 88, 168)
    young = name == "duckling"
    dark = shades[0]
    steps = tones(*shades)

    def plumage(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "front" or face in SIDES and a < 3 - (y > 3):
            return breast if (x + y * 2) % 5 else mix(breast, dark, 0.3)
        if face == "up":
            return breast if y > fh - 3 else steps[1] if (x + y) % 3 == 0 else steps[2]
        return mix(flank, dark, 0.25) if (a + y * 2) % 5 == 0 else flank

    def folded(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            if y == 2 and 3 <= a <= 6 and not young:
                return blue if a in (4, 5) else WHITE
            return steps[1] if a > 5 or y == 0 or (a + y) % 4 == 0 else steps[2]
        return steps[1]

    def neck(face, x, y, fw, fh):
        return collar if y == 2 else breast if y > 2 else head_colour

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 1 and a in (1, 2):
            return PUPIL if a == 1 else EYE_LIGHT
        if name == "duck_hen" and (face in SIDES and y == 1 or face == "up" and 0 < x < fw - 1):
            return mix(head_colour, dark, 0.6)
        return mix(head_colour, WHITE, 0.12) if y == 0 or face == "up" else head_colour

    def wing(face, x, y, fw, fh):
        if face not in ("up", "down"):
            return steps[1] if face == "front" else None
        back = fh - 1 - y
        if back == 4 and x in (2, 5, 8) or back > 10 - x and x > 6:
            return None
        if face == "up" and back == 3 and x < 5 and not young:
            return blue
        if face == "down":
            return mix(flank, WHITE, 0.35)
        return steps[0] if back > 3 or x > 6 else steps[1] if (x + back) % 3 == 0 else steps[2]

    def rump(face, x, y, fw, fh):
        # The drake's curl.
        if face == "up" and y == fh - 1 and x in (1, 2) and name == "duck":
            return (44, 42, 46)
        return mix(flank, WHITE, 0.5) if x in (0, fw - 1) or face == "down" else steps[1]

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 6, 5, 9, plumage)
    s.box(30, 0, 4, 2, 3, rump)
    s.box(44, 0, 3, 4, 3, neck)
    s.box(0, 14, 4, 4, 4, head)
    s.box(16, 14, 3, 1, 3, lambda f, x, y, w, h: mix(bill, dark, 0.45) if f == "up" and y == h - 1 and x == 1 else bill)
    s.box(28, 14, 1, 4, 8, folded)
    s.box(46, 14, 1, 2, 1, plain(feet))
    s.box(46, 17, 3, 1, 3, lambda f, x, y, w, h: mix(feet, BLACK, 0.2) if f in ("up", "front") and x == 1 else feet)
    s.box(0, 26, 9, 1, 5, wing)
    save(s, name, 32)


def stink_icon():
    """Three wavering lines rising, 18 pixels square like every effect icon."""
    img = Image.new("RGBA", (18, 18))
    for i, left in enumerate((3, 8, 13)):
        for y in range(3 if i == 1 else 5, 16):
            x = left + round(1.3 * math.sin(y * 0.9 + i))
            light = 1.15 - y * 0.035
            for dx, colour in ((0, (196, 206, 76)), (1, (128, 138, 44))):
                img.putpixel((x + dx, y), tuple(min(255, round(c * light)) for c in colour) + (255,))
    path = TEXTURES / "mob_effect/stink.png"
    path.parent.mkdir(exist_ok=True)
    img.save(path)


if __name__ == "__main__":
    bear("bear", ((74, 48, 33), (118, 79, 50), (160, 115, 73)), (192, 156, 112), 41, legs=((56, 37, 28), (86, 57, 39), (118, 79, 50)))
    bear("bear_black", ((28, 26, 31), (45, 42, 48), (66, 62, 68)), (164, 124, 84), 42)
    bear("bear_cinnamon", ((108, 58, 32), (158, 90, 48), (194, 124, 70)), (214, 172, 122), 43)
    bear("bear_spirit", ((176, 158, 132), (222, 208, 182), (244, 236, 216)), (232, 206, 172), 44, ears=(196, 158, 132), brow=(198, 180, 152))
    bear("bear_sun", ((26, 23, 24), (42, 37, 36), (60, 53, 50)), (206, 162, 104), 45, crest=(SUN, (232, 170, 74)), brow=(120, 88, 58))
    bear("bear_moon", ((24, 26, 34), (39, 42, 52), (58, 62, 74)), (150, 132, 116), 46, crest=(MOON, (240, 234, 218)))
    bear_armor()
    deer("deer", ((98, 64, 42), (152, 102, 64), (180, 130, 86)), (226, 208, 176), 43)
    deer("deer_doe", ((122, 84, 56), (174, 124, 82), (200, 152, 106)), (232, 216, 186), 44)
    deer("deer_fawn", ((128, 80, 50), (176, 116, 70), (202, 144, 94)), (236, 222, 194), 45, True)
    boar("boar", ((58, 46, 40), (106, 85, 68), (148, 124, 98)), (178, 156, 126), 46)
    boar("boar_piglet", ((94, 62, 42), (140, 96, 60), (166, 120, 78)), (218, 188, 140), 47, True)
    raccoon()
    owl("owl", ((74, 53, 40), (126, 94, 66), (178, 146, 108)), (208, 184, 146), (122, 88, 60), (218, 194, 154), (232, 158, 44), 55)
    owl("owl_snowy", ((150, 150, 158), (226, 226, 230), (246, 246, 248)), (240, 240, 242), (204, 204, 212), (246, 246, 248), (240, 200, 62), 56)
    moose("moose", ((58, 42, 35), (98, 71, 54), (142, 108, 80)), (178, 158, 134), 57)
    moose("moose_cow", ((74, 54, 43), (120, 89, 66), (160, 125, 95)), (188, 168, 142), 58)
    moose("moose_calf", ((108, 68, 46), (152, 100, 64), (182, 130, 88)), (190, 152, 114), 59)
    eagle("eagle", ((46, 34, 29), (80, 58, 44), (108, 82, 62)), ((176, 170, 160), (234, 230, 220), (248, 246, 240)), (236, 184, 54), 60)
    eagle("eagle_young", ((80, 63, 52), (120, 99, 80), (150, 128, 104)), ((92, 74, 62), (142, 119, 96), (166, 144, 118)), (80, 74, 70), 61)
    skunk()
    snake("snake", (104, 124, 62), (124, 144, 78), (226, 220, 168), (236, 206, 72), False, (226, 170, 60), 62)
    snake("snake_adder", (166, 146, 116), (142, 122, 96), (78, 68, 62), (44, 34, 32), True, (204, 52, 40), 63)
    duck("duck", ((102, 93, 87), (152, 145, 138), (184, 178, 170)), (200, 196, 190), (112, 66, 48), (34, 98, 66), (236, 234, 228), (220, 188, 68), (226, 128, 46), 64)
    duck("duck_hen", ((94, 68, 48), (142, 108, 76), (176, 140, 100)), (178, 142, 102), (184, 146, 104), (172, 136, 96), (178, 142, 102), (204, 132, 62), (222, 126, 52), 65)
    duck("duckling", ((166, 132, 62), (206, 172, 84), (236, 206, 112)), (240, 212, 112), (244, 220, 124), (236, 204, 96), (242, 214, 112), (112, 98, 86), (150, 118, 76), 66)
    squirrel("squirrel", ((112, 54, 28), (168, 84, 40), (206, 116, 60)), (238, 226, 206), (226, 154, 92), 71)
    squirrel("squirrel_grey", ((82, 78, 76), (128, 122, 118), (166, 160, 154)), (236, 232, 224), (214, 210, 204), 72)
    woodpecker("woodpecker", ((26, 25, 30), (42, 40, 47), (64, 62, 70)), (232, 228, 218), (226, 216, 196), (238, 234, 224), (206, 48, 42), 73)
    woodpecker("woodpecker_green", ((62, 84, 40), (96, 126, 56), (130, 158, 76)), (186, 196, 132), (196, 204, 160), (172, 184, 136), (206, 206, 84), 74)
    stink_icon()

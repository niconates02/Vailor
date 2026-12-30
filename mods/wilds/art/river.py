"""Textures of the river animals. Run from mods/wilds: python art/river.py"""
from random import Random

from PIL import Image
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, TEXTURES, ahead, chance, coat, mix, spawn_egg, tones

# The lighter half of an eye. Of its own colour, so that it can be shut.
OTTER_EYE = EYE_LIGHT
CAPYBARA_EYE = EYE_LIGHT


def alligator(name, back, side, belly, mark, eye, seed, weed=None):
    """Broken up in blotches, with a dull belly, stained teeth and, in still water, duckweed on its back."""
    tooth, gum = mix((214, 204, 170), side, 0.4), (128, 78, 74)
    flecks = Random(seed * 7)
    blotch = [[flecks.random() for _ in range(12)] for _ in range(12)]
    leaves = {(flecks.randrange(20), flecks.randrange(24)) for _ in range(34)} if weed else set()
    claw = mix(mark, (200, 190, 160), 0.45)

    def scales(x, y, colour):
        """Rows of plates: every other pixel sits lower and darker."""
        patch = blotch[y // 3 % 12][x // 3 % 12]
        colour = mix(colour, mark, 0.45) if patch < 0.3 else mix(colour, belly, 0.22) if patch > 0.8 else colour
        return mix(colour, mark, 0.3 if (x + (y // 2) * 2) % 4 == 0 else 0.1 if y % 2 else 0)

    def hide(face, x, y, fw, fh):
        if face == "down":
            return mix(belly, side, 0.2 if y % 3 == 0 else 0)
        if face == "up":
            return weed if (x, y) in leaves else scales(x, y, back)
        low = (y + 1) / fh
        if low > 0.9:
            return belly
        band = 0.35 if ahead(face, x, fw) % 6 < 2 and face in ("left", "right") else 0
        return scales(x, y, mix(mix(back, side, low * 1.2), mark, band))

    def ridge(face, x, y, fw, fh):
        return mix(mark, back, 0.45 if (y if face in ("up", "down") else x) % 3 == 0 else 0)

    def crest(face, x, y, fw, fh):
        # Saw-toothed: only the lower row is unbroken.
        return None if y < fh - 1 and x % 3 == 2 else mix(mark, back, y / fh * 0.6)

    def skull(face, x, y, fw, fh):
        if face == "down":
            return belly
        if face in ("left", "right") and y >= fh - 2:
            return mix(belly, side, 0.65)
        return scales(x, y, mix(back, side, y / fh if face != "up" else 0))

    def snout(face, x, y, fw, fh):
        if face == "down":
            return gum
        if face != "up" and y == fh - 1:
            return mix(belly, side, 0.7)
        return weed if face == "up" and (x + 9, y) in leaves else scales(x, y, back)

    def nostrils(face, x, y, fw, fh):
        return mark if face == "up" and x in (0, fw - 1) and y == fh - 1 else mix(back, mark, 0.2)

    def eyes(face, x, y, fw, fh):
        if face in ("left", "right", "front") and y == 1:
            return (18, 16, 14) if (ahead(face, x, fw) == 0 if face != "front" else x == 0) else eye
        return mix(back, mark, 0.35)

    def teeth(face, x, y, fw, fh):
        if face in ("up", "down"):
            return None
        return tooth if (x + (face == "front")) % 2 == 0 else None

    def jaw(face, x, y, fw, fh):
        if face == "up":
            return mix(gum, (190, 120, 110), 0.5 if 1 < x < fw - 2 else 0)
        return belly if face == "down" else mix(belly, side, 0.75 if y else 0.85)

    def leg(face, x, y, fw, fh):
        return belly if face == "down" else scales(x, y, mix(back, side, 0.5))

    def foot(face, x, y, fw, fh):
        if (face == "front" or face == "up" and y == fh - 1) and x % 2 == 0:
            return claw
        return mix(side, mark, 0.3)

    s = Sheet(seed)
    s.box(0, 0, 12, 7, 20, hide)
    s.box(0, 27, 2, 1, 18, ridge)
    s.box(64, 0, 8, 5, 7, skull)
    s.box(64, 12, 6, 2, 11, snout)
    s.box(94, 0, 4, 1, 2, nostrils)
    s.box(106, 0, 2, 2, 2, eyes)
    s.box(64, 25, 6, 1, 11, teeth)
    s.box(64, 37, 6, 1, 11, teeth)
    s.box(0, 46, 6, 2, 16, jaw)
    s.box(0, 64, 8, 6, 12, hide)
    s.box(40, 64, 0, 2, 12, crest)
    s.box(64, 50, 5, 5, 12, hide)
    s.box(98, 50, 2, 4, 13, hide)
    s.box(98, 67, 0, 3, 13, crest)
    s.box(0, 82, 5, 3, 4, leg)
    s.box(38, 82, 3, 3, 4, leg)
    s.box(18, 82, 4, 1, 6, foot)
    s.save(name)


def hippo(name, shades, pink, seed):
    steps = tones(*shades)
    dark = shades[0]
    ivory, gum = (236, 226, 190), (206, 118, 120)
    rosy = mix(shades[1], pink, 0.55)

    def hide(start=0, span=16):
        skin = coat(steps, seed, 0.8, -0.8, start, span, 0.4, belly=mix(pink, dark, 0.15))

        def paint(face, x, y, fw, fh):
            colour = skin(face, x // 3, y // 2 if face == "up" else y, fw, fh)
            # Pink creeps up from the belly.
            low = (start + y) / span - 0.62 if face not in ("up", "down") else 0
            return mix(colour, pink, max(0, low) * 1.5)
        return paint

    def neck(face, x, y, fw, fh):
        # Two folds of fat behind the head.
        if face in ("left", "right", "up"):
            along = ahead(face, x, fw) if face != "up" else fh - 1 - y
            if along in (2, 5):
                return mix(steps[1], pink, 0.2)
        return hide()(face, x, y, fw, fh)

    def skull(face, x, y, fw, fh):
        if face == "down":
            return gum
        if face in ("left", "right") and y >= fh - 2:
            return rosy
        return hide(0, 14)(face, x, y, fw, fh)

    def muzzle(face, x, y, fw, fh):
        if face == "down":
            return mix(gum, (150, 70, 78), 0.4 if x in (0, fw - 1) or y in (0, 1) else 0)
        if face == "up":
            return mix(steps[3], pink, 0.2 if y < 4 else 0.45)
        if y == fh - 1:
            return mix(pink, dark, 0.3)
        if y == 3 and (x % 4 == 2 if face == "front" else ahead(face, x, fw) in (1, 4)):
            return mix(rosy, dark, 0.5)
        return mix(steps[2], pink, 0.35 + 0.12 * y)

    def nostril(face, x, y, fw, fh):
        if face == "front" and y == 0 and x == 1 or face == "up" and y == fh - 1 and x == 1:
            return (48, 34, 38)
        return mix(steps[3], pink, 0.5)

    def eye(face, x, y, fw, fh):
        # The outer side is the left face on both, for one is the mirror of the other.
        if face == "left" and y == 0 and x < 2:
            return PUPIL if x == 0 else EYE_LIGHT
        return mix(steps[2], pink, 0.5) if y else steps[1]

    def upper_teeth(face, x, y, fw, fh):
        if face in ("up", "down"):
            return ivory if x in (0, 1, 4, 6, 9, 10) else None
        return ivory if face in ("left", "right") or x in (0, 1, 4, 6, 9, 10) else None

    def jaw(face, x, y, fw, fh):
        if face == "up":
            tongue = 3 <= x <= fw - 4 and y > 3
            return (222, 140, 140) if tongue else mix(gum, (150, 70, 78), 0.35)
        if face == "down":
            return mix(pink, steps[2], 0.3)
        return mix(gum, dark, 0.3) if y == 0 else mix(pink, steps[2], 0.25 + 0.12 * y)

    def tusk(face, x, y, fw, fh):
        return mix(ivory, (180, 150, 100), 0.6 * y / fh if face not in ("up", "down") else 0)

    def leg(face, x, y, fw, fh):
        if face == "down" or y == fh - 1 and face != "up":
            return (218, 186, 172) if face == "front" and x % 2 == 0 else dark
        return hide(8, 18)(face, x, y, fw, fh)

    s = Sheet(seed, even=True)
    s.box(0, 0, 18, 16, 22, hide())
    s.box(0, 107, 16, 2, 18, lambda *a: mix(pink, dark, 0.25))
    s.box(0, 84, 16, 14, 8, neck)
    s.box(48, 84, 16, 14, 7, hide())
    s.box(36, 44, 10, 8, 10, skull)
    s.box(76, 44, 13, 6, 9, muzzle)
    s.box(92, 0, 3, 2, 3, nostril)
    s.box(104, 0, 3, 2, 3, eye)
    s.box(86, 62, 11, 1, 3, upper_teeth)
    s.box(0, 62, 12, 4, 17, jaw)
    s.box(116, 0, 2, 4, 2, tusk)
    s.box(92, 9, 5, 2, 1, tusk)
    s.box(104, 9, 2, 3, 1, lambda f, x, y, w, h: pink if f == "front" and y else steps[1])
    s.box(110, 9, 2, 6, 1, lambda f, x, y, w, h: dark if y > h - 3 else steps[1])
    s.box(58, 62, 6, 8, 7, leg)
    s.save(name)


def otter(name, shades, cream, seed):
    steps = tones(*shades)
    dark = shades[0]
    fur = coat(steps, seed, 0.5, -0.5, tufts=0.6, belly=mix(cream, shades[1], 0.25))

    def body(face, x, y, fw, fh):
        return mix(cream, shades[1], 0.4) if y == fh - 1 and face not in ("up", "down") else fur(face, x, y, fw, fh)

    def chest(face, x, y, fw, fh):
        if face == "front" or face in ("left", "right") and y >= 2 and ahead(face, x, fw) < 4 - y // 3:
            return mix(cream, shades[1], 0.15)
        return body(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "down":
            return cream
        if face in ("left", "right") and y == 1 and a in (0, 1):
            return PUPIL if a == 0 else OTTER_EYE
        if face == "front" and y == 1 and x in (0, fw - 1):
            return PUPIL
        if face not in ("up", "back") and y >= 2:
            return cream if y == 3 or a < 4 else steps[2]
        return steps[3] if face == "up" and 0 < x < fw - 1 else steps[2]

    def muzzle(face, x, y, fw, fh):
        if face == "up":
            return mix(cream, steps[2], 0.4)
        return mix(cream, dark, 0.4) if y == 1 and (x % 2 if face == "front" else x == 0) else mix(cream, (255, 250, 240), 0.3)

    def solid(colour):
        return lambda face, x, y, fw, fh: colour

    def limb(face, x, y, fw, fh):
        return steps[2] if y == 0 else steps[1] if y < fh - 1 else dark

    def tail(face, x, y, fw, fh):
        return mix(steps[2], cream, 0.25) if face == "down" else steps[1] if (ahead(face, x, fw) if face in ("left", "right") else y) % 3 == 0 else steps[2]

    s = Sheet(seed, 64, even=True)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 5, 4, 8, chest)
    s.box(26, 0, 6, 5, 7, body)
    s.box(0, 12, 5, 4, 5, head)
    s.box(20, 12, 3, 2, 2, muzzle)
    s.box(30, 12, 1, 1, 1, solid((36, 24, 24)))
    s.box(34, 12, 1, 1, 1, solid(steps[1]))
    s.box(38, 12, 2, 4, 2, limb)
    s.box(46, 12, 2, 1, 1, solid(dark))
    s.box(0, 21, 2, 4, 3, limb)
    s.box(10, 21, 3, 1, 3, solid(dark))
    s.box(24, 21, 3, 3, 6, tail)
    s.box(42, 21, 2, 2, 6, tail)
    s.save(name)
    s.save_asleep(name, PUPIL, OTTER_EYE)


def capybara(name, shades, belly, snout, seed):
    steps = tones(*shades)
    dark = mix(shades[0], (40, 28, 22), 0.4)

    def fur(start=0, span=9):
        return coat(steps, seed, 0.6, -0.9, start, span, 0.75, belly=belly)

    head_fur = fur(0, 8)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in ("left", "right"):
            if y == 2 and a in (3, 4):
                return PUPIL if a == 3 else CAPYBARA_EYE
            if y == 1 and a in (3, 4, 5) or y == 3 and a == 4:
                return steps[1]
            return steps[3] if y == 0 else mix(steps[2], belly, 0.35) if y > 4 else steps[2]
        return belly if face == "down" else head_fur(face, x, y, fw, fh)

    def nose(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        mouth = mix(snout, (20, 12, 10), 0.55)
        if face == "front":
            # Close together: far apart they look like a second pair of eyes.
            if y == 1 and x in (2, fw - 3):
                return mouth
            if y == 4 and 1 < x < fw - 2 or y in (2, 3) and x == fw // 2:
                return mouth
            return mix(snout, steps[2], 0.45 if y > 4 else 0.1)
        if face in ("left", "right"):
            return mouth if y == 4 and a < 2 else mix(snout, steps[2], 0.2 + 0.25 * a)
        return mix(snout, steps[2], 0.7 if y == 0 else 0.35) if face == "up" else mix(snout, belly, 0.5)

    leg_fur = coat(steps, seed + 1, -0.4, -1.2, tufts=0.4)

    s = Sheet(seed, 96, even=True)
    s.img = s.img.crop((0, 0, 96, 48))
    s.box(0, 0, 10, 9, 12, fur())
    s.box(50, 25, 9, 4, 8, fur())
    s.box(0, 24, 9, 8, 2, fur())
    s.box(0, 36, 8, 3, 3, fur())
    s.box(50, 0, 6, 7, 9, head)
    s.box(50, 16, 7, 6, 3, nose)
    s.box(70, 16, 2, 2, 1, lambda f, x, y, w, h: mix(dark, (170, 120, 100), 0.3) if f == "front" and y else steps[1])
    s.box(34, 24, 3, 5, 3, lambda f, x, y, w, h: dark if f == "down" or y == h - 1 and f != "up" else leg_fur(f, x, y, w, h))
    s.box(46, 25, 3, 1, 1, lambda face, x, y, fw, fh: dark)
    s.save(name)
    s.save_asleep(name, PUPIL, CAPYBARA_EYE)


def heron(name, back, front, black, bill, leg, seed):
    def feathers(x, y, colour):
        return mix(colour, black, 0.16 if (x + 2 * (y // 2)) % 4 == 0 else 0)

    def body(face, x, y, fw, fh):
        return front if face == "down" or face == "front" else feathers(x, y, mix(back, front, 0.4 * y / fh if face != "up" else 0))

    def neck(face, x, y, fw, fh):
        if face == "front" and y % 3 != 2 and x == y // 3 % 2:
            return mix(front, black, 0.75)
        return front if face != "back" else mix(front, back, 0.4)

    def head(face, x, y, fw, fh):
        if face in ("left", "right"):
            if y == 1 and ahead(face, x, fw) in (1, 2):
                return PUPIL if ahead(face, x, fw) == 1 else (240, 204, 70)
            if y == 0 and ahead(face, x, fw) >= 1:
                return black
        if face == "up" and x != 1:
            return black
        return front

    def solid(colour, edge=None):
        return lambda face, x, y, fw, fh: mix(colour, edge or black, 0.25 if (x + y) % 3 == 0 else 0)

    def folded(face, x, y, fw, fh):
        back_end = ahead(face, x, fw) if face in ("left", "right") else 0
        if face in ("left", "right") and back_end > 5 and y > 0 or y == fh - 1:
            return mix(back, black, 0.7)
        return feathers(x, y, back)

    def wing(tip):
        def paint(face, x, y, fw, fh):
            if face in ("up", "down"):
                trailing = fh - 1 - y if face == "up" else y
                if trailing > fh * 0.55 or tip and x > fw * 0.55:
                    return None if trailing == fh - 1 and x % 3 == 2 else mix(back, black, 0.75)
                return feathers(x, y, back)
            return mix(back, black, 0.3)
        return paint

    s = Sheet(seed, 128)
    s.img = s.img.crop((0, 0, 128, 48))
    s.box(0, 0, 4, 4, 8, body)
    s.box(24, 0, 3, 1, 4, solid(back))
    s.box(38, 0, 2, 7, 2, neck)
    s.box(46, 0, 2, 6, 2, neck)
    s.box(0, 12, 3, 3, 4, head)
    s.box(14, 12, 1, 1, 6, solid(bill, (120, 90, 40)))
    s.box(28, 12, 1, 1, 3, solid(black))
    s.box(74, 0, 1, 4, 9, folded)
    s.box(0, 24, 10, 1, 8, wing(False))
    s.box(36, 24, 10, 1, 7, wing(True))
    s.box(42, 12, 1, 6, 1, solid(leg))
    s.box(46, 12, 1, 6, 1, solid(leg))
    s.box(50, 12, 2, 1, 4, solid(leg))
    s.save(name)


def snapping_turtle(name, shell_shades, skin_shades, belly, algae, seed):
    shell, skin = tones(*shell_shades), tones(*skin_shades)
    dark = mix(shell_shades[0], (24, 20, 16), 0.5)
    hide_fur = coat(skin, seed, 0.5, -0.8, tufts=0.6, belly=belly)

    def dome(face, x, y, fw, fh):
        # Scutes three wide and four long, light in the middle, with weed grown over some of them.
        if face == "down":
            return belly
        if face != "up":
            return shell[1] if x % 4 == 0 else shell[2] if y == 0 else shell[1]
        cell, row = x // 3, y // 4
        if y % 4 == 3 or x % 3 == 2 and fw > 9:
            return shell[0]
        weed = chance(cell, row, seed) > 0.62
        return mix(shell[3] if y % 4 == 1 else shell[2], algae, 0.55 if weed else 0)

    def rim(face, x, y, fw, fh):
        # A skirt of plates, paler at the edge and toothed in colour towards the tail.
        if face == "down":
            return belly
        if face == "up":
            out = min(x, fw - 1 - x, y, fh - 1 - y)
            return (shell[0] if (x if y in (0, fh - 1) else y) % 3 == 0 else shell[3]) if out == 0 else shell[1]
        return shell[0] if x % 3 == 0 else shell[2] if y == 0 else shell[1]

    def keel(face, x, y, fw, fh):
        along = ahead(face, x, fw) if face in ("left", "right") else fh - 1 - y if face == "up" else 0
        if along % 3 == 2 and (face == "up" or y == 0):
            return None  # a gap between two knobs
        return mix(shell[4], algae, 0.4 if along // 3 == 1 else 0) if along % 3 == 1 else shell[1] if along % 3 == 2 else shell[3]

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "down":
            return (206, 132, 126)
        if face in ("left", "right") and y == 0 and a in (1, 2):
            return PUPIL if a == 1 else (226, 182, 70)
        if y == fh - 1 and face != "up":
            return belly
        # Stripes run back from the eye.
        return skin[1] if face in ("left", "right") and y == 1 and a > 1 or face == "up" and x == fw // 2 else skin[3] if y == 0 else skin[2]

    def beak(face, x, y, fw, fh):
        return skin[0] if y == fh - 1 and face != "up" else mix(skin[2], (112, 92, 56), 0.5)

    def jaw(face, x, y, fw, fh):
        return (214, 138, 132) if face == "up" else mix(belly, skin[2], 0.25)

    def foot(face, x, y, fw, fh):
        return dark if (face == "front" or face == "up" and y == fh - 1) and x % 2 == 0 else skin[1]

    s = Sheet(seed, 96, even=True)
    s.img = s.img.crop((0, 0, 96, 48))
    s.box(0, 0, 12, 3, 14, rim)
    s.box(0, 17, 9, 2, 11, dome)
    s.box(0, 30, 10, 1, 12, lambda face, x, y, fw, fh: mix(belly, skin[1], 0.4 if x % 4 == 0 else 0))
    s.box(52, 0, 2, 2, 9, keel)
    s.box(40, 17, 3, 3, 4, hide_fur)
    s.box(54, 17, 5, 3, 5, head)
    s.box(74, 17, 2, 3, 2, beak)
    s.box(54, 25, 4, 1, 5, jaw)
    s.box(82, 17, 1, 1, 2, lambda face, x, y, fw, fh: (240, 112, 124))
    s.box(44, 32, 3, 2, 6, hide_fur)
    s.box(62, 33, 1, 1, 6, lambda f, x, y, w, h: skin[0] if (y if f == "up" else x) % 2 else skin[1])
    s.box(76, 32, 2, 1, 6, hide_fur)
    s.box(76, 0, 3, 3, 3, hide_fur)
    s.box(76, 6, 3, 1, 4, foot)
    s.save(name)


def catfish(name, back, belly, dark, seed, scarred=False):
    def skin(face, x, y, fw, fh):
        if face == "down":
            return belly
        blotch = (x * 5 + y * 7 + (x * y) % 3) % 9 < 2
        colour = back if face == "up" else mix(back, belly, max(0, (y + 1) / fh - 0.4) * 1.3)
        return mix(colour, dark, 0.45 if blotch else 0)

    def head(face, x, y, fw, fh):
        if face == "up" and y == fh - 3 and x in (0, fw - 1):
            return (230, 206, 120)
        if face in ("left", "right") and y == 0 and ahead(face, x, fw) in (2, 3):
            return PUPIL if ahead(face, x, fw) == 2 else (230, 206, 120)
        if scarred and face == "up" and x == y + 1:
            return (188, 160, 140)
        if face == "down":
            return (180, 120, 112)
        if face == "front" and y == fh - 1:
            return mix(belly, dark, 0.5)
        return skin(face, x, y, fw, fh)

    def jaw(face, x, y, fw, fh):
        return (190, 128, 120) if face == "up" else belly

    def thin(face, x, y, fw, fh):
        return mix(dark, back, 0.3)

    def fin(face, x, y, fw, fh):
        return mix(back, dark, 0.25 + 0.3 * (x % 2))

    def tail_fin(face, x, y, fw, fh):
        back_end = ahead(face, x, fw) if face in ("left", "right") else 0
        return None if back_end == fw - 1 and y in (0, 2, fh - 1) or back_end == 0 and y in (0, fh - 1) else fin(face, x, y, fw, fh)

    def beard(face, x, y, fw, fh):
        return mix(belly, dark, 0.6) if x in (0, 3) or x == 1 and y == 0 else None

    s = Sheet(seed, 64)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 4, 4, 5, skin)
    s.box(18, 0, 0, 3, 3, lambda face, x, y, fw, fh: None if ahead(face, x, fw) < 2 - y else fin(face, x, y, fw, fh))
    s.box(24, 0, 6, 2, 5, head)
    s.box(24, 7, 5, 1, 5, jaw)
    s.box(44, 7, 4, 2, 0, beard)
    s.box(46, 0, 5, 0, 1, thin)
    s.box(46, 2, 3, 0, 2, fin)
    s.box(0, 13, 3, 3, 5, skin)
    s.box(16, 13, 0, 1, 5, fin)
    s.box(28, 13, 1, 2, 4, skin)
    s.box(38, 11, 0, 5, 4, tail_fin)
    s.save(name)


def piranha(name, shades, red, seed):
    steps = tones(*shades)
    dark = mix(shades[0], (24, 28, 36), 0.45)

    def scales(face, x, y, fw, fh):
        if face == "down":
            return mix(red, dark, 0.15)
        if face == "up":
            return dark
        # Dark back, silver flank with a few glints, red belly.
        if y == fh - 1 or y == fh - 2 and ahead(face, x, fw) < 3:
            return red
        return steps[0] if y == 0 else steps[4] if (x + y * 2) % 5 == 0 else steps[2] if y < 3 else mix(steps[3], red, 0.35)

    def skull(face, x, y, fw, fh):
        if face in ("left", "right") and y == 0:
            return PUPIL if ahead(face, x, fw) == 0 else (238, 96, 44)
        return dark if face == "up" else steps[1] if y == 0 else steps[2]

    def jaw(face, x, y, fw, fh):
        return (150, 50, 50) if face == "up" else red if y == 0 and face != "down" else mix(red, dark, 0.3)

    def teeth(face, x, y, fw, fh):
        return None if face in ("up", "down", "back") else (246, 244, 232)

    def fin(face, x, y, fw, fh):
        return mix(dark, steps[1], 0.35 * (x % 2))

    def red_fin(face, x, y, fw, fh):
        return mix(red, dark, 0.25 * (x % 2))

    def tail(face, x, y, fw, fh):
        return None if y == fh // 2 and ahead(face, x, fw) == fw - 1 else fin(face, x, y, fw, fh)

    s = Sheet(seed, 32, even=True)
    s.box(0, 0, 2, 5, 5, scales)
    s.box(14, 0, 2, 2, 2, skull)
    s.box(22, 0, 0, 2, 4, lambda face, x, y, fw, fh: None if y == 0 and ahead(face, x, fw) in (0, 3) else fin(face, x, y, fw, fh))
    s.box(0, 10, 1, 2, 2, lambda f, x, y, w, h: steps[1])
    s.box(0, 20, 2, 2, 4, jaw)
    s.box(14, 16, 2, 1, 2, teeth)
    s.box(6, 10, 0, 5, 3, tail)
    s.box(24, 8, 0, 2, 2, red_fin)
    s.box(24, 13, 0, 1, 3, red_fin)
    s.save(name)


def fish_item(name, rows, colours, cooked=None):
    """Draws an icon from letters, and its cooked twin with every colour browned."""
    for file, brown in ((name, 0), ("cooked_" + name, 0.68)):
        img = Image.new("RGBA", (16, 16))
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                if letter in colours:
                    colour = colours[letter]
                    grey = sum(colour) / 3 / 255
                    roast = (96 + 130 * grey, 54 + 100 * grey, 26 + 60 * grey)
                    img.putpixel((x, y), tuple(round(c) for c in mix(colour, roast, brown)) + (255,))
        img.save(TEXTURES / f"item/{file}.png")


def turtle_nest():
    """A scraped mound of damp sand, with round eggs like table tennis balls."""
    import random
    rnd = random.Random(9)
    img = Image.new("RGBA", (16, 16))
    sand = [(150, 130, 92), (136, 116, 80), (164, 144, 104), (118, 100, 70)]
    for y in range(16):
        for x in range(16):
            f = rnd.uniform(0.95, 1.05)
            img.putpixel((x, y), tuple(round(c * f) for c in rnd.choice(sand if rnd.random() < 0.4 else sand[:2])) + (255,))
    img.save(TEXTURES / "block/snapping_turtle_nest.png")
    marks = [[], [(2, 1), (3, 2), (9, 2), (10, 3)], [(2, 1), (3, 2), (4, 3), (1, 3), (9, 2), (10, 3), (11, 4), (12, 2)]]
    for stage, cracks in enumerate(marks):
        egg = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                f = rnd.uniform(0.97, 1.02) * (1.02 - (y % 8) * 0.025)
                egg.putpixel((x, y), tuple(min(255, round(c * f)) for c in (244, 240, 228)) + (255,))
        for x, y in cracks:
            for dy in (0, 8):
                egg.putpixel((x, y + dy), (120, 112, 96, 255))
        egg.save(TEXTURES / f"block/snapping_turtle_eggs_{stage}.png")
    icon = Image.new("RGBA", (16, 16))
    for cx, cy in ((4, 8), (9, 8), (6, 5)):
        for y in range(4):
            for x in range(4):
                if (x in (0, 3)) + (y in (0, 3)) < 2:
                    f = 0.8 if x == 3 or y == 3 else 1
                    icon.putpixel((cx + x, cy + y), tuple(round(c * f) for c in (244, 240, 228)) + (255,))
    for y in range(10, 14):
        inset = max(0, 12 - y)
        for x in range(1 + inset, 15 - inset):
            icon.putpixel((x, y), img.getpixel((x, y)))
    icon.save(TEXTURES / "item/snapping_turtle_nest.png")


def nest():
    """Rotting reeds and mud, and the eggs in three stages of hatching."""
    import random
    rnd = random.Random(5)
    img = Image.new("RGBA", (16, 16))
    straw = [(104, 84, 48), (86, 68, 40), (124, 104, 60), (70, 58, 36), (92, 92, 50)]
    for y in range(16):
        run, colour = 0, straw[0]
        for x in range(16):
            if run == 0:
                run, colour = rnd.randint(2, 5), rnd.choice(straw)
            run -= 1
            f = rnd.uniform(0.92, 1.06)
            img.putpixel((x, y), tuple(round(c * f) for c in colour) + (255,))
    img.save(TEXTURES / "block/alligator_nest.png")
    crack = [[], [(2, 1), (3, 2), (3, 3), (9, 2), (10, 3)],
             [(2, 1), (3, 2), (3, 3), (4, 3), (1, 4), (2, 4), (9, 2), (10, 3), (10, 4), (11, 5), (8, 1), (12, 2)]]
    for stage, marks in enumerate(crack):
        egg = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                f = rnd.uniform(0.95, 1.02) * (1.02 - (y % 8) * 0.02)
                egg.putpixel((x, y), tuple(round(c * f) for c in (228, 222, 200)) + (255,))
        for x, y in marks:
            for dy in (0, 8):
                egg.putpixel((x, y + dy), (104, 96, 78, 255))
        egg.save(TEXTURES / f"block/alligator_eggs_{stage}.png")
    icon = Image.new("RGBA", (16, 16))
    for y in range(8, 14):
        inset = max(0, 10 - y) * 2
        for x in range(1 + inset, 15 - inset):
            icon.putpixel((x, y), img.getpixel((x, y)))
    for cx, cy in ((5, 7), (10, 7), (7, 6)):
        for y in range(-2, 3):
            for x in range(-1, 3):
                if (x in (-1, 2)) + (abs(y) == 2) < 2:
                    f = 0.78 if x == 2 or y == 2 else 1
                    icon.putpixel((cx + x, cy + y), tuple(round(c * f) for c in (232, 226, 204)) + (255,))
    for y in range(9, 14):
        for x in range(1, 15):
            if y > 9 or x % 3:
                icon.putpixel((x, y), img.getpixel((x, y)))
    icon.save(TEXTURES / "item/alligator_nest.png")


if __name__ == "__main__":
    alligator("alligator", (62, 70, 42), (76, 80, 50), (122, 116, 80), (34, 40, 26), (150, 128, 52), 3, (92, 122, 48))
    alligator("alligator_mud", (74, 60, 46), (88, 72, 54), (126, 108, 82), (42, 34, 28), (146, 116, 58), 5)
    alligator("alligator_river", (78, 76, 60), (96, 92, 72), (138, 130, 102), (46, 46, 38), (150, 132, 70), 6)
    alligator("alligator_pale", (214, 208, 186), (226, 220, 200), (240, 236, 222), (172, 160, 140), (196, 92, 92), 4)

    def snout(img):
        for x, y in ((5, 6), (10, 6)):
            img.putpixel((x, y), (206, 168, 52, 255))
        for x in range(5, 11, 2):
            img.putpixel((x, 10), (232, 226, 204, 255))
    spawn_egg("alligator", (74, 84, 52), (38, 44, 32), snout)
    nest()

    hippo("hippo", ((86, 69, 76), (134, 110, 114), (164, 138, 138)), (196, 148, 140), 11)

    def gape(img):
        for x in range(5, 11):
            for y in range(8, 11):
                img.putpixel((x, y), (186, 92, 98, 255))
        for x in (5, 10):
            for y in (9, 10):
                img.putpixel((x, y), (238, 228, 196, 255))
        for x in (5, 10):
            img.putpixel((x, 5), (28, 20, 22, 255))
    spawn_egg("hippo", (126, 104, 110), (196, 142, 138), gape)
    otter("otter", ((76, 52, 38), (124, 88, 60), (158, 118, 82)), (226, 204, 170), 21)

    def face(img):
        for x in range(6, 10):
            for y in (9, 10, 11):
                img.putpixel((x, y), (222, 200, 164, 255))
        for x in (5, 10):
            img.putpixel((x, 7), (20, 14, 14, 255))
        for x in (7, 8):
            img.putpixel((x, 9), (40, 26, 26, 255))
    spawn_egg("otter", (116, 82, 56), (84, 58, 42), face)
    capybara("capybara", ((112, 76, 48), (162, 116, 72), (194, 148, 98)), (190, 152, 106), (104, 74, 54), 31)

    def calm(img):
        for x in (5, 10):
            img.putpixel((x, 7), (28, 18, 14, 255))
        for x in range(6, 10):
            for y in range(9, 12):
                img.putpixel((x, y), (96, 66, 50, 255))
        for x in (6, 9):
            img.putpixel((x, 9), (30, 20, 18, 255))
    spawn_egg("capybara", (156, 110, 68), (120, 82, 50), calm)
    heron("heron", (138, 150, 166), (232, 234, 232), (42, 46, 60), (222, 170, 70), (148, 128, 84), 41)
    heron("heron_white", (240, 240, 236), (250, 250, 246), (206, 208, 206), (232, 182, 58), (44, 42, 44), 42)

    def bill(img):
        for x in range(9, 14):
            img.putpixel((x, 8), (222, 170, 70, 255))
        for x in range(5, 10):
            img.putpixel((x, 6), (42, 46, 60, 255))
        img.putpixel((9, 7), (232, 196, 66, 255))
    spawn_egg("heron", (178, 188, 200), (92, 102, 122), bill)
    snapping_turtle("snapping_turtle", ((62, 49, 38), (102, 82, 58), (136, 112, 78)), ((98, 88, 62), (144, 130, 92), (172, 158, 116)), (206, 188, 142), (88, 112, 60), 51)
    turtle_nest()

    def shell(img):
        for x, y in ((5, 5), (8, 4), (10, 6), (5, 9), (8, 8), (11, 10)):
            img.putpixel((x, y), (40, 36, 28, 255))
        for x in (7, 8):
            img.putpixel((x, 12), (226, 122, 122, 255))
    spawn_egg("snapping_turtle", (96, 90, 60), (80, 108, 56), shell)
    catfish("catfish", (104, 100, 74), (206, 196, 162), (52, 50, 40), 61)
    catfish("catfish_old", (78, 82, 76), (176, 172, 150), (34, 36, 34), 62, True)
    piranha("piranha", ((70, 82, 96), (128, 144, 154), (184, 198, 200)), (214, 78, 48), 71)
    fish_item("catfish", [
        "................", "................", "............oo..", "..........oomo..", ".........obbmo..", "........obdbo...",
        ".......obbbbo.o.", "......obbdbboo..", ".....obbbbbo....", "...oobdbbblo....", "..obbbbbblo.....", ".obebbbblo......",
        ".obbbbblo.......", "w.oblllo.w......", ".w.oooo.w.......", "..w...w........."],
        {"o": (44, 42, 34), "b": (112, 108, 80), "d": (78, 74, 56), "m": (92, 88, 66), "l": (206, 196, 162), "e": (236, 214, 120), "w": (70, 64, 50)})
    fish_item("piranha", [
        "................", "................", "................", ".......ooo...oo.", ".....oosssoo.omo", "....osssgsssoomo",
        "...osssssssgsmo.", "..oessgsssssso..", "..osssssgsssmmo.", ".otrssssssrroomo", ".otrrrrgrrro.oo.", "..orrrrrrro.....",
        "...oorrroo......", ".....ooo........", "................", "................"],
        {"o": (40, 44, 54), "s": (132, 144, 152), "g": (206, 214, 214), "m": (70, 78, 90), "r": (208, 68, 48), "e": (240, 84, 50), "t": (246, 244, 232)})

    def whiskers(img):
        for x, y in ((3, 10), (2, 11), (12, 10), (13, 11)):
            img.putpixel((x, y), (206, 196, 162, 255))
        for x in (6, 9):
            img.putpixel((x, 8), (18, 16, 14, 255))
        for x in range(6, 10):
            img.putpixel((x, 11), (206, 196, 162, 255))
    spawn_egg("catfish", (108, 104, 78), (60, 58, 46), whiskers)

    def grin(img):
        for x in range(4, 12):
            for y in (11, 12):
                img.putpixel((x, y), (206, 64, 44, 255))
        for x in range(5, 11, 2):
            img.putpixel((x, 10), (246, 244, 232, 255))
        for x in (6, 9):
            img.putpixel((x, 7), (228, 66, 44, 255))
    spawn_egg("piranha", (128, 140, 148), (76, 86, 98), grin)

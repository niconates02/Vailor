"""Textures of the river animals. Run from mods/wilds: python art/river.py"""
from random import Random

from PIL import Image
import item_icons
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, TEXTURES, ahead, chance, coat, mix, tones

# The lighter half of an eye. Of its own colour, so that it can be shut.
OTTER_EYE = EYE_LIGHT
CAPYBARA_EYE = EYE_LIGHT


def alligator(name, back, side, belly, mark, eye, seed, weed=None):
    """Broken up in blotches, with a dull belly, stained teeth and, in still water, duckweed on its back."""
    tooth, gum = mix((214, 204, 170), side, 0.4), (128, 78, 74)
    flecks = Random(seed * 7)
    blotch = [[flecks.random() for _ in range(12)] for _ in range(12)]
    leaves = {(flecks.randrange(20), flecks.randrange(24)) for _ in range(34)} if weed else set()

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
        # In front only the two at the corners. A row of them looks like toes.
        return tooth if (x in (0, fw - 1) if face == "front" else x % 2 == 0) else None

    def jaw(face, x, y, fw, fh):
        if face == "up":
            return mix(gum, (190, 120, 110), 0.5 if 1 < x < fw - 2 else 0)
        return belly if face == "down" else mix(belly, side, 0.75 if y else 0.85)

    def leg(face, x, y, fw, fh):
        return belly if face == "down" else scales(x, y, mix(back, side, 0.5))

    def foot(face, x, y, fw, fh):
        return mix(side, mark, 0.3 if (x + y) % 3 else 0.42)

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
        # Mottled, in patches two wide, and pinker towards the lips.
        spot = chance(x // 2, y // 2, seed, len(face))
        return mix(mix(steps[2], pink, 0.3 + 0.1 * y), steps[1] if spot < 0.3 else steps[4], 0.35 if spot < 0.3 or spot > 0.75 else 0)

    def nostril(face, x, y, fw, fh):
        # Open upwards. Dark in front, they look like eyes.
        return mix(dark, (48, 34, 38), 0.6) if face == "up" and y == fh - 2 and x == 1 else mix(steps[3], pink, 0.5 if y else 0.3)

    def eye(face, x, y, fw, fh):
        # The outer side is the left face on both, for one is the mirror of the other.
        if face == "left" and y == 0 and x < 2:
            return PUPIL if x == 0 else EYE_LIGHT
        if face == "front" and y == 0 and x == fw - 1:
            return PUPIL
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
            return dark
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
            # A dark pad with the nostrils at its corners, and only a hint of a mouth. More lines make a second face of it.
            if y < 2 and 1 < x < fw - 2:
                return mouth if y and x != fw // 2 else mix(snout, mouth, 0.45)
            if y == 4 and 0 < x < fw - 1:
                return mix(snout, mouth, 0.55)
            return mix(snout, steps[2], 0.45 if y > 4 else 0.3 if x in (0, fw - 1) else 0.1)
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
    """Laid out as the game's own turtle: many-sided plates that lighten to their middle, a pale belly, mottled skin."""
    shell, skin = tones(*shell_shades), tones(*skin_shades)
    seam = mix(shell_shades[0], (22, 26, 22), 0.45)
    # A row of large plates down the middle, one of smaller ones on each side, set half a plate further.
    plates = [(9, 2.2 + 5.5 * n) for n in range(4)] + [(side, 5.5 * n - 0.5) for side in (1.5, 16.5) for n in range(5)]

    def scute(x, y):
        near = sorted((((x - px) ** 2 * 0.62 + (y - py) ** 2) ** 0.5, n) for n, (px, py) in enumerate(plates))
        if near[1][0] - near[0][0] < 0.75:
            return seam
        away, plate = near[0]
        colour = shell[4] if away < 1.2 else shell[3] if away < 2.2 else shell[2] if away < 3.4 else shell[1]
        if plate > 3 and away >= 1.2:
            colour = mix(colour, shell[0], 0.35)
        # Weed on a few whole plates only, so that the plates stay clear.
        return mix(colour, algae, 0.45) if plate in (1, 6, 11) else colour

    def dome(face, x, y, fw, fh):
        if face == "up":
            return scute(x, y)
        if face == "down":
            out = min(x, fw - 1 - x, y, fh - 1 - y)
            return mix(belly, shell[0], 0.55 if out > 3 else 0.35 if (x + y) % 4 == 0 else 0.2)
        if y == fh - 1:
            return mix(belly, shell[1], 0.45)
        # The plates run on over the edge, and the rim below them is toothed.
        if y == fh - 2:
            return shell[0]
        return seam if y == 0 or x % 6 == 5 else shell[2] if y == 1 and x % 6 in (1, 2, 3) else shell[1]

    def plastron(face, x, y, fw, fh):
        if face != "down":
            return mix(belly, skin[0], 0.35)
        middle = x == fw // 2
        return mix(belly, skin[0], 0.45) if middle or y % 4 == 3 else belly if 0 < x < fw - 1 else mix(belly, skin[0], 0.25)

    def knob(face, x, y, fw, fh):
        if face == "up":
            return shell[4] if x == 1 and 0 < y < fh - 1 else shell[3] if 0 < x < fw - 1 else shell[2]
        return shell[2] if y == 0 else shell[0]

    def hide(face, x, y, fw, fh):
        if face == "down":
            return belly
        spot = chance(x, y, seed, len(face))
        return skin[1] if spot < 0.22 else skin[3] if spot > 0.72 else skin[2]

    def head(face, x, y, fw, fh):
        out = min(x, fw - 1 - x)
        if face == "down":
            return (206, 132, 126)
        # As on the game's turtle the eyes sit at the corners: the dark on the front, the light on the side.
        if y == 1 and face == "front" and out == 0:
            return PUPIL
        if y == 1 and face in ("left", "right") and ahead(face, x, fw) == 0:
            return EYE_LIGHT
        if y == 0 and (face == "front" and out < 2 or face in ("left", "right") and ahead(face, x, fw) < 3):
            return skin[0]
        if y == fh - 1 and face != "up":
            return belly
        if face == "up":
            return skin[4] if out > 1 and chance(x, y, seed) > 0.35 else skin[2] if out else skin[1]
        return hide(face, x, y, fw, fh)

    def beak(face, x, y, fw, fh):
        horn = mix(belly, (92, 74, 48), 0.5)
        if face == "front" and y == 0 and x in (0, 3):
            return skin[0]
        return mix(horn, (44, 34, 26), 0.45) if y == fh - 1 and face != "up" else horn

    s = Sheet(seed, 128, even=True)
    s.img = s.img.crop((0, 0, 128, 64))
    s.box(0, 0, 19, 6, 20, dome)
    s.box(0, 27, 11, 3, 18, plastron)
    s.box(80, 0, 8, 5, 7, head)
    s.box(110, 0, 4, 3, 2, beak)
    s.box(110, 6, 3, 2, 4, knob)
    s.box(80, 13, 6, 1, 6, lambda face, x, y, fw, fh: (214, 138, 132) if face == "up" else mix(belly, skin[2], 0.25))
    s.box(105, 13, 1, 1, 2, lambda face, x, y, fw, fh: (240, 112, 124))
    s.box(60, 27, 4, 4, 5, hide)
    s.box(86, 27, 4, 3, 8, hide)
    s.box(111, 14, 1, 2, 7, lambda f, x, y, w, h: None if y == 0 and f != "up" and x % 3 == 2 or f == "up" and y % 3 == 2 else shell[1] if y else shell[3])
    s.box(86, 39, 2, 2, 6, hide)
    s.box(60, 37, 7, 2, 5, hide)
    s.box(60, 45, 5, 2, 6, hide)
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
    item_icons.nest((244, 240, 228), ((182, 160, 116), (150, 130, 92), (112, 94, 64)), True).save(TEXTURES / "item/snapping_turtle_nest.png")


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
    item_icons.nest((226, 220, 194), ((136, 118, 66), (100, 86, 48), (68, 58, 34))).save(TEXTURES / "item/alligator_nest.png")


def beaver(name, shades, cream, seed):
    steps = tones(*shades)
    fur = coat(steps, seed, 0.6, -0.9, tufts=0.7, belly=mix(cream, shades[1], 0.45))
    leather = tones((44, 38, 38), (66, 58, 56), (88, 78, 72))

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in ("left", "right") and y == 1 and a in (1, 2):
            return PUPIL if a == 1 else EYE_LIGHT
        if face == "down":
            return mix(cream, shades[1], 0.4)
        return fur(face, x, y, fw, fh)

    def muzzle(face, x, y, fw, fh):
        if face == "front" and y == 0 and x in (1, 2) or face == "up" and y == fh - 1 and x in (1, 2):
            return (42, 30, 28)
        if y == fh - 1 and face not in ("up", "down"):
            return mix(cream, shades[1], 0.55)
        return steps[2] if face == "up" else mix(cream, shades[1], 0.3)

    def teeth(face, x, y, fw, fh):
        return (232, 142, 52) if y == 0 or face != "front" else (206, 116, 36)

    def tail(face, x, y, fw, fh):
        # Scales, in rows set off like bricks.
        if face not in ("up", "down"):
            return leather[1]
        if (y == 0 or y == fh - 1) and x in (0, fw - 1) and face == "up" and y == 0:
            return leather[1]
        return leather[3] if (x + y % 2 * 1) % 2 == 0 and y % 2 == 0 else leather[1] if y % 2 else leather[2]

    def limb(face, x, y, fw, fh):
        return steps[1] if y < fh - 1 and face != "down" else steps[0]

    def stick(face, x, y, fw, fh):
        if face in ("left", "right"):
            return (188, 152, 98)
        return (104, 78, 47) if chance(x // 2, seed, 3) < 0.35 else (137, 103, 60)

    s = Sheet(seed, 64, even=True)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 8, 7, 11, fur)
    s.box(38, 0, 6, 5, 6, head)
    s.box(38, 11, 4, 3, 2, muzzle)
    s.box(50, 11, 2, 2, 1, teeth)
    s.box(56, 11, 2, 2, 1, lambda face, x, y, fw, fh: steps[0] if face == "front" and y else steps[1])
    s.box(0, 18, 6, 1, 9, tail)
    s.box(30, 18, 2, 3, 2, limb)
    s.box(38, 18, 3, 3, 4, limb)
    s.box(0, 28, 12, 1, 1, stick)
    s.save(name)


def kingfisher(name, back, breast, throat, bill, feet, seed, belted=False):
    steps = tones(*back)
    sides = ("left", "right")

    def body(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "up":
            return steps[4] if x in (1, 2) and not belted else steps[2]
        if face == "back" or face in sides and y == 0:
            return steps[2]
        if belted and (face == "down" and y > fh - 3 or face == "front" and y == 1 or face in sides and a == 1):
            return steps[1]
        return breast

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "down":
            return throat
        if face in sides:
            if y == 1 and a in (1, 2):
                return PUPIL if a == 1 else EYE_LIGHT
            if y == 3:
                return throat
            if y == 2 or y == 1 and a == 0:
                return throat if belted and a > 1 or a == fw - 1 else steps[2] if belted else breast
        if face == "front" and y == 3:
            return throat
        if face == "front" and y == 2 and x in (0, fw - 1) and not belted:
            return breast
        if belted and face == "back" and y == 3:
            return throat
        speck = not belted and (x + y * 2) % 4 == 0
        return steps[4] if speck and face in ("up", "back") else steps[2] if y or face in ("up", "back") else steps[1]

    def folded(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in sides:
            return steps[4] if y == 1 and a in (1, 3) else steps[1] if y == 2 else steps[2]
        return steps[2]

    def wing(face, x, y, fw, fh):
        if face not in ("up", "down"):
            return steps[1]
        out = fh - 1 - y if face == "up" else y
        return steps[0] if out == fh - 1 and x % 2 else steps[1] if out > 1 else steps[2]

    def fish(face, x, y, fw, fh):
        if face in ("front", "back"):
            side = x if face == "front" else fw - 1 - x
            if side == 0:
                return (98, 112, 122)
            return PUPIL if side == 4 and y == 0 else (196, 206, 208) if y else (134, 150, 160)
        return (134, 150, 160)

    s = Sheet(seed, 64, even=True)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 4, 4, 6, body)
    s.box(20, 0, 5, 4, 5, head)
    s.box(40, 0, 1, 1, 5, lambda face, x, y, fw, fh: mix(bill, (255, 255, 255), 0.12) if face == "up" else bill)
    s.box(40, 6, 3, 2, 1, lambda face, x, y, fw, fh: steps[2] if y == 0 or x == 1 else steps[1])
    s.box(50, 6, 3, 1, 2, lambda face, x, y, fw, fh: steps[1])
    s.box(0, 10, 1, 3, 5, folded)
    s.box(12, 10, 6, 1, 4, wing)
    s.box(34, 10, 5, 2, 1, fish)
    s.box(48, 10, 1, 2, 1, lambda face, x, y, fw, fh: feet)
    s.save(name)


def lodge():
    """Sticks laid crosswise with mud between them: the side, the top, and one stick for those that stand out."""
    mud = [(74, 58, 44), (62, 48, 37), (86, 68, 51)]
    bark = [((150, 116, 72), (118, 88, 54), (88, 65, 42)), ((128, 98, 62), (100, 75, 47), (76, 56, 37)), ((166, 134, 88), (134, 103, 64), (98, 74, 47))]
    cut, ring = (196, 164, 112), (160, 126, 80)

    def paint(name, seed, sticks):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), mud[int(chance(x // 2, y, seed) * 3)] + (255,))
        for n, (x, y, length, upright) in enumerate(sticks):
            light, base, dark = bark[int(chance(n, seed, 5) * 3)]
            for along in range(length):
                for across in range(2):
                    at = ((x + across) % 16, (y + along) % 16) if upright else ((x + along) % 16, (y + across) % 16)
                    colour = (light if chance(along // 2, n, seed) < 0.55 else base) if across == 0 else base if chance(along, n, seed + 1) < 0.5 else dark
                    if along == length - 1:
                        colour = cut if across == 0 else ring
                    img.putpixel(at, colour + (255,))
        img.save(TEXTURES / f"block/{name}.png")

    paint("beaver_lodge_side", 3, [(0, 0, 11, False), (12, 1, 9, False), (4, 3, 9, False), (13, 4, 8, False), (6, 6, 12, False), (2, 7, 5, False), (3, 9, 8, False), (12, 9, 7, False),
                                   (7, 11, 10, False), (1, 12, 6, False), (2, 14, 9, False), (12, 14, 6, False)])
    paint("beaver_lodge_top", 4, [(0, 1, 12, False), (13, 0, 9, True), (2, 4, 9, False), (1, 6, 8, True), (4, 7, 11, False), (10, 9, 7, True), (4, 10, 6, False), (3, 13, 11, False), (14, 10, 6, True), (7, 12, 6, False)])
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            light, base, dark = bark[0]
            colour = (cut if (x + y) % 2 == 0 else ring) if x >= 14 and y >= 14 else (light if chance(x // 2, y // 2, 8) < 0.6 else base) if y % 2 == 0 else (base if chance(x, y // 2, 9) < 0.6 else dark)
            img.putpixel((x, y), colour + (255,))
    img.save(TEXTURES / "block/beaver_lodge_stick.png")


if __name__ == "__main__":
    alligator("alligator", (62, 70, 42), (76, 80, 50), (122, 116, 80), (34, 40, 26), (150, 128, 52), 3, (92, 122, 48))
    alligator("alligator_mud", (74, 60, 46), (88, 72, 54), (126, 108, 82), (42, 34, 28), (146, 116, 58), 5)
    alligator("alligator_river", (78, 76, 60), (96, 92, 72), (138, 130, 102), (46, 46, 38), (150, 132, 70), 6)
    alligator("alligator_pale", (214, 208, 186), (226, 220, 200), (240, 236, 222), (172, 160, 140), (196, 92, 92), 4)
    nest()

    hippo("hippo", ((86, 69, 76), (134, 110, 114), (164, 138, 138)), (196, 148, 140), 11)
    otter("otter", ((76, 52, 38), (124, 88, 60), (158, 118, 82)), (226, 204, 170), 21)
    capybara("capybara", ((112, 76, 48), (162, 116, 72), (194, 148, 98)), (190, 152, 106), (104, 74, 54), 31)
    heron("heron", (138, 150, 166), (232, 234, 232), (42, 46, 60), (222, 170, 70), (148, 128, 84), 41)
    heron("heron_white", (240, 240, 236), (250, 250, 246), (206, 208, 206), (232, 182, 58), (44, 42, 44), 42)
    snapping_turtle("snapping_turtle", ((44, 60, 40), (86, 100, 54), (146, 146, 82)), ((58, 84, 48), (98, 126, 68), (142, 162, 96)), (204, 190, 146), (72, 122, 62), 51)
    turtle_nest()
    beaver("beaver", ((74, 48, 32), (112, 74, 46), (146, 102, 66)), (190, 150, 108), 81)
    lodge()
    kingfisher("kingfisher", ((22, 84, 138), (36, 128, 188), (98, 206, 236)), (226, 124, 48), (242, 236, 222), (44, 42, 50), (206, 78, 48), 82)
    kingfisher("kingfisher_belted", ((62, 80, 104), (94, 118, 146), (134, 156, 178)), (236, 238, 238), (244, 244, 240), (48, 48, 56), (84, 80, 84), 83, True)
    catfish("catfish", (104, 100, 74), (206, 196, 162), (52, 50, 40), 61)
    catfish("catfish_old", (78, 82, 76), (176, 172, 150), (34, 36, 34), 62, True)
    piranha("piranha", ((70, 82, 96), (128, 144, 154), (184, 198, 200)), (214, 78, 48), 71)
    fish_item("catfish", item_icons.CATFISH,
              {"o": (54, 49, 34), "b": (112, 106, 74), "s": (82, 77, 54), "m": (142, 134, 98), "l": (212, 202, 166), "e": (14, 14, 12), "w": (84, 76, 54)})
    fish_item("piranha", item_icons.PIRANHA,
              {"o": (50, 56, 70), "b": (126, 140, 150), "g": (176, 188, 192), "r": (206, 72, 50), "e": (14, 14, 16), "w": (246, 244, 232)})

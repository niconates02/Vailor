"""The Semblant's true skin, stitched to the parts it kept. Box corners match SemblantModel."""
from PIL import Image

from canvas import box, save, vary

SKIN = [(196, 176, 160), (188, 167, 151), (204, 185, 169)]
BRUISE = [(156, 130, 126), (146, 120, 118)]
SEAM = (58, 34, 34)
THREAD = (38, 30, 30)
WOOL = [(214, 209, 197), (202, 196, 183), (224, 220, 210)]
WOOL_SHADE = (172, 164, 150)
COW = [(74, 54, 40), (64, 46, 34)]
PINK = [(206, 146, 140), (196, 134, 130)]
HOOF = [(52, 45, 42), (62, 54, 50)]
DARK = (28, 12, 14)
WET = (58, 36, 40)
TOOTH = (168, 156, 140)
HORN, HORN_TIP = (188, 176, 150), (120, 108, 90)
FINGER, NAIL = (70, 50, 52), (30, 24, 24)
HAND = (84, 62, 64)


def draw(rng):
    img = Image.new("RGBA", (128, 64))

    def skin(face, x, y):
        return vary(rng, BRUISE[(x + y) % 2] if face == "bottom" or rng.random() < 0.06 else rng.choice(SKIN), 3)

    def chest(face, x, y):
        side = face in ("left", "right")
        if side and y in (2, 4) and x % 4:
            return vary(rng, BRUISE[0])
        if face == "bottom" and x in (3, 4):
            return vary(rng, SEAM if x == 3 or y % 2 else THREAD)
        return vary(rng, BRUISE[0], 4) if side and y > 4 else skin(face, x, y)

    def wool(face, x, y):
        if (x * 7 + y * 5) % 13 == 0:
            return vary(rng, WOOL_SHADE)
        return vary(rng, WOOL[((x // 2) * 3 + (y // 2) * 5 + (x * y) % 2) % 3], 5)

    def waist(face, x, y):
        rib = (x if face == "top" else y) % 2 and face != "front"
        return vary(rng, BRUISE[0]) if rib else skin(face, x, y)

    def rump(face, x, y):
        """Half of it is still cow."""
        if face in ("top", "left") or (face == "back" and x < 4):
            return vary(rng, rng.choice(COW)) if (x * 3 + y * 2) % 17 < 12 else vary(rng, WOOL[1])
        if (face == "back" and x == 4) or (face == "right" and y == 0):
            return vary(rng, SEAM if y % 2 else THREAD)
        return skin(face, x, y)

    def empty_face(face, x, y):
        """A cow's face with nothing behind it: blaze, eye holes and muzzle, the same from either side."""
        if face not in ("left", "right"):
            return vary(rng, COW[1])
        if y in (2, 3) and x in (0, 1, 4, 5) and not (y == 3 and x in (0, 5)):
            return None
        if y >= 6:
            return vary(rng, DARK if y == 7 and x in (1, 4) else PINK[0])
        return vary(rng, WOOL[0] if x in (2, 3) else COW[0])

    def neck(face, x, y):
        if face == "bottom" and x == 1:
            return vary(rng, SEAM)
        return vary(rng, BRUISE[1]) if y % 4 == 3 and face == "top" else skin(face, x, y)

    def jaw(inside, split):
        def shade(face, x, y):
            if face == inside:
                if y in (0, 5):
                    return vary(rng, WET)
                if x % 2 == 0 and y in (1, 4):
                    return vary(rng, TOOTH)
                return vary(rng, DARK if (x + y) % 3 else WET)
            if x == split and face == "front":
                return vary(rng, SEAM if y % 2 else THREAD)
            if x == split and face == "top":
                return vary(rng, SEAM if y % 3 else THREAD)
            return skin(face, x, y)
        return shade

    def ear(face, x, y):
        return vary(rng, PINK[0] if face == "front" and y == 1 else COW[0])

    def upper_arm(face, x, y):
        return vary(rng, SEAM) if y == 5 else skin(face, x, y)

    def forearm(face, x, y):
        if y == 0:
            return vary(rng, THREAD)
        dark = max(0, (y - 9) / 8)
        return vary(rng, tuple(int(a * (1 - dark) + b * dark) for a, b in zip(rng.choice(SKIN), HAND)), 3)

    def cow_leg(face, x, y):
        return vary(rng, rng.choice(COW)) if (x * 5 + y * 3) % 13 < 9 else vary(rng, WOOL[1])

    def pig_leg(face, x, y):
        return vary(rng, SEAM) if y == 0 else vary(rng, rng.choice(PINK), 4)

    box(img, 0, 0, 8, 7, 9, chest)
    box(img, 34, 0, 10, 5, 6, wool)
    box(img, 66, 0, 5, 4, 4, wool)
    box(img, 84, 0, 4, 4, 8, waist)
    box(img, 108, 0, 1, 9, 6, empty_face)
    box(img, 0, 16, 7, 7, 8, rump)
    box(img, 110, 16, 1, 6, 1, lambda *_: vary(rng, PINK[1]))
    box(img, 114, 16, 1, 5, 1, lambda *_: vary(rng, PINK[0]))
    box(img, 30, 16, 3, 3, 8, neck)
    box(img, 52, 16, 3, 4, 4, lambda *_: vary(rng, DARK))
    box(img, 66, 16, 3, 6, 9, jaw("right", 0))
    box(img, 66, 31, 3, 6, 9, jaw("left", 2))
    box(img, 102, 16, 5, 3, 1, ear)
    box(img, 102, 20, 2, 4, 2, lambda face, x, y: vary(rng, HORN if y > 1 else HORN_TIP))
    box(img, 0, 32, 3, 11, 3, upper_arm)
    box(img, 12, 32, 2, 18, 2, forearm)
    box(img, 20, 32, 1, 5, 1, lambda face, x, y: vary(rng, FINGER if y < 4 else NAIL))
    box(img, 36, 32, 3, 8, 3, cow_leg)
    box(img, 48, 32, 2, 13, 2, cow_leg)
    box(img, 56, 32, 3, 3, 3, lambda face, x, y: vary(rng, HOOF[y % 2]))
    box(img, 96, 32, 4, 7, 4, pig_leg)
    box(img, 112, 32, 3, 13, 3, pig_leg)
    box(img, 96, 43, 3, 2, 4, lambda face, x, y: DARK if face == "front" and x == 1 else vary(rng, HOOF[0]))
    save(img, "entity/semblant.png")

"""The Cortege's skin: grave cloth wound in bands, cord, bog-dark hands, and the same lantern it leaves behind. Box corners match CortegeModel."""
from PIL import Image

from canvas import box, save, vary

CLOTH = [(176, 174, 160), (164, 162, 150), (186, 184, 170)]
FOLD = (118, 116, 110)
DAMP = [(112, 114, 104), (96, 98, 88), (82, 82, 72)]
CORD = [(104, 84, 60), (78, 62, 44)]
SKIN = [(96, 92, 88), (82, 78, 76), (70, 66, 66)]
WOOD = [(66, 56, 48), (54, 45, 39), (76, 65, 55)]
IRON = [(74, 80, 88), (62, 67, 74), (46, 50, 56)]
GLASS = [(238, 248, 236), (195, 217, 207), (150, 178, 174)]


def draw(rng):
    img = Image.new("RGBA", (128, 64))
    glow = Image.new("RGBA", (128, 64))

    def wound(damp_from=99, slant=3, holes=0):
        """Bands that run round at a slant, each with a shadow under its edge. Wet and dirty from damp_from down."""
        starts = {"right": 0, "front": 6, "left": 12, "back": 18}

        def shade(face, x, y):
            if face not in starts:
                return vary(rng, CLOTH[(x + y) % 3], 4)
            band = (y * 2 + (starts[face] + x) // slant) % 7
            if y + rng.randint(-1, 1) >= damp_from:
                return vary(rng, DAMP[min(2, max(0, y - damp_from) // 2)] if band else DAMP[2], 5)
            return vary(rng, FOLD if band == 0 else CLOTH[2] if band == 1 else CLOTH[(band // 3) % 2], 4)
        return shade

    def cord(face, x, y):
        return vary(rng, CORD[(x + y) % 2], 5)

    def strip(length, ragged=2):
        """A loose end: darker towards the bottom, and frayed."""
        ends = [length - rng.randint(0, ragged) for _ in range(12)]

        def shade(face, x, y):
            if face in ("front", "back") and y >= ends[x]:
                return None
            if face == "bottom":
                return None
            return vary(rng, FOLD if x == 0 and y % 3 else CLOTH[1] if y < length * .6 else DAMP[0], 5)
        return shade

    def trailing(ragged):
        def shade(face, x, y):
            if ragged and face in ("top", "bottom") and y < 2 and rng.random() < .5:
                return None
            return vary(rng, DAMP[(x + y) % 2] if not ragged else DAMP[1 + (x + y) % 2], 5)
        return shade

    def skin(face, x, y):
        return vary(rng, SKIN[min(2, y // 3)], 5)

    def finger(face, x, y):
        if face in ("front", "back") and x == 0 and y >= 5:
            return vary(rng, SKIN[2], 3)
        return vary(rng, SKIN[min(2, y // 3)], 5)

    def wood(face, x, y):
        return vary(rng, WOOD[2] if y % 9 == 4 else WOOD[(x + y // 2) % 2], 4)

    def iron(face, x, y):
        return vary(rng, IRON[(x + y) % 3], 3)

    def lamp(face, x, y):
        if face in ("top", "bottom") or x in (0, 3) or y in (0, 4):
            return vary(rng, IRON[(x + y) % 2], 3)
        return GLASS[0]

    def light(face, x, y):
        if face in ("top", "bottom") or x in (0, 3) or y in (0, 4):
            return None
        return GLASS[0] if y > 1 else GLASS[1]

    box(img, 0, 0, 6, 12, 5, wound(7))
    box(img, 0, 17, 7, 1, 6, cord)
    box(img, 26, 17, 5, 1, 7, trailing(False))
    box(img, 50, 17, 4, 1, 7, trailing(True))
    box(img, 22, 0, 7, 9, 5, wound())
    box(img, 0, 24, 8, 1, 6, cord)
    box(img, 46, 0, 8, 7, 6, wound(slant=2))
    box(img, 28, 26, 3, 8, 3, wound())
    box(img, 40, 26, 2, 9, 1, finger)
    box(img, 0, 31, 5, 8, 6, wound(slant=4))
    box(img, 22, 37, 6, 1, 7, cord)
    box(img, 48, 26, 3, 2, 3, wound())
    box(img, 60, 26, 6, 9, 1, strip(9))
    for i in range(3):
        box(img, 74 + 6 * i, 26, 2, 9 + 3 * i, 1, strip(9 + 3 * i, 3))
    box(img, 48, 36, 3, 9, 3, wound())
    box(img, 60, 37, 2, 5, 2, skin)
    box(img, 100, 0, 1, 32, 1, wood)
    box(img, 104, 0, 1, 4, 1, wood)
    box(img, 104, 6, 1, 5, 1, wood)
    box(img, 108, 0, 1, 3, 1, iron)
    box(img, 108, 5, 3, 1, 3, iron)
    box(img, 108, 10, 4, 5, 4, lamp)
    box(img, 108, 20, 5, 1, 5, iron)
    box(glow, 108, 10, 4, 5, 4, light)
    save(img, "entity/cortege.png")
    save(glow, "entity/cortege_eyes.png")

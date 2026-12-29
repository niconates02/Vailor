"""The Latchwight's skin: grey plaster over laths, iron knuckles and an old painted door panel. Box corners match LatchwightModel."""
from PIL import Image

from canvas import box, save, vary

PLASTER = [(158, 158, 148), (146, 147, 140), (168, 167, 156)]
STAIN = [(124, 126, 122), (112, 113, 108)]
LATH = [(98, 84, 66), (84, 71, 56)]
CRACK = (52, 50, 50)
IRON = [(58, 60, 66), (72, 75, 82), (46, 47, 52)]
PAINT = [(88, 116, 111), (80, 107, 104), (97, 125, 118)]
PAINT_LOW = (54, 76, 76)
PAINT_HIGH = (122, 148, 138)
BARE = [(134, 116, 92), (120, 103, 80)]
BRASS = [(196, 156, 74), (158, 120, 52)]
VOID = [(13, 12, 14), (18, 16, 19), (9, 9, 11)]


def draw(rng):
    img = Image.new("RGBA", (128, 64))

    def plaster(bare):
        """Falls away in patches and shows the laths it was spread on. bare: how much of it is gone, 0 to 1."""
        gone = {(x // 2, y // 2) for x in range(40) for y in range(40) if rng.random() < bare}

        def shade(face, x, y):
            key = (x + len(face) * 7) // 2 % 20, y // 2
            if key in gone:
                return vary(rng, CRACK if y % 3 == 2 else LATH[y % 2], 4)
            if (key[0], key[1] - 1) in gone and y % 2 == 0:
                return vary(rng, STAIN[1], 4)
            return vary(rng, STAIN[0] if (x * 3 + y * 5 + len(face)) % 11 == 0 else PLASTER[(x // 2 + y // 3) % 3], 5)
        return shade

    def bone(iron_from, bare=.08):
        skin = plaster(bare)

        def shade(face, x, y):
            return vary(rng, IRON[(x + y) % 3], 4) if face not in ("top", "bottom") and y >= iron_from else skin(face, x, y)
        return shade

    def iron(face, x, y):
        return vary(rng, IRON[(x + y) % 3], 4)

    def beam(face, x, y):
        if face in ("left", "right"):
            return vary(rng, LATH[(x + y) % 2], 4)
        return vary(rng, CRACK if (y == 2 and x % 7 < 4) or x in (2, 17) else LATH[(x // 5 + y) % 2], 5)

    def hollow(face, x, y):
        if face == "front":
            return vary(rng, VOID[(x * 2 + y) % 3], 2)
        return vary(rng, LATH[1] if x % 3 else CRACK, 4)

    chipped = {(rng.randrange(10), rng.randrange(15)) for _ in range(20)} | {(0, 13), (1, 14), (0, 14), (9, 0), (8, 0)}

    def panel(face, x, y):
        if face != "front":
            return vary(rng, BARE[(x + y // 4) % 2] if face != "back" else VOID[2], 5)
        inside = 2 <= x <= 7 and (2 <= y <= 6 or 9 <= y <= 12)
        if inside:
            top, bottom = (2, 6) if y <= 6 else (9, 12)
            colour = PAINT_LOW if x == 2 or y == top else PAINT_HIGH if x == 7 or y == bottom else PAINT[(x + y) % 3]
        else:
            colour = PAINT[(x // 3 + y // 4) % 3]
        if (x, y) in chipped:
            colour = BARE[(x + y) % 2]
        return vary(rng, colour, 4)

    def brass(face, x, y):
        return vary(rng, BRASS[(x + y) % 2], 5)

    box(img, 0, 0, 6, 5, 4, plaster(.1))
    box(img, 0, 9, 4, 12, 3, plaster(.35))
    box(img, 14, 9, 1, 9, 1, lambda f, x, y: vary(rng, LATH[y % 2], 5))
    box(img, 20, 0, 8, 11, 5, plaster(.18))
    box(img, 46, 0, 20, 4, 4, beam)
    box(img, 46, 8, 2, 8, 2, plaster(.2))
    box(img, 54, 8, 8, 13, 2, hollow)
    box(img, 76, 8, 10, 15, 1, panel)
    box(img, 100, 8, 2, 2, 2, brass)
    # A keyhole under the knob. The front of the panel starts at x 77, y 9.
    for x, y in ((85, 20), (85, 21)):
        img.putpixel((x, y), (*VOID[2], 255))
    box(img, 0, 26, 3, 18, 3, bone(16))
    box(img, 12, 26, 2, 18, 2, bone(15))
    box(img, 20, 26, 4, 4, 2, bone(2, 0))
    box(img, 32, 26, 1, 5, 1, bone(3, 0))
    box(img, 36, 26, 1, 5, 1, iron)
    box(img, 40, 26, 3, 12, 3, bone(10))
    box(img, 52, 26, 2, 15, 2, bone(12))
    box(img, 60, 26, 3, 1, 5, iron)
    save(img, "entity/latchwight.png")

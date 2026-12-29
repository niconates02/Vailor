"""The Undermire's skin: swamp on top, something pale and ribbed beneath. Box corners match UndermireModel."""
from PIL import Image

from canvas import box, save, vary

MUD = [(62, 53, 44), (54, 46, 39), (70, 60, 49)]
SLICK = (44, 38, 34)
MOSS = [(74, 86, 44), (62, 74, 38), (88, 100, 54)]
WEED = [(58, 66, 40), (50, 57, 37)]
PALE = [(170, 164, 138), (158, 152, 128), (180, 174, 150)]
FOLD = (112, 104, 86)
DEEP = (40, 26, 28)
SORE = (138, 98, 88)
ROOT = [(76, 62, 46), (66, 54, 41), (87, 72, 54)]
PAD = [(52, 98, 42), (46, 88, 38), (60, 110, 50)]
VEIN = (78, 128, 62)
DRUM = [(196, 188, 158), (184, 175, 146)]


def draw(rng):
    img = Image.new("RGBA", (128, 128))

    def patches(count, width, height):
        return [(rng.uniform(0, width), rng.uniform(0, height), rng.uniform(2, 4.5)) for _ in range(count)]

    turf = patches(9, 20, 20)

    def mud(x, y):
        return vary(rng, SLICK if (x * 5 + y * 11) % 19 == 0 else MUD[(x // 3 + y // 2) % 3], 4)

    def on_top(x, y):
        """Moss in patches that thin out at the edge."""
        for px, py, size in turf:
            away = ((x - px) ** 2 + (y - py) ** 2) ** 0.5
            if away < size - 1 or (away < size and rng.random() < 0.5):
                return vary(rng, rng.choice(MOSS), 5)
        return mud(x, y)

    def dripping(face, x, y, deepest):
        """Weed hanging down from the top edge, each strand its own length."""
        length = 1 + (x * 7 + len(face) * 3) % deepest
        return vary(rng, WEED[x % 2], 4) if y < length else mud(x, y)

    def skirt(face, x, y):
        return on_top(x, y) if face == "top" else dripping(face, x, y, 5)

    def mantle(face, x, y):
        if face == "top":
            return on_top(x, y)
        if face != "bottom":
            return dripping(face, x, y, 5)
        # Ribs that curve away from a slit down the middle, inside a rim of mud.
        middle = abs(x - 8.5)
        rim = min(x, 17 - x, y, 17 - y)
        if rim == 0 or (rim == 1 and (x + y) % 3):
            return mud(x, y)
        if middle < 1 and 3 < y < 15:
            return vary(rng, DEEP, 3)
        if middle < 2 and 3 < y < 15:
            return vary(rng, SORE, 5)
        return vary(rng, FOLD if (y + int(middle / 2.5)) % 3 == 0 else rng.choice(PALE), 4)

    def tips(face, x, y):
        """The corners of the turned slab that show beyond the mantle carry its colours on."""
        if face != "bottom":
            return mantle(face, x, y)
        return vary(rng, FOLD if (x + y) % 3 == 0 else rng.choice(PALE), 4)

    def column(width):
        def shade(face, x, y):
            if face in ("top", "bottom"):
                return mud(x, y)
            inside = abs(x - (width - 1) / 2) < width / 2 - 2 - (y % 3 == 0)
            if face == "front" and inside:
                return vary(rng, FOLD if y % 3 == 2 else rng.choice(PALE), 4)
            return vary(rng, SLICK) if y % 5 == 4 else mud(x, y)
        return shade

    def lump(face, x, y):
        return vary(rng, rng.choice(MOSS), 5) if face == "top" and (x * 3 + y * 5) % 11 < 7 else dripping(face, x, y, 3)

    def root(face, x, y):
        return vary(rng, SLICK if y % 6 == 5 else ROOT[(x + y // 3) % 3], 4)

    def pad(face, x, y):
        cx, cy = x - 3.5, y - 3.5
        if cx * cx + cy * cy > 16.5 or (abs(cx) < 0.6 * -cy and cy < -0.4 and abs(cx) < 1.2):
            return None
        return vary(rng, VEIN if abs(abs(cx) - abs(cy)) < 0.5 else rng.choice(PAD), 4)

    def drum(face, x, y):
        if face not in ("left", "right"):
            return vary(rng, SLICK)
        edge = min(x, 5 - x, y, 5 - y)
        if edge == 0:
            return None if x in (0, 5) and y in (0, 5) else vary(rng, SLICK)
        return vary(rng, DRUM[edge - 1])

    blades = [3, 0, 4, 1, 5, 2, 0, 4]

    def moss(face, x, y):
        blade = x if face == "front" else 7 - x
        return vary(rng, MOSS[blade % 3], 6) if y >= blades[blade] else None

    box(img, 0, 0, 20, 8, 20, skirt)
    box(img, 0, 28, 18, 6, 18, mantle)
    box(img, 60, 98, 17, 7, 17, skirt)
    box(img, 0, 98, 15, 5, 15, tips)
    box(img, 0, 54, 16, 10, 14, column(16))
    box(img, 60, 54, 13, 10, 11, column(13))
    box(img, 0, 78, 10, 10, 9, column(10))
    box(img, 80, 0, 8, 4, 9, lump)
    box(img, 80, 13, 6, 3, 6, lump)
    box(img, 80, 22, 8, 7, 0, moss)
    box(img, 96, 22, 2, 7, 2, root)
    box(img, 40, 78, 3, 14, 3, root)
    box(img, 52, 78, 2, 14, 2, root)
    box(img, 60, 78, 1, 6, 1, root)
    box(img, 64, 78, 8, 0, 8, pad)
    box(img, 96, 78, 1, 6, 6, drum)
    box(img, 110, 78, 1, 10, 1, lambda face, x, y: vary(rng, WEED[y % 2]))
    save(img, "entity/undermire.png")

"""The Snuffwick's skin: old tallow gone grey and sooty, burnt wick, two sparks. Box corners match SnuffwickModel."""
from PIL import Image

from canvas import box, save, vary

TALLOW = [(196, 182, 146), (184, 168, 130), (206, 194, 162)]
OLD = [(150, 130, 96), (132, 112, 82)]
SOOT = [(44, 38, 34), (58, 49, 42)]
CHAR = [(34, 29, 28), (46, 39, 36), (26, 22, 22)]
ASH = (92, 84, 78)
SPARK = [(176, 74, 24), (138, 48, 16)]
HEART = (222, 122, 48)


def draw(rng):
    img = Image.new("RGBA", (64, 48))
    glow = Image.new("RGBA", (64, 48))

    def wax(seed):
        """Pale runs that hang down over older, dirtier wax; the hollow at the top is black round the wick."""
        runs = [(seed * 7 + i * 5) % 6 + 1 + (i % 3) * 2 for i in range(24)]

        def shade(face, x, y, start={"right": 0, "front": 6, "left": 12, "back": 18}):
            if face == "bottom":
                return vary(rng, SOOT[(x + y) % 2], 4)
            if face == "top":
                return vary(rng, TALLOW[2] if min(x, y) == 0 or (x + y) % 5 == 4 else SOOT[(x + y) % 2], 4)
            end = runs[(start[face] + x) % 24]
            if y == 0:
                return vary(rng, TALLOW[2], 5)
            if y < end:
                return vary(rng, TALLOW[(start[face] + x) % 2], 4)
            if y == end:
                return vary(rng, (222, 212, 184), 3)
            return vary(rng, OLD[1] if y == end + 1 else OLD[0], 6)
        return shade

    def wick(face, x, y):
        return vary(rng, ASH if (x + y * 2) % 7 == 0 else CHAR[(x + y) % 3], 4)

    box(img, 0, 0, 6, 11, 6, wax(1))
    box(img, 24, 0, 4, 8, 4, wax(2))
    box(img, 40, 0, 4, 6, 4, wax(3))
    box(img, 24, 12, 3, 5, 3, wax(4))
    box(img, 0, 17, 8, 2, 8, wax(5))
    for i in range(5):
        box(img, 40 + 4 * i, 12, 1, 3 + i % 3, 1, wax(6 + i))
    box(img, 16, 28, 1, 3, 1, wick)
    for u in (0, 4, 8, 12):
        box(img, u, 28, 1, 16, 1, wick)

    def spark(face, x, y):
        return HEART if (x + y) % 2 == 0 and face in ("front", "top") else SPARK[(x + y) % 2]
    box(img, 20, 28, 1, 1, 1, spark)
    box(glow, 20, 28, 1, 1, 1, spark)
    save(img, "entity/snuffwick.png")
    save(glow, "entity/snuffwick_eyes.png")

"""Torches and lanterns that have been put out, laid out for the game's own torch and lantern shapes."""
from PIL import Image

from canvas import save, vary

STICK = [(110, 86, 54), (88, 67, 41), (126, 101, 66)]
HEADS = {"": (52, 46, 43), "soul_": (46, 54, 56), "copper_": (50, 56, 48)}
SOOT = (24, 21, 21)
# Frame, its shadow, and the dead glass between.
LANTERNS = {
    "": ((74, 78, 90), (48, 51, 61), (58, 50, 42)),
    "soul_": ((70, 76, 86), (45, 50, 59), (38, 54, 58)),
    "copper_": ((172, 98, 72), (124, 68, 52), (56, 48, 42)),
    "exposed_copper_": ((150, 112, 94), (108, 82, 70), (55, 50, 45)),
    "weathered_copper_": ((92, 132, 98), (64, 96, 74), (46, 54, 46)),
    "oxidized_copper_": ((74, 146, 120), (50, 104, 88), (42, 56, 52)),
}


def torch(rng, head):
    img = Image.new("RGBA", (16, 16))
    for y in range(6, 16):
        for x in (7, 8):
            colour = vary(rng, SOOT, 3) if y == 6 or (x, y) == (8, 7) else vary(rng, head, 4) if y <= 8 else vary(rng, STICK[(x + y) % 3], 4)
            img.putpixel((x, y), (*colour, 255))
    return img


def lantern(rng, frame, shadow, glass):
    img = Image.new("RGBA", (16, 16))

    def put(x, y, colour):
        img.putpixel((x, y), (*vary(rng, colour, 4), 255))
    # The four sides: two posts, a rim above and below, a smoked pane with the black wick behind it.
    for y in range(2, 9):
        for x in range(6):
            rim = y in (2, 8) or x in (0, 5)
            put(x, y, (shadow if y == 8 or x == 5 else frame) if rim else SOOT if y == 3 or x in (2, 3) and y in (5, 6) else glass)
    for y in range(9, 15):
        for x in range(6):
            put(x, y, frame if x in (0, 5) or y in (9, 14) else shadow)
    for x in range(1, 5):
        put(x, 0, frame)
        put(x, 1, shadow)
    # Links, one way round and the other.
    for x, y in [(11, 1), (12, 1), (13, 1), (11, 2), (13, 2), (12, 3), (12, 4),
                 (12, 6), (12, 7), (11, 8), (13, 8), (11, 9), (13, 9), (11, 10), (12, 10), (13, 10), (11, 11), (13, 11)]:
        put(x, y, frame if (x + y) % 2 else shadow)
    return img


def draw(rng):
    for kind, head in HEADS.items():
        save(torch(rng, head), f"block/unlit_{kind}torch.png")
    for kind, colours in LANTERNS.items():
        save(lantern(rng, *colours), f"block/unlit_{kind}lantern.png")

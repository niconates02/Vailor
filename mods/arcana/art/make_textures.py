"""Draws every arcana texture from scratch. Run from anywhere: python make_textures.py"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).parents[1] / "src/main/resources/assets/vailor_arcana/textures/block"
STONE = [(62, 68, 82), (70, 77, 92), (78, 86, 101), (87, 95, 110)]
DARK, EDGE = (43, 47, 59), (108, 117, 132)
CLAY, CLAY_LIGHT = (150, 84, 58), (186, 112, 74)
ASH = [(52, 48, 50), (66, 61, 62), (84, 78, 76)]
EMBER = [(196, 72, 28), (238, 128, 40), (255, 190, 84), (255, 232, 160)]


def stone(seed):
    rng = random.Random(seed)
    img = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), rng.choices(STONE, (2, 5, 4, 1))[0])
    return img


def row(img, y, colour, x0=0, x1=16):
    for x in range(x0, x1):
        img.putpixel((x, y), colour)


def frame(img, colour):
    for i in range(16):
        for p in ((i, 0), (i, 15), (0, i), (15, i)):
            img.putpixel(p, colour)


def side(seed, courses):
    """Stone courses with a clay band of small house shapes: the hearth motif."""
    img = stone(seed)
    row(img, 0, EDGE)
    for y in courses:
        row(img, y, DARK)
    for left in (1, 6, 11):
        for dx, dy in ((2, 0), (1, 1), (2, 1), (3, 1), (1, 2), (3, 2), (1, 3), (3, 3)):
            img.putpixel((left + dx - 1 + 0, 6 + dy), CLAY_LIGHT if dy < 2 else CLAY)
    row(img, 15, DARK)
    return img


def altar_top():
    """Four clay paths run from the edges to the bowl, one for each pedestal."""
    img = stone(3)
    frame(img, EDGE)
    for i in range(1, 15):
        if not 4 <= i <= 11:
            for lane in (7, 8):
                img.putpixel((i, lane), CLAY)
                img.putpixel((lane, i), CLAY)
    for i in range(4, 12):
        for p in ((i, 4), (i, 11), (4, i), (11, i)):
            img.putpixel(p, DARK)
    return img


def pedestal_top():
    img = stone(4)
    frame(img, DARK)
    for i in range(3, 13):
        for p in ((i, 3), (i, 12), (3, i), (12, i)):
            img.putpixel(p, CLAY)
    for p in ((3, 3), (3, 12), (12, 3), (12, 12)):
        img.putpixel(p, CLAY_LIGHT)
    return img


def bowl(colours, seed):
    rng = random.Random(seed)
    img = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            closeness = 1 - min(1, ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 6)
            step = closeness * (len(colours) - 1) + rng.uniform(-0.7, 0.7)
            img.putpixel((x, y), colours[max(0, min(len(colours) - 1, round(step)))])
    return img


OUT.mkdir(parents=True, exist_ok=True)
for name, image in {
    "ritual_altar_side": side(1, (4, 11)),
    "ritual_altar_top": altar_top(),
    "ritual_altar_bowl": bowl(ASH, 5),
    "ritual_altar_bowl_lit": bowl(EMBER, 6),
    "offering_pedestal_side": side(2, (3, 12)),
    "offering_pedestal_top": pedestal_top(),
}.items():
    image.save(OUT / f"{name}.png")

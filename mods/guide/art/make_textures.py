"""Draws the book's pages and its item. Everything here is our own work: python make_textures.py"""
import random
from pathlib import Path
from PIL import Image, ImageDraw

ART = Path(__file__).parent
OUT = ART.parent / "src/main/resources/assets/vailor_guide/textures"
PAPER, SHADE, LINE = (247, 236, 206), (232, 216, 178), (214, 194, 150)
LEATHER, DARK, EDGE = (38, 92, 74), (24, 62, 50), (15, 40, 33)
GOLD, GOLD_DARK = (226, 184, 82), (168, 124, 44)
PAGE_W, PAGE_H = 148, 196


def paper(d, x0, y0, x1, y1, rng, fold):
    d.rectangle((x0, y0, x1, y1), PAPER)
    for _ in range((x1 - x0) * (y1 - y0) // 60):
        x, y = rng.randrange(x0, x1 - 2), rng.randrange(y0, y1)
        d.line((x, y, x + rng.randrange(1, 3), y), (243, 230, 197))
    d.rectangle((x0, y0, x1, y1), outline=SHADE)
    d.line((x0, y1, x1, y1), LINE)
    for i, tone in enumerate(((205, 184, 140), (221, 203, 163), (233, 218, 182), (241, 228, 196))):
        x = x1 - i if fold == "right" else x0 + i
        d.line((x, y0 + 1, x, y1 - 1), tone)


def corner(d, x, y, dx, dy):
    d.line((x, y, x + 9 * dx, y), GOLD); d.line((x, y, x, y + 9 * dy), GOLD)
    for i in range(1, 7):
        d.line((x + dx, y + i * dy, x + (7 - i) * dx, y + i * dy), GOLD if i < 3 else GOLD_DARK)


def cover(d, w):
    d.rounded_rectangle((0, 0, w - 1, PAGE_H - 1), 3, LEATHER, EDGE)
    d.rectangle((2, 2, w - 3, PAGE_H - 3), outline=DARK)
    for x, dx in ((1, 1), (w - 2, -1)):
        for y, dy in ((1, 1), (PAGE_H - 2, -1)):
            corner(d, x, y, dx, dy)


def pages():
    rng = random.Random(26)
    sheet = Image.new("RGBA", (512, 512))
    d = ImageDraw.Draw(sheet)
    cover(d, 2 * PAGE_W)
    for i in (2, 1, 0):
        paper(d, 5 + i, 5 + i, PAGE_W - 1, PAGE_H - 6 - (2 - i), rng, "right")
        paper(d, PAGE_W, 5 + i, 2 * PAGE_W - 6 - i, PAGE_H - 6 - (2 - i), rng, "left")
    one = Image.new("RGBA", (PAGE_W, PAGE_H))
    o = ImageDraw.Draw(one)
    cover(o, PAGE_W)
    for i in (2, 1, 0):
        paper(o, 5, 5 + i, PAGE_W - 6 - i, PAGE_H - 6 - (2 - i), rng, "left")
    sheet.paste(one, (0, 200))
    # Tabs: at rest, and of the chapter that is open.
    for i, (tone, rim, width) in enumerate((((221, 203, 163), GOLD_DARK, 22), (PAPER, GOLD, 25))):
        x = 160 + i * 30
        d.rectangle((x, 200, x + width - 1, 219), tone, rim)
        d.line((x, 201, x, 218), tone)
    # A place for one item, the arrow of a recipe, and a box for a creature or a plan.
    x, y = 220, 200
    d.rectangle((x, y, x + 17, y + 17), (228, 211, 172)); d.line((x, y, x + 16, y), (176, 150, 104)); d.line((x, y, x, y + 16), (176, 150, 104))
    d.line((x + 1, y + 17, x + 17, y + 17), (255, 248, 228)); d.line((x + 17, y + 1, x + 17, y + 17), (255, 248, 228))
    x = 242
    d.rectangle((x, y + 6, x + 11, y + 8), (150, 122, 80))
    for i in range(6):
        d.line((x + 12 + i, y + 2 + i, x + 12 + i, y + 12 - i), (150, 122, 80))
    for i, tone in enumerate(((133, 115, 92), (122, 59, 18))):
        for k in range(4):
            d.line((264 + k + i * 20, y + 5 - k, 264 + k + i * 20, y + 5 + k), tone)
            d.line((280 - k + i * 20, y + 5 - k, 280 - k + i * 20, y + 5 + k), tone)
    OUT.joinpath("gui").mkdir(parents=True, exist_ok=True)
    sheet.save(OUT / "gui/guide.png")


def item():
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.polygon([(2, 3), (10, 1), (14, 3), (14, 12), (6, 14), (2, 12)], LEATHER, EDGE)
    d.polygon([(3, 12), (11, 10), (14, 11), (14, 13), (6, 15), (3, 14)], (232, 216, 178), EDGE)
    d.line((5, 13, 13, 11), (247, 236, 206)); d.line((6, 14, 13, 12), (205, 184, 140))
    d.polygon([(3, 3), (11, 2), (13, 3), (13, 10), (5, 12), (3, 11)], LEATHER)
    d.line((3, 4, 3, 11), DARK); d.line((4, 4, 4, 11), (58, 124, 100))
    d.line((5, 3, 11, 2), (58, 124, 100))
    # A compass star in gold.
    for x, y, c in ((9, 4, GOLD), (9, 5, GOLD), (9, 6, (255, 232, 150)), (9, 7, GOLD), (9, 8, GOLD_DARK), (7, 6, GOLD), (8, 6, GOLD), (10, 6, GOLD), (11, 6, GOLD_DARK)):
        im.putpixel((x, y), (*c, 255))
    for x, y in ((12, 3), (12, 9), (6, 10), (6, 4)):
        im.putpixel((x, y), (*GOLD, 255))
    d.line((10, 12, 10, 14), (176, 48, 44)); im.putpixel((10, 15), (128, 30, 30, 255))
    OUT.joinpath("item").mkdir(parents=True, exist_ok=True)
    im.save(OUT / "item/guide.png")


if __name__ == "__main__":
    pages()
    item()

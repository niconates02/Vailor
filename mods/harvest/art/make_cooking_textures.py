"""Paints every texture of the cooking slice from scratch.

Run: python art/make_cooking_textures.py
Writes the textures and `art/cooking_contact_sheet.png`, and lists pictures that look too alike.
Shapes are masks; `Canvas` shades each one from the top left in four steps, as vanilla items are.
"""
import colorsys
import random
import re
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ART = Path(__file__).resolve().parent
OUT = ART.parent / "src/main/resources/assets/vailor_harvest/textures"
ITEMS, BLOCKS = {}, {}


def ramp(hexcode, depth=1.0):
    """Four steps from outline to highlight. Shadows lean towards blue-red and lights towards yellow."""
    r, g, b = (int(hexcode[i:i + 2], 16) / 255 for i in (0, 2, 4))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    steps = []
    for value, sat, shift in ((0.42, 1.15, -0.025), (0.72, 1.1, -0.012), (1.0, 1.0, 0.0), (1.22, 0.8, 0.015)):
        value = 1 - (1 - value) * depth
        c = colorsys.hsv_to_rgb((h + shift) % 1, min(1, s * sat), min(1, v * value))
        steps.append(tuple(round(x * 255) for x in c) + (255,))
    return steps


RED, GREEN, LEAF, YELLOW, ORANGE = ramp("cc3322"), ramp("4f8f2f"), ramp("7fb544"), ramp("e8c23c"), ramp("dd7f27")
CRUST, DOUGH, BREAD, WOOD, PLATE = ramp("c88a3e"), ramp("ead9b0", 0.6), ramp("b8772f"), ramp("8a6238"), ramp("c9c6bd", 0.8)
MEAT, RAWMEAT, FAT, CREAM, WHITE = ramp("8f4a26"), ramp("d4605a"), ramp("f0c4b4", 0.6), ramp("f2e6c4", 0.6), ramp("f4f2ea", 0.5)
PURPLE, PINK, BROWN, DARK, GLASS = ramp("8a3f7d"), ramp("e58a9a"), ramp("6b4226"), ramp("3a322e"), ramp("a9cfd6", 0.6)
FISH, FRIED, CHEESE, KELP, RICE = ramp("8fa3ad"), ramp("d99a3a"), ramp("f2bf45"), ramp("3f5a38"), ramp("f5f1e2", 0.45)
STEEL, FLINT, BLUE, ONION, TAN = ramp("c4c8cc"), ramp("4a4d52"), ramp("5b7fb0"), ramp("c98a4a"), ramp("c9a878", 0.8)
JUICE = ramp("e0564a")


class Canvas:
    def __init__(self):
        self.image = Image.new("RGBA", (16, 16))
        self.px = self.image.load()

    def fill(self, mask, colours, outline=True, flat=None):
        """Shades a set of pixels as one rounded thing."""
        mask = {(x, y) for x, y in mask if 0 <= x < 16 and 0 <= y < 16}
        if not mask:
            return self
        xs, ys = [p[0] for p in mask], [p[1] for p in mask]
        cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
        rx, ry = max(1, (max(xs) - min(xs)) / 2), max(1, (max(ys) - min(ys)) / 2)
        for x, y in mask:
            lean = ((x - cx) / rx + (y - cy) / ry) / 2
            shade = 3 if lean < -0.42 else 2 if lean < 0.28 else 1
            if flat is not None:
                shade = flat
            edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)))
            if outline and edge:
                shade = 0 if any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (0, 1))) else min(shade, 1)
            self.px[x, y] = colours[shade]
        return self

    def oval(self, x0, y0, x1, y1, colours, **how):
        cx, cy, rx, ry = (x0 + x1) / 2, (y0 + y1) / 2, (x1 - x0 + 1) / 2, (y1 - y0 + 1) / 2
        return self.fill({(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)
                          if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.02}, colours, **how)

    def box(self, x0, y0, x1, y1, colours, **how):
        return self.fill({(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)}, colours, **how)

    def shape(self, points, colours, **how):
        mask = Image.new("1", (16, 16))
        ImageDraw.Draw(mask).polygon(points, fill=1, outline=1)
        return self.fill({(x, y) for x in range(16) for y in range(16) if mask.getpixel((x, y))}, colours, **how)

    def line(self, points, colours, width=1, **how):
        mask = Image.new("1", (16, 16))
        ImageDraw.Draw(mask).line(points, fill=1, width=width)
        return self.fill({(x, y) for x in range(16) for y in range(16) if mask.getpixel((x, y))}, colours, **how)

    def dots(self, colour, *places):
        for x, y in places:
            if 0 <= x < 16 and 0 <= y < 16:
                self.px[x, y] = colour
        return self

    def rows(self, x, y, rows, key):
        for dy, row in enumerate(rows):
            for dx, c in enumerate(row):
                if c in key:
                    self.dots(key[c], (x + dx, y + dy))
        return self

    def item(self, name):
        assert name not in ITEMS, name
        ITEMS[name] = self.image

    def block(self, name):
        assert name not in BLOCKS, name
        BLOCKS[name] = self.image


# --- repeated crockery ------------------------------------------------------------------------------
def bowl(liquid, rim=WOOD):
    """A bowl seen from above and in front. Food goes on rows 5 to 9."""
    c = Canvas()
    c.shape([(1, 8), (14, 8), (13, 12), (10, 14), (5, 14), (2, 12)], rim)
    c.oval(1, 4, 14, 10, rim)
    return c.oval(2, 5, 13, 9, liquid, outline=False)


def bottle(liquid, tall=True, stopper=None):
    c = Canvas()
    if tall:
        c.shape([(6, 3), (9, 3), (9, 5), (12, 8), (12, 14), (3, 14), (3, 8), (6, 5)], GLASS)
        c.shape([(5, 8), (10, 8), (11, 9), (11, 13), (4, 13), (4, 9)], liquid, outline=False)
        c.box(5, 1, 10, 2, stopper or GLASS)
    else:  # a preserving jar
        c.box(3, 4, 12, 14, GLASS)
        c.box(4, 5, 11, 13, liquid, outline=False)
        c.box(3, 1, 12, 3, stopper or STEEL)
    return c.dots((255, 255, 255, 255), (5, 9), (5, 10))


def pie(crust, filling, unbaked=False):
    c = Canvas()
    c.shape([(1, 8), (14, 8), (12, 13), (3, 13)], PLATE if unbaked else STEEL)
    c.oval(1, 3, 14, 10, crust)
    return c.oval(3, 4, 12, 9, filling, outline=False)


def plate(rim=PLATE):
    c = Canvas()
    c.oval(0, 7, 15, 14, rim)
    return c.oval(2, 8, 13, 12, rim, outline=False, flat=2)


def pile(colours, light=0):
    c = Canvas()
    c.shape([(7, 5), (9, 5), (12, 10), (14, 13), (1, 13), (3, 10)], colours)
    rng = random.Random(light)
    return c.dots(colours[3], *[(rng.randrange(4, 12), rng.randrange(7, 13)) for _ in range(9)])


def rice_grains(c, area, seed):
    rng = random.Random(seed)
    for _ in range(26):
        x, y = rng.choice(area)
        c.dots(rng.choice((RICE[3], RICE[2], RICE[1])), (x, y))
    return c


SURFACE = [(x, y) for x in range(3, 13) for y in range(5, 10) if ((x - 7.5) / 5.6) ** 2 + ((y - 7) / 2.6) ** 2 <= 1]


# --- produce and seeds ------------------------------------------------------------------------------
Canvas().oval(2, 4, 13, 14, RED).line([(7, 4), (7, 2)], GREEN).rows(4, 3, ["g.gGg.g.", ".gGGGg..", "..g.g..."], {"g": GREEN[1], "G": GREEN[3]}) \
    .dots((255, 190, 170, 255), (4, 7), (5, 6)).item("tomato")
Canvas().oval(3, 5, 12, 14, ONION).line([(7, 5), (6, 1)], LEAF).line([(8, 5), (10, 1)], LEAF).line([(5, 7), (4, 11)], ONION, outline=False, flat=3) \
    .line([(8, 6), (8, 13)], ONION, outline=False, flat=1).line([(11, 8), (10, 12)], ONION, outline=False, flat=1).dots(CREAM[1], (6, 15), (8, 15)).item("onion")
c = Canvas().oval(1, 2, 14, 14, LEAF)
c.line([(7, 13), (7, 5)], CREAM, outline=False, flat=2).line([(7, 9), (3, 6)], CREAM, outline=False, flat=1).line([(7, 9), (12, 6)], CREAM, outline=False, flat=1)
c.line([(2, 10), (5, 13)], GREEN, outline=False, flat=1).line([(13, 10), (10, 13)], GREEN, outline=False, flat=1).item("cabbage")
c = Canvas().shape([(10, 1), (13, 3), (7, 13), (4, 14), (3, 12)], YELLOW)
for x, y in ((10, 3), (9, 5), (8, 7), (7, 9), (6, 11), (11, 4), (10, 6), (9, 8), (7, 11)):
    c.dots(YELLOW[3], (x, y)).dots(YELLOW[1], (x + 1, y + 1))
c.shape([(2, 7), (6, 11), (5, 15), (1, 13)], GREEN).shape([(8, 14), (12, 9), (13, 12), (9, 15)], LEAF).item("corn")
Canvas().line([(12, 3), (11, 7), (8, 11), (3, 13)], RED, width=3).dots(RED[0], (2, 14), (1, 14)).line([(12, 3), (14, 1)], GREEN, width=2) \
    .dots((255, 170, 150, 255), (10, 6), (9, 8)).item("chilli")
c = Canvas().line([(3, 14), (7, 8), (13, 3)], LEAF)
for x, y in ((6, 6), (8, 5), (10, 3), (9, 8), (11, 6), (13, 5), (5, 9), (12, 2)):
    c.dots(CREAM[3], (x, y), (x, y + 1)).dots(TAN[2], (x + 1, y), (x + 1, y + 1)).dots(TAN[0], (x, y + 2), (x + 1, y + 2))
c.item("rice")


def seeds(name, colours, shape, places):
    c = Canvas()
    for x, y in places:
        c.oval(x, y, x + shape[0], y + shape[1], colours)
    c.item(name)


seeds("tomato_seeds", ramp("e6c98a"), (2, 1), ((3, 4), (9, 3), (6, 7), (11, 8), (2, 10), (8, 12)))
seeds("cabbage_seeds", ramp("5a4038"), (1, 1), ((4, 4), (8, 3), (11, 5), (6, 7), (9, 8), (3, 9), (12, 10), (7, 11), (4, 13), (10, 13)))
seeds("chilli_seeds", ramp("f0b04a"), (1, 1), ((5, 3), (10, 4), (3, 7), (7, 7), (12, 8), (5, 11), (9, 11), (12, 13)))
Canvas().oval(2, 3, 5, 7, YELLOW).oval(8, 2, 11, 6, YELLOW).oval(5, 8, 8, 12, YELLOW).oval(11, 8, 14, 12, YELLOW).oval(1, 11, 4, 14, YELLOW) \
    .dots(CREAM[3], (3, 6), (9, 5), (6, 11), (12, 11), (2, 13)).item("corn_kernels")

# --- the cutting board's work -----------------------------------------------------------------------
c = Canvas()
for x, y in ((1, 2), (7, 7)):
    c.oval(x, y, x + 7, y + 7, RED).oval(x + 1, y + 1, x + 6, y + 6, ramp("e86a50"), outline=False)
    c.dots(CREAM[3], (x + 2, y + 3), (x + 5, y + 2), (x + 3, y + 5), (x + 5, y + 5))
c.item("tomato_slices")
c = Canvas()
for x, y in ((5, 2), (1, 5), (9, 5), (5, 7), (1, 10), (10, 10)):
    c.box(x, y, x + 4, y + 3, WHITE).line([(x, y), (x + 4, y)], ramp("b98ac0"), outline=False, flat=2).line([(x + 1, y + 2), (x + 3, y + 2)], ramp("d9b8dc"), outline=False, flat=2)
c.item("chopped_onion")
Canvas().shape([(2, 5), (8, 2), (9, 7), (5, 11), (2, 9)], LEAF).line([(3, 9), (7, 4)], CREAM, outline=False, flat=2) \
    .shape([(7, 9), (12, 5), (14, 10), (11, 14), (7, 13)], GREEN).line([(8, 13), (12, 8)], CREAM, outline=False, flat=2).item("cabbage_leaves")
c = Canvas().shape([(1, 13), (4, 8), (8, 5), (12, 8), (14, 13)], ramp("e8d48a", 0.8))
for a, b in (((3, 11), (7, 8)), ((6, 12), (11, 11)), ((8, 6), (11, 9)), ((5, 5), (8, 4)), ((9, 13), (13, 12)), ((1, 9), (3, 7)), ((12, 5), (14, 8))):
    c.line([a, b], CREAM, outline=False, flat=3)
c.dots(ramp("e8d48a")[1], (5, 11), (9, 9), (7, 10), (10, 12), (12, 10))
c.item("grated_potato")
Canvas().shape([(1, 11), (3, 5), (7, 2), (12, 3), (14, 7), (13, 10), (11, 8), (8, 7), (5, 9), (4, 12)], ORANGE) \
    .line([(4, 10), (5, 8), (8, 6), (12, 7)], YELLOW, outline=False, flat=3).dots(CREAM[3], (6, 6), (9, 5), (11, 6)).item("pumpkin_slice")
Canvas().shape([(3, 4), (5, 2), (10, 2), (12, 4), (12, 7), (11, 8), (11, 13), (4, 13), (4, 8), (3, 7)], BREAD) \
    .shape([(5, 4), (10, 4), (10, 12), (5, 12)], CREAM, outline=False).dots(CREAM[1], (6, 6), (9, 8), (7, 10)).item("bread_slice")
c = Canvas()
for y in (2, 8):
    wave = [(1, y + 3), (4, y + 1), (7, y + 3), (10, y + 1), (14, y + 3)]
    c.line(wave, RAWMEAT, width=4).line([(x, p + 1) for x, p in wave], FAT, outline=False, flat=2)
c.item("raw_bacon")
c = Canvas().oval(2, 5, 13, 13, RAWMEAT)
rng = random.Random(3)
for _ in range(26):
    c.dots(rng.choice((RAWMEAT[1], RAWMEAT[3], FAT[3], RAWMEAT[2])), (rng.randrange(4, 12), rng.randrange(6, 12)))
c.item("minced_meat")
Canvas().shape([(1, 9), (4, 5), (12, 3), (14, 6), (11, 10), (4, 12)], ramp("e8b7a4", 0.8)).line([(4, 7), (6, 10)], WHITE, outline=False, flat=3) \
    .line([(7, 6), (9, 9)], WHITE, outline=False, flat=3).line([(10, 5), (12, 8)], WHITE, outline=False, flat=3).line([(2, 11), (4, 12), (11, 10)], FISH, outline=False, flat=1).item("fish_fillet")

# --- pantry -----------------------------------------------------------------------------------------
c = pile(WHITE, 5)
for x, y in ((3, 6), (12, 7), (2, 9), (13, 4)):
    c.box(x, y, x + 1, y + 1, WHITE)
c.item("salt")


def sack(colours, mark):
    c = Canvas().shape([(4, 5), (11, 5), (14, 9), (13, 14), (2, 14), (1, 9)], TAN)
    c.oval(3, 2, 12, 6, TAN).oval(4, 3, 11, 5, colours, outline=False)
    return c.rows(6, 8, mark, {"x": colours[1], "X": colours[2]})


sack(WHITE, ["x.X.", ".xX.", "x.X.", ".xX."]).item("flour")
sack(YELLOW, [".XX.", "XxX.", "XXx.", ".XX."]).item("cornmeal")
Canvas().oval(1, 5, 14, 14, DOUGH).line([(5, 8), (8, 7), (11, 8)], DOUGH, outline=False, flat=1).dots(WHITE[3], (4, 7), (5, 6)).item("dough")
c = Canvas().oval(2, 4, 13, 14, ramp("f0cf6a", 0.8))
c.dots(YELLOW[1], (5, 7), (9, 6), (7, 10), (11, 9), (4, 11), (8, 12)).item("corn_dough")
Canvas().oval(1, 4, 14, 13, DOUGH).oval(3, 5, 12, 11, ramp("d9c394", 0.7)).dots(DOUGH[0], (3, 4), (6, 3), (9, 3), (12, 4)).item("pie_crust")
c = bowl(ramp("f3e0a0", 0.5), PLATE)
c.line([(9, 7), (13, 1)], WOOD, width=2).dots(CREAM[3], (5, 7), (6, 6), (5, 8)).item("batter")
Canvas().shape([(1, 8), (5, 5), (14, 6), (14, 11), (10, 14), (1, 12)], ramp("f5df7a", 0.8)).shape([(2, 8), (5, 6), (13, 7), (10, 9)], ramp("fff0a8", 0.5), outline=False) \
    .item("butter")
Canvas().shape([(1, 10), (12, 3), (14, 7), (14, 12), (2, 14)], CHEESE).line([(1, 10), (14, 7)], CHEESE, outline=False, flat=3) \
    .dots(CHEESE[0], (5, 11), (6, 11), (10, 10), (11, 11), (8, 13), (12, 9)).item("cheese")
# A small wheel with a slice taken out, where ordinary cheese is a wedge: deep gold rind, pale inside, a white flower on top.
Canvas().rows(0, 2, [
    "....kkkkkkkk....",
    "..kkGGGGGGggkk..",
    ".kGGGwwGGggggrk.",
    "kGGGwyywggggggrk",
    "kGGGGwwgggkkkkkk",
    "krGGggggkkHHHHHk",
    "korrgkkkPPHhPPPk",
    "koorkPPPPPPPPhPk",
    "koorkPhPPPHPPPPk",
    "koorkPPPPPPPPPkk",
    ".korkPPHhPPkkk..",
    "..kkkPPPkkk.....",
    "....kkkk........"],
    {"k": (118, 62, 8, 255), "G": (255, 214, 74, 255), "g": (250, 184, 32, 255), "r": (222, 138, 18, 255), "o": (186, 104, 14, 255),
     "P": (255, 240, 168, 255), "H": (236, 200, 104, 255), "h": (214, 168, 70, 255), "w": WHITE[3], "y": (232, 140, 24, 255)}) \
    .item("golden_cheese")
bottle(ramp("e0b93a"), stopper=WOOD).dots(CREAM[3], (8, 11), (9, 12)).item("cooking_oil")
c = Canvas().shape([(3, 6), (6, 4), (11, 5), (13, 9), (11, 13), (5, 13), (2, 10)], DARK)
c.dots(ORANGE[2], (6, 8), (9, 10)).dots(PLATE[1], (7, 2), (8, 1), (10, 3), (5, 6), (10, 7)).item("burnt_food")


def knife(blade, name):
    c = Canvas().shape([(6, 9), (13, 1), (14, 2), (13, 5), (8, 11)], blade)
    c.line([(5, 9), (8, 12)], blade, outline=False, flat=0).line([(6, 11), (2, 14)], WOOD, width=2)
    c.item(name)


knife(FLINT, "flint_knife")
knife(STEEL, "iron_knife")
c = Canvas().box(2, 1, 13, 14, ramp("9a4a32")).box(3, 13, 12, 14, CREAM, outline=False).line([(3, 1), (3, 12)], ramp("7a3524"), outline=False, flat=1)
c.oval(5, 4, 11, 9, WOOD).oval(6, 5, 10, 7, YELLOW, outline=False).item("cookbook")


# --- breads -----------------------------------------------------------------------------------------
Canvas().oval(0, 5, 15, 12, ramp("e3c07c")).dots(BREAD[1], (4, 7), (8, 6), (11, 8), (6, 10), (3, 9), (10, 10), (12, 7)).item("flatbread")
Canvas().shape([(1, 8), (6, 4), (14, 6), (14, 11), (9, 14), (1, 12)], YELLOW).shape([(2, 8), (6, 5), (13, 6), (9, 9)], CRUST, outline=False) \
    .dots(YELLOW[1], (4, 11), (7, 12), (11, 10)).item("cornbread")


def loaf(crust, name, top):
    c = Canvas().shape([(1, 9), (4, 5), (11, 4), (14, 7), (14, 11), (11, 13), (3, 13), (1, 11)], crust)
    top(c)
    c.item(name)


def with_onion(c):
    for x, y in ((4, 7), (8, 6), (11, 7), (6, 9)):
        c.rows(x, y, ["oo", "o."], {"o": ramp("b98ac0")[3]})


def with_seeds(c):
    c.dots(CREAM[3], (4, 7), (7, 6), (10, 6), (12, 8), (6, 9), (9, 9)).dots(DARK[1], (5, 8), (8, 7), (11, 7), (3, 9), (8, 10))


loaf(BREAD, "onion_loaf", with_onion)
loaf(DOUGH, "unbaked_onion_loaf", with_onion)
loaf(ramp("8a5a30"), "seed_loaf", with_seeds)
loaf(ramp("d8c69c", 0.7), "unbaked_seed_loaf", with_seeds)
for name, crust, melt in (("cheese_rolls", CRUST, CHEESE), ("unbaked_cheese_rolls", DOUGH, ramp("f7e29a", 0.6))):
    c = Canvas()
    for x, y in ((4, 2), (0, 7), (8, 7)):
        c.oval(x, y, x + 7, y + 7, crust)
        c.rows(x + 1, y + 1, [".mmmm.", "m....m", "m.mm.m", "m..m.m", ".mm..."], {"m": melt[3] if crust is CRUST else CHEESE[2]})
    c.item(name)
c = Canvas().shape([(2, 10), (9, 2), (14, 6), (7, 14)], ramp("e3c07c")).shape([(9, 2), (12, 1), (15, 4), (14, 6)], LEAF)
c.dots(RED[2], (11, 3), (12, 3), (13, 4)).dots(MEAT[2], (12, 5), (11, 2)).line([(5, 9), (8, 12)], BREAD, outline=False, flat=1).item("chilli_wrap")
rice_grains(bowl(RICE), SURFACE, 1).item("boiled_rice")

# --- soups ------------------------------------------------------------------------------------------
bowl(ramp("a08a5c")).dots(ORANGE[2], (5, 6), (9, 8)).dots(GREEN[2], (7, 7), (11, 7)).dots(MEAT[2], (4, 8), (8, 6)).item("plain_stew")
bowl(ramp("d8402a")).line([(5, 7), (7, 6), (9, 7), (10, 8)], CREAM, outline=False, flat=3).dots(LEAF[2], (6, 8), (7, 8)).item("tomato_soup")
bowl(ramp("a8743a")).box(5, 5, 9, 8, BREAD).dots(CHEESE[3], (6, 6), (7, 6), (7, 7), (8, 6)).dots(CREAM[3], (11, 7), (3, 7)).item("onion_soup")
bowl(ramp("b9c47a", 0.8)).shape([(4, 6), (7, 5), (7, 7)], GREEN).shape([(9, 7), (12, 6), (11, 8)], LEAF).dots(ORANGE[2], (6, 8), (8, 8), (9, 6)).item("cabbage_soup")
bowl(ramp("f0dd94", 0.6)).dots(YELLOW[2], (4, 7), (5, 6), (7, 8), (8, 6), (10, 7), (11, 8), (6, 7)).dots(YELLOW[1], (5, 8), (9, 6), (9, 8)).item("corn_chowder")
bowl(ramp("7e2a18")).dots(MEAT[3], (4, 7), (7, 6), (9, 8), (6, 8)).dots(RED[3], (8, 7), (9, 7), (10, 6)).dots(GREEN[2], (11, 6)).item("chilli_stew")
bowl(ramp("8f1f4c")).oval(6, 6, 9, 7, CREAM, outline=False, flat=3).dots(LEAF[3], (4, 8), (11, 7)).item("beetroot_broth")
c = bowl(ramp("d8c8a8", 0.7))
for x, y, cap in ((3, 3, BROWN), (8, 4, RED)):
    c.oval(x, y, x + 4, y + 2, cap).box(x + 2, y + 3, x + 2, y + 4, CREAM, outline=False)
c.dots(WHITE[3], (9, 4), (11, 5)).dots(LEAF[1], (6, 8), (12, 7))
c.item("woodland_stew")
bowl(ramp("e88a22")).dots(CREAM[3], (6, 7), (7, 6), (8, 6), (9, 7), (8, 8)).dots(WHITE[1], (4, 7), (11, 8)).item("pumpkin_soup")

# --- pies: each has its own lid ----------------------------------------------------------------------
PIES = {"apple_pie": ("d9a84a", "lattice"), "berry_pie": ("7a2348", "berries"), "meat_pie": ("c07c34", "slits"),
        "chicken_pie": ("d8a050", "leaf"), "cheese_and_onion_pie": ("f0c850", "open"), "fishermans_pie": ("ecd9a0", "ridges")}
for name, (filling, lid) in PIES.items():
    for raw in (False, True):
        crust = DOUGH if raw else CRUST
        inner = ramp(filling) if lid in ("lattice", "berries", "open") else (ramp("e6d3a4", 0.6) if raw else ramp(filling))
        c = pie(crust, inner, raw)
        if lid == "lattice":
            for x in (4, 7, 10):
                c.line([(x, 4), (x + 1, 9)], crust, outline=False, flat=3)
            c.line([(3, 6), (12, 6)], crust, outline=False, flat=3).line([(4, 8), (11, 8)], crust, outline=False, flat=2)
        elif lid == "berries":
            for x, y in ((4, 6), (7, 5), (10, 6), (6, 8), (9, 8)):
                c.dots(RED[3] if raw else PURPLE[3], (x, y)).dots(RED[2] if raw else RED[1], (x + 1, y), (x, y + 1))
        elif lid == "slits":
            c.line([(5, 5), (6, 8)], crust, outline=False, flat=0).line([(8, 5), (8, 8)], crust, outline=False, flat=0).line([(11, 5), (10, 8)], crust, outline=False, flat=0)
        elif lid == "leaf":
            c.shape([(5, 8), (6, 5), (10, 5), (9, 8)], crust).line([(5, 8), (10, 5)], crust, outline=False, flat=3)
        elif lid == "open":
            c.dots(CREAM[3], (5, 6), (9, 5), (8, 8)).dots(PURPLE[3], (6, 7), (10, 7)).dots(LEAF[1], (7, 5), (4, 7), (11, 6))
        else:
            for y in (5, 7, 9):
                c.line([(4, y), (6, y - 1), (8, y), (10, y - 1), (12, y)], CREAM if raw else CRUST, outline=False, flat=2 if raw else 1)
            c.dots(FISH[2], (7, 1), (8, 1), (6, 2), (7, 2), (8, 2), (9, 2), (5, 1))
        c.item(("unbaked_" if raw else "") + name)


# --- roasts -----------------------------------------------------------------------------------------
def roast(name, raw_name, draw):
    for title, raw in ((name, False), (raw_name, True)):
        draw(Canvas(), raw).item(title)


def ham(c, raw):
    c.oval(1, 3, 11, 13, PINK if raw else ramp("c25a34")).line([(10, 10), (14, 13)], CREAM, width=3)
    for a in (4, 7):
        c.line([(a - 1, 5), (a + 3, 11)], FAT if raw else YELLOW, outline=False, flat=2)
    return c.dots(CREAM[3], (14, 12), (15, 13), (13, 14))


def mutton(c, raw):
    c.shape([(4, 6), (9, 3), (14, 6), (13, 11), (8, 13), (4, 11)], RAWMEAT if raw else MEAT).line([(5, 11), (1, 14)], CREAM, width=2)
    c.oval(9, 5, 12, 8, FAT if raw else ramp("b06a3e"), outline=False)
    return c.oval(9, 11, 12, 14, PURPLE).oval(5, 12, 8, 14, ONION).line([(10, 11), (11, 9)], GREEN, outline=False, flat=2)


def rabbit(c, raw):
    c.oval(1, 5, 14, 14, STEEL).oval(3, 6, 12, 12, ramp("d99a86") if raw else ramp("a8622c"))
    for x, y, cap in ((3, 3, BROWN), (9, 4, RED), (6, 9, BROWN)):
        c.oval(x, y, x + 3, y + 2, cap).dots(CREAM[2], (x + 1, y + 3), (x + 2, y + 3))
    return c


def chicken(c, raw):
    c.oval(3, 4, 14, 13, ramp("f0c0ac", 0.8) if raw else ramp("c8762a")).line([(4, 11), (1, 13)], CREAM, width=2).oval(1, 4, 6, 8, ramp("e8ac98") if raw else ramp("b5611f"))
    return c.line([(7, 6), (10, 8)], RED, outline=False, flat=2).line([(9, 10), (12, 9)], RED, outline=False, flat=2).dots(GREEN[2], (11, 7), (6, 11))


def cabbage_parcel(c, raw):
    c.oval(1, 4, 14, 13, LEAF if raw else ramp("7a8a34")).line([(3, 11), (8, 5), (13, 7)], CREAM, outline=False, flat=2)
    c.oval(5, 7, 10, 11, RAWMEAT if raw else MEAT, outline=False)
    return c.dots(RICE[3], (6, 8), (8, 9), (7, 10), (9, 8), (6, 10)).dots(RED[2], (8, 7))


def potato(c, raw):
    c.oval(1, 6, 14, 14, ramp("cfa65e") if raw else ramp("9a6a36")).shape([(4, 8), (8, 4), (11, 8), (8, 10)], ramp("ecd890", 0.7) if raw else CREAM)
    return c.box(6, 5, 9, 7, ramp("f5df7a", 0.8)) if raw else c.dots(CHEESE[2], (6, 7), (7, 8), (8, 7), (9, 8), (5, 9), (10, 9), (7, 11)).dots(LEAF[2], (7, 6), (9, 6))


def vegetables(c, raw):
    if raw:
        c.box(0, 5, 15, 14, STEEL).box(2, 7, 13, 12, STEEL, outline=False, flat=1)
    else:
        c = bowl(ramp("8a5a2a"))
    for x, y, colours in ((3, 6, ORANGE), (7, 5, YELLOW), (10, 7, ONION), (6, 8, ramp("a8462c"))):
        c.oval(x, y, x + 3, y + 2, colours)
    return c.dots(LEAF[2], (5, 5), (9, 9)) if raw else c.dots(DARK[1], (4, 7), (8, 6), (11, 8))


roast("honey_glazed_ham", "raw_honey_ham", ham)
roast("roast_mutton", "raw_mutton_joint", mutton)
roast("mushroom_rabbit", "raw_mushroom_rabbit", rabbit)
roast("chilli_chicken", "raw_chilli_chicken", chicken)
roast("stuffed_cabbage", "raw_stuffed_cabbage", cabbage_parcel)
roast("stuffed_potato", "raw_stuffed_potato", potato)
roast("roast_vegetables", "raw_vegetable_tray", vegetables)

# --- breakfasts --------------------------------------------------------------------------------------
Canvas().shape([(2, 6), (6, 3), (12, 4), (14, 9), (11, 13), (5, 12), (1, 10)], WHITE).oval(5, 5, 10, 10, YELLOW).dots(CREAM[3], (6, 6), (7, 6)).item("fried_egg")
c = Canvas()
for y in (3, 9):
    wave = [(1, y + 2), (4, y), (7, y + 2), (10, y), (14, y + 2)]
    c.line(wave, ramp("a83a24"), width=4).line([(x, p + 1) for x, p in wave], ramp("e8a868"), outline=False, flat=2)
c.item("fried_bacon")
for name, x0, y0 in (("hash_browns", 1, 3),):
    c = Canvas().shape([(1, 8), (5, 4), (12, 4), (14, 8), (11, 13), (3, 13)], FRIED)
    for a, b in (((4, 6), (7, 7)), ((8, 5), (11, 7)), ((3, 9), (6, 10)), ((7, 9), (10, 8)), ((6, 12), (10, 11)), ((11, 9), (12, 10))):
        c.line([a, b], ramp("f0d070"), outline=False, flat=3)
    c.item(name)
c = plate()
for y in (9, 7, 5):
    c.oval(2, y, 13, y + 4, FRIED)
c.box(6, 5, 8, 6, ramp("f5df7a", 0.8)).dots(ORANGE[1], (4, 8), (4, 9), (10, 9), (10, 10), (10, 11), (9, 8)).item("pancakes")
c = Canvas()
for x, y in ((1, 2), (8, 5), (2, 9)):
    c.oval(x, y, x + 6, y + 5, ramp("d08a28")).dots(YELLOW[3], (x + 2, y + 2), (x + 4, y + 3), (x + 3, y + 1))
c.item("corn_fritters")
Canvas().shape([(1, 11), (3, 6), (8, 3), (13, 6), (14, 11)], YELLOW).line([(2, 11), (13, 11)], ORANGE, outline=False, flat=2) \
    .dots(CREAM[3], (5, 9), (8, 7), (10, 9)).dots(LEAF[1], (6, 7), (9, 5), (11, 8)).dots(PURPLE[3], (7, 9), (4, 8)).item("omelette")
Canvas().shape([(1, 9), (8, 12), (15, 8), (15, 10), (8, 15), (1, 12)], BREAD).line([(1, 9), (8, 12), (15, 8)], WHITE, outline=False, flat=3) \
    .line([(2, 7), (8, 10), (14, 6)], RED, width=2, outline=False).line([(4, 7), (8, 9)], YELLOW, outline=False, flat=2) \
    .shape([(1, 6), (7, 2), (15, 5), (8, 9)], CREAM).item("egg_sandwich")
rice_grains(bowl(ramp("e6d6b4", 0.6)), SURFACE, 7).line([(4, 7), (6, 6), (8, 8), (10, 6), (12, 7)], ORANGE, width=2, outline=False, flat=2).item("rice_porridge")
c = plate(BLUE)
c.oval(1, 5, 8, 10, WHITE).oval(3, 6, 6, 8, YELLOW).line([(8, 6), (14, 9)], ramp("a83a24"), width=2).line([(9, 5), (15, 8)], ramp("e8a868"), outline=False, flat=2)
c.oval(4, 10, 9, 13, FRIED).box(10, 10, 12, 12, BREAD).item("full_breakfast")
c = bowl(ramp("f2c840"), PLATE)
c.dots(CREAM[3], (5, 6), (9, 8), (7, 7)).dots(ORANGE[2], (4, 7), (8, 6)).dots(LEAF[1], (6, 8), (10, 6), (11, 8)).item("omelette_mix")
c = bowl(ramp("e8cf8c", 0.7), PLATE)
c.dots(YELLOW[2], (4, 7), (7, 6), (9, 8), (6, 8), (11, 7)).dots(YELLOW[1], (5, 7), (8, 6), (10, 8), (7, 8)).line([(10, 6), (13, 1)], STEEL, width=2).item("fritter_mix")

# --- fish -------------------------------------------------------------------------------------------
Canvas().shape([(1, 9), (4, 5), (12, 3), (14, 6), (11, 10), (4, 12)], FRIED).line([(4, 7), (6, 10)], BREAD, outline=False, flat=1) \
    .line([(7, 6), (9, 9)], BREAD, outline=False, flat=1).line([(10, 5), (12, 8)], BREAD, outline=False, flat=1).shape([(11, 11), (14, 11), (14, 14)], YELLOW).item("fried_fish")
for name, cake, fleck in (("fish_cakes", ramp("c47f30"), CREAM), ("raw_fish_cakes", ramp("e2d6c0", 0.7), FISH)):
    c = Canvas()
    for x, y in ((3, 1), (7, 7), (0, 8)):
        c.box(x + 1, y, x + 6, y + 5, cake).dots(fleck[3], (x + 2, y + 2), (x + 4, y + 3)).dots(fleck[1], (x + 4, y + 1), (x + 3, y + 3))
    c.dots(LEAF[1], (5, 3), (10, 9)).item(name)
c = Canvas()
for x, y in ((0, 3), (8, 2), (4, 8)):
    c.oval(x, y, x + 7, y + 6, KELP).oval(x + 1, y + 1, x + 6, y + 5, RICE, outline=False).box(x + 3, y + 2, x + 4, y + 4, ramp("e8845e"), outline=False)
c.item("kelp_rolls")
c = Canvas()
c.shape([(2, 7), (13, 7), (11, 14), (4, 14)], ramp("dcd8cc", 0.7)).dots(DARK[2], (5, 10), (7, 10), (9, 10), (6, 12), (8, 12))
for x in (3, 5, 8, 10):
    c.box(x, 3 + x % 3, x + 1, 8, YELLOW)
c.shape([(1, 7), (5, 2), (8, 2), (6, 8)], FRIED).item("fish_and_chips")
c = rice_grains(bowl(RICE, BLUE), SURFACE, 4)
c.shape([(4, 5), (10, 4), (12, 7), (6, 8)], ramp("ee7f50")).line([(7, 5), (8, 7)], CREAM, outline=False, flat=3).line([(10, 5), (11, 6)], CREAM, outline=False, flat=3).item("salmon_and_rice")
c = bowl(ramp("c9562c"))
c.shape([(4, 7), (7, 5), (8, 7), (6, 8)], WHITE).shape([(9, 8), (12, 6), (12, 8)], PINK).dots(LEAF[2], (9, 6), (5, 9)).item("seafood_stew")
c = bowl(ramp("e0a020"))
c.shape([(3, 7), (5, 5), (8, 6), (6, 8)], ORANGE).dots(WHITE[3], (5, 6), (6, 7)).dots(RED[2], (9, 6), (10, 6), (8, 8)).dots(LEAF[2], (11, 7), (10, 8))
rice_grains(c, [(x, y) for x, y in SURFACE if x > 9 and y > 6], 9).item("reef_curry")

# --- sweets -----------------------------------------------------------------------------------------
for name, bake, glaze in (("honey_biscuits", ramp("c98f3c"), ramp("f0b030")), ("unbaked_honey_biscuits", DOUGH, ramp("f2dc9c", 0.6))):
    c = Canvas()
    for x, y in ((0, 1), (6, 6)):
        c.box(x, y, x + 9, y + 8, bake)
        c.line([(x + 2, y + 6), (x + 3, y + 2), (x + 5, y + 6), (x + 7, y + 2)], glaze, outline=False, flat=3 if bake is DOUGH else 2)
        c.dots(bake[1], (x + 1, y + 1), (x + 8, y + 1), (x + 1, y + 7), (x + 8, y + 7))
    c.item(name)
c = Canvas().shape([(3, 8), (12, 8), (11, 15), (4, 15)], RED)
for x in (6, 9):
    c.line([(x, 9), (x, 14)], WHITE, outline=False, flat=3)
for x, y in ((2, 5), (6, 4), (10, 5), (4, 2), (8, 1), (7, 6)):
    c.oval(x, y, x + 3, y + 3, CREAM)
c.item("popcorn")
Canvas().line([(8, 8), (8, 0)], TAN, width=2).oval(2, 4, 13, 14, ramp("b8281a")).shape([(3, 9), (6, 11), (9, 10), (12, 11), (10, 14), (5, 14)], ORANGE, outline=False) \
    .dots(WHITE[3], (5, 6), (4, 7), (5, 7), (10, 6)).item("toffee_apple")
c = bowl(PINK, GLASS)
c.oval(3, 2, 8, 7, ramp("ee6a72")).oval(7, 3, 12, 8, ramp("f4a0a6", 0.8)).dots(DARK[0], (5, 4), (6, 6), (9, 5), (10, 7)).dots(LEAF[2], (8, 1), (9, 2), (8, 2)).item("melon_sorbet")
c = rice_grains(bowl(CREAM, PLATE), SURFACE, 12)
c.dots(BROWN[2], (6, 6), (8, 7), (7, 7), (9, 6), (5, 7)).dots(RED[2], (7, 5), (8, 5)).item("rice_pudding")
c = bowl(ramp("5a3018"), PLATE)
c.oval(5, 3, 10, 7, CREAM).dots(BROWN[2], (7, 4), (8, 5), (6, 5)).item("chocolate_pudding")
for name, cake, top in (("carrot_cake", ramp("b8662a"), CREAM), ("unbaked_carrot_cake", None, None)):
    c = Canvas()
    if cake:
        c.shape([(1, 7), (11, 3), (14, 7), (14, 13), (1, 13)], cake).shape([(1, 7), (11, 3), (14, 7)], top).line([(1, 10), (14, 10)], top, outline=False, flat=2)
        c.shape([(8, 4), (11, 4), (9, 7)], ORANGE).dots(LEAF[2], (11, 2), (12, 2)).dots(ORANGE[3], (4, 12), (8, 12), (11, 9))
    else:
        c.box(1, 6, 14, 13, STEEL).box(2, 5, 13, 9, ramp("e6b878", 0.8), outline=False)
        c.dots(ORANGE[2], (4, 6), (7, 8), (10, 6), (12, 8), (5, 8), (9, 7)).dots(BROWN[2], (6, 6), (11, 7))
    c.item(name)

# --- drinks: tall bottles, each with its own token ---------------------------------------------------
bottle(ramp("d8b848")).rows(6, 9, ["yYy", "YyY", ".g."], {"y": YELLOW[3], "Y": ORANGE[2], "g": GREEN[1]}).item("dandelion_tea")
bottle(ramp("6e3c20")).box(5, 8, 10, 9, CREAM, outline=False).dots(WHITE[3], (7, 1), (6, 0), (9, 0)).item("hot_cocoa")
bottle(ramp("c4761e")).oval(6, 9, 9, 12, RED).dots(LEAF[2], (8, 8)).dots(WHITE[1], (7, 0), (8, 0)).item("mulled_cider")
bottle(ramp("a01f50"), stopper=TAN).dots(RED[3], (6, 11), (9, 10), (8, 12)).dots(PURPLE[3], (7, 9), (10, 12)).item("berry_cordial")
bottle(ramp("ea5a5a")).dots(DARK[0], (6, 9), (9, 10), (7, 12), (10, 12)).line([(4, 13), (11, 13)], LEAF, outline=False, flat=2).item("melon_juice")
bottle(ramp("c02c18")).line([(9, 9), (13, 1)], LEAF, width=2).dots(WHITE[3], (5, 3), (6, 3), (7, 3)).item("tomato_juice")

# --- preserves: squat jars and dry goods -------------------------------------------------------------
c = bottle(ramp("cfd8b0", 0.6), tall=False)
for x, y in ((4, 5), (8, 6), (5, 9), (8, 10)):
    c.oval(x, y, x + 3, y + 3, ramp("f0eadc", 0.7))
c.dots(RED[2], (4, 12)).item("pickled_onions")
c = bottle(ramp("d6d890", 0.7), tall=False, stopper=WOOD)
for a, b in (((4, 6), (8, 8)), ((7, 5), (11, 7)), ((5, 11), (9, 9)), ((8, 12), (11, 10)), ((4, 9), (6, 13))):
    c.line([a, b], LEAF, outline=False, flat=1)
c.item("sauerkraut")
c = bottle(ramp("9c1c40"), tall=False, stopper=RED)
c.dots(WHITE[3], (4, 1), (7, 1), (10, 1), (6, 2), (9, 2)).box(5, 8, 10, 11, CREAM, outline=False, flat=3).dots(RED[1], (7, 9), (8, 9), (7, 10)).item("berry_jam")
c = Canvas()
for x in (2, 7, 11):
    c.line([(x, 2 + x % 3), (x + 1, 8), (x, 13 + x % 2)], ramp("6a2c1c"), width=3).dots(ramp("a85a3a")[3], (x, 5), (x + 1, 9))
c.item("jerky")
Canvas().shape([(1, 5), (10, 3), (13, 7), (10, 12), (2, 12)], RAWMEAT).dots(WHITE[3], (3, 6), (6, 5), (9, 5), (5, 8), (8, 8), (11, 7), (4, 11), (7, 10), (10, 10), (13, 12), (12, 13), (2, 14), (6, 13)) \
    .line([(3, 10), (8, 6)], FAT, outline=False, flat=2).item("salted_meat")


def whole_fish(c, body):
    return c.shape([(1, 8), (5, 4), (10, 5), (12, 8), (10, 11), (5, 12)], body).shape([(12, 8), (15, 5), (15, 11)], body)


c = whole_fish(Canvas(), ramp("c8a878"))
c.dots(DARK[0], (3, 7)).line([(6, 5), (6, 11)], ramp("a07848"), outline=False, flat=1).line([(9, 6), (9, 10)], ramp("a07848"), outline=False, flat=1).line([(4, 3), (11, 1)], TAN).item("salt_fish")
c = whole_fish(Canvas(), FISH)
c.dots(DARK[0], (3, 7)).dots(WHITE[3], (5, 6), (7, 5), (6, 8), (9, 7), (8, 10), (4, 10), (11, 8), (3, 13), (8, 13), (12, 3), (14, 8), (6, 2), (11, 13)).item("salted_fish")
c = Canvas()
for x, y in ((1, 2), (8, 1), (4, 8), (10, 8)):
    c.oval(x, y, x + 5, y + 5, ramp("8f2418")).oval(x + 2, y + 2, x + 3, y + 3, ramp("c85a38"), outline=False)
c.item("dried_tomatoes")
for name, colours, hole in (("hardtack", ramp("d2ac6a"), BREAD[0]), ("unbaked_hardtack", DOUGH, DOUGH[0])):
    c = Canvas().box(1, 1, 10, 10, colours).box(5, 5, 14, 14, colours) if name == "hardtack" else Canvas().box(2, 3, 13, 12, colours)
    c.dots(hole, *[(x, y) for x in (7, 10, 12) for y in (7, 10, 12)] if name == "hardtack" else [(x, y) for x in (4, 7, 8, 11) for y in (5, 8, 10)]).item(name)


# --- wild food: skewers, parcels and pots for whatever was hunted or caught ---------------------------
def skewer(chunks):
    c = Canvas().line([(1, 14), (14, 1)], WOOD)
    for i, colours in enumerate(chunks):
        c.oval(2 + 3 * i, 9 - 3 * i, 5 + 3 * i, 12 - 3 * i, colours)
    return c


skewer((MEAT, ORANGE, MEAT, ORANGE)).item("savanna_skewers")
skewer((RAWMEAT, ORANGE, RAWMEAT, ORANGE)).item("raw_savanna_skewers")
skewer((FRIED, PURPLE, FRIED, PURPLE)).item("fish_skewers")
skewer((FISH, PURPLE, FISH, PURPLE)).item("raw_fish_skewers")
c = bowl(ramp("6e4424"))
for x, y, colours in ((3, 5, MEAT), (8, 4, MEAT), (6, 7, ORANGE), (10, 7, ramp("e0c070"))):
    c.oval(x, y, x + 3, y + 2, colours)
c.item("drovers_stew")
c = bowl(ramp("3c1e12"), ramp("b0573a"))
c.oval(3, 4, 7, 7, MEAT).oval(8, 5, 12, 8, MEAT).dots(CREAM[3], (6, 8), (8, 4), (7, 8), (9, 4)).item("cocoa_braise")
c = bowl(ramp("8fae9a", 0.8))
c.shape([(3, 6), (6, 4), (9, 6), (6, 8)], FISH).shape([(9, 6), (12, 4), (12, 8)], FISH).dots(DARK[0], (5, 6)).dots(ORANGE[2], (5, 9), (10, 8), (8, 8)).item("river_stew")
c = bowl(ramp("f4efe0", 0.5), BLUE)
c.shape([(4, 7), (7, 5), (8, 7), (6, 8)], ramp("ee9a78")).line([(9, 5), (12, 7)], KELP, outline=False, flat=1).line([(3, 6), (5, 5)], KELP, outline=False, flat=1).item("sea_chowder")
c = Canvas().box(1, 7, 14, 13, ramp("55585e")).oval(1, 3, 14, 11, ramp("f4d75a"))
for x, y, colours in ((3, 5, BROWN), (8, 4, CREAM), (10, 7, BROWN), (5, 8, CREAM)):
    c.oval(x, y, x + 2, y + 1, colours, outline=False)
c.item("herders_scramble")
c = Canvas().oval(1, 3, 14, 13, STEEL).oval(3, 4, 12, 11, ramp("f7e08a", 0.7), outline=False)
c.dots(ORANGE[2], (5, 6), (8, 7), (6, 9)).dots(BROWN[2], (9, 5), (10, 8), (4, 8), (7, 5)).dots(CREAM[3], (10, 6), (7, 8), (9, 10)).item("scramble_mix")
for name, sauce, white, yolk in (("baked_eggs", ramp("a8283c"), WHITE, YELLOW), ("unbaked_eggs", PINK, GLASS, ORANGE)):
    c = Canvas().shape([(1, 7), (14, 7), (13, 13), (2, 13)], ramp("8c4a30")).oval(1, 2, 14, 10, ramp("8c4a30")).oval(2, 3, 13, 9, sauce, outline=False)
    for x in (3, 8):
        c.oval(x, 4, x + 4, 8, white, outline=False).oval(x + 1, 5, x + 2, 6, yolk, outline=False, flat=2)
    c.item(name)
for name, meat, glaze in (("melon_glazed_roast", ramp("a8522a"), ramp("e8483a")), ("raw_melon_roast", RAWMEAT, ramp("f07a78"))):
    c = Canvas().oval(1, 4, 12, 13, meat).shape([(2, 7), (5, 4), (9, 4), (11, 7), (8, 8), (6, 10), (4, 8)], glaze, outline=False)
    c.shape([(8, 13), (15, 6), (15, 13)], ramp("e8483a")).line([(8, 14), (15, 14)], LEAF, outline=False, flat=1).line([(15, 7), (15, 14)], LEAF, outline=False, flat=2)
    c.dots(DARK[0], (12, 11), (14, 10), (13, 12)).item(name)
for name, leaf, fish in (("leaf_wrapped_fish", ramp("6f7a2c"), FRIED), ("raw_leaf_wrapped_fish", GREEN, FISH)):
    c = Canvas().shape([(10, 7), (15, 2), (15, 11)], fish).shape([(0, 8), (4, 4), (10, 5), (12, 8), (9, 12), (4, 12)], leaf)
    c.line([(2, 8), (11, 8)], LEAF, outline=False, flat=2).line([(5, 4), (6, 12)], TAN, outline=False, flat=1).line([(9, 5), (8, 12)], TAN, outline=False, flat=1)
    c.dots(RED[2], (7, 6), (4, 10)).item(name)
for name, crust, fish in (("kelp_crusted_fish", ramp("4d5a24"), FRIED), ("raw_kelp_crusted_fish", KELP, ramp("e8b7a4", 0.8))):
    c = Canvas().shape([(1, 10), (3, 5), (12, 3), (15, 7), (12, 11), (4, 13)], fish).shape([(2, 7), (4, 4), (12, 2), (14, 6), (11, 7), (8, 6), (6, 9), (4, 8)], crust)
    c.dots(LEAF[3], (5, 6), (8, 4), (11, 5)).dots(CREAM[3], (6, 7), (10, 4), (12, 4)).item(name)


# --- crops ------------------------------------------------------------------------------------------
def crop(name, stage, wild=False):
    """A field crop is four plants in rows, a bushy or wild one a single plant in the middle."""
    rng = random.Random(name + str(stage) + str(wild))
    lower, upper = Canvas(), Canvas()

    def dot(x, y, colour):
        """y counts up from the ground, into a second picture above 15."""
        if 0 <= x < 16:
            (lower if y < 16 else upper).dots(colour, (x, 15 - y % 16))

    def stalk(x, height, colours, lean=0.0):
        for y in range(height):
            dot(round(x + lean * y), y, colours[1 if y % 3 else 2])

    def leaf(x, y, way, length, colours, droop=True):
        for i in range(length):
            rise = i if i < length // 2 or not droop else length - i - 1
            dot(x + way * (i + 1), y + min(rise, 3), colours[2 if i % 2 else 3 if i < 2 else 1])

    def blob(x, y, w, h, colours):
        for dx in range(w):
            for dy in range(h):
                if (dx in (0, w - 1)) and (dy in (0, h - 1)) and w > 2 and h > 2:
                    continue
                dot(x + dx, y + dy, colours[3 if dx < w / 2 and dy >= h / 2 else 1 if dy == 0 else 2])

    if name == "onion":
        for x in ((5, 9) if wild else (1, 5, 9, 13)):
            for lean in (-0.3, 0, 0.3):
                stalk(x + 1, (3, 6, 9, 11)[stage] - rng.randrange(2), LEAF, lean)
            if stage == 3:
                blob(x - 1, 0, 4, 3, ONION)
            if wild:
                blob(x, 11, 3, 3, PINK)
    elif name == "cabbage":
        for x in ((4,) if wild else (0, 5, 10)):
            size = (3, 4, 5, 6)[stage]
            for way in (-1, 1):
                leaf(x + 2, 0, way, size - 1, GREEN)
            blob(x + 3 - size // 2, 0, size, (2, 4, 5, 7)[stage], LEAF)
            for y in range(1, (2, 3, 5, 6)[stage]):
                dot(x + 3, y, CREAM[1 if y % 2 else 2])
            if wild:
                stalk(x + 3, 13, GREEN)
                for dx, y in ((-1, 12), (1, 13), (0, 14), (2, 11), (-2, 10)):
                    dot(x + 3 + dx, y, YELLOW[3])
    elif name in ("tomato", "chilli"):
        height = (4, 9, 13, 15)[stage] - (3 if name == "chilli" else 0)
        stalk(7, height, WOOD if name == "tomato" and not wild and stage else GREEN)
        stalk(8, height - 1, GREEN)
        for y in range(1, height, 3):
            for way in (-1, 1):
                leaf(7 if way < 0 else 8, y, way, min(6, 2 + (height - y) // 2) if name == "tomato" else min(4, 2 + (height - y) // 3), GREEN if y % 2 else LEAF)
        spots = ((3, 3), (10, 5), (4, 8), (11, 10), (7, 6)) if name == "tomato" else ((4, 2), (10, 3), (6, 5), (11, 7), (3, 7))
        if stage == 2:
            for x, y in spots[:4]:
                dot(x, y, YELLOW[3])
                dot(x + 1, y, WHITE[2])
        if stage == 3:
            for x, y in (spots[:3] if wild else spots):
                blob(x, y, 3, 3, RED) if name == "tomato" else [dot(x + (i == 3), y + 3 - i, RED[3 - i // 2]) for i in range(4)]
    elif name == "corn":
        height = (5, 12, 24, 30)[stage] if not wild else 15
        for x in ((7,) if stage or wild else (4, 11)):
            stalk(x, height, GREEN)
            stalk(x + 1, height, LEAF)
        for y in range(1, height - 2, 4):
            for way in (-1, 1):
                leaf(7 if way < 0 else 8, y + (way > 0) * 2, way, 5 if stage else 3, LEAF if (y // 4) % 2 else GREEN)
        if stage == 3:
            for x, y in (((9, 6),) if wild else ((9, 9), (4, 14))):
                blob(x, y, 3, 6, YELLOW)
                dot(x + 1, y + 6, BROWN[2])
                dot(x, y, GREEN[2])
                dot(x + 2, y, GREEN[1])
        if stage >= 2 or wild:
            top = height - 1
            for dx, dy in ((-2, 0), (-1, 1), (0, 1), (1, 1), (2, 1), (3, 0), (-1, -1), (2, -1)):
                dot(7 + dx, min(top + dy, 31 if not wild else 15), TAN[2 if dx % 2 else 3])
    elif name == "rice":
        height = (8, 14, 22, 27)[stage]
        for x in ((2, 5, 7, 10, 12) if not wild else (3, 6, 9, 12)):
            tall = height - rng.randrange(4)
            lean = rng.choice((-0.08, 0, 0.08))
            stalk(x, tall, LEAF if stage < 3 or wild else ramp("a8a040"), lean)
            leaf(x, tall // 2, rng.choice((-1, 1)), 3, GREEN, False)
            if stage == 3:
                tip = round(x + lean * tall)
                for i in range(5):
                    dot(tip + (i + 1) // 2, tall - i, (TAN if not wild else BROWN)[3 if i % 2 else 2])
    return lower, upper


for name in ("onion", "cabbage", "tomato", "chilli", "corn", "rice"):
    for stage in range(4):
        lower, upper = crop(name, stage)
        if name in ("corn", "rice") and stage >= 2:
            lower.block(f"{name}_stage{stage}_lower")
            upper.block(f"{name}_stage{stage}_upper")
        else:
            lower.block(f"{name}_stage{stage}")
    lower, upper = crop(name, 3, wild=True)
    if name == "rice":
        lower.block("wild_rice_lower")
        upper.block("wild_rice_upper")
    else:
        lower.block(f"wild_{name}")


# --- station blocks ---------------------------------------------------------------------------------
def surface(colours, seed, grain=None, weights=(1, 5, 2)):
    """A plain material filling the whole tile, in three close shades."""
    rng, c = random.Random(seed), Canvas()
    close = [tuple(round(colours[2][i] * f) if i < 3 else 255 for i in range(4)) for f in (0.84, 1.0, 1.1)]
    close = [tuple(min(255, v) for v in s) for s in close]
    row = 1
    for y in range(16):
        for x in range(16):
            if grain == "along":
                row = rng.choices((0, 1, 2), weights)[0] if x % 5 == 0 else row
                c.px[x, y] = close[row]
            else:
                c.px[x, y] = close[rng.choices((0, 1, 2), weights)[0]]
    return c


def edge(c, colours):
    for i in range(16):
        c.dots(colours[1], (i, 15), (15, i)).dots(colours[3], (i, 0), (0, i))
    return c


BOARD = ramp("b98d56")
c = surface(BOARD, 1, "along")
c.line([(3, 5), (12, 5)], BOARD, outline=False, flat=1).line([(1, 9), (9, 9)], BOARD, outline=False, flat=1)
for a, b in (((5, 6), (8, 8)), ((9, 10), (12, 7)), ((4, 11), (6, 9))):
    c.line([a, b], BOARD, outline=False, flat=1)
c.dots(DARK[1], (13, 5), (13, 6), (12, 5), (12, 6)).block("cutting_board_top")
surface(ramp("9a7040"), 2, "along").block("cutting_board_side")
IRON = ramp("55585e")
edge(surface(IRON, 3), IRON).block("skillet_iron")
c = surface(ramp("3f4146"), 4)
c.oval(4, 4, 11, 11, ramp("4b4e54"), outline=False).block("skillet_inside")
surface(WOOD, 5, "along").block("skillet_handle")
POT_CLAY = ramp("7d4433")
c = surface(POT_CLAY, 6)
for x in range(16):
    c.dots(POT_CLAY[1], (x, 15), (x, 9)).dots(POT_CLAY[3], (x, 8)).dots(IRON[1] if x % 4 else IRON[3], (x, 7))
c.block("hearthpot_side")
surface(ramp("5f3426"), 7).block("hearthpot_rim")
c = surface(BLUE, 8)
for x, y, colours in ((4, 4, ORANGE), (9, 5, LEAF), (5, 9, CREAM), (10, 10, RED)):
    c.oval(x, y, x + 2, y + 2, colours)
c.block("hearthpot_raw")
c = surface(ramp("b5752e"), 9)
for x, y in ((4, 5), (9, 4), (7, 9), (11, 10), (4, 11)):
    c.oval(x, y, x + 1, y + 1, ramp("d89a48"), outline=False)
c.dots(LEAF[2], (6, 6), (10, 8), (8, 12)).dots(CREAM[2], (11, 6), (5, 8)).block("hearthpot_cooked")


def bricks(seed):
    clay = ramp("b8694a")
    c = surface(clay, seed)
    for y in range(16):
        for x in range(16):
            if y % 4 == 3 or (x + (y // 4 % 2) * 4) % 8 == 7:
                c.px[x, y] = ramp("8a4a34")[2]
    return c


bricks(10).block("clay_oven_side")
c = surface(ramp("b8694a"), 11)
c.oval(5, 5, 10, 10, ramp("6a3626")).oval(6, 6, 9, 9, DARK, outline=False, flat=0).block("clay_oven_top")
for name, glow in (("clay_oven_front", False), ("clay_oven_front_lit", True)):
    c = bricks(10)
    for x in range(2, 14):
        c.dots(ramp("8a4a34")[3 if x % 3 else 2], (x, 4)).dots(ramp("e07a2a")[2] if glow else ramp("8a4a34")[2], (x, 13))
    for y in range(4, 14):
        c.dots(ramp("8a4a34")[2], (1, y), (14, y))
    c.block(name)
    surface(ramp("d8651e") if glow else ramp("4a2a20"), 12).block(name + "_inside")
HOT = [(92, 26, 14, 255), (190, 62, 16, 255), (240, 130, 24, 255), (255, 214, 92, 255)]
rng, c = random.Random(31), Canvas()
for y in range(16):
    for x in range(16):
        # The mouth shows rows 5 to 12: glowing low down, sooty under the roof.
        c.px[x, y] = HOT[0 if y < 7 + rng.randrange(2) else 1 if y < 11 + rng.randrange(2) else 2]
c.block("clay_oven_glow")
c = Canvas()
for y in range(16):
    for x in range(16):
        c.px[x, y] = HOT[rng.choices((0, 1, 2, 3), (3, 3, 4, 2))[0]]
c.block("clay_oven_embers")


def flames(frames=4):
    """Tongues of flame that sway, one square picture per frame. The game plays them from the .mcmeta file."""
    strip = Image.new("RGBA", (16, 16 * frames))
    for frame in range(frames):
        for x in range(16):
            tongue = (13, 7, 11, 5)[(x // 4 + frame) % 4] - abs(x % 4 - 1.5) * 2
            for up in range(max(2, round(tongue))):
                strip.putpixel((x, 16 * frame + 15 - up), HOT[3 if up < tongue * 0.45 else 2 if up < tongue * 0.8 else 1])
    return strip


BLOCKS["clay_oven_flame"] = flames()
(OUT / "block/clay_oven_flame.png.mcmeta").write_text('{"animation": {"frametime": 4}}\n', encoding="utf-8", newline="\n")
SALTROCK = ramp("e6b8aa", 0.7)
c = surface(SALTROCK, 13, weights=(3, 4, 3))
for points in ([(1, 3), (4, 1), (7, 4), (3, 7)], [(9, 8), (13, 6), (14, 11), (10, 13)], [(3, 10), (7, 10), (6, 14), (2, 13)]):
    c.shape(points, SALTROCK)
c.dots(WHITE[3], (4, 3), (11, 9), (4, 11), (9, 2), (14, 14)).block("rock_salt")
edge(surface(ramp("a87f4c"), 14, "along"), BOARD).block("feast_platter")

# feast tops are one picture seen from above; sides are its cut edge
c = surface(MEAT, 15)
for x, y, colours in ((2, 2, ramp("c25a34")), (10, 8, ramp("c25a34")), (6, 2, YELLOW), (10, 2, ORANGE), (2, 8, YELLOW), (6, 8, LEAF)):
    c.oval(x, y, x + 3, y + 5, colours)
c.block("harvest_roast_top")
c = surface(MEAT, 16)
for x in range(0, 16, 3):
    c.line([(x, 6), (x, 15)], ramp("c25a34"), outline=False, flat=x % 4 // 2 + 1)
c.block("harvest_roast_side")
c = surface(ORANGE, 17)
c.oval(3, 3, 12, 12, BROWN).oval(4, 4, 11, 11, RICE, outline=False).dots(MEAT[2], (5, 6), (8, 5), (9, 9), (6, 10), (10, 7)).dots(LEAF[2], (7, 7), (8, 10), (6, 8), (10, 5))
c.dots(CHEESE[2], (7, 9), (9, 6), (5, 8)).block("stuffed_pumpkin_top")
c = surface(ORANGE, 18)
for x in (1, 5, 10, 14):
    c.line([(x, 0), (x, 15)], ORANGE, outline=False, flat=1)
c.block("stuffed_pumpkin_side")
c = surface(LEAF, 19)
for x, y in ((2, 2), (10, 2), (6, 8)):
    c.oval(x, y, x + 3, y + 5, FRIED)
for x, y in ((6, 3), (2, 9), (10, 9)):
    c.oval(x, y, x + 3, y + 3, KELP).oval(x + 1, y + 1, x + 2, y + 2, RICE, outline=False)
c.dots(RED[2], (7, 7), (8, 7), (5, 7)).block("fishers_platter_top")
surface(FRIED, 20).block("fishers_platter_side")
c = surface(FRIED, 21)
c.oval(4, 4, 11, 11, ramp("f0a828"), outline=False).dots(CREAM[3], (6, 6), (9, 5), (8, 9)).box(7, 7, 8, 8, ramp("f5df7a", 0.8)).block("honey_layer_cake_top")
c = surface(FRIED, 22)
for y in (8, 10, 12, 14):
    c.line([(0, y), (15, y)], CREAM if y % 4 else ORANGE, outline=False, flat=2)
c.block("honey_layer_cake_side")


# --- output -----------------------------------------------------------------------------------------
def difference(a, b):
    """0 for the same picture, 1 for opposites, counting transparency."""
    total, pairs = 0, [(a.getpixel((x, y)), b.getpixel((x, y))) for y in range(16) for x in range(16)]
    for p, q in pairs:
        total += (sum(abs(p[i] - q[i]) for i in range(3)) / 765 if p[3] and q[3] else 0.6 if p[3] != q[3] else 0)
    solid = sum(1 for p, q in pairs if p[3] or q[3])
    return total / max(1, solid)


def contact_sheet():
    names = sorted(ITEMS)
    columns, cell, label = 12, 104, 14
    rows = -(-len(names) // columns)
    sheet = Image.new("RGBA", (columns * cell, rows * (cell + label)), (139, 139, 139, 255))
    pen, font = ImageDraw.Draw(sheet), ImageFont.load_default(10)
    for i, name in enumerate(names):
        x, y = i % columns * cell, i // columns * (cell + label)
        big = ITEMS[name].resize((96, 96), Image.NEAREST)
        sheet.paste(big, (x + 4, y + 2), big)
        pen.text((x + 3, y + cell - 4), name[:20], fill=(255, 255, 255, 255), font=font)
    sheet.convert("RGB").save(ART / "cooking_contact_sheet.png")


for folder, pictures in (("item", ITEMS), ("block", BLOCKS)):
    for name, image in pictures.items():
        path = OUT / folder / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
contact_sheet()
wanted = set(re.findall(r'"layer0": "vailor_harvest:item/(\w+)"', "".join(p.read_text() for p in (OUT.parent / "models/item").glob("*.json"))))
print("items without a texture:", sorted(n for n in wanted - set(ITEMS) if "wickroot" not in n and n != "compost"))
print("unused:", sorted(set(ITEMS) - wanted))
names = sorted(ITEMS)
alike = sorted((difference(ITEMS[a], ITEMS[b]), a, b) for i, a in enumerate(names) for b in names[i + 1:])
print("most alike:", *(f"{d:.3f} {a} / {b}" for d, a, b in alike[:14]), sep="\n  ")

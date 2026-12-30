"""Paints every texture of the cooking slice from scratch.

Run: python art/make_cooking_textures.py
Writes the textures and `art/cooking_contact_sheet.png`, and lists pictures that look too alike.
The items are in food_icons.py. This file paints the blocks: shapes are masks, which `Canvas` shades from the top left in four steps.
"""
import colorsys
import random
import re
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

import food_icons

ART = Path(__file__).resolve().parent
OUT = ART.parent / "src/main/resources/assets/vailor_harvest/textures"
ITEMS, BLOCKS = food_icons.ICONS, {}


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

    def block(self, name):
        assert name not in BLOCKS, name
        BLOCKS[name] = self.image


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
print("items without a texture:", sorted(n for n in wanted - set(ITEMS) if "wickroot" not in n))
print("unused:", sorted(set(ITEMS) - wanted))
names = sorted(ITEMS)
alike = sorted((difference(ITEMS[a], ITEMS[b]), a, b) for i, a in enumerate(names) for b in names[i + 1:])
print("most alike:", *(f"{d:.3f} {a} / {b}" for d, a, b in alike[:14]), sep="\n  ")

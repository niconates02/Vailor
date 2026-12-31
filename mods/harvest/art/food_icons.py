"""Paints the icons of Harvest's food, tools and pantry. Used by make_cooking_textures.py.

They follow the manner of the game's own items: small, often lying aslant, an outline in a darker shade of the thing's
own color that is lighter towards the upper left, a few soft patches of shade, one glint, and little detail.
"""
import colorsys
import math
import random

from PIL import Image, ImageDraw

ICONS = {}
ALL = [(x, y) for y in range(16) for x in range(16)]


def ramp(hexcode, depth=1.0):
    """Six steps: outline in shadow, outline in light, shade, body, light, glint."""
    r, g, b = (int(hexcode[i:i + 2], 16) / 255 for i in (0, 2, 4))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    steps = []
    for value, sat, shift in ((0.40, 1.12, -0.03), (0.58, 1.12, -0.022), (0.80, 1.06, -0.012), (1, 1, 0), (1.14, 0.84, 0.01), (1.3, 0.5, 0.016)):
        value = 1 - (1 - value) * depth
        c = colorsys.hsv_to_rgb((h + shift) % 1, min(1, s * sat), min(1, v * value))
        steps.append(tuple(round(x * 255) for x in c) + (255,))
    return steps


RED, GREEN, LEAF, YELLOW, ORANGE = ramp("c42a20"), ramp("4a8a2c"), ramp("78ad3e"), ramp("e6bb38"), ramp("dc7a24")
CRUST, BREAD, DOUGH, PALE = ramp("cf9140"), ramp("b37a2c"), ramp("e6d2a4", 0.75), ramp("efdcae", 0.7)
MEAT, SEAR, RAW, FAT = ramp("8e5030"), ramp("a96236"), ramp("d2524e"), ramp("eebcaa", 0.7)
CREAM, WHITE, RICE, BONE = ramp("efe2bc", 0.7), ramp("f0eee6", 0.6), ramp("ece7d4", 0.55), ramp("e2d8bc", 0.9)
PURPLE, PINK, BROWN, DARK = ramp("83397a"), ramp("e08494"), ramp("74492a"), ramp("3b332f")
FISH, FRIED, CHEESE, KELP = ramp("8ea2ac"), ramp("d4953a"), ramp("eebb42"), ramp("40602f")
STEEL, FLINT, ONION, TAN = ramp("bfc4c9"), ramp("50545a"), ramp("cc8c48"), ramp("bf9c6c", 0.9)
WOOD = [(40, 30, 13, 255), (59, 44, 18, 255), (78, 59, 26, 255), (97, 74, 34, 255), (117, 91, 44, 255), (137, 108, 56, 255)]
CLAY, CHINA, BLUE, TIN = ramp("a75f42"), ramp("c6c2b6", 0.85), ramp("5877a8"), ramp("9da2a8")
STICK = [(40, 30, 11, 255), (73, 54, 21, 255), (104, 78, 30, 255), (137, 103, 39, 255), (150, 116, 50, 255), (166, 134, 66, 255)]
GLASS = [(84, 128, 152, 255), (124, 170, 192, 255), (164, 206, 222, 255), (190, 226, 238, 255), (218, 242, 248, 255), (250, 255, 255, 255)]


def oval(x0, y0, x1, y1):
    cx, cy, rx, ry = (x0 + x1) / 2, (y0 + y1) / 2, (x1 - x0 + 1) / 2, (y1 - y0 + 1) / 2
    return {(x, y) for x, y in ALL if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0}


def tilt(cx, cy, along, across, degrees=-40, square=2.0):
    """An ellipse whose long side rises to the right. square above 2 makes it blunter."""
    a = math.radians(degrees)
    found = set()
    for x, y in ALL:
        u, v = (x - cx) * math.cos(a) + (y - cy) * math.sin(a), -(x - cx) * math.sin(a) + (y - cy) * math.cos(a)
        if abs(u / along) ** square + abs(v / across) ** square <= 1:
            found.add((x, y))
    return found


def poly(*points):
    mask = Image.new("1", (16, 16))
    ImageDraw.Draw(mask).polygon(points, fill=1, outline=1)
    found = {p for p in ALL if mask.getpixel(p)}
    # No single pixels sticking out at the corners.
    return {(x, y) for x, y in found if sum(p in found for p in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))) > 1}


def line(*points, width=1):
    mask = Image.new("1", (16, 16))
    ImageDraw.Draw(mask).line(points, fill=1, width=width)
    return {p for p in ALL if mask.getpixel(p)}


class Icon:
    def __init__(self):
        self.image = Image.new("RGBA", (16, 16))
        self.px = self.image.load()

    def blob(self, mask, colors, glint=True, low=0.24, high=-0.3, patch=0.13, seed=0, rim=True):
        """Shades a shape as one rounded thing. patch is how uneven the shade is, in soft spots of two or three pixels."""
        mask = {p for p in mask if 0 <= p[0] < 16 and 0 <= p[1] < 16}
        xs, ys = [p[0] for p in mask], [p[1] for p in mask]
        cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
        rx, ry = max(1, (max(xs) - min(xs)) / 2), max(1, (max(ys) - min(ys)) / 2)
        rng = random.Random(seed * 7 + len(mask))
        soft = [[rng.uniform(-1, 1) for _ in range(9)] for _ in range(12)]
        inner = []
        for x, y in mask:
            below = (x + 1, y) not in mask or (x, y + 1) not in mask
            above = (x - 1, y) not in mask or (x, y - 1) not in mask
            lean = ((x - cx) / rx + (y - cy) / ry) / 2
            if rim and (below or above):
                tone = 0 if below and lean > -0.25 else 1
            else:
                lean += soft[(y + x // 2) // 2][x // 2] * patch
                tone = 4 if lean < high else 3 if lean < low else 2
                inner.append((x, y))
            self.px[x, y] = colors[tone]
        if glint and inner:
            gx, gy = min(inner, key=lambda p: (p[0] - cx + rx * 0.42) ** 2 + (p[1] - cy + ry * 0.42) ** 2)
            self.dots(colors[5], (gx, gy))
            if (gx + 1, gy - 1) in inner:
                self.dots(colors[5], (gx + 1, gy - 1))
        return self

    def flat(self, mask, color):
        return self.dots(color, *mask)

    def on(self, mask, color):
        """Only where something is painted already."""
        return self.dots(color, *[p for p in mask if p in ALL and self.px[p][3]])

    def dots(self, color, *places):
        for x, y in places:
            if 0 <= x < 16 and 0 <= y < 16:
                self.px[x, y] = color
        return self

    def rows(self, x, y, rows, colors, /, **others):
        """Digits are steps of colors, letters whatever others says."""
        for dy, row in enumerate(rows):
            for dx, c in enumerate(row):
                if c.isdigit():
                    self.dots(colors[int(c)], (x + dx, y + dy))
                elif c in others:
                    self.dots(others[c], (x + dx, y + dy))
        return self

    def bits(self, colors, *places):
        """Small pieces lying in a dish: two by two, lit from the upper left."""
        for x, y in places:
            self.rows(x, y, ["43", "31"], colors)
        return self

    def lumps(self, colors, *places):
        for x, y in places:
            self.rows(x, y, [".43.", "4432", ".21."], colors)
        return self

    def item(self, name):
        assert name not in ICONS, name
        ICONS[name] = self.image


# --- dishes -----------------------------------------------------------------------------------------
def bowl(food, rim=WOOD, heap=False, seed=1):
    """Low and shallow. The food fills rows 7 to 9; heaped, it rises to row 4."""
    c = Icon().rows(1, 6, ["....222222....", ".223......322.", "23..........32", "123........321", "02333333333320", ".012333333210.", "..0012222100..", "....000000...."], rim)
    surface = {(x, 7) for x in range(5, 11)} | {(x, 8) for x in range(3, 13)} | {(x, 9) for x in range(4, 12)}
    if heap:
        surface |= {(x, 6) for x in range(4, 12)} | {(x, 7) for x in range(3, 13)} | {(x, 5) for x in range(5, 11)} | {(x, 4) for x in range(6, 9)}
        top = {p for p in surface if (p[0], p[1] - 1) not in surface or (p[0] - 1, p[1]) not in surface or (p[0] + 1, p[1]) not in surface}
        rng = random.Random(seed)
        for x, y in surface:
            c.dots(food[(2 if x > 9 or y == 9 else 4) if (x, y) in top and y < 8 else 2 if y == 9 or x + y > 17 else 4 if rng.random() < 0.3 else 3], (x, y))
    else:
        for x, y in surface:
            c.dots(food[2 if y == 7 or x == 3 else 4 if (x + y * 2) % 9 in (0, 1) and y == 9 else 3], (x, y))
    return c


def bottle(liquid, cork=TAN):
    c = Icon().rows(3, 1, ["...4321...", "...1210...", "...2..1...", "...2..1...", "..25...1..", ".2......1.", "2........1", "1........1", "1........0", "1........0", ".1......0.", "..100000.."], GLASS)
    c.rows(6, 1, ["432", "210"], cork).rows(6, 1, ["4321", "2210"], cork)
    c.rows(4, 7, ["44444433", "33333332", "43333322", "33333221", ".322221."], liquid)
    return c.dots(GLASS[5], (5, 7), (5, 8)).dots(GLASS[4], (6, 6))


def jar(filling, lid):
    c = Icon().rows(4, 3, [".222221.", "2......1", "2......1", "2......1", "2......0", "1......0", "1......0", "1......0", ".100000."], GLASS)
    c.rows(5, 4, ["333332", "433332", "333322", "433322", "333222", "332222", "322221"], filling)
    c.rows(4, 1, [".443332.", "43333221", ".110000."], lid)
    return c.dots(GLASS[5], (5, 5), (5, 6))


def pie(crust, filling):
    """Whole, seen from above and in front: a thin crimped edge, the lid, and the side of the crust below it."""
    c = Icon().rows(1, 3, ["....414414....", "..1433333341..", ".14........41.", "14..........31", "13..........32", "14..........31", "033........320", "1033333333220 1".replace(" 1", ""), "01302330232 10".replace(" ", ""), ".012212221 10.".replace(" ", ""), "...00000000..."], crust)
    for y, (left, right) in {5: (4, 11), 6: (3, 12), 7: (3, 12), 8: (3, 12), 9: (4, 11)}.items():
        for x in range(left, right + 1):
            c.dots(filling[2 if y == 5 or x == left else 4 if x + y * 2 in (18, 19, 20) else 3], (x, y))
    return c


def heap(colors, seed=0, wide=6):
    """Loose powder or crumbs."""
    c = Icon()
    mask = set()
    for y in range(5, 14):
        half = min(wide, (y - 4) * 0.8 + 0.4)
        mask |= {(x, y) for x in range(16) if abs(x - 7.6) <= half}
    return c.blob(mask - {(1, 13), (14, 13)}, colors, seed=seed, patch=0.2)


def sack(powder):
    """Open at the top, with its edge rolled down."""
    c = Icon().rows(2, 3, ["...444444...", "..43333331..", ".4433333321.", ".1222222210.", "..14333320..", ".1433333321.", "143333333220", "143333332220", "133333332210", ".1222222210.", "..00000000.."], TAN)
    c.rows(4, 2, ["..444...", ".454444.", "44443333", ".333322."], powder)
    return c.rows(6, 9, ["433", "332", ".2."], powder)


def seeds(name, colors, *places, shape=("43", "20")):
    c = Icon()
    for i, (x, y) in enumerate(places):
        c.rows(x, y, shape if i % 2 else [row[::-1] if len(shape[0]) == 3 else row for row in shape], colors)
    c.item(name)


# --- produce and seeds -------------------------------------------------------------------------------
Icon().blob(oval(2, 4, 13, 14) - {(2, 9), (13, 9)}, RED).rows(4, 2, ["...13..", ".3.3.2.", "2433431", ".2.31.."], GREEN).dots(RED[5], (5, 7), (4, 8)).item("tomato")
c = Icon().blob(oval(3, 5, 12, 13) | {(7, 4), (8, 4), (7, 14), (8, 14)}, ONION)
c.dots(ONION[2], (8, 5), (9, 6), (9, 7), (10, 8), (10, 9), (9, 11), (6, 11), (5, 10)).dots(ONION[4], (7, 7), (7, 8), (7, 9))
c.rows(6, 1, [".3.2", ".341", "1431"], LEAF).dots(BONE[2], (6, 14), (9, 14)).dots(BONE[1], (7, 15), (8, 14)).item("onion")
c = Icon().blob(oval(1, 4, 14, 13) | {(2, 4), (13, 5)}, GREEN, glint=False, patch=0.1).on({(3, 6), (3, 9), (4, 11), (12, 10), (12, 8), (11, 12)}, GREEN[4])
c.blob(oval(4, 2, 12, 11), LEAF, glint=False, patch=0.08)
c.on({(8, 5), (8, 6), (8, 7), (8, 8), (7, 9), (7, 10)}, CREAM[3]).on({(6, 5), (7, 6), (10, 5), (9, 6), (6, 8), (7, 8), (10, 7), (9, 8)}, LEAF[5]).item("cabbage")
c = Icon().blob(tilt(9, 6, 7, 2.9, -48), YELLOW, glint=False)
for x, y in ALL:
    if c.px[x, y] in (YELLOW[3], YELLOW[4], YELLOW[2]) and (x + y) % 2:
        c.dots(YELLOW[2], (x, y))
c.blob(poly((2, 6), (5, 8), (7, 12), (3, 14), (1, 11)), GREEN, glint=False).blob(poly((5, 13), (8, 10), (12, 10), (10, 13), (6, 15), (2, 14)), LEAF, glint=False)
c.on(line((4, 14), (9, 11)), LEAF[4]).on(line((3, 8), (4, 12)), GREEN[4]).item("corn")
c = Icon().rows(1, 3, ["..........1..", ".........131.", "........1541.", "........1430.", ".......1530..", "......15430..", ".....14430...", "...1144300...", "113443200....", "04330000.....", ".000........."], RED)
c.rows(10, 1, ["..13", ".13.", "2341", ".21."], GREEN).item("chilli")
c = Icon()
for dx in (0, 2):
    c.flat(line((2 + dx, 14), (6 + dx, 9), (9 + dx, 6)), LEAF[1]).flat(line((3 + dx, 14), (7 + dx, 9)), LEAF[3])
for i, (x, y) in enumerate(((6, 7), (8, 5), (10, 3), (12, 2), (9, 8), (11, 6), (13, 5), (5, 4), (7, 2), (11, 9))):
    c.rows(x, y, ["52", "41"] if i % 2 else ["25", "13"], ramp("e4d49a", 0.9))
c.rows(3, 11, ["..13", "1332", "31.."], GREEN).item("rice")
seeds("tomato_seeds", ramp("d8bb78"), (4, 3), (9, 2), (12, 6), (6, 7), (2, 9), (9, 10), (5, 13), shape=("143", ".20"))
seeds("cabbage_seeds", ramp("6d4c3c"), (4, 3), (9, 2), (12, 5), (7, 6), (3, 7), (10, 9), (5, 11), (13, 10), (9, 13))
seeds("chilli_seeds", ramp("e2a846"), (5, 2), (10, 3), (3, 6), (8, 7), (12, 7), (5, 10), (10, 11), (3, 13))
seeds("corn_kernels", YELLOW, (3, 2), (9, 1), (12, 6), (6, 6), (1, 8), (9, 10), (4, 12), shape=(".43", "433", "120"))

# --- the cutting board's work -----------------------------------------------------------------------
c = Icon()
for x, y in ((1, 2), (6, 6)):
    c.blob(oval(x, y, x + 8, y + 7), RED, glint=False).flat(oval(x + 1, y + 1, x + 7, y + 6), ramp("e2604a")[3])
    c.on({(x + 4, y + 2), (x + 4, y + 3), (x + 4, y + 4), (x + 4, y + 5), (x + 2, y + 4), (x + 3, y + 4), (x + 5, y + 3), (x + 6, y + 3)}, RED[4])
    c.dots(ramp("f0c26a")[3], (x + 2, y + 3), (x + 5, y + 2), (x + 3, y + 5), (x + 6, y + 5)).dots(RED[2], (x + 5, y + 5), (x + 2, y + 5))
c.item("tomato_slices")
c = Icon()
for i, (x, y) in enumerate(((6, 3), (3, 6), (9, 6), (6, 8), (1, 10), (10, 10), (5, 12))):
    c.rows(x, y, ["1444", "a331", "a221", ".110"] if i % 2 else ["444b", "433b", "3321", ".110"], ramp("ded0da", 0.7), a=PURPLE[4], b=ramp("bd8fc4")[3])
c.item("chopped_onion")


def leaf(c, mask, colors, *veins):
    c.blob(mask, colors, glint=False, patch=0.2)
    for i, vein in enumerate(veins):
        c.on(line(*vein), CREAM[3] if i == 0 else colors[5])
    return c


c = leaf(Icon(), poly((7, 7), (11, 4), (14, 6), (14, 10), (11, 13), (7, 13), (6, 10)), GREEN, ((7, 12), (13, 6)), ((9, 10), (12, 10)), ((9, 8), (9, 6)))
leaf(c, poly((1, 6), (4, 3), (8, 2), (9, 6), (7, 10), (3, 11), (2, 9)), LEAF, ((3, 10), (7, 4)), ((4, 7), (3, 5)), ((5, 7), (7, 7))).item("cabbage_leaves")
c = heap(ramp("e2cd84", 0.85), 2)
for a in (((4, 11), (6, 9)), ((7, 7), (9, 8)), ((9, 11), (12, 11)), ((6, 12), (8, 11)), ((7, 5), (8, 4)), ((2, 11), (3, 10)), ((11, 8), (12, 7))):
    c.flat(line(*a), CREAM[4])
c.on({(5, 11), (8, 9), (10, 10), (8, 12)}, ramp("e2cd84")[2]).item("grated_potato")
half = {(x, y) for x, y in ALL if math.hypot(x - 7, y - 5) <= 8.2 and y >= 7 - (x - 1) * 0.42}
c = Icon().blob(half, ramp("f0a238"), glint=False)
c.on({p for p in half if math.hypot(p[0] - 7, p[1] - 5) > 7.1}, ORANGE[1]).on({p for p in half if 6.2 < math.hypot(p[0] - 7, p[1] - 5) <= 7.1}, ORANGE[2])
c.dots(CREAM[4], (5, 8), (8, 7), (10, 5), (6, 10), (9, 9)).dots(ORANGE[2], (5, 9), (8, 8), (10, 6), (6, 11), (9, 10)).item("pumpkin_slice")
c = Icon().blob(poly((3, 5), (5, 3), (10, 2), (13, 3), (14, 5), (13, 7), (13, 12), (11, 14), (5, 14), (4, 8)), BREAD, glint=False)
c.blob(poly((4, 5), (6, 4), (10, 3), (12, 5), (11, 7), (11, 12), (6, 13), (5, 8)), ramp("ead9ac", 0.7), glint=False, rim=False, patch=0.25)
c.dots(CREAM[2], (7, 6), (9, 9), (7, 11), (10, 5)).item("bread_slice")


def bacon(meat, fat):
    c = Icon()
    for dx, dy in ((0, 0), (5, 4)):
        spine = [(1, 7), (3, 7), (4, 5), (6, 5), (7, 3), (9, 3), (10, 1)]
        way = [(x + dx, y + dy) for x, y in spine]
        strip = set()
        for x, y in line(*way):
            strip |= {(x, y + d) for d in range(4)}
        c.blob(strip, meat, glint=False, patch=0.05)
        c.on({(x, y + 1) for x, y in line(*way)}, fat[4]).on({(x + 1, y + 2) for x, y in line(*way[1:]) if (x + y) % 3}, fat[2])
    return c


bacon(ramp("cf4e50"), FAT).item("raw_bacon")
bacon(ramp("963522"), ramp("d99a58")).item("fried_bacon")
c = Icon().blob(oval(2, 5, 13, 13) | {(5, 4), (6, 4), (9, 4)}, ramp("c74a48"), glint=False, patch=0.3)
c.dots(FAT[3], (5, 6), (6, 6), (9, 7), (4, 9), (7, 9), (8, 9), (11, 10), (6, 11)).dots(RAW[1], (6, 7), (7, 7), (10, 8), (5, 10), (9, 10), (8, 12), (11, 11)).item("minced_meat")


def fillet(body, stripe, skin):
    c = Icon().blob(tilt(7.5, 8, 7.6, 3.9, -35), body)
    for x in (4, 7, 10):
        c.on(line((x, 12 - x // 2), (x + 1, 9 - x // 2)) | {(x + 2, 13 - x // 2)}, stripe)
    return c.on({(x, y) for x, y in ALL if c.px[x, y][3] and (y == 15 or not c.px[x, y + 1][3]) and x < 13}, skin)


fillet(ramp("e3a28e", 0.8), FAT[5], FISH[1]).item("fish_fillet")

# --- pantry ------------------------------------------------------------------------------------------
c = heap(ramp("ece6e6", 0.6), 5)
c.dots(WHITE[2], (2, 10), (13, 8)).dots(WHITE[5], (3, 9), (12, 7)).rows(6, 8, ["52", "21"], ramp("e2d2d2", 0.7)).rows(9, 11, ["52", "21"], ramp("e2d2d2", 0.7)).item("salt")
sack(WHITE).item("flour")
sack(YELLOW).item("cornmeal")
Icon().blob(tilt(7.5, 9, 6.6, 4.7, -14), DOUGH, patch=0.18).dots(DOUGH[2], (8, 7), (9, 8), (10, 8), (5, 10), (6, 11)).item("dough")
Icon().blob(oval(3, 4, 12, 13), ramp("e8c65c", 0.85)).dots(YELLOW[2], (8, 6), (6, 9), (10, 8), (8, 11), (5, 11)).dots(CREAM[4], (9, 10), (7, 7)).item("corn_dough")
pie(DOUGH, [DOUGH[2]] * 6).on({(x, 5) for x in range(4, 12)} | {(3, 6), (3, 7), (4, 6)}, DOUGH[1]).on({(x, 9) for x in range(5, 11)}, DOUGH[3]).item("pie_crust")


def spoon(c, colors=STICK):
    return c.rows(8, 1, [".....12", "....121", "...131.", "..131..", ".131...", ".31....", "21....."], colors)


spoon(bowl(ramp("eed898", 0.7), CHINA)).item("batter")
c = Icon().blob(poly((1, 8), (9, 4), (14, 6), (14, 9), (6, 13), (1, 11)), ramp("ecc94c", 0.9), glint=False)
c.flat(poly((2, 8), (9, 5), (13, 6), (6, 9)), ramp("f6e284", 0.8)[4]).flat(line((2, 9), (6, 10), (13, 7)), ramp("f8eaa0", 0.6)[5]).flat(line((4, 7), (6, 6)), ramp("f8eaa0", 0.6)[5])
c.item("butter")
c = Icon().blob(poly((1, 9), (10, 3), (14, 6), (14, 11), (5, 14), (1, 12)), ramp("eaa92c"), glint=False, patch=0)
c.flat(poly((2, 9), (10, 4), (13, 6), (5, 10)), CHEESE[4]).flat(line((2, 10), (5, 11), (13, 7)), CHEESE[5])
c.rows(6, 11, ["11", "12"], ramp("d8902a")).rows(11, 9, ["11", "12"], ramp("d8902a")).rows(7, 6, ["22"], CHEESE).dots(CHEESE[2], (10, 6), (5, 9)).dots(ramp("d8902a")[1], (3, 12), (9, 10)).item("cheese")
# A small wheel with a slice taken out, where ordinary cheese is a wedge: deep gold rind, pale inside, a white flower on top.
Icon().rows(1, 3, ["....111111....", "..114554441 1..".replace(" ", ""), ".145w54443321.", ".14wyw4433331.", "1444w4431111 11".replace(" ", ""), "13444431PPPP10", "1233331PPhPPP0", "0122221PPPPhP0", "0112221PhPPP00", ".01122 1PPPh0..".replace(" ", ""),
                   "..00110PP00...", "....00000....."], ramp("f2b426"), P=ramp("f6dc8c", 0.7)[4], h=ramp("dcae4c")[2], w=WHITE[5], y=ORANGE[3]).item("golden_cheese")
bottle(ramp("dcb038"), STICK).dots(YELLOW[5], (8, 9), (9, 10)).item("cooking_oil")
c = Icon().blob(poly((3, 7), (6, 5), (10, 5), (13, 8), (12, 12), (8, 13), (4, 13), (2, 10)), ramp("453b36"), glint=False, patch=0.35)
c.dots(ORANGE[2], (6, 8), (9, 11)).dots(ORANGE[1], (7, 8), (9, 10)).dots(ramp("8b8580")[3], (7, 3), (8, 2), (7, 1), (10, 3)).item("burnt_food")


def knife(blade, name):
    c = Icon().rows(4, 1, ["..........11", ".........141", "........1541", ".......15430", "......15430.", ".....15430..", "....15430...", "...15430....", "...1430.....", "....00......"], blade)
    c.rows(1, 9, ["....12..", "...1331.", "..1310..", ".1310...", "1310....", "010....."], STICK)
    c.item(name)


knife(FLINT, "flint_knife")
knife(STEEL, "iron_knife")
COVER = ramp("9a4830")
c = Icon().rows(1, 2, [".......1111...", "....11144431..", ".111444333331.", "14443333333321", "1433333333332 1".replace(" ", ""), ".1433333333222", ".143333332255a", "..14333225555a", "..1332255aa000", "...12255a00...", "...0aa000.....", "....00........"], COVER, a=CREAM[1])
c.rows(5, 4, ["..34.", ".4543", "33332", ".22.."], YELLOW).item("cookbook")

# --- breads ------------------------------------------------------------------------------------------
c = Icon().blob(tilt(7.5, 8.5, 7.7, 4.3, -20), ramp("dfba74", 0.9), patch=0.2)
c.rows(4, 8, ["22", "21"], BREAD).rows(8, 6, ["23", "2."], BREAD).rows(10, 8, ["32"], BREAD).rows(7, 10, ["22"], BREAD).item("flatbread")
c = Icon().blob(poly((1, 8), (8, 4), (14, 6), (14, 10), (7, 14), (1, 12)), ramp("e3b545"), glint=False, patch=0.25)
c.flat(poly((2, 8), (8, 5), (13, 6), (7, 9)), CRUST[3]).flat(line((3, 8), (8, 5)), CRUST[4]).flat(line((2, 9), (7, 10), (13, 7)), YELLOW[4])
c.dots(YELLOW[2], (4, 11), (6, 12), (9, 11), (12, 9)).item("cornbread")


def loaf(crust, top, raw=False):
    c = Icon().blob(tilt(7.5, 8.5, 7.6, 4.4, -40, 2.4), crust, patch=0.1)
    return top(c)


def onion_top(c):
    return c.rows(4, 9, ["4.", "34"], ramp("cda0d2")).rows(7, 7, ["44", ".3"], ramp("cda0d2")).rows(9, 4, ["4.", "43"], ramp("cda0d2")).rows(8, 10, ["43"], ramp("cda0d2"))


def seed_top(c):
    return c.dots(CREAM[4], (4, 9), (6, 7), (8, 8), (9, 5), (11, 5), (6, 11), (9, 10)).dots(DARK[2], (5, 10), (7, 6), (7, 9), (10, 7), (11, 4), (8, 11))


loaf(BREAD, onion_top).item("onion_loaf")
loaf(DOUGH, onion_top).item("unbaked_onion_loaf")
loaf(ramp("8b5c30"), seed_top).item("seed_loaf")
loaf(ramp("d3c096", 0.8), seed_top).item("unbaked_seed_loaf")
for name, crust, melt in (("cheese_rolls", CRUST, CHEESE), ("unbaked_cheese_rolls", DOUGH, ramp("f0d070", 0.8))):
    c = Icon()
    for x, y in ((1, 2), (6, 6)):
        c.blob(oval(x, y, x + 8, y + 7), crust, glint=False)
        c.rows(x + 2, y + 1, [".444.", "4...4", "4.44.", "4..4.", ".33.3"], melt)
        c.rows(x + 3, y + 2, ["222", "2..", "22."], crust)
    c.item(name)
c = Icon().blob(poly((1, 11), (8, 3), (12, 7), (5, 14), (2, 14)), ramp("dfba74", 0.9), glint=False, patch=0.2)
c.blob(poly((8, 3), (11, 1), (14, 3), (14, 5), (12, 7)), LEAF, glint=False).bits(RED, (10, 3), (12, 4)).dots(MEAT[3], (11, 2), (12, 6), (9, 3)).on(line((3, 11), (6, 13)), BREAD[2])
c.dots(BREAD[2], (6, 7), (8, 8), (5, 9)).item("chilli_wrap")


# --- soups and other bowls ---------------------------------------------------------------------------
def grains(c, seed=1, colors=RICE):
    rng = random.Random(seed)
    for x, y in ALL:
        if c.px[x, y] == colors[3] and rng.random() < 0.3:
            c.dots(colors[2 if rng.random() < 0.5 else 5], (x, y))
    return c


grains(bowl(RICE, heap=True)).item("boiled_rice")
bowl(ramp("a3834c")).bits(ORANGE, (4, 7)).bits(MEAT, (7, 6)).bits(GREEN, (10, 7)).dots(CREAM[3], (6, 9), (9, 9)).item("plain_stew")
bowl(ramp("cf3a22")).flat(line((5, 8), (7, 9), (9, 8), (10, 8)), CREAM[4]).rows(7, 6, ["34", ".3"], LEAF).item("tomato_soup")
c = bowl(ramp("a5702f"))
c.blob(poly((5, 5), (9, 4), (11, 6), (7, 8)), CRUST, glint=False).dots(CHEESE[4], (7, 5), (8, 5), (8, 6), (7, 6)).dots(ONION[4], (4, 8), (11, 8), (12, 8)).item("onion_soup")
bowl(ramp("a9b764", 0.9)).rows(4, 6, [".44.", "4332"], LEAF).rows(9, 7, ["443", ".32"], GREEN).dots(ORANGE[3], (8, 8), (8, 9)).dots(ORANGE[4], (7, 9)).item("cabbage_soup")
bowl(ramp("ecd68a", 0.8)).bits(YELLOW, (4, 7), (9, 6), (7, 8), (11, 8)).dots(GREEN[3], (6, 7), (10, 9)).item("corn_chowder")
bowl(ramp("7c2b18")).lumps(ramp("a5552e"), (3, 6), (8, 5)).bits(RED, (7, 8), (11, 7)).dots(CREAM[4], (6, 9)).item("chilli_stew")
bowl(ramp("8e1e48")).flat({(6, 8), (7, 8), (8, 8), (9, 8), (7, 7), (8, 9)}, CREAM[4]).dots(LEAF[3], (8, 7), (9, 7)).item("beetroot_broth")
c = bowl(ramp("cdbb94", 0.8))
c.rows(3, 4, [".233.", "23332", ".b3b."], BROWN, b=CREAM[3]).rows(8, 5, [".34.", "3332", ".bb."], RED, b=CREAM[3]).dots(CREAM[5], (9, 6)).dots(LEAF[2], (7, 9), (12, 8)).item("woodland_stew")
bowl(ramp("e08222")).flat({(6, 8), (7, 7), (8, 7), (9, 8), (8, 9), (7, 9)}, CREAM[4]).dots(GREEN[2], (4, 8), (11, 8)).item("pumpkin_soup")

# --- pies: each has its own lid ----------------------------------------------------------------------
for name, (filling, lid) in {"apple_pie": ("a8642a", "lattice"), "berry_pie": ("7d2246", "berries"), "cranberry_pie": ("a81c20", "star"),
                             "meat_pie": ("b9722c", "slits"),
                             "chicken_pie": ("d9a552", "leaf"), "cheese_and_onion_pie": ("ecc048", "open"), "fishermans_pie": ("e8d090", "ridges")}.items():
    for raw in (False, True):
        crust = DOUGH if raw else CRUST
        inner = ramp(filling) if lid in ("lattice", "berries", "star", "open") else DOUGH if raw else ramp(filling)
        if raw and lid == "berries":
            inner = ramp("b03350")
        c = pie(crust, inner)
        if lid == "lattice":
            for k in (-3, 0, 3, 6):
                c.on({(x, y) for y in range(5, 10) for x in range(3, 13) if x - y == k + 1}, crust[4])
                c.on({(x, y) for y in range(5, 10) for x in range(3, 13) if x + y == k + 13}, crust[3])
        elif lid == "berries":
            c.bits(ramp("a8325c") if not raw else ramp("d84a60"), (4, 6), (7, 5), (10, 6), (6, 8), (9, 8)).dots(PURPLE[1], (6, 7), (9, 7), (8, 9), (12, 8))
        elif lid == "star":
            c.dots(ramp("e2483c")[4], (4, 7), (6, 5), (10, 5), (12, 7), (5, 9), (10, 9)).dots(ramp("8c1418")[1], (4, 6), (11, 6), (5, 8), (11, 8))
            c.rows(5, 5, ["...4...", ".44333.", "..332..", ".32.22."], crust)
        elif lid == "slits":
            for x in (5, 8, 11):
                c.dots(ramp("6a3416")[1], (x, 6), (x - 1, 7), (x - 1, 8)).dots(crust[4], (x - 1, 6), (x - 2, 7))
        elif lid == "leaf":
            c.on(poly((4, 8), (6, 6), (10, 5), (9, 8), (6, 9)), crust[4]).on({(5, 8), (6, 7), (7, 7), (8, 6)}, crust[2]).on({(5, 9), (6, 9), (7, 9), (8, 8), (9, 7), (10, 6)}, crust[1])
        elif lid == "open":
            c.dots(CREAM[4], (5, 7), (6, 7), (9, 6), (8, 8), (11, 8)).dots(ramp("c08ac6")[3], (4, 8), (7, 6), (10, 8), (10, 7)).dots(LEAF[2], (7, 7), (11, 6), (5, 9), (8, 9))
        else:
            for y in (6, 8):
                c.on({(x, y + (x // 2) % 2) for x in range(4, 12)}, (CREAM if raw else ramp("b87a30"))[5 if raw else 2])
            c.rows(6, 1, ["12.1", "2331", ".11."], FISH)
        c.item(("unbaked_" if raw else "") + name)


# --- roasts ------------------------------------------------------------------------------------------
def roast(name, raw_name, draw):
    for title, raw in ((name, False), (raw_name, True)):
        draw(raw).item(title)


def bone(c, x, y):
    """The end of a bone, pointing to the lower right."""
    return c.rows(x, y, ["43...", "3431.", ".3344", "..341", "..41."], BONE)


def ham(raw):
    c = Icon()
    bone(c, 10, 10)
    c.blob(tilt(6.5, 7, 6.2, 4.9, 42), ramp("e28a94") if raw else ramp("b8612c"))
    for a, b in (((4, 8), (7, 5)), ((6, 10), (9, 7))):
        c.on(line(a, b), (FAT if raw else ramp("eaa03a"))[4])
    return c.on({(3, 6), (4, 5), (8, 11)}, (FAT if raw else ramp("eaa03a"))[3])


def mutton(raw):
    c = Icon().flat(line((1, 14), (5, 10)), BONE[3]).flat(line((2, 14), (5, 11)), BONE[1]).dots(BONE[4], (1, 13), (0, 14), (1, 14)).dots(BONE[1], (2, 15))
    c.blob(tilt(9, 6.5, 5.8, 4.6, -42), ramp("c94c4a") if raw else MEAT)
    c.on(oval(9, 4, 11, 6), (FAT if raw else ramp("b57a4a"))[3])
    return c.blob(oval(9, 10, 13, 14), PURPLE).rows(11, 8, [".3", "3."], GREEN).dots(GREEN[3], (7, 5), (6, 8), (9, 9))


def rabbit(raw):
    c = Icon().rows(0, 7, ["................", ".33..........32.", "1344........4321", "0133444444443310", ".01122222222100.", "...0000000000..."], TIN)
    c.blob(tilt(7.5, 7.5, 6, 3.8, -20), ramp("dc9a88") if raw else ramp("a5642e"))
    for x, y, cap in ((2, 7, BROWN), (10, 7, RED), (6, 9, BROWN)):
        c.rows(x, y, [".33.", "4332", ".bb."], cap, b=CREAM[3])
    return c


def chicken(raw):
    skin = ramp("eab49e", 0.9) if raw else ramp("c5742a")
    c = Icon().blob(tilt(8.5, 7.5, 6.3, 4.8, -30), skin).blob(tilt(5, 10.5, 3.6, 2.5, -45), skin, glint=False)
    c.dots(BONE[4], (2, 14), (1, 13), (2, 13)).dots(BONE[2], (3, 14))
    return c.rows(7, 5, ["33", ".32"], RED).rows(10, 7, [".3", "32"], RED).dots(RED[3], (5, 9), (6, 11)).dots(GREEN[3], (9, 9), (11, 4))


def glazed_bird(raw):
    """Seen from the side on a dish, legs up to the right, the sauce running down from the back."""
    skin, sauce = ramp("eab49e", 0.9) if raw else ramp("b9682a"), ramp("b81c26")
    c = Icon().rows(0, 10, [".33..........32.", "1344444444444321", ".01222222222100.", "...0000000000..."], CHINA)
    c.rows(1, 2, ["...........bb.", "...dddd...1bbn", ".ddrrrrdd.131n", ".drlrrrrrd431.", "drlrrrrrrd330.", "1rrrdrrrd4320.", "14rd4rrd43320.", "144d44d433220.",
                  ".1444433332200", "..11333322200.", "....000000...."], skin, d=sauce[1], r=sauce[3], l=sauce[5], b=BONE[4], n=BONE[2])
    return c.bits(sauce, (1, 10), (13, 10)).dots(LEAF[3], (3, 11), (12, 11))


def cabbage_parcel(raw):
    c = Icon().blob(tilt(7.5, 8.5, 7, 4.8, -22), LEAF if raw else ramp("7c8636"), glint=False)
    c.on(line((2, 9), (6, 6), (10, 5)), CREAM[3 if raw else 2]).on(line((9, 12), (12, 9)), (GREEN if raw else ramp("5c6a26"))[2])
    c.blob(tilt(8, 8.8, 3.6, 2.2, -22), RAW if raw else MEAT, glint=False)
    return c.dots(RICE[4], (7, 9), (9, 8), (8, 9), (10, 8)).dots(RED[4], (8, 8))


def potato(raw):
    c = Icon().blob(tilt(7.5, 9, 6.9, 4.5, -18), ramp("c79c54") if raw else ramp("96683a"), glint=False)
    if raw:
        return c.blob(tilt(8, 7.5, 3.6, 1.9, -18), CREAM, glint=False).rows(6, 5, ["444", "333"], ramp("f0d66a", 0.8)).dots(ramp("c79c54")[1], (4, 10), (10, 11))
    c.blob(tilt(8, 7.5, 4.6, 2.4, -18), CREAM, glint=False)
    return c.dots(CHEESE[4], (6, 7), (8, 6), (10, 6), (7, 8)).dots(CHEESE[2], (7, 7), (9, 7), (6, 8)).dots(LEAF[3], (8, 5), (9, 6))


def vegetables(raw):
    if raw:
        c = Icon().rows(0, 6, ["...4444444444444", "..4............3", ".4............31", "4............310", "233333333333310.", "0111111111111 0..".replace(" ", "")], TIN)
        c.flat(poly((3, 7), (14, 7), (12, 9), (1, 9)), TIN[1])
    else:
        c = bowl(ramp("7d4f24"))
    for x, y, colors in ((3, 6, ORANGE), (6, 5, YELLOW), (9, 6, ONION), (6, 7, ramp("a63c2c"))):
        c.lumps(colors, (x, y))
    return c.dots(LEAF[3], (10, 5), (5, 5)) if raw else c.dots(DARK[2], (5, 7), (8, 5), (11, 7)).dots(GREEN[2], (10, 9))


roast("honey_glazed_ham", "raw_honey_ham", ham)
roast("roast_mutton", "raw_mutton_joint", mutton)
roast("mushroom_rabbit", "raw_mushroom_rabbit", rabbit)
roast("chilli_chicken", "raw_chilli_chicken", chicken)
roast("cranberry_glazed_bird", "raw_cranberry_glazed_bird", glazed_bird)
roast("stuffed_cabbage", "raw_stuffed_cabbage", cabbage_parcel)
roast("stuffed_potato", "raw_stuffed_potato", potato)
roast("roast_vegetables", "raw_vegetable_tray", vegetables)

# --- breakfasts --------------------------------------------------------------------------------------
Icon().blob(poly((2, 8), (4, 5), (8, 4), (11, 5), (14, 7), (13, 10), (10, 12), (7, 11), (4, 13), (2, 11)), WHITE, glint=False).blob(oval(5, 6, 9, 10), ramp("eaa92a")).item("fried_egg")
c = Icon().blob(tilt(7.5, 8.5, 6.8, 4.7, -20), FRIED, glint=False, patch=0.35)
for a in (((4, 9), (6, 7)), ((8, 5), (10, 6)), ((6, 11), (9, 10)), ((8, 8), (11, 8)), ((11, 5), (12, 6))):
    c.on(line(*a), ramp("efc766")[4])
c.on({(6, 9), (7, 7), (9, 9), (10, 10), (5, 11)}, FRIED[1]).item("hash_browns")
c = Icon()
for y in (9, 7, 5):
    c.blob(oval(2, y, 13, y + 4), CRUST, glint=False, patch=0.05)
c.flat(oval(4, 5, 11, 7), ramp("dca452")[4]).rows(6, 4, [".44.", "4433", ".21."], ramp("f2da70", 0.8)).dots(BREAD[2], (4, 8), (4, 9), (10, 8), (10, 9), (10, 10), (9, 7), (5, 7)).item("pancakes")
c = Icon()
for x, y in ((8, 2), (1, 4), (6, 8)):
    c.blob(oval(x, y, x + 6, y + 5), ramp("ca8428"), glint=False, patch=0.2).dots(YELLOW[4], (x + 2, y + 1), (x + 4, y + 2), (x + 3, y + 3)).dots(GREEN[2], (x + 2, y + 3))
c.item("corn_fritters")
c = Icon().blob(poly((1, 10), (3, 6), (8, 3), (13, 4), (14, 7), (8, 11), (3, 13)), ramp("ecc040", 0.95), patch=0.2)
c.on(line((2, 12), (8, 10), (13, 7)), ORANGE[2]).dots(LEAF[2], (6, 7), (9, 5), (11, 6)).dots(ramp("c08ac6")[3], (5, 9), (8, 7)).dots(BREAD[3], (10, 7), (4, 8)).item("omelette")
c = Icon().blob(poly((1, 10), (8, 7), (14, 9), (14, 11), (7, 14), (1, 12)), BREAD, glint=False)
c.flat(line((1, 9), (7, 12), (14, 8)), WHITE[4]).flat(line((1, 8), (7, 11), (14, 7)), RED[3]).flat(line((2, 8), (7, 10), (13, 7)), YELLOW[3]).dots(LEAF[3], (4, 10), (10, 10), (14, 8))
c.blob(poly((1, 7), (8, 3), (14, 6), (7, 9)), CREAM, glint=False).flat(line((2, 8), (7, 9), (13, 7)), BREAD[2]).item("egg_sandwich")
grains(bowl(ramp("dccaa0", 0.8)), 7, ramp("dccaa0", 0.8)).bits(ORANGE, (4, 7), (8, 7), (10, 8)).dots(CREAM[5], (7, 9), (6, 8)).item("rice_porridge")


def platter(colors):
    return Icon().rows(0, 7, ["....33333333....", ".334........433.", "34............32", "134..........321", ".1334444444332 0".replace(" ", ""), "..0011222111000.", "....00000000...."], colors).flat(oval(2, 8, 13, 10), colors[2])


c = platter(BLUE)
c.blob(oval(1, 4, 8, 9), WHITE, glint=False).rows(3, 5, [".44", "443", "332"], YELLOW).rows(8, 5, ["131....", "24431..", ".124431", "...1220"], ramp("a4452a")).rows(6, 9, ["4433", "3321"], FRIED).rows(10, 9, ["443", "221"], CREAM)
c.item("full_breakfast")
bowl(ramp("eaba38"), CHINA).dots(CREAM[5], (6, 8), (10, 8)).bits(ORANGE, (7, 7)).dots(LEAF[2], (5, 8), (9, 9), (11, 8), (8, 9)).item("omelette_mix")
spoon(bowl(ramp("dfc27c", 0.9), CHINA).bits(YELLOW, (4, 7), (6, 8), (10, 8)).dots(GREEN[3], (8, 8)), TIN).item("fritter_mix")

# --- fish --------------------------------------------------------------------------------------------
fillet(ramp("cd8a30"), FRIED[1], FRIED[0]).rows(10, 11, [".144", "1430", ".00."], ramp("ecd24a", 0.9)).item("fried_fish")
for name, cake, fleck in (("fish_cakes", ramp("bd7a30"), ramp("e8c088")), ("raw_fish_cakes", ramp("d9ccb4", 0.8), FISH)):
    c = Icon()
    for x, y in ((7, 2), (1, 5), (6, 8)):
        c.blob(oval(x, y, x + 7, y + 5), cake, glint=False, patch=0.2).dots(fleck[4], (x + 2, y + 2), (x + 4, y + 1)).dots(fleck[2], (x + 4, y + 3), (x + 3, y + 2)).dots(LEAF[2], (x + 3, y + 3))
    c.item(name)
c = Icon()
for x, y in ((8, 2), (1, 4), (6, 8)):
    c.blob(oval(x, y, x + 6, y + 6), ramp("34502c"), glint=False).flat(oval(x + 1, y + 1, x + 5, y + 5), RICE[4]).dots(RICE[2], (x + 5, y + 3), (x + 3, y + 5), (x + 4, y + 4)).rows(x + 2, y + 2, ["43", "32"], ramp("e67e52"))
c.item("kelp_rolls")
c = Icon()
for x, y in ((8, 3), (10, 4), (12, 5), (6, 4)):
    c.flat(line((x, y), (x - 1, y + 5)), YELLOW[4]).flat(line((x + 1, y), (x, y + 5)), YELLOW[2])
c.blob(tilt(5.5, 5.5, 4.8, 2.4, -50), FRIED).blob(poly((1, 8), (14, 8), (11, 14), (4, 14)), CHINA, glint=False)
c.dots(CHINA[1], (4, 10), (6, 10), (9, 10), (11, 10), (6, 12), (8, 12)).item("fish_and_chips")
c = grains(bowl(RICE, BLUE, heap=True), 4)
c.blob(poly((4, 5), (9, 3), (12, 5), (7, 8)), ramp("ea7a4c"), glint=False).dots(FAT[4], (7, 5), (8, 6), (9, 4), (10, 5)).item("salmon_and_rice")
bowl(ramp("bd5228")).rows(4, 5, [".44", "443", "33."], WHITE).rows(9, 6, ["343", "4.2", ".."], PINK).bits(FISH, (7, 8)).dots(LEAF[3], (8, 7), (12, 8)).item("seafood_stew")
bowl(ramp("d6981e")).lumps(ORANGE, (3, 6)).bits(WHITE, (7, 6)).rows(9, 7, ["44", ".3"], RED).dots(LEAF[3], (8, 9), (11, 8), (6, 5)).dots(RICE[5], (12, 8), (10, 9), (9, 9)).item("reef_curry")

# --- sweets ------------------------------------------------------------------------------------------
for name, bake, glaze in (("honey_biscuits", ramp("c58a38"), ramp("eeab2c")), ("unbaked_honey_biscuits", DOUGH, ramp("ecd28a", 0.8))):
    c = Icon()
    for x, y in ((1, 2), (6, 6)):
        c.blob(oval(x, y, x + 8, y + 7), bake, glint=False)
        c.on(line((x + 2, y + 5), (x + 3, y + 2), (x + 5, y + 5), (x + 6, y + 2)), glaze[4])
    c.item(name)
c = Icon().blob(poly((4, 8), (12, 8), (11, 14), (5, 14)), ramp("c02c24"), glint=False)
for x, tone in ((6, 5), (7, 4), (10, 4)):
    c.flat(line((x, 9), (x, 13)), WHITE[tone])
for x, y in ((4, 5), (7, 3), (10, 5), (7, 6)):
    c.rows(x - 1, y - 1, [".143.", "14541", "23431", ".111."], ramp("f0dfa8", 0.9))
c.item("popcorn")
c = Icon().flat(line((8, 5), (10, 0)), STICK[3]).flat(line((9, 4), (11, 0)), STICK[1])
c.blob(oval(2, 4, 13, 14) - {(2, 9), (13, 9)}, ramp("b9281c")).on({(4, 11), (5, 12), (6, 12), (7, 11), (8, 12), (9, 13), (10, 12), (6, 13), (7, 13), (11, 11), (8, 13)}, ORANGE[3]).dots(RED[5], (5, 7), (4, 8), (6, 6)).item("toffee_apple")
c = bowl(ramp("ea8a94"), GLASS)
c.blob(oval(3, 2, 9, 8), ramp("e65e66")).blob(oval(8, 4, 12, 8), ramp("f0969c", 0.9), glint=False).dots(DARK[1], (6, 5), (5, 7), (10, 6), (8, 4)).rows(8, 1, [".34", "33."], LEAF).item("melon_sorbet")
grains(bowl(CREAM, CHINA), 12, CREAM).dots(BROWN[3], (6, 8), (7, 8), (9, 7), (10, 9)).dots(BROWN[4], (8, 7), (5, 8)).rows(7, 6, ["44", "32"], RED).item("rice_pudding")
bowl(ramp("5d331c"), CHINA, heap=True).rows(5, 3, ["..44..", ".4543.", "444332", ".3222."], CREAM).dots(BROWN[2], (8, 4), (7, 5), (9, 5)).item("chocolate_pudding")
c = Icon().blob(poly((1, 8), (10, 3), (14, 6), (14, 11), (6, 14), (1, 12)), ramp("b2682c"), glint=False, patch=0.05)
c.flat(poly((2, 8), (10, 4), (13, 6), (6, 9)), CREAM[4]).flat(line((1, 9), (6, 10), (13, 7)), CREAM[3]).flat(line((2, 11), (6, 12), (13, 9)), CREAM[2]).flat({(1, 8), (14, 6)}, CREAM[1])
c.rows(7, 5, ["443", ".32"], ORANGE).rows(9, 3, [".3", "3."], LEAF).dots(ORANGE[3], (4, 10), (9, 11), (11, 10)).item("carrot_cake")
c = Icon().rows(0, 5, ["....1111111111..", "...1..........31", "..1..........310", ".1..........3210", "1433333333332210", "1322222222222 10.".replace(" ", ""), "132222222222 10..".replace(" ", ""), ".0000000000000 ..".replace(" ", "")], TIN)
c.flat(poly((4, 6), (13, 6), (10, 8), (2, 8)), ramp("dcab68", 0.9)[3]).dots(ramp("dcab68", 0.9)[4], (5, 6), (6, 6), (4, 7), (3, 8)).dots(ORANGE[3], (7, 7), (10, 6), (5, 8), (9, 8), (11, 7)).dots(BROWN[3], (8, 6), (6, 7)).item("unbaked_carrot_cake")

# --- drinks: round flasks, each with its own token ----------------------------------------------------
bottle(ramp("d2b244")).rows(7, 8, [".5.", "545", ".5."], YELLOW).dots(ORANGE[3], (8, 9)).dots(GREEN[2], (8, 11)).item("dandelion_tea")
bottle(ramp("6d3e22")).rows(4, 7, ["44445443", "34333332"], CREAM).item("hot_cocoa")
bottle(ramp("bb6c1c")).rows(6, 8, [".34.", "3432", ".21."], RED).dots(STICK[2], (10, 7), (10, 8), (9, 9)).item("mulled_cider")
bottle(ramp("9c1e4a")).bits(ramp("d2486a"), (6, 9), (9, 8)).bits(PURPLE, (8, 10)).item("berry_cordial")
bottle(ramp("e25452")).dots(DARK[1], (7, 9), (9, 8), (10, 10), (6, 10)).on({(5, 11), (6, 11), (7, 11), (8, 11), (9, 11), (10, 11)}, LEAF[3]).item("melon_juice")
bottle(ramp("b82a18")).flat(line((8, 9), (11, 2)), LEAF[2]).flat(line((9, 9), (12, 2)), LEAF[4]).rows(10, 1, [".34", "3.2"], LEAF).item("tomato_juice")

# --- preserves and dry goods ---------------------------------------------------------------------------
c = jar(ramp("c3cba4", 0.8), TIN)
for x, y in ((5, 4), (8, 5), (6, 7), (8, 8)):
    c.rows(x, y, ["454", "443", ".2."], ramp("eae2d2", 0.7))
c.dots(RED[3], (5, 9), (10, 7)).item("pickled_onions")
c = jar(ramp("cfcf84", 0.9), STICK)
for a in (((5, 5), (8, 6)), ((8, 4), (10, 5)), ((5, 9), (8, 8)), ((8, 10), (10, 8)), ((5, 7), (6, 6))):
    c.flat(line(*a), LEAF[2])
c.item("sauerkraut")
c = jar(ramp("9a1d3e"), RED)
c.dots(WHITE[4], (5, 1), (8, 1), (6, 2), (9, 2), (10, 1)).rows(6, 6, ["444", "4a3", "333"], CREAM, a=RED[3]).item("berry_jam")
# Whole berries in their own thick juice.
c = bowl(ramp("9e1522"), CHINA)
for x, y in ((3, 6), (6, 5), (9, 6), (7, 7)):
    c.rows(x, y, [".33.", "3542", "1221"], ramp("cf2a2e"))
c.item("cranberry_sauce")
c = Icon()
for x, y in ((1, 5), (5, 6), (9, 7)):
    c.blob(line((x, y + 6), (x + 2, y + 2), (x + 4, y - 4), width=3), ramp("74301e"), glint=False, patch=0.05).on({(x + 2, y + 1), (x + 3, y - 1), (x + 1, y + 4)}, ramp("ab5c3a")[4])
c.item("jerky")
c = Icon().blob(tilt(7.5, 8, 6.9, 4.4, -35), ramp("c4504c")).on(line((5, 11), (10, 7)), FAT[3])
c.dots(WHITE[5], (4, 8), (7, 6), (10, 4), (8, 9), (11, 7), (6, 12), (12, 11), (13, 12), (3, 13), (10, 12)).item("salted_meat")


def whole_fish(body, head=(3, 9)):
    """Head to the lower left, tail to the upper right."""
    c = Icon().rows(1, 1, ["...........11.", "..........142.", ".......1.14411", ".....11114431.", "....15544430..", "...154443320..", "..1544433310..", ".15444332 0...".replace(" ", ""), ".1444433 0....".replace(" ", ""), "144443320.....", "13443300......", "0133000.......", ".000.........."], body)
    return c.dots(DARK[0], (3, 10)).on(line((5, 9), (6, 11)), body[1])


c = whole_fish(ramp("bf9a66"))
for a in (((6, 6), (8, 9)), ((8, 5), (10, 7))):
    c.on(line(*a), ramp("bf9a66")[1])
c.flat(line((10, 10), (14, 7)), TAN[2]).item("salt_fish")
c = whole_fish(FISH)
c.dots(WHITE[5], (5, 7), (7, 8), (8, 5), (4, 11), (10, 6), (11, 4), (11, 11), (9, 13), (3, 4), (13, 9), (6, 2)).item("salted_fish")
c = Icon()
for x, y in ((8, 2), (2, 4), (7, 8)):
    c.blob(tilt(x + 2.5, y + 2.5, 3.6, 2.7, -25), ramp("8e2a1c"), glint=False, patch=0.2).on({(x + 2, y + 2), (x + 3, y + 2), (x + 2, y + 3)}, ramp("c4583a")[3])
c.item("dried_tomatoes")
BISCUIT = ["...1111...", ".11444411.", "1443444331", "1434432430", "1443444330", "1344334320", "1434432320", "0333333220", ".00222200.", "...0000..."]
c = Icon().rows(1, 2, BISCUIT, ramp("cfa764"))
c.rows(5, 5, BISCUIT, ramp("cfa764")).dots(ramp("cfa764")[1], (8, 8), (11, 8), (8, 11), (11, 11), (4, 5)).item("hardtack")
Icon().rows(3, 3, BISCUIT, DOUGH).dots(DOUGH[1], (6, 6), (9, 6), (6, 9), (9, 9)).item("unbaked_hardtack")


# --- wild food: skewers, parcels and pots for whatever was hunted or caught ---------------------------
def skewer(*chunks):
    c = Icon().flat({(x, 15 - x) for x in range(1, 15)}, STICK[3]).flat({(x, 16 - x) for x in range(2, 15)}, STICK[1])
    for i, colors in enumerate(chunks):
        c.rows(2 + 3 * i, 9 - 3 * i, [".14.", "1431", "3320", ".00."] if i % 2 else [".111", "1541", "1430", "000."], colors)
    return c


skewer(MEAT, ORANGE, MEAT, ORANGE).item("savanna_skewers")
skewer(RAW, ORANGE, RAW, ORANGE).item("raw_savanna_skewers")
skewer(FRIED, PURPLE, FRIED, PURPLE).item("fish_skewers")
skewer(FISH, PURPLE, FISH, PURPLE).item("raw_fish_skewers")
bowl(ramp("6c4524")).lumps(SEAR, (3, 5), (8, 5)).bits(ORANGE, (6, 8), (12, 8)).bits(ramp("d9b560"), (9, 8)).item("drovers_stew")
bowl(ramp("402213"), CLAY).lumps(MEAT, (3, 6), (7, 5)).dots(CREAM[4], (6, 9), (11, 8), (10, 7), (8, 8)).item("cocoa_braise")
bowl(ramp("84a48e", 0.9)).rows(3, 5, ["..44..1", ".443312", "4333221", ".22.."], FISH).dots(DARK[0], (4, 7)).bits(ORANGE, (10, 8)).dots(LEAF[3], (8, 9), (11, 7)).item("river_stew")
bowl(ramp("ece4ce", 0.7), BLUE).rows(4, 6, [".443", "4432"], ramp("ea9070")).dots(KELP[2], (9, 8), (10, 7), (11, 8), (8, 9), (7, 9)).dots(KELP[4], (10, 8)).item("sea_chowder")
c = Icon().rows(0, 6, ["....33333333....", "..33........32..", ".3............2.", ".2............1.", ".12..........21.", "..122222222210..", "...0011111000...", ".....000000....."], ramp("5a5d63")).blob(oval(3, 5, 12, 11), ramp("efcb48", 0.9), glint=False, patch=0.35)
c.bits(BROWN, (5, 6), (9, 8)).bits(CREAM, (8, 6), (6, 9)).item("herders_scramble")
bowl(ramp("f0d470", 0.8), TIN).bits(BROWN, (4, 7), (9, 8)).bits(CREAM, (7, 6)).dots(ORANGE[4], (6, 9), (8, 9), (11, 8)).item("scramble_mix")
for name, sauce, white in (("baked_eggs", ramp("a62c30"), WHITE), ("unbaked_eggs", ramp("cf6a58"), ramp("cfe0dc", 0.7))):
    c = bowl(sauce, CLAY)
    for x in (3, 8):
        c.rows(x, 6, [".444.", "44yz3", ".333."], white, y=(YELLOW if name == "baked_eggs" else ORANGE)[4], z=(YELLOW if name == "baked_eggs" else ORANGE)[2])
    c.item(name)
for name, meat, glaze in (("melon_glazed_roast", ramp("9f5428"), ramp("e2463a")), ("raw_melon_roast", ramp("cc5652"), ramp("f08e8c"))):
    c = Icon().blob(tilt(6.8, 7, 6.6, 4.5, -30), meat, glint=False).on({(3, 7), (4, 6), (5, 5), (6, 4), (7, 4), (8, 4), (9, 3), (5, 6), (6, 5), (6, 6), (7, 5), (7, 6), (7, 7), (9, 4), (9, 5), (4, 7), (4, 8)}, glaze[3])
    c.dots(glaze[5], (6, 5), (5, 6)).rows(8, 9, ["....13", "..1332", "133331", "aaaa3b", ".bbbb."], ramp("d8362c"), a=LEAF[4], b=GREEN[2]).dots(DARK[0], (11, 11), (12, 10)).item(name)
for name, leaves, fish in (("leaf_wrapped_fish", ramp("747c30"), FRIED), ("raw_leaf_wrapped_fish", ramp("5a9a38"), FISH)):
    c = whole_fish(fish).blob(tilt(7, 8.4, 5, 3.9, -45), leaves, glint=False)
    c.on(line((4, 11), (10, 5)), leaves[4]).on(line((4, 7), (8, 11)), TAN[4]).on(line((6, 4), (11, 9)), TAN[4]).item(name)
for name, crust, fish in (("kelp_crusted_fish", ramp("56622a"), ramp("cd8a30")), ("raw_kelp_crusted_fish", KELP, ramp("e3a28e", 0.8))):
    c = fillet(fish, fish[4], fish[0]).blob({p for p in tilt(7, 7, 6.6, 3, -35)}, crust, glint=False, patch=0.35)
    c.dots(LEAF[4], (5, 7), (8, 5), (10, 5)).dots(CREAM[4], (7, 7), (4, 9), (10, 3)).item(name)

# --- the wick root's own dishes and the compost it grows in ---------------------------------------------
c = heap(ramp("5a4432"), 9)
c.dots(ramp("4d8576")[2], (6, 9), (10, 11)).dots(ramp("9a7a58")[3], (8, 7), (4, 11), (9, 12)).dots(ramp("5a4432")[1], (7, 10), (5, 12), (11, 10)).item("compost")
bowl(ramp("bdb49e", 0.8), CLAY).bits(ramp("8f7a86"), (4, 7), (9, 8)).bits(ramp("4d8576"), (7, 6), (11, 8)).item("raw_wickroot_pottage")
bowl(ramp("cc7c26"), CLAY).bits(ramp("f0b04a"), (4, 7), (9, 8), (7, 8)).bits(ramp("4d8576"), (7, 6)).dots(WHITE[2], (6, 2), (5, 3), (6, 4), (10, 1), (9, 2), (10, 3)).item("wickroot_pottage")

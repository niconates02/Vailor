"""Draws every plant texture and the contact sheet. Run from mods/wilds: python art/make_plant_textures.py

Each plant is one function, so a plant that reads badly in the game is changed in one place.
"""
from pathlib import Path

from PIL import Image, ImageDraw

import tree_textures
from plant_canvas import BROWN, DEEP, GREEN, GREY, OLIVE, Canvas, ramp

HERE = Path(__file__).parent
OUT = HERE.parent / "src/main/resources/assets/vailor_wilds/textures"

PURPLE = ramp("55348c", "7549b4", "9a6fd6", "c3a3ee")
BLUE = ramp("2f3f9e", "4659c4", "6a80e0", "9db0f5")
MAGENTA = ramp("8a2f73", "b04794", "d06cb6", "eb9fd6")
PINK = ramp("b34a78", "d9709c", "f09bbd", "fccbdc")
WHITE = ramp("a9b3a6", "cfd6ca", "e9eee4", "ffffff")
YELLOW = ramp("b27a12", "dba51c", "f5cc33", "ffe97a")
ORANGE = ramp("9c3f10", "cf5f17", "ee8a26", "fbb655")
RED = ramp("7d1717", "a92420", "d03a2c", "ea6a4c")
SKY = ramp("4a67b0", "6a8bd0", "93b1e8", "c4d8fa")

TEXTURES = {}


def block(height=16):
    def register(draw):
        def make():
            c = Canvas(draw.__name__, height)
            draw(c)
            return c.img
        TEXTURES[("block", draw.__name__)] = (make, height)
        return draw
    return register


def item(draw):
    def make():
        c = Canvas(draw.__name__)
        draw(c)
        return c.img
    TEXTURES[("item", draw.__name__)] = (make, 16)
    return draw


@block()
def lavender(c):
    for x, top, foot in ((3, 1, 6), (7, 0, 7), (11, 2, 9), (14, 4, 10), (1, 5, 5)):
        c.line([(x, top + 5), (x, 11), (foot, 15)], GREY)
        c.stamp(".2/23/12/31/12/21", x - 1, top, PURPLE)
    for base, tip in (((6, 15), (3, 11)), ((8, 15), (9, 10)), ((10, 15), (13, 12))):
        c.blade(base, tip, 2, GREY)


@block()
def bluebell(c):
    c.blade((6, 15), (1, 9), 3, GREEN)
    c.blade((8, 15), (14, 11), 3, GREEN)
    c.line([(7, 15), (7, 5), (9, 2), (12, 2), (13, 3)], DEEP)
    c.line([(6, 10), (4, 6), (2, 5)], DEEP)
    bell = ".2./232/121/1.1"
    c.stamp(bell, 12, 3, BLUE)
    c.stamp(bell, 8, 3, BLUE)
    c.stamp(bell, 9, 8, BLUE)
    c.stamp(bell, 1, 5, BLUE)
    c.stamp(bell, 4, 7, BLUE)


@block()
def heather(c):
    twigs = (((7, 15), (3, 9), (2, 3)), ((7, 15), (6, 8), (6, 1)), ((8, 15), (10, 8), (10, 2)), ((8, 15), (12, 10), (14, 5)))
    for twig in twigs:
        for i, (x, y) in enumerate(c.line(list(twig), OLIVE)):
            if y < 12:
                side = 1 if i % 2 else -1
                c.dot(x + side, y, MAGENTA[1 + i % 3])
                if i % 3 == 0:
                    c.dot(x - side, y, MAGENTA[2])
                if y < 5:
                    c.dot(x, y, MAGENTA[2 + i % 2])
    c.line([(7, 15), (7, 12)], BROWN)
    c.line([(8, 15), (9, 12)], BROWN)


@block()
def snowdrop(c):
    for base, tip in (((5, 15), (2, 9)), ((8, 15), (8, 8)), ((10, 15), (14, 10))):
        c.blade(base, tip, 2, GREEN)
    c.line([(6, 15), (6, 6), (5, 5), (4, 5)], DEEP)
    c.line([(9, 15), (10, 5), (11, 4), (12, 5)], DEEP)
    head = ".0./.3./232/323/2.2"
    c.stamp(head, 2, 5, [GREEN[2]] + WHITE[1:])
    c.stamp(head, 11, 5, [GREEN[2]] + WHITE[1:])


@block()
def edelweiss(c):
    wool = [YELLOW[1]] + ramp("a8ab8c", "d3d5b8", "f3f3e2")
    star = "...3.../3..3..3/.32323./..202../3202023/.32023./..323../.3.2.3."
    c.line([(6, 15), (5, 10)], GREY)
    c.line([(9, 15), (11, 11)], GREY)
    for base, tip in (((6, 15), (2, 12)), ((8, 15), (8, 11)), ((9, 15), (13, 13))):
        c.blade(base, tip, 3, GREY)
    c.stamp(star, 1, 2, wool)
    c.stamp("..3../32023/.202./32323/.3.3.", 9, 7, wool)


@block()
def desert_marigold(c):
    for x, y, foot in ((3, 3, 6), (8, 1, 8), (12, 5, 9)):
        c.line([(x, y + 3), (x, 10), (foot, 14)], GREY)
        c.stamp(".232./23332/33033/12321/.121.", x - 2, y - 1, [ORANGE[2]] + YELLOW[1:])
    for base, tip in (((6, 15), (1, 12)), ((7, 15), (4, 11)), ((8, 15), (11, 11)), ((9, 15), (14, 13))):
        c.blade(base, tip, 3, GREY)


@block()
def moth_orchid(c):
    c.line([(8, 15), (9, 8), (7, 3), (3, 1)], DEEP)
    c.line([(9, 9), (12, 6), (13, 4)], DEEP)
    bloom = ".33.33./3332333/.320.23/..202../...2..."
    c.stamp(bloom, 0, 1, [RED[1]] + PINK[1:])
    c.stamp(bloom, 7, 3, [RED[1]] + PINK[1:])
    c.stamp(".3.3./33033/.202.", 3, 7, [RED[1]] + PINK[1:])
    c.blade((8, 15), (1, 12), 4, DEEP)
    c.blade((9, 15), (15, 11), 4, DEEP)


@block()
def tiger_orchid(c):
    c.line([(7, 15), (7, 2)], OLIVE)
    c.line([(7, 8), (11, 4)], OLIVE)
    bloom = "3...3/.202./23032/.202./3.2.3"
    c.stamp(bloom, 1, 5, [BROWN[0]] + ORANGE[1:])
    c.stamp(bloom, 5, 0, [BROWN[0]] + ORANGE[1:])
    c.stamp(bloom, 10, 3, [BROWN[0]] + ORANGE[1:])
    for base, tip in (((6, 15), (1, 10)), ((8, 15), (14, 9)), ((7, 15), (4, 11)), ((8, 15), (11, 11))):
        c.blade(base, tip, 2, OLIVE)


@block()
def ghost_pipe(c):
    pale = ramp("9aa3b0", "c3cbd4", "e0e6ea", "f8fbfb")
    for x, top, bend in ((4, 6, -1), (7, 3, 1), (11, 7, 1)):
        c.line([(x, 15), (x, top)], [pale[1], pale[2]])
        for y in range(top + 2, 15, 3):
            c.dot(x + (1 if y % 2 else -1), y, pale[1])
        left = x - 3 if bend < 0 else x
        c.stamp(".33./3323/2.12/1..1", left, top - 1, pale, flip=bend < 0)
    c.line([(3, 15), (12, 15)], [BROWN[0], BROWN[1]])


@block()
def clover(c):
    leaf = ".33.33./3223223/.21012./..232../..222../...1..."
    for x, y, foot in ((0, 9, 6), (9, 8, 9), (4, 3, 7)):
        c.line([(x + 3, y + 5), (foot, 15)], DEEP)
        c.stamp(leaf, x, y, [WHITE[1]] + GREEN[1:])
    c.line([(13, 5), (12, 10), (10, 15)], DEEP)
    c.stamp(".3./323/232/.1.", 12, 2, WHITE)


@block()
def bracken(c):
    fronds = (((7, 15), (3, 11), (0, 11)), ((8, 15), (12, 11), (15, 10)), ((7, 15), (5, 8), (1, 4)), ((8, 15), (11, 7), (14, 3)), ((8, 15), (7, 7), (8, 0)))
    for frond in fronds:
        cells = []
        for (x0, y0), (x1, y1) in zip(frond, frond[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            cells += [(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)) for i in range(n)]
        leafy = cells[3:]
        for i, (x, y) in enumerate(leafy):
            reach = round((1 - i / len(leafy)) * 3)
            for k in range(1, reach + 1):
                if (i + k) % 3:
                    c.dot(x - k, y + k // 2, GREEN[3 if k == reach else 2])
                    c.dot(x + k, y + k // 2, GREEN[2 if k == reach else 1])
        for x, y in cells:
            c.dot(x, y, OLIVE[1])


@block()
def moss_campion(c):
    for y in range(16):
        for x in range(16):
            c.dot(x, y, GREEN[c.rnd.choice((0, 1, 1, 2, 2, 3))])
    for x, y in ((1, 1), (6, 0), (11, 2), (3, 5), (8, 4), (13, 6), (0, 9), (5, 9), (10, 8), (2, 13), (7, 12), (12, 11), (9, 14)):
        c.stamp(".3./302/.2.", x, y, [YELLOW[2]] + PINK[1:])


@block()
def gorse(c):
    c.line([(8, 15), (7, 12)], BROWN)
    twigs = (((7, 14), (2, 9), (1, 4)), ((7, 14), (5, 7), (5, 2)), ((8, 14), (9, 7), (9, 0)), ((8, 14), (13, 9), (14, 4)), ((8, 14), (12, 6), (12, 2)))
    for twig in twigs:
        for i, (x, y) in enumerate(c.line(list(twig), DEEP)):
            c.dot(x + 1, y - 1, DEEP[2 + i % 2])
            if i % 2:
                c.dot(x - 1, y - 1, DEEP[1])
            if y < 11 and i % 3 != 1:
                c.dot(x, y, YELLOW[3])
                c.dot(x + 1, y, YELLOW[2])
                c.dot(x, y + 1, YELLOW[1])


@block()
def dog_rose(c):
    bush(c, GREEN, 0.86)
    rose = ".33./3203/3022/.22."
    for x, y in ((2, 3), (9, 1), (6, 6), (11, 7), (1, 9)):
        c.stamp(rose, x, y, [YELLOW[2]] + PINK[1:])
    c.stamp("2/1", 14, 5, RED)
    c.stamp("2/1", 5, 11, RED)


@block()
def hydrangea(c):
    bush(c, DEEP, 0.7)
    for cx, cy, r in ((3, 7, 2.9), (8, 3, 3.1), (13, 6, 2.7), (8, 10, 2.8)):
        for y in range(16):
            for x in range(16):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if d < r:
                    light = 2 - (y - cy) / r * 1.2 + (0.6 if (x + y) % 2 else -0.4)
                    c.dot(x, y, SKY[max(0, min(3, round(light)))])
        c.dot(cx, cy - 1, PURPLE[3])
        c.dot(cx - 2, cy + 1, PURPLE[2])


def bush(c, tones, fullness):
    """Leafy ball on a short trunk."""
    c.line([(7, 15), (7, 12)], BROWN)
    c.line([(9, 15), (8, 12)], BROWN)
    for y in range(1, 14):
        for x in range(16):
            d = ((x - 7.5) / 7.6) ** 2 + ((y - 7) / 6.8) ** 2
            if d < 1 and c.rnd.random() < fullness * (1.25 - d * 0.55):
                light = 1.8 - (y - 7) / 6 + c.rnd.uniform(-0.8, 0.8)
                c.dot(x, y, tones[max(0, min(3, round(light)))])


AGAVE = ramp("2f6b52", "43876a", "62a585", "93c9a8")


def aloe_leaves(c, tips):
    for base, tip in tips:
        c.blade(base, tip, 4, AGAVE)
        c.dot(*tip, RED[3])


@block()
def aloe(c):
    aloe_leaves(c, (((4, 15), (1, 9)), ((11, 15), (14, 8)), ((6, 15), (4, 7)), ((10, 15), (11, 7)), ((8, 15), (8, 6))))


@block()
def aloe_ripe(c):
    c.line([(8, 14), (8, 1)], OLIVE)
    c.stamp(".2./232/121/2.2/1.1", 7, 0, ORANGE)
    aloe_leaves(c, (((4, 15), (0, 10)), ((11, 15), (15, 10)), ((6, 15), (3, 6)), ((10, 15), (12, 6)), ((8, 15), (7, 9))))


@block()
def fly_agaric(c):
    c.stamp("..12../.1232./.1332./..232./..232./.12321", 5, 10, WHITE)
    c.stamp("....2222..../..23322332../.2332222222./223322332211/2222223322211/112222211111", 2, 4, RED)
    for x, y in ((5, 5), (9, 4), (11, 6), (3, 7), (7, 7), (8, 6)):
        c.dot(x, y, WHITE[3])
    c.dot(6, 5, WHITE[2])
    c.stamp("22221111", 4, 10, WHITE)


@block()
def ink_cap(c):
    ink = ramp("16141c", "3b3744", "9d978f", "d9d3c6")
    cap = "..33../.3323./.3232./332322/323212/322121/211110/101010/0.0..0"
    c.line([(6, 15), (6, 9)], WHITE)
    c.line([(7, 15), (7, 9)], WHITE[1:])
    c.stamp(cap, 4, 2, ink)
    c.line([(12, 15), (12, 12)], WHITE)
    c.stamp(".33./3232/3221/2110/0.01", 10, 7, ink)
    c.line([(2, 15), (2, 13)], WHITE)
    c.stamp(".3./332/210", 1, 10, ink)


@block()
def foxfire(c):
    glow = ramp("1f7a5c", "3cb588", "7ce8b0", "d6ffdf")
    for x, y, foot in ((3, 9, 5), (8, 6, 8), (12, 10, 10), (6, 12, 7)):
        c.line([(x, y), (foot, 15)], [glow[0], glow[1]])
        c.stamp(".333./32223/.111.", x - 2, y - 2, glow)
    c.dot(1, 4, glow[1])
    c.dot(13, 5, glow[2])
    c.dot(5, 2, glow[1])


@block()
def sea_lettuce(c):
    tones = ramp("2f7d2c", "46a336", "6fc748", "a6e673")
    for base, lean in ((4, -2), (8, 0), (11, 2)):
        height = 11 if lean == 0 else 8
        for i in range(height):
            y = 15 - i
            half = 1 + min(2, i // 2) if i < height - 2 else 1
            mid = base + round(lean * i / height)
            for k in range(-half, half + 1):
                ruffle = (y + k) % 3 == 0
                tone = tones[0] if k == 0 else tones[3] if k == half and not ruffle else tones[2 if (y + k) % 2 else 1]
                if not (abs(k) == half and ruffle):
                    c.dot(mid + k, y, tone)


@block()
def pondweed(c):
    tones = ramp("3d5a24", "557a2c", "74963a", "9bb552")
    for x, top, sway in ((4, 3, 1), (8, 0, -1), (12, 5, 1)):
        for y in range(top, 16):
            bend = sway if (y // 4) % 2 else 0
            c.dot(x + bend, y, tones[0])
            if y % 3 == top % 3:
                c.dot(x + bend - 1, y, tones[2])
                c.dot(x + bend - 2, y - 1, tones[3])
            if y % 3 == (top + 1) % 3:
                c.dot(x + bend + 1, y, tones[1])
                c.dot(x + bend + 2, y - 1, tones[2])


@block()
def lotus(c):
    disc(c, 7.5, 7.5, 7.4, DEEP, veins=True)


@block()
def lotus_bloom(c):
    c.line([(7, 15), (7, 12)], GREEN)
    c.line([(8, 15), (8, 12)], GREEN)
    c.stamp("......33....../..3..33..3.../..33.33.33.../3.232222323.3/3323222232332/.33232232333./..222000222../...1222211...", 1, 5, [YELLOW[2]] + PINK[1:])


def disc(c, cx, cy, r, tones, veins=False):
    """A round leaf seen from above, notched like a lily's and lit from the top left."""
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = (dx * dx + dy * dy) ** 0.5
            if d > r:
                continue
            tone = 2 if dx + dy < 1 else 1
            if veins and (abs(dx) < 0.6 or abs(dy) < 0.6 or abs(abs(dx) - abs(dy)) < 0.6):
                tone = 3 if d > 1.5 else 0
            if d > r - 1.1:
                tone = 3 if dx + dy < 0 else 0
            c.dot(x, y, tones[tone])


@block()
def water_lettuce(c):
    tones = ramp("4b7f45", "6aa35c", "93c67d", "c4e6a8")
    for cx, cy, r in ((5, 5, 4.7), (11.5, 10.5, 4)):
        for y in range(16):
            for x in range(16):
                dx, dy = x - cx, y - cy
                d = (dx * dx + dy * dy) ** 0.5
                petal = (abs(dx) < 0.8 or abs(dy) < 0.8 or abs(abs(dx) - abs(dy)) < 1)
                if d <= r and (petal or d < r - 1):
                    c.dot(x, y, tones[(3 if d > r - 1.6 else 2) if petal else (1 if d > 1.5 else 0)])


@block()
def duckweed(c):
    tones = ramp("4d8a2b", "68ab35", "8ccb47", "b7e572")
    for _ in range(46):
        x, y = c.rnd.randrange(16), c.rnd.randrange(16)
        if (x - 7.5) ** 2 + (y - 7.5) ** 2 < 68:
            c.stamp(c.rnd.choice(("32/21", "32", "3/1", ".3/21")), x, y, tones)


@block()
def sargassum(c):
    tones = ramp("6b4a14", "8f671c", "b88a2c", "ddb552")
    for path in (((0, 3), (6, 6), (15, 4)), ((2, 13), (8, 9), (14, 13)), ((3, 0), (6, 6), (8, 9), (7, 15)), ((12, 1), (11, 7), (15, 10)), ((0, 8), (5, 10))):
        for i, (x, y) in enumerate(c.line(list(path), tones)):
            c.dot(x + (1 if i % 2 else 0), y + (0 if i % 2 else 1), tones[1 + i % 2])
            if i % 3 == 0:
                c.dot(x + 1, y - 1, tones[3])
                c.dot(x, y - 1, tones[2])


CACTUS = ramp("2f6a35", "438545", "5aa356", "7fc070")


@block()
def prickly_pear(c):
    """Skin for the pads of the block model."""
    for y in range(16):
        for x in range(16):
            c.dot(x, y, CACTUS[1 if c.rnd.random() < 0.25 else 2])
    for i in range(16):
        c.dot(i, 0, CACTUS[3])
        c.dot(0, i, CACTUS[1])
    for y in range(2, 16, 4):
        for x in range((y // 4) % 2 * 2 + 1, 16, 4):
            c.dot(x, y, WHITE[2])
            c.dot(x, y + 1, CACTUS[0])


@block()
def prickly_pear_crown(c):
    """Fruit skin, for the small boxes on top of ripe pads."""
    for y in range(16):
        for x in range(16):
            c.dot(x, y, MAGENTA[2 if (x + y) % 3 == 0 else 1])
    for y in range(1, 16, 3):
        for x in range(y % 2, 16, 3):
            c.dot(x, y, YELLOW[3])


@block()
def tumbleweed(c):
    twigs = ramp("6e5334", "8f6f45", "b08f5d", "d3b581")
    for a, b in ((1, 11), (6, 14), (12, 3), (14, 8), (3, 5)):
        for points in ([(a, 0), ((a + b) // 2 + 1, 8), (b, 15)], [(0, b), (8, (a + b) // 2 - 1), (15, a)]):
            tone = c.rnd.randrange(3)
            c.line(points, twigs[tone:])


def climber_leaves(c, tones, leaf, spots, stems):
    for stem in stems:
        c.line(stem, BROWN)
    for x, y in spots:
        c.stamp(leaf, x, y, tones, flip=bool((x + y) % 2))


@block()
def ivy(c):
    spots = ((0, 0), (5, 1), (11, 0), (2, 4), (8, 5), (12, 4), (0, 8), (5, 9), (10, 9), (2, 12), (8, 12), (12, 12))
    climber_leaves(c, DEEP, "2.3.2/23332/.232./..1..", spots, ([(3, 0), (4, 8), (3, 15)], [(10, 0), (9, 8), (11, 15)]))


@block()
def honeysuckle(c):
    spots = ((0, 1), (6, 0), (11, 3), (2, 6), (8, 7), (12, 10), (1, 11), (6, 12))
    climber_leaves(c, GREEN, ".33/232/12.", spots, ([(2, 0), (4, 7), (2, 15)], [(9, 0), (11, 8), (8, 15)]))
    trumpet = "3..3/.32./.2../1..."
    for x, y in ((3, 2), (10, 0), (5, 8), (12, 6), (10, 12), (0, 8)):
        c.stamp(trumpet, x, y, [ORANGE[1], YELLOW[1], YELLOW[3], WHITE[3]], flip=bool(x % 2))


@block(32)
def foxglove(c):
    c.line([(8, 31), (8, 2)], GREEN)
    c.dot(8, 1, GREEN[3])
    bell = "22./232/303"
    y, width = 3, 0
    while y < 19:
        c.stamp(bell, 8 - 4 + (1 if y < 6 else 0), y + 1, [PURPLE[0]] + MAGENTA[1:], flip=True)
        c.stamp(bell, 9 if y > 6 else 8, y, [PURPLE[0]] + MAGENTA[1:])
        y += 3
    for base, tip in (((7, 31), (1, 25)), ((9, 31), (15, 26)), ((8, 28), (3, 21)), ((8, 27), (13, 21))):
        c.blade(base, tip, 4, GREEN)


@block(32)
def fireweed(c):
    for x, top, foot in ((8, 0, 8), (3, 7, 6), (12, 5, 10)):
        cells = c.line([(foot, 31), (x, 20), (x, top)], [BROWN[1], MAGENTA[0]])
        for i, (px, y) in enumerate(cells):
            if y < top + 3:
                c.dot(px, y, PINK[1])
            elif y < top + 10:
                c.dot(px - 1 - (y > top + 5 and i % 2), y, PINK[2 + i % 2])
                c.dot(px + 1 + (y > top + 5 and i % 2 == 0), y, PINK[1 + i % 2])
            elif i % 3 == 0:
                c.line([(px - 1, y), (px - 3, y - 2)], GREEN[1:])
                c.line([(px + 1, y), (px + 3, y - 1)], GREEN)


@block(32)
def red_hot_poker(c):
    for x, top, foot in ((5, 3, 7), (11, 8, 9)):
        c.line([(foot, 31), (x, 22), (x, top)], GREEN)
        for i in range(10):
            tones = RED if i < 4 else ORANGE if i < 7 else YELLOW
            half = 1 if i in (0, 9) else 2
            for k in range(-half, half + 1):
                if i % 2 == 0 or abs(k) < 2 or k == half:
                    c.dot(x + k, top + i, tones[(3, 1, 2, 2, 1)[k + 2] if i % 2 else (2, 3, 1, 2, 0)[k + 2]])
    for base, tip in (((6, 31), (0, 21)), ((7, 31), (3, 19)), ((9, 31), (13, 20)), ((10, 31), (15, 23)), ((8, 31), (8, 23))):
        c.blade(base, tip, 2, GREEN)


@block(32)
def bird_of_paradise(c):
    for base, tip in (((6, 31), (1, 17)), ((10, 31), (14, 15)), ((8, 31), (5, 14))):
        c.line([base, tip], GREEN)
        c.stamp("..3../.232./12321/12321/12321/12321/.121./..1..", tip[0] - 2, tip[1] - 2, GREEN)
    c.line([(8, 31), (9, 9)], OLIVE)
    c.stamp("0000....../.233220.../...2333322", 5, 7, [RED[1], OLIVE[1], OLIVE[2], RED[3]], flip=True)
    c.stamp("..3...3.../..32.32..3/...3232.32/...233232./....2332../.....22...", 5, 1, ORANGE)
    c.stamp("3../23./.23/..2", 9, 4, BLUE)


@block(32)
def cattail(c):
    for base, tip in (((5, 31), (1, 9)), ((6, 31), (4, 6)), ((9, 31), (12, 5)), ((10, 31), (15, 12)), ((8, 31), (8, 14))):
        c.blade(base, tip, 2, OLIVE)
    head = ".1./132/132/132/132/132/132/031"
    for x, top in ((6, 3), (11, 7)):
        c.line([(x + (1 if x < 8 else -1), 31), (x, top)], GREEN)
        c.dot(x, top - 1, BROWN[3])
        c.stamp(head, x - 1, top + 1, BROWN)


RUST = ramp("6e2f16", "974419", "c0641f", "dd8d3a")
STRAW = ramp("6b4c22", "8f6a2e", "b58e42", "d6b566")


@block()
def autumn_fern(c):
    """A fern gone over: rust with straw tips, a green heart left at the foot."""
    fronds = (((7, 15), (4, 9), (1, 7)), ((8, 15), (11, 9), (14, 7)), ((7, 15), (6, 7), (4, 2)), ((8, 15), (9, 6), (11, 1)), ((8, 15), (13, 13), (15, 12)), ((7, 15), (2, 13), (0, 12)))
    for n, frond in enumerate(fronds):
        cells = []
        for (x0, y0), (x1, y1) in zip(frond, frond[1:]):
            k = max(abs(x1 - x0), abs(y1 - y0))
            cells += [(round(x0 + (x1 - x0) * i / k), round(y0 + (y1 - y0) * i / k)) for i in range(k + 1)]
        for i, (x, y) in enumerate(cells):
            if i > 2 and i % 2 == 0:
                c.dot(x - 1, y, RUST[2] if i < len(cells) - 4 else STRAW[2])
                c.dot(x + 1, y, RUST[1] if i < len(cells) - 4 else STRAW[2])
                c.dot(x, y - 1, RUST[3])
            c.dot(x, y, OLIVE[1] if i < 3 else RUST[0] if i < len(cells) - 2 else STRAW[3])


@block(32)
def autumn_cattail(c):
    for base, tip in (((5, 31), (1, 11)), ((6, 31), (4, 8)), ((9, 31), (12, 7)), ((10, 31), (15, 14)), ((8, 31), (8, 16))):
        c.blade(base, tip, 2, STRAW)
    for x, top in ((6, 3), (11, 7)):
        c.line([(x + (1 if x < 8 else -1), 31), (x, top)], STRAW)
        c.dot(x, top - 1, STRAW[3])
        c.stamp(".1./132/132/132/132/132/132/031", x - 1, top + 1, BROWN)
    # One head has burst into down.
    c.stamp("33/32", 11, 8, WHITE)
    c.stamp("3", 13, 10, WHITE)


def cranberries_on(c, ripe):
    leaf = (ramp("43181c", "612023", "7f2d2a", "9c4433"), GREEN)
    c.line([(8, 15), (7, 11)], BROWN)
    for x, y in ((1, 12), (3, 10), (6, 9), (9, 10), (12, 9), (13, 12), (4, 13), (7, 12), (10, 13), (2, 14), (12, 14), (8, 8), (5, 7), (11, 7)):
        c.stamp("32/21", x, y, leaf[1 if (x + y) % 5 == 0 else 0])
    if ripe:
        for x, y in ((2, 11), (5, 11), (8, 11), (11, 11), (13, 13), (6, 14), (10, 9), (3, 13)):
            c.stamp("22/21", x, y, RED)
            c.dot(x, y, PINK[3])


@block()
def cranberry(c):
    cranberries_on(c, False)


@block()
def cranberry_ripe(c):
    cranberries_on(c, True)


@item
def cranberries(c):
    for x, y in ((2, 6), (8, 4), (5, 9), (10, 9)):
        c.stamp(".122./12332/12332/11222/.011.", x, y, [RED[0], RED[0], RED[1], RED[3]])
        c.dot(x + 3, y + 1, WHITE[3])
    c.stamp("..11/.132/132./22..", 5, 1, GREEN)


def drifting(c, tones):
    """Leaves lying flat on the water, a few alone and a few together."""
    shapes = (".3./332/221/.1.", ".33/332/22.", "33./233/.21", "32/21")
    for x, y in ((1, 1), (6, 3), (11, 1), (3, 7), (9, 7), (13, 6), (1, 12), (6, 11), (11, 12)):
        c.stamp(shapes[c.rnd.randrange(4)], x, y, tones)


@block()
def red_drifting_leaves(c):
    drifting(c, ramp("7a1f1a", "a32f22", "c8462c", "e06a3e"))


@block()
def orange_drifting_leaves(c):
    drifting(c, ramp("94441a", "bd611d", "de8429", "f2a548"))


@block()
def yellow_drifting_leaves(c):
    drifting(c, ramp("94701c", "be9424", "dfb835", "f2d566"))


@item
def aloe_leaf(c):
    for i in range(12):
        x, y = 2 + i, 13 - i
        w = 5 if i < 5 else 4 if i < 8 else 3 if i < 10 else 2
        for k in range(w):
            c.dot(x + k, y, AGAVE[3 if k == 0 else 1 if k == w - 1 else 2])
    c.stamp("333/232/.2.", 1, 13, ramp("8fae6a", "b9d68c", "d8efb0", "f2ffd6"))
    for x, y in ((6, 12), (9, 9), (12, 6)):
        c.dot(x, y, WHITE[2])


@item
def prickly_pear_fruit(c):
    c.stamp("..0110../.233221./23333221/23332221/23322211/23322211/12222211/12222110/.112210./..1110..", 4, 4, MAGENTA)
    c.stamp("1.33.1/.2222.", 5, 3, CACTUS)
    for x, y in ((6, 7), (9, 8), (7, 10), (10, 11), (5, 10)):
        c.dot(x, y, YELLOW[3])


@item
def four_leaf_clover(c):
    leaf = ".33.33/333333/332233/.3223./..22.."
    quarter = Canvas("quarter")
    quarter.stamp(leaf, 5, 1, GREEN)
    for turn in range(4):
        c.img.alpha_composite(quarter.img.rotate(90 * turn, center=(8, 7.5)))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        c.dot(x, y, GREEN[0])
    c.line([(9, 9), (11, 13), (14, 15)], GREEN)


tree_textures.register(TEXTURES)


def save():
    """Tall plants are drawn whole, then cut into the two halves the game wants."""
    images = {}
    for (kind, name), (make, height) in TEXTURES.items():
        img = make()
        parts = {name: img} if (img.width, height) != (16, 32) else {
            name + "_top": img.crop((0, 0, 16, 16)), name + "_bottom": img.crop((0, 16, 16, 32))}
        for part, cut in parts.items():
            path = OUT / kind / f"{part}.png"
            path.parent.mkdir(parents=True, exist_ok=True)
            cut.save(path)
        label = {"block": name, "item": name + " (item)"}.get(kind, f"{kind.split('/')[-1]}/{name}")
        images[label] = img
    return images


def contact_sheet(images):
    """Every texture at 6x on grass green, with a true-size copy beside it."""
    scale, columns, cell_w, cell_h = 6, 9, 126, 124
    # Skins that wrap a model are shown at true size underneath: only their colours can be judged flat.
    skins = {n: i for n, i in images.items() if i.width > 16}
    images = {n: i for n, i in images.items() if i.width == 16}
    tall = [n for n, i in images.items() if i.height == 32]
    flat = [n for n in images if n not in tall]
    rows = -(-len(flat) // columns)
    tall_columns = columns
    tall_rows = -(-len(tall) // tall_columns)
    sheet = Image.new("RGB", (columns * cell_w, rows * cell_h + tall_rows * (cell_h + 96) + 420), (116, 150, 84))
    draw = ImageDraw.Draw(sheet)
    for i, name in enumerate(flat + tall):
        img = images[name]
        if name in tall:
            k = i - len(flat)
            x, y = k % tall_columns * cell_w, rows * cell_h + k // tall_columns * (cell_h + 96)
        else:
            x, y = i % columns * cell_w, i // columns * cell_h
        big = img.resize((16 * scale, img.height * scale), Image.NEAREST)
        sheet.paste(big, (x + 4, y + 4), big)
        sheet.paste(img, (x + 106, y + 8), img)
        draw.text((x + 4, y + img.height * scale + 8), name, fill=(255, 255, 255))
    x, y, line = 4, rows * cell_h + tall_rows * (cell_h + 96) + 4, 0
    for name, img in sorted(skins.items(), key=lambda s: s[1].height):
        scale = 3 if img.width == 32 else 1
        if x + img.width * scale + 10 > sheet.width:
            x, y, line = 4, y + line, 0
        big = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
        sheet.paste(big, (x, y), big)
        draw.text((x, y + big.height + 2), name, fill=(255, 255, 255))
        x, line = x + max(big.width, 110) + 14, max(line, big.height + 18)
    sheet.save(HERE / "plants_contact_sheet.png")


if __name__ == "__main__":
    contact_sheet(save())

"""Draws every texture of Metallurgy Expanded. The colors of the metals come from resources/metallurgy.

Run from anywhere: python make_metal_textures.py. Sprites are letters: 0 to A are the shades of the metal from dark to
light in half steps, a, g, b and c are those of a stick, d to f those of leather.
"""
import colorsys
import csv
import json
import math
import random
from pathlib import Path

from PIL import Image

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
OUT = RES / "assets/vailor_machina/textures"
STICK = {"a": (0x2A, 0x1F, 0x0C), "b": (0x66, 0x4D, 0x1E), "c": (0x89, 0x69, 0x2D), "g": (0x4A, 0x37, 0x16),
         # The wrapping at the end of a spear.
         "d": (0x4A, 0x24, 0x12), "e": (0x86, 0x43, 0x22), "f": (0xA8, 0x5C, 0x33)}


# Gear with netherite in it is dark down to the handle, as the game's own is.
DARK_STICK = {"a": (0x1B, 0x10, 0x12), "b": (0x43, 0x2B, 0x2D), "c": (0x5B, 0x3D, 0x3E), "g": (0x2E, 0x1D, 0x20),
              "d": (0x2B, 0x15, 0x18), "e": (0x4E, 0x2A, 0x2B), "f": (0x6B, 0x3F, 0x3B)}


def table(name):
    with open(RES / f"metallurgy/{name}.tsv", encoding="utf-8") as f:
        return list(csv.DictReader(f, delimiter="\t"))


def ramp(text):
    return [tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) for s in text.split()]


def shades():
    """The six colors of every metal and alloy."""
    return {row["id"]: ramp(row["shades"]) for row in table("substances") + table("alloys")}


def plated():
    """Every metal with plates, as Metallurgy.PLATED."""
    return list(dict.fromkeys([r["id"] for r in table("substances") if r["plate"] == "yes"] + [r["id"] for r in table("gear")]))


def bath():
    """The tub of the plating bath: dark riveted sheet with a copper band around it, and a lip of brass."""
    steel = ramp("23262b 2f3339 3c4148 4a5058 5a616a 6e767f")
    copper = ramp("5e2a1c 8a4129 b5583a d4704e ec8f6b f9b99c")
    brass = ramp("6e4a1c 8f6425 b07f33 cc9c48 e2ba68 f3d794")
    side = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            seam = x in (0, 5, 10, 15)
            tone = 3 - (y > 11) - (y > 13) + (1 if x in (1, 6, 11) else 0) - (2 if seam else 0) - (1 if (x * 7 + y * 5) % 11 == 0 else 0)
            shade = steel[max(0, min(5, tone))]
            if y in (9, 10, 11):
                shade = copper[{9: 4, 10: 3, 11: 1}[y] - (1 if (x * 3 + y) % 7 == 0 else 0)]
                if y == 10 and x in (3, 8, 13):
                    shade = copper[5]
            elif y in (8, 13) and x in (2, 8, 13):
                shade = steel[5]
            side.putpixel((x, y), (*shade[:3], 255))
    save(side, "block/bath_side")
    lip, top = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            spot = (x * 5 + y * 3) % 9 == 0
            lip.putpixel((x, y), (*brass[(4 if y % 2 == 1 else 2) - spot][:3], 255))
            corner = x in (0, 15) and y in (0, 15)
            top.putpixel((x, y), (*brass[5 if corner else 4 if x < 8 and not spot else 3][:3], 255))
    save(lip, "block/bath_lip")
    save(top, "block/bath_top")


def save(image, name, animation=None):
    path = OUT / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    if animation:
        (OUT / (name + ".png.mcmeta")).write_text(json.dumps({"animation": animation}, indent="\t") + "\n", encoding="utf-8")


SPRITES = {
    # Edges that face the light are shade 2, those away from it shade 0, as on the game's own items.
    "ingot": """
................
................
..........22....
.......222872...
....2228888872..
.22288899888882.
2AA88998888889A2
289AA8888889AA40
277889AAAA966540
27777A6665554440
267779655554430.
.266785554000...
..26765000......
...2200.........""",
    "nugget": """
................
................
................
................
................
......222.......
.....29A822.....
....2AA98760....
....28976540....
.....065400.....
......000.......""",
    "lump": """
................
...22222........
..2A98822222....
..2989A89A9822..
.29887679888762.
.28A87658876570.
.27876548765460.
.26765676654430.
.2564455422222..
.0443344329A9820
..00334429A88760
....000028876540
.......026765430
........0444330.
.........00000..""",
    "plate": """
................
................
................
................
......2222222220
.....298889A8870
....29889A888760
...29889A888760.
..298889888760..
.298888888760...
2AAA999888770...
0555544444330...
.00000000000....""",
    "slag": """
................
................
................
.......222......
.....22A9822....
....29A878640...
...2A98656540...
..29876542222...
..0876542A9862..
.224654298786520
2A92443287655440
0875402765544300
.04440.04544300.
..000...000000..""",
    "chips": """
................
................
................
................
......222.......
.....2A9822.....
....2A986540....
...22876529A2...
..2A8424A98640..
.2A8764298652A20
.287564065429860
.056440044307650
..00000000.0000.""",
}


# Gear in few, clear tones, as the game draws it: 1 is the edge that faces the light, 0 the one away from it, 2 to 6 the metal from dark to light.
GEAR = {
    "sword": """
.............111
............1660
...........15460
..........16450.
.........15450..
........16450...
..11...15450....
..121.15450.....
...1234540......
...1322450......
....13230.......
...gc01210......
..gba.0010......
11ba....00......
120.............
000.............""",
    "pickaxe": """
................
................
......11111.....
.....15444431b..
......100043ca..
..........g340..
.........gca430.
........gca.040.
.......gba..040.
......gca...040.
.....gba....050.
....gca......0..
...gba..........
..gca...........
..aa............
................""",
    "axe": """
................
.........11.....
........1541....
.......15441....
......154432gb..
......054433ca..
.......0034430..
........gca440..
.......gba.00...
......gca.......
.....gba........
....gca.........
...gba..........
..gca...........
..aa............
................""",
    "shovel": """
................
................
...........110..
..........15540.
.........154340.
........1543450.
.........34450..
........gc540...
.......gba.0....
......gca.......
.....gba........
....gca.........
..ggba..........
..gca...........
...aa...........
................""",
    "hoe": """
................
.......111......
......15441.....
.......00441gb..
.........044ca..
..........g340..
.........gba00..
........gca.....
.......gba......
......gca.......
.....gba........
....gca.........
...gba..........
..gca...........
..aa............
................""",
    "spear": """
.............111
...........11560
.........1145650
.......11446540.
.......14564430.
........165320..
........g53220..
.......gca020...
......gba..00...
.....gca........
....gba.........
...gca..........
..gba...........
.dea............
dfe.............
dd..............""",
    "helmet": """
................
................
................
.....111111.....
....15444440....
...1456444330...
...1455444330...
...1443333320...
...1410000120...
...1400000030...
...1300000020...
....00....00....""",
    "chestplate": """
................
................
.11111....11111.
.16541....15440.
.154431..135440.
.14435411444430.
.02346544444320.
.00055444443000.
...1544444430...
...1444444430...
...1444444330...
...1344443320...
...0233333320...
....02333320....
.....000000.....""",
    "leggings": """
................
................
...1111111110...
...1565544430...
...1554444330...
...1544333430...
...1541001430...
...1440..1430...
...1430..1430...
...1430..1330...
...1430..1330...
...1330..1320...
...0230..0220...
...0000..0000...""",
    "boots": """
................
................
................
....111..111....
...1650..1650...
...1540..1540...
...1440..1440...
...1440..1440...
...1430..1430...
..14430..13440..
.144330..034430.
.133220..023330.
.00000....00000.""",
}


def richer(c, by=1.18):
    """Middle tones are full of color in the game, never chalky. Gray stays gray."""
    h, l, sat = colorsys.rgb_to_hls(*(v / 255 for v in c))
    return tuple(round(v * 255) for v in colorsys.hls_to_rgb(h, l, min(1, sat * by)))


def shine(c, part):
    """Between the two lightest shades. Gold on black has nothing in between: that would be mud."""
    return c[5] if c[5][0] - c[5][2] > 130 and max(c[4]) < 110 else mix(c[4], c[5], part)


def metal(c):
    """The seven tones of GEAR."""
    return [c[0], c[1], richer(mix(c[2], c[3], 0.3)), richer(mix(c[3], c[4], 0.25)), richer(mix(c[3], c[4], 0.85)), shine(c, 0.55), mix(c[5], (255, 255, 255), 0.4)]


def gear(kind, c, stick):
    im = Image.new("RGBA", (16, 16))
    tones = metal(c)
    for y, row in enumerate(GEAR[kind].strip("\n").split("\n")):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x, y), (stick[letter] if letter in stick else tones[int(letter)]) + (255,))
    return im


def tone(colors, half):
    """A shade counted in half steps, 0 to 10."""
    return mix(colors[half // 2], colors[min(5, half // 2 + 1)], half % 2 / 2)


def sprite(rows, colors, stick=STICK):
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows.strip("\n").split("\n")):
        assert len(row) == 16, row
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x, y), (stick[letter] if letter in stick else tone(colors, int(letter, 11))) + (255,))
    return im


def spear_in_hand(colors, stick):
    """Held, the game shows the long picture: the tip in the upper left corner."""
    im = Image.new("RGBA", (32, 32))

    def put(x, y, color):
        if 0 <= x < 32 and 0 <= y < 32:
            im.putpixel((x, y), color + (255,))
    for i in range(6, 32):
        dark, middle, light = "abc" if i < 26 else "def"
        put(i, i, stick[middle])
        put(i + 1, i, stick[light])
        put(i, i + 1, stick[dark])
    head = ["111", "15610", "1564410", "14654431", ".1445443.0".replace(".0", "0"), ".04435432", "..0443220", "...032200", "....0000"]
    tones = metal(colors)
    for y, row in enumerate(head):
        for x, letter in enumerate(row):
            if letter != ".":
                put(x, y, tones[int(letter)])
    return im


def mix(a, b, part):
    return tuple(round(p + (q - p) * part) for p, q in zip(a, b))


def noise(base, seed, spread, size=16):
    rng = random.Random(seed)
    im = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            by = rng.choice((-spread, 0, 0, 0, spread))
            im.putpixel((x, y), tuple(max(0, min(255, c + by)) for c in base) + (255,))
    return im


def shaded(c, half):
    """As tone, but for any point between the shades."""
    half = max(0, min(10, half))
    low = min(4, int(half / 2))
    return mix(c[low], c[low + 1], half / 2 - low) + (255,)


def barred(c):
    """The grey metals: four flat bars, hardly any contrast, as on a block of iron."""
    im = Image.new("RGBA", (16, 16))
    fades = ((6, 10), (7, 11), (5, 10), (4, 9))
    for y in range(16):
        for x in range(16):
            bright, middle = fades[(y // 4) % 4]
            part = y % 4
            if y in (0, 15) or x in (0, 15):
                half = 6.4 if y == 0 or x == 0 and part != 3 else 5.8
            elif part == 1:
                half = 8.9 if x <= bright else 8.4 if x <= middle else 7.8
            elif part == 2:
                half = 7.7
            elif part == 3:
                half = 6.9 if x <= bright else 7.2
            else:
                half = 7.8
            im.putpixel((x, y), shaded(c, half))
    return im


POLISH = (9.4, 9.2, 8.6, 8.1, 7.4, 7.2, 6.8, 6.6, 6.5, 6.9, 7.6, 8.1, 8.3, 7.9, 7.3, 7.0, 7.5, 7.9, 7.3, 6.8, 6.4, 6.5, 7.2, 7.6, 7.0, 6.5, 6.2, 6.0, 6.0)


def polished(c, seed):
    """The bright ones: a mirror finish that runs down across the block in steps, as on gold."""
    rng = random.Random(seed)
    steps = [rng.choice((-1, 0, 1)) for _ in range(40)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y == 15 or x == 15:
                half = 4.2 if (x + y) % 5 else 4.7
            elif y == 0 or x == 0:
                half = 6.4 if (x + y) % 6 else 5.9
            else:
                half = POLISH[max(0, min(28, x + y - 2 + steps[x // 2 * 3 + y // 2 * 5 & 31]))]
                if y == 1 or x == 1:
                    half = max(half, 8.2)
            im.putpixel((x, y), shaded(c, half))
    return im


def forged(c, seed, edge=None):
    """Netherite and what is made with it: dark, brushed, with a worn light line inside its frame."""
    rng = random.Random(seed)
    steps = [rng.choice((-1, 0, 0, 1)) for _ in range(40)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y == 15 or x == 15:
                half = 1.6
            elif y == 0 or x == 0:
                half = 3.2
            elif y == 1 or x == 1:
                half = 8.4 if (x + y) % 7 else 7.4
            elif y == 14 or x == 14:
                half = 3 if (x * 3 + y) % 9 else 7
            else:
                half = (6.6, 6.6, 6.0, 5.4, 5.8, 6.4, 7.0, 6.2, 5.4, 5.0)[(x + y + steps[x // 3 * 3 + y // 2 * 5 & 31]) % 10]
            color = shaded(c, min(half, 7.9) if edge else half)
            if edge and (y == 1 and x in (*range(1, 10), 12, 13) or x == 1 and y in (*range(1, 8), 10, 11) or (x, y) in ((14, 12), (14, 13), (14, 14), (13, 14), (12, 14))):
                color = mix(edge, c[2], 0.15 if x + y < 9 else 0.4) + (255,)
            im.putpixel((x, y), color)
    return im


def metal_block(id, c):
    seed = sum(map(ord, id))
    if "netherite" in id:
        return forged(c, seed, c[5] if id == "gilded_netherite" else None)
    return polished(c, seed) if id in ("bronze", "red_copper", "rose_gold", "blue_gold", "emerald_silver", "diamond_steel") else barred(c)


CHUNKS = [["..133..", ".25543.", "1455432", "2443321", ".12210."], [".1332..", "245543.", "3554321", "1332210", "..110.."], ["..2432.", ".355431", "2454321", "1322110", ".011..."],
          [".243.", "25542", "14431", ".1210"], ["1343.", "35542", "24321", ".110."]]


def raw_block(c, seed):
    """Small chunks pressed together every which way, bright on top and dark in the gaps. Goes on at the edges."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16), c[1] + (255,))
    for i in range(16 * 16):
        im.putpixel((i % 16, i // 16), shaded(c, rng.choice((2, 2, 3, 4))))
    places = [(x * 5.33 + (2.6 if y % 2 else 0) + rng.randint(-1, 1), y * 4 + rng.randint(-1, 1)) for y in range(4) for x in range(3)]
    places = [(round(x), y) for x, y in places]
    rng.shuffle(places)
    for px, py in places:
        for y, row in enumerate(rng.choice(CHUNKS)):
            for x, letter in enumerate(row):
                if letter != ".":
                    half = int(letter) * 1.8 + rng.choice((0, 0, 0, -1))
                    im.putpixel(((px + x) % 16, (py + y) % 16), shaded(c, half + 0.4))
    return im


# r and s are the rim, where the metal goes over into the stone.
STAMPS = [[".r34r", "r3553", ".s443", "...s."], ["r35", "4553", "s34r", ".s."], ["34r", "s543", ".s3r"], ["r454", ".s33"], ["r3", "45r", "s4"], ["35r", "s3"], ["r43r", "3554", "s33."]]


def ore(c, seed):
    """Only the grains of metal: the stone under them is vanilla's own, whatever the resource pack makes of it."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    rims = {"r": mix(c[2], (0x74, 0x74, 0x74), 0.45) + (255,), "s": mix(c[1], (0x60, 0x60, 0x62), 0.5) + (255,)}
    order = STAMPS[:]
    rng.shuffle(order)
    for (px, py), stamp in zip([(1, 1), (9, 0), (5, 5), (11, 6), (1, 9), (7, 11), (12, 12)], order):
        px, py = px + rng.randint(0, 1), py + rng.randint(0, 1)
        for y, row in enumerate(stamp):
            for x, letter in enumerate(row):
                if letter != "." and px + x < 16 and py + y < 16:
                    im.putpixel((px + x, py + y), rims.get(letter) or c[int(letter)] + (255,))
    return im


CONE = ((7, 8), (6, 9), (5, 10), (4, 11), (3, 12), (3, 13), (2, 13), (2, 13), (2, 12), (3, 12), (5, 10))


def dust(c, seed, glints=(), top=3):
    """A soft speckled heap, bright on its left shoulder. Glints are the shades of a few single grains."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    inside = []
    for i, (left, right) in enumerate(CONE):
        y = top + i
        for x in range(left, right + 1):
            above = CONE[i - 1] if i else (99, -1)
            below = CONE[i + 1] if i + 1 < len(CONE) else (99, -1)
            if x in (left, right) or not above[0] <= x <= above[1] or not below[0] <= x <= below[1]:
                half = 2 if x < 8 and i < 8 else 0
            else:
                light = 8.2 - 0.42 * (x - left) - 0.36 * max(0, i - 3)
                half = max(3, min(9, round(light + rng.choice((-2, -1, -1, 0, 0, 1, 1, 2)))))
                inside.append((x, y))
            im.putpixel((x, y), tone(c, half) + (255,))
    for color, at in zip(glints, rng.sample(inside, len(glints))):
        im.putpixel(at, color + (255,))
    return im


SLAG = ramp("15131b 26242f 393643 514d5c 787389 aaa6ba")
CLAY = ramp("2b2321 463a35 5d4e47 74635a 8d7a6e a59284")
SOOT = ramp("0f0c0c 1a1615 26201e 332b28 40362f 4d4238")
FIRE = ramp("5a1a08 9c2f0c d4560f f58a1c ffc23f fff2a0")


def bricks(c, mortar, seed, long=8, high=4, edge=True):
    """Rows of bricks, every other one shifted by half, each with a light upper edge."""
    rng = random.Random(seed)
    tones = {}
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = y // high
        for x in range(16):
            along = (x + (long // 2 if row % 2 else 0)) % 16
            brick = tones.setdefault((row, along // long), rng.choice((2, 3, 3)))
            if y % high == high - 1 or along % long == long - 1:
                color = mortar
            else:
                level = brick + (1 if edge and y % high == 0 else 0) + rng.choice((0, 0, 0, 0, -1))
                if along % long == long - 2 and y % high:
                    level = brick - 1
                color = c[level]
            im.putpixel((x, y), color + (255,))
    return im


KILN = ramp("5b2d23 7a3d30 914c3b a45a46 b96b55 ca7d66")
JOINT = (0x9B, 0x89, 0x80)
STONE = ramp("2a2a2b 444445 5f5f60 7a7a7b 979798 b9b9ba")


def kiln_bricks(seed, dark=0.0):
    """Bricks laid as in the game's own wall, so that they run on into it: lit above, shaded below, pale joints."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    shade = {}
    for y in range(16):
        for x in range(16):
            row, along = y // 4, (x + (4 if y // 4 % 2 else 0)) % 16
            brick = shade.setdefault((row, along // 8), rng.choice((5, 6, 6, 7)))
            if y % 4 == 3 or along % 8 == 7:
                color = mix(JOINT, KILN[1], 0.25 if y % 4 == 3 else 0.1)
            else:
                color = tone(KILN, brick + (2 if y % 4 == 0 else 0 if y % 4 == 1 else -2) + rng.choice((-1, 0, 0, 0, 1)) - (along % 8 == 6))
            im.putpixel((x, y), mix(color, SOOT[0], dark) + (255,))
    return im


def stone(im, rows, seed, left=0, right=15):
    """Smooth stone in some rows: each is given its half shade, the ends are darker."""
    rng = random.Random(seed)
    for y, half in rows.items():
        for x in range(left, right + 1):
            im.putpixel((x, y), tone(STONE, half - (2 if x in (left, right) else 0) + rng.choice((0, 0, 0, -1, 0, 1 if half < 9 else 0))) + (255,))


def kiln_side():
    """The lower half: a framed wall of brick on a stone foot, built up like the game's furnace."""
    im = kiln_bricks(2)
    for i in range(10):
        for x, y in ((0, i), (15, i), (i, 0), (15 - i, 0)):
            im.putpixel((x, y), tone(STONE, 3 if x in (0, 15) and y == 0 else 5 if y == 0 else 4) + (255,))
    stone(im, {10: 9, 11: 8, 12: 7, 13: 7, 14: 6, 15: 3}, 5)
    return im


ARCH = ["....67888876....", "...6655555566...", "...74######47...", "..674######476..", "..75########57..", "..64########46..", "..75########57..",
        "..86########68..", "..75########57..", "..64########46..", "..75########57..", "..899999999998..", "..444444444444.."]


def hearth(state):
    """The front of the lower half: an arch of cut stones around the mouth, and a sill."""
    im = kiln_side()
    for y, row in enumerate(ARCH, 3):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x, y), (mix(SOOT[0], SOOT[2], (y - 5) / 9) if letter == "#" else tone(STONE, int(letter))) + (255,))
    fill = {"idle": [], "lit": ["...3....", ".3.42.3.", ".4344.42", "34454353", "45545554", "35555543"],
            "done": ["", "", "", "..2332..", ".243342.", "23455432"]}[state]
    for y, row in enumerate(fill, 8):
        for x, letter in enumerate(row, 4):
            if letter != ".":
                im.putpixel((x, y), FIRE[int(letter)] + (255,))
    return im


def band(im, rows, left=0, right=15, rivets=(3, 12)):
    """A flat iron band, plain and grey, with a rivet here and there."""
    for y, half in rows.items():
        for x in range(left, right + 1):
            im.putpixel((x, y), tone(IRON, half) + (255,))
    middle = sorted(rows)[len(rows) // 2]
    for x in rivets:
        im.putpixel((x, middle), tone(IRON, 9) + (255,))
        im.putpixel((x + 1, middle), tone(IRON, 2) + (255,))


def shaft_side():
    """The chimney, from the top: a stone lip, a narrow neck with an iron hoop, and a wider foot."""
    im = kiln_bricks(9)
    stone(im, {0: 9, 1: 7, 2: 5}, 6, 1, 14)
    for x in range(16):
        im.putpixel((x, 3), mix(im.getpixel((x, 3))[:3], SOOT[0], 0.5) + (255,))
    band(im, {6: 7, 7: 5, 8: 2}, rivets=(4, 11))
    stone(im, {10: 8}, 7, 1, 14)
    return im


def ring(c, inner, seed):
    """Seen from above: a rim with a lit outer edge and a dark one round the hole."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            out = min(x, y, 15 - x, 15 - y)
            half = 4 if out == 0 else 8 if out == 1 else 3 if out == inner - 1 else 6
            im.putpixel((x, y), tone(c, half + rng.choice((-1, 0, 0, 0, 1))) + (255,))
    return im


def collar():
    """The iron collar that stands out of the top of a tower: a lip over a riveted neck."""
    im = Image.new("RGBA", (16, 16), tone(IRON, 4) + (255,))
    rng = random.Random(12)
    for y, half in {10: 9, 11: 7, 12: 2, 13: 5, 14: 5, 15: 3}.items():
        for x in range(16):
            im.putpixel((x, y), tone(IRON, half + (rng.choice((-1, 0, 0, 1)) if y > 10 else 0) - (1 if x in (0, 15) else 0)) + (255,))
    for x in (3, 7, 11):
        im.putpixel((x, 13), tone(IRON, 9) + (255,))
        im.putpixel((x, 14), tone(IRON, 2) + (255,))
    return im


def coals(frame):
    """A bed of black coals with the glow between them, hottest in the middle."""
    rng = random.Random(3)
    lumps = [(x * 4 + rng.uniform(0.5, 3.5), y * 4 + rng.uniform(0.5, 3.5), rng.random()) for x in range(-1, 5) for y in range(-1, 5)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            near = sorted((((x + 0.5 - a) ** 2 + (y + 0.5 - b) ** 2) ** 0.5, warm) for a, b, warm in lumps)
            gap, warm = near[1][0] - near[0][0], near[0][1]
            heat = max(0, 1 - (((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5) / 11)
            if gap < 1.1:
                color = FIRE[min(5, max(1, int(1 + 3.4 * heat + (0.8 if gap < 0.5 else 0) + frame * (0.7 if warm > 0.5 else -0.4))))]
            else:
                color = mix(SOOT[4 if y + 0.5 < near[0][0] + y and gap > 2 else 2], FIRE[1], (0.25 + 0.35 * heat) * (warm > 0.55))
            im.putpixel((x, y), color + (255,))
    return im


TAP = ["...7888888887...", "..766666666663..", "..76########53..", "..76########53..", "..76########53..", "..76########53..", "..76########53..", "..76########53..",
       ".7888888888873..", ".4333#####3332..", "..2222###2222..."]


def tower_front(state):
    """The foot of a blast tower: a heavy iron frame round the fire, with a spout below it, under an iron band."""
    im = kiln_bricks(17)
    band(im, {0: 8, 1: 6, 2: 2}, rivets=(2, 7, 12))
    for y, row in enumerate(TAP, 4):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x, y), (mix(SOOT[0], SOOT[2], (y - 4) / 12) if letter == "#" else tone(IRON, int(letter))) + (255,))
    fill = {"idle": [], "lit": ["...2....", "..3432..", ".345443.", "34555443", "45555554", "35555553"], "done": ["", "", "", "..2332..", ".234432.", "23455432"]}[state]
    for y, row in enumerate(fill, 6):
        for x, letter in enumerate(row, 4):
            if letter != ".":
                im.putpixel((x, y), FIRE[int(letter)] + (255,))
    # Bars, which the fire shines between.
    for x in (6, 9):
        for y in range(6, 12):
            im.putpixel((x, y), tone(IRON, 3 if state == "idle" else 1) + (255,))
    if state == "done":
        for y, (left, right) in enumerate(((5, 9), (6, 8), (6, 8)), 12):
            for x in range(left, right + 1):
                im.putpixel((x, y), FIRE[4 if x == 7 else 3 if x in (6, 8) else 2] + (255,))
    return im


OVEN = ["...4444444444...", "...5999999994...", "...5777777773...", "...5744444473...", "...57######73...", "...5766666673...", "...57######73...", "...5766666673...",
        "...57######73...", "...5744444473...", "...5777777773...", "...3222222222...", "................", "................"]


def oven(lit):
    """A heavy iron door in the brick, with three slits to see the fire through."""
    im = kiln_side()
    for y, row in enumerate(OVEN, 1):
        for x, letter in enumerate(row):
            if letter == "#":
                heat = (3, 4, 5)[(y - 5) // 2] - (1 if x in (5, 10) else 0)
                im.putpixel((x, y), (FIRE[heat] if lit else SOOT[0]) + (255,))
            elif letter != ".":
                im.putpixel((x, y), tone(IRON, int(letter)) + (255,))
    # The latch, and two hinges.
    for (x, y), half in {(12, 6): 10, (13, 6): 9, (12, 7): 3, (2, 3): 8, (2, 4): 3, (2, 10): 8, (2, 11): 3}.items():
        im.putpixel((x, y), tone(IRON, half) + (255,))
    return im


def oven_top():
    """Stone with a round iron lid, where the coal goes in."""
    im = ring(STONE, 3, 19)
    for y in range(16):
        for x in range(16):
            far = math.hypot(x - 7.5, y - 7.5)
            if far < 4.7:
                im.putpixel((x, y), tone(IRON, 3 if far > 3.8 else 7 if x + y < 13 else 5) + (255,))
    for x in (6, 7, 8, 9):
        im.putpixel((x, 7), tone(IRON, 9) + (255,))
        im.putpixel((x, 8), tone(IRON, 2) + (255,))
    return im


COKE = ["................", "................", "................", "......1111......", ".....167651.....", "...11265431111..", "..1676443216541.", ".165542143254321",
        ".154321564321421", ".143256543214310", ".132165421322210", "..12143212143210", "...110211014210.", ".....00..00000..", "................", "................"]


def mouth_side():
    """Brick that runs on into the tower's, under an iron plate."""
    im = kiln_bricks(23)
    band(im, {0: 7, 1: 4})
    return im


IRON = ramp("262627 404142 5a5b5d 77797b 989a9c bfc1c3")


def plates(seed, bands=(2, 9)):
    """Riveted iron, sooty between two bands."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            level = 2 if x % 8 else 1
            if rng.random() < 0.12:
                level = max(1, level - 1) if rng.random() < 0.6 else 3
            for top in bands:
                if y == top:
                    level = 5
                elif y == top + 1:
                    level = 4 if x % 4 != 2 else 5
                elif y == top + 2:
                    level = 1
            im.putpixel((x, y), IRON[level] + (255,))
    return im


def casting(seed):
    """Heavy cast iron with a raised rim and a bolt in each corner, for the housings of machines."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            near, far = min(x, y), min(15 - x, 15 - y)
            half = 5 if near == 0 else 1 if far == 0 else 4 if near == 1 or far == 1 else 1 if near == 2 else 3 if far == 2 else 2
            im.putpixel((x, y), tone(IRON, half + (rng.choice((-1, 0, 0, 0, 0, 1)) if 2 < near and 2 < far else 0)) + (255,))
    for x in (4, 11):
        for y in (4, 11):
            im.putpixel((x, y), tone(IRON, 7) + (255,))
            im.putpixel((x, y + 1), tone(IRON, 0) + (255,))
    return im


def vessel(top):
    """The shell of the converter: plates in two rows with rivets along the seams. The neck is burnt black and red by what comes out."""
    rng = random.Random(41 + top)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            row, seam = y // 8, (x + (4 if y // 8 else 0)) % 8
            half = 7 if y % 8 == 0 else 3 if y % 8 == 7 else 3 if seam == 7 else 6 if seam == 0 else 5
            if y % 8 == 2 and seam in (2, 5):
                half = 9
            elif y % 8 == 3 and seam in (2, 5):
                half = 3
            color = tone(IRON, half + rng.choice((-1, 0, 0, 0, 0, 1)))
            if top:
                burnt = max(0, 1 - y / 11) * rng.choice((0.7, 0.85, 1))
                color = mix(color, SOOT[1], 0.75 * burnt)
                if y < 3 and rng.random() < 0.45 - 0.12 * y:
                    color = FIRE[rng.choice((1, 1, 2))]
            im.putpixel((x, y), color + (255,))
    return im


def roller():
    """Polished steel, light along the top of each side, so that one sees it turn."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            level = (3, 5, 4, 3, 2)[x % 5]
            im.putpixel((x, y), IRON[level] + (255,))
    return im


def windings(c, seed):
    """Wire wound on a drum, turn beside turn."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        slip = rng.choice((0, 0, 1))
        for x in range(16):
            half = (8, 6, 3)[(y + (slip if x > 9 else 0)) % 3] + (1 if x % 7 in (2, 3) else 0) - (1 if x % 7 == 6 else 0)
            im.putpixel((x, y), shaded(c, half))
    return im


def coil(c):
    """A coil of wire lying on the ground, one end loose. Outlined like the game's own items."""
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(WIRE.strip("\n").split("\n")):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x, y), shaded(c, int(letter, 11)))
    return im


WIRE = """
................
................
.....222222.....
...2289AA9822...
..28A7544457A2..
.28A520000259 2.
.29720.22.0279 0
.28820999902880.
.05A985555899A0.
.2058AAAAAA8500.
.289200000029A0.
.05A985445899A00
..00589AA98500A2
....00000000.0A0
............0A0.
.............0..""".replace(" ", "8")


def running(frame):
    """Water that runs down the picture, in vanilla's blue."""
    im = Image.new("RGBA", (16, 16))
    tones = ramp("2f5fc4 3a6fd8 4a82e4 6b9ff0")
    for y in range(16):
        for x in range(16):
            wave = math.sin((y - 2 * frame) * math.pi / 8 + 1.7 * math.sin(x * math.pi / 4)) + 0.4 * math.sin(x * math.pi / 2)
            im.putpixel((x, y), tones[0 if wave < -0.8 else 1 if wave < 0.3 else 2 if wave < 1.1 else 3] + (255,))
    return im


def pile(c, seed, glow=None):
    """Lumps seen from above."""
    im = raw_block(c, seed)
    if glow:
        rng = random.Random(seed + 1)
        for y in range(16):
            for x in range(16):
                if im.getpixel((x, y))[:3] == c[1]:
                    im.putpixel((x, y), glow[rng.choice((1, 2, 3, 4))] + (255,))
                elif im.getpixel((x, y))[:3] == c[2] and rng.random() < 0.7:
                    im.putpixel((x, y), glow[rng.choice((0, 0, 1))] + (255,))
    return im


def strip(frames):
    im = Image.new("RGBA", (16, 16 * len(frames)))
    for i, frame in enumerate(frames):
        im.paste(frame, (0, 16 * i))
    return im


def clay(seed):
    """Fired by hand: rings around it and a scorched foot."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        ring = {2: 4, 3: 4, 4: 2, 8: 2, 9: 4}.get(y, 3)
        for x in range(16):
            level = ring + rng.choice((0, 0, 0, 0, -1, 1)) - (1 if y > 11 and rng.random() < (y - 10) / 5 else 0)
            im.putpixel((x, y), CLAY[max(0, min(5, level))] + (255,))
    return im


def clay_top():
    return noise(CLAY[4], 5, 7)


def melt(frame, frames=16):
    """Gray, because the game gives it the color of the metal: slow swirls with bright veins."""
    im = Image.new("RGBA", (16, 16))
    turn = 2 * math.pi * frame / frames
    for y in range(16):
        for x in range(16):
            u, v = x * math.pi / 8, y * math.pi / 8
            wave = math.sin(u + math.sin(v + turn) * 1.3) + math.sin(v * 2 - u + math.cos(turn + u) * 0.8)
            tone = 255 if abs(wave) < 0.18 else 236 if abs(wave) < 0.5 else 214 if wave > -1 else 192
            im.putpixel((x, y), (tone, tone, tone, 255))
    return im


# The parts of a worn armor: where the unfolded box starts in the picture, then its width, height and depth.
GROWN = {"head": (0, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "arm": (40, 16, 4, 12, 4), "leg": (0, 16, 4, 12, 4)}
BABY = {"head": (0, 0, 9, 8, 8), "body": (0, 17, 6, 5, 3), "waist": (0, 36, 6, 2, 3), "arm": (30, 25, 2, 5, 3), "arm2": (30, 17, 2, 5, 3),
        "leg": (18, 24, 3, 4, 3), "leg2": (18, 17, 3, 4, 3), "foot": (0, 25, 3, 1, 3), "foot2": (0, 29, 3, 1, 3)}


def wrap(im, colors, box, paint, tops=True):
    """Paints a box. paint(face, x, y, width, height) gives one of the colors, or None to leave the pixel out."""
    u, v, w, h, d = box
    sides = {"right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
    if tops:
        sides["top"] = (u + d, v, w, d)
    for face, (x0, y0, fw, fh) in sides.items():
        for y in range(fh):
            for x in range(fw):
                level = paint(face, x, y, fw, fh)
                if level is not None:
                    im.putpixel((x0 + x, y0 + y), colors[level] + (255,))


# What each side of worn armor shows: 1 the soft rim, then lighter to 6, the glint. As on the game's own, light sits in the upper left
# corner, comes back at the lower right, and the metal between is dappled, not striped.
SIDES = {
    "helmet": {
        "top": "11222211 12655321 16554331 15543332 25433442 23333452 12334521 11222211",
        "front": "21122112 26543432 15433321 14.64.21 1..32..1",
        "right": "11222221 16554432 15443332 12333321 11221..1 11......",
        "left": "12222211 26544321 25433331 13333321 1..12221 ......11",
        "back": "11222211 16655321 15543331 15433341 13333451 12334521 .112211."},
    "chest": {
        "front": "21....12 164..651 16544551 25555442 25444432 24434332 12455321 13344331 12333321 11233211 .112211.",
        "back": "211..112 16544551 16554431 25444332 24433322 13344331 12455421 13433331 12333221 11222211",
        "right": "1221 1651 1541 2432 1332 1321 1231 1321 1221 1111",
        "left": "1221 1561 1441 2342 1331 1321 1321 1231 1221 1111"},
    "shoulder": {
        "top": "1221 2642 2431 1211",
        "right": "1221 1651 2542 1431 1121", "front": "1221 2641 2431 1331 1211",
        "left": "1211 1431 1321 1221 1111", "back": "1221 1561 1441 1331 1121"},
    "boot": {
        "front": ".... .... .... .... .... .... 2222 1651 1441 1231 2651 1321", "right": ".... .... .... .... .... .... 1222 1651 1431 1321 1541 1211",
        "left": ".... .... .... .... .... .... 2221 1541 1441 1231 1451 1121", "back": ".... .... .... .... .... .... 1221 1561 1341 1321 1431 1111"},
    "legs": {
        "front": "2112 1441 1551 1541 1431 2542 1451 1321 1211", "right": "1221 1431 1541 1441 1331 1451 1331 1221 1111",
        "left": "1211 1341 1441 1431 1341 1331 1241 1121 1111", "back": "1221 1341 1451 1341 1331 1441 1331 1211 1111"},
    "belt": {
        "front": "........ ........ ........ ........ ........ ........ ........ 11222211 16554421 15443331 12333321 11211211",
        "back": "........ ........ ........ ........ ........ ........ ........ 11222211 15544321 14433441 12333321 11122111",
        "right": ".... .... .... .... .... .... .... 1221 1641 1431 1331 1111", "left": ".... .... .... .... .... .... .... 1221 1541 1341 1231 1111"},
}


def drawn(part):
    """Paints a grown one's box from SIDES."""
    def paint(face, x, y, w, h):
        rows = SIDES[part].get(face, "").split()
        letter = rows[y][x] if y < len(rows) else "."
        return None if letter == "." else int(letter)
    return paint


def soft(face, x, y, w, h):
    """The same light on the small sides of what babies wear."""
    if x in (0, w - 1) or y in (0, h - 1):
        return 2 if y == 0 and 0 < x < w - 1 else 1
    if x == 1 and y == 1:
        return 6
    return max(2, 5 - (x + y - 2)) if x + y < w - 1 or w < 5 else 4 if x == w - 2 and y == h - 2 else 3


def helmet(face, x, y, w, h):
    if face == "top":
        return soft(face, x, y, w, h)
    end = 6 if face == "back" else 5
    if face == "front":
        end = 5 if x in (0, w - 1) else 4 if x == w // 2 else 3
    return soft(face, x, y, w, end) if y < end else None


def chest(face, x, y, w, h):
    if face == "top" or y == 0 and face in ("front", "back") and w // 4 < x < w - 1 - w // 4:
        return None
    return soft(face, x, y, w, h)


def shoulder(face, x, y, w, h):
    return None if face != "top" and y >= 3 else soft(face, x, y, w, 3 if face != "top" else h) if w > 2 else 5 - x - y if x + y < 4 else 1


def legs(face, x, y, w, h):
    return None if face == "top" or y >= 3 else soft(face, x, y, w, 3)


def belt(face, x, y, w, h):
    return None if face == "top" else (2 if y else 4) + (1 if x == 1 else 0) - (1 if x in (0, w - 1) else 0)


def worn(colors, size, parts):
    im = Image.new("RGBA", size)
    for box, paint in parts:
        wrap(im, colors, box, paint)
    return im


def main():
    metals = shades()
    for row in table("substances"):
        if row["home"] == "vailor_machina" and row["mined"] == "yes":
            seed = sum(map(ord, row["id"]))
            c = metals[row["id"]]
            save(sprite(SPRITES["lump"], c), f"item/raw_{row['id']}")
            save(ore(c, seed), f"block/{row['id']}_ore")
            save(raw_block(c, seed), f"block/raw_{row['id']}_block")
    for id in [r["id"] for r in table("substances") if r["home"] == "vailor_machina" and r["kind"] == "metal"] + [r["id"] for r in table("alloys")]:
        save(sprite(SPRITES["ingot"], metals[id]), f"item/{id}_ingot")
        save(sprite(SPRITES["nugget"], metals[id]), f"item/{id}_nugget")
        save(metal_block(id, metals[id]), f"block/{id}_block")
    for row in table("substances"):
        if row["mined"] == "yes":
            c, seed = metals[row["id"]], sum(map(ord, row["id"]))
            save(sprite(SPRITES["chips"], c), f"item/{row['id']}_scree")
            bright = [mix(c[0], c[1], 0.4)] + [mix(a, b, 0.4) for a, b in zip(c[1:], c[2:] + [(255, 255, 255)])]
            save(dust(bright, seed, [(255, 255, 255)] * 3), f"item/washed_{row['id']}_scree")
            burnt = [mix(a, (0x3A, 0x17, 0x0E), 0.4) for a in c]
            save(dust(burnt, seed + 1, [FIRE[2], FIRE[2], FIRE[3]]), f"item/roasted_{row['id']}_scree")
    save(strip([running(i) for i in range(8)]), "block/trough_water", {"frametime": 3})
    for id in plated():
        save(sprite(SPRITES["plate"], metals[id]), f"item/{id}_plate")
    for id in ("iron", "copper"):
        save(coil(metals[id]), f"item/{id}_wire")
    save(windings(metals["copper"], 5), "block/wire_windings")
    for id in [r["id"] for r in table("gear")]:
        c = metals[id]
        stick = DARK_STICK if "netherite" in id else STICK
        for kind in ("sword", "spear", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"):
            save(gear(kind, c, stick), f"item/{id}_{kind}")
        save(spear_in_hand(c, stick), f"item/{id}_spear_in_hand")
        light = lambda part: richer(mix(c[3], c[4], part))
        worn_c = [c[2], light(0.1), light(0.4), light(0.7), light(1), shine(c, 0.45), mix(c[5], (255, 255, 255), 0.25)]
        save(worn(worn_c, (64, 32), [(GROWN["head"], drawn("helmet")), (GROWN["body"], drawn("chest")), (GROWN["arm"], drawn("shoulder")), (GROWN["leg"], drawn("boot"))]),
             f"entity/equipment/humanoid/{id}")
        save(worn(worn_c, (64, 32), [(GROWN["body"], drawn("belt")), (GROWN["leg"], drawn("legs"))]), f"entity/equipment/humanoid_leggings/{id}")
        whole = lambda face, x, y, w, h: 5 if face == "top" and x + y < 3 else 3 if face == "top" or 0 < x < w - 1 else 1
        save(worn(worn_c, (64, 64), [(BABY["head"], helmet), (BABY["body"], chest), (BABY["waist"], belt), (BABY["arm"], shoulder),
                                     (BABY["arm2"], shoulder), (BABY["leg"], legs), (BABY["leg2"], legs), (BABY["foot"], whole), (BABY["foot2"], whole)]),
             f"entity/equipment/humanoid_baby/{id}")

    # What a trim of the metal is painted with, from light to dark. The darker one is for armor of the same metal.
    for row in table("gear"):
        c = metals[row["id"]]
        for name, tones in (("", (4.6, 4, 3.4, 2.8, 2.2, 1.6, 1, 0.3)), ("_darker", (3, 2.5, 2, 1.6, 1.2, 0.8, 0.4, 0))):
            palette = Image.new("RGBA", (8, 1))
            for x, tone in enumerate(tones):
                palette.putpixel((x, 0), mix(c[int(tone)], c[min(5, int(tone) + 1)], tone % 1) + (255,))
            save(palette, f"palettes/trim/{row['id']}{name}")

    save(sprite(SPRITES["slag"], SLAG), "item/slag")
    save(sprite("\n".join(COKE), metals["coke"]), "item/coke")
    save(oven(False), "block/coke_oven")
    save(oven(True), "block/coke_oven_lit")
    save(oven_top(), "block/coke_oven_top")
    dull = ramp("2e2623 4d4038 6b5a4c 8a7762 a89a84 c9bfae")
    lump = sprite(SPRITES["lump"], dull)
    # Copper and tin that never quite became one.
    for (x, y), metal, shade in (((4, 4), "copper", 4), ((5, 4), "copper", 3), ((4, 5), "copper", 3), ((5, 5), "copper", 2), ((9, 5), "tin", 3),
                                 ((10, 5), "tin", 2), ((10, 6), "tin", 2), ((9, 11), "copper", 3), ((10, 11), "copper", 2), ((4, 9), "tin", 1)):
        lump.putpixel((x, y), mix(lump.getpixel((x, y))[:3], metals[metal][shade], 0.75) + (255,))
    save(lump, "item/muddled_metal")
    save(bricks(SLAG, SLAG[0], 21), "block/slag_bricks")
    gravel = noise(SLAG[3], 8, 9)
    rng = random.Random(3)
    for _ in range(34):
        x, y = rng.randrange(16), rng.randrange(16)
        gravel.putpixel((x, y), SLAG[rng.choice((1, 2, 2, 4))] + (255,))
        gravel.putpixel(((x + 1) % 16, y), SLAG[rng.choice((2, 4, 4, 5))] + (255,))
    save(gravel, "block/slag_gravel")
    save(kiln_side(), "block/bloomery_side")
    save(kiln_bricks(4), "block/kiln_bricks")
    for state in ("idle", "lit", "done"):
        save(hearth(state), "block/bloomery_front" + ("" if state == "idle" else "_" + state))
    save(shaft_side(), "block/bloomery_shaft")
    save(ring(STONE, 4, 14), "block/bloomery_top")
    save(bricks(SOOT, SOOT[0], 5), "block/bloomery_inside")
    save(pile(SOOT, 3), "block/bloomery_charcoal")
    save(pile(ramp("2e221c 4a362b 6d4f3e 8f6d56 b08d71 cfae90"), 8), "block/bloomery_ore")
    save(strip([coals(0), coals(1)]), "block/bloomery_embers",
         {"frametime": 14, "interpolate": True})
    for state in ("idle", "lit", "done"):
        save(tower_front(state), "block/tower_hearth" + ("" if state == "idle" else "_" + state))
    save(mouth_side(), "block/tower_mouth_side")
    save(ring(IRON, 3, 31), "block/tower_mouth_top")
    save(collar(), "block/tower_mouth_collar")
    save(roller(), "block/roller")
    save(plates(6), "block/converter_side")
    save(casting(8), "block/machine_casting")
    save(noise(ramp("6e4a1c 8f6425 b07f33 cc9c48 e2ba68 f3d794")[3], 9, 12), "block/machine_bearing")
    save(vessel(False), "block/converter_shell")
    save(vessel(True), "block/converter_neck")
    stones = Image.new("RGBA", (16, 16))
    stone(stones, {y: 6 for y in range(16)}, 11)
    save(stones, "block/kiln_stone")
    save(noise(IRON[4], 7, 8), "block/converter_rim")
    bath()
    save(clay(12), "block/crucible_side")
    save(clay_top(), "block/crucible_top")
    save(noise(SOOT[3], 2, 8), "block/crucible_inside")
    save(strip([melt(i) for i in range(16)]), "block/melt", {"frametime": 5, "interpolate": True})


if __name__ == "__main__":
    main()

"""Draws every texture of Metallurgy Expanded. The colors of the metals come from resources/metallurgy.

Run from anywhere: python make_metal_textures.py. Sprites are letters: 0 to 5 are the shades of the metal from dark to
light, a to c those of a stick.
"""
import csv
import json
import math
import random
from pathlib import Path

from PIL import Image

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
OUT = RES / "assets/vailor_machina/textures"
STICK = {"a": (0x2A, 0x1F, 0x0C), "b": (0x5C, 0x46, 0x1B), "c": (0x89, 0x69, 0x2D)}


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


def save(image, name, animation=None):
    path = OUT / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    if animation:
        (OUT / (name + ".png.mcmeta")).write_text(json.dumps({"animation": animation}, indent="\t") + "\n", encoding="utf-8")


def handle(rows, x, y):
    """Continues a stick from its pixel at x, y down to the lower left."""
    rows = [list(r.ljust(16, ".")) for r in rows] + [["."] * 16 for _ in range(16 - len(rows))]
    while y < 14 and x > 0:
        for i, tone in enumerate("cba"):
            if x + i < 16 and rows[y][x + i] == ".":
                rows[y][x + i] = tone
        x, y = x - 1, y + 1
    for i in (x + 1, x + 2):
        rows[y][i] = "a"
    return ["".join(r) for r in rows]


SPRITES = {
    "ingot": [
        "", "", "",
        "..........000",
        "........0055400",
        "......0055444430",
        "....005554444320",
        "..00555444433210",
        ".055544443322110",
        ".0444443322110",
        ".03333322110",
        ".022222110",
        ".0111110",
        "..00000"],
    "nugget": [
        "", "", "", "", "",
        ".....0000",
        "....055440",
        "....0554430",
        "....0444330",
        ".....0443320",
        "......033220",
        ".......0000"],
    "lump": [
        "", "", "",
        "......0000",
        "....0055440",
        "...055444430",
        "..05544433430",
        "..054443224430",
        "..0344321055430",
        "...033321054433 0".replace(" ", ""),
        "...022211043332 0".replace(" ", ""),
        "....00000322210",
        ".........00000"],
    "plate": [
        "", "", "", "",
        "......000000000",
        ".....05555555440",
        "....05554444430",
        "....0554444430",
        "...0544444330",
        "..05444443330",
        ".05444443330",
        ".0333333330",
        ".012222220",
        "..00000000"],
    "slag": [
        "", "", "",
        "........000",
        ".....0004530",
        "....045034430",
        "...0544303320",
        "..05443203220",
        "..0443320000",
        ".03433204530",
        ".022222044330",
        "..0001033320",
        ".....000000"],
    "sword": [
        ".............000",
        "............0540",
        "...........05430",
        "..........05430",
        ".........05430",
        "........05430",
        ".......05430",
        "..00..05430",
        "..03005430",
        "...032430",
        "...01230",
        "..cb0230",
        ".cba.0230",
        "020...00",
        "010",
        "00"],
    "pickaxe": handle([
        "", "",
        ".....00000",
        "....0554430ca",
        ".....0004443a",
        ".........0443",
        "........cb0440",
        ".......cba.0430",
        "......cba..0430",
        ".....cba...0430",
        "....cba....0330",
        "...cba.....0320",
        "..cba.......00"], 1, 13),
    "axe": handle([
        "",
        ".......0000",
        "......05540",
        ".....055440ca",
        ".....0544444a",
        ".....04444440",
        "......00b4430",
        "........c0330",
        ".......cba00"], 6, 9),
    "shovel": handle([
        "", "",
        "..........0000",
        ".........055540",
        "........0554440",
        "........0544430",
        "........0444330",
        "........b03330",
        ".......cba000"], 6, 9),
    "hoe": handle([
        "", "",
        ".......0000",
        "......055440ca",
        ".......000443a",
        "..........0430",
        ".........cb030",
        "........cba.0"], 7, 8),
    "spear": [
        ".............000",
        "..........000540",
        "........00554440",
        ".......055544430",
        "........00443330",
        "........cb03330",
        ".......cba0320",
        "......cba..020",
        ".....cba....0",
        "....cba",
        "...cba",
        "..cba",
        ".cba",
        "020",
        "010",
        "00"],
    "helmet": [
        "", "", "",
        "....00000000",
        "...0555544430",
        "..055444443320",
        "..054444433320",
        "..044433333220",
        "..043000000220",
        "..043011110220",
        "..033011110210",
        "..022011110110",
        "..0000....0000"],
    "chestplate": [
        "", "",
        "..0000....0000",
        ".055540..044430",
        ".0544440044433 0".replace(" ", ""),
        ".0444434434333 0".replace(" ", ""),
        ".004444444433 00".replace(" ", ""),
        "...0544444330",
        "...0544444330",
        "...0444443330",
        "...0443333320",
        "...0344433220",
        "....03333220",
        ".....000000"],
    "leggings": [
        "", "",
        "...0000000000",
        "...0555444430",
        "...0444433330",
        "...0544444330",
        "...0544003330",
        "...0540..0430",
        "...0540..0430",
        "...0440..0330",
        "...0440..0330",
        "...0430..0320",
        "...0330..0220",
        "...0220..0110",
        "...0000..0000"],
    "boots": [
        "", "", "", "",
        "...0000..0000",
        "...0540..0430",
        "...0330..0220",
        "...0540..0430",
        "...0440..0330",
        "...0440..0330",
        "..05440..04330",
        ".054430..043330",
        ".033320..032220",
        ".000000..000000"],
}


def sprite(rows, colors):
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        assert len(row) <= 16, row
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x, y), (STICK[letter] if letter in STICK else colors[int(letter)]) + (255,))
    return im


def spear_in_hand(colors):
    """Held, the game shows the long picture: the tip in the upper left corner."""
    im = Image.new("RGBA", (32, 32))

    def put(x, y, color):
        if 0 <= x < 32 and 0 <= y < 32:
            im.putpixel((x, y), color + (255,))
    for i in range(6, 32):
        put(i, i, STICK["b"] if i < 28 else colors[2])
        put(i + 1, i, STICK["c"] if i < 28 else colors[3])
        put(i, i + 1, STICK["a"] if i < 28 else colors[0])
    head = ["000", "05500", "0554400", "00444430", ".04443320", ".044332 10".replace(" ", ""), "..0332110", "...021100", "....0000"]
    for y, row in enumerate(head):
        for x, letter in enumerate(row):
            if letter != ".":
                put(x, y, colors[int(letter)])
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


def metal_block(c):
    """Smooth, with a bright edge and two streaks of light across."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            across = (x + y) % 16
            tone = mix(c[3], c[4], 0.35)
            if across in (4, 5, 6, 11):
                tone = mix(c[3], c[4], 0.8)
            elif across in (0, 1, 8):
                tone = mix(c[3], c[4], 0.1)
            if x in (1, 14) or y in (1, 14):
                tone = mix(c[3], c[4], 0.9) if x == 1 or y == 1 else mix(c[2], c[3], 0.7)
            if x in (0, 15) or y in (0, 15):
                tone = c[5] if (x == 0 or y == 0) and x != 15 and y != 15 else c[2]
            im.putpixel((x, y), tone + (255,))
    for x, y in ((1, 1), (2, 1), (1, 2)):
        im.putpixel((x, y), c[5] + (255,))
    return im


def raw_block(c, seed):
    """Lumps pressed together, each lit from the upper left. Goes on at the edges."""
    rng = random.Random(seed)
    middles = [((i % 3) * 5.4 + rng.uniform(0, 3.4), (i // 3) * 5.4 + rng.uniform(0, 3.4)) for i in range(9)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            found = []
            for mx, my in middles:
                dx, dy = (x - mx + 8) % 16 - 8, (y - my + 8) % 16 - 8
                found.append((math.hypot(dx, dy), dx, dy))
            found.sort()
            near, dx, dy = found[0]
            light = -(dx + dy) / 5
            level = 3 + light * 1.7
            if found[1][0] - near < 0.8:
                level = min(level, 1.6)
            im.putpixel((x, y), c[max(1, min(5, round(level)))] + (255,))
    return im


STAMPS = [["0333", "34540", "14320", ".110"], ["033.", "25430", ".1210"], [".330", "35410", "02100"], ["330", "2541", ".110"], ["35", "210"], ["43.", "121"]]


def ore(c, seed):
    """Only the grains of metal: the stone under them is vanilla's own, whatever the resource pack makes of it."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    places = [(2, 1), (9, 0), (6, 6), (11, 7), (1, 10), (8, 12)]
    order = STAMPS[:]
    rng.shuffle(order)
    for (px, py), stamp in zip(places, order):
        px, py = px + rng.randint(-1, 1), max(0, py + rng.randint(0, 1))
        for y, row in enumerate(stamp):
            for x, letter in enumerate(row):
                if letter != "." and px + x < 16 and py + y < 16:
                    im.putpixel((max(0, px + x), py + y), c[int(letter)] + (255,))
    return im


def scree(c, seed):
    """Loose chips in a heap, like those of the other metals."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for x, y in ((6, 4), (9, 4), (4, 7), (7, 7), (10, 7), (2, 10), (5, 10), (8, 10), (12, 10)):
        w, h, tone = rng.randint(3, 4), rng.randint(3, 4), rng.choice((2, 3, 3))
        x = min(x, 15 - w)
        for dy in range(h):
            for dx in range(w):
                level = tone + (1 if dy == 0 else 0) + (1 if dx + dy == 0 else 0)
                if dy == h - 1:
                    level = 0
                elif dx == w - 1:
                    level = 1
                if (dx, dy) != (w - 1, 0):
                    im.putpixel((x + dx, y + dy), c[level] + (255,))
    return im


SLAG = ramp("15131b 26242f 393643 514d5c 787389 aaa6ba")
BRICK = ramp("3f2822 6b3a2f 854839 9c5a47 b06d57 c4836a")
MORTAR = (0x8C, 0x7D, 0x74)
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


def hearth(state):
    """The front of the lower half: an arch of stones around the mouth."""
    im = bricks(BRICK, MORTAR, 4)
    mouth = ["....222222....", "..2233443322..", ".223......322.", ".23........32.", ".23........32.", ".23........32.", ".22........22.", ".22........22."]
    stone = SLAG
    for y, row in enumerate(mouth):
        for x, letter in enumerate(row):
            if letter == ".":
                if 3 <= x <= 10 and y >= 2:
                    im.putpixel((x + 1, y + 7), SOOT[1 if y > 2 else 0] + (255,))
            else:
                im.putpixel((x + 1, y + 7), stone[int(letter) + 1] + (255,))
    fill = {"idle": [], "lit": ["........", "..3..2..", ".243.33.", "24543453", "35554554", "45545555"],
            "done": ["", "", "", "..2332..", ".235532.", "13344331"]}[state]
    for y, row in enumerate(fill):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x + 4, y + 9), FIRE[int(letter)] + (255,))
    return im


def shaft_side():
    """The chimney: bricks between two iron hoops."""
    im = bricks(BRICK, MORTAR, 9)
    for top in (1, 12):
        for x in range(16):
            for dy, level in ((0, 4), (1, 3), (2, 1)):
                im.putpixel((x, top + dy), SLAG[level] + (255,))
        for x in (3, 11):
            im.putpixel((x, top + 1), SLAG[5] + (255,))
    return im


def tower_front(state):
    """The foot of a tower: an iron band over a small tap hole with a stone lip under it."""
    im = bricks(BRICK, MORTAR, 17)
    hoop(im, 1)
    hole = ["..344443..", ".34....43.", ".3......3.", ".3......3.", ".3......3.", ".33333333."]
    for y, row in enumerate(hole):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x + 3, y + 8), SLAG[int(letter)] + (255,))
            elif 0 < x < 9 and 1 <= y < 5:
                im.putpixel((x + 3, y + 8), SOOT[0 if y < 3 else 1] + (255,))
    for x in range(3, 13):
        im.putpixel((x, 14), SLAG[4 if x < 12 else 2] + (255,))
        im.putpixel((x, 15), SLAG[1] + (255,))
    fill = {"idle": [], "lit": ["2433.2", "354453", "455544"], "done": ["", ".1221.", "233432"]}[state]
    for y, row in enumerate(fill):
        for x, letter in enumerate(row):
            if letter != ".":
                im.putpixel((x + 5, y + 10), FIRE[int(letter)] + (255,))
    if state == "done":
        for x, y, tone in ((7, 13, 4), (8, 13, 4), (7, 14, 3), (8, 14, 3), (8, 15, 2)):
            im.putpixel((x, y), FIRE[tone] + (255,))
    return im


def hoop(im, top):
    """An iron band with rivets."""
    for x in range(16):
        for dy, level in ((0, 4), (1, 3), (2, 1)):
            im.putpixel((x, top + dy), SLAG[level] + (255,))
    for x in (3, 11):
        im.putpixel((x, top + 1), SLAG[5] + (255,))


def mouth_side():
    im = bricks(BRICK, MORTAR, 23)
    hoop(im, 0)
    hoop(im, 11)
    return im


IRON = ramp("26262b 3d3e46 565862 72757f 9296a0 b9bdc6")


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


def roller():
    """Polished steel, light along the top of each side, so that one sees it turn."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            level = (3, 5, 4, 3, 2)[x % 5] - (1 if y % 8 == 7 else 0)
            im.putpixel((x, y), IRON[level] + (255,))
    return im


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
    """Paints a box. paint(face, x, y, width, height) gives a shade from 0 to 5, or None to leave the pixel out."""
    u, v, w, h, d = box
    sides = {"right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
    if tops:
        sides["top"] = (u + d, v, w, d)
    for face, (x0, y0, fw, fh) in sides.items():
        for y in range(fh):
            for x in range(fw):
                level = paint(face, x, y, fw, fh)
                if level is not None:
                    im.putpixel((x0 + x, y0 + y), colors[max(0, min(5, level))] + (255,))


def plate(face, x, y, w, h):
    """Bright above and left, dark at the rim below and right."""
    level = 4
    if y == 0 or x == 0:
        level = 5 if y == 0 and x < w - 1 else 4
    if y == h - 1 or x == w - 1:
        level = 3 if y < h - 1 else 2
    return level


def helmet(low):
    def paint(face, x, y, w, h):
        if face == "top":
            return 5 if x in (w // 2 - 1, w // 2) and y else 4 if 0 < x < w - 1 and 0 < y < h - 1 else 3
        end = low + (1 if face == "back" else 0)
        if face == "front":
            end = low if x in (0, w - 1) else low - 1 if x in (w // 2 - 1, w // 2) else low - 2
        elif face == "right" and x == w - 1 or face == "left" and x == 0:
            end = low
        if y >= end:
            return None
        if y == low - 3:
            return 2
        return plate(face, x, y, w, end)
    return paint


def chest(face, x, y, w, h):
    if face == "top":
        return None
    if y == 0 and face in ("front", "back") and w // 4 <= x < w - w // 4:
        return None
    if face == "front":
        if x in (w // 2 - 1, w // 2) and h > 6:
            return 5 if x == w // 2 - 1 else 3
        if y == h // 2:
            return 2
    if y == h - 1:
        return 2
    return 3 if x == w - 1 or y == h // 2 + 3 else 5 if y <= 1 and x < w - 1 else 4


def shoulder(face, x, y, w, h):
    low = max(3, h * 5 // 12)
    if face == "top":
        return 5 if x + y < 3 else 4
    if y >= low:
        return None
    return 5 if y == 0 else 2 if y == low - 1 else 3 if y == low - 2 and h > 6 else 4


def legs(face, x, y, w, h):
    low = h * 3 // 4
    if face == "top" or y >= low:
        return None
    if h > 6 and y in (5, 6):
        return 5 if y == 5 else 2
    return 2 if y == low - 1 else 3 if x == w - 1 else 4


def belt(face, x, y, w, h):
    if face == "top" or h > 6 and y < 7:
        return None
    if h > 6 and y == 7:
        return 5
    return 5 if face == "front" and x in (w // 2 - 1, w // 2) else 2 if y == h - 1 else 3


def boot(face, x, y, w, h):
    high = h * 7 // 12
    if face == "top" or y < high:
        return None
    return 5 if y == high else 2 if y in (h - 1, high + 1) else 4 if x < w - 1 else 3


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
            save(scree(c, seed), f"item/{row['id']}_scree")
            save(ore(c, seed), f"block/{row['id']}_ore")
            save(raw_block(c, seed), f"block/raw_{row['id']}_block")
    for id in [r["id"] for r in table("substances") if r["home"] == "vailor_machina" and r["kind"] == "metal"] + [r["id"] for r in table("alloys")]:
        save(sprite(SPRITES["ingot"], metals[id]), f"item/{id}_ingot")
        save(sprite(SPRITES["nugget"], metals[id]), f"item/{id}_nugget")
        save(metal_block(metals[id]), f"block/{id}_block")
    for row in table("substances"):
        if row["mined"] == "yes":
            c, seed = metals[row["id"]], sum(map(ord, row["id"]))
            clean = scree([c[0]] + [mix(a, b, 0.55) for a, b in zip(c[1:], c[2:] + [(255, 255, 255)])], seed)
            # It stands in a puddle, and drops hang on it.
            for y, (left, right) in ((12, (1, 15)), (13, (0, 16)), (14, (2, 14))):
                for x in range(left, right):
                    if y == 14 or clean.getpixel((x, y))[3] == 0:
                        clean.putpixel((x, y), ((0x2F, 0x5F, 0xC4) if y == 14 else (0x6B, 0x9F, 0xF0) if (x + y) % 5 == 0 else (0x3F, 0x76, 0xE4)) + (255,))
            for x, y in ((7, 5), (11, 8), (4, 8)):
                clean.putpixel((x, y), (0x4A, 0x82, 0xE4, 255))
            save(clean, f"item/washed_{row['id']}_scree")
            burnt = scree([mix(a, (0x4A, 0x1C, 0x0C), 0.42) for a in c], seed)
            for x, y, tone in ((6, 6, 3), (11, 6, 2), (3, 11, 2), (8, 11, 4), (9, 12, 3), (13, 11, 3)):
                burnt.putpixel((x, y), FIRE[tone] + (255,))
            save(burnt, f"item/roasted_{row['id']}_scree")
    save(strip([running(i) for i in range(8)]), "block/trough_water", {"frametime": 3})
    for id in plated():
        save(sprite(SPRITES["plate"], metals[id]), f"item/{id}_plate")
    for id in [r["id"] for r in table("gear")]:
        c = metals[id]
        for kind in ("sword", "spear", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"):
            save(sprite(SPRITES[kind], c), f"item/{id}_{kind}")
        save(spear_in_hand(c), f"item/{id}_spear_in_hand")
        worn_c = [c[0], c[1], mix(c[2], c[1], 0.3), c[2], c[3], c[4]]
        save(worn(worn_c, (64, 32), [(GROWN["head"], helmet(5)), (GROWN["body"], chest), (GROWN["arm"], shoulder), (GROWN["leg"], boot)]),
             f"entity/equipment/humanoid/{id}")
        save(worn(worn_c, (64, 32), [(GROWN["body"], belt), (GROWN["leg"], legs)]), f"entity/equipment/humanoid_leggings/{id}")
        whole = lambda face, x, y, w, h: 5 if face == "top" or y == 0 and h > 1 else 3
        save(worn(worn_c, (64, 64), [(BABY["head"], helmet(5)), (BABY["body"], chest), (BABY["waist"], belt), (BABY["arm"], shoulder),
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
    dull = ramp("2e2623 4d4038 6b5a4c 8a7762 a89a84 c9bfae")
    lump = sprite(SPRITES["lump"], dull)
    for (x, y), color in {(5, 6): "copper", (6, 7): "copper", (9, 6): "tin", (8, 5): "tin", (11, 9): "copper", (12, 10): "gold", (4, 8): "gold",
                          (10, 10): "tin", (7, 5): "copper"}.items():
        lump.putpixel((x, y), metals[color][3] + (255,))
    save(lump, "item/muddled_metal")
    save(bricks(SLAG, SLAG[0], 21), "block/slag_bricks")
    gravel = noise(SLAG[3], 8, 9)
    rng = random.Random(3)
    for _ in range(34):
        x, y = rng.randrange(16), rng.randrange(16)
        gravel.putpixel((x, y), SLAG[rng.choice((1, 2, 2, 4))] + (255,))
        gravel.putpixel(((x + 1) % 16, y), SLAG[rng.choice((2, 4, 4, 5))] + (255,))
    save(gravel, "block/slag_gravel")
    save(bricks(BRICK, MORTAR, 2), "block/bloomery_side")
    for state in ("idle", "lit", "done"):
        save(hearth(state), "block/bloomery_front" + ("" if state == "idle" else "_" + state))
    save(shaft_side(), "block/bloomery_shaft")
    save(bricks(BRICK, MORTAR, 14, 4, 4), "block/bloomery_top")
    save(bricks(SOOT, SOOT[0], 5), "block/bloomery_inside")
    save(pile(SOOT, 3), "block/bloomery_charcoal")
    save(pile(ramp("2e221c 4a362b 6d4f3e 8f6d56 b08d71 cfae90"), 8), "block/bloomery_ore")
    save(strip([pile(SOOT, 3, FIRE), pile(SOOT, 3, FIRE[:3] + [FIRE[2], FIRE[3], FIRE[4]])]), "block/bloomery_embers",
         {"frametime": 14, "interpolate": True})
    for state in ("idle", "lit", "done"):
        save(tower_front(state), "block/tower_hearth" + ("" if state == "idle" else "_" + state))
    save(mouth_side(), "block/tower_mouth_side")
    save(noise(IRON[3], 31, 9), "block/tower_mouth_top")
    save(roller(), "block/roller")
    save(plates(6), "block/converter_side")
    save(noise(IRON[4], 7, 8), "block/converter_rim")
    save(clay(12), "block/crucible_side")
    save(clay_top(), "block/crucible_top")
    save(noise(SOOT[3], 2, 8), "block/crucible_inside")
    save(strip([melt(i) for i in range(16)]), "block/melt", {"frametime": 5, "interpolate": True})


if __name__ == "__main__":
    main()

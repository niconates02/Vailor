"""Draws and describes the reef scenery: anemones, starfish, shells, the giant clam, its pearl and lamp, tide pools
and the whale fall. Writes textures, models, drops, recipes, places, tags and names.

Run from mods/wilds: python art/reef.py
Pictures to judge it by, without the game: art/reef_contact_sheet.png
The names must match ReefContent.java; the in-game test ReefTest fails if they drift apart.
"""
import json
import math
import re
from pathlib import Path

from PIL import Image, ImageDraw

import make_plants as data
from make_plants import INTACT, drop, loot, own, pool, recipe, spread, tag, write
from plant_canvas import Canvas, ramp

HERE = Path(__file__).parent
ASSETS, DATA = data.ASSETS, data.DATA
TEXTURES = ASSETS / "textures"

# Dark to light.
ANEMONES = {
    "pink_sea_anemone": ramp("7a2450", "a63a6d", "cf5b8c", "ea86ae", "ffc4d8"),
    "green_sea_anemone": ramp("1f5a3c", "2f7f4c", "4aa65c", "7ccb6c", "d3f59a"),
    "orange_sea_anemone": ramp("7f2f12", "b04a18", "d96a22", "f19239", "ffd27a"),
}
STARFISH = {
    "orange_starfish": ramp("7c3110", "b04e17", "d97324", "f09a3e", "ffc977"),
    "red_starfish": ramp("5e1420", "8f1f2a", "bd3034", "dc5145", "f58b6c"),
    "purple_starfish": ramp("3b1f55", "5a3280", "7c4aa8", "a06fc9", "cfa6ea"),
}
SCALLOP = ramp("7a3f3c", "a8605a", "cf8a7c", "e8b3a0", "fbdcc8")
CONCH = ramp("7d5a3a", "a88158", "cfaa7c", "ead0a4", "fbecc9")
CONCH_LIP = ramp("a8505a", "d67f80", "f2b0a6")
CLAM = ramp("6f665a", "958b7b", "b8ae9b", "d6cebb", "ece6d6")
MANTLE = ramp("173a63", "1f5b88", "2b86a8", "4cb3bf", "a5e6d8")
PEARL = ramp("6f6078", "b3a3b4", "ddd2d6", "f3ecea", "ffffff")
SHINE = ramp("d9bf9c", "f0dcb6", "fdf0d2", "fffbec", "ffffff")

FRAMES, FRAME_TIME = 8, 5
textures = {}


def save(kind, name, image, animated=False):
    path = TEXTURES / kind / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    textures[f"{kind}/{name}"] = image
    if animated:
        write(TEXTURES / kind / f"{name}.png.mcmeta", {"animation": {"frametime": FRAME_TIME}})


# ---------------------------------------------------------------- textures

# Each arm: where it leaves the disc, where its tip is at rest, and whether it is behind the others.
ARMS = [((5, 9), (3, 3), True), ((8, 9), (7, 2), True), ((10, 9), (12, 3), True),
        ((4, 10), (1, 6), False), ((5, 10), (5, 5), False), ((7, 10), (9, 5), False), ((9, 10), (10, 6), False),
        ((11, 10), (14, 6), False), ((3, 11), (1, 10), False), ((12, 11), (14, 10), False)]


def anemone_frame(name, tones, frame):
    c = Canvas(name)
    for (x0, y0), (x1, y1), behind in ARMS:
        sway = math.sin(2 * math.pi * frame / FRAMES + x1 * 0.55) * 1.1
        steps = max(abs(y1 - y0), abs(x1 - x0))
        body = tones[1] if behind else tones[2]
        for i in range(steps + 1):
            t = i / steps
            x, y = round(x0 + (x1 - x0) * t + sway * t * t), round(y0 + (y1 - y0) * t)
            c.dot(x, y, tones[2] if behind and t > 0.6 else body)
            if t < 0.45:  # thicker at the root, with the dark side to the right
                c.dot(x + 1, y, tones[1] if not behind else tones[0])
            if i == steps:
                c.dot(x, y, tones[3] if behind else tones[4])
                c.dot(x, y + 1, tones[2] if behind else tones[3])
    c.stamp(".12333221./1223332211/.01122110./..122210../..122110../.01222110.", 3, 10, tones)
    return c.img


def anemones():
    for name, tones in ANEMONES.items():
        strip = Image.new("RGBA", (16, 16 * FRAMES))
        for frame in range(FRAMES):
            strip.paste(anemone_frame(name, tones, frame), (0, 16 * frame))
        save("block", name, strip, animated=True)
        # The foot: rows 0-7 are the crown seen from above, rows 8-15 the column.
        c = Canvas(name)
        for x in range(16):
            for y in range(16):
                if y < 8:
                    c.dot(x, y, tones[1 + (x + y * 2) % 3 // 2])
                else:
                    c.dot(x, y, tones[[2, 3, 2, 1, 2, 1, 1, 2][x % 8] - (1 if y == 15 or y == 8 and x % 2 else 0)])
        c.stamp("011110/123321/134431/134321/123211/011110", 0, 0, tones)
        c.stamp("0110/1431/1321/0110", 8, 0, tones)
        save("block", name + "_foot", c.img)


def rim(c, dark):
    """Darkens every pixel that touches the outside."""
    px = c.img.load()
    edge = [(x, y) for x in range(16) for y in range(16) if px[x, y][3]
            and any(not c.filled(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for x, y in edge:
        c.dot(x, y, dark if (x + y) > 8 or px[x, y][:3] == dark else dark)


def starfish():
    mx, my = 7.5, 8.2
    for name, tones in STARFISH.items():
        c = Canvas(name)
        for x in range(16):
            for y in range(16):
                dx, dy = x - mx, y - my
                best = None
                for arm in range(5):
                    a = math.radians(-90 + 72 * arm)
                    along, side = dx * math.cos(a) + dy * math.sin(a), -dx * math.sin(a) + dy * math.cos(a)
                    if -1 <= along <= 7.6:
                        room = 2.9 - along * 0.23 - abs(side)
                        if best is None or room > best[0]:
                            best = (room, along, side, a)
                if best and best[0] >= 0:
                    room, along, side, a = best
                    lit = (side * math.sin(a) - side * math.cos(a)) > 0.3  # the flank towards the top left
                    tone = 3 if lit else 2
                    if abs(side) < 0.75:
                        tone = 4 if round(along) % 2 == 0 else 3
                    c.dot(x, y, tones[tone])
        px = c.img.copy()
        for x in range(16):
            for y in range(16):
                if c.filled(x, y):
                    def gone(ax, ay):
                        return not (0 <= ax < 16 and 0 <= ay < 16 and px.getpixel((ax, ay))[3])
                    if gone(x + 1, y) or gone(x, y + 1):
                        c.dot(x, y, tones[0])
                    elif gone(x - 1, y) or gone(x, y - 1):
                        c.dot(x, y, tones[1])
        c.stamp("34/43", 7, 7, tones)
        save("block", name, c.img)


def shells():
    c = Canvas("scallop_shell")
    c.stamp("......0000....../"
            "....00344300..../"
            "...0340343230.../"
            "..034303430320../"
            ".03430343032310./"
            ".03430343032210./"
            "0324303430321210/"
            "0323303430321210/"
            ".03230343032110./"
            ".01230243022110./"
            "..012023202110../"
            "...0120202110.../"
            "....01212110..../"
            "...0231212100.../"
            "...0011111000.../"
            "......0000......", 0, 0, SCALLOP)
    save("block", "scallop_shell", c.img)

    c = Canvas("conch_shell")
    # Spire on top, a broad knobbly shoulder, and the pink mouth down the right side.
    rows = ["......00........", ".....0430.......", ".....0320.......", "....034210......", "....043320......",
            "...00111100.....", "..0443332210000.", ".04433322112310.", ".0344322abb1210.", ".0344322abbc210.",
            "..034432abbc10..", "..03343abbc210..", "...03432abc10...", "...02332bc10....", "....022110......", ".....0000......."]
    c.stamp("/".join(rows).translate(str.maketrans("abc", "...")), 0, 0, CONCH)
    c.stamp("/".join(re.sub("[0-4]", ".", row) for row in rows).translate(str.maketrans("abc", "012")), 0, 0, CONCH_LIP)
    save("item", "conch_shell", c.img)

    c = Canvas("conch_shell_skin")  # for the model: bands that wind around the shell
    for x in range(16):
        for y in range(16):
            band = (x + y // 3) % 5
            tone = [1, 3, 4, 3, 2][band] - (1 if y % 8 >= 6 else 0)
            c.dot(x, y, CONCH[max(0, tone)])
    for x in range(6):
        for y in range(4):
            c.dot(x, 12 + y, CONCH_LIP[2 if y == 0 or x == 0 else 0 if y == 3 or x == 5 else 1])
    save("block", "conch_shell", c.img)


def clam():
    c = Canvas("giant_clam")
    # Broad folds from hinge to lip, crossed by growth lines.
    fold = [1, 3, 4, 3, 2, 1, 3, 4, 4, 3, 1, 3, 4, 3, 2, 1]
    for x in range(16):
        for y in range(16):
            # Growth lines bow over each fold and show only on its lit part.
            line = (y + (1 if fold[x] > 2 else 0)) % 5 == 4 and fold[x] in (2, 4)
            tone = fold[x] - (1 if line else 0)
            c.dot(x, y, CLAM[max(0, tone)])
    save("block", "giant_clam", c.img)

    c = Canvas("giant_clam_mantle")
    for x in range(16):
        for y in range(16):
            wave = math.sin(x * 1.05) * 1.3
            edge = min(x, 15 - x, y + wave, 15 - y + wave)
            tone = 3 if edge < 2 else 1 if edge < 3.2 else 2
            c.dot(x, y, MANTLE[tone])
    for x, y in ((4, 5), (8, 4), (11, 6), (5, 10), (9, 9), (12, 11), (7, 12), (3, 8)):
        c.dot(x, y, MANTLE[4])
        c.dot(x + 1, y + 1, MANTLE[1])
    save("block", "giant_clam_mantle", c.img)


def pearl():
    c = Canvas("pearl")
    c.stamp("..00000../.0123210./012333210/013443320/023443320/012333210/011222110/.0111110./..00000..", 3, 4, PEARL)
    c.stamp("4", 6, 7, PEARL)
    save("item", "pearl", c.img)
    for name, tones in (("pearl", PEARL), ("pearl_glow", SHINE)):
        c = Canvas(name)
        for x in range(16):
            for y in range(16):
                away = math.hypot(x % 8 - 2.6, y % 8 - 2.4)
                c.dot(x, y, tones[4 if away < 1.3 else 3 if away < 2.6 else 2 if away < 4.2 else 1])
        save("block", name, c.img)


# ---------------------------------------------------------------- models

ALL = "north south east west up down"


def box(low, high, texture, faces=ALL, turn=None, **uv):
    """A box; turn is (axis, angle, origin). Faces take their picture from where they are, unless uv says otherwise."""
    made = {"from": low, "to": high, "faces": {f: {"texture": texture} for f in faces.split()}}
    for face, area in uv.items():
        if face in made["faces"]:
            made["faces"][face]["uv"] = area
    if turn:
        axis, angle, origin = turn
        made["rotation"] = {"origin": origin, "axis": axis, "angle": angle}
    return made


def rectangles(image):
    """Splits the filled pixels into few rectangles (x0, y0, x1, y1)."""
    left = {(x, y) for x in range(16) for y in range(16) if image.getpixel((x, y))[3]}
    found = []
    while left:
        x0, y0 = min(left, key=lambda p: (p[1], p[0]))
        x1 = x0
        while (x1 + 1, y0) in left:
            x1 += 1
        y1 = y0
        while all((x, y1 + 1) in left for x in range(x0, x1 + 1)):
            y1 += 1
        left -= {(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)}
        found.append((x0, y0, x1 + 1, y1 + 1))
    return found


def lying(image, texture, low, high):
    """The picture as a flat slab on the ground, like a dropped item, with its top to the north."""
    parts = []
    for x0, y0, x1, y1 in rectangles(image):
        parts.append(box([x0, low, y0], [x1, high, y1], texture, "north south east west up",
                         up=[x0, y0, x1, y1], north=[x0, y0, x1, y0 + 1], south=[x0, y1 - 1, x1, y1],
                         west=[x0, y0, x0 + 1, y1], east=[x1 - 1, y0, x1, y1]))
        # Side pictures run along z; one column of the picture, turned on its side, gives the right colours.
        parts[-1]["faces"]["west"] |= {"uv": [x0, y0, x0 + 1, y1], "rotation": 90}
        parts[-1]["faces"]["east"] |= {"uv": [x1 - 1, y0, x1, y1], "rotation": 270}
    return parts


def half_turn(part):
    """The same part turned halfway round about the middle of the block."""
    (x0, y0, z0), (x1, y1, z1) = part["from"], part["to"]
    swap = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "up"}
    faces = {swap[f]: dict(facts) for f, facts in part["faces"].items()}
    faces["up"]["uv"] = [faces["up"]["uv"][i] for i in (2, 3, 0, 1)]
    return {"from": [16 - x1, y0, 16 - z1], "to": [16 - x0, y1, 16 - z0], "faces": faces}


def standing(image, texture, front, back, turn, scale=0.75):
    """The picture as an upright slab that faces north, its foot on the ground."""
    parts = []
    for x0, y0, x1, y1 in rectangles(image):
        a, b = 8 + (8 - x1) * scale, 8 + (8 - x0) * scale
        parts.append(box([a, (16 - y1) * scale, front], [b, (16 - y0) * scale, back], texture, ALL, turn,
                         north=[x0, y0, x1, y1], south=[x1, y0, x0, y1], up=[x0, y0, x1, y0 + 1], down=[x0, y1 - 1, x1, y1],
                         east=[x0, y0, x0 + 1, y1], west=[x1 - 1, y0, x1, y1]))
    return parts


def model(name, elements, particle, **pictures):
    write(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/block", "textures": {"particle": own(particle)} | {k: own(v) for k, v in pictures.items()},
        "elements": elements})


def turned(name, **more):
    return [{"model": own("block/" + name)} | more] + [{"model": own("block/" + name), "y": y} | more for y in (90, 180, 270)]


def blockstate(name, variants):
    write(ASSETS / f"blockstates/{name}.json", {"variants": variants})


TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}


def facing(name, y):
    return {"model": own("block/" + name)} | ({"y": y} if y else {})


def models():
    for name in ANEMONES:
        blades = []
        for turn in (45, -45):
            blades.append({"from": [0, 0, 8], "to": [16, 16, 8], "shade_direction_override": "up",
                           "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": turn},
                           "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#arms"} for f in ("north", "south")}})
        foot = box([5.5, 0, 5.5], [10.5, 5, 10.5], "#foot", "north south east west up", up=[0, 0, 6, 6],
                   **{f: [2, 11, 7, 16] for f in ("north", "south", "east", "west")})
        model(name, [foot, *blades], f"block/{name}", arms=f"block/{name}", foot=f"block/{name}_foot")
        model(name + "_shut", [
            box([5, 0, 5], [11, 3, 11], "#foot", "north south east west up", up=[0, 0, 6, 6],
                **{f: [1, 13, 7, 16] for f in ("north", "south", "east", "west")}),
            box([6, 3, 6], [10, 4.5, 10], "#foot", "north south east west up", up=[8, 0, 12, 4],
                **{f: [2, 9, 6, 10.5] for f in ("north", "south", "east", "west")})],
              f"block/{name}_foot", foot=f"block/{name}_foot")
        blockstate(name, {"open=true,waterlogged=true": turned(name), "open=false": turned(name + "_shut"),
                          "open=true,waterlogged=false": turned(name + "_shut")})
        data.item_model(name, "block/" + name)

    for name in STARFISH:
        image = textures["block/" + name]
        core = image.copy()
        for x in range(16):
            for y in range(16):
                if any(not (0 <= x + dx < 16 and 0 <= y + dy < 16 and image.getpixel((x + dx, y + dy))[3])
                       for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                    core.putpixel((x, y), (0, 0, 0, 0))
        parts = lying(image, "#star", 0, 0.8) + lying(core, "#star", 0.8, 1.5)
        model(name, parts, "block/" + name, star="block/" + name)
        # Tipped against a wall the model would hang with its point down.
        model(name + "_wall", [half_turn(part) for part in parts], "block/" + name, star="block/" + name)
        where = {"up": turned(name), "down": turned(name, x=180)}
        for side, y in TURNS.items():
            where[side] = {"model": own(f"block/{name}_wall"), "x": 90} | ({"y": y} if y else {})
        blockstate(name, {f"facing={side}": look for side, look in where.items()})
        data.item_model(name, "block/" + name)

    # The scallop lies a little smaller than its icon, domed in two steps.
    scallop = textures["block/scallop_shell"]
    small = [shrink(part, 0.62) for part in lying(scallop, "#shell", 0, 0.9)]
    inner = scallop.copy()
    ImageDraw.Draw(inner).rectangle((0, 0, 15, 15), outline=(0, 0, 0, 0), width=1)
    for x in range(16):
        for y in range(16):
            if math.hypot(x - 7.5, y - 7) > 5.2:
                inner.putpixel((x, y), (0, 0, 0, 0))
    small += [shrink(part, 0.62) for part in lying(inner, "#shell", 0.9, 1.7)]
    model("scallop_shell", small, "block/scallop_shell", shell="block/scallop_shell")
    blockstate("scallop_shell", {"": turned("scallop_shell")})
    data.item_model("scallop_shell", "block/scallop_shell")

    lip = [0, 12, 6, 16]
    model("conch_shell", [
        box([4, 0, 5], [9, 4.5, 11], "#skin"), box([2.5, 0, 6], [4, 3, 10], "#skin"),
        box([9, 0.5, 5.75], [11, 4, 10.25], "#skin"), box([11, 1, 6.5], [12.5, 3.25, 9.5], "#skin"),
        box([12.5, 1.5, 7.25], [13.75, 2.5, 8.75], "#skin"),
        box([3.5, 0, 4], [8, 2.5, 5], "#skin", "north east west up down", north=lip)],
          "block/conch_shell", skin="block/conch_shell")
    blockstate("conch_shell", {"": turned("conch_shell")})
    data.item_model("conch_shell", "item/conch_shell")

    clam_models()
    lamp_model(scallop)
    data.item_model("pearl", "item/pearl")


def shrink(part, by):
    for corner in ("from", "to"):
        x, y, z = part[corner]
        part[corner] = [round(8 + (x - 8) * by, 3), y, round(8 + (z - 8) * by, 3)]
    return part


def clam_models():
    # Seen from above both valves are fans: narrow at the hinge behind, broad in front, with a deeply folded lip.
    lower = [box([4, 0, 4], [12, 1, 13], "#shell"), box([1, 1, 3], [15, 3.5, 9.5], "#shell"),
             box([3, 1, 9.5], [13, 3.5, 14], "#shell"), box([5.5, 1, 14], [10.5, 4, 15], "#shell"),
             box([1.75, 3.5, 3], [14.25, 4.25, 9.5], "#mantle", "north south east west up"),
             box([3.75, 3.5, 9.5], [12.25, 4.25, 13.5], "#mantle", "east west south up")]
    lower += [box([a, 1.5, z], [b, 6.25, z + 1.75], "#shell") for a, b, z in ((0.5, 3.5, 2.5), (6.25, 9.75, 1), (12.5, 15.5, 2.5))]
    lower += [box([a, 1.5, 1.75], [b, 3.5, 3.5], "#shell") for a, b in ((3.5, 6.25), (9.75, 12.5))]

    def upper(turn):
        top = [box([1, 5.25, 3], [15, 7.5, 9.5], "#shell", ALL, turn), box([3, 5.25, 9.5], [13, 7.5, 14], "#shell", ALL, turn),
               box([3.5, 7.5, 4], [12.5, 9.25, 12], "#shell", "north south east west up", turn),
               box([1.75, 4.5, 3], [14.25, 5.25, 9.5], "#mantle", "north south east west down", turn),
               box([3.75, 4.5, 9.5], [12.25, 5.25, 13.5], "#mantle", "east west south down", turn)]
        top += [box([a, 3.5, 1.75], [b, 7.25, 3.5], "#shell", ALL, turn) for a, b in ((3.5, 6.25), (9.75, 12.5))]
        return top + [box([a, 6.25, z], [b, 8, z + 1.75], "#shell", ALL, turn) for a, b, z in ((0.5, 3.5, 2.5), (6.25, 9.75, 1), (12.5, 15.5, 2.5))]

    pictures = {"shell": "block/giant_clam", "mantle": "block/giant_clam_mantle"}
    ajar = ("x", 40, [8, 4.5, 14])
    gem = [box([6, 4.25, 6], [10, 8.25, 10], "#pearl", "north south east west up", **{f: [0, 0, 4, 4] for f in ALL.split()})]
    model("giant_clam", lower + upper(None), "block/giant_clam", **pictures)
    model("giant_clam_open", lower + upper(ajar), "block/giant_clam", **pictures)
    model("giant_clam_pearl", lower + upper(ajar) + gem, "block/giant_clam", **pictures, pearl="block/pearl")
    variants = {}
    for side, y in TURNS.items():
        variants[f"facing={side},open=false"] = facing("giant_clam", y)
        variants[f"facing={side},open=true,pearl=false"] = facing("giant_clam_open", y)
        variants[f"facing={side},open=true,pearl=true"] = facing("giant_clam_pearl", y)
    blockstate("giant_clam", variants)
    data.block_item_model("giant_clam", "giant_clam_open")


def lamp_model(scallop):
    gem = box([5.5, 1, 5.5], [10.5, 6, 10.5], "#pearl", ALL, **{f: [0, 0, 5, 5] for f in ALL.split()})
    gem["light_emission"] = 15
    bed = [shrink(part, 0.75) for part in lying(scallop.rotate(180), "#shell", 0, 1)]
    for part in bed:  # the picture was turned around, so its faces are too
        for face in part["faces"].values():
            u0, v0, u1, v1 = face["uv"]
            face["uv"] = [16 - u0, 16 - v0, 16 - u1, 16 - v1]
    model("pearl_lamp", bed + standing(scallop, "#shell", 12.5, 13.5, ("x", -22.5, [8, 0.5, 13])) + [gem],
          "block/scallop_shell", shell="block/scallop_shell", pearl="block/pearl_glow")
    blockstate("pearl_lamp", {f"facing={side}": facing("pearl_lamp", y) for side, y in TURNS.items()})
    data.block_item_model("pearl_lamp", "pearl_lamp")


# ---------------------------------------------------------------- drops, recipes, places, names

def drops():
    for name in (*ANEMONES, *STARFISH, "scallop_shell", "conch_shell", "pearl_lamp"):
        loot(name, pool(drop(own(name)), condition=INTACT))
    # No pearl: it lives and dies with the clam, so breaking one is never a way to get it.
    loot("giant_clam", pool(drop(own("giant_clam")), condition=INTACT))
    finds = (("minecraft:bone", 4), ("minecraft:prismarine_shard", 3), ("minecraft:prismarine_crystals", 3), ("minecraft:ink_sac", 2),
             ("minecraft:gold_nugget", 2), ("minecraft:nautilus_shell", 2), ("minecraft:emerald", 1), (own("pearl"), 1))
    write(DATA / "loot_table/archaeology/whale_fall.json", {
        "type": "minecraft:archaeology",
        "pools": [{"entries": [drop(item) | ({"weight": weight} if weight > 1 else {}) for item, weight in finds], "rolls": 1}],
        "random_sequence": own("archaeology/whale_fall")})


def recipes():
    recipe("pearl_lamp", {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"P": own("pearl"), "S": own("scallop_shell")},
                          "pattern": ["P", "S"], "result": {"id": own("pearl_lamp")}}, own("pearl"))
    recipe("bone_meal_from_seashell", {"type": "minecraft:crafting_shapeless", "category": "misc", "group": "bonemeal",
                                       "ingredients": ["#" + own("seashells")], "result": {"id": "minecraft:bone_meal"}}, "#" + own("seashells"))


SQUARE, IN_BIOME = {"type": "minecraft:in_square"}, {"type": "minecraft:biome"}
FLOOR = {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}


def one_in(chance):
    return {"type": "minecraft:rarity_filter", "chance": chance}


def count(times):
    return {"type": "minecraft:count", "count": times}


def placed(name, feature, *placement, biomes):
    write(DATA / f"worldgen/placed_feature/{name}.json", {"feature": own(feature), "placement": list(placement)})
    tag((data.NS, "worldgen/biome/grows/" + name), *biomes)


def bed(block_tag, headroom=False, beside=None):
    """In water, on one of those blocks, and if asked with another kind within two steps."""
    water = {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}
    rules = [water, {"type": "minecraft:matching_block_tag", "tag": block_tag, "offset": [0, -1, 0]}]
    if headroom:
        rules.append(water | {"offset": [0, 1, 0]})
    if beside:
        rules.append({"type": "minecraft:any_of", "predicates": [
            {"type": "minecraft:matching_block_tag", "tag": beside, "offset": [x, y, z]}
            for y in (0, -1) for x in (-2, 0, 2) for z in (-2, 0, 2) if x or z or y]})
    return {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": rules}}


def around(reach):
    return {"type": "minecraft:offset", "x": spread(reach), "y": 0, "z": spread(reach)}


def places():
    reef = ["minecraft:warm_ocean"]
    for name in ANEMONES:
        write(DATA / f"worldgen/feature/{name}.json", {"type": "minecraft:simple_block", "to_place": {
            "id": own(name), "properties": {"open": "true", "waterlogged": "true"}}})
        placed(name, name, SQUARE, count(24), around(5), FLOOR, IN_BIOME, bed("minecraft:coral_blocks"), biomes=reef)

    tag((data.NS, "block/starfish_cling_to"), "#minecraft:coral_blocks", "minecraft:sand", "minecraft:gravel", "minecraft:stone")
    write(DATA / "worldgen/feature/starfish.json", {
        "type": own("clinging"), "blocks": [own(name) for name in STARFISH], "on": "#" + own("starfish_cling_to"), "tries": 10})
    placed("starfish", "starfish", SQUARE, FLOOR, IN_BIOME, biomes=reef)

    tag((data.NS, "block/giant_clam_beds"), "#minecraft:coral_blocks", "minecraft:sand", "minecraft:gravel")
    looks = [{"data": {"id": own("giant_clam"), "properties": {"facing": side, "open": "false", "pearl": pearl, "waterlogged": "true"}},
              "weight": weight} for side in TURNS for pearl, weight in (("false", 4), ("true", 1))]
    write(DATA / "worldgen/feature/giant_clam.json", {
        "type": "minecraft:simple_block", "schedule_tick": True, "to_place": {"type": "minecraft:weighted", "entries": looks}})
    placed("giant_clam", "giant_clam", one_in(3), SQUARE, count(6), around(6), FLOOR, IN_BIOME,
           bed(own("giant_clam_beds"), headroom=True, beside="minecraft:coral_blocks"), biomes=reef)

    write(DATA / "worldgen/feature/tide_pool.json", {"type": own("tide_pool")})
    placed("tide_pool", "tide_pool", count(3), SQUARE, FLOOR, IN_BIOME, biomes=["minecraft:stony_shore"])
    write(DATA / "worldgen/feature/beach_tide_pool.json", {"type": own("tide_pool"), "sandy": True})
    placed("beach_tide_pool", "beach_tide_pool", one_in(12), SQUARE, FLOOR, IN_BIOME, biomes=["minecraft:beach"])

    write(DATA / "worldgen/feature/whale_fall.json", {"type": own("whale_fall"), "finds": own("archaeology/whale_fall")})
    placed("whale_fall", "whale_fall", one_in(150), SQUARE, FLOOR, IN_BIOME, biomes=["#minecraft:is_deep_ocean"])


def names():
    for name in (*ANEMONES, *STARFISH, "scallop_shell", "conch_shell", "giant_clam", "pearl_lamp"):
        data.lang[f"block.{data.NS}.{name}"] = data.title(name)
    data.lang[f"item.{data.NS}.pearl"] = "Pearl"
    tag((data.NS, "item/seashells"), own("scallop_shell"), own("conch_shell"))
    tag(("minecraft", "block/mineable/pickaxe"), own("giant_clam"))


# ---------------------------------------------------------------- pictures to judge by

SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}
CORNERS = {
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
}


def spin(p, rotation):
    if not rotation:
        return p
    o, a = rotation["origin"], math.radians(rotation["angle"])
    q = [p[i] - o[i] for i in range(3)]
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[rotation["axis"]]
    q[i], q[j] = q[i] * math.cos(a) - q[j] * math.sin(a), q[i] * math.sin(a) + q[j] * math.cos(a)
    return [q[k] + o[k] for k in range(3)]


def render(name, size=230, scale=10, yaw=205, pitch=30):
    made = json.loads((ASSETS / f"models/block/{name}.json").read_text())
    image, depth = Image.new("RGB", (size, size), (88, 130, 170)), {}
    cy, sy, cp, sp = (f(math.radians(v)) for v in (yaw, pitch) for f in (math.cos, math.sin))
    for element in made["elements"]:
        a, b = element["from"], element["to"]
        for face, facts in element["faces"].items():
            plain = {"up": [a[0], a[2], b[0], b[2]], "down": [a[0], 16 - b[2], b[0], 16 - a[2]],
                     "north": [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]], "south": [a[0], 16 - b[1], b[0], 16 - a[1]],
                     "west": [a[2], 16 - b[1], b[2], 16 - a[1]], "east": [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]]}[face]
            u0, v0, u1, v1 = facts.get("uv", plain)
            picture = Image.open(TEXTURES / (made["textures"][facts["texture"][1:]].split(":")[1] + ".png")).convert("RGBA")
            o, r, d = [spin([(a, b)[pick][k] for k, pick in enumerate(c)], element.get("rotation")) for c in CORNERS[face]]
            n = max(2, int(max(math.dist(o, r), math.dist(o, d)) * scale * 1.5))
            shade = 1.0 if "shade_direction_override" in element or "light_emission" in element else SHADE[face]
            for i in range(n):
                for j in range(n):
                    s, t = (i + 0.5) / n, (j + 0.5) / n
                    us, vs = {90: (t, 1 - s), 270: (1 - t, s)}.get(facts.get("rotation"), (s, t))
                    texel = picture.getpixel((min(15, int(min(u0, u1) + (us if u1 > u0 else 1 - us) * abs(u1 - u0))),
                                              min(15, int(min(v0, v1) + (vs if v1 > v0 else 1 - vs) * abs(v1 - v0)))))
                    if not texel[3]:
                        continue
                    x, y, z = [o[k] + (r[k] - o[k]) * s + (d[k] - o[k]) * t - (8, 5, 8)[k] for k in range(3)]
                    x, z = x * cy - z * sy, x * sy + z * cy
                    y, z = y * cp - z * sp, y * sp + z * cp
                    at = (int(size / 2 + x * scale), int(size / 2 - y * scale))
                    if 0 <= at[0] < size and 0 <= at[1] < size and z > depth.get(at, -99):
                        depth[at] = z
                        image.putpixel(at, tuple(int(c * shade) for c in texel[:3]))
    return image


def contact_sheet():
    flat = [*(f"block/{n}" for n in ANEMONES), *(f"block/{n}_foot" for n in ANEMONES), *(f"block/{n}" for n in STARFISH), "block/scallop_shell",
            "item/conch_shell", "block/conch_shell", "item/pearl", "block/pearl", "block/giant_clam", "block/giant_clam_mantle"]
    solid = ["pink_sea_anemone", "green_sea_anemone_shut", "orange_starfish_wall", "scallop_shell", "conch_shell", "giant_clam",
             "giant_clam_open", "giant_clam_pearl", "pearl_lamp"]
    sheet = Image.new("RGB", (8 * 170, 2 * 190 + 2 * 240), (120, 120, 120))
    for i, name in enumerate(flat):
        picture = textures[name].crop((0, 0, 16, 16)).resize((160, 160), Image.NEAREST)
        sheet.paste(picture, (i % 8 * 170, i // 8 * 170), picture)
    for i, name in enumerate(solid):
        sheet.paste(render(name), (i % 5 * 236, 380 + i // 5 * 236))
    # The arms of one anemone through its whole movement, at the right edge.
    strip = textures["block/pink_sea_anemone"]
    for frame in range(FRAMES):
        picture = strip.crop((0, 16 * frame, 16, 16 * frame + 16)).resize((80, 80), Image.NEAREST)
        sheet.paste(picture, (1190 + frame % 2 * 85, 390 + frame // 2 * 85), picture)
    sheet.save(HERE / "reef_contact_sheet.png")


if __name__ == "__main__":
    anemones()
    starfish()
    shells()
    clam()
    pearl()
    models()
    drops()
    recipes()
    places()
    names()
    data.write_tags()
    data.write_lang()
    contact_sheet()

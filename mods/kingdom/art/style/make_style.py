"""Draws the textures and writes the models, states, recipes, loot and tags of the building blocks.

Run: python make_style.py [resources folder]. Everything it writes belongs to the style blocks alone.
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE.parent.parent / "src/main/resources"
ASSETS = ROOT / "assets/vailor_kingdom"
DATA = ROOT / "data/vailor_kingdom"
NS = "vailor_kingdom:"

DAUBS = {"daub": (219, 208, 183), "ochre_daub": (208, 165, 98), "faded_red_daub": (171, 101, 82)}
TIMBERS = {"oak": (128, 98, 58), "spruce": (94, 66, 38), "dark_oak": (64, 45, 28)}
ROOFS = ["thatch", "dark_shingles", "weathered_shingles"]
SHINGLES = {"dark_shingles": (92, 64, 44), "weathered_shingles": (134, 128, 118)}
BRACES = ["rising", "falling", "cross", "upright"]


def shade(color, by):
    return tuple(max(0, min(255, int(c + by))) for c in color[:3]) + (255,)


def save(im, name):
    path = ASSETS / "textures/block" / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent="\t") + "\n", encoding="utf-8", newline="\n")


# ---- Textures

def daub(color):
    """Trowelled plaster: quiet, because a whole wall of it is seen at once. A few chips and bits of straw."""
    rng = random.Random(5)
    im = Image.new("RGBA", (16, 16))
    soft = [[rng.choice((-3, -1, 0, 1, 3)) for _ in range(4)] for _ in range(4)]
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade(color, soft[(y + x // 5) // 4 % 4][(x + y // 6) // 4 % 4] + rng.choice((-2, 0, 0, 0, 1))))
    for x, y, by in ((3, 4, -9), (4, 4, -6), (12, 10, -9), (13, 11, -6), (8, 14, -7), (7, 7, 7), (14, 3, 7)):
        im.putpixel((x, y), shade(color, by))
    return im


def grain(rng, wood, along, across, half):
    """Hewn timber: a light upper edge, a dark lower one, long streaks between."""
    if across == -half:
        return shade(wood, 14)
    if across == half:
        return shade(wood, -20)
    streak = math.sin(along * 0.45 + across * 2.1) * 5 + (7 if (along * 3 + across * 5) % 11 == 0 else 0)
    return shade(wood, streak + rng.randint(-3, 3))


def braced(plaster, wood, brace):
    im = plaster.copy()
    rng = random.Random(9)

    def slope(sign):
        for y in range(16):
            for x in range(16):
                across = (x - (15 - y)) if sign > 0 else (y - x)
                if abs(across) <= 2:
                    im.putpixel((x, y), grain(rng, wood, x, across, 2))
                elif across == 3:
                    r, g, b, _ = im.getpixel((x, y))
                    im.putpixel((x, y), shade((r, g, b), -24))
    if brace in ("falling", "cross"):
        slope(-1)
    if brace in ("rising", "cross"):
        slope(1)
    if brace == "cross":
        for x, y in ((7, 7), (8, 8)):
            im.putpixel((x, y), shade(wood, -34))
        for x, y in ((8, 7), (7, 8)):
            im.putpixel((x, y), shade(wood, 26))
    if brace == "upright":
        for y in range(16):
            for x in range(5, 11):
                across = x - 7 if x < 8 else x - 8
                edge = {5: 14, 10: -20}.get(x)
                im.putpixel((x, y), shade(wood, edge) if edge is not None else grain(rng, wood, y, across, 9))
            r, g, b, _ = im.getpixel((11, y))
            im.putpixel((11, y), shade((r, g, b), -24))
    return im


def timber(wood):
    rng = random.Random(3)
    im = Image.new("RGBA", (16, 16))
    tone = [rng.randint(-7, 7) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            knot = -16 if (x, y) in ((4, 5), (11, 12), (12, 12)) else 0
            im.putpixel((x, y), shade(wood, tone[x] + (5 if (y + x * 7) % 9 == 0 else 0) + knot + rng.randint(-2, 2)))
    return im


def thatch(top=False):
    """Two courses of straw to a block, so that each step of a stair is one course with a ragged end."""
    rng = random.Random(21)
    straw = (180, 149, 84)
    im = Image.new("RGBA", (16, 16))
    tone = [rng.choice((-22, -12, -4, 2, 8, 16)) for _ in range(16)]
    ends = [rng.choice((0, 0, 1, 1, 2)) for _ in range(32)]
    for y in range(16):
        for x in range(16):
            row = y % 8
            course = y // 8
            left = 7 - ends[x + 16 * course] - row
            by = tone[(x + course * 5) % 16] + rng.randint(-5, 5)
            by += {0: -26, 1: -10}.get(row, 2)
            if left < 0:
                by = -62 + rng.randint(-4, 4)
            elif left == 0:
                by += 20
            im.putpixel((x, y), shade(straw, by))
    return im.rotate(-90) if top else im


def shingles(color, top=False):
    """Four rows of split boards to a block, each half a board off from the next."""
    rng = random.Random(33)
    im = Image.new("RGBA", (16, 16))
    for row in range(4):
        cuts, x = [], (0, 2, 1, 3)[row]
        while x < 16:
            cuts.append(x)
            x += rng.choice((3, 4, 4, 5))
        board = [sum(c <= x for c in cuts) % len(cuts) for x in range(16)]
        tones = [rng.choice((-14, -6, 0, 6, 13)) for _ in cuts]
        for y in range(4):
            for x in range(16):
                by = tones[board[x]] + rng.randint(-3, 3) + (-20, 0, 5, 9)[y]
                if x in cuts:
                    by -= 22
                if y == 3 and tones[board[x]] < -10:
                    by = -36
                im.putpixel((x, row * 4 + y), shade(color, by))
    return im.rotate(-90) if top else im


def lead():
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            a, b = (x + y) % 8, (x - y) % 8
            if a == 0 or b == 0:
                im.putpixel((x, y), (66, 69, 76, 255) if not (a == 0 and b == 0) else (104, 108, 116, 255))
            else:
                pane = ((x + y) // 8 * 5 + (x - y) // 8 * 3) % 4
                im.putpixel((x, y), ((206, 222, 200), (190, 212, 208), (222, 224, 190), (198, 216, 196))[pane] + ((118,) if a + b == 6 else (84,)))
    return im


def shutter(wood, wide):
    """Upright boards, two ledges and an iron strap. The narrow leaf is the left half, the right half its mirror."""
    im = timber(wood)
    paint = im.load()
    boards = (0, 5, 10, 15) if wide else (0, 4, 7)
    for y in range(16):
        for x in range(16):
            at = x if wide or x < 8 else 15 - x
            r, g, b, _ = paint[x, y]
            by = 14
            if at in boards:
                by = -20 if at in (boards[0], boards[-1]) else -10
            if y in (0, 15):
                by = -22
            if y in (3, 4, 11, 12) and at not in (boards[0], boards[-1]):
                by = 26 if y in (3, 11) else 2
            paint[x, y] = shade((r, g, b), by)
            if y in (4, 12) and at <= (6 if wide else 4):
                paint[x, y] = (52, 54, 60, 255) if at else (82, 85, 92, 255)
    return im


def flowers(kind):
    """The upper half of the picture: heads and stems over the edge of the box."""
    rng = random.Random({"poppies": 2, "cornflowers": 4, "daisies": 6, "dandelions": 8}[kind])
    head, heart = {"poppies": ((206, 44, 34), (90, 22, 20)), "cornflowers": ((78, 112, 214), (52, 64, 150)),
                   "daisies": ((238, 238, 232), (232, 190, 52)), "dandelions": ((250, 212, 52), (222, 156, 30))}[kind]
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16 - rng.choice((2, 3, 4)), 16):
            im.putpixel((x, y), shade((74, 116, 44), rng.choice((-18, 0, 12))))
    for x in (1, 4, 7, 10, 13):
        top = 16 - rng.choice((6, 7, 8))
        for y in range(top + 1, 16):
            im.putpixel((x, y), shade((62, 102, 38), rng.randint(-8, 8)))
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            im.putpixel((x + dx, top + dy), shade(head, rng.choice((-16, 0, 10))))
        im.putpixel((x, top), heart + (255,))
    return im


def pot():
    rng = random.Random(14)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade((160, 88, 60), (-14 if y % 5 == 4 else 4) + rng.randint(-5, 5) - (y < 2) * 34 - abs(x - 8)))
    return im


def soot():
    rng = random.Random(15)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade((30, 26, 25), rng.randint(-6, 6)))
    return im


def textures():
    for name, color in DAUBS.items():
        plain = daub(color)
        save(plain, name)
        for wood, tone in TIMBERS.items():
            for brace in BRACES:
                save(braced(plain, tone, brace), f"{wood}_braced_{name}_{brace}")
    for wood, tone in TIMBERS.items():
        save(timber(tone), wood + "_timber")
        save(shutter(tone, False), wood + "_shutter")
        save(shutter(tone, True), wood + "_shutter_wide")
    save(thatch(), "thatch")
    save(thatch(True), "thatch_slope")
    for name, color in SHINGLES.items():
        save(shingles(color), name)
        save(shingles(color, True), name + "_slope")
    save(lead(), "leaded_glass")
    for kind in ("poppies", "cornflowers", "daisies", "dandelions"):
        save(flowers(kind), "flower_box_" + kind)
    save(pot(), "chimney_pot")
    save(soot(), "chimney_pot_soot")


# ---- Models and states

def model(name, value):
    write(ASSETS / f"models/block/{name}.json", value)


def item(name, points_to=None):
    write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": NS + (points_to or "block/" + name)}})


def states(name, value):
    write(ASSETS / f"blockstates/{name}.json", value)


def element(low, high, textures, rotation=None, skip=(), uv=None):
    """uv is worked out from where the element is, unless given for a face."""
    x0, y0, z0 = low
    x1, y1, z1 = high
    auto = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
            "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    faces = {}
    for face, box in auto.items():
        if face in skip:
            continue
        box = (uv or {}).get(face, box)
        faces[face] = {"uv": [max(0, min(16, v)) for v in box], "texture": textures if isinstance(textures, str) else textures.get(face, textures["all"])}
    out = {"from": list(low), "to": list(high), "faces": faces}
    if rotation:
        out["rotation"] = rotation
    return out


YAW = {"north": 0, "east": 90, "south": 180, "west": 270}


def turned(name, **more):
    return {**{"model": NS + "block/" + name}, **{k: v for k, v in more.items() if v}}


def walls():
    for name in DAUBS:
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": NS + "block/" + name}})
        states(name, {"variants": {"": turned(name)}})
        item(name)
        for wood in TIMBERS:
            full = f"{wood}_braced_{name}"
            variants = {}
            for brace in BRACES:
                cube = element((0, 0, 0), (16, 16, 16), {"all": "#daub", "north": "#brace", "south": "#brace"}, uv={"north": [16, 0, 0, 16]})
                for face, f in cube["faces"].items():
                    f["cullface"] = face
                model(f"{full}_{brace}", {"parent": "minecraft:block/block", "textures": {
                    "particle": NS + "block/" + name, "daub": NS + "block/" + name, "brace": NS + f"block/{full}_{brace}"}, "elements": [cube]})
                for axis, y in (("z", 0), ("x", 90)):
                    variants[f"axis={axis},brace={brace}"] = turned(f"{full}_{brace}", y=y)
            states(full, {"variants": variants})
            item(full, f"block/{full}_rising")


def roofs():
    for name in ROOFS:
        side, slope = NS + "block/" + name, NS + f"block/{name}_slope"
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": side}})
        states(name, {"variants": {"": turned(name)}})
        item(name)
        # The steps must run down the slope whichever way the stair faces, so these turn with it (no uvlock).
        faces = {"bottom": side, "top": slope, "side": side}
        for shape, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
            model(f"{name}_stairs{shape}", {"parent": "minecraft:block/" + parent, "textures": faces})
        variants = {}
        for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
            for half in ("bottom", "top"):
                for shape, part, bottom, top in (("straight", "", 0, 0), ("inner_right", "_inner", 0, 90), ("inner_left", "_inner", 270, 0),
                                                 ("outer_right", "_outer", 0, 90), ("outer_left", "_outer", 270, 0)):
                    variants[f"facing={facing},half={half},shape={shape}"] = turned(
                        f"{name}_stairs{part}", x=180 if half == "top" else 0, y=(y + (top if half == "top" else bottom)) % 360)
        states(name + "_stairs", {"variants": variants})
        item(name + "_stairs")
        for kind, parent in (("", "slab"), ("_top", "slab_top")):
            model(f"{name}_slab{kind}", {"parent": "minecraft:block/" + parent, "textures": {**faces, "top": side}})
        states(name + "_slab", {"variants": {"type=bottom": turned(name + "_slab"), "type=top": turned(name + "_slab_top"), "type=double": turned(name)}})
        item(name + "_slab")


def details():
    clear = {"force_translucent": True, "sprite": NS + "block/leaded_glass"}
    edge = NS + "block/chimney_pot_soot"
    for part in ("post", "side", "side_alt", "noside", "noside_alt"):
        model("leaded_glass_pane_" + part, {"parent": "minecraft:block/template_glass_pane_" + part, "textures": {"pane": clear, "edge": edge}})
    parts = [{"apply": turned("leaded_glass_pane_post")}]
    for side, name, y in (("north", "side", 0), ("east", "side", 90), ("south", "side_alt", 0), ("west", "side_alt", 90)):
        parts.append({"apply": turned("leaded_glass_pane_" + name, y=y), "when": {side: "true"}})
    for side, name, y in (("north", "noside", 0), ("east", "noside_alt", 0), ("south", "noside_alt", 90), ("west", "noside", 270)):
        parts.append({"apply": turned("leaded_glass_pane_" + name, y=y), "when": {side: "false"}})
    states("leaded_glass_pane", {"multipart": parts})
    write(ASSETS / "models/item/leaded_glass_pane.json", {"parent": "minecraft:item/generated", "textures": {"layer0": clear}})
    item("leaded_glass_pane", "item/leaded_glass_pane")

    for wood in TIMBERS:
        # Models face north: the wall is behind them, to the south.
        name = wood + "_shutter"
        tex = {"particle": NS + f"block/{wood}_timber", "leaf": NS + f"block/{name}", "wide": NS + f"block/{name}_wide", "edge": NS + f"block/{wood}_timber"}

        def leaf(x, wide, mirrored):
            size = 16 if wide else 8
            u = [0, 0, size, 16]
            front = u[2:3] + [0, 0, 16] if mirrored else u
            back = u if mirrored else u[2:3] + [0, 0, 16]
            face = "#wide" if wide else "#leaf"
            return element((x, 0, 14.25), (x + size, 16, 15.75), {"all": "#edge", "north": face, "south": face},
                           uv={"north": front, "south": back, "up": [0, 0, size, 1.5], "down": [0, 0, size, 1.5], "east": [0, 0, 1.5, 16], "west": [0, 0, 1.5, 16]})
        # The hinge of a leaf is at its outer edge when shut and at its inner edge when folded back. North sees +x on the left.
        shapes = {"single_shut": [leaf(8, False, False), leaf(0, False, True)], "single_open": [leaf(16, False, True), leaf(-8, False, False)],
                  "left_shut": [leaf(0, True, False)], "left_open": [leaf(16, True, True)],
                  "right_shut": [leaf(0, True, True)], "right_open": [leaf(-16, True, False)]}
        variants = {}
        for shape, elements in shapes.items():
            model(f"{name}_{shape}", {"parent": "minecraft:block/block", "textures": tex, "elements": elements})
        for facing, y in YAW.items():
            for leaves in ("single", "left", "right"):
                for open_ in (True, False):
                    variants[f"facing={facing},leaves={leaves},open={str(open_).lower()}"] = turned(f"{name}_{leaves}_{'open' if open_ else 'shut'}", y=y)
        states(name, {"variants": variants})
        item(name, f"block/{name}_single_shut")

        name = wood + "_bracket"
        beam = "#wood"
        lie = {"uv": [0, 0, 4, 16], "rotation": 90}
        slant = element((6.25, 1.2, 6.2), (9.75, 17.4, 9.2), beam, {"origin": [8, 9.3, 7.7], "axis": "x", "angle": -45}, skip=("up", "down"))
        parts_ = [element((6, 0, 13), (10, 16, 16), beam, skip=("south",)), element((6, 13, 0), (10, 16, 13), beam, skip=("south",)), slant]
        for face in ("east", "west", "up", "down"):
            parts_[1]["faces"][face]["uv"] = [0, 0, 3, 13] if face in ("east", "west") else [0, 0, 4, 13]
        for face in ("east", "west"):
            parts_[1]["faces"][face]["rotation"] = 90
        model(name, {"parent": "minecraft:block/block", "textures": {"particle": NS + f"block/{wood}_timber", "wood": NS + f"block/{wood}_timber"}, "elements": parts_})
        states(name, {"variants": {f"facing={f}": turned(name, y=y) for f, y in YAW.items()}})
        item(name)

    box = {"particle": NS + "block/spruce_timber", "wood": NS + "block/spruce_timber", "soil": "minecraft:block/dirt"}
    wood_uv = {"north": [0, 0, 7, 16], "south": [0, 0, 7, 16]}
    front = element((1, 8, 9), (15, 14, 10), "#wood")
    back = element((1, 8, 15), (15, 14, 16), "#wood")
    ends = [element((x, 8, 10), (x + 1, 14, 15), "#wood", skip=("north", "south")) for x in (1, 14)]
    trough = [front, back, *ends, element((2, 8, 10), (14, 13, 15), {"all": "#wood", "up": "#soil"}, skip=("north", "south", "east", "west"))]
    trough += [element((x, 6, 11), (x + 2, 8, 16), "#wood", skip=("up", "south")) for x in (3, 11)]
    for part in (front, back):
        for face in ("north", "south"):
            part["faces"][face]["uv"] = [2, 1, 8, 15]
            part["faces"][face]["rotation"] = 90
    for kind in ("empty", "poppies", "cornflowers", "daisies", "dandelions"):
        rows = []
        if kind != "empty":
            for z, flip in ((11.3, False), (13.8, True)):
                rows.append({"from": [0, 13, z], "to": [16, 29, z], "shade": False, "faces": {
                    f: {"uv": [16, 0, 0, 16] if (f == "north") != flip else [0, 0, 16, 16], "texture": "#plants"} for f in ("north", "south")}})
        model("flower_box_" + kind, {"parent": "minecraft:block/block", "textures": {**box, **({"plants": NS + "block/flower_box_" + kind} if rows else {})},
                                     "elements": trough + rows})
    states("flower_box", {"variants": {f"facing={f},plants={k}": turned("flower_box_" + k, y=y) for f, y in YAW.items()
                                       for k in ("empty", "poppies", "cornflowers", "daisies", "dandelions")}})
    item("flower_box", "block/flower_box_empty")

    clay = {"all": "#clay"}
    model("chimney_pot", {"parent": "minecraft:block/block", "textures": {"particle": NS + "block/chimney_pot", "clay": NS + "block/chimney_pot", "soot": NS + "block/chimney_pot_soot"},
                          "elements": [element((3, 0, 3), (13, 2, 13), clay), element((4, 2, 4), (12, 11, 12), clay, skip=("down",)),
                                       element((3, 11, 3), (13, 14, 13), {"all": "#clay"}), element((5, 14, 5), (11, 14.02, 11), {"all": "#soot"}, skip=("down", "north", "south", "east", "west")),
                                       ]})
    states("chimney_pot", {"variants": {"": turned("chimney_pot")}})
    item("chimney_pot")


# ---- Recipes, loot, tags

def recipe(name, value, unlocked_by, result, count):
    write(DATA / f"recipe/{name}.json", {**value, "result": {"id": NS + result, **({"count": count} if count > 1 else {})}})
    write(DATA / f"advancement/recipes/building/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {"has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": NS + name}},
                     "has_material": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlocked_by}]}}},
        "requirements": [["has_the_recipe", "has_material"]], "rewards": {"recipes": [NS + name]}})


def shaped(name, count, pattern, key, unlocked_by, group=None):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": "building", **({"group": group} if group else {}), "pattern": pattern, "key": key}, unlocked_by, name, count)


def shapeless(name, count, needs, unlocked_by, group=None):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": "building", **({"group": group} if group else {}), "ingredients": needs}, unlocked_by, name, count)


def every_block():
    names = list(DAUBS) + [f"{w}_braced_{d}" for d in DAUBS for w in TIMBERS]
    for roof in ROOFS:
        names += [roof, roof + "_stairs", roof + "_slab"]
    for wood in TIMBERS:
        names += [wood + "_shutter", wood + "_bracket"]
    return names + ["leaded_glass_pane", "flower_box", "chimney_pot"]


def data():
    shaped("daub", 16, ["CSC", "SWS", "CSC"], {"C": "minecraft:clay_ball", "S": "#minecraft:sand", "W": "minecraft:wheat"}, "minecraft:clay_ball")
    for name, dye in (("ochre_daub", "yellow"), ("faded_red_daub", "red")):
        shaped(name, 8, ["DDD", "D#D", "DDD"], {"D": NS + "daub", "#": f"minecraft:{dye}_dye"}, NS + "daub")
    for name in DAUBS:
        for wood in TIMBERS:
            shaped(f"{wood}_braced_{name}", 8, ["DDD", "DLD", "DDD"], {"D": NS + name, "L": f"#minecraft:{wood}_logs"}, NS + name, "braced_" + name)
    shaped("thatch", 6, ["WWW", "SSS"], {"W": "minecraft:wheat", "S": "minecraft:stick"}, "minecraft:wheat")
    shaped("dark_shingles", 6, ["SSS", "SSS"], {"S": ["minecraft:spruce_slab", "minecraft:dark_oak_slab", "minecraft:mangrove_slab"]}, "#minecraft:wooden_slabs")
    shaped("weathered_shingles", 6, ["SSS", "SSS"], {"S": ["minecraft:oak_slab", "minecraft:birch_slab", "minecraft:pale_oak_slab", "minecraft:acacia_slab", "minecraft:jungle_slab", "minecraft:poplar_slab"]},
           "#minecraft:wooden_slabs")
    for roof in ROOFS:
        shaped(roof + "_stairs", 4, ["#  ", "## ", "###"], {"#": NS + roof}, NS + roof)
        shaped(roof + "_slab", 6, ["###"], {"#": NS + roof}, NS + roof)
    for wood in TIMBERS:
        shaped(wood + "_shutter", 4, ["P P", "PIP", "P P"], {"P": f"minecraft:{wood}_planks", "I": "minecraft:iron_nugget"}, f"minecraft:{wood}_planks", "shutters")
        shaped(wood + "_bracket", 4, ["PP", "P "], {"P": f"minecraft:{wood}_planks"}, f"minecraft:{wood}_planks", "brackets")
    shaped("leaded_glass_pane", 16, ["GNG", "NGN", "GNG"], {"G": "minecraft:glass_pane", "N": "minecraft:iron_nugget"}, "minecraft:glass_pane")
    shaped("flower_box", 2, ["SDS", "SSS"], {"S": "#minecraft:wooden_slabs", "D": "minecraft:dirt"}, "#minecraft:wooden_slabs")
    shaped("chimney_pot", 2, ["B B", "BBB"], {"B": "minecraft:brick"}, "minecraft:brick")

    whole = {"condition": "minecraft:survives_explosion"}
    for name in every_block():
        entry = {"type": "minecraft:item", "name": NS + name}
        pools = [{"rolls": 1, "condition": whole, "entries": [entry]}]
        if name.endswith("_slab"):
            entry["modifier"] = [{"type": "minecraft:set_count", "count": 2, "condition": {"type": "minecraft:match_block", "blocks": NS + name, "state": {"type": "double"}}},
                                 {"type": "minecraft:explosion_decay"}]
            pools = [{"rolls": 1, "entries": [entry]}]
        if name == "flower_box":
            for kind, flower in FLOWERS.items():
                pools.append({"rolls": 1, "condition": {"type": "minecraft:all_of", "terms": [whole_typed(), {"type": "minecraft:match_block", "blocks": NS + name, "state": {"plants": kind}}]},
                              "entries": [{"type": "minecraft:item", "name": "minecraft:" + flower}]})
        for pool in pools:
            if pool.get("condition") is whole:
                pool["condition"] = whole_typed()
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": pools})


FLOWERS = {"poppies": "poppy", "cornflowers": "cornflower", "daisies": "oxeye_daisy", "dandelions": "dandelion"}


def whole_typed():
    return {"type": "minecraft:survives_explosion"}


def tags():
    """The lines the shared tag files need. Printed, not written: other blocks live in those files too."""
    wood = [f"{w}_{p}" for w in TIMBERS for p in ("shutter", "bracket")] + ["flower_box"] + [r + s for r in SHINGLES for s in ("", "_stairs", "_slab")]
    braced_ = [f"{w}_braced_{d}" for d in DAUBS for w in TIMBERS]
    straw = ["thatch", "thatch_stairs", "thatch_slab"]
    return {"minecraft:block/mineable/axe": wood + braced_, "minecraft:block/mineable/shovel": list(DAUBS), "minecraft:block/mineable/hoe": straw,
            "minecraft:block/mineable/pickaxe": ["chimney_pot"], "minecraft:block/stairs": [r + "_stairs" for r in ROOFS], "minecraft:block/slabs": [r + "_slab" for r in ROOFS],
            "minecraft:item/stairs": [r + "_stairs" for r in ROOFS], "minecraft:item/slabs": [r + "_slab" for r in ROOFS]}


def write_tags():
    """Only the tag files that no other block of this mod is in. The two others are added to by hand, see tags()."""
    for tag, values in tags().items():
        folder, name = tag.split(":")[1].split("/", 1)
        if name not in ("mineable/axe", "mineable/pickaxe"):
            write(ROOT / f"data/minecraft/tags/{folder}/{name}.json", {"values": [NS + v for v in values]})


def names():
    words = {n: n.replace("_", " ").title() for n in every_block()}
    for d in DAUBS:
        for w in TIMBERS:
            words[f"{w}_braced_{d}"] = f"{w} Braced {d}".replace("_", " ").title()
    return words


if __name__ == "__main__":
    textures()
    walls()
    roofs()
    details()
    data()
    write_tags()

"""Draws pages of the book as the screen lays them out, without starting the game.

    python preview.py out.png [--narrow] address [address]     one picture; two addresses are the open pair
Takes places and words from the real Layout class. Items and recipes are drawn from the mods' own files; a creature is
cut out of its own mod's preview, so its size and turn are only close to the game's. Needs numpy, Pillow and a JDK 25.
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile
from functools import lru_cache
from math import cos, radians, sin
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ART = Path(__file__).parent
MODS = ART.parents[1]
ROOT = MODS.parent
RES = Path(os.environ.get("GUIDE_RESOURCES", ART.parent / "src/main/resources"))
GAME = ROOT / ".mc-sources/minecraft-client/assets/minecraft"
WORK = Path(tempfile.gettempdir()) / "vailor-guide-preview"
CLASSPATH = Path(tempfile.gettempdir()) / "vailor-household-preview/classpath.txt"
S = 5
PAGE_W, PAGE_H = 148, 196
STATIONS = {"minecraft:crafting_shaped": "minecraft:crafting_table", "minecraft:crafting_shapeless": "minecraft:crafting_table",
            "minecraft:smelting": "minecraft:furnace"}


def leaves():
    jdk = sorted((Path.home() / ".jdks").glob("jdk-25*"))[-1] / "bin"
    WORK.mkdir(exist_ok=True)
    src = ART.parent / "src"
    sources = [*src.glob("main/java/com/vailor/guide/domain/*.java"), src / "main/java/com/vailor/guide/infrastructure/ChapterFiles.java",
               src / "client/java/com/vailor/guide/client/Layout.java", src / "client/java/com/vailor/guide/client/View.java", src / "test/java/com/vailor/guide/client/GlyphWidths.java", ART / "BookDump.java"]
    path = CLASSPATH.read_text()
    subprocess.run([str(jdk / "javac"), "-proc:none", "-nowarn", "-cp", path, "-d", str(WORK / "classes"), *map(str, sources)], check=True)
    out = WORK / "leaves.json"
    subprocess.run([str(jdk / "java"), "-cp", f"{WORK / 'classes'}{os.pathsep}{path}", "com.vailor.guide.client.BookDump", str(RES),
                    str(GAME / "textures/font/ascii.png"), str(out)], cwd=WORK, check=True)
    return json.loads(out.read_text(encoding="utf8"))


def asset(kind, name, end):
    space, path = name.split(":") if ":" in name else ("minecraft", name)
    base = [GAME, ROOT / ".mc-sources/vanilla-assets/assets/minecraft"] if space == "minecraft" else [
        MODS / space.removeprefix("vailor_") / "src/main/resources/assets" / space]
    return next((b / kind / (path + end) for b in base if (b / kind / (path + end)).exists()), None)


def model(name):
    got = {"textures": {}}
    while name and not name.startswith(("builtin/", "minecraft:builtin/")):
        if name.split(":")[-1] in ("item/generated", "item/handheld"):
            got["flat"] = True
            break
        data = json.loads(asset("models", name, ".json").read_text(encoding="utf8"))
        got["textures"] = {**data.get("textures", {}), **got["textures"]}
        got.setdefault("elements", data["elements"]) if "elements" in data else None
        name = data.get("parent")
    return got


@lru_cache(None)
def texture(name):
    im = Image.open(asset("textures", name, ".png")).convert("RGBA")
    return im.crop((0, 0, im.width, im.width)) if im.height > im.width else im


def find_model(node):
    if isinstance(node, dict):
        if isinstance(node.get("model"), str):
            return node["model"], node.get("tints")
        for key in ("fallback", "on_false", "model", "cases", "entries", "models"):
            if key in node and (found := find_model(node[key])):
                return found
    if isinstance(node, list):
        for part in node:
            if found := find_model(part):
                return found
    return None


@lru_cache(None)
def icon(item, size):
    top = json.loads(asset("items", item, ".json").read_text())["model"]
    if top["type"].endswith("composite"):
        m = {"textures": {}, "elements": []}
        for i, part in enumerate(top["models"]):
            one = model(find_model(part)[0])
            m["textures"] |= {f"{i}{k}": f"#{i}{v[1:]}" if isinstance(v, str) and v.startswith("#") else v for k, v in one["textures"].items()}
            m["elements"] += [{**e, "faces": {s: {**f, "texture": f"#{i}" + f["texture"].lstrip("#")} for s, f in e["faces"].items()}} for e in one["elements"]]
    else:
        # What the game draws by hand, such as a chest, is a plain box here.
        m = model((find_model(top) or ["minecraft:block/barrel"])[0])

    def pick(ref):
        while isinstance(ref, dict) or ref.startswith("#"):
            ref = ref["sprite"] if isinstance(ref, dict) else m["textures"][ref[1:]]
        return texture(ref)
    if m.get("flat"):
        out = Image.new("RGBA", (size, size))
        for i in range(4):
            if f"layer{i}" in m["textures"]:
                out.alpha_composite(pick(m["textures"][f"layer{i}"]).resize((size, size), Image.NEAREST))
        return out
    big = size * 2
    shot, depth = np.zeros((big, big, 4), np.uint8), np.full((big, big), 1e9)
    a, b = radians(225), radians(30)
    for e in m["elements"]:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        for side, f in e["faces"].items():
            if side not in ("up", "north", "east", "west", "south"):
                continue
            im = np.array(pick("#" + f["texture"].lstrip("#")))
            n = 90
            u, v = np.meshgrid((np.arange(n) + .5) / n, (np.arange(n) + .5) / n)
            flat = {"up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
                    "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}[side]
            uv = f.get("uv", flat)
            tx = np.clip(((uv[0] + (uv[2] - uv[0]) * u) / 16 * im.shape[1]).astype(int), 0, im.shape[1] - 1)
            ty = np.clip(((uv[1] + (uv[3] - uv[1]) * v) / 16 * im.shape[0]).astype(int), 0, im.shape[0] - 1)
            px = {"up": x0 + (x1 - x0) * u, "north": x1 - (x1 - x0) * u, "south": x0 + (x1 - x0) * u, "west": np.full_like(u, x0), "east": np.full_like(u, x1)}[side]
            pz = {"up": z0 + (z1 - z0) * v, "north": np.full_like(u, z0), "south": np.full_like(u, z1), "west": z0 + (z1 - z0) * u, "east": z1 - (z1 - z0) * u}[side]
            py = np.full_like(u, y1) if side == "up" else y1 - (y1 - y0) * v
            x, y, z = px - 8, py - 8, pz - 8
            rx, rz = x * cos(a) + z * sin(a), -x * sin(a) + z * cos(a)
            sy, sz = y * cos(b) - rz * sin(b), y * sin(b) + rz * cos(b)
            k = big * .625 / 16
            ix, iy = (big / 2 + rx * k).astype(int), (big / 2 - sy * k).astype(int)
            colour = im[ty, tx].astype(float)
            colour[..., :3] *= {"up": 1, "north": .8, "south": .8, "west": .6, "east": .6}[side]
            ok = (ix >= 0) & (iy >= 0) & (ix < big) & (iy < big) & (colour[..., 3] > 20)
            for X, Y, Z, C in zip(ix[ok], iy[ok], -sz[ok], colour[ok]):
                if Z < depth[Y, X]:
                    depth[Y, X] = Z
                    shot[Y, X] = C
    return Image.fromarray(shot).resize((size, size), Image.BOX)


# How Machina's own renderer stands up the parts that turn: model, and the way its top points.
FACES = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
CORNERS = {"up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)),
           "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
           "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1))}


def turned(axis, degrees):
    c, s = cos(radians(degrees)), sin(radians(degrees))
    return np.array({"x": ((1, 0, 0), (0, c, -s), (0, s, c)), "y": ((c, 0, s), (0, 1, 0), (-s, 0, c)), "z": ((c, -s, 0), (s, c, 0), (0, 0, 1))}[axis])


def standing(out):
    return {"up": np.eye(3), "down": turned("x", 180), "east": turned("z", -90), "west": turned("z", 90),
            "south": turned("x", 90), "north": turned("x", -90)}[out]


def models(state):
    """Every model a block is drawn with, and how it is turned."""
    name, _, props = state.rstrip("]").partition("[")
    props = dict(p.split("=") for p in props.split(",") if p)
    if name == "minecraft:water":
        return
    data = json.loads(asset("blockstates", name, ".json").read_text(encoding="utf8"))
    for wanted, variant in data["variants"].items():
        want = dict(w.split("=") for w in wanted.split(",") if w)
        if all(props.get(k, {"snowy": "false", "axis": "y", "type": "bottom"}.get(k)) == v for k, v in want.items()):
            variant = variant[0] if isinstance(variant, list) else variant
            yield variant["model"], turned("y", -variant.get("y", 0)) @ turned("x", -variant.get("x", 0))
            break
    positive = {"x": "east", "y": "up", "z": "south"}.get(props.get("axis"))
    moving = {"shaft": [("shaft", positive)], "small_gear": [("shaft", positive), ("small_wheel", positive)],
              "large_gear": [("shaft", positive), ("large_wheel", positive)], "hand_crank": [("crank", props.get("facing"))],
              "water_wheel": [("water_wheel", positive)], "mill_hub": [("mill_hub", props.get("facing"))], "millstone": [("runner_stone", "up")],
              "corner_gearbox": [("half_shaft", side) for side in props.get("bend", "").split("_") if side]}
    if name.startswith("vailor_machina:"):
        for part, out in moving.get(name.split(":")[1], []):
            yield "vailor_machina:block/moving/" + part, standing(out)


def scene(canvas, x, y, at):
    """What PlanPicture draws, worked out again point by point."""
    view, wide, high = at["view"], at["width"] * S, at["height"] * S
    look = turned("x", view["pitch"]) @ turned("y", view["yaw"])
    middle = np.array((view["east"], view["up"], view["south"]))
    scale, places, colours = view["scale"] * S, [], []
    standing_there = {(b["east"], b["up"], b["south"]) for b in at["blocks"]}
    dots = int(scale * 1.7) + 2

    def face(corners, uv, im, turn, block, bright):
        corners = (np.array(corners, float) - 0.5) @ turn.T
        normal = np.cross(corners[1] - corners[0], corners[3] - corners[0])
        size = np.linalg.norm(corners[1] - corners[0]), np.linalg.norm(corners[3] - corners[0])
        across, down = (max(2, int(dots * s)) for s in size)
        u, v = np.meshgrid((np.arange(across) + .5) / across, (np.arange(down) + .5) / down)
        points = corners[0] + u[..., None] * (corners[1] - corners[0]) + v[..., None] * (corners[3] - corners[0])
        points = points + 0.5 + np.array((block["east"], block["up"], block["south"])) - middle
        tx = np.clip(((uv[0] + (uv[2] - uv[0]) * u) / 16 * im.shape[1]).astype(int), 0, im.shape[1] - 1)
        ty = np.clip(((uv[1] + (uv[3] - uv[1]) * v) / 16 * im.shape[0]).astype(int), 0, im.shape[0] - 1)
        colour = im[ty, tx].astype(float)
        normal = np.abs(normal / (np.linalg.norm(normal) or 1))
        colour[..., :3] *= (normal * (.65, 1, .85)).sum() * bright
        keep = colour[..., 3] > 20
        places.append((points @ look.T)[keep])
        colours.append(np.clip(colour[keep], 0, 255))

    for block in at["blocks"]:
        bright = 1 if block["fresh"] else .72
        here = (block["east"], block["up"], block["south"])
        if block["state"].startswith("minecraft:water"):
            water = np.array(texture("minecraft:block/water_still").convert("RGBA")).astype(float) * (.25, .46, .9, 0) * 1.3 + (0, 0, 0, 255)
            for side in ("up", "south", "west"):
                step = tuple(a + b for a, b in zip(here, FACES[side]))
                if step not in standing_there:
                    face([(a, b * .875, c) for a, b, c in CORNERS[side]], (0, 0, 16, 16), water, np.eye(3), block, bright)
            continue
        for name, turn in models(block["state"]):
            m = model(name)
            for e in m.get("elements", ()):
                low, up = np.array(e["from"]) / 16, np.array(e["to"]) / 16
                for side, f in e["faces"].items():
                    ref = "#" + f["texture"].lstrip("#")
                    while isinstance(ref, dict) or ref.startswith("#"):
                        ref = ref["sprite"] if isinstance(ref, dict) else m["textures"][ref[1:]]
                    im = np.array(texture(ref)).astype(float)
                    if "tintindex" in f:
                        im = im * (.57, .74, .35, 1)
                    corners = [low + np.array(c) * (up - low) for c in CORNERS[side]]
                    if "rotation" in e and "angle" in e["rotation"]:
                        about = np.array(e["rotation"]["origin"]) / 16
                        spin = turned(e["rotation"]["axis"], e["rotation"]["angle"])
                        corners = [about + spin @ (c - about) for c in corners]
                    x0, y0, z0, x1, y1, z1 = *low * 16, *up * 16
                    flat = {"up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
                            "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}[side]
                    face(corners, f.get("uv", flat), im, turn, block, bright)
    points, shades = np.concatenate(places), np.concatenate(colours).astype(np.uint8)
    ix, iy = (wide / 2 + points[:, 0] * scale).astype(int), (high / 2 - points[:, 1] * scale).astype(int)
    ok = (ix >= 0) & (iy >= 0) & (ix < wide) & (iy < high)
    order = np.argsort(points[ok][:, 2])
    shot = np.zeros((high, wide, 4), np.uint8)
    shot[iy[ok][order], ix[ok][order]] = shades[ok][order]
    put(canvas, Image.fromarray(shot), x, y)


LETTERS = Image.open(GAME / "textures/font/ascii.png").convert("RGBA")


def letters(canvas, x, y, text, colour, bold=False, underlined=False):
    start = x
    for c in text:
        o = ord(c)
        if c == " ":
            x += 4 + bold
            continue
        cell = LETTERS.crop((o % 16 * 8, o // 16 * 8, o % 16 * 8 + 8, o // 16 * 8 + 8)).getchannel("A")
        ink = cell.getbbox()[2]
        big = cell.resize((8 * S, 8 * S), Image.NEAREST)
        for shift in (0, 1) if bold else (0,):
            canvas.paste(colour, (int((x + shift) * S), int(y * S)), big)
        x += ink + 1 + bold
    if underlined:
        ImageDraw.Draw(canvas).rectangle((start * S, (y + 8) * S, x * S - 1, (y + 9) * S - 1), colour)
    return x


def width(text):
    return sum(4 if c == " " else LETTERS.crop((ord(c) % 16 * 8, ord(c) // 16 * 8, ord(c) % 16 * 8 + 8, ord(c) // 16 * 8 + 8)).getchannel("A").getbbox()[2] + 1 for c in text)


def put(canvas, im, x, y):
    canvas.alpha_composite(im, (int(x * S), int(y * S)))


def rgb(n):
    n &= 0xFFFFFF
    return (n >> 16, n >> 8 & 255, n & 255, 255)


SHEET = Image.open(RES / "assets/vailor_guide/textures/gui/guide.png").convert("RGBA")


def gui(canvas, x, y, u, v, w, h):
    put(canvas, SHEET.crop((u, v, u + w, v + h)).resize((w * S, h * S), Image.NEAREST), x, y)


@lru_cache(None)
def tag(name):
    space, path = name.split(":")
    for base in [ROOT / ".mc-sources/minecraft/data" / space, ROOT / ".mc-sources/vanilla-data/data" / space, *[m / "src/main/resources/data" / space for m in MODS.iterdir()]]:
        file = base / "tags/item" / (path + ".json")
        if file.exists():
            first = json.loads(file.read_text())["values"][0]
            first = first if isinstance(first, str) else first["id"]
            return tag(first[1:]) if first.startswith("#") else first
    # Fabric's own tags are inside its jar.
    common = {"c:ingots/iron": "iron_ingot", "c:buckets/milk": "milk_bucket", "c:buckets/water": "water_bucket", "c:eggs": "egg", "c:mushrooms": "brown_mushroom",
              "c:foods/berry": "sweet_berries", "c:foods/bread": "bread", "c:foods/cooked_meat": "cooked_beef", "c:foods/raw_meat": "beef"}
    if name in common:
        return "minecraft:" + common[name]
    raise SystemExit("no tag " + name)


def ingredient(what):
    what = what[0] if isinstance(what, list) else what
    return tag(what[1:]) if what.startswith("#") else what


def recipe(canvas, x, y, at):
    space, name = at["id"].split(":")
    data = json.loads(next(MODS.glob(f"*/src/main/resources/data/{space}/recipe/{name}.json")).read_text())
    if "pattern" in data:
        slots = [[ingredient(data["key"][c]) if c != " " else None for c in row] for row in data["pattern"]]
    else:
        things = [ingredient(i) for i in data.get("ingredients") or [data["ingredient"]]]
        slots = [things[i:i + 3] for i in range(0, len(things), 3)]
    wide, high = max(map(len, slots)), len(slots)
    left, top = x + 4 + (54 - wide * 18) // 2, y + (54 - high * 18) // 2
    for r, row in enumerate(slots):
        for c in range(wide):
            gui(canvas, left + c * 18, top + r * 18, 220, 200, 18, 18)
            if c < len(row) and row[c]:
                put(canvas, icon(row[c], 16 * S), left + c * 18 + 1, top + r * 18 + 1)
    gui(canvas, x + 65, y + 20, 242, 200, 18, 15)
    put(canvas, icon(at["station"] or STATIONS[data["type"]], 16 * S), x + 66, y + 1)
    gui(canvas, x + 92, y + 18, 220, 200, 18, 18)
    result = data["result"]
    put(canvas, icon(result["id"], 16 * S), x + 93, y + 19)
    if result.get("count", 1) > 1:
        letters(canvas, x + 110 - width(str(result["count"])), y + 28, str(result["count"]), (255, 255, 255, 255))


# Creatures whose preview holds several, or begins with another picture: what is cut out of which file.
STONEWAKE, REFRAIN = "stonewake/art/%s_preview.png", "refrain/art/allays_preview.png"
CELLS = {**{f"vailor_stonewake:{name}": (STONEWAKE % name, (900, 16, 1195, 350)) for name in ("hay_golem", "clay_golem", "mossy_golem", "amethyst_golem")},
         'vailor_stonewake:obsidian_golem{look:"bull"}': (STONEWAKE % "obsidian_golem", (900, 16, 1195, 350)),
         "vailor_stonewake:swamp_golem": (STONEWAKE % "swamp_golem", (1210, 376, 1500, 715)),
         "vailor_stonewake:swamp_golem{lurking:0b}": (STONEWAKE % "swamp_golem", (900, 16, 1195, 350)),
         **{'minecraft:allay{"fabric:attachments":{"vailor_refrain:color":"%s"}}' % color: (REFRAIN, (270, 236 * row + 20, 526, 236 * row + 230))
            for row, color in enumerate(("green", "red", "orange", "pink", "yellow"), 1)}}


def creature(canvas, x, y, at):
    space, name = at["id"].partition("{")[0].split(":")
    art = MODS / space.removeprefix("vailor_") / "art"
    known, cut = CELLS.get(at["id"], (None, (0, 16, 340, 335)))
    file = MODS / known if known else next((p for p in (art / f"{name}.preview.png", art / f"{name}_preview.png") if p.exists()), None)
    if file is None:
        words = "(model turns here)"
        letters(canvas, x + (at["width"] - width(words)) / 2, y + 24, words, rgb(0x85735C))
        return
    cell = np.array(Image.open(file).convert("RGBA").crop(cut))
    r, g, b = (cell[..., i].astype(int) for i in range(3))
    ground = (abs(r - 157) + abs(g - 180) + abs(b - 200) < 12) | (abs(r - 150) + abs(g - 170) + abs(b - 190) < 6) | (abs(r - 150) + abs(g - 178) + abs(b - 204) < 6) | (abs(r - 96) + abs(g - 120) + abs(b - 80) < 6) | (abs(r - 128) + abs(g - 160) + abs(b - 98) < 16) | (abs(r - 118) + abs(g - 150) + abs(b - 90) < 16)
    cell[ground] = 0
    shown = Image.fromarray(cell)
    shown = shown.crop(shown.getchannel("A").getbbox())
    k = min(at["width"] * S * .9 / shown.width, at["height"] * S * .96 / shown.height)
    shown = shown.resize((int(shown.width * k), int(shown.height * k)), Image.LANCZOS)
    put(canvas, shown, x + (at["width"] - shown.width / S) / 2, y + (at["height"] - shown.height / S) / 2)


def draw(canvas, leaf, x, y):
    for piece in leaf["pieces"]:
        kind, at = piece["piece"], piece.get("at")
        if kind == "Line":
            at_x = x + piece["x"]
            for text, bold, under, colour in piece["runs"]:
                at_x = letters(canvas, at_x, y + piece["y"], text, rgb(colour), bold, under)
        elif kind == "Icon":
            put(canvas, icon(at["item"], 16 * S), x + at["x"], y + at["y"])
        elif kind == "Scene":
            scene(canvas, x, y + at["y"], at)
        elif kind == "Recipe":
            recipe(canvas, x + at["x"], y + at["y"], at)
        elif kind == "Creature":
            creature(canvas, x + at["x"], y + at["y"], at)
        elif kind == "Steps":
            words = f"Step {at['step'] + 1} of {at['of']}"
            letters(canvas, x + 60 - width(words) / 2, y + at["y"], words, rgb(0x85735C))
            gui(canvas, x + 12, y + at["y"] - 1, 264, 200, 5, 11)
            gui(canvas, x + 104, y + at["y"] - 1, 276, 200, 5, 11)


def arrow(canvas, x, y, name):
    im = Image.open(GAME / f"textures/gui/sprites/widget/{name}.png").convert("RGBA")
    put(canvas, im.resize((im.width * S, im.height * S), Image.NEAREST), x, y)


def screen(book, addresses, narrow, scenery):
    """An address such as machina/first_mill#2 shows the second step of a plan."""
    steps = [int(a.partition("#")[2] or 1) - 1 for a in addresses]
    addresses = [a.partition("#")[0] for a in addresses]
    numbers = [next(i for i, leaf in enumerate(book) if leaf["address"] == a) if not a.isdigit() else int(a) for a in addresses]
    w, h = (320, 240) if narrow else (344, 226)
    back = Image.open(scenery).convert("RGBA")
    k = max(w * S / back.width, h * S / back.height)
    back = back.resize((int(back.width * k) + 1, int(back.height * k) + 1)).crop((0, 0, w * S, h * S)).filter(ImageFilter.GaussianBlur(9))
    canvas = Image.alpha_composite(back, Image.new("RGBA", back.size, (16, 16, 16, 120)))
    pages = len(numbers)
    left, top = (w - pages * PAGE_W) // 2 - (0 if pages == 2 else 6), 4
    chapter = book[numbers[0]]["address"].split("/")[0]
    icons = [p["at"]["item"] for leaf in book if leaf["kind"] == "CONTENTS" for p in leaf["pieces"] if p["piece"] == "Icon"]
    names = [l["address"].split("/")[0] for l in book]
    order = list(dict.fromkeys(n for n in names if n))
    for i, item in enumerate(icons):
        opened = order[i] == chapter
        gui(canvas, left + pages * PAGE_W - 3, top + 10 + i * 18, 190 if opened else 160, 200, 25 if opened else 22, 20)
        put(canvas, icon(item, 16 * S), left + pages * PAGE_W + (2 if opened else 0), top + 12 + i * 18)
    gui(canvas, left, top, 0, 0 if pages == 2 else 200, pages * PAGE_W, PAGE_H)
    for i, n in enumerate(numbers):
        x = left + i * PAGE_W + (13 if i or pages == 1 else 14)
        draw(canvas, {"pieces": book[n]["steps"][steps[i]]}, x, top + 14)
        words = str(n + 1)
        letters(canvas, x + 60 - width(words) / 2, top + 174, words, rgb(0x85735C))
    if numbers[0] > 0:
        arrow(canvas, left + 12, top + 172, "page_backward")
    if numbers[-1] < len(book) - 1:
        arrow(canvas, left + pages * PAGE_W - 35, top + 172, "page_forward")
    y = top + PAGE_H + 4
    d = ImageDraw.Draw(canvas)
    d.rectangle(((w // 2 - 50) * S, y * S, (w // 2 + 50) * S, (y + 20) * S), (108, 108, 108, 255), (0, 0, 0, 255), S)
    letters(canvas, w // 2 - width("Done") / 2, y + 6, "Done", (255, 255, 255, 255))
    return canvas


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    book = leaves()
    if len(args) == 1 and "--all" not in sys.argv:
        sys.exit(f"{len(book)} leaves: " + " ".join(leaf["address"] or "contents" for leaf in book))
    if "--all" in sys.argv:
        for i in range(0, len(book), 2):
            pair = [str(n) for n in range(i, min(i + 2, len(book)))]
            screen(book, pair, False, ROOT / "docs/screenshots/elf_yard.png").save(Path(args[0]) / f"pages-{i + 1:02}.png")
        sys.exit()
    screen(book, [a if a != "contents" else "" for a in args[1:]], "--narrow" in sys.argv, ROOT / "docs/screenshots/elf_yard.png").save(args[0])

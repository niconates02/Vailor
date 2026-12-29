"""Builds the three ruins: their templates, pools and structures. Draws each from outside to ruins_preview.png.

A template is a dictionary of cells. A cell that is not in it leaves the world as it is; layer 1 is the first one above
the ground, except in the cellar, where layer GROUND is the ground.
"""
import gzip
import json
import random
import struct
from pathlib import Path

from PIL import Image, ImageDraw

from canvas import ART

DATA = ART.parent / "src/main/resources/data"
OURS = DATA / "vailor_dread"
DATA_VERSION = 5141
SIDES = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
GROUND = 5


# ---- The blocks

def state(name, **traits):
    return (name if ":" in name else "minecraft:" + name, tuple(sorted(traits.items())))


AIR = state("air")


def is_whole(block):
    """Whether bars, fences and walls join it."""
    name = block[0].split(":")[1]
    return name.endswith(("planks", "log", "cobblestone", "bricks", "barrel")) or name in ("coarse_dirt",)


def join(cells):
    """Sets the arms of whatever has arms, as the game does when a player builds. A template is placed as it is written."""
    for (x, y, z), (block, _) in list(cells.items()):
        name = block[0].split(":")[1]
        kind = next((k for k in ("fence", "wall", "iron_bars", "hearth_salt") if name.endswith(k)), None)
        if kind is None:
            continue
        traits = dict(block[1])
        for side, (dx, _, dz) in SIDES.items():
            other = cells.get((x + dx, y, z + dz), (AIR,))[0]
            joined = other[0].endswith(kind) or kind != "hearth_salt" and is_whole(other)
            traits[side] = ("low" if joined else "none") if kind == "wall" else str(joined).lower()
        if kind == "wall":
            traits["up"] = "true"
        cells[x, y, z] = ((block[0], tuple(sorted(traits.items()))), None)


def fill(cells, lo, hi, *choices, rng=None):
    for x in range(lo[0], hi[0] + 1):
        for y in range(lo[1], hi[1] + 1):
            for z in range(lo[2], hi[2] + 1):
                cells[x, y, z] = ((rng.choice(choices) if rng else choices[0]), None)


def put(cells, x, y, z, name, **traits):
    cells[x, y, z] = (state(name, **traits), None)


def barrel(cells, x, y, z, loot, facing="up"):
    cells[x, y, z] = (state("barrel", facing=facing, open="false"),
                      {"id": "minecraft:barrel", "LootTable": f"vailor_dread:chests/{loot}"})


def camp():
    """Somebody sat here for many nights, always facing the same way."""
    cells, rng = {}, random.Random(3)
    fill(cells, (0, 1, 0), (10, 7, 10), AIR)
    for x in range(1, 10):
        for z in range(1, 10):
            if (x - 5) ** 2 + (z - 5) ** 2 < 17 + rng.randint(-3, 3):
                put(cells, x, 0, z, rng.choice(("coarse_dirt", "coarse_dirt", "dirt", "gravel")))
    # The salt line round the fire. It was not kept up.
    for x in range(3, 9):
        for z in (2, 6):
            put(cells, x, 0, z, "coarse_dirt")
            put(cells, x, 1, z, "vailor_dread:hearth_salt", wear=str(rng.randint(1, 2)))
    for z in range(3, 6):
        for x in (3, 8):
            put(cells, x, 0, z, "coarse_dirt")
            put(cells, x, 1, z, "vailor_dread:hearth_salt", wear=str(rng.randint(1, 2)))
    for x, z in ((6, 2), (7, 2), (3, 4), (8, 6)):
        cells[x, 1, z] = (AIR, None)
    put(cells, 6, 1, 4, "campfire", lit="false", facing="north", signal_fire="false", waterlogged="false")
    put(cells, 5, 1, 5, "stripped_spruce_log", axis="x")
    put(cells, 6, 1, 5, "stripped_spruce_log", axis="x")
    # The lean-to, its back to the wind.
    for x in (2, 8):
        for y in (1, 2):
            put(cells, x, y, 7, "spruce_fence", waterlogged="false")
    for x in range(1, 10):
        for z, y in ((7, 3), (8, 2), (9, 1)):
            if (x, z) not in ((4, 7), (9, 8), (1, 9)):
                put(cells, x, y, z, "spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    put(cells, 5, 1, 8, "brown_carpet")
    put(cells, 6, 1, 8, "brown_carpet")
    put(cells, 4, 1, 8, "hay_block", axis="x")
    barrel(cells, 7, 1, 8, "watchers_camp")
    # The lookout. One could see far from here, and be seen.
    for y in range(1, 5):
        put(cells, 1, y, 2, "spruce_log", axis="y")
        put(cells, 1, y, 3, "ladder", facing="south", waterlogged="false")
    for x in range(0, 3):
        for z in range(0, 4):
            if (x, z) != (1, 3):
                put(cells, x, 5, z, "spruce_planks")
    put(cells, 1, 5, 3, "ladder", facing="south", waterlogged="false")
    for x, z in ((0, 0), (1, 0), (2, 0), (0, 1), (0, 2), (2, 1)):
        put(cells, x, 6, z, "spruce_fence", waterlogged="false")
    put(cells, 2, 6, 2, "candle", candles="1", lit="false", waterlogged="false")
    put(cells, 2, 4, 0, "vailor_dread:bone_chime")
    return cells


def cellar():
    """A hut that fell in, and under it a room whose door was shut from the inside."""
    cells, rng = {}, random.Random(8)
    stone = (state("cobblestone"), state("cobblestone"), state("stone_bricks"))
    fill(cells, (0, 0, 0), (8, 4, 8), *stone, rng=rng)
    fill(cells, (1, 1, 1), (7, 3, 7), AIR)
    fill(cells, (1, 0, 1), (7, 0, 7), state("gravel"), state("coarse_dirt"), state("cobblestone"), rng=rng)
    fill(cells, (0, GROUND, 0), (8, GROUND, 8), state("spruce_planks"), state("spruce_planks"), state("coarse_dirt"), rng=rng)
    fill(cells, (0, GROUND + 1, 0), (8, GROUND + 4, 8), AIR)
    # The way down.
    put(cells, 0, GROUND, 1, "cobblestone")
    for y in range(1, GROUND):
        put(cells, 1, y, 1, "ladder", facing="east", waterlogged="false")
    put(cells, 1, GROUND, 1, "spruce_trapdoor", facing="east", half="top", open="true", powered="false", waterlogged="false")
    # The wall with the door. Whoever was behind it could look out.
    fill(cells, (1, 1, 3), (7, 3, 3), *stone, rng=rng)
    for y, half in ((1, "lower"), (2, "upper")):
        put(cells, 4, y, 3, "spruce_door", facing="south", half=half, hinge="left", open="false", powered="false")
    put(cells, 2, 2, 3, "iron_bars", waterlogged="false")
    put(cells, 6, 2, 3, "iron_bars", waterlogged="false")
    # What was dragged before the door, and has been pushed aside.
    put(cells, 5, 1, 4, "spruce_log", axis="x")
    put(cells, 6, 1, 4, "spruce_log", axis="x")
    put(cells, 5, 2, 4, "spruce_slab", type="bottom", waterlogged="false")
    for x in (2, 6):
        for z in range(4, 8):
            put(cells, x, 4, z, "spruce_log", axis="z")
    # A bed, a table, and lights that were not enough.
    put(cells, 1, 1, 7, "hay_block", axis="z")
    put(cells, 1, 1, 6, "hay_block", axis="z")
    put(cells, 1, 2, 7, "white_carpet")
    put(cells, 1, 2, 6, "brown_carpet")
    put(cells, 4, 1, 7, "spruce_planks")
    put(cells, 4, 2, 7, "candle", candles="3", lit="false", waterlogged="false")
    put(cells, 3, 1, 7, "spruce_stairs", facing="west", half="bottom", shape="straight", waterlogged="false")
    barrel(cells, 7, 1, 7, "barred_cellar", "north")
    put(cells, 7, 2, 7, "candle", candles="1", lit="false", waterlogged="false")
    put(cells, 1, 2, 4, "vailor_dread:unlit_wall_torch", facing="east")
    put(cells, 7, 2, 5, "vailor_dread:unlit_wall_torch", facing="west")
    put(cells, 5, 2, 1, "vailor_dread:unlit_wall_torch", facing="south")
    for x, y, z in ((7, 3, 6), (1, 3, 5), (7, 3, 1), (3, 3, 2), (5, 3, 7)):
        put(cells, x, y, z, "cobweb")
    # What still stands of the hut.
    heights = {}
    for i in range(9):
        heights[i, 0] = (3, 3, 2, 2, 1, 1, 0, 1, 2)[i]
        heights[0, i] = (3, 3, 3, 2, 2, 1, 1, 0, 1)[i]
        heights[8, i] = (2, 1, 0, 0, 1, 1, 0, 0, 1)[i]
        heights[i, 8] = (1, 1, 0, 0, 0, 1, 2, 1, 1)[i]
    for (x, z), height in heights.items():
        put(cells, x, GROUND, z, "cobblestone")
        for y in range(height):
            put(cells, x, GROUND + 1 + y, z, "cobblestone")
    put(cells, 1, GROUND + 3, 1, "spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    put(cells, 5, GROUND + 1, 5, "spruce_log", axis="x")
    put(cells, 6, GROUND + 1, 5, "spruce_log", axis="x")
    put(cells, 3, GROUND + 1, 6, "spruce_slab", type="bottom", waterlogged="false")
    return cells


def shrine():
    """A roof over a lantern beside no road there is. Somebody wanted them to have a light, and go on."""
    cells, rng = {}, random.Random(5)
    fill(cells, (0, 1, 0), (6, 6, 6), AIR)
    fill(cells, (0, 0, 0), (6, 0, 6), state("stone_bricks"), state("stone_bricks"), state("cobblestone"), rng=rng)
    for x, z in ((0, 0), (6, 0), (0, 6), (6, 6)):
        put(cells, x, 0, z, "gravel")
    for x in (1, 5):
        for z in (1, 5):
            put(cells, x, 1, z, "stone_bricks")
            for y in (2, 3):
                put(cells, x, y, z, "dark_oak_fence", waterlogged="false")
    for x in (2, 3, 4):
        put(cells, x, 1, 5, "stone_brick_wall", waterlogged="false")
    # The roof: every step climbs to the middle.
    for i in range(7):
        for x, z, facing in ((i, 0, "south"), (i, 6, "north"), (0, i, "east"), (6, i, "west")):
            if (x, z) in ((0, 0), (6, 0), (0, 6), (6, 6)):
                continue
            put(cells, x, 4, z, "dark_oak_stairs", facing=facing, half="bottom", shape="straight", waterlogged="false")
    for x, z, facing, shape in ((0, 0, "south", "outer_left"), (6, 0, "south", "outer_right"),
                                (0, 6, "north", "outer_right"), (6, 6, "north", "outer_left")):
        put(cells, x, 4, z, "dark_oak_stairs", facing=facing, half="bottom", shape=shape, waterlogged="false")
    for x in range(1, 6):
        for z in range(1, 6):
            put(cells, x, 5 if 1 < x < 5 and 1 < z < 5 else 4, z, "dark_oak_planks")
    for x in range(2, 5):
        for z in range(2, 5):
            cells[x, 4, z] = (AIR, None)
    for x, z, facing, corner in ((2, 2, "south", "outer_left"), (3, 2, "south", "straight"), (4, 2, "south", "outer_right"), (2, 3, "east", "straight"),
                                 (4, 3, "west", "straight"), (2, 4, "north", "outer_right"), (3, 4, "north", "straight"), (4, 4, "north", "outer_left")):
        put(cells, x, 5, z, "dark_oak_stairs", facing=facing, half="bottom", shape=corner, waterlogged="false")
    put(cells, 3, 6, 3, "dark_oak_slab", type="bottom", waterlogged="false")
    put(cells, 3, 4, 3, "vailor_dread:unlit_lantern", hanging="true", waterlogged="false")
    put(cells, 3, 1, 3, "chiseled_stone_bricks")
    put(cells, 3, 2, 3, "candle", candles="4", lit="false", waterlogged="false")
    barrel(cells, 3, 1, 4, "lantern_shrine", "up")
    for x, z, many in ((2, 2, 2), (4, 2, 1), (2, 4, 3), (4, 3, 1), (4, 4, 2)):
        put(cells, x, 1, z, "white_candle" if many == 3 else "candle", candles=str(many), lit="false", waterlogged="false")
    return cells


# ---- The files

def text(value):
    raw = value.encode()
    return struct.pack(">H", len(raw)) + raw


def tag(value):
    """The id and the bytes of a value: whole numbers, words, lists and compounds are all a template needs."""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, text(value)
    if isinstance(value, list):
        parts = [tag(part) for part in value]
        return 9, struct.pack(">bi", parts[0][0] if parts else 0, len(parts)) + b"".join(part[1] for part in parts)
    body = b""
    for key, part in value.items():
        kind, raw = tag(part)
        body += struct.pack(">b", kind) + text(key) + raw
    return 10, body + b"\0"


def write_template(name, cells):
    size = [max(p[i] for p in cells) + 1 for i in range(3)]
    palette = sorted({block for block, _ in cells.values()})
    blocks = []
    for pos in sorted(cells, key=lambda p: (p[1], p[2], p[0])):
        block, extra = cells[pos]
        blocks.append({"pos": list(pos), "state": palette.index(block)} | ({"nbt": extra} if extra else {}))
    root = {"size": size, "entities": [], "blocks": blocks, "DataVersion": DATA_VERSION,
            "palette": [{"id": b} | ({"properties": dict(t)} if t else {}) for b, t in palette]}
    path = OURS / f"structure/{name}.nbt"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(b"\x0a\0\0" + tag(root)[1], mtime=0))


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent="\t") + "\n", newline="\n")


def rule(block, becomes, chance):
    return {"input_predicate": {"predicate_type": "minecraft:random_block_match", "block": f"minecraft:{block}", "probability": chance},
            "location_predicate": {"predicate_type": "minecraft:always_true"}, "output_state": f"minecraft:{becomes}"}


RUINS = {
    # name: (cells, how deep the start is, what the ground does, biomes)
    "watchers_camp": (camp, 0, "beard_thin", [
        "minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:snowy_plains", "minecraft:ice_spikes",
        "#minecraft:is_savanna", "minecraft:desert"]),
    "barred_cellar": (cellar, -GROUND, "none", [
        "minecraft:forest", "minecraft:flower_forest", "minecraft:birch_forest", "minecraft:old_growth_birch_forest",
        "minecraft:dappled_forest", "minecraft:cherry_grove", "#minecraft:is_taiga"]),
    "lantern_shrine": (shrine, 0, "beard_thin", [
        "minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:dark_forest", "minecraft:pale_garden", "minecraft:windswept_hills",
        "minecraft:windswept_forest", "minecraft:windswept_gravelly_hills"]),
}


def files():
    write(OURS / "worldgen/processor_list/weathered.json", {"processors": [{"processor_type": "minecraft:rule", "rules": [
        rule("cobblestone", "mossy_cobblestone", 0.4), rule("stone_bricks", "mossy_stone_bricks", 0.35),
        rule("stone_bricks", "cracked_stone_bricks", 0.25), rule("cobweb", "air", 0.4), rule("coarse_dirt", "dirt", 0.2)]}]})
    for name, (build, start, ground, biomes) in RUINS.items():
        cells = build()
        join(cells)
        write_template(name, cells)
        write(OURS / f"tags/worldgen/biome/has_structure/{name}.json", {"values": biomes})
        write(OURS / f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
            "element_type": "minecraft:single_pool_element", "location": f"vailor_dread:{name}",
            "processors": "vailor_dread:weathered", "projection": "rigid"}}]})
        write(OURS / f"worldgen/structure/{name}.json", {
            "type": "minecraft:jigsaw", "biomes": f"#vailor_dread:has_structure/{name}", "max_distance_from_center": 16,
            "project_start_to_heightmap": "WORLD_SURFACE_WG", "size": 1, "spawn_overrides": {}, "start_height": {"absolute": start},
            "start_pool": f"vailor_dread:{name}", "step": "surface_structures", "terrain_adaptation": ground,
            "use_expansion_hack": False})
    # One set for all three, so that they keep their distance from each other as well.
    write(OURS / "worldgen/structure_set/ruins.json", {
        "placement": {"type": "minecraft:random_spread", "salt": 71280426, "spacing": 32, "separation": 14},
        "structures": [{"structure": f"vailor_dread:{name}", "weight": 1} for name in RUINS]})


# ---- The picture

COLOURS = {"coarse_dirt": (119, 85, 59), "dirt": (134, 96, 67), "gravel": (131, 127, 126), "hearth_salt": (226, 224, 216), "campfire": (90, 70, 50),
           "stripped_spruce_log": (116, 90, 52), "spruce": (114, 84, 48), "spruce_log": (58, 37, 16), "ladder": (124, 97, 54), "hay_block": (166, 139, 12),
           "barrel": (150, 110, 60), "candle": (232, 200, 154), "bone_chime": (216, 210, 180), "brown_carpet": (114, 71, 40), "white_carpet": (233, 236, 236),
           "cobblestone": (127, 127, 127), "stone": (122, 121, 122), "chiseled": (119, 118, 119), "iron_bars": (150, 152, 148), "cobweb": (228, 233, 234),
           "unlit": (60, 54, 50), "dark_oak": (67, 43, 20), "white_candle": (210, 216, 216)}


def shape(name, traits):
    if name.endswith("carpet") or name == "hearth_salt":
        return [(0, 0, 0, 1, .08, 1)]
    if name.endswith("slab"):
        return [(0, 0, 0, 1, .5, 1)]
    if name.endswith("stairs"):
        half = {"north": (0, .5, 0, 1, 1, .5), "south": (0, .5, .5, 1, 1, 1), "east": (.5, .5, 0, 1, 1, 1), "west": (0, .5, 0, .5, 1, 1)}
        return [(0, 0, 0, 1, .5, 1), half[traits["facing"]]]
    if name == "campfire":
        return [(0, 0, 0, 1, .4, 1)]
    if "candle" in name:
        return [(.35, 0, .35, .65, .4, .65)]
    if name.endswith(("fence", "wall", "iron_bars", "lantern", "wall_torch", "bone_chime")):
        return [(.3, 0, .3, .7, 1, .7)]
    if name == "ladder":
        return [(.05, 0, 0, .95, 1, .15) if traits["facing"] == "south" else (0, 0, .05, .15, 1, .95)]
    if name == "spruce_door":
        return [(0, 0, 0, 1, 1, .2)]
    if name == "spruce_trapdoor":
        return [(0, 0, 0, .2, 1, 1)]
    return [(0, 0, 0, 1, 1, 1)]


def colour(name):
    return COLOURS.get(name) or next(c for k, c in COLOURS.items() if name.startswith(k))


def picture(cells, scale, from_north=False, above=0, below=99):
    """Seen from the south-east, or turned round. Drawn far to near, so that near covers far."""
    w, d = (max(p[i] for p in cells) + 1 for i in (0, 2))
    img = Image.new("RGB", (int((w + d) * scale * .87) + 40, int((w + d) * scale * .5 + (min(below, 12) - above + 2) * scale) + 20), (150, 176, 206))
    draw = ImageDraw.Draw(img)

    def at(x, y, z):
        return 20 + (x - z + d) * scale * .87, img.height - 20 - (w + d - x - z) * scale * .5 - (y - above) * scale

    ready = []
    for (x, y, z), (block, _) in cells.items():
        name = block[0].split(":")[1]
        if name == "air" or not above <= y <= below:
            continue
        for x0, y0, z0, x1, y1, z1 in shape(name, dict(block[1])):
            a = (x + x0, y + y0, z + z0, x + x1, y + y1, z + z1)
            if from_north:
                a = (w - a[3], a[1], d - a[5], w - a[0], a[4], d - a[2])
            ready.append((a[0] + a[2] + a[1], a, colour(name)))
    for _, (x0, y0, z0, x1, y1, z1), c in sorted(ready, key=lambda r: r[0]):
        for light, points in ((1, ((x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1))), (.62, ((x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1))),
                              (.8, ((x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)))):
            draw.polygon([at(*p) for p in points], fill=tuple(int(v * light) for v in c), outline=tuple(int(v * light * .85) for v in c))
    return img


def preview():
    made = {name: ruin[0]() for name, ruin in RUINS.items()}
    shots = [picture(made["watchers_camp"], 20), picture(made["watchers_camp"], 20, True), picture(made["barred_cellar"], 22, above=GROUND),
             picture(made["barred_cellar"], 22, True, 0, 3), picture(made["lantern_shrine"], 26), picture(made["lantern_shrine"], 26, True, 0, 3)]
    wide, high = max(s.width for s in shots), max(s.height for s in shots)
    sheet = Image.new("RGB", (wide * 3, high * 2), (90, 90, 90))
    for i, shot in enumerate(shots):
        sheet.paste(shot, (i // 2 * wide, i % 2 * high))
    sheet.save(ART / "ruins_preview.png")


if __name__ == "__main__":
    files()
    preview()

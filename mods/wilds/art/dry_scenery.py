"""Draws and describes the desert scenery: saguaro, barrel cactus, flowers that open after rain, oases, buried bones and
the grains of a sandstorm. Writes textures, models, drops, recipes, places, tags and names, and the wind.

Run from mods/wilds: python art/dry_scenery.py
Pictures to judge it by, without the game: art/dry_scenery_contact_sheet.png
The names must match DrylandContent.java; the in-game test DrylandTest fails if they drift apart.
"""
import math

import numpy as np
from PIL import Image

import make_plants as data
import make_sounds as ms
import reef
from make_plants import INTACT, drop, loot, own, pool, potted, recipe, spread, tag, write
from plant_canvas import GREEN, OLIVE, Canvas, ramp
from reef import (ALL, IN_BIOME, SQUARE, box, count, facing, model, one_in, placed, save, turned)

ASSETS, DATA = data.ASSETS, data.DATA

# Dark to light. A little greyer than the cactus of the game, so that the two can be told apart side by side.
SAGUARO = ramp("35522a", "4a7034", "5d873e", "75a04c")
SPINE = ramp("a89f76", "d2caa0", "ebe5c4")
BARREL = ramp("3f5a22", "587a2c", "709634", "8fb145")
HOOK = ramp("9c5a34", "cf9a5c", "ecd29a")
YELLOW = ramp("a8641a", "d99a22", "f4c93a", "ffec86")
PINK = ramp("8c2f5e", "c04c84", "e47fae", "f9b9d2")
LILY = ramp("9aa88c", "d3dcc6", "f0f4e6", "ffffff")
HEART = ramp("d99a22", "f4c93a")
VERBENA = ramp("74256e", "a53a98", "cc60ba", "eb9bdb")
DULL = ramp("5f5a3a", "7d774c", "9b9464")
STEM = ramp("4b5a26", "637533", "7f9343", "a3b45c")

BARRELS = {"yellow_barrel_cactus": YELLOW, "pink_barrel_cactus": PINK}
FLOWERS = ("desert_lily", "sand_verbena")


# ---------------------------------------------------------------- textures

def ribs(c, low, high, tones, spines, period, stagger):
    """Upright ribs, dark in the furrow and light on the ridge, with a row of spines down every ridge."""
    for x in range(low, high):
        k = (x - low) % period
        for y in range(16):
            tone = [0, 2, 3, 2, 1][k] if period == 5 else [0, 2, 3, 1][k]
            if x in (low, high - 1):
                tone = 1 if x == low else 0
            if tone == 3 and (y * 5 + x * 3) % 7 == 0:
                tone = 2
            c.dot(x, y, tones[tone])
        if k == 2:
            for y in range((x * stagger) % 5, 16, 5):
                c.dot(x, y + (x + y) % 2, spines[(2, 1, 0)[(x + y) % 3]])


def saguaro():
    for name, low, high in (("saguaro_side", 2, 14), ("saguaro_arm", 4, 12)):
        c = Canvas(name)
        ribs(c, low, high, SAGUARO, SPINE, 4, 3)
        # Seen from the side, some spines stick out beyond the skin.
        for y in range(1, 16, 5):
            c.dot(low - 1, y, SPINE[1])
            c.dot(high, (y + 3) % 16, SPINE[0])
        save("block", name, c.img)
    c = Canvas("saguaro_top")
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5
            out = max(abs(dx), abs(dy))
            turn = (math.atan2(dy, dx) / math.pi * 6) % 1
            c.dot(x, y, SAGUARO[1 if out > 5 else 1 if turn < 0.3 and out > 1.5 else 3 if turn > 0.6 else 2])
    for x, y in ((7, 7), (4, 5), (10, 4), (12, 9), (8, 12), (4, 10), (6, 3), (11, 12)):
        c.dot(x, y, SPINE[2])
    save("block", "saguaro_top", c.img)
    # The crown of flowers on some tips: cream cups around a yellow heart.
    c = Canvas("saguaro_blossom")
    for x, y in ((1, 9), (6, 7), (11, 9)):
        c.stamp(".33./3223/3113/.11.", x, y, LILY)
        c.stamp("10", x + 1, y + 1, HEART)
        c.stamp("22/11", x + 1, y + 4, SAGUARO)
    save("block", "saguaro_blossom", c.img)


def barrels():
    c = Canvas("barrel_cactus_side")
    ribs(c, 3, 13, BARREL, HOOK, 3 + 1, 5)
    for y in range(8, 16, 3):
        c.dot(2, y, HOOK[1])
        c.dot(13, y + 1, HOOK[0])
    for x in range(16):  # the block is only ten high
        for y in range(7):
            c.img.putpixel((x, y), (0, 0, 0, 0))
    for x in range(3, 13):  # shade below, light above
        px = c.img.getpixel((x, 15))
        c.dot(x, 15, [round(v * 0.8) for v in px[:3]])
    save("block", "barrel_cactus_side", c.img)
    for name, bloom in BARRELS.items():
        c = Canvas(name + "_top")
        for x in range(16):
            for y in range(16):
                dx, dy = x - 7.5, y - 7.5
                out = math.hypot(dx, dy)
                turn = (math.atan2(dy, dx) / math.pi * 6) % 1
                c.dot(x, y, BARREL[1 if turn < 0.3 else 3 if turn > 0.65 else 2] if out > 2.2 else HOOK[2 if (x + y) % 2 else 1])
        save("block", name + "_top", c.img)
        c = Canvas(name + "_bloom")
        c.stamp("23332/33333/33233/23332/12321", 0, 0, bloom)      # a cup from above, petals around a small heart
        c.stamp(".0./010/.0.", 1, 1, HEART if bloom is not YELLOW else ramp("d99a22", "a8541a"))
        c.stamp("32323/21212/10101", 0, 5, bloom)                  # and from the side
        save("block", name + "_bloom", c.img)
        # The icon: a round, ribbed ball under its flowers.
        c = Canvas(name)
        rows = [(4, 11), (3, 12), (2, 13), (2, 13), (2, 13), (2, 13), (2, 13), (3, 12), (4, 11)]
        for i, (a, b) in enumerate(rows):
            for x in range(a, b + 1):
                edge = x in (a, b) or i in (0, 8)
                k = (x - 2) % 4
                c.dot(x, 6 + i, BARREL[0 if edge or k == 3 else 3 if k == 1 and i < 6 else 2 if k < 3 and i < 7 else 1])
                if not edge and k == 1 and i % 2:
                    c.dot(x, 6 + i, HOOK[2])
        for x, y in ((3, 4), (7, 2), (11, 4)):
            c.stamp(".33./3223/2112/.00.", x - 1, y, bloom)
            c.dot(x, y + 1, HEART[1] if bloom is not YELLOW else YELLOW[1])
        save("item", name, c.img)


def flowers():
    # A lily: grey-green blades at the foot, one stem, a wide white trumpet. Shut, the bud hangs narrow and dull.
    for name, open_ in (("desert_lily", True), ("desert_lily_shut", False)):
        c = Canvas(name)
        for base, tip in (((7, 15), (2, 12)), ((8, 15), (13, 12)), ((7, 15), (4, 10)), ((8, 15), (11, 11))):
            c.blade(base, tip, 1, STEM)
        c.line([(7, 15), (7, 8 if open_ else 7)], STEM[1:])
        c.dot(8, 11, STEM[2])
        c.dot(9, 10, STEM[3])
        if open_:
            c.stamp("3...33...3/33.3223.33/.323113223./..3211223../...21112.../....11....", 2, 2, LILY)
            c.stamp("01", 6, 4, HEART)
            c.stamp("1", 7, 5, HEART)
        else:
            c.stamp(".2./121/121/011/.0.", 6, 3, ramp("7d8466", "a9ad8c", "c9cba9"))
        save("block", name, c.img)
    # Verbena: low, with round heads of many small flowers. Shut, the heads are knots of brown.
    for name, open_ in (("sand_verbena", True), ("sand_verbena_shut", False)):
        c = Canvas(name)
        heads = ((4, 8), (8, 5), (12, 8))
        for x, y in heads:
            c.line([(7 if x < 8 else 8, 15), (x if x != 12 else 11, y + 2)], STEM[:2] + STEM[1:2])
        for base, tip in (((6, 15), (1, 13)), ((9, 15), (14, 13)), ((7, 15), (3, 12)), ((8, 15), (12, 12))):
            c.blade(base, tip, 1, STEM)
        for x, y in heads:
            if open_:
                c.stamp(".232./23132/32321/.121.", x - 2, y - 1, VERBENA)
                c.dot(x, y, VERBENA[3])
            else:
                c.stamp(".2./121/.0.", x - 1, y, DULL)
        save("block", name, c.img)


def grains():
    sand = ramp("b59a68", "d3bd86", "e8d8a6")
    for i, art in enumerate(("12/01", "1", "21/.0")):
        c = Canvas("grain", 8, 8)
        c.stamp(art, 3, 3, sand)
        save("particle", f"sand_grain_{i}", c.img)
    rng = np.random.default_rng(5)
    for i in range(3):
        # A torn wisp of dust: soft in steps, not smooth, as the smoke of the game is.
        image = Image.new("RGBA", (16, 16))
        for x in range(16):
            for y in range(16):
                out = math.hypot((x - 7.5) / 7.5, (y - 7.5 + 1.5 * math.sin(x * 0.7 + i * 2)) / 4.2)
                if out < 1 - rng.random() * 0.35:
                    image.putpixel((x, y), (*sand[1 if out > 0.5 else 2], 90 if out > 0.65 else 140))
        save("particle", f"sand_wisp_{i}", image)
    write(ASSETS / "particles/sand_grain.json", {"textures": [own(f"sand_grain_{i}") for i in range(3)]})
    write(ASSETS / "particles/sand_wisp.json", {"textures": [own(f"sand_wisp_{i}") for i in range(3)]})


# ---------------------------------------------------------------- models

def crossed_planes(low, high, texture, uv_low=0, uv_high=16):
    """Two pictures standing through each other, as flowers do."""
    planes = []
    for turn in (45, -45):
        planes.append({"from": [0.8, low, 8], "to": [15.2, high, 8], "shade_direction_override": "up",
                       "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": turn, "rescale": True},
                       "faces": {f: {"uv": [0, uv_low, 16, uv_high], "texture": texture} for f in ("north", "south")}})
    return planes


def column(low, high, half, side, top=None, bottom=None):
    """A ribbed column as the game draws its cactus: the pictures are wider than the skin, so that spines stick out."""
    a, b = 8 - half, 8 + half
    v0, v1 = 16 - high, 16 - low
    parts = [
        {"from": [0, low, a], "to": [16, high, b], "faces": {f: {"uv": [0, v0, 16, v1], "texture": side} for f in ("north", "south")}},
        {"from": [a, low, 0], "to": [b, high, 16], "faces": {f: {"uv": [0, v0, 16, v1], "texture": side} for f in ("east", "west")}}]
    if top or bottom:
        faces = ({"up": {"uv": [a, a, b, b], "texture": top}} if top else {}) | ({"down": {"uv": [a, a, b, b], "texture": bottom}} if bottom else {})
        parts.append({"from": [a, low, a], "to": [b, high, b], "faces": faces})
    return parts


def joint(half, y0, y1, z0, z1):
    """A short piece of arm that runs north."""
    a, b = 8 - half, 8 + half
    side = {"uv": [4, 0, 12, max(1, z1 - z0)], "texture": "#arm", "rotation": 90}
    flat = {"uv": [a, 0, b, max(1, z1 - z0)], "texture": "#arm"}
    return {"from": [a, y0, z0], "to": [b, y1, z1], "faces": {"up": flat, "down": flat, "east": side, "west": side}}


def saguaro_models():
    skin = {"side": "block/saguaro_side", "arm": "block/saguaro_arm", "top": "block/saguaro_top", "blossom": "block/saguaro_blossom"}

    def cap(half, texture, level):
        """Rounded off in two steps."""
        return (column(0, level, half, texture, "#top", "#top")
                + [box([8 - half + 1, level, 8 - half + 1], [8 + half - 1, level + 1.5, 8 + half - 1], "#top", "north south east west up"),
                   box([8 - half + 2.5, level + 1.5, 8 - half + 2.5], [8 + half - 2.5, level + 2.5, 8 + half - 2.5], "#top", "north south east west up")])

    trunk = column(0, 16, 6, "#side", "#top", "#top")
    stub = [joint(4, 3, 11, 0, 2)]
    # The bend: out from the trunk, which stands to the north, and up.
    bend = [joint(4, 3, 11, 0, 12), box([4, 3, 4], [12, 11, 12], "#arm", "south", south=[4, 5, 12, 13])]
    bend[0]["faces"]["down"] = {"uv": [4, 0, 12, 12], "texture": "#arm"}
    shapes = {
        "saguaro": trunk, "saguaro_stub": stub, "saguaro_arm": column(0, 16, 4, "#arm", "#top", "#top"),
        "saguaro_tip": cap(6, "#side", 13), "saguaro_arm_tip": cap(4, "#arm", 12),
        "saguaro_bend": bend + column(11, 16, 4, "#arm"),
        "saguaro_bend_tip": bend + [box([5, 11, 5], [11, 12.5, 11], "#top", "north south east west up")],
        "saguaro_tip_bloom": cap(6, "#side", 13) + crossed_planes(10, 21, "#blossom", 5, 16),
        "saguaro_arm_tip_bloom": cap(4, "#arm", 12) + crossed_planes(9, 20, "#blossom", 5, 16),
    }
    for name, elements in shapes.items():
        model(name, elements, "block/saguaro_side", **skin)
    # A flower crown on one tip in four; which one follows from the place, as with the turns of a dead bush.
    tips = {"trunk": ("saguaro_tip", "saguaro_tip_bloom"), "arm": ("saguaro_arm_tip", "saguaro_arm_tip_bloom")}
    cases = []
    for part, (plain, bloom) in tips.items():
        cases.append({"when": {"part": part, "tip": "false"}, "apply": {"model": own("block/saguaro" if part == "trunk" else "block/saguaro_arm")}})
        cases.append({"when": {"part": part, "tip": "true"}, "apply": [{"model": own("block/" + plain), "weight": 3}, {"model": own("block/" + bloom)}]})
    for side, y in reef.TURNS.items():
        cases.append({"when": {"part": "trunk", "side": side}, "apply": facing("saguaro_stub", y)})
        for tip in ("true", "false"):
            cases.append({"when": {"part": "elbow", "side": side, "tip": tip}, "apply": facing("saguaro_bend_tip" if tip == "true" else "saguaro_bend", y)})
    write(ASSETS / "blockstates/saguaro.json", {"multipart": cases})


def barrel_models():
    for name in BARRELS:
        body = column(0, 9, 5, "#side", "#top", "#top")
        body.append(box([4.25, 9, 4.25], [11.75, 10, 11.75], "#top", "north south east west up"))
        # Flowers in a ring around the woolly crown.
        for x, z, h in ((4.2, 4.8, 1.5), (8.4, 3.7, 2), (9.7, 7.8, 1.5), (6.6, 9.6, 2), (3.4, 8.4, 1.7)):
            body.append(box([x, 9.5, z], [x + 2.6, 9.5 + h, z + 2.6], "#bloom", "north south east west up", up=[0, 0, 5, 5],
                            **{f: [0, 5, 5, 8] for f in ("north", "south", "east", "west")}))
        model(name, body, "block/barrel_cactus_side", side="block/barrel_cactus_side", top=f"block/{name}_top", bloom=f"block/{name}_bloom")
        reef.blockstate(name, {"": turned(name)})
        data.item_model(name, "item/" + name)


POT = [([5, 0, 5], [6, 6, 11]), ([10, 0, 5], [11, 6, 11]), ([6, 0, 5], [10, 6, 6]), ([6, 0, 10], [10, 6, 11])]


def pot_model(name, plant, **pictures):
    """A plant that is not two crossed pictures, in the flower pot of the game."""
    pot = [box(low, high, "#flowerpot") for low, high in POT] + [box([6, 0, 6], [10, 4, 10], "#dirt", "up down")]
    write(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/block", "elements": pot + plant,
        "textures": {"particle": "minecraft:block/flower_pot", "flowerpot": "minecraft:block/flower_pot", "dirt": "minecraft:block/dirt"}
        | {k: own(v) for k, v in pictures.items()}})


def models():
    saguaro_models()
    barrel_models()
    data.block_item_model("saguaro", "saguaro_inventory")
    model("saguaro_inventory", column(0, 13, 6, "#side", "#top", "#top")
          + [box([3, 13, 3], [13, 14.5, 13], "#top", "north south east west up"), box([4.5, 14.5, 4.5], [11.5, 15.5, 11.5], "#top", "north south east west up")],
          "block/saguaro_side", side="block/saguaro_side", top="block/saguaro_top")
    for name in FLOWERS:
        data.model(name, "minecraft:block/cross", cross=name)
        data.model(name + "_shut", "minecraft:block/cross", cross=name + "_shut")
        reef.blockstate(name, {f"bloom={n}": {"model": own(f"block/{name}{'' if n else '_shut'}")} for n in range(5)})
        data.item_model(name, "block/" + name)
        potted(name, "flower")
    for name in BARRELS:
        potted(name, "barrel")
        ball = [box([5.5, 4, 5.5], [10.5, 9, 10.5], "#side", "north south east west", **{f: [3, 8, 13, 16] for f in ("north", "south", "east", "west")}),
                box([5.5, 4, 5.5], [10.5, 9, 10.5], "#top", "up", up=[3, 3, 13, 13])]
        ball += [box([x, 8.75, z], [x + 1.8, 10.25, z + 1.8], "#bloom", "north south east west up", up=[0, 0, 5, 5],
                     **{f: [0, 5, 5, 8] for f in ("north", "south", "east", "west")}) for x, z in ((5.8, 6.2), (8.6, 5.9), (8.2, 8.5), (6, 8.6))]
        pot_model("potted_" + name, ball, side="block/barrel_cactus_side", top=f"block/{name}_top", bloom=f"block/{name}_bloom")
    potted("saguaro", "saguaro")
    stem = [box([6, 4, 6], [10, 15, 10], "#side", "north south east west", **{f: [4, 1, 12, 16] for f in ("north", "south", "east", "west")}),
            box([6, 4, 6], [10, 15, 10], "#top", "up", up=[4, 4, 12, 12]), box([6.75, 15, 6.75], [9.25, 16, 9.25], "#top", "north south east west up")]
    pot_model("potted_saguaro", stem, side="block/saguaro_arm", top="block/saguaro_top")


# ---------------------------------------------------------------- drops, recipes, places, names

DRY = ["minecraft:desert", "minecraft:badlands", "minecraft:eroded_badlands", "minecraft:wooded_badlands"]
BADLANDS = DRY[1:]


def drops():
    for name in ("saguaro", *BARRELS, *FLOWERS):
        loot(name, pool(drop(own(name)), condition=INTACT))
    finds = (("minecraft:bone", 5), ("minecraft:clay_ball", 2), ("minecraft:flint", 3), ("minecraft:gold_nugget", 3), ("minecraft:arrow", 2),
             ("minecraft:armadillo_scute", 1), ("minecraft:amethyst_shard", 1), ("minecraft:emerald", 1))
    write(DATA / "loot_table/archaeology/buried_bones.json", {
        "type": "minecraft:archaeology",
        "pools": [{"entries": [drop(item) | ({"weight": weight} if weight > 1 else {}) for item, weight in finds], "rolls": 1}],
        "random_sequence": own("archaeology/buried_bones")})


def recipes():
    recipe("green_dye_from_saguaro", {"type": "minecraft:smelting", "cookingtime": 200, "experience": 1.0, "ingredient": own("saguaro"),
                                      "result": {"id": "minecraft:green_dye"}}, own("saguaro"))
    for name, dye in (("yellow_barrel_cactus", "yellow"), ("pink_barrel_cactus", "pink"), ("desert_lily", "white"), ("sand_verbena", "magenta")):
        recipe(f"{dye}_dye_from_{name}", {"type": "minecraft:crafting_shapeless", "category": "misc", "group": dye + "_dye", "ingredients": [own(name)],
                                          "result": {"id": f"minecraft:{dye}_dye"}}, own(name))
    for name, effect, ticks in (("desert_lily", "fire_resistance", 60), ("sand_verbena", "speed", 100)):
        recipe(f"suspicious_stew_from_{name}", {
            "type": "minecraft:crafting_shapeless", "group": "suspicious_stew",
            "ingredients": ["minecraft:bowl", "#minecraft:mushrooms", "#minecraft:mushrooms", own(name)],
            "result": {"id": "minecraft:suspicious_stew", "components": {
                "minecraft:suspicious_stew_effects": [{"duration": ticks, "id": "minecraft:" + effect}]}}}, own(name))


SURFACE = {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}
OPEN = {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}


def survives(name, **properties):
    return {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
        {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"},
        {"type": "minecraft:would_survive", "state": {"id": own(name)} | ({"properties": properties} if properties else {})}]}}


def patch(name, chance, times, reach):
    write(DATA / f"worldgen/feature/{name}.json", {"type": "minecraft:simple_block", "to_place": {"id": own(name)}})
    # Vanilla's desert is empty, and the badlands a little less so: small clusters with wide bare stretches between.
    for place, one, biomes in ((name, chance, DRY[:1]), (name + "_in_badlands", chance * 2 // 3, BADLANDS)):
        placed(place, name, one_in(one), SQUARE, count(times), reef.around(reach), OPEN, IN_BIOME, survives(name), biomes=biomes)


def places():
    tag((data.NS, "block/saguaro_grows_on"), "#minecraft:sand", "#minecraft:terracotta", "minecraft:coarse_dirt")
    write(DATA / "worldgen/feature/saguaro.json", {"type": own("saguaro")})
    # In the badlands anywhere, in the desert only near its edges.
    placed("saguaro", "saguaro", one_in(2), SQUARE, OPEN, IN_BIOME, biomes=BADLANDS)
    edge = {"type": own("beside_biome"), "reach": 48, "biomes": [
        "minecraft:badlands", "minecraft:eroded_badlands", "minecraft:wooded_badlands", "minecraft:savanna", "minecraft:savanna_plateau",
        "minecraft:windswept_savanna", "minecraft:plains", "minecraft:sunflower_plains", "minecraft:forest"]}
    placed("saguaro_at_the_edge", "saguaro", one_in(3), edge, count(2), SQUARE, OPEN, IN_BIOME, biomes=["minecraft:desert"])
    patch("yellow_barrel_cactus", 42, 4, 4)
    patch("pink_barrel_cactus", 54, 4, 4)
    patch("desert_lily", 36, 6, 4)
    patch("sand_verbena", 30, 8, 5)
    write(DATA / "worldgen/feature/oasis.json", {"type": own("oasis")})
    placed("oasis", "oasis", one_in(180), SQUARE, SURFACE, IN_BIOME, biomes=["minecraft:desert"])
    write(DATA / "worldgen/feature/buried_bones.json", {"type": own("buried_bones"), "finds": own("archaeology/buried_bones")})
    placed("buried_bones", "buried_bones", one_in(200), SQUARE, SURFACE, IN_BIOME, biomes=DRY)
    tag((data.NS, "worldgen/biome/sandstorms"), *DRY)


def names():
    for name in ("saguaro", *BARRELS, *FLOWERS):
        data.lang[f"block.{data.NS}.{name}"] = data.title(name)
        data.lang[f"block.{data.NS}.potted_{name}"] = "Potted " + data.title(name)
    data.lang[f"subtitles.{data.NS}.weather.sandstorm"] = "Sandstorm blows"
    data.lang[f"gamerule.{data.NS}.sandstorms"] = "Sandstorms"
    data.lang[f"gamerule.{data.NS}.sandstorms.description"] = "Whether sandstorms blow over deserts and badlands now and then"
    data.lang["commands.vailor.sandstorm.called"] = "A sandstorm is on its way"
    data.lang["commands.vailor.sandstorm.stopped"] = "The sandstorm dies down"
    data.lang["commands.vailor.sandstorm.off"] = "Sandstorms are switched off by the game rule"
    data.lang["commands.vailor.sandstorm.far"] = "The air is clear. The next sandstorm comes in about %s minutes"
    data.lang["commands.vailor.sandstorm.coming"] = "A sandstorm is about to begin"
    data.lang["commands.vailor.sandstorm.blowing"] = "A sandstorm blows for another %s seconds"
    for name in FLOWERS:
        data.both("small_flowers", own(name))
        tag(("minecraft", "block/washed_away_by_fluids"), own(name))
    for name in (*FLOWERS, *BARRELS):
        tag(("minecraft", "block/bee_attractive"), own(name))
        tag(("minecraft", "item/bee_food"), own(name))
        tag(("minecraft", "block/sword_efficient"), own(name))
    for name in BARRELS:
        data.both("flowers", own(name))
    tag(("minecraft", "block/enderman_holdable"), own("saguaro"))
    tag(("minecraft", "item/camel_food"), own("saguaro"))


# ---------------------------------------------------------------- the wind

def wind():
    """A loop of twelve seconds: a low roar, a hollow howl that wanders, and the hiss of sand."""
    seconds, over = 12, 3
    n, tail = seconds * ms.RATE, over * ms.RATE
    rng = np.random.default_rng(61)
    t = np.arange(n + tail) / ms.RATE

    def band(low, high):
        """Noise with only these pitches in it."""
        spectrum = np.fft.rfft(rng.standard_normal(n + tail))
        pitch = np.fft.rfftfreq(n + tail, 1 / ms.RATE)
        spectrum *= np.exp(-((np.log(np.maximum(pitch, 1)) - math.log(math.sqrt(low * high))) / math.log(high / low)) ** 2 * 4)
        wave = np.fft.irfft(spectrum, n + tail)
        return wave / np.std(wave)

    def gusts(*parts):
        return 0.6 + sum(size * np.sin(2 * np.pi * t / length + start) for size, length, start in parts)

    wave = (band(60, 260) * gusts((0.2, 6, 0.4), (0.1, 2.9, 2)) + 0.38 * band(330, 520) * np.maximum(0, gusts((0.35, 4.6, 1.1), (0.2, 7.7, 0)))
            + 0.16 * band(2400, 7000) * gusts((0.25, 3.7, 2.2), (0.15, 1.3, 1)))
    # The end runs into the beginning.
    fade = np.linspace(0, 1, tail)
    wave[:tail] = wave[:tail] * np.sqrt(fade) + wave[n:] * np.sqrt(1 - fade)
    ms.OUT = ASSETS / "sounds/weather"
    ms.OUT.mkdir(parents=True, exist_ok=True)
    ms.save("sandstorm", wave[:n], 0.6)


# ---------------------------------------------------------------- pictures to judge by

def contact_sheet():
    flat = ["block/saguaro_side", "block/saguaro_arm", "block/saguaro_top", "block/saguaro_blossom", "block/barrel_cactus_side", "block/yellow_barrel_cactus_top",
            "item/yellow_barrel_cactus", "item/pink_barrel_cactus", "block/desert_lily", "block/desert_lily_shut", "block/sand_verbena", "block/sand_verbena_shut",
            "particle/sand_wisp_0", "particle/sand_wisp_1", "particle/sand_wisp_2", "block/pink_barrel_cactus_bloom"]
    solid = ["saguaro_tip", "saguaro_tip_bloom", "saguaro_bend", "saguaro_arm_tip", "yellow_barrel_cactus", "pink_barrel_cactus"]
    sheet = Image.new("RGB", (8 * 170, 350 + 240), (219, 207, 163))
    for i, name in enumerate(flat):
        picture = reef.textures[name].resize((160, 160), Image.NEAREST)
        sheet.paste(picture, (i % 8 * 170, i // 8 * 170), picture)
    for i, name in enumerate(solid):
        sheet.paste(reef.render(name, 226), (i * 228, 350))
    sheet.save(reef.HERE / "dry_scenery_contact_sheet.png")


if __name__ == "__main__":
    saguaro()
    barrels()
    flowers()
    grains()
    models()
    drops()
    recipes()
    places()
    names()
    wind()
    data.write_tags()
    data.write_lang()
    contact_sheet()

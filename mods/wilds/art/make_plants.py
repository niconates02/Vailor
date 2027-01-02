"""Writes the data and models of every plant: what it looks like, drops, makes, and where it grows.

Run from mods/wilds: python art/make_plants.py
The names here must match WildsPlants.java; the in-game test PlantDataTest fails if they drift apart.
Tags shared with other mods' or creatures' entries are added to, never replaced.
"""
import json
from pathlib import Path

NS = "vailor_wilds"
RES = Path(__file__).parent.parent / "src/main/resources"
ASSETS, DATA = RES / "assets" / NS, RES / "data" / NS
VANILLA_TAGS = RES / "data/minecraft/tags"

tags = {}
lang = {}


def own(name):
    return f"{NS}:{name}"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent="\t") + "\n", encoding="utf-8", newline="\n")


def tag(path, *values):
    """path is below a tags folder, for example ('minecraft', 'block/flowers')."""
    tags.setdefault(path, []).extend(values)


def both(name, *values):
    tag(("minecraft", "block/" + name), *values)
    tag(("minecraft", "item/" + name), *values)


# ---------------------------------------------------------------- the plants

# Habitats, as biome tags or ids. "c:" tags also pick up biomes that other mods add.
PLAINS, FOREST, BIRCH, DARK, FLOWERS = "#c:is_plains", "minecraft:forest", "#c:is_birch_forest", "#c:is_dark_forest", "#c:is_flower_forest"
TAIGA, JUNGLE, SAVANNA, SWAMP, RIVER = "#c:is_taiga", "#c:is_jungle", "#c:is_savanna", "#c:is_swamp", "#c:is_river"
DESERT, BADLANDS, WINDSWEPT, OCEAN, MUSHROOM = "#c:is_desert", "#c:is_badlands", "#c:is_windswept", "#c:is_ocean", "#c:is_mushroom"
MEADOW, CHERRY, DAPPLED, PALE = "minecraft:meadow", "minecraft:cherry_grove", "minecraft:dappled_forest", "minecraft:pale_garden"
GROVE, SLOPES, STONY = "minecraft:grove", "minecraft:snowy_slopes", "minecraft:stony_peaks"


def patch(biomes, one_in, tries, spread=6):
    """A patch in one of so many chunks. Most tries on fitting ground succeed, so tries is close to the plant count."""
    return {"biomes": biomes, "one_in": one_in, "tries": tries, "spread": spread, "where": "land"}


def beside(where):
    """Also in the water next to that biome: the river there is the same biome as every other river."""
    return where | {"biomes": where["biomes"] + ["minecraft:river"], "beside": where["biomes"]}


def water(biomes, one_in, tries, spread=5):
    return patch(biomes, one_in, tries, spread) | {"where": "surface"}


def bed(biomes, one_in, tries, spread=6):
    return patch(biomes, one_in, tries, spread) | {"where": "bed"}


# name: (kind, extra facts, where it grows)
PLANTS = {
    "lavender": ("flower", {"dye": "purple", "stew": ("regeneration", 100)}, patch([PLAINS, MEADOW, CHERRY], 9, 26)),
    "bluebell": ("flower", {"dye": "blue", "stew": ("night_vision", 100)}, patch([FOREST, BIRCH, FLOWERS], 5, 30, 7)),
    "heather": ("flower", {"dye": "magenta", "stew": ("jump_boost", 100)}, patch([WINDSWEPT, TAIGA], 5, 30, 7)),
    "snowdrop": ("flower", {"dye": "white", "stew": ("speed", 100)}, patch(["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_taiga", GROVE, SLOPES], 7, 16, 5)),
    "edelweiss": ("flower", {"dye": "white", "stew": ("resistance", 80)}, patch([MEADOW, STONY, SLOPES, WINDSWEPT], 8, 10, 5)),
    "desert_marigold": ("flower", {"dye": "yellow", "stew": ("saturation", 7)}, patch([DESERT, BADLANDS], 15, 14)),
    "moth_orchid": ("flower", {"dye": "pink", "stew": ("slow_falling", 120)}, patch([JUNGLE], 4, 10, 5)),
    "tiger_orchid": ("flower", {"dye": "orange", "stew": ("strength", 80)}, patch([JUNGLE, "minecraft:mangrove_swamp"], 5, 10, 5)),
    "ghost_pipe": ("flower", {"dye": "light_gray", "stew": ("invisibility", 120)}, patch([DARK, PALE], 5, 9, 4)),

    "foxglove": ("tall", {"dye": "magenta"}, patch([FOREST, DARK, BIRCH, FLOWERS], 8, 12, 5)),
    "fireweed": ("tall", {"dye": "pink"}, patch([TAIGA, DAPPLED, "minecraft:windswept_forest"], 8, 20)),
    "red_hot_poker": ("tall", {"dye": "red"}, patch([SAVANNA], 7, 10, 5)),
    "bird_of_paradise": ("tall", {"dye": "orange"}, patch([JUNGLE], 5, 10, 5)),
    "cattail": ("reed", {"dye": "brown"}, patch([RIVER, SWAMP], 2, 36, 7) | {"where": "shore"}),

    "autumn_cattail": ("reed", {"dye": "brown"}, beside(patch([DAPPLED], 1, 40, 7) | {"where": "shore"})),

    "clover": ("clover", {}, patch([PLAINS, MEADOW, FOREST, FLOWERS, CHERRY], 6, 30, 6)),
    "bracken": ("undergrowth", {}, patch([FOREST, BIRCH, TAIGA, DAPPLED], 3, 22, 7)),
    "autumn_fern": ("undergrowth", {"seeds": True}, patch([DAPPLED], 2, 22, 7)),
    "moss_campion": ("cushion", {"dye": "pink"}, patch([STONY, SLOPES, "minecraft:jagged_peaks", "minecraft:frozen_peaks", "minecraft:windswept_gravelly_hills"], 3, 12)),

    "gorse": ("shrub", {"dye": "yellow"}, patch([WINDSWEPT, PLAINS, "minecraft:stony_shore"], 9, 12, 5)),
    "dog_rose": ("shrub", {"dye": "pink"}, patch([FOREST, PLAINS, FLOWERS], 9, 8, 4)),
    "hydrangea": ("shrub", {"dye": "light_blue"}, patch([FLOWERS, CHERRY, DARK], 6, 9, 4)),

    "water_lettuce": ("floating", {}, water([SWAMP, JUNGLE, RIVER], 6, 14)),
    "lotus": ("floating", {"dye": "pink"}, water([SWAMP, JUNGLE, CHERRY], 5, 9)),
    "duckweed": ("floating", {"dye": "lime"}, water([SWAMP, RIVER, FOREST], 3, 32)),
    "sargassum": ("floating", {}, water(["minecraft:warm_ocean", "minecraft:lukewarm_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:ocean", "minecraft:deep_ocean"], 20, 40, 7)),
    "red_drifting_leaves": ("floating", {}, beside(water([DAPPLED], 3, 12, 6) | {"under_trees": True})),
    "orange_drifting_leaves": ("floating", {}, beside(water([DAPPLED], 3, 12, 6) | {"under_trees": True})),
    "yellow_drifting_leaves": ("floating", {}, beside(water([DAPPLED], 3, 12, 6) | {"under_trees": True})),
    "sea_lettuce": ("submerged", {}, bed([OCEAN], 3, 20)),
    "pondweed": ("submerged", {}, bed([RIVER, SWAMP], 2, 24)),

    "aloe": ("pickable", {"crop": "aloe_leaf"}, patch([DESERT, SAVANNA, BADLANDS], 12, 6, 4)),
    "prickly_pear": ("pickable", {"crop": "prickly_pear_fruit"}, patch([DESERT, BADLANDS], 16, 7, 5)),
    "cranberry": ("pickable", {"crop": "cranberries"}, beside(patch([DAPPLED], 1, 110, 7) | {"bank": 3})),
    "tumbleweed": ("tumbleweed", {}, patch([DESERT, BADLANDS], 5, 4, 7)),

    "ivy": ("climber", {}, {"biomes": [FOREST, BIRCH, DARK, FLOWERS], "one_in": 2, "trunks": 3, "height": 6}),
    "honeysuckle": ("climber", {}, {"biomes": [FOREST, FLOWERS, CHERRY, BIRCH], "one_in": 6, "trunks": 2, "height": 5}),

    "fly_agaric": ("mushroom", {"dye": "red"}, patch([TAIGA, BIRCH, MUSHROOM], 7, 8, 5)),
    "ink_cap": ("mushroom", {"dye": "black"}, patch([PLAINS, SWAMP, DARK, MUSHROOM, FOREST], 12, 8, 4)),
    "foxfire": ("mushroom", {}, {"biomes": ["#c:is_overworld"], "where": "cave", "count": 6, "tries": 8, "spread": 3}),
}

UNPOTTED = {"tall", "reed", "cushion", "floating", "submerged", "tumbleweed", "climber"}
UNPOTTED_NAMES = {"prickly_pear", "cranberry"}
SOIL = "#minecraft:supports_vegetation"
GROUNDS = {
    "soil": [SOIL],
    "dry": ["#minecraft:supports_dry_vegetation"],
    "alpine": [SOIL, "#minecraft:base_stone_overworld", "minecraft:gravel", "minecraft:calcite", "minecraft:snow_block"],
    "snowy": [SOIL, "minecraft:snow_block"],
    "shade": [SOIL],
    "cave": [SOIL, "#minecraft:base_stone_overworld", "#minecraft:logs", "minecraft:sculk", "minecraft:dripstone_block", "minecraft:calcite"],
    "marsh": [SOIL, "#minecraft:sand", "minecraft:gravel", "minecraft:clay"],
}


# ---------------------------------------------------------------- how plants look

def model(name, parent, **textures):
    write(ASSETS / f"models/block/{name}.json", {"parent": parent, "textures": {k: own("block/" + v) for k, v in textures.items()}})


def blockstate(name, variants):
    write(ASSETS / f"blockstates/{name}.json", {"variants": variants})


def item_model(name, *layers):
    write(ASSETS / f"models/item/{name}.json",
          {"parent": "minecraft:item/generated", "textures": {f"layer{i}": own(t) for i, t in enumerate(layers)}})
    write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": own("item/" + name)}})


def block_item_model(name, block_model):
    write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": own("block/" + block_model)}})


def box(low, high, texture, faces="north south east west up down"):
    return {"from": low, "to": high, "faces": {f: {"texture": texture} for f in faces.split()}}


def shape(name, elements, **textures):
    textures.setdefault("particle", next(iter(textures.values())))
    write(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/block", "ambientocclusion": False,
        "textures": {k: own("block/" + v) for k, v in textures.items()}, "elements": elements})


def sheet(height, texture, inset=0, turn=None):
    """A flat leaf lying on the water, seen from both sides."""
    plane = {"from": [inset, height, inset], "to": [16 - inset, height, 16 - inset],
             "faces": {"up": {"uv": [0, 0, 16, 16], "texture": texture}, "down": {"uv": [0, 16, 16, 0], "texture": texture}}}
    if turn:
        plane["rotation"] = {"origin": [8, height, 8], "axis": "y", "angle": turn}
    return plane


def crossed(texture, low, high, bottom, top):
    def plane(a, b, faces):
        return {"from": a, "to": b, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45},
                "shade_direction_override": "up",
                "faces": {f: {"uv": [0, 0, 16, 16], "texture": texture} for f in faces}}
    return [plane([low, bottom, 8], [high, top, 8], ("north", "south")), plane([8, bottom, low], [8, top, high], ("west", "east"))]


def turned(name):
    """The same model in four directions, so patches do not repeat."""
    return [{"model": own("block/" + name)}] + [{"model": own("block/" + name), "y": y} for y in (90, 180, 270)]


def look(name, kind):
    cross = "minecraft:block/cross"
    if kind in ("tall", "reed"):
        for half in ("top", "bottom"):
            model(f"{name}_{half}", cross, cross=f"{name}_{half}")
        blockstate(name, {"half=lower": {"model": own(f"block/{name}_bottom")}, "half=upper": {"model": own(f"block/{name}_top")}})
        item_model(name, f"block/{name}_top")
    elif kind == "climber":
        model(name, "minecraft:block/vine", vine=name, particle=name)
        sides = (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}), ("up", {"x": 270}))
        write(ASSETS / f"blockstates/{name}.json", {"multipart": [
            {"apply": {"model": own("block/" + name)} | ({"uvlock": True} | turn if turn else {}), "when": {side: "true"}}
            for side, turn in sides]})
        item_model(name, f"block/{name}")
    elif kind == "floating":
        layers = {"water_lettuce": [sheet(0.25, "#leaf"), sheet(1.5, "#leaf", 3, 45)],
                  "lotus": [sheet(0.25, "#leaf")] + crossed("#bloom", 2, 14, 0.25, 12.25)}
        extra = {"bloom": "lotus_bloom"} if name == "lotus" else {}
        shape(name, layers.get(name, [sheet(0.25, "#leaf")]), leaf=name, **extra)
        blockstate(name, {"": turned(name)})
        item_model(name, *([f"block/{name}", "block/lotus_bloom"] if extra else [f"block/{name}"]))
    elif kind == "cushion":
        shape(name, [box([2, 0, 2], [14, 3, 14], "#all"), box([4, 3, 4], [12, 5, 12], "#all", "north south east west up")], all=name)
        blockstate(name, {"": turned(name)})
        block_item_model(name, name)
    elif kind == "tumbleweed":
        # Three boxes through each other make a rounder ball than one.
        balls = [box([2, 2, 4], [14, 10, 12], "#all"), box([4, 2, 2], [12, 10, 14], "#all"), box([4, 0, 4], [12, 12, 12], "#all")]
        shape(name, balls + crossed("#all", 1, 15, 0, 12), all=name)
        blockstate(name, {"": turned(name)})
        block_item_model(name, name)
    elif name == "prickly_pear":
        pads = [box([3, 0, 6.5], [13, 9, 9.5], "#pad"), box([0.5, 8, 7], [7.5, 15, 9], "#pad"),
                box([9, 9, 7], [15, 14, 9], "#pad"), box([7, 4, 9.5], [9, 10, 14], "#pad")]
        fruit = [box([x, y, z], [x + 2, y + 2, z + 2], "#fruit") for x, y, z in ((1, 15, 7), (4.5, 15, 7), (10, 14, 7), (13, 14, 7), (7, 10, 11))]
        shape("prickly_pear", pads, pad=name)
        shape("prickly_pear_ripe", pads + fruit, pad=name, fruit="prickly_pear_crown")
        blockstate(name, {f"ripe={ripe}": turned(name + end) for ripe, end in (("false", ""), ("true", "_ripe"))})
        block_item_model(name, name + "_ripe")
    elif kind == "pickable":
        model(name, cross, cross=name)
        model(name + "_ripe", cross, cross=name + "_ripe")
        blockstate(name, {"ripe=false": {"model": own("block/" + name)}, "ripe=true": {"model": own(f"block/{name}_ripe")}})
        item_model(name, f"block/{name}_ripe")
    else:
        model(name, cross, cross=name)
        blockstate(name, {"": {"model": own("block/" + name)}})
        item_model(name, f"block/{name}")


# ---------------------------------------------------------------- what plants drop

INTACT = {"type": "minecraft:survives_explosion"}
CAREFUL = {"type": "minecraft:any_of", "terms": ["minecraft:tool/can_shear", "minecraft:tool/can_silk_touch"]}


def is_state(name, **state):
    return {"type": "minecraft:match_block", "blocks": own(name), "state": state}


def drop(item_id, **more):
    return {"type": "minecraft:item", "name": item_id} | more


def loot(name, *pools):
    write(DATA / f"loot_table/blocks/{name}.json",
          {"type": "minecraft:block", "pools": list(pools), "random_sequence": own("blocks/" + name)})


def pool(*entries, condition=None):
    return ({"condition": condition} if condition else {}) | {"entries": list(entries), "rolls": 1}


def between(low, high):
    return {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}


def drops(name, kind, facts):
    me = drop(own(name))
    if kind in ("tall", "reed"):
        loot(name, pool(me | {"condition": is_state(name, half="lower")}, condition=INTACT))
    elif kind == "clover":
        lucky = drop(own("four_leaf_clover"), condition={
            "type": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.01, 0.015, 0.02, 0.03]})
        loot(name, pool({"type": "minecraft:alternatives", "children": [lucky, me]}, condition=INTACT))
    elif "seeds" in facts:  # as the vanilla fern
        seeds = drop("minecraft:wheat_seeds", condition={"type": "minecraft:random_chance", "chance": 0.125}, modifier=[
            {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:uniform_bonus_count",
             "parameters": {"bonusMultiplier": 2}}, {"type": "minecraft:explosion_decay"}])
        loot(name, pool({"type": "minecraft:alternatives", "children": [me | {"condition": "minecraft:tool/can_shear"}, seeds]}))
    elif kind in ("undergrowth", "submerged", "climber"):
        loot(name, pool(me, condition=CAREFUL))
    elif kind == "tumbleweed":
        loot(name, pool({"type": "minecraft:alternatives", "children": [
            me | {"condition": CAREFUL}, drop("minecraft:stick", modifier=between(0, 2))]}, condition=INTACT))
    elif kind == "pickable":
        loot(name, pool(me, condition=INTACT),
             pool(drop(own(facts["crop"]), condition=is_state(name, ripe="true"), modifier=between(1, 2))))
    else:
        loot(name, pool(me, condition=INTACT))


def potted(name, kind):
    pot = "potted_" + name
    model(pot, "minecraft:block/flower_pot_cross", plant=name)
    blockstate(pot, {"": {"model": own("block/" + pot)}})
    loot(pot, pool(drop("minecraft:flower_pot"), condition=INTACT), pool(drop(own(name)), condition=INTACT))
    tag(("minecraft", "block/flower_pots"), own(pot))


# ---------------------------------------------------------------- what plants make

def recipe(name, value, unlocked_by):
    write(DATA / f"recipe/{name}.json", value)
    write(DATA / f"advancement/recipes/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": own(name)}},
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlocked_by}]}}},
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": [own(name)]}})


def makes(name, kind, facts):
    if "dye" in facts:
        dye = facts["dye"] + "_dye"
        recipe(f"{dye}_from_{name}", {
            "type": "minecraft:crafting_shapeless", "group": dye, "ingredients": [own(name)],
            "result": {"count": 2 if kind in ("tall", "shrub") else 1, "id": "minecraft:" + dye}}, own(name))
    if "stew" in facts:
        effect, ticks = facts["stew"]
        recipe(f"suspicious_stew_from_{name}", {
            "type": "minecraft:crafting_shapeless", "group": "suspicious_stew",
            "ingredients": ["minecraft:bowl", "#minecraft:mushrooms", "#minecraft:mushrooms", own(name)],
            "result": {"id": "minecraft:suspicious_stew", "components": {
                "minecraft:suspicious_stew_effects": [{"duration": ticks, "id": "minecraft:" + effect}]}}}, own(name))


# ---------------------------------------------------------------- where plants grow

def spread(reach):
    return {"type": "minecraft:trapezoid", "min": -reach, "max": reach, "plateau": 0}


def grows(name, kind, where):
    tag((NS, "worldgen/biome/grows/" + name), *where["biomes"])
    if kind == "climber":
        write(DATA / f"worldgen/feature/{name}.json", {
            "type": own("climber"), "climber": own(name), "trunks": where["trunks"], "height": where["height"]})
        write(DATA / f"worldgen/placed_feature/{name}.json", {"feature": own(name), "placement": [
            {"type": "minecraft:rarity_filter", "chance": where["one_in"]}, {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]})
        return
    state = {"tall": {"half": "lower"}, "reed": {"half": "lower", "waterlogged": "false"}}.get(kind)
    if kind == "pickable":
        state = {"ripe": "true"}
    write(DATA / f"worldgen/feature/{name}.json", {
        "type": "minecraft:simple_block", "to_place": {"id": own(name)} | ({"properties": state} if state else {})})

    air = {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}
    in_water = {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}
    free = {"bed": in_water, "shore": {"type": "minecraft:any_of", "predicates": [air, in_water]}}.get(where["where"], air)
    tries = {"type": "minecraft:count", "count": where["tries"]}
    if where["where"] == "cave":
        placement = [
            {"type": "minecraft:count", "count": where["count"]}, {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 8}, "max_inclusive": {"absolute": 40}}},
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 12,
             "target_condition": {"type": "minecraft:solid"}, "allowed_search_condition": air},
            {"type": "minecraft:offset", "x": 0, "y": 1, "z": 0}, {"type": "minecraft:biome"},
            tries, {"type": "minecraft:offset", "x": spread(where["spread"]), "y": spread(1), "z": spread(where["spread"])}]
    else:
        # The height is looked up after spreading out, so patches follow the ground on slopes.
        heightmap = {"surface": "MOTION_BLOCKING", "land": "MOTION_BLOCKING_NO_LEAVES"}.get(where["where"], "OCEAN_FLOOR")
        if "under_trees" in where:
            heightmap = "MOTION_BLOCKING_NO_LEAVES"
        near = [{"type": "minecraft:heightmap", "heightmap": heightmap},
                {"type": own("beside_biome"), "biomes": where["beside"], "reach": 32}] if "beside" in where else []
        placement = [
            {"type": "minecraft:rarity_filter", "chance": where["one_in"]}, {"type": "minecraft:in_square"}, *near, tries,
            {"type": "minecraft:offset", "x": spread(where["spread"]), "y": 0, "z": spread(where["spread"])},
            {"type": "minecraft:heightmap", "heightmap": heightmap}, {"type": "minecraft:biome"}]
    if "bank" in where:
        reach = range(-where["bank"], where["bank"] + 1)
        free = {"type": "minecraft:all_of", "predicates": [free, {"type": "minecraft:any_of", "predicates": [
            {"type": "minecraft:matching_fluids", "fluids": "minecraft:water", "offset": [x, -1, z]}
            for x in reach for z in reach if 0 < abs(x) + abs(z) <= where["bank"]]}]}
    placement.append({"type": "minecraft:block_predicate_filter", "predicate": free})
    write(DATA / f"worldgen/placed_feature/{name}.json", {"feature": own(name), "placement": placement})


# ---------------------------------------------------------------- which vanilla rules apply

def joins(name, kind):
    me = own(name)
    if kind == "flower":
        both("small_flowers", me)
        tag(("minecraft", "worldgen/feature/can_spawn_from_bone_meal"), me)
    if kind in ("flower", "tall", "shrub", "cushion", "clover") or name in ("lotus", "honeysuckle"):
        if kind != "flower":  # small flowers are flowers already
            both("flowers", me)
        tag(("minecraft", "block/bee_attractive"), me)
        tag(("minecraft", "item/bee_food"), me)
    if kind in ("undergrowth", "clover", "submerged", "climber"):
        tag(("minecraft", "block/replaceable"), me)
        tag(("minecraft", "block/replaceable_by_trees"), me)
    if kind == "climber":
        tag(("minecraft", "block/climbable"), me)
        tag(("minecraft", "block/mineable/axe"), me)
    else:
        tag(("minecraft", "block/sword_efficient"), me)
    if name == "autumn_fern":
        for rule in ("edible_for_sheep", "replaceable_by_mushrooms"):
            tag(("minecraft", "block/" + rule), me)
    if kind not in ("reed", "submerged"):  # those two hold water themselves; without the tag the others would stop it like a wall
        tag(("minecraft", "block/washed_away_by_fluids"), me)
    if name == "ink_cap":
        tag(("minecraft", "item/mushrooms"), me)


def title(name):
    if name == "cranberry":
        return "Cranberry Bush"  # the berries are an item of their own
    return " ".join(w if w in ("of",) else w.capitalize() for w in name.split("_"))


def write_tags():
    for (space, path), values in tags.items():
        file = RES / "data" / space / "tags" / (path + ".json")
        old = json.loads(file.read_text(encoding="utf-8")) if file.exists() and not (space == NS) else {"values": []}
        old["values"] += [v for v in dict.fromkeys(values) if v not in old["values"]]
        write(file, old)


def write_lang():
    """Adds missing names just before the closing brace and leaves every other line alone."""
    file = ASSETS / "lang/en_us.json"
    text = file.read_text(encoding="utf-8")
    known = json.loads(text)
    lines = [f"\t{json.dumps(k)}: {json.dumps(v)}" for k, v in lang.items() if k not in known]
    if lines:
        body = text.rstrip()[:-1].rstrip()
        file.write_text(body + ",\n" + ",\n".join(lines) + "\n}\n", encoding="utf-8", newline="\n")


def plants():
    for name, (kind, facts, where) in PLANTS.items():
        look(name, kind)
        drops(name, kind, facts)
        makes(name, kind, facts)
        grows(name, kind, where)
        joins(name, kind)
        lang[f"block.{NS}.{name}"] = title(name)
        if kind not in UNPOTTED and name not in UNPOTTED_NAMES:
            potted(name, kind)
            lang[f"block.{NS}.potted_{name}"] = "Potted " + title(name)
    for name, values in GROUNDS.items():
        tag((NS, "block/plant_ground/" + name), *values)
    for name in ("aloe_leaf", "prickly_pear_fruit", "cranberries", "four_leaf_clover"):
        item_model(name, "item/" + name)
        lang[f"item.{NS}.{name}"] = {"four_leaf_clover": "Four-Leaf Clover"}.get(name, title(name))
    lang[f"entity.{NS}.tumbleweed"] = "Tumbleweed"
    lang[f"itemGroup.{NS}.plants"] = "Wild Plants"


if __name__ == "__main__":
    plants()
    write_tags()
    write_lang()

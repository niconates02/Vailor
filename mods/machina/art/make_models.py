"""Writes the models of everything that turns, and the plain data files. Run from anywhere: python make_models.py

Everything under block/moving stands on its axis, the vertical line through the middle of the block.
The client lays it along the real axis and turns it.
"""
import json
import math
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets/vailor_machina"
DATA = RES / "data"
NS = "vailor_machina:"
OPPOSITE_ROWS = ("north", "east", "south", "west")


CUTS = ("planks", "slabs", "stairs", "sticks")


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent="\t") + "\n", encoding="utf-8")


def box(start, end, texture, caps=None, turn=0, uv=None):
    """A cuboid from start to end in pixels, turned about the axis. Texture pixels keep their size."""
    size = [e - s for s, e in zip(start, end)]
    faces = {}
    for face, (w, h) in {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}.items():
        width, height = min(16, size[w]), min(16, size[h])
        area = [0, 0, width, height]
        if uv and face in uv:
            area = uv[face]
        faces[face] = {"uv": [round(v, 3) for v in area], "texture": "#" + (caps if caps and face in ("up", "down") else texture)}
    element = {"from": [round(v, 3) for v in start], "to": [round(v, 3) for v in end], "faces": faces}
    if turn:
        element["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": turn}
    return element


def model(name, elements, particle, **textures):
    used = {key: NS + "block/" + value for key, value in textures.items()}
    used["particle"] = NS + "block/" + particle
    write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
                                                "textures": used, "elements": elements})


def beam(low, high):
    sides = {face: [i * 4, 16 - high, i * 4 + 4, 16 - low] for i, face in enumerate(OPPOSITE_ROWS)}
    sides["up"] = sides["down"] = [6, 6, 10, 10]
    return box((6, low, 6), (10, high, 10), "shaft", "end", uv=sides)


def ring(inner, outer, count, low, high, texture, first=0.0):
    """Straight staves joined into a ring. Every other one stands a hair prouder, so no two faces share a plane."""
    half = outer * math.tan(math.pi / count)
    staves = []
    for i in range(count):
        proud = 0.0 if i % 2 else 0.3
        staves.append(box((8 - half, low - proud, 8 - outer), (8 + half, high + proud, 8 - inner), texture, turn=first + i * 360 / count))
    return staves


def wheel(teeth, inner, rim, tip, spokes):
    """Teeth point along the block's axes, starting with north, which is what the meshing rule expects."""
    parts = ring(inner, rim, teeth, 6, 10, "wood")
    for i in range(teeth):
        parts.append(box((6.8, 6.6, 8 - tip), (9.2, 9.4, 8 - rim + 0.8), "dark", turn=i * 360 / teeth))
    for i in range(spokes):
        parts.append(box((6.7, 6.9 + 0.12 * i, 8 - inner - 0.6), (9.3, 9.1 - 0.12 * i, 8 + inner + 0.6), "dark", turn=i * 180 / spokes))
    parts.append(box((5, 5.4, 5), (11, 10.6, 11), "iron"))
    return parts


def water_wheel():
    parts = [beam(0, 16)]
    for low in (2, 12):
        parts += ring(13.5, 16.5, 8, low, low + 2, "dark")
        for i in range(2):
            parts.append(box((6.8, low + 0.3 + i * 0.1, -6), (9.2, low + 1.7 - i * 0.1, 22), "wood", turn=i * 90))
    for i in range(8):
        parts.append(box((7.2, 1, -14.5), (8.8, 15, -6.5), "wood", turn=i * 45 + 22.5))
    parts.append(box((5, 1.5, 5), (11, 14.5, 11), "iron"))
    return parts


COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
          "brown", "green", "red", "black"]
SAILS = ["sail"] + [f"{color}_sail" for color in COLORS]


def sail(depth_low, depth_high):
    beam_low, beam_high = depth_low - 1, depth_high + 1
    return [box((1, 0, 7.6), (15, 16, 8.4), "sail", uv={"north": [1, 0, 15, 16], "south": [1, 0, 15, 16]}),
            box((7, 0, beam_low), (9, 16, beam_high), "wood")]


def models():
    model("moving/shaft", [beam(0, 16)], "gear_wood", shaft="shaft", end="shaft_end")
    model("moving/half_shaft", [beam(8, 16)], "gear_wood", shaft="shaft", end="shaft_end")
    model("moving/shaft_end", [box((5, 15.2, 5), (11, 16.4, 11), "iron")], "iron_fitting", iron="iron_fitting")
    wheels = {"wood": "gear_wood", "dark": "dark_wood", "iron": "iron_fitting"}
    model("moving/small_wheel", wheel(8, 4.2, 7.0, 8.6, 2), "gear_wood", **wheels)
    model("moving/large_wheel", wheel(16, 11.4, 14.8, 16.4, 4), "gear_wood", **wheels)
    model("moving/crank", [beam(0, 11), box((6.5, 8.5, 6.5), (9.5, 10.5, 15), "dark"),
                           box((6.8, 10.5, 12), (9.2, 16, 14.4), "wood"), box((5.4, 7.8, 5.4), (10.6, 11.2, 10.6), "iron")],
          "gear_wood", shaft="shaft", end="shaft_end", **wheels)
    full = {"up": [0, 0, 16, 16], "down": [0, 0, 16, 16]}
    model("moving/runner_stone", [box((1.5, 8.2, 1.5), (14.5, 12.4, 14.5), "side", "stone", uv=full), beam(12, 16),
                                  box((5, 12.2, 6.6), (11, 13.4, 9.4), "iron")],
          "runner_stone", side="runner_stone_side", stone="runner_stone", shaft="shaft", end="shaft_end", iron="iron_fitting")
    model("moving/water_wheel", water_wheel(), "gear_wood", shaft="shaft", end="shaft_end", **wheels)
    model("moving/mill_hub", [beam(0, 4), box((2, 3, 2), (14, 13, 14), "wood"), box((4, 13, 4), (12, 15, 12), "dark"),
                              box((6, 15, 6), (10, 16.6, 10), "iron"), box((0, 6, 5.5), (16, 10, 10.5), "dark"),
                              box((5.5, 6.1, 0), (10.5, 9.9, 16), "dark")],
          "gear_wood", shaft="shaft", end="shaft_end", **wheels)
    model("moving/sail", sail(7.6, 8.4), "sail", sail="sail", wood="gear_wood")
    model("sail", sail(7.6, 8.4), "sail", sail="sail", wood="gear_wood")
    for color in COLORS:
        for place in ("moving/", ""):
            model(f"{place}{color}_sail", sail(7.6, 8.4), f"{color}_sail", sail=f"{color}_sail", wood="gear_wood")
    model("corner_gearbox", [box((2, 2, 2), (14, 14, 14), "side", uv={f: [0, 0, 16, 16] for f in OPPOSITE_ROWS + ("up", "down")})],
          "gearbox", side="gearbox")
    for name in ("clutch", "clutch_powered"):
        model(name, [box((2, 2, 2), (14, 14, 14), "side", uv={f: [0, 0, 16, 16] for f in OPPOSITE_ROWS + ("up", "down")})],
              name, side=name)
    model("millstone", [box((0, 0, 0), (16, 8, 16), "side", "top", uv={**full, **{f: [0, 8, 16, 16] for f in OPPOSITE_ROWS}})],
          "millstone_side", side="millstone_side", top="millstone_bed")
    for cut in CUTS:
        bench = box((0, 0, 0), (16, 10, 16), "wood", "top", uv={**full, **{f: [0, 3, 16, 13] for f in OPPOSITE_ROWS}})
        bench["faces"]["north"] = {"uv": [0, 0, 16, 16], "texture": "#front"}
        model("sawmill_" + cut, [bench, box((1, 10, 6.5), (3, 16, 9.5), "dark"), box((13, 10, 6.5), (15, 16, 9.5), "dark")],
              "gear_wood", front="sawmill_" + cut, top="sawmill_top", **wheels)
    strip = {"east": [0, 0, 4, 9], "west": [0, 0, 4, 9], "north": [1, 0, 2, 9], "south": [1, 0, 2, 9]}
    blades = [box((x - 0.3, 6.5, 6), (x + 0.3, 15.5, 10), "blade", uv=strip) for x in (4.5, 8, 11.5)]
    model("moving/saw_frame", blades + [box((3, 15, 7), (13, 17, 9), "dark"), box((7, 14.7, 6.6), (9, 17.3, 9.4), "iron")],
          "gear_wood", blade="saw_blade", **wheels)
    for name in ("belt", "belt_rising"):
        model(name, belt(name == "belt_rising"), "gear_wood", leather="belt_top", **wheels)
    slats = [box((2.2, 11, z - 0.6), (13.8, 11.5, z + 0.6), "slat") for z in (0, 4, 8, 12)]
    model("moving/belt_slats", slats, "belt_slat", slat="belt_slat")
    leather = {"leather": "bellows_leather", **wheels}
    base, fold, lid = bellows()
    model("bellows", base, "gear_wood", **leather)
    model("moving/bellows_fold", fold, "gear_wood", **leather)
    model("moving/bellows_lid", lid, "gear_wood", **leather)
    model("windlass", [
        *[box((x, 0, 1), (x + 2, 3, 15), "dark") for x in (0, 14)],
        *[box((x + 0.1, 3, 5), (x + 1.9, 13, 11), "wood") for x in (0, 14)],
        box((2, 0, 1.2), (14, 2, 3.2), "dark"), box((2, 0, 12.8), (14, 2, 14.8), "dark")], "gear_wood", **wheels)
    # The drum lies along the shaft. It is drawn standing.
    model("moving/windlass_drum", [
        box((5.5, 2, 5.5), (10.5, 14, 10.5), "wood"), box((5, 3, 5), (11, 13, 11), "rope"),
        *[box((3.5, y, 3.5), (12.5, y + 1, 12.5), "dark") for y in (2.2, 12.8)]], "gear_wood", rope="rope", **wheels)
    model("moving/rope", [box((7.25, 0, 7.25), (8.75, 16, 8.75), "rope")], "rope", rope="rope")
    for name, particle in {"wooden_part": "gear_wood"}.items():
        write(ASSETS / f"models/block/{name}.json", {"textures": {"particle": NS + "block/" + particle}})


def belt(rising):
    """Runs north. A rising belt is the same belt tilted about its middle, on taller legs."""
    long, up = (22.627, 8) if rising else (16, 0)
    low, high = 8 - long / 2, 8 + long / 2
    halves = ((low, 8), (8, high))
    bed = []
    for start, end in halves:
        length = end - start
        lie = {"up": [0, 0, 16, length], "down": [0, 0, 16, length]}
        bed.append(box((2, 6 + up, start), (14, 11 + up, end), "leather", uv={**lie, "up": [2, 0, 14, length], "down": [2, 0, 14, length]}))
        for x in (0, 14):
            edge = {"up": [x, 0, x + 2, length], "down": [x, 0, x + 2, length], "east": [0, 0, length, 6], "west": [0, 0, length, 6]}
            bed.append(box((x, 6 + up, start), (x + 2, 12 + up, end), "wood", uv=edge))
    if rising:
        for element in bed:
            element["rotation"] = {"origin": [8, 19, 8], "axis": "x", "angle": 45}
    legs = [box((x, 0, z), (x + 2, top, z + 3), "dark") for x in (0, 14)
            for z, top in (((1, 20), (12, 9)) if rising else ((0.5, 7), (12.5, 7)))]
    legs += [box((x + 0.1, 5, 5), (x + 1.9, 15 if rising else 11, 11), "iron") for x in (0, 14)]
    return bed + legs


def bellows():
    """Points north. The lid and the fold under it are hinged above the nozzle, at 6 up and 3 back."""
    base = [box((2, 0, 1), (14, 3, 15), "dark"), box((3.5, 3, 3), (12.5, 6, 14.5), "leather"),
            box((6, 3, 0), (10, 7, 3.4), "iron"),
            *[box((x, 0, 5), (x + 2, 11, 11), "wood") for x in (0, 14)]]
    fold = [box((3.8, 4.4, 3), (12.2, 6.4, 14.2), "leather")]
    lid = [box((2.6, 6.1, 2.4), (13.4, 7.6, 15.2), "wood"), box((7, 7.6, 4), (9, 8.4, 14), "dark")]
    return base, fold, lid


# Shafts lie flat in the hand; big wheels are drawn smaller so that they fit the slot.
def shown(scale):
    return {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [scale] * 3},
            "ground": {"translation": [0, 3, 0], "scale": [scale * 0.4] * 3},
            "fixed": {"rotation": [90, 0, 0], "scale": [scale * 0.8] * 3},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [scale * 0.6] * 3},
            "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [scale * 0.6] * 3},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [scale * 0.6] * 3}}


def items():
    def item(name, *parts, scale=0.625):
        """Shows the same moving models as the block, put together."""
        models_shown = []
        for i, part in enumerate(parts):
            if part.startswith("moving/"):
                child = f"{name}_{i}"
                write(ASSETS / f"models/item/{child}.json", {"parent": NS + "block/" + part, "display": shown(scale)})
                models_shown.append({"type": "minecraft:model", "model": NS + "item/" + child})
            else:
                models_shown.append({"type": "minecraft:model", "model": NS + part})
        shown_as = models_shown[0] if len(models_shown) == 1 else {"type": "minecraft:composite", "models": models_shown}
        write(ASSETS / f"items/{name}.json", {"model": shown_as})

    item("shaft", "moving/shaft", scale=0.9)
    item("small_gear", "moving/shaft", "moving/small_wheel", scale=0.75)
    item("large_gear", "moving/shaft", "moving/large_wheel", scale=0.42)
    item("corner_gearbox", "block/corner_gearbox")
    item("clutch", "block/clutch")
    item("belt", "block/belt")
    item("bellows", "block/bellows", "moving/bellows_lid")
    item("windlass", "block/windlass")
    item("hand_crank", "moving/crank", scale=0.8)
    item("water_wheel", "moving/water_wheel", scale=0.38)
    item("mill_hub", "moving/mill_hub")
    for name in SAILS:
        item(name, "block/" + name)
    write(ASSETS / "models/item/rope.json", {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "item/rope"}})
    item("rope", "item/rope")
    item("millstone", "block/millstone", "moving/runner_stone", scale=0.625)
    item("sawmill", "block/sawmill_planks", "moving/saw_frame", scale=0.625)
    write(ASSETS / "models/item/flour.json", {"parent": "minecraft:item/generated", "textures": {"layer0": NS + "item/flour"}})
    item("flour", "item/flour")


FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}


def states():
    def one(name, model_name):
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": NS + "block/" + model_name}}})

    for name in ("shaft", "small_gear", "large_gear", "hand_crank", "water_wheel", "mill_hub"):
        one(name, "wooden_part")
    one("corner_gearbox", "corner_gearbox")
    one("millstone", "millstone")
    write(ASSETS / "blockstates/clutch.json", {"variants": {
        "powered=false": {"model": NS + "block/clutch"}, "powered=true": {"model": NS + "block/clutch_powered"}}})
    write(ASSETS / "blockstates/sawmill.json", {"variants": {
        f"cut={cut},facing={facing}": {"model": NS + "block/sawmill_" + cut, **({"y": turn} if turn else {})}
        for cut in CUTS for facing, turn in FACINGS.items()}})
    write(ASSETS / "blockstates/belt.json", {"variants": {
        f"facing={facing},rising={str(rising).lower()}": {
            "model": NS + "block/" + ("belt_rising" if rising else "belt"), **({"y": turn} if turn else {})}
        for facing, turn in FACINGS.items() for rising in (False, True)}})
    write(ASSETS / "blockstates/bellows.json", {"variants": {
        f"facing={facing}": {"model": NS + "block/bellows", **({"y": turn} if turn else {})} for facing, turn in FACINGS.items()}})
    write(ASSETS / "blockstates/windlass.json", {"variants": {
        "axis=x": {"model": NS + "block/windlass"}, "axis=z": {"model": NS + "block/windlass", "y": 90}}})
    # Never drawn: the block on the rope is. Broken pieces look like wood.
    write(ASSETS / "blockstates/hauled.json", {"variants": {"": {"model": NS + "block/wooden_part"}}})
    # The model's beam stands up and is seen from north and south. Lying beams are drawn from a model of their own.
    for sail_name in SAILS:
        lying = json.loads((ASSETS / f"models/block/{sail_name}.json").read_text(encoding="utf-8"))
        for element in lying["elements"]:
            element["rotation"] = {"origin": [8, 8, 8], "axis": "z", "angle": 90}
        write(ASSETS / f"models/block/{sail_name}_lying.json", lying)
        variants = {}
        for axis, turn in (("z", 0), ("x", 90)):
            for upright, name in ((True, sail_name), (False, sail_name + "_lying")):
                variant = {"model": NS + "block/" + name}
                if turn:
                    variant["y"] = turn
                variants[f"axis={axis},upright={str(upright).lower()}"] = variant
        write(ASSETS / f"blockstates/{sail_name}.json", {"variants": variants})


HARVEST = {"condition": "fabric:all_mods_loaded", "values": ["vailor_harvest"]}
WITH_HARVEST = {"fabric:load_conditions": [HARVEST]}
WITHOUT_HARVEST = {"fabric:load_conditions": [{"condition": "fabric:not", "value": HARVEST}]}


def recipe(name, value, unlock, only=None):
    """only: load conditions, which the recipe and its unlocking share."""
    only = only or {}
    write(DATA / f"vailor_machina/recipe/{name}.json", {**only, **value})
    write(DATA / f"vailor_machina/advancement/recipes/{name}.json", {
        **only,
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_item": {"conditions": {"items": [{"items": unlock}]}, "trigger": "minecraft:inventory_changed"},
            "has_the_recipe": {"conditions": {"recipes": NS + name}, "trigger": "minecraft:recipe_unlocked"}},
        "requirements": [["has_the_recipe", "has_item"]],
        "rewards": {"recipes": [NS + name]}})


def shaped(name, count, pattern, key, unlock, category="redstone"):
    result = {"id": NS + name}
    if count > 1:
        result["count"] = count
    recipe(name, {"type": "minecraft:crafting_shaped", "category": category, "key": key, "pattern": pattern, "result": result}, unlock)


def data():
    planks, stick, nugget, iron_bar = "#minecraft:planks", "minecraft:stick", "minecraft:iron_nugget", "minecraft:iron_ingot"
    shaft, log = NS + "shaft", "#minecraft:logs"
    shaped("shaft", 6, ["L", "N", "L"], {"L": log, "N": nugget}, nugget)
    shaped("small_gear", 2, [" P ", "PSP", " P "], {"P": planks, "S": shaft}, shaft)
    shaped("large_gear", 1, ["PPP", "PSP", "PPP"], {"P": planks, "S": shaft}, shaft)
    shaped("corner_gearbox", 1, ["PSP", "SIS", "PPP"], {"P": planks, "S": shaft, "I": iron_bar}, shaft)
    shaped("clutch", 1, ["PRP", "SIS", "PPP"], {"P": planks, "S": shaft, "I": iron_bar, "R": "minecraft:redstone"}, shaft)
    shaped("belt", 6, ["CCC", "PSP"], {"C": "#minecraft:wool_carpets", "P": planks, "S": shaft}, shaft)
    shaped("bellows", 1, ["PPP", "LSL", "PIP"], {"P": planks, "L": "minecraft:leather", "S": shaft, "I": iron_bar}, shaft)
    shaped("windlass", 1, ["PSP", "PRP", " R "], {"P": planks, "S": shaft, "R": "minecraft:lead"}, shaft)
    shaped("hand_crank", 1, ["PP", " S"], {"P": planks, "S": shaft}, shaft)
    shaped("water_wheel", 1, ["PSP", "SIS", "PSP"], {"P": "#minecraft:wooden_slabs", "S": shaft, "I": iron_bar}, shaft)
    shaped("mill_hub", 1, ["LPL", "PIS", "LPL"], {"L": log, "P": planks, "S": shaft, "I": iron_bar}, shaft)
    shaped("sail", 4, ["TWT", "TWT", "TWT"], {"T": stick, "W": "#minecraft:wool"}, "#minecraft:wool", "building")
    for color in COLORS:
        shaped(f"{color}_sail", 8, ["SSS", "SDS", "SSS"], {"S": "#vailor_machina:sails", "D": f"minecraft:{color}_dye"},
               "#vailor_machina:sails", "building")
    write(DATA / "vailor_machina/tags/item/sails.json", {"values": [NS + name for name in SAILS]})
    shaped("rope", 1, ["S", "S", "S"], {"S": "minecraft:string"}, shaft)
    shaped("millstone", 1, [" S ", "TTT", "BBB"], {"S": shaft, "T": "minecraft:smooth_stone_slab", "B": "minecraft:cobblestone"}, shaft)
    shaped("sawmill", 1, ["III", "PSP", "LLL"], {"I": iron_bar, "P": planks, "S": shaft, "L": log}, shaft)
    recipe("bread_from_flour", {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"F": "#c:flours"},
                                "pattern": ["FFF"], "result": {"id": "minecraft:bread"}}, NS + "flour", WITHOUT_HARVEST)

    def milling(name, grain, result, only, count=2):
        write(DATA / f"vailor_machina/recipe/milling/{name}.json", {
            **only, "type": NS + "milling", "ingredient": grain, "result": {"id": result, "count": count}, "turns": 1})

    # Harvest brings its own flour. With it there is only that one.
    grain = "#vailor_machina:millable_grain"
    milling("flour", grain, NS + "flour", WITHOUT_HARVEST)
    milling("harvest_flour", grain, "vailor_harvest:flour", WITH_HARVEST)
    milling("harvest_cornmeal", "#c:crops/corn", "vailor_harvest:cornmeal", WITH_HARVEST, 3)
    milling("harvest_cornmeal_from_kernels", "vailor_harvest:corn_kernels", "vailor_harvest:cornmeal", WITH_HARVEST, 1)

    optional = [{"id": tag, "required": False} for tag in ("#c:crops/wheat", "#c:crops/grain", "#c:grain", "#c:grains")]
    write(DATA / "vailor_machina/tags/item/millable_grain.json", {"values": ["minecraft:wheat"] + optional})
    write(DATA / "vailor_machina/tags/item/instead_of_flour.json", {"values": [{"id": "vailor_harvest:flour", "required": False}]})
    write(DATA / "c/tags/item/flours.json", {"values": ["#c:flours/wheat"]})
    write(DATA / "c/tags/item/flours/wheat.json", {"values": [NS + "flour"]})

    wooden = ["shaft", "small_gear", "large_gear", "corner_gearbox", "clutch", "belt", "bellows", "windlass", "hand_crank", "water_wheel", "mill_hub"] + SAILS
    for name in wooden + ["millstone", "sawmill"]:
        entry = {"type": "minecraft:item", "name": NS + name}
        if name in ("millstone", "sawmill"):
            entry["modifier"] = {"type": "minecraft:copy_components", "include": ["minecraft:custom_name"], "source": "block_entity"}
        write(DATA / f"vailor_machina/loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}],
            "random_sequence": NS + "blocks/" + name})
    write(DATA / "minecraft/tags/block/mineable/axe.json", {"values": [NS + name for name in wooden + ["sawmill"]]})
    write(DATA / "minecraft/tags/block/mineable/pickaxe.json", {"values": [NS + n for n in ("cinderwheel", "gristjaw", "millstone")]})


def advancements():
    """One tree. Each tells how to earn it and what comes next."""
    def step(name, parent, icon, item=None, frame=None):
        """item: having it is enough. Without one, the works themselves say when it is done."""
        criterion = ({"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}} if item
                     else {"trigger": "minecraft:impossible"})
        display = {"icon": {"id": icon if ":" in icon else NS + icon}, "title": {"translate": f"advancements.vailor_machina.{name}.title"},
                   "description": {"translate": f"advancements.vailor_machina.{name}.description"}}
        if frame:
            display["frame"] = frame
        if parent is None:
            display.update(background=NS + "gui/advancements/backgrounds/machina", announce_to_chat=False, show_toast=False)
        write(DATA / f"vailor_machina/advancement/machina/{name}.json", {
            **({"parent": NS + "machina/" + parent} if parent else {}),
            "criteria": {"done": criterion}, "requirements": [["done"]], "display": display})

    step("root", None, "large_gear", NS + "shaft")
    step("first_gear", "root", "small_gear", NS + "small_gear")
    step("hand_crank", "first_gear", "hand_crank", NS + "hand_crank")
    step("first_flour", "hand_crank", "millstone")
    step("mill_hub", "first_flour", "mill_hub", NS + "mill_hub")
    step("sails", "mill_hub", "sail", "#vailor_machina:sails")
    step("windmill", "sails", "red_sail", None, "goal")
    step("belt", "windmill", "belt", NS + "belt")
    step("mill_line", "belt", "minecraft:chest", None, "goal")
    step("sawmill", "hand_crank", "sawmill", NS + "sawmill")
    step("windlass", "first_gear", "windlass", NS + "windlass")
    step("rope", "windlass", "rope", NS + "rope")
    step("lifted_gate", "windlass", "minecraft:oak_fence", None, "goal")


models()
advancements()
items()
states()
data()

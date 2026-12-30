"""Writes the models, recipes, loot, tags, ore veins, advancements and words of Metallurgy Expanded.

Run from anywhere: python make_metal.py. The metals, alloys and gear come from resources/metallurgy, so a new row there
and a run of this and of make_metal_textures.py make everything a new alloy needs.
"""
import json
from pathlib import Path

from make_metal_textures import plated, table

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets/vailor_machina"
DATA = RES / "data"
NS = "vailor_machina:"
SUBSTANCES, ALLOYS, GEAR = table("substances"), table("alloys"), table("gear")
OURS = [r for r in SUBSTANCES if r["home"] == "vailor_machina" and r["kind"] == "metal"]
PLATED = plated()
SCREES = [r["id"] for r in SUBSTANCES if r["mined"] == "yes"]
MINED = [r["id"] for r in OURS if r["mined"] == "yes"]
MADE = [r["id"] for r in OURS if r["mined"] == "no"]
METALS = MINED + MADE + [r["id"] for r in ALLOYS]
TOOLS = ("sword", "spear", "pickaxe", "axe", "shovel", "hoe")
ARMOR = {"helmet": "head", "chestplate": "chest", "leggings": "leg", "boots": "foot"}
TRIMS = ("quartz", "iron", "netherite", "redstone", "copper", "gold", "emerald", "diamond", "lapis", "amethyst", "resin")
TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}
# How many points of experience smelting one gives, and which tool mines it.
FOUND = {"copper": (0.7, "stone"), "iron": (0.7, "stone"), "gold": (1.0, "iron"), "tin": (0.4, "stone"), "nickel": (0.7, "iron"), "silver": (0.9, "iron")}
tags = {}
words = {}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent="\t") + "\n", encoding="utf-8")


def tag(path, *values):
    """path: namespace, then item or block, then the name."""
    tags.setdefault(path, []).extend(v for v in values if v not in tags.get(path, []))


def level(id):
    """The tool a block of this metal needs."""
    return "diamond" if holds(id, "netherite") else "iron" if holds(id, "diamond") else "stone"


def holds(id, substance):
    """Whether there is any of it in this metal, or in the alloys it is made of."""
    parts = next((r["parts"] for r in ALLOYS if r["id"] == id), "")
    return id == substance or any(holds(part.split(":")[0], substance) for part in parts.split())


def title(id):
    return " ".join(part.capitalize() for part in id.split("_"))


# ---------------------------------------------------------------------------------------------------------------- looks

def item_model(name, parent="minecraft:item/generated", **layers):
    write(ASSETS / f"models/item/{name}.json", {"parent": parent, "textures": layers or {"layer0": NS + "item/" + name}})


def shown(name, model=None):
    write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": model or NS + "item/" + name}})


def flat(name, parent="minecraft:item/generated"):
    item_model(name, parent)
    shown(name)


def block_model(name, value):
    write(ASSETS / f"models/block/{name}.json", value)


def state(name, value):
    write(ASSETS / f"blockstates/{name}.json", value)


def simple_block(name, model=None):
    block_model(name, model or {"parent": "minecraft:block/cube_all", "textures": {"all": NS + "block/" + name}})
    state(name, {"variants": {"": {"model": NS + "block/" + name}}})
    shown(name, NS + "block/" + name)


def ore_block(name, metal, side, end):
    """Vanilla's stone with our metal laid over it."""
    def cube(faces):
        return {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
            f: {"uv": [0, 0, 16, 16], "texture": faces(f), "cullface": f} for f in ("down", "up", "north", "south", "west", "east")}}
    simple_block(name, {"parent": "minecraft:block/block", "textures": {
        "particle": side, "side": side, "end": end, "metal": f"{NS}block/{metal}_ore"},
        "elements": [cube(lambda f: "#end" if f in ("down", "up") else "#side"), cube(lambda f: "#metal")]})


def box(start, end, texture, uv=None, only=None, cull=()):
    """A cuboid in pixels whose faces show the part of the texture behind them, as a full block would."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    areas = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
             "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    faces = {}
    for face, area in areas.items():
        if only and face not in only:
            continue
        name = texture[face] if isinstance(texture, dict) and face in texture else texture[""] if isinstance(texture, dict) else texture
        faces[face] = {"uv": uv or area, "texture": "#" + name}
        if face in cull:
            faces[face]["cullface"] = face
    return {"from": list(start), "to": list(end), "faces": faces}


def pot(low, high, out, wall, floor, outside, top, inside):
    """An open vessel: four walls and a floor, seen from outside and from within."""
    o, i = out, out + wall
    a, b = 16 - o, 16 - i
    skin = {"": outside, "up": top}
    return [
        box((o, low, o), (a, high, i), {**skin, "south": inside}), box((o, low, b), (a, high, a), {**skin, "north": inside}),
        box((o, low, i), (i, high, b), {**skin, "east": inside}, only=("east", "west", "up", "down")),
        box((b, low, i), (a, high, b), {**skin, "west": inside}, only=("east", "west", "up", "down")),
        box((i, low, i), (b, floor, b), {"": outside, "up": inside}, only=("up", "down"))]


def furnaces():
    def textures(**names):
        return {k: NS + "block/" + v for k, v in names.items()}
    # Crucible: a pot with a thicker lip on four feet.
    elements = pot(1, 14, 2, 2, 3, "side", "top", "inside")
    elements += [box((x, 0, z), (x + 3, 1, z + 3), "side", only=("north", "south", "east", "west", "down")) for x in (3, 10) for z in (3, 10)]
    lip = {"": "side", "up": "top"}
    elements += [box((1.5, 11.5, 1.5), (14.5, 13.5, 2), lip), box((1.5, 11.5, 14), (14.5, 13.5, 14.5), lip),
                 box((1.5, 11.5, 2), (2, 13.5, 14), lip), box((14, 11.5, 2), (14.5, 13.5, 14), lip)]
    block_model("crucible", {"parent": "minecraft:block/block", "textures": textures(
        particle="crucible_side", side="crucible_side", top="crucible_top", inside="crucible_inside"), "elements": elements})
    state("crucible", {"variants": {"": {"model": NS + "block/crucible"}}})
    shown("crucible", NS + "block/crucible")
    block_model("moving/melt", {"ambientocclusion": False, "textures": textures(particle="melt", melt="melt"), "elements": [
        {"from": [4, 0, 4], "to": [12, 0.01, 12], "faces": {"up": {"uv": [4, 4, 12, 12], "texture": "#melt", "tintindex": 0}}, "shade": False}]})

    # Bloomery: the hearth, the shaft and what lies in it.
    for name in ("", "_lit", "_done"):
        block_model("bloomery" + name, {"parent": "minecraft:block/orientable", "textures": textures(
            front="bloomery_front" + name, side="bloomery_side", top="bloomery_top")})
    block_model("bloomery_shaft", {"parent": "minecraft:block/block", "textures": textures(
        particle="bloomery_side", side="bloomery_shaft", top="bloomery_top", inside="bloomery_inside"),
        "elements": pot(0, 16, 1, 3, 3, "side", "top", "inside")})
    parts = []
    for facing, turn in TURNS.items():
        for lit, done, name in (("false", "false", ""), ("true", "false", "_lit"), ("false", "true", "_done")):
            apply = {"model": NS + "block/bloomery" + name}
            if turn:
                apply["y"] = turn
            parts.append({"when": {"half": "lower", "facing": facing, "lit": lit, "done": done}, "apply": apply})
    parts.append({"when": {"half": "upper"}, "apply": {"model": NS + "block/bloomery_shaft"}})
    for layer in range(1, 9):
        top = 3 + layer * 1.375
        for lit, texture in (("false", "bloomery_charcoal" if layer % 2 else "bloomery_ore"), ("true", "bloomery_embers")):
            name = f"bloomery_{'embers' if lit == 'true' else 'layer'}_{layer}"
            block_model(name, {"textures": textures(particle=texture, all=texture), "elements": [
                {**box((4, 2, 4), (12, top, 12), "all", only=("up",)), **({"light_emission": 15} if lit == "true" else {})}]})
            parts.append({"when": {"half": "upper", "layers": str(layer), "lit": lit}, "apply": {"model": NS + "block/" + name}})
    state("bloomery", {"multipart": parts})
    small = json.loads((ASSETS / "models/block/bloomery_shaft.json").read_text(encoding="utf-8"))
    # In the hand both halves are one picture, half as large.
    item = {"parent": "minecraft:block/block", "textures": textures(particle="bloomery_side", side="bloomery_side", front="bloomery_front",
            shaft="bloomery_shaft", top="bloomery_top", inside="bloomery_inside"), "elements": []}
    hearth = box((0, 0, 0), (16, 16, 16), {"": "side", "north": "front", "up": "top", "down": "top"})
    for element, up in [(hearth, 0)] + [(e, 16) for e in small["elements"]]:
        element = json.loads(json.dumps(element))
        for end in ("from", "to"):
            x, y, z = element[end]
            element[end] = [4 + x / 2, (y + up) / 2, 4 + z / 2]
        if up:
            for face in element["faces"].values():
                face["texture"] = "#shaft" if face["texture"] == "#side" else face["texture"]
        item["elements"].append(element)
    write(ASSETS / "models/item/bloomery.json", item)
    shown("bloomery")


def steelworks():
    def textures(**names):
        return {k: NS + "block/" + v for k, v in names.items()}
    # The foot of the tower, and its mouth with what can be seen in it.
    for name in ("", "_lit", "_done"):
        block_model("tower_hearth" + name, {"parent": "minecraft:block/orientable", "textures": textures(
            front="tower_hearth" + name, side="bloomery_side", top="bloomery_top")})
    variants = {}
    for facing, turn in TURNS.items():
        for lit in ("false", "true"):
            for done in ("false", "true"):
                apply = {"model": NS + "block/tower_hearth" + ("_done" if done == "true" else "_lit" if lit == "true" else "")}
                if turn:
                    apply["y"] = turn
                variants[f"done={done},facing={facing},lit={lit}"] = apply
    state("tower_hearth", {"variants": variants})
    shown("tower_hearth", NS + "block/tower_hearth")
    block_model("tower_mouth", {"parent": "minecraft:block/block", "textures": textures(
        particle="bloomery_side", side="tower_mouth_side", top="tower_mouth_top", inside="bloomery_inside"), "elements": pot(0, 16, 0, 3, 4, "side", "top", "inside")})
    parts = [{"apply": {"model": NS + "block/tower_mouth"}}]
    for fill, top in ((0, 5), (1, 7), (2, 10), (3, 13)):
        for lit, texture in (("false", "bloomery_ore"), ("true", "bloomery_embers")):
            if fill == 0 and lit == "false":
                continue
            name = f"tower_{'embers' if lit == 'true' else 'charge'}_{fill}"
            block_model(name, {"textures": textures(particle=texture, all=texture), "elements": [
                {**box((3, 4, 3), (13, top, 13), "all", only=("up",)), **({"light_emission": 15} if lit == "true" else {})}]})
            parts.append({"when": {"fill": str(fill), "lit": lit}, "apply": {"model": NS + "block/" + name}})
    state("tower_mouth", {"multipart": parts})
    shown("tower_mouth", NS + "block/tower_mouth")

    # Converter: two posts on bricks, and between them the vessel, which is made upright and facing north.
    skin = textures(particle="converter_side", side="converter_side", rim="converter_rim", inside="bloomery_inside", brick="bloomery_side", iron="iron_fitting")
    frame = [box((1, 0, 1), (15, 2, 15), "brick")]
    for x in (1, 13.5):
        frame += [box((x, 2, 5), (x + 1.5, 11, 11), {"": "iron"}), box((x - 0.25, 5.5, 5.5), (x + 1.75, 10.5, 10.5), {"": "side"})]
    vessel = [box((3, 5, 3), (13, 11, 13), {"": "side", "up": "rim"}), box((4, 3, 4), (12, 5, 12), "side")]
    vessel += [box((2.6, 7, 2.6), (13.4, 9, 13.4), "rim")]
    vessel += pot(11, 16, 4, 1.5, 11.2, "side", "rim", "inside")
    block_model("converter", {"parent": "minecraft:block/block", "textures": skin, "elements": frame})
    block_model("moving/converter_vessel", {"parent": "minecraft:block/block", "textures": skin, "elements": vessel})
    block_model("converter_whole", {"parent": "minecraft:block/block", "textures": skin, "elements": frame + vessel})
    turned("converter")

    # Trip hammer: an anvil at the front, the hammer hinged between two posts at the back.
    skin = textures(particle="slag_bricks", brick="slag_bricks", iron="converter_rim", side="converter_side", wood="gear_wood", dark="dark_wood")
    frame = [box((0, 0, 0), (16, 4, 16), "brick"), box((4, 4, 1), (12, 6, 6), "side"), box((3, 5.5, 0.5), (13, 7, 6.5), "iron")]
    frame += [box((x, 4, 11.5), (x + 2, 15, 15.5), "dark") for x in (2, 12)]
    frame += [box((x, 4, 5.5), (x + 2, 10.5, 10.5), "wood") for x in (1, 13)]
    hammer = [box((7, 11, 4), (9, 13, 15), "wood"), box((5, 7, 1.5), (11, 14, 5.5), "side"), box((5.5, 7, 1), (10.5, 9, 6), "iron"),
              box((3.5, 11.5, 13.2), (12.5, 12.5, 14.2), "iron")]
    # Standing on the shaft, with two noses that lift the beam.
    cam = [box((6, 0, 6), (10, 16, 10), "wood"), box((6.5, 6, 4.5), (9.5, 10, 11.5), "iron")]
    block_model("trip_hammer", {"parent": "minecraft:block/block", "textures": skin, "elements": frame})
    block_model("moving/hammer", {"parent": "minecraft:block/block", "textures": skin, "elements": hammer})
    block_model("moving/hammer_cam", {"parent": "minecraft:block/block", "textures": skin, "elements": cam})
    block_model("trip_hammer_whole", {"parent": "minecraft:block/block", "textures": skin, "elements": frame + hammer})
    turned("trip_hammer")
    shown("trip_hammer", NS + "block/trip_hammer_whole")

    # Rolling mill: two rollers between iron cheeks, with a screw on top to press them together.
    skin = {**skin, **textures(roller="roller")}
    frame = [box((0, 0, 0), (16, 5, 16), "brick"), box((2.5, 5, 1), (13.5, 7, 4), "iron"), box((2.5, 5, 12), (13.5, 7, 15), "iron")]
    for x in (1, 13.5):
        frame.append(box((x, 5, 4), (x + 1.5, 16, 12), "side"))
    frame.append(box((2.5, 14.8, 6.5), (13.5, 16, 9.5), "iron"))

    def rolled(low, high, across):
        faces = {"": "roller"}
        return [box(*(tuple(p) for p in across(low, high)), faces)]
    roll = rolled(2.5, 13.5, lambda a, b: ((5.5, a, 5.5), (10.5, b, 10.5)))
    roll += [{**roll[0], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45}}]
    lying = [box((2.5, y, 5.5), (13.5, y + 5, 10.5), "roller") for y in (5.5, 10.5)]
    block_model("rolling_mill", {"parent": "minecraft:block/block", "textures": skin, "elements": frame})
    block_model("moving/roller", {"parent": "minecraft:block/block", "textures": skin, "elements": roll})
    block_model("rolling_mill_whole", {"parent": "minecraft:block/block", "textures": skin, "elements": frame + lying})
    turned("rolling_mill")
    shown("rolling_mill", NS + "block/rolling_mill_whole")
    shown("converter", NS + "block/converter_whole")


def trough():
    wood = {"particle": NS + "block/dark_wood", "dark": NS + "block/dark_wood", "wood": NS + "block/gear_wood", "water": NS + "block/trough_water"}
    elements = pot(0, 9, 0, 2, 3, "dark", "dark", "wood")
    slats = [box((2, 3, z), (14, 4.5, z + 1), "dark") for z in (3.5, 7.5, 11.5)]
    water = {**box((2, 3, 2), (14, 6, 14), "water", only=("up",))}
    block_model("wash_trough", {"parent": "minecraft:block/block", "textures": wood, "elements": elements + slats})
    block_model("wash_trough_wet", {"parent": "minecraft:block/block", "textures": wood, "elements": elements + slats + [water]})
    state("wash_trough", {"variants": {f"facing={facing},wet={wet}": {"model": NS + "block/wash_trough" + ("_wet" if wet == "true" else ""), **({"y": turn} if turn else {})}
                                         for facing, turn in TURNS.items() for wet in ("false", "true")}})
    shown("wash_trough", NS + "block/wash_trough")


def turned(name, model=None):
    """A block that faces the player and looks the same otherwise."""
    state(name, {"variants": {f"facing={facing}": {"model": NS + "block/" + (model or name), **({"y": turn} if turn else {})} for facing, turn in TURNS.items()}})


def slag():
    simple_block("slag_bricks")
    simple_block("slag_gravel")
    all_sides = {k: NS + "block/slag_bricks" for k in ("bottom", "top", "side")}
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        block_model("slag_brick_stairs" + kind, {"parent": "minecraft:block/" + parent, "textures": all_sides})
    variants = {}
    for facing in ("east", "north", "south", "west"):
        for half in ("bottom", "top"):
            for shape in ("inner_left", "inner_right", "outer_left", "outer_right", "straight"):
                turn = TURNS[facing] - 90
                if half == "bottom" and shape.endswith("left"):
                    turn -= 90
                if half == "top" and shape.endswith("right"):
                    turn += 90
                apply = {"model": NS + "block/slag_brick_stairs" + ("" if shape == "straight" else "_" + shape.split("_")[0])}
                if half == "top":
                    apply["x"] = 180
                if turn % 360:
                    apply["y"] = turn % 360
                if len(apply) > 1:
                    apply["uvlock"] = True
                variants[f"facing={facing},half={half},shape={shape}"] = apply
    state("slag_brick_stairs", {"variants": variants})
    shown("slag_brick_stairs", NS + "block/slag_brick_stairs")
    block_model("slag_brick_slab", {"parent": "minecraft:block/slab", "textures": all_sides})
    block_model("slag_brick_slab_top", {"parent": "minecraft:block/slab_top", "textures": all_sides})
    state("slag_brick_slab", {"variants": {f"type={t}": {"model": NS + "block/" + m} for t, m in (
        ("bottom", "slag_brick_slab"), ("double", "slag_bricks"), ("top", "slag_brick_slab_top"))}})
    shown("slag_brick_slab", NS + "block/slag_brick_slab")
    wall = {"wall": NS + "block/slag_bricks"}
    for part, parent in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")):
        block_model("slag_brick_wall" + part, {"parent": "minecraft:block/" + parent, "textures": wall})
    parts = [{"when": {"up": "true"}, "apply": {"model": NS + "block/slag_brick_wall_post"}}]
    for height, part in (("low", "_side"), ("tall", "_side_tall")):
        for side, turn in TURNS.items():
            apply = {"model": NS + "block/slag_brick_wall" + part, "uvlock": True}
            if turn:
                apply["y"] = turn
            parts.append({"when": {side: height}, "apply": apply})
    state("slag_brick_wall", {"multipart": parts})
    shown("slag_brick_wall", NS + "block/slag_brick_wall_inventory")


def looks():
    for id in MINED:
        ore_block(f"{id}_ore", id, "minecraft:block/stone", "minecraft:block/stone")
        ore_block(f"deepslate_{id}_ore", id, "minecraft:block/deepslate", "minecraft:block/deepslate_top")
        simple_block(f"raw_{id}_block")
        flat(f"raw_{id}")
        flat(f"{id}_scree")
    for id in METALS:
        simple_block(f"{id}_block")
        flat(f"{id}_ingot")
        flat(f"{id}_nugget")
    for id in PLATED:
        flat(f"{id}_plate")
    for id in SCREES:
        flat(f"washed_{id}_scree")
        flat(f"roasted_{id}_scree")
    for row in GEAR:
        id = row["id"]
        for kind in TOOLS:
            if kind != "spear":
                flat(f"{id}_{kind}", "minecraft:item/handheld")
        item_model(f"{id}_spear")
        item_model(f"{id}_spear_in_hand", "minecraft:item/spear_in_hand")
        write(ASSETS / f"items/{id}_spear.json", {"model": {
            "type": "minecraft:select", "property": "minecraft:display_context",
            "cases": [{"when": ["gui", "ground", "fixed", "on_shelf"], "model": {"type": "minecraft:model", "model": f"{NS}item/{id}_spear"}}],
            "fallback": {"type": "minecraft:model", "model": f"{NS}item/{id}_spear_in_hand"}}, "swap_animation_scale": 1.95})
        for piece in ARMOR:
            name = f"{id}_{piece}"
            item_model(name)
            cases = []
            for trim in TRIMS:
                item_model(f"{name}_{trim}_trim", layer0=NS + "item/" + name, layer1=f"minecraft:trims/items/{piece}_trim_{trim}")
                cases.append({"when": "minecraft:" + trim, "model": {"type": "minecraft:model", "model": f"{NS}item/{name}_{trim}_trim"}})
            write(ASSETS / f"items/{name}.json", {"model": {
                "type": "minecraft:select", "property": "minecraft:trim_material", "cases": cases,
                "fallback": {"type": "minecraft:model", "model": NS + "item/" + name}}})
        write(ASSETS / f"equipment/{id}.json", {"layers": {layer: [{"texture": NS + id}] for layer in ("humanoid", "humanoid_baby", "humanoid_leggings")},
            "trim_overrides": [{"palette": f"{NS}trim/{id}_darker", "when": {"material": NS + id}}]})
    pieces = [f"minecraft:trims/items/{piece}_trim" for piece in ARMOR]
    names = [r["id"] + end for r in GEAR for end in ("", "_darker")]
    write(RES / "assets/minecraft/atlases/items.json", {"sources": [{"type": "minecraft:paletted_permutations", "palette_key": "minecraft:trim_base",
          "permutations": {"vailor_" + n: f"{NS}trim/{n}" for n in names}, "textures": pieces}]})
    for name in names:
        for piece in ARMOR:
            item_model(f"trim/{piece}_{name}", layer0=f"minecraft:trims/items/{piece}_trim_vailor_{name}")
    for name in ("slag", "muddled_metal"):
        flat(name)
    furnaces()
    steelworks()
    trough()
    slag()


# -------------------------------------------------------------------------------------------------------------- recipes

def recipe(name, value, *unlock):
    """Known as soon as the player holds one of the items to unlock it."""
    write(DATA / f"vailor_machina/recipe/{name}.json", value)
    criteria = {f"has_{i}" if i else "has_item": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}}
                for i, item in enumerate(unlock)}
    criteria["has_the_recipe"] = {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": NS + name}}
    write(DATA / f"vailor_machina/advancement/recipes/{name}.json", {
        "parent": "minecraft:recipes/root", "criteria": criteria, "requirements": [list(criteria)], "rewards": {"recipes": [NS + name]}})


def result(id, count=1):
    return {"id": id, "count": count} if count > 1 else {"id": id}


def shaped(name, made, count, pattern, key, unlock, category=None, group=None):
    recipe(name, {"type": "minecraft:crafting_shaped", **({"category": category} if category else {}), **({"group": group} if group else {}),
                  "key": key, "pattern": pattern, "result": result(NS + made, count)}, unlock)


def shapeless(name, made, count, parts, unlock, category=None, group=None):
    recipe(name, {"type": "minecraft:crafting_shapeless", **({"category": category} if category else {}), **({"group": group} if group else {}),
                  "ingredients": parts, "result": result(NS + made, count)}, unlock)


def smelted(id, source, kind, experience, group=None, count=1, home="vailor_machina"):
    for way, ticks in (("smelting", 200), ("blasting", 100)):
        recipe(f"{id}_from_{way}_{kind}", {"type": "minecraft:" + way, "cookingtime": ticks, "experience": experience,
                                          **({"group": group} if group else {}), "ingredient": source, "result": result(f"{home}:{id}", count)},
               *(source if isinstance(source, list) else [source]))


def packed(small, large, from_small, from_large, group=None):
    """Nine of one make one of the other, and back."""
    shaped(from_small, large, 1, ["###"] * 3, {"#": NS + small}, NS + small, "building" if large.endswith("block") else None, group if not large.endswith("block") else None)
    shapeless(from_large, small, 9, [NS + large], NS + large, None, group if small.endswith("ingot") else None)


def recipes():
    for id in MINED:
        experience = FOUND[id][0]
        smelted(f"{id}_ingot", [NS + f"raw_{id}"], "raw", experience, f"{id}_ingot")
        smelted(f"{id}_ingot", [NS + f"{id}_ore", NS + f"deepslate_{id}_ore"], "ore", experience, f"{id}_ingot")
        smelted(f"{id}_ingot", [NS + f"{id}_scree"], "scree", experience / 2, f"{id}_ingot")
        packed(f"raw_{id}", f"raw_{id}_block", f"raw_{id}_block", f"raw_{id}")
        write(DATA / f"vailor_machina/recipe/gristing/{id}_scree.json", {
            "type": NS + "gristing", "ingredient": NS + f"raw_{id}", "result": {"id": NS + f"{id}_scree", "count": 2}, "turns": 6})
    for row in SUBSTANCES:
        if row["mined"] == "no":
            continue
        id, home = row["id"], row["home"]
        washed, roasted = NS + f"washed_{id}_scree", NS + f"roasted_{id}_scree"
        # Nuggets, for it is more than an ingot.
        smelted(f"{id}_nugget", [washed], "washed_scree", FOUND[id][0] / 2, None, 10, home)
        smelted(f"{id}_nugget", [roasted], "roasted_scree", FOUND[id][0] / 2, None, 12, home)
        for way, ticks in (("campfire_cooking", 600), ("smoking", 100)):
            recipe(f"roasted_{id}_scree_from_{way}", {"type": "minecraft:" + way, "cookingtime": ticks, "experience": 0.1, "ingredient": washed,
                                                     "result": {"id": roasted}}, washed)
    shaped("wash_trough", "wash_trough", 1, ["P P", "PSP", "LLL"], {"P": "#minecraft:planks", "S": "minecraft:string", "L": "#minecraft:wooden_slabs"}, "minecraft:string", "misc")
    for id in METALS:
        packed(f"{id}_nugget", f"{id}_ingot", f"{id}_ingot_from_nuggets", f"{id}_nugget", f"{id}_ingot")
        packed(f"{id}_ingot", f"{id}_block", f"{id}_block", f"{id}_ingot_from_block", f"{id}_ingot")
    shapes = {"sword": ["X", "X", "#"], "spear": ["  X", " # ", "#  "], "pickaxe": ["XXX", " # ", " # "], "axe": ["XX", "X#", " #"],
              "shovel": ["X", "#", "#"], "hoe": ["XX", " #", " #"], "helmet": ["XXX", "X X"], "chestplate": ["X X", "XXX", "XXX"],
              "leggings": ["XXX", "X X", "X X"], "boots": ["X X", "X X"]}
    for row in GEAR:
        id = row["id"]
        for kind, shape in shapes.items():
            key = {"X": f"#c:ingots/{id}"}
            if kind in TOOLS:
                key["#"] = "minecraft:stick"
            shaped(f"{id}_{kind}", f"{id}_{kind}", 1, shape, key, f"#c:ingots/{id}", "equipment")
        smelted(f"{id}_nugget", [NS + f"{id}_{kind}" for kind in shapes], "gear", 0.1)
    shaped("bloomery", "bloomery", 1, ["B B", "B B", "BFB"], {"B": "minecraft:bricks", "F": "minecraft:furnace"}, "minecraft:brick", "misc")
    shaped("crucible", "crucible", 1, ["B B", "B B", "BBB"], {"B": "minecraft:brick"}, "minecraft:brick", "misc")
    fire = NS + "bloomery"
    shaped("tower_hearth", "tower_hearth", 1, ["BIB", "BFB", "BIB"], {"B": "minecraft:bricks", "I": "#c:ingots/iron", "F": fire}, fire, "misc")
    shaped("tower_mouth", "tower_mouth", 1, ["I I", "B B", "B B"], {"B": "minecraft:bricks", "I": "#c:ingots/iron"}, fire, "misc")
    shaped("converter", "converter", 1, ["I I", "SCS", "III"], {"I": "#c:ingots/iron", "S": NS + "shaft", "C": NS + "crucible"}, NS + "pig_iron_ingot", "redstone")
    shaped("trip_hammer", "trip_hammer", 1, ["PPI", "S#S", "BBB"], {"P": "#minecraft:planks", "I": "minecraft:iron_block", "S": NS + "shaft", "#": "#c:ingots/iron", "B": "#minecraft:stone_crafting_materials"},
           NS + "shaft", "redstone")
    shaped("rolling_mill", "rolling_mill", 1, ["PIP", "SIS", "BBB"], {"P": "#c:plates/iron", "I": "#c:ingots/steel", "S": NS + "shaft", "B": NS + "slag_bricks"}, NS + "steel_ingot", "redstone")
    for id in PLATED:
        for kind, turns in (("hammering", 6), ("rolling", 2)):
            write(DATA / f"vailor_machina/recipe/{kind}/{id}_plate.json", {"type": NS + kind, "ingredient": f"#c:ingots/{id}", "result": {"id": NS + f"{id}_plate"}, "turns": turns})
        home, name = ("vailor_machina", id) if id in {g["id"] for g in GEAR} else ("minecraft", {"gold": "golden"}.get(id, id))
        # A plate goes further than an ingot, so the great pieces of armor need one less.
        for piece, shape in {"helmet": ["PPP", " P "], "chestplate": ["P P", "PPP", "P P"], "leggings": ["P P", "P P", "P P"]}.items():
            recipe(f"{id}_{piece}_from_plates", {"type": "minecraft:crafting_shaped", "category": "equipment", "group": f"{id}_{piece}", "key": {"P": f"#c:plates/{id}"},
                                                "pattern": shape, "result": {"id": f"{home}:{name}_{piece}"}}, f"#c:plates/{id}")
    for row in SUBSTANCES:
        if row["mined"] == "yes":
            # Beaten cold, a ninth more than a furnace gives.
            write(DATA / f"vailor_machina/recipe/hammering/{row['id']}_nugget.json", {"type": NS + "hammering", "ingredient": f"#c:raw_materials/{row['id']}",
                  "result": {"id": f"{row['home']}:{row['id']}_nugget", "count": 10}, "turns": 6})
    slag = NS + "slag"
    shaped("slag_bricks", "slag_bricks", 4, ["SS", "SS"], {"S": slag}, slag, "building")
    shapeless("slag_gravel", "slag_gravel", 2, [slag, "minecraft:gravel"], slag, "building")
    bricks = NS + "slag_bricks"
    shaped("slag_brick_stairs", "slag_brick_stairs", 4, ["#  ", "## ", "###"], {"#": bricks}, bricks, "building")
    shaped("slag_brick_slab", "slag_brick_slab", 6, ["###"], {"#": bricks}, bricks, "building")
    shaped("slag_brick_wall", "slag_brick_wall", 6, ["###", "###"], {"#": bricks}, bricks, "misc")
    for made, count in (("stairs", 1), ("slab", 2), ("wall", 1)):
        recipe(f"slag_brick_{made}_from_stonecutting", {"type": "minecraft:stonecutting", "ingredient": bricks,
                                                         "result": result(f"{NS}slag_brick_{made}", count)}, bricks)


# ----------------------------------------------------------------------------------------------------------- loot, tags

def drops(name, entry, survives=True):
    pool = {"entries": [entry], "rolls": 1}
    if survives:
        pool["condition"] = {"type": "minecraft:survives_explosion"}
    write(DATA / f"vailor_machina/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [pool], "random_sequence": NS + "blocks/" + name})


def loot():
    def itself(name, **more):
        return {"type": "minecraft:item", "name": NS + name, **more}
    for id in MINED:
        for name in (f"{id}_ore", f"deepslate_{id}_ore"):
            drops(name, {"type": "minecraft:alternatives", "children": [
                itself(name, condition="minecraft:tool/can_silk_touch"),
                itself(f"raw_{id}", modifier=[{"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                                              {"type": "minecraft:explosion_decay"}])]}, False)
        drops(f"raw_{id}_block", itself(f"raw_{id}_block"))
    for name in [f"{id}_block" for id in METALS] + ["slag_bricks", "slag_brick_stairs", "slag_brick_wall", "slag_gravel"]:
        drops(name, itself(name))
    named = {"type": "minecraft:copy_components", "include": ["minecraft:custom_name"], "source": "block_entity"}
    for name in ("crucible", "tower_hearth", "converter", "trip_hammer", "rolling_mill", "wash_trough"):
        drops(name, itself(name, modifier=named))
    drops("tower_mouth", itself("tower_mouth"))
    drops("bloomery", itself("bloomery", modifier=named, condition={"type": "minecraft:match_block", "blocks": NS + "bloomery", "state": {"half": "lower"}}))
    drops("slag_brick_slab", itself("slag_brick_slab", modifier=[
        {"type": "minecraft:set_count", "count": 2, "condition": {
            "type": "minecraft:match_block", "blocks": NS + "slag_brick_slab", "state": {"type": "double"}}},
        {"type": "minecraft:explosion_decay"}]), False)


def both(name, *values):
    tag("c/item/" + name, *values)
    tag("c/block/" + name, *values)


def tagged():
    pick = "minecraft/block/mineable/pickaxe"
    for id in MINED:
        ores = [NS + f"{id}_ore", NS + f"deepslate_{id}_ore"]
        both("ores/" + id, *ores)
        both("ores", f"#c:ores/{id}")
        both("ores_in_ground/stone", ores[0])
        both("ores_in_ground/deepslate", ores[1])
        both("ore_rates/singular", *ores)
        both(f"storage_blocks/raw_{id}", NS + f"raw_{id}_block")
        both("storage_blocks", f"#c:storage_blocks/raw_{id}")
        tag(f"c/item/raw_materials/{id}", NS + f"raw_{id}")
        tag("c/item/raw_materials", f"#c:raw_materials/{id}")
        tag(f"vailor_machina/item/scree/{id}", NS + f"{id}_scree")
        tag(pick, *ores, NS + f"raw_{id}_block", NS + f"{id}_block")
        tag(f"minecraft/block/needs_{FOUND[id][1]}_tool", *ores, NS + f"raw_{id}_block", NS + f"{id}_block")
    for row in SUBSTANCES:
        if row["id"] in ("copper", "gold", "iron"):
            tag(f"vailor_machina/item/scree/{row['id']}", NS + f"{row['id']}_scree")
    for id in METALS:
        both(f"storage_blocks/{id}", NS + f"{id}_block")
        both("storage_blocks", f"#c:storage_blocks/{id}")
        for form in ("ingot", "nugget"):
            tag(f"c/item/{form}s/{id}", NS + f"{id}_{form}")
            tag(f"c/item/{form}s", f"#c:{form}s/{id}")
        tag("minecraft/item/metal_nuggets", NS + f"{id}_nugget")
    tag("minecraft/block/mineable/axe", NS + "wash_trough")
    for id in SCREES:
        for done in ("washed", "roasted"):
            tag(f"vailor_machina/item/{done}_scree", f"#vailor_machina:{done}_scree/{id}")
        tag(f"vailor_machina/item/washed_scree/{id}", NS + f"washed_{id}_scree")
        tag(f"vailor_machina/item/roasted_scree/{id}", NS + f"roasted_{id}_scree")
    for id in PLATED:
        tag(f"c/item/plates/{id}", NS + f"{id}_plate")
        tag("c/item/plates", f"#c:plates/{id}")
    for id in MADE + [r["id"] for r in ALLOYS]:
        tag(pick, NS + f"{id}_block")
        tag(f"minecraft/block/needs_{level(id)}_tool", NS + f"{id}_block")
    for row in (r for r in SUBSTANCES + ALLOYS if r["id"] in {g["id"] for g in GEAR}):
        tag("minecraft/item/trim_materials", NS + f"{row['id']}_ingot")
        write(DATA / f"vailor_machina/trim_material/{row['id']}.json", {"palette_id": f"{NS}trim/{row['id']}", "description": {
            "color": "#" + row["shades"].split()[4 if holds(row["id"], "netherite") else 3].upper(), "translate": f"trim_material.vailor_machina.{row['id']}"}})
    for row in GEAR:
        id = row["id"]
        for kind in TOOLS:
            tag(f"minecraft/item/{kind}s", NS + f"{id}_{kind}")
        tag("c/item/tools/melee_weapon", *(NS + f"{id}_{kind}" for kind in ("sword", "axe", "spear")))
        tag("c/item/tools/mining_tool", NS + f"{id}_pickaxe")
        for piece, place in ARMOR.items():
            tag(f"minecraft/item/{place}_armor", NS + f"{id}_{piece}")
            if row["piglins_calm"] == "yes":
                tag("minecraft/item/piglin_safe_armor", NS + f"{id}_{piece}")
        if row["piglins_calm"] == "yes":
            tag("minecraft/item/piglin_loved", *(NS + f"{id}_{form}" for form in ("ingot", "block", *TOOLS, *ARMOR)))
        tag(f"vailor_machina/item/repairs_{id}", f"#c:ingots/{id}")
    tag("minecraft/block/mineable/shovel", NS + "slag_gravel")
    tag(pick, *(NS + n for n in ("bloomery", "crucible", "tower_hearth", "tower_mouth", "converter", "trip_hammer", "rolling_mill", "slag_bricks", "slag_brick_stairs", "slag_brick_slab", "slag_brick_wall")))
    tag("vailor_machina/block/tower_bricks", NS + "slag_bricks", *("minecraft:" + n for n in (
        "bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "chiseled_stone_bricks", "nether_bricks", "cracked_nether_bricks",
        "chiseled_nether_bricks", "red_nether_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "mud_bricks", "tuff_bricks",
        "polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "cinnabar_bricks")))
    for kind in ("stairs", "slab", "wall"):
        plural = kind if kind == "stairs" else kind + "s"
        tag(f"minecraft/block/{plural}", NS + "slag_brick_" + kind)
        tag(f"minecraft/item/{plural}", NS + "slag_brick_" + kind)
    tag("vailor_machina/entity_type/nether_creatures", *("minecraft:" + n for n in (
        "blaze", "ghast", "hoglin", "magma_cube", "piglin", "piglin_brute", "strider", "wither", "wither_skeleton", "zoglin", "zombified_piglin")))
    tag("vailor_machina/worldgen/biome/has_tin", "#minecraft:is_overworld")
    tag("vailor_machina/worldgen/biome/has_much_tin", "#minecraft:is_hill", "#minecraft:is_mountain")
    tag("vailor_machina/worldgen/biome/has_nickel", "#minecraft:is_overworld")
    tag("vailor_machina/worldgen/biome/has_silver", "#minecraft:is_overworld")
    tag("vailor_machina/worldgen/biome/has_much_silver", "#c:is_cold/overworld")
    for path, values in tags.items():
        space, kind, name = path.split("/", 2)
        file = DATA / space / "tags" / kind / (name + ".json")
        if path in (pick, "minecraft/block/mineable/axe"):  # make_models.py writes the older machines
            old = json.loads(file.read_text(encoding="utf-8"))["values"] if file.exists() else []
            values = old + [v for v in values if v not in old]
        write(file, {"values": values})


# --------------------------------------------------------------------------------------------------------------- ground

def vein(name, metal, size, count, shape, low, high):
    """count: how many veins a chunk gets. shape: trapezoid has most of them halfway between low and high."""
    ore, deep = NS + f"{metal}_ore", NS + f"deepslate_{metal}_ore"
    stone, slate, other, ice = ({"predicate_type": "minecraft:tag_match", "tag": f"minecraft:{t}_ore_replaceables"}
                                for t in ("stone", "deepslate", "height_specific", "ice_cave"))

    def lump(size, *targets):
        return {"placement": [], "feature": {"type": "minecraft:ore", "discard_chance_on_air_exposure": 0.0, "size": size,
                                             "targets": [{"target": target, "state": state} for target, state in targets]}}

    def high_up(target):
        return {"predicate_type": "minecraft:all_of", "rules": [{"predicate_type": "minecraft:height_match", "min_inclusive": 4, "max_inclusive": 2031}, target]}
    ores = lump(size, (stone, ore), (slate, deep), (high_up(other), ore), (other, deep))
    placing(name, ores["feature"], count, shape, low, high)
    if name == "ore_tin_hills":
        return
    # In the ice caves a vein brings a patch of rock to lie in, as vanilla's do there.
    rock = lump(size + 11, (stone, "minecraft:stone"), (slate, "minecraft:deepslate"), (high_up(ice), "minecraft:stone"), (ice, "minecraft:deepslate"))
    placing(name + "_in_ice", {"type": "minecraft:sequence", "features": [rock, ores]}, count, shape, low, high)


def placing(name, feature, count, shape, low, high):
    write(DATA / f"vailor_machina/worldgen/feature/{name}.json", feature)
    write(DATA / f"vailor_machina/worldgen/placed_feature/{name}.json", {"feature": NS + name, "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:" + shape, "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": high}}},
        {"type": "minecraft:biome"}]})


def ground():
    vein("ore_tin", "tin", 7, 6, "trapezoid", -16, 80)
    vein("ore_tin_hills", "tin", 9, 14, "trapezoid", 48, 208)
    vein("ore_nickel", "nickel", 4, 8, "trapezoid", -80, 32)
    vein("ore_silver", "silver", 6, 3, "trapezoid", -64, 32)
    vein("ore_silver_cold", "silver", 6, 6, "trapezoid", -64, 48)


# --------------------------------------------------------------------------------------------------- advancements, words

def step(name, parent, icon, head, text, *items, frame=None, criterion=None):
    """Having one of the items is enough, unless there is a criterion of its own."""
    criterion = criterion or {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(items) if len(items) > 1 else items[0]}]}}
    display = {"icon": {"id": NS + icon}, "title": {"translate": f"advancements.vailor_machina.metallurgy.{name}.title"},
               "description": {"translate": f"advancements.vailor_machina.metallurgy.{name}.description"}}
    if frame:
        display["frame"] = frame
    if parent is None:
        display.update(background=NS + "block/slag_bricks", announce_to_chat=False, show_toast=False)
    write(DATA / f"vailor_machina/advancement/metallurgy/{name}.json", {
        **({"parent": NS + "metallurgy/" + parent} if parent else {}), "criteria": {"done": criterion}, "requirements": [["done"]], "display": display})
    words[f"advancements.vailor_machina.metallurgy.{name}.title"] = head
    words[f"advancements.vailor_machina.metallurgy.{name}.description"] = text


def advancements():
    def gear(id, *kinds):
        return [NS + f"{id}_{kind}" for kind in kinds]
    step("root", None, "crucible", "Metallurgy", "Hold a brick or some raw tin. Tin lies near the surface, most of all in hills and mountains. Seven bricks make a crucible.",
         "minecraft:brick", NS + "raw_tin")
    step("crucible", "root", "crucible", "Melting Pot", "Make a crucible and set it on a campfire. Throw metal in and use an empty hand on it to see what is missing.", NS + "crucible")
    step("bronze", "crucible", "bronze_ingot", "Three to One", "Melt three copper with one tin and take the bronze out with an empty hand. A hopper below does it for you.", NS + "bronze_ingot")
    step("muddled_metal", "crucible", "muddled_metal", "That Is Not an Alloy", "Take a wrong mixture out by sneaking with an empty hand. Nothing is lost: melt the lump again and add what is missing, or use it on a water cauldron to crack it into its parts.", NS + "muddled_metal")
    step("bronze_gear", "bronze", "bronze_pickaxe", "Bronze Age", "Craft any tool, weapon or armor of bronze. It lasts longer than iron, and a bronze pickaxe mines iron, but not silver.",
         *gear("bronze", *TOOLS, *ARMOR))
    step("bloomery", "root", "bloomery", "Hearth and Shaft", "Make a bloomery. Fill it by turns: one charcoal, then two raw ore, and again, up to four times. Then light it.", NS + "bloomery")
    step("slag", "bloomery", "slag", "Nothing Goes to Waste", "Take metal and slag out of a bloomery with an empty hand. It gives more metal than a furnace, and slag makes bricks and fast paths. Bellows make it burn faster.", NS + "slag")
    step("silver", "bronze_gear", "raw_silver", "Moon in the Deep", "Mine silver with an iron pickaxe. It lies deep, and there is more of it under cold lands.", NS + "raw_silver")
    step("sterling_silver", "silver", "sterling_silver_ingot", "Sterling", "Melt three silver with one copper. The undead fear it, and armor of it shortens poison and wither.", NS + "sterling_silver_ingot")
    step("undead", "sterling_silver", "sterling_silver_sword", "Rest in Peace", "Kill an undead monster with a tool or weapon of sterling silver.", frame="goal", criterion={
        "trigger": "minecraft:player_killed_entity", "conditions": {
            "entity": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:entity_type": "#minecraft:sensitive_to_smite"}},
            "killing_blow": {"direct_entity": {"minecraft:entity_type": "minecraft:player", "minecraft:equipment": {
                "mainhand": {"items": gear("sterling_silver", *TOOLS)}}}}}})
    step("rose_gold", "bronze", "rose_gold_ingot", "Blushing Gold", "Melt three gold with one copper. It digs fast, takes enchantments well, outlasts gold, and piglins like it as much.", NS + "rose_gold_ingot")
    step("red_copper", "crucible", "red_copper_pickaxe", "Warmed Up", "Melt three copper with one redstone and make a tool of it. Keep digging and it gets faster. Lapis, quartz and emeralds go into the crucible too, each with its own metal.",
         *gear("red_copper", *TOOLS))
    step("silicon_iron", "red_copper", "silicon_iron_boots", "Spring in Your Step", "Melt three iron with one quartz. Iron needs bellows blowing into the fire. Boots of it soften falls, and all of it wears slowly.", NS + "silicon_iron_ingot")
    step("blue_gold", "rose_gold", "blue_gold_sword", "Lessons Learned", "Melt three gold with one lapis lazuli. Nothing takes enchantments better, and monsters slain with it give more experience.", NS + "blue_gold_ingot")
    step("emerald_silver", "silver", "emerald_silver_pickaxe", "Lucky Strike", "Melt three silver with one emerald. Tools of it now and then find one more in an ore or on a creature.", NS + "emerald_silver_ingot")
    step("netherite_alloy", "silicon_iron", "netherite_bronze_ingot", "A Little Goes a Long Way", "Melt one netherite ingot with three bronze or three sterling silver. It takes a fire with strong bellows: two of them, or a fast shaft.",
         NS + "netherite_bronze_ingot", NS + "netherite_silver_ingot", frame="goal")
    step("gilded_netherite", "netherite_alloy", "gilded_netherite_ingot", "Worth Its Weight", "Melt three netherite ingots with one gold ingot over soul fire and strong bellows.", NS + "gilded_netherite_ingot", frame="challenge")
    step("nickel", "bloomery", "raw_nickel", "The Copper Demon", "Mine nickel with an iron pickaxe, deep down in small veins. It is as hard to melt as iron: a crucible melts it only with bellows blowing into the fire.", NS + "raw_nickel")


def steps_to_steel():
    step("pig_iron", "slag", "tower_hearth", "Iron That Runs", "Build a blast tower: a hearth in the middle of one side, rings of eight bricks at least five high, a mouth on top. Blow into its foot with bellows and tap pig iron.", NS + "pig_iron_ingot")
    step("steel", "pig_iron", "converter", "The Moment Between", "Blow air through pig iron in a converter. When white sparks fly, turn its shaft and pour: that is steel. Too soon it is still pig iron, too late soft iron.",
         NS + "steel_ingot", frame="goal")
    step("steel_gear", "steel", "steel_pickaxe", "Man of Steel", "Craft any tool, weapon or armor of steel. It is better than iron in everything.", *[NS + f"steel_{kind}" for kind in (*TOOLS, *ARMOR)])
    step("washed_scree", "root", "wash_trough", "Panning Out", "Set a washing trough beside flowing water and put scree from the gristjaw in. It gives a little more metal, and now and then a nugget of another.", "#vailor_machina:washed_scree")
    step("roasted_scree", "washed_scree", "roasted_iron_scree", "Roast Before Use", "Roast washed scree on a campfire or in a smoker. Smelted after that it gives a third more than an ingot.", "#vailor_machina:roasted_scree")
    step("trip_hammer", "crucible", "trip_hammer", "Heavy Hitter", "Make a trip hammer and turn its shaft. It beats raw metal clean without a fire, and ingots into plates.", NS + "trip_hammer")
    step("plates", "trip_hammer", "iron_plate", "Flat Out", "Beat or roll an ingot into a plate. Helmets, chestplates and leggings of plates need one less than of ingots.", "#c:plates")
    step("rolling_mill", "plates", "rolling_mill", "On a Roll", "Make a rolling mill of steel. It makes plates three times as fast as the hammer, but needs a strong shaft.", NS + "rolling_mill")
    step("diamond_steel", "steel_gear", "diamond_steel_pickaxe", "Four from One", "Melt three steel with one diamond over a fire with bellows. A pickaxe of it mines obsidian.", NS + "diamond_steel_ingot")
    step("netherite_steel", "diamond_steel", "netherite_steel_ingot", "Black Steel", "Melt three steel with one netherite ingot over a fire with strong bellows. It hardly falls short of netherite, and fire does not touch it.",
         NS + "netherite_steel_ingot", frame="challenge")


def say():
    for id in MINED:
        name = title(id)
        words.update({f"block.vailor_machina.{id}_ore": f"{name} Ore", f"block.vailor_machina.deepslate_{id}_ore": f"Deepslate {name} Ore",
                      f"block.vailor_machina.raw_{id}_block": f"Block of Raw {name}", f"item.vailor_machina.raw_{id}": f"Raw {name}",
                      f"item.vailor_machina.{id}_scree": f"{name} Scree"})
    for id in METALS:
        name = title(id)
        words.update({f"block.vailor_machina.{id}_block": f"Block of {name}", f"item.vailor_machina.{id}_ingot": f"{name} Ingot",
                      f"item.vailor_machina.{id}_nugget": f"{name} Nugget"})
    for id in SCREES:
        for done in ("washed", "roasted"):
            words[f"item.vailor_machina.{done}_{id}_scree"] = f"{title(done)} {title(id)} Scree"
    for id in PLATED:
        words[f"item.vailor_machina.{id}_plate"] = f"{title(id)} Plate"
    for row in SUBSTANCES + ALLOYS:
        words[f"metal.vailor_machina.{row['id']}"] = {"redstone": "Redstone Dust", "lapis": "Lapis Lazuli", "quartz": "Nether Quartz"}.get(row["id"], title(row["id"]))
    for row in GEAR:
        words[f"trim_material.vailor_machina.{row['id']}"] = title(row["id"]) + " Material"
    for row in GEAR:
        for kind in (*TOOLS, *ARMOR):
            words[f"item.vailor_machina.{row['id']}_{kind}"] = f"{title(row['id'])} {title(kind)}"
    for kind, names in (("block", ("bloomery", "crucible", "tower_hearth", "tower_mouth", "converter", "trip_hammer", "rolling_mill", "wash_trough", "slag_gravel", "slag_bricks", "slag_brick_stairs", "slag_brick_slab", "slag_brick_wall")),
                        ("item", ("slag", "muddled_metal"))):
        words.update({f"{kind}.vailor_machina.{name}": title(name) for name in names})
    words.update({
        "itemGroup.vailor_machina.metallurgy": "Machina: Metallurgy Expanded",
        "metal.vailor_machina.amount": "%s %s",
        "trait.vailor_machina.silver.tools": "Hurts the undead",
        "trait.vailor_machina.silver.armor": "Shortens Wither and Poison",
        "trait.vailor_machina.silver.boots": "Shortens Wither and Poison",
        "trait.vailor_machina.momentum.tools": "Digs faster the longer it digs",
        "trait.vailor_machina.lore.tools": "Enchants best, and its kills give more experience",
        "trait.vailor_machina.lore.armor": "Enchants best of all",
        "trait.vailor_machina.lore.boots": "Enchants best of all",
        "trait.vailor_machina.spring.tools": "Wears slowly",
        "trait.vailor_machina.spring.armor": "Wears slowly",
        "trait.vailor_machina.spring.boots": "Softens falls",
        "trait.vailor_machina.luck.tools": "Finds more in ores and on creatures",
        "trait.vailor_machina.lasting.tools": "Lasts longest of all",
        "trait.vailor_machina.bane.tools": "Hurts the undead and the creatures of the Nether",
        "trait.vailor_machina.bane.armor": "Shortens Wither and Poison",
        "trait.vailor_machina.bane.boots": "Shortens Wither and Poison",
        "trait.vailor_machina.gilded.tools": "Enchants like gold",
        "trait.vailor_machina.gilded.armor": "Enchants like gold",
        "trait.vailor_machina.gilded.boots": "Enchants like gold",
        "crucible.vailor_machina.empty": "Empty. Put metal in: ingots, nuggets, blocks or raw ore.",
        "crucible.vailor_machina.no_fire": "Needs a fire under it or beside it.",
        "crucible.vailor_machina.warming": "Getting hot: %s of %s degrees.",
        "crucible.vailor_machina.weak_fire": "At %s of %s degrees. It needs a hotter fire.",
        "crucible.vailor_machina.bellows": "At %s of %s degrees. Blow into the fire with bellows.",
        "crucible.vailor_machina.too_hard": "At %s of %s degrees. Not even bellows make this fire hot enough. Soul fire is hotter.",
        "crucible.vailor_machina.melting": "Turning into %s.",
        "crucible.vailor_machina.ready": "%s is ready. Take it with an empty hand.",
        "crucible.vailor_machina.missing": "Add %s for %s.",
        "crucible.vailor_machina.alone": "Too much for an alloy. Sneak and use an empty hand to take it out.",
        "crucible.vailor_machina.muddled": "This makes no alloy. Sneak and use an empty hand to take it out.",
        "crucible.vailor_machina.taken": "Took %s.",
        "crucible.vailor_machina.full": "No room for that.",
        "tower.vailor_machina.plan.gap": "%s bricks are missing in layer %s of the tower, one of them at %s.",
        "tower.vailor_machina.plan.blocked": "Something is in the way at %s. The middle of the tower has to be hollow.",
        "tower.vailor_machina.plan.no_mouth": "The walls stand. Set a tower mouth in the middle on top, at %s.",
        "tower.vailor_machina.plan.too_low": "Too low: the mouth belongs in layer %s or higher, not at %s.",
        "tower.vailor_machina.plan.too_high": "Too high: at most %s layers. Set a tower mouth in the middle at %s.",
        "tower.vailor_machina.empty": "The tower stands, %s high. One charcoal or coal smelts %s iron in it. Fill it at the top.",
        "tower.vailor_machina.charge": "%s iron, %s fuel.",
        "tower.vailor_machina.no_fuel": "It needs charcoal or coal.",
        "tower.vailor_machina.unlit": "Light the hearth.",
        "tower.vailor_machina.no_iron": "It needs iron: ingots, raw iron or scree.",
        "tower.vailor_machina.full": "No room at the foot. Tap it.",
        "tower.vailor_machina.no_air": "The fire waits for air. Blow into the lowest bricks with bellows.",
        "tower.vailor_machina.burning": "It runs.",
        "tower.vailor_machina.from_above": "Fill the tower at the top.",
        "tower.vailor_machina.no_hearth": "This is not on a finished tower. Use an empty hand on the hearth to see what is missing.",
        "trough.vailor_machina.no_water": "It needs flowing water beside it or falling on it.",
        "trough.vailor_machina.empty": "Put scree from the gristjaw in.",
        "trough.vailor_machina.washing": "Washing.",
        "trough.vailor_machina.full": "No room. Take out what is in it.",
        "converter.vailor_machina.empty": "Empty. Put pig iron in.",
        "converter.vailor_machina.charge": "%s %s.",
        "converter.vailor_machina.no_air": "Blow into it with bellows.",
        "converter.vailor_machina.blowing": "The carbon burns. Wait for white sparks.",
        "converter.vailor_machina.steel": "Pour it now: turn the shaft.",
        "converter.vailor_machina.soft": "Blown too long: all carbon is gone. Turn the shaft to pour.",
        "converter.vailor_machina.tilted": "Tipped over. It swings back when the shaft stops.",
        "bloomery.vailor_machina.empty": "Empty. Start with one charcoal.",
        "bloomery.vailor_machina.layers": "%s charcoal, %s %s.",
        "bloomery.vailor_machina.ore": "ore",
        "bloomery.vailor_machina.needs_ore": "Add raw ore.",
        "bloomery.vailor_machina.more_ore": "Add one more ore, or light it.",
        "bloomery.vailor_machina.more": "Light it, or add charcoal for more.",
        "bloomery.vailor_machina.full": "Full. Light it.",
        "bloomery.vailor_machina.burning": "Burning, %s%% done. Bellows make it faster.",
        "bloomery.vailor_machina.done": "Done. Take the metal and slag with an empty hand.",
        "bloomery.vailor_machina.no_coal": "Coal spoils the metal. Use charcoal.",
        "bloomery.vailor_machina.one_ore": "One kind at a time. There is %s in it."})
    for row in GEAR:
        words[f"tag.item.vailor_machina.repairs_{row['id']}"] = f"Repairs {title(row['id'])}"
    for tagged_as in tags:
        space, kind, name = tagged_as.split("/", 2)
        if kind == "item" and (space == "c" or "scree/" in name):
            last = title(name.split("/")[-1])
            form = {"ingots": "Ingots", "nuggets": "Nuggets", "ores": "Ores", "storage_blocks": "Storage Blocks", "raw_materials": "Raw Materials",
                    "scree": "Scree", "plates": "Plates", "washed_scree": "Washed Scree", "roasted_scree": "Roasted Scree"}.get(name.split("/")[0])
            if form and "/" in name:
                words[f"tag.item.{space}.{name.replace('/', '.')}"] = f"{last} {form}"
    path = ASSETS / "lang/en_us.json"
    lang = json.loads(path.read_text(encoding="utf-8"))
    lang.update(words)
    path.write_text(json.dumps(lang, indent="\t", ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    looks()
    recipes()
    loot()
    tagged()
    ground()
    advancements()
    steps_to_steel()
    say()

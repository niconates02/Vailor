"""Writes the data and models of the three wood sets and their trees. Run from mods/wilds: python art/make_trees.py"""
import make_plants as base
from make_plants import CAREFUL, DATA, INTACT, NS, ASSETS, both, drop, is_state, loot, own, pool, recipe, tag, write

MC = "minecraft:block/"

# Where each tree grows, how it is spread, and how big it gets.
TREES = {
    "willow": {"biomes": ["#c:is_river", "#c:is_swamp"], "one_in": 2, "count": 2, "water": 1, "foliage": own("willow"), "radius": 3, "height": (7, 2, 0)},
    "palm": {"biomes": ["minecraft:beach"], "one_in": 3, "count": 2, "water": 0, "foliage": own("palm"), "radius": 4, "height": (8, 3, 0)},
    "baobab": {"biomes": ["#c:is_savanna"], "one_in": 12, "count": 1, "water": 0, "foliage": "minecraft:acacia_foliage_placer", "radius": 2, "height": (9, 3, 0)},
}
COMPASS = {"north": 0, "east": 90, "south": 180, "west": 270}


def state_model(name, x=0, y=0, uvlock=False):
    out = {"model": own("block/" + name)}
    if x:
        out["x"] = x
    if y % 360:
        out["y"] = y % 360
    if uvlock and (x or y % 360):
        out["uvlock"] = True
    return out


def cube_item(name, model=None):
    base.block_item_model(name, model or name)


def pillar(name, side, end):
    base.model(name, MC + "cube_column", side=side, end=end)
    base.model(name + "_horizontal", MC + "cube_column_horizontal", side=side, end=end)
    base.blockstate(name, {
        "axis=x": state_model(name + "_horizontal", 90, 90), "axis=y": state_model(name),
        "axis=z": state_model(name + "_horizontal", 90)})
    cube_item(name)


def bark(name, side):
    base.model(name, MC + "cube_column", side=side, end=side)
    base.blockstate(name, {"axis=x": state_model(name, 90, 90), "axis=y": state_model(name), "axis=z": state_model(name, 90)})
    cube_item(name)


def stairs(name, planks):
    for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        base.model(name + suffix, MC + parent, bottom=planks, top=planks, side=planks)
    variants = {}
    for facing, turn in COMPASS.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                # The models face east. A left corner is a right one turned back; upside down the two swap.
                y = turn - 90
                if half == "bottom" and shape.endswith("left"):
                    y -= 90
                if half == "top" and shape.endswith("right"):
                    y += 90
                corner = "" if shape == "straight" else "_" + shape.split("_")[0]
                variants[f"facing={facing},half={half},shape={shape}"] = state_model(name + corner, 180 if half == "top" else 0, y, True)
    base.blockstate(name, variants)
    cube_item(name)


def slab(name, planks):
    base.model(name, MC + "slab", bottom=planks, top=planks, side=planks)
    base.model(name + "_top", MC + "slab_top", bottom=planks, top=planks, side=planks)
    base.blockstate(name, {"type=bottom": state_model(name), "type=double": state_model(planks), "type=top": state_model(name + "_top")})
    cube_item(name)


def fence(name, planks):
    for part in ("post", "side", "inventory"):
        base.model(f"{name}_{part}", f"{MC}fence_{part}", texture=planks)
    write(ASSETS / f"blockstates/{name}.json", {"multipart": [{"apply": state_model(name + "_post")}] + [
        {"when": {side: "true"}, "apply": state_model(name + "_side", 0, turn) | {"uvlock": True}} for side, turn in COMPASS.items()]})
    cube_item(name, name + "_inventory")


def fence_gate(name, planks):
    for suffix in ("", "_open", "_wall", "_wall_open"):
        base.model(name + suffix, f"{MC}template_fence_gate{suffix}", texture=planks)
    base.blockstate(name, {
        f"facing={facing},in_wall={wall},open={open_}":
            state_model(name + ("_wall" if wall == "true" else "") + ("_open" if open_ == "true" else ""), 0, turn + 180) | {"uvlock": True}
        for facing, turn in COMPASS.items() for wall in ("false", "true") for open_ in ("false", "true")})
    cube_item(name)


def door(name):
    variants = {}
    for half, part in (("lower", "bottom"), ("upper", "top")):
        for hinge in ("left", "right"):
            for open_ in ("false", "true"):
                model = f"{name}_{part}_{hinge}" + ("_open" if open_ == "true" else "")
                base.model(model, f"{MC}door_{part}_{hinge}" + ("_open" if open_ == "true" else ""), bottom=name + "_bottom", top=name + "_top")
                swing = 0 if open_ == "false" else 90 if hinge == "left" else -90
                for facing, turn in COMPASS.items():
                    variants[f"facing={facing},half={half},hinge={hinge},open={open_}"] = state_model(model, 0, turn - 90 + swing)
    base.blockstate(name, variants)
    base.item_model(name, "item/" + name)


def trapdoor(name):
    for part in ("bottom", "top", "open"):
        base.model(f"{name}_{part}", f"{MC}template_trapdoor_{part}", texture=name)
    base.blockstate(name, {
        f"facing={facing},half={half},open={open_}":
            state_model(name + "_open", 0, turn) if open_ == "true" else state_model(f"{name}_{half}")
        for facing, turn in COMPASS.items() for half in ("bottom", "top") for open_ in ("false", "true")})
    cube_item(name, name + "_bottom")


def plate(name, planks):
    base.model(name, MC + "pressure_plate_up", texture=planks)
    base.model(name + "_down", MC + "pressure_plate_down", texture=planks)
    base.blockstate(name, {"powered=false": state_model(name), "powered=true": state_model(name + "_down")})
    cube_item(name)


def button(name, planks):
    for suffix, parent in (("", "button"), ("_pressed", "button_pressed"), ("_inventory", "button_inventory")):
        base.model(name + suffix, MC + parent, texture=planks)
    variants = {}
    for powered, suffix in (("false", ""), ("true", "_pressed")):
        for facing, turn in COMPASS.items():
            variants[f"face=floor,facing={facing},powered={powered}"] = state_model(name + suffix, 0, turn)
            variants[f"face=wall,facing={facing},powered={powered}"] = state_model(name + suffix, 90, turn, True)
            variants[f"face=ceiling,facing={facing},powered={powered}"] = state_model(name + suffix, 180, turn + 180)
    base.blockstate(name, variants)
    cube_item(name, name + "_inventory")


def signs(wood):
    """Sixteen ways round, made of four models a sixteenth apart that are then turned by quarters."""
    planks, chain_wood = f"{wood}_planks", f"stripped_{wood}_log"
    for part, template in (("sign", "template_sign"), ("hanging_sign", "template_hanging_sign"), ("hanging_sign_attached", "template_attached_hanging_sign")):
        for i in range(4):
            hanging = part != "sign"
            base.model(f"{wood}_{part}_rot_{i}", f"{MC}{template}_rot_{i}",
                       all=f"{wood}_hanging_sign" if hanging else f"{wood}_sign", particle=chain_wood if hanging else planks)
    base.blockstate(f"{wood}_sign", {f"rotation={r}": state_model(f"{wood}_sign_rot_{r % 4}", 0, r // 4 * 90) for r in range(16)})
    base.blockstate(f"{wood}_hanging_sign", {
        f"attached={attached},rotation={r}": state_model(f"{wood}_hanging_sign{suffix}_rot_{r % 4}", 0, r // 4 * 90)
        for attached, suffix in (("false", ""), ("true", "_attached")) for r in range(16)})
    for part, particle in (("sign", planks), ("hanging_sign", chain_wood)):
        name = f"{wood}_wall_{part}"
        base.model(name, f"{MC}template_wall_{part}", all=f"{wood}_{part}", particle=particle)
        base.blockstate(name, {f"facing={facing}": state_model(name, 0, turn + 180) for facing, turn in COMPASS.items()})
        base.item_model(f"{wood}_{part}", f"item/{wood}_{part}")
        loot(f"{wood}_{part}", pool(drop(own(f"{wood}_{part}")), condition=INTACT))


def shelf(wood):
    """The body never changes. The wall behind the items does: three pockets, or one long niche while powered."""
    name = f"{wood}_shelf"
    backs = {"unpowered": {"powered": "false"}}
    backs |= {part: {"powered": "true", "side_chain": part} for part in ("unconnected", "left", "center", "right")}
    for suffix, template in [("", "body"), ("_inventory", "inventory")] + [("_" + back, back) for back in backs]:
        base.model(name + suffix, f"{MC}template_shelf_{template}", all=name, particle=f"stripped_{wood}_log")
    parts = [("", {})] + [("_" + back, when) for back, when in backs.items()]
    write(ASSETS / f"blockstates/{name}.json", {"multipart": [
        {"apply": state_model(name + suffix, 0, turn), "when": {"facing": facing, **when}}
        for suffix, when in parts for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
    cube_item(name, name + "_inventory")


def boats(wood):
    for boat in (f"{wood}_boat", f"{wood}_chest_boat"):
        base.item_model(boat, "item/" + boat)
        base.lang[f"item.{NS}.{boat}"] = base.title(boat if "chest" not in boat else f"{wood}_boat_with_chest").replace("With", "with")
        base.lang[f"entity.{NS}.{boat}"] = base.lang[f"item.{NS}.{boat}"]
    tag(("minecraft", "entity_type/boat"), own(f"{wood}_boat"))
    tag(("minecraft", "item/boats"), own(f"{wood}_boat"))
    tag(("minecraft", "item/chest_boats"), own(f"{wood}_chest_boat"))


# ---------------------------------------------------------------- drops and recipes

def drops(wood):
    names = [f"{wood}_{part}" for part in ("sapling", "log", "wood", "planks", "stairs", "fence", "fence_gate", "trapdoor", "pressure_plate", "button", "shelf")]
    for name in names + [f"stripped_{wood}_log", f"stripped_{wood}_wood"]:
        loot(name, pool(drop(own(name)), condition=INTACT))
    loot(f"{wood}_door", pool(drop(own(f"{wood}_door"), condition=is_state(f"{wood}_door", half="lower")), condition=INTACT))
    loot(f"{wood}_slab", pool(drop(own(f"{wood}_slab"), modifier=[
        {"type": "minecraft:set_count", "condition": is_state(f"{wood}_slab", type="double"), "count": 2},
        {"type": "minecraft:explosion_decay"}])))

    def by_luck(*chances):
        return {"type": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": list(chances)}
    # A baobab needs four saplings but has few leaves, so it drops them twice as often.
    luck = (0.1, 0.125, 0.15, 0.2) if wood == "baobab" else (0.05, 0.0625, 0.08, 0.1)
    loot(f"{wood}_leaves",
         pool({"type": "minecraft:alternatives", "children": [
             drop(own(f"{wood}_leaves"), condition=CAREFUL),
             drop(own(f"{wood}_sapling"), condition={"type": "minecraft:all_of", "terms": [INTACT, by_luck(*luck)]})]}),
         pool(drop("minecraft:stick", condition=by_luck(0.02, 0.022, 0.025, 0.033, 0.1), modifier=[base.between(1, 2), {"type": "minecraft:explosion_decay"}]),
              condition={"type": "minecraft:inverted", "term": CAREFUL}))
    loot(f"potted_{wood}_sapling", pool(drop("minecraft:flower_pot"), condition=INTACT), pool(drop(own(f"{wood}_sapling")), condition=INTACT))


def crafts(wood):
    planks, log = own(f"{wood}_planks"), own(f"{wood}_log")

    def shaped(part, group, count, rows, key, category="building", unlocked_by=planks):
        recipe(f"{wood}_{part}" if not part.startswith("stripped") else part, {
            "type": "minecraft:crafting_shaped", "category": category, "group": group, "key": key, "pattern": rows,
            "result": {"count": count, "id": own(f"{wood}_{part}" if not part.startswith("stripped") else part)}}, unlocked_by)

    recipe(f"{wood}_planks", {"type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
                              "ingredients": ["#" + own(f"{wood}_logs")], "result": {"count": 4, "id": planks}}, "#" + own(f"{wood}_logs"))
    recipe(f"{wood}_button", {"type": "minecraft:crafting_shapeless", "category": "redstone", "group": "wooden_button",
                              "ingredients": [planks], "result": {"id": own(f"{wood}_button")}}, planks)
    p, ps = {"#": planks}, {"#": "minecraft:stick", "W": planks}
    shaped("stairs", "wooden_stairs", 4, ["#  ", "## ", "###"], p)
    shaped("slab", "wooden_slab", 6, ["###"], p)
    shaped("fence", "wooden_fence", 3, ["W#W", "W#W"], ps, "misc")
    shaped("fence_gate", "wooden_fence_gate", 1, ["#W#", "#W#"], ps, "redstone")
    shaped("door", "wooden_door", 3, ["##", "##", "##"], p, "redstone")
    shaped("trapdoor", "wooden_trapdoor", 2, ["###", "###"], p, "redstone")
    shaped("pressure_plate", "wooden_pressure_plate", 1, ["##"], p, "redstone")
    shaped("wood", "bark", 3, ["##", "##"], {"#": log}, unlocked_by=log)
    shaped("sign", "wooden_sign", 3, ["###", "###", " X "], {"#": planks, "X": "minecraft:stick"}, "misc")
    shaped("hanging_sign", "wooden_hanging_sign", 6, ["X X", "###", "###"], {"#": own(f"stripped_{wood}_log"), "X": "minecraft:iron_chain"},
           "misc", own(f"stripped_{wood}_log"))
    shaped("shelf", "shelf", 6, ["###", "   ", "###"], {"#": own(f"stripped_{wood}_log")}, "misc", own(f"stripped_{wood}_log"))
    shaped("boat", "boat", 1, ["# #", "###"], p, "misc")
    recipe(f"{wood}_chest_boat", {"type": "minecraft:crafting_shapeless", "group": "chest_boat", "ingredients": ["minecraft:chest", own(f"{wood}_boat")],
                                  "result": {"id": own(f"{wood}_chest_boat")}}, own(f"{wood}_boat"))
    shaped(f"stripped_{wood}_wood", "bark", 3, ["##", "##"], {"#": own(f"stripped_{wood}_log")}, unlocked_by=own(f"stripped_{wood}_log"))


def joins(wood):
    logs = [own(n) for n in (f"{wood}_log", f"{wood}_wood", f"stripped_{wood}_log", f"stripped_{wood}_wood")]
    for kind in ("block", "item"):
        tag((NS, f"{kind}/{wood}_logs"), *logs)
    both("logs_that_burn", "#" + own(f"{wood}_logs"))
    tag(("minecraft", "block/overworld_natural_logs"), own(f"{wood}_log"))
    for group, part in (("planks", "planks"), ("leaves", "leaves"), ("saplings", "sapling"), ("wooden_stairs", "stairs"),
                        ("wooden_slabs", "slab"), ("wooden_fences", "fence"), ("fence_gates", "fence_gate"),
                        ("wooden_doors", "door"), ("wooden_trapdoors", "trapdoor"),
                        ("wooden_pressure_plates", "pressure_plate"), ("wooden_buttons", "button"), ("wooden_shelves", "shelf")):
        both(group, own(f"{wood}_{part}"))
    for group, part in (("standing_signs", "sign"), ("wall_signs", "wall_sign"), ("ceiling_hanging_signs", "hanging_sign"), ("wall_hanging_signs", "wall_hanging_sign")):
        tag(("minecraft", "block/" + group), own(f"{wood}_{part}"))
    tag(("minecraft", "item/signs"), own(f"{wood}_sign"))
    tag(("minecraft", "item/hanging_signs"), own(f"{wood}_hanging_sign"))
    tag(("minecraft", "block/flower_pots"), own(f"potted_{wood}_sapling"))


# ---------------------------------------------------------------- growing

def tree(wood, facts):
    tag((NS, "worldgen/biome/grows/" + wood), *facts["biomes"])
    low, a, b = facts["height"]
    write(DATA / f"worldgen/feature/{wood}.json", {
        "type": "minecraft:tree",
        "below_trunk_provider": {"type": "minecraft:rule_based", "rules": []} if wood == "palm" else "minecraft:soil_beneath_tree",
        "decorators": [], "ignore_vines": True,
        "foliage_placer": {"type": facts["foliage"], "radius": facts["radius"], "offset": 0},
        "foliage_provider": {"id": own(f"{wood}_leaves"), "properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}},
        "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
        "trunk_placer": {"type": own(wood), "base_height": low, "height_rand_a": a, "height_rand_b": b},
        "trunk_provider": {"id": own(f"{wood}_log"), "properties": {"axis": "y"}}})
    write(DATA / f"worldgen/placed_feature/{wood}.json", {"feature": own(wood), "placement": [
        {"type": "minecraft:rarity_filter", "chance": facts["one_in"]}, {"type": "minecraft:count", "count": facts["count"]},
        {"type": "minecraft:in_square"}, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": facts["water"]},
        {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, {"type": "minecraft:biome"},
        {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": own(f"{wood}_sapling")}}]})


def wood_set(wood, facts):
    planks = f"{wood}_planks"
    base.model(planks, MC + "cube_all", all=planks)
    base.blockstate(planks, {"": state_model(planks)})
    cube_item(planks)
    base.model(f"{wood}_leaves", MC + "leaves", all=f"{wood}_leaves")
    base.blockstate(f"{wood}_leaves", {"": state_model(f"{wood}_leaves")})
    cube_item(f"{wood}_leaves")
    base.model(f"{wood}_sapling", MC + "cross", cross=f"{wood}_sapling")
    base.blockstate(f"{wood}_sapling", {"": state_model(f"{wood}_sapling")})
    base.item_model(f"{wood}_sapling", f"block/{wood}_sapling")
    base.model(f"potted_{wood}_sapling", MC + "flower_pot_cross", plant=f"{wood}_sapling")
    base.blockstate(f"potted_{wood}_sapling", {"": state_model(f"potted_{wood}_sapling")})
    for log in (f"{wood}_log", f"stripped_{wood}_log"):
        pillar(log, log, log + "_top")
        bark(log.replace("_log", "_wood"), log)
    stairs(f"{wood}_stairs", planks)
    slab(f"{wood}_slab", planks)
    fence(f"{wood}_fence", planks)
    fence_gate(f"{wood}_fence_gate", planks)
    door(f"{wood}_door")
    trapdoor(f"{wood}_trapdoor")
    plate(f"{wood}_pressure_plate", planks)
    button(f"{wood}_button", planks)
    signs(wood)
    shelf(wood)
    boats(wood)
    drops(wood)
    crafts(wood)
    joins(wood)
    tree(wood, facts)
    for part in ("sapling", "leaves", "log", "wood", "planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "pressure_plate", "button", "shelf", "sign", "hanging_sign"):
        base.lang[f"block.{NS}.{wood}_{part}"] = base.title(f"{wood}_{part}")
    for part in ("log", "wood"):
        base.lang[f"block.{NS}.stripped_{wood}_{part}"] = base.title(f"stripped_{wood}_{part}")
    base.lang[f"block.{NS}.potted_{wood}_sapling"] = base.title(f"potted_{wood}_sapling")


if __name__ == "__main__":
    for wood, facts in TREES.items():
        wood_set(wood, facts)
    base.write_tags()
    base.write_lang()

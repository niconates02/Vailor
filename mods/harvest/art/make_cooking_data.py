"""Writes every recipe, model, tag, loot table, world generation file and name of the cooking slice.

The tables below are the source: change them and run `python art/make_cooking_data.py`. Nourishment
and purpose are rules, so those live in Java (domain/cooking/Menu.java). Wickroot's own files are
kept by hand and never touched here.
"""
import json
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS, DATA = RES / "assets/vailor_harvest", RES / "data/vailor_harvest"
V, M = "vailor_harvest:", "minecraft:"


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent="\t") + "\n", encoding="utf-8", newline="\n")


def full(name):
    """`x` is ours, `mc:x` is vanilla, `@x` is one of our ingredient tags, `#ns:x` is any tag."""
    if name.startswith("@"):
        return "#" + V + "ingredients/" + name[1:]
    if name.startswith("mc:"):
        return M + name[3:]
    return name if name.startswith("#") else V + name


# Tags for new animals are shared by many mods, so take things out here rather than list what goes in.
EXCEPT = {"@fish": "#c:foods/food_poisoning", "@whole_fish": "#c:foods/food_poisoning", "@to_mince": "minecraft:porkchop"}


def ingredient(name):
    """What a recipe asks for. Poisonous fish stay out, and a porkchop is cut into bacon instead of mince."""
    if name in EXCEPT:
        return {"fabric:type": "fabric:difference", "base": full(name), "subtracted": EXCEPT[name]}
    return full(name)


# Words for the cookbook. Anything missing is spelled from its id.
WORDS = {"@fish": "fish", "@whole_fish": "fish", "@meat": "raw meat", "#c:foods/bread": "bread", "#c:eggs": "egg", "#c:mushrooms": "mushroom",
         "#c:buckets/milk": "milk", "#c:buckets/water": "water", "#c:foods/raw_meat": "raw meat", "#c:seeds": "seeds",
         "#c:foods/cooked_meat": "cooked meat", "#c:flours/wheat": "flour", "#c:foods/berry": "berries",
         "@cranberry": "cranberries", "@bird": "raw poultry",
         "@salt": "salt", "@cheese": "cheese", "@butter": "butter", "@dough": "dough", "@oil": "cooking oil",
         "mc:beef": "raw beef", "mc:chicken": "raw chicken", "mc:rabbit": "raw rabbit", "mc:mutton": "raw mutton",
         "mc:porkchop": "raw porkchop", "mc:honey_bottle": "honey", "mc:glass_bottle": "bottle", "mc:cocoa_beans": "cocoa"}


def word(name):
    return WORDS.get(name, name.split(":")[-1].lstrip("@#").split("/")[-1].replace("_", " "))


FLOUR, MILK, WATER, EGG, BERRY, BREAD = ("#c:flours/wheat", "#c:buckets/milk", "#c:buckets/water", "#c:eggs",
                                         "#c:foods/berry", "#c:foods/bread")
SALT, CHEESE, BUTTER, DOUGH, OIL = "@salt", "@cheese", "@butter", "@dough", "@oil"

# dish or product: (ingredients, portions, served in)
POT = {
    "boiled_rice": (["rice", "rice", SALT], 2, "bowl"),
    "tomato_soup": (["@tomato", "@tomato", "@onion", BUTTER], 2, "bowl"),
    "onion_soup": (["@onion", "@onion", BREAD, CHEESE], 2, "bowl"),
    "cabbage_soup": (["@cabbage", "@cabbage", "mc:potato", "mc:carrot"], 2, "bowl"),
    "corn_chowder": (["@corn", "@corn", "mc:potato", "@onion", MILK], 3, "bowl"),
    "chilli_stew": (["@meat", "@meat", "chilli", "@tomato", "@onion"], 3, "bowl"),
    "beetroot_broth": (["mc:beetroot", "mc:beetroot", "@cabbage", "@onion"], 2, "bowl"),
    "woodland_stew": (["#c:mushrooms", "#c:mushrooms", "mc:potato", MILK], 2, "bowl"),
    "pumpkin_soup": (["pumpkin_slice", "pumpkin_slice", "pumpkin_slice", "@onion", BUTTER], 3, "bowl"),
    "rice_porridge": (["rice", "rice", MILK, "mc:honey_bottle"], 2, "bowl"),
    "seafood_stew": (["@fish", "@fish", "@tomato", "@onion", BUTTER], 3, "bowl"),
    "reef_curry": (["mc:tropical_fish", "mc:tropical_fish", "chilli", "@onion", "rice"], 3, "bowl"),
    "rice_pudding": (["rice", MILK, "mc:sugar", EGG], 2, "bowl"),
    "chocolate_pudding": (["mc:cocoa_beans", "mc:cocoa_beans", MILK, "mc:sugar"], 2, "bowl"),
    "hot_cocoa": (["mc:cocoa_beans", MILK, "mc:sugar"], 3, "glass_bottle"),
    "mulled_cider": (["mc:apple", "mc:apple", "mc:apple", "mc:sugar"], 3, "glass_bottle"),
    "dandelion_tea": (["mc:dandelion", "mc:dandelion", "mc:sugar"], 2, "glass_bottle"),
    "pickled_onions": (["@onion", "@onion", SALT], 2, "glass_bottle"),
    "sauerkraut": (["@cabbage", "@cabbage", "@cabbage", SALT], 3, "glass_bottle"),
    "berry_jam": ([BERRY, BERRY, BERRY, "mc:sugar"], 3, "glass_bottle"),
    "cranberry_sauce": (["@cranberry", "@cranberry", "@cranberry", "mc:honey_bottle"], 3, "bowl"),
    "cheese": ([MILK, MILK, SALT], 2, None),
    "golden_cheese": (["#vailor_harvest:golden_milk", "#vailor_harvest:golden_milk", SALT], 2, None),
    # Wild food: any meat, fish or egg will do, and the rest is vanilla.
    "drovers_stew": (["@meat", "@meat", "@meat", "#c:crops/potato", "#c:crops/carrot"], 3, "bowl"),
    "cocoa_braise": (["@meat", "@meat", "#c:crops/cocoa_bean", "#c:mushrooms"], 2, "bowl"),
    "river_stew": (["@fish", "@fish", "#c:crops/potato", "#c:crops/carrot", "#c:mushrooms"], 3, "bowl"),
    "sea_chowder": (["@fish", "@fish", "#c:crops/potato", "mc:dried_kelp", MILK], 3, "bowl"),
}
# product: ingredient
FRY = {"flatbread": DOUGH, "fried_egg": EGG, "fried_bacon": "raw_bacon", "hash_browns": "grated_potato",
       "pancakes": "batter", "omelette": "omelette_mix", "corn_fritters": "fritter_mix", "fish_cakes": "raw_fish_cakes",
       "popcorn": "corn_kernels", "fried_fish": "fish_fillet",
       "herders_scramble": "scramble_mix", "fish_skewers": "raw_fish_skewers", "kelp_crusted_fish": "raw_kelp_crusted_fish"}
# product: (ingredient, how many)
BAKE = {
    "mc:bread": (DOUGH, 1), "cornbread": ("corn_dough", 1), "onion_loaf": ("unbaked_onion_loaf", 1),
    "cheese_rolls": ("unbaked_cheese_rolls", 1), "seed_loaf": ("unbaked_seed_loaf", 1),
    "apple_pie": ("unbaked_apple_pie", 1), "berry_pie": ("unbaked_berry_pie", 1),
    "cranberry_pie": ("unbaked_cranberry_pie", 1), "meat_pie": ("unbaked_meat_pie", 1),
    "chicken_pie": ("unbaked_chicken_pie", 1), "cheese_and_onion_pie": ("unbaked_cheese_and_onion_pie", 1),
    "fishermans_pie": ("unbaked_fishermans_pie", 1), "honey_glazed_ham": ("raw_honey_ham", 1),
    "roast_mutton": ("raw_mutton_joint", 1), "mushroom_rabbit": ("raw_mushroom_rabbit", 1),
    "chilli_chicken": ("raw_chilli_chicken", 1), "stuffed_cabbage": ("raw_stuffed_cabbage", 1),
    "stuffed_potato": ("raw_stuffed_potato", 1), "roast_vegetables": ("raw_vegetable_tray", 1),
    "honey_biscuits": ("unbaked_honey_biscuits", 4), "carrot_cake": ("unbaked_carrot_cake", 2),
    "jerky": ("salted_meat", 1), "salt_fish": ("salted_fish", 1), "dried_tomatoes": ("tomato_slices", 1),
    "hardtack": ("unbaked_hardtack", 2),
    "savanna_skewers": ("raw_savanna_skewers", 1), "melon_glazed_roast": ("raw_melon_roast", 1),
    "cranberry_glazed_bird": ("raw_cranberry_glazed_bird", 1),
    "baked_eggs": ("unbaked_eggs", 1), "leaf_wrapped_fish": ("raw_leaf_wrapped_fish", 1),
}
# ingredient: (piece, how many)
CUT = {"#c:crops/tomato": ("tomato_slices", 2), "#c:crops/onion": ("chopped_onion", 2),
       "#c:crops/cabbage": ("cabbage_leaves", 3), "#c:crops/corn": ("corn_kernels", 3), "mc:potato": ("grated_potato", 1),
       "mc:porkchop": ("raw_bacon", 2), "@to_mince": ("minced_meat", 2), "@whole_fish": ("fish_fillet", 2),
       "mc:pumpkin": ("pumpkin_slice", 4), "mc:bread": ("bread_slice", 2), "mc:melon": ("mc:melon_slice", 9)}
# product: (ingredients, how many)
CRAFT = {
    "flour": (["mc:wheat"] * 2, 1), "cornmeal": (["corn_kernels"] * 2, 1), "dough": ([FLOUR, FLOUR, WATER], 2),
    "corn_dough": (["cornmeal", "cornmeal", EGG, MILK], 2), "pie_crust": ([FLOUR, FLOUR, BUTTER], 2),
    "batter": ([FLOUR, EGG, MILK], 2), "butter": ([MILK, SALT], 2), "cooking_oil": (["mc:sunflower", "mc:glass_bottle"], 1),
    "unbaked_onion_loaf": ([DOUGH, "@onion", BUTTER], 1), "unbaked_cheese_rolls": ([DOUGH, CHEESE], 1),
    "unbaked_seed_loaf": ([DOUGH, "mc:pumpkin_seeds", "mc:melon_seeds"], 1),
    "unbaked_apple_pie": (["pie_crust", "mc:apple", "mc:apple", "mc:sugar"], 1),
    "unbaked_berry_pie": (["pie_crust", BERRY, BERRY, BERRY, "mc:sugar"], 1),
    # An apple tells it from the berry pie, which takes cranberries like any other berry.
    # The cranberries come first because the first ingredient unlocks the recipe: without the mod that grows them, nothing does.
    "unbaked_cranberry_pie": (["@cranberry", "@cranberry", "pie_crust", "mc:apple", "mc:sugar"], 1),
    "unbaked_meat_pie": (["pie_crust", "@meat", "@onion"], 1),
    "unbaked_chicken_pie": (["pie_crust", "mc:chicken", "mc:carrot", BUTTER], 1),
    "unbaked_cheese_and_onion_pie": (["pie_crust", CHEESE, "@onion", EGG], 1),
    "unbaked_fishermans_pie": (["pie_crust", "@fish", "mc:potato"], 1),
    "raw_honey_ham": (["mc:porkchop", "mc:honey_bottle", SALT], 1),
    "raw_mutton_joint": (["mc:mutton", "@onion", "mc:beetroot"], 1),
    "raw_mushroom_rabbit": (["mc:rabbit", "#c:mushrooms", BUTTER], 1),
    "raw_chilli_chicken": (["mc:chicken", "chilli", OIL], 1),
    "raw_stuffed_cabbage": (["@cabbage", "rice", "@meat"], 1),
    "raw_stuffed_potato": (["mc:potato", CHEESE, BUTTER], 1),
    "raw_vegetable_tray": (["mc:carrot", "mc:potato", "@onion", OIL, "mc:bowl"], 1),
    "omelette_mix": ([EGG, EGG, CHEESE, "@onion"], 1), "fritter_mix": (["@corn", "@corn", EGG, FLOUR], 2),
    "raw_fish_cakes": (["@fish", "mc:potato", FLOUR], 2), "unbaked_honey_biscuits": ([FLOUR, BUTTER, "mc:honey_bottle"], 1),
    "unbaked_carrot_cake": ([FLOUR, "mc:carrot", "mc:carrot", "mc:sugar", EGG], 1),
    "salted_meat": (["#c:foods/raw_meat", SALT], 2), "salted_fish": (["@whole_fish", SALT], 2),
    "unbaked_hardtack": ([FLOUR, FLOUR, SALT], 1),
    "raw_savanna_skewers": (["@meat", "@meat", "#c:crops/carrot", "mc:stick"], 2),
    "scramble_mix": ([EGG, EGG, "#c:mushrooms", "#c:crops/potato"], 1),
    "unbaked_eggs": ([EGG, EGG, "#c:crops/beetroot", MILK, "mc:bowl"], 1),
    "raw_melon_roast": (["@meat", "mc:melon_slice", "mc:melon_slice", "mc:sugar"], 1),
    "raw_cranberry_glazed_bird": (["cranberry_sauce", "@bird", BUTTER], 1),
    "raw_leaf_wrapped_fish": (["@fish", "#minecraft:leaves", BERRY], 1),
    "raw_fish_skewers": (["@fish", "@fish", "#c:crops/beetroot", "mc:stick"], 2),
    "raw_kelp_crusted_fish": (["@fish", "mc:dried_kelp", "mc:dried_kelp", EGG], 1),
    "chilli_wrap": (["flatbread", "#c:foods/cooked_meat", "@tomato", "chilli"], 2),
    "egg_sandwich": (["bread_slice", "bread_slice", "fried_egg", "@tomato"], 1),
    "full_breakfast": (["fried_egg", "fried_bacon", "hash_browns", BREAD, "mc:bowl"], 1),
    "kelp_rolls": (["mc:dried_kelp", "mc:dried_kelp", "boiled_rice", "@fish"], 2),
    "fish_and_chips": (["fried_fish", "mc:baked_potato", SALT, "mc:bowl"], 1),
    # Boiled rice gives its bowl back, so this one still needs a bowl of its own.
    "salmon_and_rice": (["boiled_rice", "mc:cooked_salmon", BUTTER, "mc:bowl"], 1),
    "toffee_apple": (["mc:apple", "mc:sugar", "mc:sugar", "mc:stick"], 1),
    "melon_sorbet": (["mc:melon_slice", "mc:melon_slice", "mc:snowball", "mc:sugar", "mc:bowl"], 1),
    "berry_cordial": ([BERRY, BERRY, "mc:sugar", "mc:glass_bottle"], 1),
    "melon_juice": (["mc:melon_slice"] * 3 + ["mc:glass_bottle"], 1),
    "tomato_juice": (["@tomato", "@tomato", SALT, "mc:glass_bottle"], 1),
    "harvest_roast": (["honey_glazed_ham"] * 2 + ["roast_vegetables"] * 2 + ["stuffed_potato"] * 2 + [BREAD], 1),
    "stuffed_pumpkin": (["mc:pumpkin", "boiled_rice", "boiled_rice", "#c:foods/cooked_meat", "#c:foods/cooked_meat", "@onion",
                         CHEESE], 1),
    "fishers_platter": (["fried_fish"] * 3 + ["kelp_rolls"] * 2 + ["chilli", "mc:bowl"], 1),
    "honey_layer_cake": (["pancakes"] * 4 + ["mc:honey_bottle"] * 2 + [BUTTER], 1),
    "cookbook": (["mc:book", "mc:bowl"], 1),
}
SHAPED = {
    "flint_knife": (["F", "/"], {"F": "mc:flint", "/": "mc:stick"}),
    "iron_knife": (["I", "/"], {"I": "#c:ingots/iron", "/": "mc:stick"}),
    "cutting_board": (["SS"], {"S": "#minecraft:wooden_slabs"}),
    "skillet": (["II ", "II/"], {"I": "#c:ingots/iron", "/": "mc:stick"}),
    "hearthpot": (["B B", "B B", "BIB"], {"B": "mc:brick", "I": "#c:ingots/iron"}),
    "clay_oven": (["BBB", "B B", "TTT"], {"B": "mc:brick", "T": "#minecraft:terracotta"}),
}
FEASTS = ["harvest_roast", "stuffed_pumpkin", "fishers_platter", "honey_layer_cake"]

# crop: (planted item, produce, wild drops)
CROPS = {"onion": ("onion", "onion"), "cabbage": ("cabbage_seeds", "cabbage"), "tomato": ("tomato_seeds", "tomato"),
         "chilli": ("chilli_seeds", "chilli"), "corn": ("corn_kernels", "corn"), "rice": ("rice", "rice")}
TALL = {"corn": 2, "rice": 2}  # stands two blocks high from this stage on
BIOMES = {
    "wild_onion": ["plains", "sunflower_plains", "meadow", "forest", "birch_forest", "windswept_hills", "taiga"],
    "wild_cabbage": ["taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "meadow", "windswept_forest", "dappled_forest"],
    "wild_tomato": ["plains", "sunflower_plains", "forest", "flower_forest", "dappled_forest"],
    "wild_chilli": ["savanna", "savanna_plateau", "windswept_savanna", "jungle", "sparse_jungle", "bamboo_jungle"],
    "wild_corn": ["plains", "sunflower_plains", "savanna", "savanna_plateau", "sparse_jungle"],
    "wild_rice": ["swamp", "mangrove_swamp", "river", "jungle", "sparse_jungle"],
}

NAMES = {
    "chilli_stew": "Chilli Stew", "cheese_and_onion_pie": "Cheese and Onion Pie", "fishermans_pie": "Fisherman's Pie",
    "unbaked_fishermans_pie": "Unbaked Fisherman's Pie", "fishers_platter": "Fisher's Platter", "fish_and_chips": "Fish and Chips",
    "salmon_and_rice": "Salmon and Rice", "raw_honey_ham": "Raw Honey-Glazed Ham", "honey_glazed_ham": "Honey-Glazed Ham",
    "raw_stuffed_potato": "Raw Stuffed Potato", "raw_vegetable_tray": "Raw Vegetable Tray", "corn": "Corn on the Cob",
    "chilli": "Chilli Pepper", "chilli_seeds": "Chilli Seeds", "salt": "Salt", "batter": "Pancake Batter",
    "drovers_stew": "Drover's Stew", "herders_scramble": "Herder's Scramble", "leaf_wrapped_fish": "Leaf-Wrapped Fish",
    "raw_leaf_wrapped_fish": "Raw Leaf-Wrapped Fish", "kelp_crusted_fish": "Kelp-Crusted Fish",
    "raw_kelp_crusted_fish": "Raw Kelp-Crusted Fish", "melon_glazed_roast": "Melon-Glazed Roast", "raw_melon_roast": "Raw Melon-Glazed Roast",
    "cranberry_glazed_bird": "Cranberry-Glazed Bird", "raw_cranberry_glazed_bird": "Raw Cranberry-Glazed Bird",
    "raw_mutton_joint": "Raw Mutton Joint", "harvest_roast": "Harvest Roast Feast", "stuffed_pumpkin": "Stuffed Pumpkin Feast",
}
BLOCK_NAMES = ["cutting_board", "skillet", "hearthpot", "clay_oven", "rock_salt"] + FEASTS


def title(name):
    return NAMES.get(name, name.replace("_", " ").title())


# --- recipes ---------------------------------------------------------------------------------------
def recipes():
    folder = DATA / "recipe"
    for name, (ingredients, portions, serving) in POT.items():
        assert portions <= len(ingredients), name
        # Golden milk comes from the moobloom of another mod.
        needs = {"fabric:load_conditions": [{"condition": "fabric:tags_populated", "registry": "minecraft:item", "values": [V + "golden_milk"]}]}
        write(folder / "hearthpot" / f"{name}.json", {
            **(needs if name == "golden_cheese" else {}), "type": V + "hearthpot", "ingredients": [ingredient(i) for i in ingredients], "result": {"id": full(name)},
            "portions": portions, **({"serving": {"id": M + serving}} if serving else {}), "cooking_time": 400})
    for name, raw in FRY.items():
        write(folder / "frying" / f"{name}.json", {"type": V + "frying", "ingredient": ingredient(raw),
                                                    "result": {"id": full(name)}, "cooking_time": 100})
    for name, (raw, count) in BAKE.items():
        write(folder / "baking" / f"{name.split(':')[-1]}.json", {
            "type": V + "baking", "ingredient": ingredient(raw),
            "result": {"id": full(name), **({"count": count} if count > 1 else {})}, "cooking_time": 200})
    for whole, (piece, count) in CUT.items():
        write(folder / "cutting" / f"{piece.split(':')[-1]}.json", {
            "type": V + "cutting", "ingredient": ingredient(whole), "results": [{"id": full(piece), "count": count}]})
    for name, (ingredients, count) in CRAFT.items():
        crafting(name, name, ingredients, {"type": M + "crafting_shapeless", "category": "misc",
                                           "ingredients": [ingredient(i) for i in ingredients],
                                           "result": {"id": full(name), **({"count": count} if count > 1 else {})}})
    crafting("cooking_oil_from_seeds", "cooking_oil", ["mc:pumpkin_seeds"], {
        "type": M + "crafting_shapeless", "category": "misc", "ingredients": [M + "pumpkin_seeds"] * 4 + [M + "glass_bottle"],
        "result": {"id": V + "cooking_oil"}})
    # Half a fish keeps as half as much.
    crafting("salted_fish_from_fillet", "salted_fish", ["fish_fillet"], {
        "type": M + "crafting_shapeless", "category": "misc", "ingredients": [V + "fish_fillet", ingredient(SALT)],
        "result": {"id": V + "salted_fish"}})
    for name, (pattern, key) in SHAPED.items():
        crafting(name, name, list(key.values()), {"type": M + "crafting_shaped", "category": "misc",
                                                  "key": {k: full(v) for k, v in key.items()}, "pattern": pattern,
                                                  "result": {"id": full(name)}})


def crafting(file, name, ingredients, recipe):
    write(DATA / "recipe" / f"{file}.json", recipe)
    write(DATA / "advancement/recipes/food" / f"{file}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": full(ingredients[0])}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": V + file}}},
        "requirements": [["has_the_recipe", "has_ingredient"]], "rewards": {"recipes": [V + file]}})


# --- the cookbook's words --------------------------------------------------------------------------
def counted(ingredients):
    lines = []
    for i in dict.fromkeys(ingredients):
        n = ingredients.count(i)
        lines.append(f"- {word(i)}" + (f" x{n}" if n > 1 else ""))
    return "\n".join(lines)


def instructions():
    how, hint = {}, {}
    servings = {"bowl": "Serve in bowls", "glass_bottle": "Serve in bottles"}
    for name, (ingredients, portions, serving) in POT.items():
        how[name] = f"Hearthpot, for {portions}:\n{counted(ingredients)}\n{servings.get(serving, '')}".rstrip()
        hint[name] = f"Something for the hearthpot, with {word(ingredients[0])}."
    for table, place, verb in (({k: (v, 1) for k, v in FRY.items()}, "Skillet", "fried"), (BAKE, "Clay oven", "baked")):
        for name, (raw, each) in table.items():
            made = CRAFT.get(raw)
            total = each * (made[1] if made else 1)
            batch = f", makes {total}" if total > 1 else ""
            if made and raw not in ("dough",):
                how[name] = f"Mix{batch}:\n{counted(made[0])}\nThen the {place.lower()}."
                hint[name] = f"Something {verb}, with {word(made[0][1] if made[0][0] in (FLOUR, DOUGH, 'pie_crust') else made[0][0])}."
            else:
                how[name] = f"{place}:\n{counted([raw])}"
                hint[name] = f"Something {verb}, from {word(raw)}."
    for name, (ingredients, count) in CRAFT.items():
        how[name] = f"Crafted{f', makes {count}' if count > 1 else ''}:\n{counted(ingredients)}"
        hint[name] = f"Put together by hand, with {word(ingredients[0])}."
    for name in FEASTS:
        hint[name] = f"A feast for six, built around {word(CRAFT[name][0][0])}."
    # Bees and mooblooms are another mod's, and so is this page: without golden milk the book leaves it out.
    how["golden_cheese"] += "\n\nA moobloom gives golden milk after a bee has been at its flowers."
    hint["golden_cheese"] = "Something for the hearthpot, from a moobloom the bees have visited."
    how["plain_stew"] = "Hearthpot:\nany two or more foods that make nothing else.\nServe in bowls"
    hint["plain_stew"] = "What the hearthpot makes of a guess."
    return how, hint


# --- names -----------------------------------------------------------------------------------------
def language(items, dishes):
    path = ASSETS / "lang/en_us.json"
    lang = {k: v for k, v in json.loads(path.read_text(encoding="utf-8")).items() if "wickroot" in k or k in KEPT}
    for name in items:
        lang[f"item.vailor_harvest.{name}"] = title(name)
    for name in BLOCK_NAMES:
        lang[f"block.vailor_harvest.{name}"] = title(name)
    for crop in CROPS:
        lang[f"block.vailor_harvest.{crop}_crop"] = {"corn": "Corn", "chilli": "Chilli"}.get(crop, title(crop)) + " Plant"
        lang[f"block.vailor_harvest.wild_{crop}"] = "Wild " + {"corn": "Corn", "chilli": "Chilli"}.get(crop, title(crop))
    how, hint = instructions()
    for name in dishes:
        lang[f"dish.vailor_harvest.{name}.how"] = how[name]
        lang[f"dish.vailor_harvest.{name}.hint"] = hint[name]
    for name in ("onion", "tomato", "cabbage", "corn", "meat", "to_mince", "whole_fish", "fish", "salt", "cheese", "butter", "dough", "oil", "cranberry", "bird"):
        lang[f"tag.item.vailor_harvest.ingredients.{name}"] = f"Any {title(name)}"
    for name in (*(f"crops/{crop}" for crop in CROPS), "flours", "flours/wheat", "flours/corn", "dusts/salt", "foods/cheese",
                 "foods/butter", "foods/dough/wheat", "cooking_oils", "tools/knife"):
        lang[f"tag.item.c.{name.replace('/', '.')}"] = " ".join(reversed(name.split("/"))).replace("_", " ").title()
    lang.update(TEXT)
    write(path, lang)


KEPT = {"itemGroup.vailor_harvest", "item.vailor_harvest.compost", "tag.item.vailor_harvest.grows_dull",
        "tooltip.vailor_harvest.compost", "soil.vailor_harvest.barren", "soil.vailor_harvest.poor", "soil.vailor_harvest.fair",
        "soil.vailor_harvest.rich", "message.vailor_harvest.soil", "message.vailor_harvest.dull_meal"}
TEXT = {
    "tooltip.vailor_harvest.cutting_board": "Lay food down, then use a knife or axe on it",
    "tooltip.vailor_harvest.skillet": "Fries one thing over a fire. Take it before it burns",
    "tooltip.vailor_harvest.hearthpot": "Cooks up to six ingredients over a fire",
    "tooltip.vailor_harvest.clay_oven": "Bakes six things at once over a fire",
    "tooltip.vailor_harvest.knife": "Use on food lying on a cutting board",
    "tooltip.vailor_harvest.cookbook": "Fills in as you cook",
    "tooltip.vailor_harvest.burnt_food": "Left in the skillet too long",
    "tooltip.vailor_harvest.feast": "Set it down. Serves six",
    "tooltip.vailor_harvest.never_dull": "Never grows dull",
    "tooltip.vailor_harvest.growing_onion": "Grows anywhere. Gentle on the soil",
    "tooltip.vailor_harvest.growing_cabbage": "Slow. Prefers cool country",
    "tooltip.vailor_harvest.growing_tomato": "Pick it again and again. Prefers mild country",
    "tooltip.vailor_harvest.growing_chilli": "Pick it again and again. Prefers hot country",
    "tooltip.vailor_harvest.growing_corn": "Plant it in a block. Hard on the soil",
    "tooltip.vailor_harvest.growing_rice": "Plant in water one block deep",
    "purpose.vailor_harvest.travel": "For the road: quicker feet",
    "purpose.vailor_harvest.work": "For work: quicker hands",
    "purpose.vailor_harvest.warmth": "Warming: heals a little",
    "purpose.vailor_harvest.comfort": "Comforting: steadies you",
    "family.vailor_harvest.breads": "Breads and Grains", "family.vailor_harvest.soups": "Soups and Stews",
    "family.vailor_harvest.pies": "Pies", "family.vailor_harvest.roasts": "Roasts",
    "family.vailor_harvest.breakfasts": "Breakfasts", "family.vailor_harvest.fish": "Fish",
    "family.vailor_harvest.sweets": "Sweets", "family.vailor_harvest.drinks": "Drinks",
    "family.vailor_harvest.preserves": "Preserves", "family.vailor_harvest.feasts": "Feasts",
    "vailor_harvest.book.title": "Cookbook", "vailor_harvest.book.unknown": "Not yet known", "vailor_harvest.book.back": "< Back",
    "vailor_harvest.book.more": "More >",
    "message.vailor_harvest.learned": "New in your cookbook: %s",
    "message.vailor_harvest.board_empty": "The board is empty",
    "message.vailor_harvest.cannot_cut": "This cannot be cut up",
    "message.vailor_harvest.not_for_pot": "%s does not belong in a stew",
    "message.vailor_harvest.pot_empty": "The pot is empty",
    "message.vailor_harvest.pot_needs_more": "%s of %s ingredients. This needs more food to cook",
    "message.vailor_harvest.pot_too_good": "%s of %s ingredients. Too good for a plain stew: add what is missing",
    "message.vailor_harvest.pot_cold": "%s of %s ingredients. Needs a fire below",
    "message.vailor_harvest.pot_cooking": "%s of %s ingredients. Cooking: %s%%",
    "message.vailor_harvest.pot_ready": "%s is ready: %s left. Serve with: %s",
    "message.vailor_harvest.cannot_fry": "%s cannot be fried",
    "message.vailor_harvest.skillet_empty": "The skillet is empty",
    "message.vailor_harvest.oven_empty": "The oven is empty",
    "message.vailor_harvest.oven_baking": "Still baking",
    "message.vailor_harvest.oven_cold": "Needs a fire below",
    "tag.item.vailor_harvest.comforting": "Comforting Foods",
    "tag.item.vailor_harvest.cutting_tools": "Cutting Tools",
    "tag.item.vailor_harvest.cookable": "Foods for the Pot",
    "tag.item.vailor_harvest.seasonings": "Seasonings",
    "tag.item.vailor_harvest.safe_once_cooked": "Foods Safe Once Cooked",
    "tag.item.vailor_harvest.golden_milk": "Golden Milk",
    "tag.item.vailor_harvest.only_for_recipes": "Never in Plain Stew",
    "tag.item.vailor_harvest.never_in_pot": "Never in the Pot",
}


# --- tags ------------------------------------------------------------------------------------------
def tag(namespace, kind, name, values):
    write(RES / "data" / namespace / "tags" / kind / f"{name}.json", {"values": [
        v if isinstance(v, dict) else full(v) for v in values]})


def optional(name):
    return {"id": name, "required": False}


def tags(menu):
    def item(name, values):
        tag("vailor_harvest", "item", name, values)

    def common(name, values):
        tag("c", "item", name, values)

    for crop, (_, produce) in CROPS.items():
        common(f"crops/{crop}", [produce])
    common("crops", [f"#c:crops/{crop}" for crop in CROPS])
    seeds = ["cabbage_seeds", "tomato_seeds", "chilli_seeds", "corn_kernels"]
    common("seeds", seeds)
    common("flours/wheat", ["flour"])
    common("flours/corn", ["cornmeal"])
    common("flours", ["#c:flours/wheat", "#c:flours/corn"])
    common("dusts/salt", ["salt"])
    common("dusts", ["#c:dusts/salt"])
    common("foods/cheese", ["cheese", "golden_cheese"])
    common("foods/butter", ["butter"])
    common("foods/dough", ["dough", "corn_dough"])
    common("foods/dough/wheat", ["dough"])
    common("foods/vegetable", ["tomato", "onion", "cabbage", "corn", "chilli"])
    common("foods/bread", ["flatbread", "cornbread", "onion_loaf", "seed_loaf"])
    common("foods/soup", [d for d, (family, _) in menu.items() if family == "SOUPS"])
    common("foods/pie", [d for d, (family, _) in menu.items() if family == "PIES"] + ["fishermans_pie"])
    common("foods/cooked_fish", ["fried_fish"])
    common("foods/edible_when_placed", FEASTS)
    common("foods", ["#c:foods/cheese", "#c:foods/butter", "#c:foods/bread", "#c:foods/pie", "#c:foods/soup"])
    common("drinks/juice", ["melon_juice", "tomato_juice"])
    common("drink_containing/bottle", [d for d, (family, _) in menu.items() if family == "DRINKS"])
    common("cooking_oils", ["cooking_oil"])
    common("tools/knife", ["flint_knife", "iron_knife"])
    common("tools", ["#c:tools/knife"])

    # What recipes ask for: whole or cut, ours or another mod's.
    for crop, cut in (("onion", "chopped_onion"), ("tomato", "tomato_slices"), ("cabbage", "cabbage_leaves"), ("corn", "corn_kernels")):
        item(f"ingredients/{crop}", [f"#c:crops/{crop}", cut])
    item("ingredients/meat", ["#c:foods/raw_meat", "minced_meat"])
    item("ingredients/to_mince", ["#c:foods/raw_meat"])
    item("ingredients/whole_fish", ["#c:foods/raw_fish"])
    item("ingredients/fish", ["#vailor_harvest:ingredients/whole_fish", "fish_fillet"])
    item("ingredients/salt", ["#c:dusts/salt"])
    item("ingredients/cheese", ["#c:foods/cheese"])
    item("ingredients/butter", ["#c:foods/butter"])
    item("ingredients/dough", ["#c:foods/dough/wheat"])
    item("ingredients/oil", ["#c:cooking_oils"])

    # Another mod grows the berries, and other birds can join the chicken.
    item("ingredients/cranberry", [optional("vailor_wilds:cranberries")])
    item("ingredients/bird", ["mc:chicken"])

    item("cutting_tools", ["#c:tools/knife", "#minecraft:axes"])
    item("seasonings", ["@salt", "@butter", "mc:sugar", MILK, "mc:honey_bottle", "mc:cocoa_beans", "mc:dandelion"])
    item("cookable", ["rice", "corn_kernels", EGG, "#c:mushrooms"])
    # Another mod fills this. It is no ordinary milk, so only its own recipe may use it up.
    item("golden_milk", [optional("vailor_encore:golden_milk_bucket")])
    item("only_for_recipes", ["#vailor_harvest:golden_milk"])
    item("safe_once_cooked", ["#c:foods/raw_meat"])
    item("never_in_pot", ["#c:foods/golden", "mc:poisonous_potato", "mc:pufferfish", "mc:spider_eye", "mc:rotten_flesh",
                          "mc:suspicious_stew", "mc:chorus_fruit", "burnt_food"])
    item("comforting", ["wickroot_pottage"] + [d for d, (_, purpose) in menu.items() if purpose == "COMFORT"])
    item("grows_dull", ["wickroot_pottage"] + [d for d, (family, _) in menu.items() if family != "PRESERVES"])

    field = [f"{crop}_crop" for crop in CROPS]
    tag("minecraft", "block", "crops", ["wickroot_crop"] + field)
    tag("minecraft", "block", "maintains_farmland", ["wickroot_crop"] + [c for c in field if c != "rice_crop"])
    # Without this, water flows around a plant instead of breaking it.
    tag("minecraft", "block", "washed_away_by_fluids", ["wickroot_crop"] + [c for c in field if c != "rice_crop"]
        + [p for p in BIOMES if p != "wild_rice"])
    tag("minecraft", "item", "chicken_food", seeds + ["rice", "wickroot_seeds"])
    tag("minecraft", "block", "mineable/pickaxe", ["rock_salt", "skillet", "hearthpot", "clay_oven"])
    tag("minecraft", "block", "mineable/axe", ["cutting_board"])
    tag("vailor_harvest", "block", "supports_rice", ["#minecraft:dirt", "#minecraft:mud", "mc:farmland", "mc:grass_block", "mc:clay"])
    tag("vailor_harvest", "block", "heat_sources", ["#minecraft:campfires", "#minecraft:fire", "mc:magma_block", "mc:lava",
                                                    "mc:lava_cauldron", "mc:furnace", "mc:smoker", "mc:blast_furnace"])
    tag("vailor_harvest", "block", "conducts_heat", ["mc:hopper", "mc:iron_bars"])
    for plant, biomes in BIOMES.items():
        tag("vailor_harvest", "worldgen/biome", f"has_{plant}", ["mc:" + b for b in biomes])
    tag("vailor_harvest", "worldgen/biome", "has_rock_salt", ["#minecraft:is_overworld"])


# --- loot ------------------------------------------------------------------------------------------
def loot():
    def table(name, pools):
        write(DATA / "loot_table/blocks" / f"{name}.json", {"type": M + "block", "pools": pools,
                                                             "random_sequence": f"{V}blocks/{name}"})

    def pool(item, modifier=None, condition=None, on_pool=None):
        return {**({"condition": on_pool} if on_pool else {}), "rolls": 1, "entries": [{
            "type": M + "item", "name": V + item, **({"condition": condition} if condition else {}),
            **({"modifier": modifier} if modifier else {})}]}

    def amount(low, high):
        return {"type": M + "set_count", "count": {"type": M + "uniform", "min": low, "max": high}}

    decay, survives = {"type": M + "explosion_decay"}, {"type": M + "survives_explosion"}
    for crop, (seed, produce) in CROPS.items():
        ripe = {"type": M + "match_block", "blocks": f"{V}{crop}_crop", "state": {"age": "3"}}

        def count(part):
            return {"type": V + "soil_yield", "part": part, "crop": crop}
        table(f"{crop}_crop", [pool(produce, [count("produce"), decay], on_pool=ripe),
                               pool(seed, [{**count("seeds"), "condition": ripe}, decay])])
        table(f"wild_{crop}", [pool(produce, [amount(1, 2), decay])]
              + ([pool(seed, [amount(1, 2), decay])] if seed != produce else []))
    for name in ("cutting_board", "skillet", "hearthpot", "clay_oven"):
        table(name, [pool(name, on_pool=survives)])
    for name in FEASTS:
        table(name, [pool(name, condition={"type": M + "match_block", "blocks": V + name, "state": {"taken": "0"}}, on_pool=survives)])
    table("rock_salt", [{"rolls": 1, "entries": [{"type": M + "alternatives", "children": [
        {"type": M + "item", "condition": M + "tool/can_silk_touch", "name": V + "rock_salt"},
        {"type": M + "item", "name": V + "salt", "modifier": [
            amount(2, 4), {"type": M + "apply_bonus", "enchantment": M + "fortune", "formula": M + "ore_drops"}, decay]}]}]}])


# --- world ----------------------------------------------------------------------------------------
def world():
    def spread(xz, y):
        def axis(n):
            return {"type": M + "trapezoid", "max": n, "min": -n, "plateau": 0}
        return {"type": M + "offset", "x": axis(xz), "y": axis(y), "z": axis(xz)}

    for plant in BIOMES:
        write(DATA / "worldgen/feature" / f"{plant}.json", {"type": M + "simple_block", "to_place": {"id": V + plant}})
        survives = {"type": M + "would_survive", "state": V + plant}
        if plant == "wild_rice":
            where = [{"type": M + "matching_blocks", "blocks": M + "water"}, survives]
            placement = [{"type": M + "rarity_filter", "chance": 3}, {"type": M + "in_square"}, {"type": M + "count", "count": 48},
                         spread(6, 0), {"type": M + "heightmap", "heightmap": "OCEAN_FLOOR"}]
        else:
            where = [{"type": M + "matching_block_tag", "tag": M + "air"}, survives]
            placement = [{"type": M + "rarity_filter", "chance": 40}, {"type": M + "in_square"},
                         {"type": M + "heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": M + "biome"},
                         {"type": M + "count", "count": 32}, spread(4, 2)]
        placement.append({"type": M + "block_predicate_filter", "predicate": {"type": M + "all_of", "predicates": where}})
        if plant == "wild_rice":
            placement.append({"type": M + "biome"})
        write(DATA / "worldgen/placed_feature" / f"{plant}.json", {"feature": V + plant, "placement": placement})
    write(DATA / "worldgen/feature/rock_salt.json", {
        "type": M + "ore", "discard_chance_on_air_exposure": 0.0, "size": 24, "targets": [{
            "state": V + "rock_salt", "target": {"predicate_type": M + "tag_match", "tag": M + "base_stone_overworld"}}]})
    write(DATA / "worldgen/placed_feature/rock_salt.json", {"feature": V + "rock_salt", "placement": [
        {"type": M + "count", "count": 3}, {"type": M + "in_square"},
        {"type": M + "height_range", "height": {"type": M + "uniform", "min_inclusive": {"absolute": 20}, "max_inclusive": {"absolute": 110}}},
        {"type": M + "biome"}]})


# --- models ----------------------------------------------------------------------------------------
def models(items):
    def model(kind, name, content):
        write(ASSETS / "models" / kind / f"{name}.json", content)

    def item(name, parent):
        write(ASSETS / "items" / f"{name}.json", {"model": {"type": M + "model", "model": V + parent}})

    def state(name, content):
        write(ASSETS / "blockstates" / f"{name}.json", content)

    def tex(name):
        return V + "block/" + name

    def box(low, high, faces, **extra):
        return {"from": low, "to": high, **extra, "faces": faces}

    def same(texture, sides="north south east west up down", **extra):
        return {side: {"texture": texture, **extra} for side in sides.split()}

    for name in items:
        model("item", name, {"parent": "minecraft:item/handheld" if name.endswith("_knife") else "minecraft:item/generated",
                             "textures": {"layer0": V + "item/" + name}})
        item(name, "item/" + name)

    def tall(name):
        """A cross of leaves two blocks high. The upper half is a second picture."""
        def cross(low, high, texture):
            planes = []
            for angle_faces, start, end in (("north south", [0.8, low, 8], [15.2, high, 8]), ("east west", [8, low, 0.8], [8, high, 15.2])):
                planes.append(box(start, end, same(texture, angle_faces, uv=[0, 0, 16, 16]), shade_direction_override="up",
                                  rotation={"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}))
            return planes
        return {"parent": "minecraft:block/block", "ambientocclusion": False,
                "textures": {"lower": tex(name + "_lower"), "upper": tex(name + "_upper"), "particle": tex(name + "_lower")},
                "elements": cross(0, 16, "#lower") + cross(16, 32, "#upper")}

    for crop in CROPS:
        for age in range(4):
            name = f"{crop}_stage{age}"
            if age >= TALL.get(crop, 9):
                model("block", name, tall(name))
            else:
                bushy = crop in ("tomato", "chilli", "corn", "rice")
                model("block", name, {"parent": "minecraft:block/cross", "textures": {"cross": tex(name)}} if bushy
                      else {"parent": "minecraft:block/crop", "textures": {"crop": tex(name)}})
        state(f"{crop}_crop", {"variants": {f"age={age}": {"model": tex(f"{crop}_stage{age}")} for age in range(4)}})
        wild = f"wild_{crop}"
        tall_wild = crop == "rice"
        model("block", wild, tall(wild) if tall_wild else {"parent": "minecraft:block/cross", "textures": {"cross": tex(wild)}})
        state(wild, {"variants": {"": {"model": tex(wild)}}})
        model("item", wild, {"parent": "minecraft:item/generated", "textures": {"layer0": tex(wild + ("_upper" if tall_wild else ""))}})
        item(wild, "item/" + wild)

    turns = {"north": 0, "east": 90, "south": 180, "west": 270}

    def facing(name, model_of):
        def variant(direction, extra, target):
            return {"model": tex(target), **({"y": turns[direction]} if turns[direction] else {})}
        state(name, {"variants": {f"{extra}facing={d}": variant(d, extra, target) for d in turns for extra, target in model_of}})
        item(name, "block/" + model_of[0][1])

    def on_stand(name, model_of):
        """As facing(), with iron legs under it where there is an open fire below."""
        facing(name, model_of)
        parts = [{"when": {"facing": d, **dict(p.split("=") for p in extra.split(",") if p)},
                  "apply": {"model": tex(target), **({"y": turns[d]} if turns[d] else {})}} for d in turns for extra, target in model_of]
        state(name, {"multipart": parts + [{"when": {"stand": "true"}, "apply": {"model": "vailor_core:block/fire_stand"}}]})

    model("block", "cutting_board", {"parent": "minecraft:block/block", "textures": {
        "top": tex("cutting_board_top"), "side": tex("cutting_board_side"), "particle": tex("cutting_board_top")}, "elements": [
        box([1, 0, 3], [15, 2, 13], {**same("#top", "up down"), **same("#side", "north south east west", uv=[0, 0, 14, 2])})]})
    facing("cutting_board", [("", "cutting_board")])

    iron = "#iron"
    model("block", "skillet", {"parent": "minecraft:block/block", "textures": {
        "iron": tex("skillet_iron"), "inside": tex("skillet_inside"), "handle": tex("skillet_handle"), "particle": tex("skillet_iron")},
        "elements": [
        box([2, 0, 2], [14, 1, 14], {**same("#inside", "up"), **same(iron, "north south east west down")}),
        box([2, 1, 2], [14, 3, 3], same(iron)), box([2, 1, 13], [14, 3, 14], same(iron)),
        box([2, 1, 3], [3, 3, 13], same(iron)), box([13, 1, 3], [14, 3, 13], same(iron)),
        box([7, 2, -4], [9, 3, 2], {**same("#handle", "up down", uv=[7, 5, 9, 11]), **same("#handle", "east west", uv=[5, 7, 11, 8]),
                                       **same("#handle", "north south", uv=[7, 5, 9, 6])})]})
    on_stand("skillet", [("", "skillet")])

    def pot(fill):
        parts = [box([3, 0, 3], [13, 1, 13], same("#side"))]
        for low, high in (([2, 1, 2], [14, 10, 3]), ([2, 1, 13], [14, 10, 14]), ([2, 1, 3], [3, 10, 13]), ([13, 1, 3], [14, 10, 13])):
            parts.append(box(low, high, {**same("#side", "north south east west"), **same("#rim", "up down")}))
        parts += [box([0, 7, 6], [2, 9, 10], same("#rim")), box([14, 7, 6], [16, 9, 10], same("#rim"))]
        if fill:
            parts.append(box([3, 1, 3], [13, 8, 13], same("#fill", "up")))
        return {"parent": "minecraft:block/block", "textures": {
            "side": tex("hearthpot_side"), "rim": tex("hearthpot_rim"), "particle": tex("hearthpot_side"),
            **({"fill": tex(fill)} if fill else {})}, "elements": parts}

    model("block", "hearthpot", pot(None))
    model("block", "hearthpot_raw", pot("hearthpot_raw"))
    model("block", "hearthpot_cooked", pot("hearthpot_cooked"))
    on_stand("hearthpot", [("contents=empty,", "hearthpot"), ("contents=raw,", "hearthpot_raw"), ("contents=cooked,", "hearthpot_cooked")])

    def oven(front):
        brick, dark = "#side", "#inside"
        return {"parent": "minecraft:block/block", "textures": {
            "side": tex("clay_oven_side"), "top": tex("clay_oven_top"), "front": tex(front), "inside": tex(front + "_inside"),
            "particle": tex("clay_oven_side")}, "elements": [
            box([0, 0, 0], [16, 3, 16], {**same(brick, "east west south"), **same("#front", "north"), "up": {"texture": dark}, "down": {"texture": "#top"}}),
            box([0, 11, 0], [16, 16, 16], {**same(brick, "east west south"), **same("#front", "north"), "up": {"texture": "#top"}, "down": {"texture": dark}}),
            box([0, 3, 0], [2, 11, 16], {"west": {"texture": brick}, "south": {"texture": brick}, "north": {"texture": "#front"}, "east": {"texture": dark}}),
            box([14, 3, 0], [16, 11, 16], {"east": {"texture": brick}, "south": {"texture": brick}, "north": {"texture": "#front"}, "west": {"texture": dark}}),
            box([2, 3, 14], [14, 11, 16], {"south": {"texture": brick}, "north": {"texture": dark}})]}

    model("block", "clay_oven", oven("clay_oven_front"))
    lit = oven("clay_oven_front_lit")
    lit["textures"].update(glow=tex("clay_oven_glow"), embers=tex("clay_oven_embers"), flame=tex("clay_oven_flame"))
    # Just inside each wall, so the fire shows at full brightness whatever the light outside.
    for low, high, side, picture in (
            ([2, 3, 0], [14, 3.05, 14], "up", "#embers"), ([2, 3, 13.95], [14, 11, 14], "north", "#glow"),
            ([2, 3, 0], [2.05, 11, 14], "east", "#glow"), ([13.95, 3, 0], [14, 11, 14], "west", "#glow")):
        lit["elements"].append(box(low, high, {side: {"texture": picture}}, light_emission=15))
    for z in (11, 13):
        lit["elements"].append(box([2, 3, z], [14, 11, z], same("#flame", "north south", uv=[0, 0, 16, 16] if z == 11 else [16, 0, 0, 16]),
                                   light_emission=15, shade_direction_override="up"))
    model("block", "clay_oven_lit", lit)
    on_stand("clay_oven", [("lit=false,", "clay_oven"), ("lit=true,", "clay_oven_lit")])

    model("block", "rock_salt", {"parent": "minecraft:block/cube_all", "textures": {"all": tex("rock_salt")}})
    state("rock_salt", {"variants": {"": {"model": tex("rock_salt")}}})
    item("rock_salt", "block/rock_salt")

    # A feast is a platter and six helpings. The picture on top runs across all of them.
    heights = {"harvest_roast": [6, 5, 6, 5, 6, 5], "stuffed_pumpkin": [8] * 6, "fishers_platter": [3, 4, 3, 4, 3, 4], "honey_layer_cake": [8] * 6}
    platter = [box([1, 0, 1], [15, 1, 15], same("#platter"))]
    model("block", "feast_platter", {"parent": "minecraft:block/block", "textures": {
        "platter": tex("feast_platter"), "particle": tex("feast_platter")}, "elements": platter})
    for feast in FEASTS:
        helpings = []
        for i, height in enumerate(heights[feast]):
            x, z = 2 + 4 * (i % 3), 2 + 6 * (i // 3)
            helpings.append(box([x, 1, z], [x + 4, height, z + 6], {**same("#side", "north south east west"), **same("#top", "up")}))
            model("block", f"{feast}_{i}", {"parent": "minecraft:block/block", "textures": {
                "side": tex(feast + "_side"), "top": tex(feast + "_top"), "particle": tex(feast + "_top")}, "elements": [helpings[-1]]})
        state(feast, {"multipart": [{"apply": {"model": tex("feast_platter")}}] + [
            {"apply": {"model": tex(f"{feast}_{i}")}, **({"when": {"taken": "|".join(map(str, range(i + 1)))}})} for i in range(6)]})
        model("block", feast, {"parent": "minecraft:block/block", "textures": {
            "platter": tex("feast_platter"), "side": tex(feast + "_side"), "top": tex(feast + "_top"), "particle": tex(feast + "_top")},
            "elements": platter + helpings})
        item(feast, "block/" + feast)


def read_menu():
    """Dish: (family, purpose), from the Java menu, so tags never disagree with it."""
    import re
    java = (RES.parent / "java/com/vailor/harvest/domain/cooking/Menu.java").read_text(encoding="utf-8")
    java = java.replace("Dish(PLAIN_STEW", 'Dish("plain_stew"')
    return {name: (family, purpose) for name, family, purpose in
            re.findall(r'new Dish\("(\w+)", (\w+), \d+, [\d.]+F, (\w+), \w+\)', java)}


def item_names(menu):
    """Every flat item, which is everything but blocks and wild plants."""
    made = set(CRAFT) | set(FRY) | {n for n in BAKE if ":" not in n} | set(POT) | {p for p, _ in CUT.values() if ":" not in p}
    crops = {i for pair in CROPS.values() for i in pair}
    everything = made | crops | set(menu) | {"salt", "flint_knife", "iron_knife", "burnt_food"}
    return sorted(everything - set(FEASTS))


if __name__ == "__main__":
    MENU = read_menu()
    assert len(MENU) >= 40, len(MENU)
    ITEMS = item_names(MENU)
    recipes()
    tags(MENU)
    loot()
    world()
    models(ITEMS)
    language(ITEMS, MENU)
    print(len(ITEMS), "items,", len(MENU), "dishes")

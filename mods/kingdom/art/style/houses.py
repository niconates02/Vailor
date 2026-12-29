"""The eight houses. Each wall is drawn as text, from the top down: # post, = beam, d daub, / \\ X | braces, s stone, g window, D and L door."""
from builder import House


def home(t):
    """A jettied house of two floors, its gable to the square. A hearth in the side wall, four beds upstairs."""
    h = House(t, 610, 610, 7, "north")
    h.key = dict(timber="oak", daub="daub", log="oak_log", stone="cobblestone", door="oak_door")
    h.box(0, -1, 1, 6, -1, 7, "oak_planks")
    h.wall("front", 1, 0, 2, ["#/d=d\\#", "#gdDdg#", "#ssLss#"])
    h.wall("back", 7, 0, 2, ["#/d|d\\#", "#dg|gd#", "#ss|ss#".replace("|", "s")])
    for u in (0, 6):
        h.wall("left" if u == 0 else "right", u, 1, 2, ["#\\/#\\/#", "#dg#gd#", "#ss#ss#"])
    h.box(1, 3, 1, 5, 3, 6, "spruce_planks")
    h.ring(0, 1, 6, 7, 3)
    # The joists carry the upper floor out over the door.
    h.wall("front", 0, 0, 3, ["o=o=o=o"])
    h.box(1, 3, 1, 5, 3, 1, "spruce_planks")
    h.wall("front", 0, 0, 6, ["#\\g|g/#", "#dg|gd#", "#X/|\\X#"])
    h.wall("back", 7, 0, 6, ["#/ddd\\#", "#dg|gd#", "#\\d|d/#"])
    for u in (0, 6):
        h.wall("left" if u == 0 else "right", u, 0, 6, ["#/\\#d/\\#", "#dd#gdd#", "#\\/#d\\/#"])
    h.ring(0, 0, 6, 7, 7)
    top = h.roof("v", 0, 6, 0, 7, 8, "dark_shingles", trim="spruce")
    h.gable("v", 0, 0, 6, 8, ["/d|d\\", "/g\\", "|"])
    h.gable("v", 7, 0, 6, 8, ["/d|d\\", "/|\\", "|"])
    for u in (0, 2, 4, 6):
        h.put(u, 2, 0, "oak_bracket[facing=@front]")
    h.window("front", 1, 1, 1, "spruce")
    h.window("front", 5, 1, 1, "spruce")
    for u, box in ((2, "poppies"), (4, "daisies")):
        h.window("front", u, 5, 0, "spruce", tall=2, box=box)
    h.window("left", 0, 5, 4, "spruce", box="cornflowers")
    h.window("right", 6, 1, 3, "spruce")
    h.window("left", 0, 1, 3, "spruce", box="poppies")
    # Hearth and chimney
    for v in (4, 5, 6):
        h.box(7, 0, v, 7, 1, v, "cobblestone")
        h.put(7, 2, v, "cobblestone_stairs[facing=@%s]" % {4: "back", 5: "back", 6: "front"}[v])
    h.box(8, 0, 5, 8, 1, 5, "cobblestone")
    h.put(8, 2, 5, "cobblestone_stairs[facing=@left]")
    h.box(6, 0, 5, 6, 1, 5, "air")
    h.box(7, 1, 5, 7, 1, 5, "air")
    h.chimney(7, 5, 2, 11, "bricks")
    h.box(7, 2, 5, 7, 5, 5, "cobblestone")
    h.put(7, 0, 5, "campfire[facing=@left]")
    # Stairs along the left wall
    h.box(1, 3, 2, 1, 3, 4, "air")
    for i in range(4):
        h.put(1, i, 2 + i, "spruce_stairs[facing=@back]")
    for v in (2, 3):
        h.put(2, 4, v, "spruce_fence")
    h.furnish({(5, 0, 2): "crafting_table", (3, 0, 5): "spruce_fence", (3, 1, 5): "brown_carpet", (3, 0, 6): "spruce_stairs[facing=@back]", (5, 0, 6): "bookshelf", (5, 1, 6): "potted_poppy",
               (3, 2, 4): "lantern[hanging=true]", (5, 1, 3): None, (3, 7, 3): "oak_log[axis=@u]", (2, 7, 3): "oak_log[axis=@u]", (4, 7, 3): "oak_log[axis=@u]", (1, 7, 3): "oak_log[axis=@u]", (5, 7, 3): "oak_log[axis=@u]",
               (3, 6, 3): "lantern[hanging=true]", (3, 4, 3): "red_carpet", (3, 4, 4): "red_carpet", (3, 4, 2): "red_carpet", (1, 4, 1): "barrel"})
    h.bed(5, 4, 5, "red")
    h.bed(4, 4, 5, "blue")
    h.bed(5, 4, 1, "white", "back")
    h.bed(3, 4, 5, "green")
    h.furnish({(3, 4, 4): "red_carpet"})
    return h, ("home", (2, 1, 2), "back"), (3, 0, 3)


def guard_house(t):
    """Stone below, a timber floor that stands out on every side above, and a hipped roof. For keeping people out."""
    h = House(t, 632, 610, 7, "north")
    h.key = dict(timber="spruce", daub="daub", log="spruce_log", stone="stone_bricks", door="spruce_door", glass="iron_bars")
    h.box(0, -1, 0, 6, -1, 5, "stone_bricks")
    h.wall("front", 0, 0, 2, ["sssssss", "sgsDsgs", "sssLsss"])
    h.wall("back", 5, 0, 2, ["sssssss", "ssgsgss", "sssssss"])
    for u in (0, 6):
        h.wall("left" if u == 0 else "right", u, 0, 2, ["ssssss", "ssgsss", "ssssss"])
    for u, y, v, s in ((0, 0, 0, "mossy_stone_bricks"), (6, 1, 0, "cracked_stone_bricks"), (5, 0, 0, "mossy_stone_bricks"), (1, 2, 0, "cracked_stone_bricks"), (0, 1, 3, "mossy_stone_bricks"),
                       (6, 0, 4, "mossy_stone_bricks"), (6, 2, 2, "cracked_stone_bricks"), (0, 0, 4, "cobblestone"), (2, 0, 5, "mossy_stone_bricks"), (3, 2, 0, "chiseled_stone_bricks")):
        h.put(u, y, v, s)
    # A battered foot
    for u, v, way in ((-1, 0, "right"), (-1, 5, "right"), (7, 0, "left"), (7, 5, "left")):
        h.put(u, 0, v, f"stone_brick_stairs[facing=@{way}]")
    h.box(0, 3, 0, 6, 3, 5, "spruce_planks")
    h.ring(-1, -1, 7, 6, 3)
    for u in range(0, 7, 2):
        h.put(u, 3, -1, "spruce_log[axis=@v]")
        h.put(u, 3, 6, "spruce_log[axis=@v]")
        h.put(u, 2, -1, "spruce_bracket[facing=@front]")
        h.put(u, 2, 6, "spruce_bracket[facing=@back]")
    for v in (0, 3, 5):
        h.put(-1, 2, v, "spruce_bracket[facing=@left]")
        h.put(7, 2, v, "spruce_bracket[facing=@right]")
    h.key["glass"] = "leaded_glass_pane"
    h.wall("front", -1, -1, 6, ["#/d#d#d\\#", "#dg#g#gd#", "#\\d#X#d/#"])
    h.wall("back", 6, -1, 6, ["#/d#d#d\\#", "#dg#d#gd#", "#\\d#X#d/#"])
    for u in (-1, 7):
        h.wall("left" if u < 0 else "right", u, -1, 6, ["#/d##d\\#", "#dg##gd#", "#\\d##d/#"])
    h.ring(-1, -1, 7, 6, 7)
    h.hip(-2, -2, 8, 7, 7, "dark_shingles")
    h.window("front", 1, 5, -1, "dark_oak")
    h.window("front", 5, 5, -1, "dark_oak")
    h.window("left", -1, 5, 1, "dark_oak")
    h.window("right", 7, 5, 1, "dark_oak")
    h.box(5, 0, 4, 5, 3, 4, "ladder[facing=@front]")
    h.furnish({(1, 0, 4): "barrel", (2, 0, 4): "barrel", (1, 0, 1): "smithing_table", (3, 2, 2): "lantern[hanging=true]", (4, 0, 4): "grindstone[face=floor,facing=@front]",
               (0, 5, 5): "bookshelf", (3, 4, 5): "cartography_table", (6, 4, 0): "barrel", (0, 4, 0): "decorated_pot",
               (2, 1, -1): "blue_wall_banner[facing=@front]", (4, 1, -1): "blue_wall_banner[facing=@front]", (0, 4, 5): "bookshelf"})
    for u in range(0, 7):
        h.put(u, 7, 2, "spruce_log[axis=@u]")
    h.put(3, 6, 2, "lantern[hanging=true]")
    return h, ("guard_post", (1, 1, 1), "right"), (3, 0, 2)


def storehouse(t):
    """A barn: double doors, a loft window, straw on the roof and a lean-to full of hay."""
    h = House(t, 599, 593, 8, "south")
    h.key = dict(timber="oak", daub="faded_red_daub", log="oak_log", stone="cobblestone", door="oak_door")
    h.box(0, -1, 0, 7, -1, 8, "packed_mud")
    h.wall("front", 0, 0, 3, ["#/d||d\\#", "#d====d#", "#g#DD#g#", "#s#LL#s#"])
    h.put(4, 0, 0, "oak_door[facing=@back,half=lower,hinge=right]")
    h.put(4, 1, 0, "oak_door[facing=@back,half=upper,hinge=right]")
    h.put(3, 0, 0, "oak_door[facing=@back,half=lower,hinge=left]")
    h.put(3, 1, 0, "oak_door[facing=@back,half=upper,hinge=left]")
    h.wall("back", 8, 0, 3, ["#/d##d\\#", "#dg##gd#", "#\\d##d/#", "#ss##ss#"])
    for u in (0, 7):
        h.wall("left" if u == 0 else "right", u, 0, 3, ["#/d\\#/d\\#", "#dgd#dgd#", "#\\d/#\\d/#", "#sss#sss#"])
    h.ring(0, 0, 7, 8, 4)
    h.roof("v", 0, 7, 0, 8, 5, "thatch", trim="oak")
    h.gable("v", 0, 0, 7, 5, ["/|dd|\\", "|gg|", "||"])
    h.gable("v", 8, 0, 7, 5, ["/|dd|\\", "/XX\\", "||"])
    for v in (4,):
        for u in range(1, 7):
            h.put(u, 4, v, "oak_log[axis=@u]")
        h.put(3, 3, v, "lantern[hanging=true]")
    h.window("front", 1, 1, 0, "oak")
    h.window("front", 6, 1, 0, "oak")
    # Lean-to on the west side
    for v in (1, 4, 7):
        h.box(-3, 0, v, -3, 1, v, "oak_log[axis=y]")
    for v in range(1, 8):
        h.put(-3, 2, v, "oak_log[axis=@v]")
    for v in range(0, 9):
        h.put(-4, 2, v, "thatch_slab[type=top]")
        h.put(-3, 3, v, "thatch_slab[type=bottom]")
        h.put(-2, 3, v, "thatch_slab[type=top]")
    for u, y, v, axis in ((-1, 0, 7, "@u"), (-1, 1, 7, "@u"), (-2, 0, 7, "@u"), (-1, 0, 6, "@v"), (-2, 0, 6, "@v"), (-1, 1, 6, "@v"), (-1, 0, 5, "@u"), (-1, 0, 2, "@v")):
        h.put(u, y, v, f"hay_block[axis={axis}]")
    h.put(-2, 0, 2, "composter")
    for u, v in ((1, 7), (2, 7), (5, 7)):
        h.put(u, 0, v, "barrel[facing=up]")
    h.furnish({(1, 1, 7): "barrel[facing=@front]", (6, 0, 7): "barrel[facing=up]", (6, 1, 7): "barrel[facing=@front]", (6, 0, 6): "hay_block[axis=@v]", (6, 0, 2): "hay_block[axis=y]", (1, 0, 5): "decorated_pot"})
    return h, ("storehouse", (1, 2, 1), "back"), (3, 0, 3)


def bakery(t):
    """Ochre walls, and an oven as big as a room on the side, with a chimney to match."""
    h = House(t, 609, 593, 7, "south")
    h.key = dict(timber="dark_oak", daub="ochre_daub", log="dark_oak_log", stone="cobblestone", door="dark_oak_door")
    h.box(0, -1, 0, 6, -1, 7, "bricks")
    h.wall("front", 0, 0, 2, ["#/d=d\\#", "#gdDdg#", "#ssLss#"])
    h.wall("back", 7, 0, 2, ["#/d#d\\#", "#dg#gd#", "#ss#ss#"])
    h.wall("left", 0, 0, 2, ["#/d#d\\#d"[:7] + "#", "#dgd#gd#", "#sss#ss#"])
    h.wall("left", 0, 0, 2, ["#/d\\#/\\#", "#dgd#gd#", "#sss#ss#"])
    h.wall("right", 6, 0, 2, ["#/\\#dd\\#", "#dg#ddd#", "#ss#sss#"])
    h.ring(0, 0, 6, 7, 3)
    h.roof("v", 0, 6, 0, 7, 4, "weathered_shingles", trim="dark_oak")
    h.gable("v", 0, 0, 6, 4, ["/g|g\\", "/|\\", "|"])
    h.gable("v", 7, 0, 6, 4, ["/d|d\\", "/|\\", "|"])
    for u in (1, 5):
        h.window("front", u, 1, 0, "dark_oak", box="dandelions")
    h.window("left", 0, 1, 2, "dark_oak")
    h.window("left", 0, 1, 5, "dark_oak")
    # The oven: a brick mass with a fire in its mouth at waist height
    h.box(7, 0, 3, 8, 2, 6, "bricks")
    h.box(9, 0, 4, 9, 1, 5, "bricks")
    for v in (4, 5):
        h.put(9, 2, v, "brick_stairs[facing=@left]")
        h.put(8, 3, v, "brick_stairs[facing=@left]")
        h.box(7, 3, v, 7, 9, v, "bricks")
        h.put(7, 10, v, "chimney_pot")
    for u in (7, 8):
        h.put(u, 3, 3, "brick_stairs[facing=@back]")
        h.put(u, 3, 6, "brick_stairs[facing=@front]")
    h.box(6, 0, 4, 6, 2, 5, "bricks")
    for v in (4, 5):
        h.put(6, 1, v, "air")
        h.put(7, 1, v, "campfire[facing=@left]")
        h.put(5, 0, v, "brick_slab")
    h.furnish({(5, 0, 6): "smoker[facing=@left]", (1, 0, 6): "barrel", (2, 0, 6): "barrel", (3, 0, 6): "crafting_table", (1, 0, 3): "spruce_slab[type=top]", (1, 0, 4): "spruce_slab[type=top]",
               (1, 1, 3): "white_candle[candles=3,lit=true]", (5, 0, 1): "hay_block[axis=y]", (3, 1, 7 - 1): "potted_dandelion"})
    for u in range(1, 6):
        h.put(u, 3, 3, "dark_oak_log[axis=@u]")
    h.put(3, 2, 3, "lantern[hanging=true]")
    h.put(3, 1, 6, None)
    return h, ("bakery", (1, 2, 1), "back"), (3, 0, 3)


def kitchen(t):
    """The small thatched cottage, low walls and a deep roof, its chimney in the gable."""
    h = House(t, 632, 593, 7, "south")
    h.key = dict(timber="spruce", daub="daub", log="spruce_log", stone="mossy_cobblestone", door="spruce_door")
    h.box(0, -1, 0, 6, -1, 5, "spruce_planks")
    h.wall("front", 0, 0, 1, ["#gd#D\\#", "#ss#Ls#"])
    h.wall("back", 5, 0, 1, ["#/g#g\\#", "#ss#ss#"])
    h.wall("left", 0, 0, 1, ["#dgg/#", "#ssss#"])
    h.wall("right", 6, 0, 1, ["#dggd#", "#ssss#"])
    h.ring(0, 0, 6, 5, 2)
    h.roof("u", 0, 5, 0, 6, 3, "thatch", trim="spruce")
    for u in (0, 6):
        h.gable("u", u, 0, 5, 3, ["/||\\", "||"])
    # A thicker ridge, as thatchers lay it
    for u in range(-1, 8):
        for v in (2, 3):
            h.put(u, 6, v, "thatch_slab")
    h.window("front", 1, 1, 0, "oak", box=None)
    h.window("left", 0, 1, 2, "oak", wide=2, box="poppies")
    # Chimney breast in the right gable
    for v in (1, 2, 3):
        h.box(7, 0, v, 7, 1, v, "cobblestone")
    h.box(8, 0, 2, 8, 0, 2, "cobblestone")
    h.put(8, 1, 2, "cobblestone_stairs[facing=@left]")
    h.put(7, 2, 1, "cobblestone_stairs[facing=@back]")
    h.put(7, 2, 3, "cobblestone_stairs[facing=@front]")
    h.box(6, 0, 1, 6, 1, 3, "cobblestone")
    h.box(6, 0, 2, 6, 1, 2, "air")
    h.put(7, 1, 2, "air")
    h.chimney(7, 2, 2, 7, "cobblestone")
    h.put(7, 0, 2, "campfire[facing=@left]")
    h.furnish({(1, 0, 4): "barrel", (2, 0, 4): "smoker[facing=@front]", (3, 0, 4): "crafting_table", (5, 0, 4): "water_cauldron[level=3]", (1, 0, 1): "spruce_fence", (1, 1, 1): "white_carpet"})
    for v in range(1, 5):
        h.put(3, 2, v, "spruce_log[axis=@v]")
    h.put(3, 3, 2, "lantern")
    h.furnish({(1, 0, 1): "decorated_pot", (1, 1, 1): None})
    return h, ("kitchen", (3, 1, 4), "front"), (3, 0, 2)


def smithy(t):
    """A deep porch to shoe horses under, and a closed stone room behind it with the forge."""
    h = House(t, 641, 593, 7, "south")
    h.key = dict(timber="spruce", daub="daub", log="spruce_log", stone="stone_bricks", door="spruce_door")
    h.box(0, -1, 0, 6, -1, 2, "cobblestone")
    h.box(0, -1, 3, 6, -1, 8, "stone_bricks")
    for u in (0, 6):
        h.box(u, 0, 0, u, 2, 0, "spruce_log[axis=y]")
        h.box(u, 0, 1, u, 0, 2, "cobblestone_wall")
    h.wall("front", 3, 0, 2, ["ss=====", "sgsDsgs", "sssLsss"])
    h.wall("front", 3, 0, 2, ["s=====s"])
    h.wall("back", 8, 0, 2, ["sssssss", "sgsssgs", "sssssss"])
    for u in (0, 6):
        h.wall("left" if u == 0 else "right", u, 3, 2, ["ssssss", "ssggss", "ssssss"])
    for u, y, v, s in ((0, 0, 3, "cobblestone"), (0, 2, 5, "cracked_stone_bricks"), (6, 0, 7, "mossy_stone_bricks"), (6, 2, 4, "cracked_stone_bricks"), (1, 0, 3, "mossy_stone_bricks"), (5, 0, 8, "mossy_stone_bricks"),
                       (2, 0, 8, "cobblestone"), (6, 1, 3, "cobblestone")):
        h.put(u, y, v, s)
    h.ring(0, 0, 6, 8, 3)
    for u in range(0, 7):
        h.put(u, 3, 3, "spruce_log[axis=@u]")
    h.roof("u", 0, 8, 0, 6, 4, "dark_shingles", trim="spruce")
    for u in (0, 6):
        h.gable("u", u, 0, 8, 4, ["/d|dd|d"[:3] + "d" + "|d\\", "/|d|\\", "/|\\", "|"])
        h.gable("u", u, 0, 8, 4, ["/d|d|d\\", "/|d|\\", "/|\\", "|"])
    h.wall("front", 3, 1, 6, ["|dgd|", "dd|dd", "X\\|/X"])
    h.put(0, 2, 1, "spruce_bracket[facing=@back]")
    h.put(6, 2, 1, "spruce_bracket[facing=@back]")
    # The forge
    for u in (2, 3, 4):
        h.box(u, 0, 9, u, 2, 9, "cobblestone")
    h.put(2, 3, 9, "cobblestone_stairs[facing=@right]")
    h.put(4, 3, 9, "cobblestone_stairs[facing=@left]")
    h.box(2, 0, 8, 4, 2, 8, "cobblestone")
    h.box(3, 0, 8, 3, 1, 8, "air")
    h.box(3, 1, 9, 3, 1, 9, "air")
    h.put(3, 0, 10, "cobblestone")
    h.put(3, 1, 10, "cobblestone")
    h.put(3, 2, 10, "cobblestone_stairs[facing=@front]")
    h.chimney(3, 9, 2, 9, "cobblestone")
    h.put(3, 0, 9, "campfire[facing=@front]")
    h.furnish({(1, 0, 7): "barrel", (2, 0, 7): "furnace[facing=@front]", (4, 0, 7): "blast_furnace[facing=@front]", (5, 0, 7): "crafting_table", (5, 0, 5): "anvil[facing=@front]", (1, 0, 5): "smithing_table",
               (3, 2, 5): None, (1, 0, 1): "anvil[facing=@left]", (5, 0, 2): "grindstone[face=floor,facing=@front]", (5, 0, 1): "water_cauldron[level=3]", (1, 0, 2): "barrel"})
    for u in range(1, 6):
        h.put(u, 3, 5, "spruce_log[axis=@u]")
    h.put(3, 2, 5, "lantern[hanging=true]")
    h.put(3, 2, 0, "lantern[hanging=true]")
    return h, ("smithy", (2, 1, 4), "back"), (3, 0, 5)


def shop(t):
    """A market shop: a wide window under a striped awning, goods in front of it."""
    h = House(t, 600, 598, 7, "north")
    h.key = dict(timber="dark_oak", daub="ochre_daub", log="dark_oak_log", stone="stone_bricks", door="dark_oak_door")
    h.box(0, -1, 0, 6, -1, 6, "dark_oak_planks")
    h.wall("front", 0, 0, 2, ["#ggg#d#", "#ggg#D#", "#sss#L#"])
    h.wall("back", 6, 0, 2, ["#/d#d\\#", "#dg#gd#", "#ss#ss#"])
    for u in (0, 6):
        h.wall("left" if u == 0 else "right", u, 0, 2, ["#/\\#/\\#", "#gd#dg#", "#ss#ss#"])
    h.ring(0, 0, 6, 6, 3)
    h.roof("u", 0, 6, 0, 6, 4, "weathered_shingles", trim="dark_oak")
    for u in (0, 6):
        h.gable("u", u, 0, 6, 4, ["/dgd\\", "/|\\", "|"])
    # A dormer over the door side, so that the long roof is not blank
    h.wall("front", 0, 2, 5, ["|g|"])
    for u in (2, 3, 4):
        for v in (-1, 0, 1):
            h.put(u, 6, v, "weathered_shingles_slab")
    for u, color in ((1, "red"), (2, "white"), (3, "red")):
        h.put(u, 3, -1, f"{color}_wool_slab[type=bottom]")
        h.put(u, 2, -2, f"{color}_wool_slab[type=top]")
    for u in (0, 4):
        h.put(u, 2, -1, "dark_oak_bracket[facing=@front]")
    h.furnish({(1, 0, -1): "barrel[facing=up]", (2, 0, -1): "pumpkin", (3, 0, -1): "melon", (0, 0, -1): "decorated_pot", (1, 0, 5): "barrel", (2, 0, 5): "barrel", (5, 0, 5): "bookshelf", (5, 1, 5): "potted_dandelion",
               (1, 0, 2): "dark_oak_slab[type=top]", (2, 0, 2): "dark_oak_slab[type=top]", (3, 0, 2): "dark_oak_slab[type=top]", (1, 1, 2): "cake", (3, 1, 2): "white_candle[candles=3,lit=true]"})
    for u in range(1, 6):
        h.put(u, 3, 3, "dark_oak_log[axis=@u]")
    h.put(3, 2, 3, "lantern[hanging=true]")
    return h, ("shop", (1, 1, 4), "right"), (4, 0, 3)


def yard(t):
    """The builders' workshop: tall in front with a band of windows, its roof running down low behind, timber stacked outside."""
    h = House(t, 641, 598, 7, "north")
    h.key = dict(timber="oak", daub="daub", log="oak_log", stone="cobblestone", door="oak_door")
    h.box(0, -1, 0, 6, -1, 6, "oak_planks")
    h.ring(0, 0, 6, 6, 2)
    h.wall("front", 0, 0, 4, ["=======", "#gg#gg#", "=======", "#dX#Dd#", "#ss#Ls#"])
    h.wall("back", 6, 0, 1, ["#dg#gd#", "#ss#ss#"])
    for u in (0, 6):
        side = "left" if u == 0 else "right"
        h.wall(side, u, 0, 1, ["#dg#gd#", "#ss#ss#"])
        h.wall(side, u, 1, 6, [" d", "d|d", "/|d\\", "d|gd\\"])
    h.roof("u", 0, 6, 0, 6, 3, "dark_shingles", trim="oak", low_y=5)
    h.window("back", 2, 1, 6, "spruce")
    h.window("back", 4, 1, 6, "spruce")
    h.window("right", 6, 1, 2, "spruce")
    h.put(4, 3, -1, "lantern[hanging=true]")
    # Timber seasoning along the wall
    for v in (1, 2, 3, 4):
        h.put(-1, 0, v, "oak_log[axis=@v]")
        h.put(-2, 0, v, "spruce_log[axis=@v]")
    for v in (2, 3, 4):
        h.put(-1, 1, v, "stripped_oak_log[axis=@v]")
    h.furnish({(1, 0, -1): "stonecutter[facing=@front]", (2, 0, -1): "cobblestone_slab", (1, 0, 5): "barrel", (2, 0, 5): "barrel", (3, 0, 5): "crafting_table", (5, 0, 5): "stonecutter[facing=@front]",
               (5, 0, 1): "smithing_table", (1, 0, 3): "stripped_oak_log[axis=@v]", (5, 0, 4): "bricks", (5, 0, 3): "brick_slab"})
    for u in range(1, 6):
        h.put(u, 2, 3, "oak_log[axis=@u]")
    h.put(3, 3, 3, "lantern")
    return h, ("builders_yard", (1, 1, 1), "right"), (3, 0, 2)


def barracks(t):
    """Long and low, stone to the sills, between two stepped gables of stone that carry the chimney."""
    h = House(t, 609, 624, 8, "north")
    h.key = dict(timber="dark_oak", daub="faded_red_daub", log="dark_oak_log", stone="stone_bricks", door="dark_oak_door")
    h.box(0, -1, 0, 7, -1, 6, "stone_bricks")
    h.wall("front", 0, 0, 2, ["s/d=d#\\s", "sgdDd#gs", "sssLssss"])
    h.wall("back", 6, 0, 2, ["s/d#d\\#s", "sdg#gd#s", "ssssssss"])
    h.ring(0, 0, 7, 6, 3)
    h.roof("u", 0, 6, 1, 6, 4, "weathered_shingles", verge=0)
    for u in (0, 7):
        h.wall("left" if u == 0 else "right", u, 0, 2, ["sssssss", "ssgsgss", "sssssss"])
        for v in range(7):
            top = 4 + min(v, 6 - v)
            h.box(u, 3, v, u, top, v, "stone_bricks")
            h.put(u, top + 1, v, "stone_brick_slab")
        h.put(u, 5, 3, "leaded_glass_pane")
        for v, way in ((-1, "back"), (7, "front")):
            h.put(u, 0, v, f"stone_brick_stairs[facing=@{way}]")
            h.put(u, 3, v, f"stone_brick_stairs[facing=@{way},half=top]")
    for u, y, v, s in ((0, 0, 1, "mossy_stone_bricks"), (0, 2, 5, "cracked_stone_bricks"), (7, 1, 1, "mossy_stone_bricks"), (7, 4, 4, "cracked_stone_bricks"), (2, 0, 0, "mossy_stone_bricks"), (5, 0, 6, "mossy_stone_bricks"),
                       (0, 4, 2, "cracked_stone_bricks"), (6, 0, 0, "cobblestone"), (3, 0, 6, "cobblestone")):
        h.put(u, y, v, s)
    # The hearth in the west gable
    h.box(0, 0, 3, 0, 1, 3, "air")
    h.put(0, 0, 3, "campfire[facing=@right]")
    h.box(-1, 0, 2, -1, 1, 4, "stone_bricks")
    for v, way in ((2, "back"), (3, "right"), (4, "front")):
        h.put(-1, 2, v, f"stone_brick_stairs[facing=@{way}]")
    h.chimney(0, 3, 2, 10, "stone_bricks")
    h.window("front", 1, 1, 0, "dark_oak")
    h.window("front", 6, 1, 0, "dark_oak")
    h.put(2, 1, -1, "blue_wall_banner[facing=@front]")
    h.put(4, 1, -1, "blue_wall_banner[facing=@front]")
    for u in (1, 2, 3, 4, 5):
        h.bed(u, 0, 4, "gray")
    h.furnish({(6, 0, 5): "barrel", (6, 1, 5): "barrel[facing=@front]", (6, 0, 1): "smithing_table", (5, 0, 1): "grindstone[face=floor,facing=@back]"})
    for u in (2, 5):
        for v in range(1, 6):
            h.put(u, 3, v, "dark_oak_log[axis=@v]")
        h.put(u, 2, 3, "lantern[hanging=true]")
    return h, ("barracks", (1, 1, 1), "right"), (3, 0, 2)


def lodging(t):
    """The lodging house: brick below, close-set timbers above, and a thatched roof that slopes on all four sides. Sixteen beds."""
    h = House(t, 619, 625, 10, "north")
    h.key = dict(timber="spruce", daub="daub", log="spruce_log", stone="bricks", door="spruce_door")
    h.box(0, -1, 1, 9, -1, 8, "spruce_planks")
    h.wall("front", 1, 0, 2, ["#/d#d|#d\\#", "#dg#Dg#gd#", "#ss#Ls#ss#"])
    h.wall("back", 8, 0, 2, ["#|d#dd#d|#", "#dd#gg#gd#", "#ss#ss#ss#"])
    for u in (0, 9):
        h.wall("left" if u == 0 else "right", u, 1, 2, ["#/d##d\\#", "#dg##gd#", "#ss##ss#"])
    h.ring(0, 1, 9, 8, 3)
    h.box(1, 3, 1, 8, 3, 7, "oak_planks")
    h.wall("front", 0, 0, 3, ["o==o==o==o"])
    h.wall("front", 0, 0, 6, ["#||#||#||#", "#dg#gg#gd#", "#||#XX#||#"])
    h.wall("back", 8, 0, 6, ["#||#||#||#", "#dg#dd#gd#", "#||#||#||#"])
    for u in (0, 9):
        h.wall("left" if u == 0 else "right", u, 0, 6, ["#||#|#||#", "#dg#d#gd#", "#||#|#||#"])
    h.ring(0, 0, 9, 8, 7)
    h.hip(-1, -1, 10, 9, 8, "thatch")
    for u in (0, 3, 6, 9):
        h.put(u, 2, 0, "spruce_bracket[facing=@front]")
    h.put(5, 2, 0, "lantern[hanging=true]")
    h.window("front", 4, 5, 0, "oak", wide=2, box="cornflowers")
    h.window("front", 2, 1, 1, "oak")
    h.window("front", 7, 1, 1, "oak", box="poppies")
    h.window("left", 0, 5, 2, "oak")
    h.window("right", 9, 5, 6, "oak", box="daisies")
    # Stairs along the left wall
    h.box(1, 3, 2, 1, 3, 4, "air")
    for i in range(4):
        h.put(1, i, 2 + i, "oak_stairs[facing=@back]")
    for v in (2, 3):
        h.put(2, 4, v, "oak_fence")
    # The hearth in the back wall
    for u in (1, 2, 3):
        h.box(u, 0, 9, u, 2, 9, "bricks")
    h.put(1, 3, 9, "brick_stairs[facing=@right]")
    h.put(3, 3, 9, "brick_stairs[facing=@left]")
    h.box(2, 0, 10, 2, 1, 10, "bricks")
    h.put(2, 2, 10, "brick_stairs[facing=@front]")
    h.box(2, 0, 8, 2, 1, 8, "air")
    h.put(2, 1, 9, "air")
    h.chimney(2, 9, 2, 13, "bricks")
    h.put(2, 0, 9, "campfire[facing=@front]")
    for u, color in ((4, "green"), (5, "brown"), (6, "green"), (7, "brown")):
        h.bed(u, 0, 6, color)
    for u, color in enumerate(("red", "white", "blue", "white", "red", "white"), 3):
        h.bed(u, 4, 6, color)
        h.bed(u, 4, 2, color, "front")
    for u in range(3, 8):
        h.put(u, 4, 4, "brown_carpet")
    for u in range(1, 9):
        h.put(u, 7, 4, "spruce_log[axis=@u]")
    for u in (3, 7):
        h.put(u, 6, 4, "lantern[hanging=true]")
    for u in (4, 7):
        h.put(u, 2, 4, "lantern[hanging=true]")
    h.furnish({(8, 0, 7): "barrel", (8, 0, 2): "bookshelf", (8, 1, 2): "potted_poppy", (6, 0, 3): "spruce_fence", (6, 1, 3): "white_carpet", (7, 0, 3): "spruce_stairs[facing=@right]", (5, 0, 3): "spruce_stairs[facing=@left]",
               (1, 4, 1): "barrel", (8, 4, 4): "bookshelf"})
    return h, ("home", (5, 2, 2), "back"), (4, 0, 4)


def watchtower(t):
    """A stone shaft that a timber platform crowns. The posts stand clear of the corners, where an archer looks out."""
    h = House(t, 632, 625, 5, "south")
    h.key = dict(timber="spruce", daub="daub", log="spruce_log", stone="cobblestone", door="spruce_door")
    h.box(0, 0, 0, 4, 6, 4, "cobblestone")
    for u in (0, 4):
        for v in (0, 4):
            h.box(u, 0, v, u, 6, v, "stone_bricks")
    for u, y, v, s in ((1, 1, 0, "mossy_cobblestone"), (3, 3, 0, "andesite"), (4, 2, 2, "mossy_cobblestone"), (4, 5, 3, "andesite"), (0, 1, 1, "mossy_cobblestone"), (0, 4, 3, "andesite"), (2, 2, 4, "mossy_cobblestone"),
                       (1, 5, 4, "andesite"), (3, 0, 4, "mossy_cobblestone"), (3, 0, 0, "mossy_cobblestone"), (4, 0, 1, "mossy_cobblestone")):
        h.put(u, y, v, s)
    for u, v, way in ((-1, 0, "right"), (-1, 4, "right"), (5, 0, "left"), (5, 4, "left"), (0, 5, "front"), (4, 5, "front")):
        h.put(u, 0, v, f"stone_brick_stairs[facing=@{way}]")
    # Arrow slits
    for u, v in ((4, 2), (0, 2), (2, 4)):
        h.put(u, 4, v, "iron_bars")
    h.ring(-1, -1, 5, 5, 7)
    h.box(0, 7, 0, 4, 7, 4, "spruce_planks")
    for u in (0, 4):
        h.put(u, 6, -1, "spruce_bracket[facing=@front]")
        h.put(u, 6, 5, "spruce_bracket[facing=@back]")
    for v in (0, 4):
        h.put(-1, 6, v, "spruce_bracket[facing=@left]")
        h.put(5, 6, v, "spruce_bracket[facing=@right]")
    h.wall("front", -1, -1, 8, ["XXXXXXX"])
    h.wall("back", 5, -1, 8, ["XXXXXXX"])
    h.wall("left", -1, 0, 8, ["XXXXX"])
    h.wall("right", 5, 0, 8, ["XXXXX"])
    for u in (0, 4):
        for v in (-1, 5):
            h.box(u, 8, v, u, 10, v, "spruce_log[axis=y]")
    h.ring(-1, -1, 5, 5, 11)
    h.hip(-2, -2, 6, 6, 12, "dark_shingles")
    h.put(2, 17, 2, "spruce_fence")
    for u in range(0, 5):
        h.put(u, 11, 2, "spruce_log[axis=@u]")
    h.put(2, 10, 2, "lantern[hanging=true]")
    h.box(2, 0, 0, 2, 7, 0, "ladder[facing=@front]")
    h.put(4, 8, 4, "barrel")
    return h, ("watchtower", (1, 8, 3), "front"), (3, 8, 2)


ALL = [home, guard_house, storehouse, bakery, kitchen, smithy, shop, yard, barracks, watchtower, lodging]

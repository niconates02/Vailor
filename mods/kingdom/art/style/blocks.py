"""A wall and roofs with every building block: writes building-blocks.txt and draws blocks_preview.png."""
from pathlib import Path

import voxel
from builder import Town, settle

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
X, Y, Z = 720, -60, 716
town = Town()


def put(x, y, z, state):
    town.put(X + x, Y + y, Z + z, state)


def brace(wood, daub, way):
    # Seen from the south, a rising timber leans like a slash.
    return daub if way == "." else f"{wood}_braced_{daub}[axis=z,brace={ {'/': 'rising', chr(92): 'falling', 'X': 'cross', '|': 'upright'}[way]}]"


PANELS = [("oak", "daub", ["/|\\", "/|\\", "/|\\"], ["\\./", ".X.", "/.\\"]), ("spruce", "ochre_daub", ["XXX", "...", "/\\/"], ["/.\\", "|X|", "\\./"]),
          ("dark_oak", "faded_red_daub", ["../", "./.", "/.."], ["\\.|", ".\\|", "..X"])]
for i, (wood, daub, low, high) in enumerate(PANELS):
    x0 = i * 5
    for x in (x0, x0 + 4):
        for y in range(8):
            put(x, y, 0, f"{wood}_log[axis=y]")
    for x in range(x0, x0 + 5):
        for y in (3, 7):
            put(x, y, 0, f"{wood}_log[axis=x]")
    for x in range(3):
        for r in range(3):
            put(x0 + 1 + x, 2 - r, 0, brace(wood, daub, low[r][x]))
            put(x0 + 1 + x, 6 - r, 0, brace(wood, daub, high[r][x]))
for i, (wood, plants) in enumerate((("dark_oak", "poppies"), ("spruce", "cornflowers"), ("oak", "daisies"))):
    x0 = 16 + i * 6
    wide = 2 if i == 1 else 1
    for x in range(6):
        for y in range(5):
            put(x0 + x, y, 0, ("daub", "ochre_daub", "faded_red_daub")[i] if y else "cobblestone")
        put(x0 + x, 5, 1, "spruce_log[axis=x]")
        put(x0 + x, 5, 0, "spruce_planks")
    for x in range(wide):
        for y in (2, 3):
            put(x0 + 2 + x, y, 0, "leaded_glass_pane")
            put(x0 + 2 + x, y, 1, f"{wood}_shutter[facing=south,open={'false' if i == 2 else 'true'}]")
        put(x0 + 2 + x, 1, 1, f"flower_box[facing=south,plants={'dandelions' if x else plants}]")
    for x in (0, 5):
        put(x0 + x, 4, 1, f"{wood}_bracket[facing=south]")
for i, roof in enumerate(("thatch", "dark_shingles", "weathered_shingles")):
    x0 = 35 + i * 7
    for x in range(6):
        for k in range(3):
            put(x0 + x, k, -k, f"{roof}_stairs[facing=north]")
            put(x0 + x, k, -6 + k, f"{roof}_stairs[facing=south]")
        for z in (-1, -2, -3, -4, -5):
            put(x0 + x, 0, z, roof)
        for z in (-2, -3, -4):
            put(x0 + x, 1, z, roof)
        put(x0 + x, 2, -3, roof)
        put(x0 + x, 3, -3, f"{roof}_slab")
for y in range(5):
    put(57, y, -2, "bricks" if y else "campfire")
for x, z in ((56, -2), (58, -2), (57, -3)):
    put(x, 0, z, "bricks")
put(57, 5, -2, "chimney_pot")

lines = ["# Every building block, facing south. Flat world, grass at y=-61. Run as a player within 8 chunks.",
         "# Camera: tp @s 727.5 -57 727 180 5 for the walls, tp @s 742 -57 727 180 5 for the windows, tp @s 760 -54 727 180 20 for the roofs.",
         "tp @s 742 -60 727 180 5"] + town.commands(town.blocks)
(HERE / "building-blocks.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
voxel.setup(ROOT / ".mc-sources/vanilla-assets/assets/minecraft", HERE.parent.parent / "src/main/resources")
voxel.draw(settle(town.blocks), (1840, 560), -12, 14, 29, (X + 29, Y + 3, Z)).save(HERE / "blocks_preview.png")

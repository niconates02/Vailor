"""Writes art/medieval-town.txt: the town of photo-commands.txt with a medieval building on each of its plots. Also draws the previews.

python town.py [draw]
"""
import random
import sys
from pathlib import Path

import houses
from builder import Town, full, settle

HERE = Path(__file__).resolve().parent
ART = HERE.parent
G = -60
plain = (ART / "photo-commands.txt").read_text(encoding="utf-8").splitlines()
everything = {}
mine = {}
fronts = {}


def old(first, last):
    """The staked plots are as they were: these lines of the plain town, first to last by how they begin."""
    i = next(k for k, line in enumerate(plain) if line.startswith(first))
    j = next(k for k in range(i, len(plain)) if plain[k].startswith(last))
    for line in plain[i:j + 1]:
        remember(line)
    return plain[i:j + 1]


def remember(line):
    w = line.split(" ")
    if w[0] == "setblock":
        everything[tuple(int(n) for n in w[1:4])] = w[4]
    elif w[0] == "fill" and len(w) == 8:
        a, b = [int(n) for n in w[1:4]], [int(n) for n in w[4:7]]
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    everything[(x, y, z)] = w[7]


def number(n):
    return f"{n + 0.5:.1f}"


def raised(design, goods=()):
    town = Town()
    house, (kind, (u, y, v), way), (su, sy, sv) = design(town)
    lines = [f"# {' '.join(design.__doc__.split())}"] + town.commands(town.blocks) + list(goods)
    x, h, z = house.at(u, y, v)
    a, b, c = house.at(su, sy, sv)
    lines += [f"tp @s {number(a)} {b} {number(c)}", f"setblock {x} {h} {z} vailor_kingdom:charter[facing={house.way(way)}]", f"realm charter {x} {h} {z} {kind}"]
    everything.update(town.blocks)
    mine.update({p: design.__name__ for p, s in town.blocks.items() if s != "minecraft:air"})
    fronts[design.__name__] = house.front
    everything[(x, h, z)] = f"vailor_kingdom:charter[facing={house.way(way)}]"
    return lines


def cleared(lines):
    """People already live here. Whoever stands on the plot goes to the square first, or the walls would be built around them."""
    spots = []
    for w in (line.split(" ") for line in lines):
        if w[0] in ("setblock", "fill"):
            spots.append([int(n) for n in w[1:4]])
        if w[0] == "fill":
            spots.append([int(n) for n in w[4:7]])
    low, high = [min(p[i] for p in spots) - 1 for i in range(3)], [max(p[i] for p in spots) + 1 for i in range(3)]
    dx, dy, dz = [b - a for a, b in zip(low, high)]
    low[1] = max(low[1], G - 9)
    return [f"execute positioned {low[0]} {low[1]} {low[2]} as @e[type=vailor_kingdom:settler,dx={dx},dy={dy},dz={dz}] run tp @s 624.5 -60 600.5"] + lines


def goods(barrel, old_barrel):
    return [line.replace(old_barrel, barrel) for line in plain if line.startswith(f"item replace block {old_barrel} ")]


# ---- Streets and gardens

ground = Town()
rng = random.Random(1348)
PAVED = ["dirt_path"] * 7 + ["coarse_dirt", "gravel", "cobblestone"]


def lane(points, wide):
    """A trodden way with a ragged edge, from point to point."""
    for (x0, z0), (x1, z1) in zip(points, points[1:]):
        steps = max(abs(x1 - x0), abs(z1 - z0), 1)
        for i in range(steps + 1):
            cx, cz = x0 + (x1 - x0) * i / steps, z0 + (z1 - z0) * i / steps
            for dx in range(-3, 4):
                for dz in range(-3, 4):
                    d = (dx * dx + dz * dz) ** 0.5
                    if d <= wide - 0.4 or d <= wide + 0.5 and rng.random() < 0.12:
                        ground.put(round(cx) + dx, G - 1, round(cz) + dz, rng.choice(PAVED))


lane([(598, 595), (612, 596), (624, 595), (636, 596), (647, 595)], 1.6)
lane([(624, 584), (624, 592), (624, 610)], 1.6)
lane([(605, 597), (605, 596)], 1)
lane([(645, 597), (645, 596)], 1)
lane([(613, 609), (616, 607), (624, 606), (632, 607), (635, 609)], 1.3)
lane([(617, 608), (617, 614), (618, 621), (613, 622), (612, 623)], 1)
lane([(618, 621), (618, 623), (623, 623), (623, 624)], 0.9)
lane([(631, 608), (631, 618), (631, 627), (634, 627)], 1)
lane([(607, 608), (616, 607)], 0.8)
lane([(607, 608), (607, 621), (604, 621)], 0.7)
lane([(635, 608), (640, 609), (640, 620)], 0.7)
for x in range(619, 630):
    for z in range(599, 610):
        d = ((x - 624) ** 2 + (z - 604) ** 2) ** 0.5
        if d < 4.6 or d < 5.6 and rng.random() < 0.5:
            ground.put(x, G - 1, z, rng.choice(["cobblestone", "cobblestone", "stone_bricks", "gravel", "mossy_cobblestone", "andesite"]))


def lamp(x, z, wood="spruce"):
    ground.put(x, G, z, "cobblestone_wall")
    ground.put(x, G + 1, z, f"{wood}_fence")
    ground.put(x, G + 2, z, f"{wood}_fence")
    ground.put(x, G + 3, z, "lantern")


for x, z in ((608, 598), (620, 593), (628, 597), (640, 598), (619, 609), (630, 611), (616, 620), (608, 611), (640, 612)):
    lamp(x, z)


def hedge(x0, z0, x1, z1):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            if rng.random() < 0.93:
                ground.put(x, G, z, "flowering_azalea_leaves[persistent=true]" if rng.random() < 0.18 else "oak_leaves[persistent=true]")


FLOWERS = ["poppy", "cornflower", "azure_bluet", "oxeye_daisy", "dandelion", "allium", "short_grass", "short_grass", "fern"]


def bed(x0, z0, x1, z1, share=0.55):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if rng.random() < share and (x, G, z) not in ground.blocks and (x, G - 1, z) not in ground.blocks:
                ground.put(x, G, z, rng.choice(FLOWERS))


def tree(x, z, high, kind="oak"):
    """A tree of our own shape, because the game's differ every time."""
    for y in range(high):
        ground.put(x, G + y, z, f"{kind}_log[axis=y]")
    for y, r in ((high - 2, 2.3), (high - 1, 2.6), (high, 1.9), (high + 1, 1.1)):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if (dx * dx + dz * dz) ** 0.5 <= r + rng.random() * 0.4 - 0.2 and not (dx == dz == 0 and y < high):
                    ground.put(x + dx, G + y, z + dz, f"{kind}_leaves[persistent=true]")


# The well: a ring of stone, a roof on four posts and a bucket's rope
WX, WZ = 630, 601
for dx in (-1, 0, 1):
    for dz in (-1, 0, 1):
        ground.put(WX + dx, G - 1, WZ + dz, "cobblestone")
        if dx or dz:
            ground.put(WX + dx, G, WZ + dz, "mossy_cobblestone" if (dx + 2 * dz) % 4 == 1 else "cobblestone")
        if dx and dz:
            ground.put(WX + dx, G + 1, WZ + dz, "spruce_fence")
            ground.put(WX + dx, G + 2, WZ + dz, "spruce_fence")
ground.put(WX, G - 1, WZ, "water")
ground.put(WX, G - 2, WZ, "cobblestone")
for dz in (-2, -1, 0, 1, 2):
    ground.put(WX - 1, G + 3, WZ + dz, "dark_shingles_stairs[facing=east]")
    ground.put(WX, G + 3, WZ + dz, "spruce_log[axis=z]") if abs(dz) < 2 else None
    ground.put(WX + 1, G + 3, WZ + dz, "dark_shingles_stairs[facing=west]")
    ground.put(WX, G + 4, WZ + dz, "dark_shingles_slab")
ground.put(WX, G + 2, WZ, "iron_chain[axis=y]")

# A garden by the home, one behind the kitchen, one at the shop
hedge(607, 612, 607, 616)
hedge(608, 617, 615, 617)
bed(608, 612, 608, 616, 0.8)
bed(609, 616, 616, 616, 0.4)
hedge(631, 586, 639, 586)
hedge(630, 587, 630, 592)
bed(631, 587, 637, 587, 0.8)
hedge(599, 598, 599, 604)
hedge(599, 605, 606, 605)
bed(607, 599, 607, 604, 0.6)
bed(609, 584, 615, 584, 0.6)
bed(617, 586, 621, 592, 0.35)
bed(626, 586, 629, 591, 0.3)
bed(610, 600, 617, 605, 0.3)
bed(633, 600, 638, 606, 0.3)
bed(638, 618, 641, 628, 0.3)
bed(607, 632, 617, 634, 0.3)
bed(629, 628, 631, 634, 0.4)
tree(613, 602, 5)
tree(637, 603, 6)
tree(619, 588, 6, "birch")
tree(639, 632, 6)
# A bench under the tree, a cart of hay by the street
for z, way in ((604, "north"),):
    for x in (612, 613):
        ground.put(x, G, z, f"spruce_stairs[facing={way}]")
for x in (616, 617):
    ground.put(x, G, 599, "hay_block[axis=x]")
ground.put(616, G + 1, 599, "hay_block[axis=x]")
ground.put(618, G, 599, "barrel[facing=up]")
ground.put(626, G, 598, "decorated_pot")

SAY = """# A medieval town, in the form of photo-commands.txt: the same plots and kinds, each with a house of its own. Written by style/town.py, so change it there.
# Flat world, ground level y=-60 (feet at -60, grass at -61). Run as a player, a tick between commands, ten after those that begin with tp or realm.
# Every realm command needs its player to be online. Wait 40 ticks after the charters and 600 after the invitation. A test runs the whole file.
CAMERAS"""

out = SAY.splitlines() + ["", "# -- A small town (camera: tp @s 624.5 -44 575 0 32, facing south)"]
i = next(k for k, line in enumerate(plain) if line.startswith("gamemode creative"))
j = next(k for k, line in enumerate(plain) if line.startswith("realm found"))
founding = plain[i:j + 1]
remember("setblock 624 -60 604 vailor_kingdom:hearthstone")
everything.update(ground.blocks)
out += founding + ["# Streets, lamps, a well and gardens"] + ground.commands(ground.blocks)
out += raised(houses.home) + raised(houses.guard_house)
out += ["# The farm"] + old("fill 621 -61 614", "realm charter 619") + ["realm invite 6", ""]
out += ["# -- A working town. Run after the small town, in the same realm, then wait 40 ticks and invite. Best at 03:00 to 08:00 on the clock.", "time set 3000"]
out += cleared(raised(houses.lodging)) + cleared(raised(houses.storehouse, goods("601 -60 586", "601 -60 592"))) + cleared(raised(houses.bakery)) + cleared(raised(houses.kitchen)) + cleared(raised(houses.smithy)) + cleared(raised(houses.yard)) + cleared(raised(houses.shop))
start = next(k for k, line in enumerate(plain) if line.startswith("realm charter 601 -59 599")) + 1
end = next(k for k, line in enumerate(plain) if line.startswith("realm charter 643 -60 622"))
out += ["# Woods, pasture, water and quarry, as before"] + cleared([line for line in plain[start:end + 1] if line.strip()])
for line in plain[start:end + 1]:
    remember(line)
out += ["tp @s 624.5 -60 600.5", "realm invite 10", "realm keep minecraft:wheat 32", "realm keep minecraft:iron_ingot 16", ""]
out += ["# -- A guarded town. Run after the working town, in the same realm. For the watch: time set 14000, and give them 1200 ticks."]
out += cleared(raised(houses.barracks, goods("615 -60 629", "614 -60 628"))) + cleared(raised(houses.watchtower))
out += ["tp @s 624.5 -60 600.5", "setblock 620 -60 602 minecraft:bell[facing=north,attachment=floor]", "realm invite 8"]
everything[(620, -60, 602)] = "minecraft:bell[facing=north,attachment=floor]"
import cameras
out = [line for each in out for line in (cameras.lines(everything, mine, fronts) if each == "CAMERAS" else [each])]
(ART / "medieval-town.txt").write_text("\n".join(out) + "\n", encoding="utf-8", newline="\n")
print(len([line for line in out if line and not line.startswith("#")]), "commands")

if "draw" in sys.argv:
    import voxel
    voxel.setup(HERE.parents[3] / ".mc-sources/vanilla-assets/assets/minecraft", ART.parent / "src/main/resources")
    world = {p: s for p, s in everything.items() if "farmland" not in s and "water" not in s}
    for x in range(594, 654):
        for z in range(580, 636):
            world.setdefault((x, G - 1, z), "minecraft:grass_block[snowy=false]")
    world = settle(world)
    voxel.draw(world, (1800, 1100), -28, 38, 19, (624, -57, 607)).save(HERE / "town_preview.png")
    voxel.draw(world, (1800, 1100), 152, 34, 19, (624, -57, 605)).save(HERE / "town_preview_back.png")

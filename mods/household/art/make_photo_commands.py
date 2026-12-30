"""Writes photo-commands.txt: slips and elves are too long to type by hand. Run it from anywhere."""
from pathlib import Path

OWNER = 'owner:[I;0,0,0,900],owner_name:"householder"'
Y = -60
lines = []


def say(*commands):
    lines.extend(commands)


def head(title):
    lines.extend(["", f"# -- {title}"])


def at(x, z, y=Y):
    return f"[I;{x},{y},{z}]"


def place(x, z, side="up"):
    return f'{{at:{at(x, z)},side:"{side}"}}'


def slip(kind, **fields):
    chore = ",".join([f'kind:"{kind}"', 'world:"minecraft:overworld"', *(f"{key}:{value}" for key, value in fields.items())])
    return f'"vailor_household:chore":{{{chore}}}'


def item(name, count=1, slot=None):
    return "{" + (f"Slot:{slot}b," if slot is not None else "") + f'id:"minecraft:{name}",count:{count}}}'


def yours(*elves, nooks=()):
    """Householder is whoever takes the picture, so that they are obeyed and may open the screens."""
    say(*(f"data modify entity 00000000-0000-0000-0000-{number:012x} owner set from entity @s UUID" for number in elves))
    say(*(f"data modify block {x} {Y} {z} owner set from entity @s UUID" for x, z in nooks))


def nook(number, x, z, *shelf, more=""):
    inside = ",".join(item(name, count, slot) for slot, (name, count) in enumerate(shelf))
    who = f",occupant:[I;0,0,0,{number}]" if number else ""
    say(f"setblock {x} {Y} {z} vailor_household:nook[facing=south]{{{OWNER}{who},Items:[{inside}]{more}}}")


def code(look):
    """Skin, eyes and cloth by their places in the lists of Looks. One number means a common elf with what goes with it."""
    skin, eyes, cloth, *hair = look if isinstance(look, tuple) else (look, look % 6, look % 6)
    return skin | eyes << 8 | cloth << 16 | (hair or [0])[0] << 24


def elf(number, look, name, x, z, y=Y, home=None, turned=0, still=True, food=1.0, rest=1.0, slips=(), more="", owned=True):
    lives = f",nook:{at(*home)},housed:1b" if home else ""
    has = ",".join('{id:"vailor_household:chore_slip",count:1,components:{%s}}' % one for one in slips)
    say(f'summon vailor_household:elf {x} {y} {z} {{UUID:[I;0,0,0,{number}],looks:{code(look)},CustomName:"{name}"{"," + OWNER if owned else ""}{lives},'
        f"food:{food}d,rest:{rest}d,Rotation:[{turned}f,0f],slips:[{has}]{',NoAI:1b' if still else ''}{more}}}")


lines.append("# Commands that set up Household's scenes for photographs, in the form ScreenshotTour runs them. Written by make_photo_commands.py.")
lines.append(f"# Flat world, ground level y={Y}. A test runs the yard at work as it is written here. Wait 20 ticks after each scene, and 300 at the yard.")

head("Ten elves, six of them here (camera: tp @s 703.5 -60 606.5 180 12, facing north; for a close one tp @s 701.5 -60.6 603.5 180 8)")
say("gamemode creative @s", "time set 1000", "weather clear", "tp @s 703.5 -60 608.5")
for i, name in enumerate(("Hob", "Marl", "Tansy", "Cobnut", "Bramble", "Dimity")):
    elf(910 + i, i, name, 701 + i, 602.5)
say("# The four palest (camera: tp @s 717 -60 606 180 12; for a close one tp @s 717 -60.6 603.8 180 8)")
for i, name in enumerate(("Sorrel", "Tallow", "Wick", "Fennel")):
    elf(940 + i, 6 + i, name, 715.5 + i, 602.5)
say("# Glad, so-so and sad, by the ears (camera: tp @s 711.5 -60 606 180 12)")
elf(916, 0, "Glad", 710.5, 602.5)
elf(917, 0, "Weary", 711.5, 602.5, food=0.45, rest=0.4)
elf(918, 0, "Sad", 712.5, 602.5, food=0.05, rest=0.1)
elf(919, 3, "Laden", 713.5, 602.5, more=',bag:[{slot:0,stack:{id:"minecraft:pumpkin",count:9}}]')

head("Nooks, one with a sleeper, one waiting (camera: tp @s 722.5 -60 606 180 20)")
say("tp @s 722.5 -60 608.5", f"fill 719 -60 600 726 -58 600 minecraft:spruce_planks", f"fill 719 -57 600 726 -57 602 minecraft:spruce_slab")
nook(920, 721, 601, ("bread", 6))
nook(0, 723, 601, ("mushroom_stew", 1))
say("setblock 725 -60 601 minecraft:lantern")
elf(920, 2, "Tansy", 721.5, 601.5, y=-59.875, home=(721, 601), more=",asleep:1b")

head("A yard at work (camera: tp @s 748.5 -54 622 180 35, facing north; wait 300 ticks. Later: any time before noon)")
say("time set 13500", "tp @s 748.5 -60 622.5")
say("fill 738 -60 599 758 -58 599 minecraft:spruce_planks", "fill 738 -57 599 758 -57 602 minecraft:spruce_slab")
for x in (739, 743, 753, 757):
    say(f"setblock {x} -58 600 minecraft:wall_torch[facing=south]")
nook(930, 744, 600, ("bread", 8))
nook(931, 748, 600, ("bread", 8))
nook(932, 752, 600, ("bread", 8))
say("fill 738 -61 607 743 -61 613 minecraft:farmland[moisture=7]", "fill 738 -60 607 743 -60 613 minecraft:wheat[age=7]")
say("setblock 746 -60 608 minecraft:barrel{Items:[%s]}" % ",".join([item("coal", 32, 0), item("raw_iron", 40, 1), item("birch_log", 12, 2)]))
say("setblock 749 -60 612 minecraft:furnace[facing=south]", "setblock 751 -60 612 minecraft:furnace[facing=south]")
say("setblock 750 -60 605 minecraft:crafting_table", "setblock 755 -60 608 minecraft:chest[facing=west]")
say("setblock 747 -60 615 minecraft:lantern", "setblock 753 -60 615 minecraft:lantern", "setblock 747 -60 604 minecraft:lantern", "setblock 737 -60 610 minecraft:lantern", "setblock 757 -60 611 minecraft:lantern")
BARN, STORE = place(746, 608), place(755, 608)
elf(930, 0, "Hob", 744.5, 603.5, home=(744, 600), still=False, slips=[slip("farm", field=f"{{first:{at(738, 607)},second:{at(743, 613)}}}", to=BARN)])
elf(931, 4, "Bramble", 748.5, 603.5, home=(748, 600), still=False,
    slips=[slip("tend", **{"from": f"[{BARN}]", "by": f"[{place(749, 612, 'south')},{place(751, 612, 'south')}]", "to": STORE, "filter": '{items:["minecraft:raw_iron"]}'})])
grids = {"bread": ["wheat"] * 3, "torch": ["coal", "", "", "stick"], "stick": ["oak_planks", "", "", "oak_planks"], "planks": ["birch_log"]}


def stock(what, keep, to=None):
    grid = ",".join(f'"minecraft:{square}"' if square else '""' for square in (grids[what] + [""] * 9)[:9])
    fields = {"by": f"[{place(750, 605)}]", "most": keep, "recipe": f"[{grid}]"}
    return slip("stock", **fields, **({"to": to} if to else {}))


elf(932, 2, "Tansy", 752.5, 603.5, home=(752, 600), still=False,
    slips=[slip("larder", **{"from": f"[{BARN}]", "to": place(752, 600, "south")}), stock("bread", 32, STORE), stock("torch", 32, STORE), stock("stick", 8), stock("planks", 4)])

head("A slip in the hand shows its places (camera: tp @s 748.5 -58 617.5 180 25, in the yard, with the interface shown. Using it opens its screen)")
say("tp @s 748.5 -58 617.5 180 25")
by = f"[{place(749, 612, 'south')},{place(751, 612, 'south')}]"
say("item replace entity @s weapon.mainhand with vailor_household:chore_slip[%s]" % slip("tend", **{"from": f"[{BARN}]", "by": by, "to": STORE, "filter": '{items:["minecraft:raw_iron"]}'}).replace('"vailor_household:chore":', "vailor_household:chore=", 1))

head("Following (camera: as the last command leaves it. Hob comes running: wait 15 ticks, or 60 to have him at your feet)")
say("time set 1000", "item replace entity @s weapon.mainhand with minecraft:air")
nook(960, 772, 600, ("bread", 6))
elf(960, 0, "Hob", 772.5, 603.5, home=(772, 600), still=False, more=",wish:1")
yours(960)
say("tp @s 777.5 -60 611.5 148 15")

head("Fetching (camera: as the last command leaves it. Then say in the chat, as the player: Marl, fetch me 10 torches. Wait 35 ticks: it has them in hand after about 27 and hands them over after about 46)")
say("time set 1000")
nook(961, 782, 600, ("bread", 6))
say("setblock 788 -60 604 minecraft:barrel{Items:[%s]}" % item("torch", 32, 0))
elf(961, 1, "Marl", 783.5, 603.5, home=(782, 600), still=False, slips=[slip("larder", **{"from": f"[{place(788, 604)}]", "to": place(782, 600, "south")})])
yours(961)
say("tp @s 782.5 -60 609.5 -140 15")

head("The screen of an elf (camera: as the last command leaves it. Wait 20 ticks and press the use key, with an empty hand)")
say("time set 1000", "item replace entity @s weapon.mainhand with minecraft:air")
nook(962, 797, 600, ("bread", 6))
elf(962, 2, "Tansy", 797.5, 603.5, home=(797, 600), still=False, slips=[stock("bread", 32), slip("farm", field=f"{{first:{at(790, 607)},second:{at(794, 611)}}}", to=place(788, 604))], more=",wish:2")
yours(962)
say("tp @s 797.5 -60 605.5 180 25")

head("Shackles, from the front and from the side (camera: as the last command leaves it)")
say("gamemode creative @s", "time set 6000", "weather clear", "item replace entity @s weapon.mainhand with minecraft:air")
elf(990, 8, "Hob", 842.5, 600.5)
elf(991, 8, "Marl", 844.0, 600.5, turned=90)
elf(992, 3, "Tansy", 845.5, 600.5, turned=-35)
say("tp @s 844 -60 603.4 180 18")

head("Shackles, close up (camera: as the last command leaves it)")
say("time set 6000", "fill 850 -60 600 853 -60 600 minecraft:spruce_planks", "fill 850 -59 600 853 -59 600 minecraft:spruce_slab")
elf(993, 8, "Hob", 851.4, 600.5, y=-58.5, turned=20)
elf(994, 3, "Tansy", 852.4, 600.5, y=-58.5, turned=-40)
say("tp @s 851.9 -60 602 180 5")

head("A house elf and a wild one (camera: as the last command leaves it. Left with shackles, right with its pack and none)")
say("time set 6000")
elf(995, 8, "Hob", 858.5, 600.5, turned=-15)
elf(996, 4, "Moth", 860.0, 600.5, turned=40, owned=False)
say("tp @s 859.2 -60 603 180 18")

head("Shackles in a frame (camera: as the last command leaves it)")
say("time set 6000", "fill 864 -60 600 866 -58 600 minecraft:spruce_planks")
say('summon minecraft:item_frame 865 -59 601 {block_pos:[I;865,-59,601],Facing:3b,Item:{id:"vailor_household:shackles",count:1}}')
say("tp @s 865.5 -60 602.6 180 8")

head("Shackles, walking (camera: as the last command leaves it. Six come by from the left, behind a barrier nobody sees: one is before the camera at any time from 22 to 32 ticks)")
say("time set 6000", "item replace entity @s weapon.mainhand with minecraft:air", "fill 838 -60 642 880 -59 642 minecraft:barrier")
for i, name in enumerate(("Hob", "Marl", "Tansy", "Yarrow", "Clover", "Moth")):
    elf(1012 + i, (8, 1, 3, 4, 2, 5)[i], name, round(850.9 + 2.2 * i, 1), 643.5, turned=90, still=False, more=",wish:1")
    yours(1012 + i)
say("tp @s 845.5 -60 640.2 -12 22")

head("A young elf with its parents (camera: as the last command leaves it. Wait 30 ticks)")
say("time set 1000", "item replace entity @s weapon.mainhand with minecraft:air")
nook(980, 771, 612, ("bread", 6))
nook(981, 775, 612, ("bread", 6))
elf(980, 8, "Tansy", 772.5, 615.5, home=(771, 612), still=False)
elf(981, 3, "Hob", 774.5, 615.5, home=(775, 612), still=False)
elf(982, 8, "Tob", 773.5, 616.5, home=(771, 612), still=False, more=",housed:0b,shackles:{},grows_in:40000,parents:[[I;0,0,0,980],[I;0,0,0,981]]")
yours(980, 981, 982, nooks=((771, 612), (775, 612)))
say("tp @s 773.5 -60 619.5 180 20")


def wild(number, look, name, x, z, heading=0.0, more="", **rest):
    """One of a band. Whoever takes the picture is in creative, and does not frighten them."""
    on = f',band:[I;0,0,0,970],band_start:{at(822, 606)},band_heading:{heading}d,band_leaves:999999999L'
    elf(number, look, name, x, z, owned=False, more=on + more, **rest)


head("A band on the way (camera: as the last command leaves it. They walk to the left: wait 25 ticks, and not more than 60)")
say("gamemode creative @s", "time set 1000", "weather clear", "tp @s 818.5 -60 612.5 180 12")
for i, name in enumerate(("Yarrow", "Bodkin", "Moth")):
    wild(970 + i, (8, 1, 4)[i], name, 822.5 + i * 1.5, 606.5 + i % 2, 3.1416, turned=90, still=False)

head("A camp at night (camera: as the last command leaves it. Two sit and one sleeps: wait 20 ticks)")
say("time set 15500", "setblock 822 -60 598 vailor_household:elf_fireplace[lit=true,facing=west]")
wild(973, 8, "Yarrow", 822.5, 596.8, still=True, more=",sitting:1b")
wild(974, 1, "Bodkin", 823.8, 599.3, turned=130, still=True, more=",sitting:1b")
wild(975, 4, "Moth", 821.2, 599.3, turned=-130, still=True, more=",asleep:1b")
say("tp @s 822.5 -60 602.5 180 22")

head("A cold fireplace, and the way they went (camera: as the last command leaves it; the stick points left)")
say("time set 1000", "setblock 832 -60 600 vailor_household:elf_fireplace[lit=false,facing=west]", "tp @s 832.5 -60 602.3 180 45")



def camp(first, x, z, looks=(8, 1, 4), fire=True):
    """Two sit by their fire and a third stands by."""
    if fire:
        say(f"setblock {x} {Y} {z} vailor_household:elf_fireplace[lit=true,facing=west]")
    wild(first, looks[0], "Yarrow", x + 1.9, z + .5, turned=90, y=Y, still=True, more=",sitting:1b")
    wild(first + 1, looks[1], "Bodkin", x - .9, z + .5, turned=-90, y=Y, still=True, more=",sitting:1b")
    wild(first + 2, looks[2], "Moth", x + .5, z - .9, y=Y, still=True)


def hollow(x, z, wide, deep, high, block):
    """A room in a block of stone, open towards the camera."""
    say(f"fill {x} {Y - 1} {z} {x + wide} {Y + high + 2} {z + deep} minecraft:{block}", f"fill {x + 2} {Y} {z + 2} {x + wide - 2} {Y + high} {z + deep} minecraft:air")


head("A band in a cave (camera: as the last command leaves it. Wait 20 ticks)")
say("gamemode creative @s", "time set 15500", "weather clear", "item replace entity @s weapon.mainhand with minecraft:air")
hollow(842, 660, 14, 12, 4, "deepslate")
say(*(f"setblock {x} {y} {z} minecraft:{block}" for x, y, z, block in (
    (845, Y, 662, "deepslate"), (844, Y, 662, "deepslate"), (844, Y, 663, "tuff"), (844, Y + 1, 662, "tuff"), (853, Y, 662, "deepslate_iron_ore"), (854, Y, 662, "deepslate"),
    (854, Y + 1, 662, "deepslate"), (851, Y + 2, 661, "deepslate_copper_ore"), (846, Y + 3, 662, "deepslate"), (852, Y + 4, 663, "tuff"), (850, Y + 4, 664, "pointed_dripstone[vertical_direction=down]"),
    (847, Y + 4, 665, "pointed_dripstone[vertical_direction=down]"), (854, Y, 666, "glow_lichen[down=true]"))))
camp(1000, 849, 665, ((21, 11, 15), (22, 11, 16), (23, 11, 15)))
say(f"tp @s 849.5 {Y} 671.2 180 18")

head("A band in the Nether (camera: as the last command leaves it. Wait 20 ticks)")
say("time set 15500")
hollow(842, 684, 14, 12, 5, "netherrack")
say(f"fill 844 {Y - 1} 686 854 {Y - 1} 696 minecraft:warped_nylium", f"fill 844 {Y - 1} 686 846 {Y - 1} 687 minecraft:lava", f"setblock 853 {Y} 687 minecraft:warped_fungus", f"setblock 852 {Y} 691 minecraft:warped_roots",
    f"setblock 846 {Y} 690 minecraft:nether_sprouts", f"fill 854 {Y} 686 854 {Y + 4} 686 minecraft:warped_stem", f"fill 852 {Y + 4} 686 854 {Y + 5} 688 minecraft:warped_wart_block", f"setblock 853 {Y + 4} 688 minecraft:shroomlight",
    f"setblock 847 {Y + 5} 688 minecraft:glowstone", f"setblock 848 {Y + 5} 688 minecraft:glowstone")
camp(1003, 849, 689)
say(f"tp @s 849.5 {Y} 695.2 180 18")

head("A band in a geode (camera: as the last command leaves it. Wait 20 ticks)")
say("time set 15500")
rounds = [(x, y, z) for x in range(-6, 7) for y in range(-6, 7) for z in range(-6, 7) if x * x + y * y + z * z < 42 and y > -4]
for x, y, z in rounds:
    far = (x * x + y * y + z * z) ** .5
    if z < 4 and far >= 3.6 or z < 4 and y == -3 or y == -3 and far >= 3.6:
        block = "calcite" if far >= 5.5 else "budding_amethyst" if (x + z) % 4 == 0 and y > -3 else "amethyst_block"
        say(f"setblock {849 + x} {Y + 2 + y} {714 + z} minecraft:{block}")
say(f"setblock 847 {Y} 712 minecraft:amethyst_cluster", f"setblock 851 {Y} 712 minecraft:large_amethyst_bud", f"setblock 846 {Y + 2} 714 minecraft:amethyst_cluster[facing=east]", f"setblock 852 {Y + 3} 714 minecraft:amethyst_cluster[facing=west]")
camp(1006, 849, 714, ((39, 17, 27), (40, 17, 28), (41, 17, 27)))
say(f"tp @s 849.5 {Y} 719.6 180 14")

head("A band on an End island (camera: as the last command leaves it. Wait 20 ticks)")
say("time set 18000")
say(*(f"fill {849 - half} {Y + y} {738 - half} {849 + half} {Y + y} {738 + half} minecraft:end_stone" for y, half in ((0, 1), (1, 2), (2, 4), (3, 6))))
say(f"setblock 845 {Y + 4} 734 minecraft:chorus_plant[down=true,up=true]", f"setblock 845 {Y + 5} 734 minecraft:chorus_plant[down=true,up=true,east=true]", f"setblock 846 {Y + 5} 734 minecraft:chorus_flower",
    f"setblock 845 {Y + 6} 734 minecraft:chorus_flower")
Y += 4
camp(1009, 849, 738)
say(f"tp @s 849.5 {Y - 1} 744.8 180 10")
Y -= 4


def grove(z, biome, ground, trunk, leaves):
    """A clearing with a few trunks behind it, open towards the camera."""
    say(f"fillbiome 838 {Y - 4} {z - 2} 862 {Y + 12} {z + 16} minecraft:{biome}", f"fill 840 {Y - 1} {z} 858 {Y - 1} {z + 13} minecraft:{ground}")
    for x, dz, high in ((842, 2, 6), (848, 0, 7), (855, 2, 6)):
        say(f"fill {x - 2} {Y + high - 2} {z + max(0, dz - 2)} {x + 3} {Y + high} {z + dz + 3} minecraft:{leaves[x % len(leaves)]}[persistent=true]")
        say(f"fill {x} {Y} {z + dz} {x + (trunk == 'pale_oak_log')} {Y + high - 1} {z + dz + (trunk == 'pale_oak_log')} minecraft:{trunk}")


def group(first, x, z, looks):
    """Five of them: three sit round their fire, one stands by and one sleeps."""
    say(f"setblock {x} {Y} {z} vailor_household:elf_fireplace[lit=true,facing=west]")
    places = ((1.9, .5, 90, ",sitting:1b"), (-.9, .5, -90, ",sitting:1b"), (.5, -.9, 0, ",sitting:1b"), (2.6, -1.2, 40, ""), (-1.8, -1, -60, ",asleep:1b"))
    for i, (dx, dz, turned, more) in enumerate(places):
        wild(first + i, looks[i], ("Yarrow", "Bodkin", "Moth", "Sorrel", "Clover")[i], x + dx, z + dz, turned=turned, y=Y, still=True, more=more)


head("A band in a Pale Garden (camera: as the last command leaves it. Wait 20 ticks)")
say("gamemode creative @s", "time set 13000", "weather clear", "item replace entity @s weapon.mainhand with minecraft:air")
grove(756, "pale_garden", "pale_moss_block", "pale_oak_log", ("pale_oak_leaves",))
say(*(f"setblock {x} {Y + y} {756 + z} minecraft:pale_hanging_moss[tip={tip}]" for x, y, z, tip in ((841, 3, 4, "false"), (841, 2, 4, "true"), (846, 4, 2, "true"), (851, 4, 3, "false"), (851, 3, 3, "true"), (857, 3, 4, "true"))),
    *(f"setblock {x} {Y} {756 + z} minecraft:pale_moss_carpet" for x, z in ((845, 4), (846, 4), (853, 5), (844, 8), (855, 8))), f"setblock 847 {Y} 760 minecraft:closed_eyeblossom", f"setblock 853 {Y} 759 minecraft:closed_eyeblossom")
group(1020, 849, 761, ((10, 6, 6), (12, 7, 8), (11, 6, 7), (13, 7, 6), (12, 6, 7)))
say(f"tp @s 849.5 {Y} 766.6 180 18")

head("A band in a Dappled Forest (camera: as the last command leaves it. Wait 20 ticks)")
say("time set 12300")
grove(780, "dappled_forest", "grass_block", "poplar_log", ("orange_poplar_leaves", "yellow_poplar_leaves", "red_poplar_leaves"))
say(*(f"setblock {x} {Y} {780 + z} minecraft:leaf_litter[segment_amount={many}]" for x, z, many in ((844, 5, 4), (846, 3, 2), (852, 4, 3), (854, 7, 4), (845, 8, 1), (853, 3, 4))),
    f"setblock 846 {Y} 783 minecraft:red_shrub", f"setblock 853 {Y} 783 minecraft:red_shrub", f"setblock 844 {Y} 784 minecraft:brown_mushroom")
group(1025, 849, 785, ((14, 8, 9), (15, 9, 10), (17, 9, 12), (16, 8, 11), (14, 9, 12)))
say(f"tp @s 849.5 {Y} 790.6 180 18")

head("Three kinds of elves (camera: as the last command leaves it. From the left a pale one, a common one and a dappled one. Wait 20 ticks)")
say("time set 6000")
wild(1030, (12, 6, 7), "Moth", 848.2, 806.5, y=Y, still=True)
wild(1031, 8, "Hob", 849.5, 806.5, y=Y, still=True)
wild(1032, (14, 8, 9), "Sorrel", 850.8, 806.5, y=Y, still=True)
say(f"tp @s 849.5 {Y} 809 180 16")



CAVES = ("stone", "deepslate", "dripstone", "lush", "sulfur", "ice", "sculk", "amethyst")
ROCK = {"stone": "stone", "deepslate": "deepslate", "dripstone": "dripstone_block", "lush": "moss_block", "sulfur": "sulfur", "ice": "packed_ice", "sculk": "sculk", "amethyst": "amethyst_block"}


def of_cave(cave, i):
    """The looks of the i-th of a cave, by their places in the lists of Looks."""
    which = CAVES.index(cave)
    return 18 + 3 * which + i % 3, 10 + which, 13 + 2 * which + i % 2, (which + 1 + i) % 9 if i % 2 else 0


for part, four in enumerate((CAVES[:4], CAVES[4:])):
    z = 830 + 20 * part
    head(f"Cave elves {part + 1} (camera: as the last command leaves it. From the left {', '.join(four)}. Wait 20 ticks)")
    say("gamemode creative @s", "time set 6000", "weather clear", "item replace entity @s weapon.mainhand with minecraft:air")
    for i, cave in enumerate(four):
        x = 845 + 2 * i
        say(f"fill {x} {Y - 1} {z - 2} {x + 1} {Y - 1} {z + 1} minecraft:{ROCK[cave]}", f"fill {x} {Y} {z - 2} {x + 1} {Y + 3} {z - 2} minecraft:{ROCK[cave]}")
        for j, (dx, dz, turned) in enumerate(((.5, .5, 0), (1.45, .5, 0), (1, -.5, 165))):
            wild(1100 + 12 * part + 3 * i + j, of_cave(cave, j), "Hob", x + dx, z + dz, turned=turned, y=Y, still=True)
    say(f"tp @s 849 {Y} {z + 3.6} 180 16")
    for i, cave in enumerate(four):
        head(f"Close to the elves of the {cave} caves (camera: as the last command leaves it, after the line of them. Wait 20 ticks)")
        say(f"tp @s {846 + 2 * i} {Y} {z + 2.6} 180 28")

DRESS = {
    "stone": ("andesite", ("3 0 2 cobblestone", "2 0 3 gravel", "12 0 2 coal_ore", "11 0 2 stone", "11 1 2 iron_ore")),
    "deepslate": ("tuff", ("3 0 2 deepslate_iron_ore", "2 0 3 tuff", "12 0 2 deepslate", "12 1 2 deepslate_gold_ore")),
    "dripstone": ("stone", ("4 4 3 pointed_dripstone[vertical_direction=down]", "10 4 4 pointed_dripstone[vertical_direction=down]", "3 0 3 pointed_dripstone", "11 0 3 pointed_dripstone", "12 0 4 pointed_dripstone", "3 0 2 dripstone_block", "3 1 2 pointed_dripstone")),
    "lush": ("clay", ("3 0 3 flowering_azalea", "11 0 3 azalea", "2 0 5 moss_carpet", "4 0 4 short_grass", "10 0 4 moss_carpet", "4 4 3 cave_vines[berries=true]", "10 4 3 cave_vines[berries=true]", "8 4 3 spore_blossom")),
    "sulfur": ("cinnabar", ("3 0 3 sulfur_spike", "11 0 3 sulfur_spike", "12 0 4 sulfur_spike", "3 0 2 cinnabar", "3 1 2 sulfur_spike")),
    "ice": ("calcite", ("3 0 2 blue_ice", "3 1 2 packed_ice", "11 0 3 snow[layers=3]", "12 0 3 snow[layers=5]", "3 0 4 snow[layers=2]")),
    "sculk": ("deepslate", ("3 0 3 sculk_sensor", "11 0 3 sculk_catalyst", "12 0 4 sculk_vein[down=true]", "3 0 2 sculk")),
    "amethyst": ("calcite", ("3 0 3 amethyst_cluster", "11 0 3 large_amethyst_bud", "12 0 4 amethyst_cluster", "4 0 3 medium_amethyst_bud", "3 0 2 budding_amethyst")),
}
for i, cave in enumerate(CAVES):
    z = 880 + 20 * i
    head(f"A band of the {cave} caves (camera: as the last command leaves it. Wait 20 ticks)")
    say("gamemode creative @s", "time set 15500", "weather clear", "item replace entity @s weapon.mainhand with minecraft:air")
    hollow(842, z, 14, 12, 4, ROCK[cave])
    other, things = DRESS[cave]
    say(f"fill 844 {Y + 1} {z + 1} 854 {Y + 1} {z + 1} minecraft:{other}", f"fill 846 {Y - 1} {z + 3} 848 {Y - 1} {z + 3} minecraft:{other}")
    for thing in things:
        x, y, dz, block = thing.split(" ", 3)
        say(f"setblock {842 + int(x)} {Y + int(y)} {z + int(dz)} minecraft:{block}")
    say(*(f"setblock {x} {Y + 3} {z + 7} minecraft:light[level=15]" for x in (846, 849, 852)), f"setblock 849 {Y + 1} {z + 9} minecraft:light[level=15]")
    group(1060 + 5 * i, 849, z + 5, tuple(of_cave(cave, one) for one in range(5)))
    say(f"tp @s 849.5 {Y} {z + 8.7} 180 22")

Path(__file__).with_name("photo-commands.txt").write_text("\n".join(lines) + "\n", encoding="utf8", newline="\n")

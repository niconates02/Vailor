M = "vailor_machina:"
CHAPTER = {"name": "Machina", "about": "Mills and machines", "order": 4, "needs": ["vailor_machina"], "icon": M+"large_gear"}
page("start", "Things that turn", """Hands, water, wind or fire turn a shaft. The shaft turns a machine. No machine here needs redstone.
*1.* Make [shafts](machina/shaft).
*2.* Make a [millstone](machina/millstone) and a [hand crank](machina/hand_crank).
*3.* Put the crank on top of the stone and [grind grain](machina/first_mill). Later let the wind do it.""")
page("shaft", "Shaft", """Carries turning from block to block, in a straight line. Place each one against the end of the last.""", recipe=M+"shaft")
page("millstone", "Millstone", """Grinds wheat into flour. Its shaft comes in from above, never from the side.""", recipe=M+"millstone")
page("hand_crank", "Hand crank", """Hold right-click on it to turn it. It makes you a little hungry. It is strong enough for one millstone.""", recipe=M+"hand_crank")
page("first_mill", "Your first mill", "", plan={"key": {"c": M+"hand_crank[facing=up]", "m": M+"millstone", "g": "minecraft:grass_block"},
  "steps": [[["", "", "ggg"], ["", " m", "ggg"], ["", "", "ggg"]], [["", "", ""], [" c", "", ""]]]},
  steps=["Put the millstone down. Right-click it with wheat to fill it.", "Set the crank on top and hold right-click. Take the flour with an empty hand."])
page("ask", "It does not turn?", """Right-click the block with an empty hand. It tells you:
*Nothing turns this:* a shaft is missing or points the wrong way.
*Too little strength:* too many machines. See [Strength](machina/strength).
*Jammed:* two drives push against each other, or the gears stand wrong. Take the last piece away.""")
page("gears", "Gears", """*Two small gears* side by side turn equally fast.
*A small gear at the corner of a large one* turns twice as fast, but with half the strength. The other way round, it is slow and strong.
Two large gears never fit together.""", items=[M+"small_gear", M+"large_gear"])
page("gear_plan", "Fast and slow", "", plan={"front": True, "key": {"c": M+"hand_crank[facing=south]", "L": M+"large_gear[axis=z]", "s": M+"small_gear[axis=z]"},
  "steps": [[["", " c", ""], ["", " L", ""]], [["", "", ""], ["  s", "", ""]]]},
  steps=["Put a crank on the front of a large gear. A shaft does as well.", "Put the small gear at its corner, not beside it. It turns twice as fast."])
page("small_gear", "Small gear", """One shaft gives two. They mesh side by side.""", recipe=M+"small_gear")
page("large_gear", "Large gear", """Meshes with a small gear that stands diagonally next to it, corner to corner.""", recipe=M+"large_gear")
page("corner_gearbox", "Corner gearbox", """Leads a shaft around a corner. Place it on the end of a shaft. The open side points to you: stand below it, and it leads down.""", recipe=M+"corner_gearbox")
page("clutch", "Clutch", """A shaft you can switch off. While it gets a redstone signal, all behind it stands still.""", recipe=M+"clutch")
page("strength", "Strength", """*What gives it:*
Hand crank 4, waterwheel 6, cinderwheel 16, a windmill 1 for each sail.
*What takes it:*
Millstone 4, bellows 4, sawmill 6, gristjaw 8, eight belts 1.
If it is too much, all stops, but nothing breaks. Idle machines take nothing.""")
page("water_wheel", "Waterwheel", """Three blocks wide: keep the eight blocks around it free. Flowing water must touch it. Still water does nothing.""", recipe=M+"water_wheel")
W = {str(i): f"minecraft:water[level={i}]" for i in range(5)}
page("water_mill", "A water mill", "", plan={"key": {"w": M+"water_wheel[axis=x]", "x": M+"shaft[axis=x]", "c": M+"corner_gearbox[bend=down_west]", "m": M+"millstone", "s": "minecraft:stone", "g": "minecraft:grass_block", **W},
  "steps": [[["", "", "g4g", "sssgg"], ["", "", "g3g", "sssgg"], ["", " wxx", "g2gg", "sssgg"], ["", "", "g1ggg", "sssgg"], ["", "", "g0ggg", "sssgg"]],
            [["", "", "", ""], ["", "", "", ""], ["", "    c", "    m", ""]]]},
  steps=["Hang the wheel over flowing water. Lead a shaft from its middle to the shore.", "Stand below its end, look up and add the gearbox. The millstone goes under it."])
page("mill_hub", "Mill hub", """The middle of a windmill. Its shaft leaves at the back. In front it needs open sky. High places have more wind, and so has a storm.""", recipe=M+"mill_hub")
page("sail", "Sails", """The easy windmill. Set two or four arms on the edges of the hub, all of the same length: 2 to 8 sails. It starts by itself.""", recipe=M+"sail")
page("sail_mill", "A small windmill", "", plan={"front": True, "key": {"s": M+"sail[axis=z,upright=true]", "z": M+"sail[axis=z,upright=false]", "h": M+"mill_hub[facing=south]", "g": "minecraft:grass_block", "c": "minecraft:cobblestone", "o": "minecraft:stripped_oak_log", "r": "minecraft:spruce_planks", "R": "minecraft:spruce_slab"},
  "steps": [[['', '   s', '   s', '   s', '   h', '   s', '   s', '   s', 'ggggggg'], ['', '  rrr', '  ooo', '  ooo', '  ooo', '  ooo', '  ccc', '  ccc', 'ggggggg'], ['   R', '  rrr', '  ooo', '  ooo', '  ooo', '  ooo', '  ccc', '  ccc', 'ggggggg'], ['', '  rrr', '  ooo', '  ooo', '  ooo', '  ooo', '  ccc', '  ccc', 'ggggggg']], [['', '', '', '', 'zzz zzz', '', '', '', '']]]},
  steps=["Set the hub high on a wall, with open sky before it. Add two arms.", "Better: four arms. Twelve sails give a strength of 12, enough for three millstones."])
page("own_windmill", "Your own windmill", "", plan={"front": True, "key": {"p": "minecraft:spruce_planks", "w": "minecraft:white_wool", "h": M+"mill_hub[facing=south]", "g": "minecraft:grass_block", "c": "minecraft:cobblestone", "o": "minecraft:stripped_oak_log", "r": "minecraft:spruce_planks", "R": "minecraft:spruce_slab"},
  "steps": [[['', '', '', '', '', '    h', '', '', '', '', 'ggggggggg'], ['', '   rrr', '   ooo', '   ooo', '   ooo', '   ooo', '   ooo', '   ooo', '   ccc', '   ccc', 'ggggggggg'], ['    R', '   rrr', '   ooo', '   ooo', '   ooo', '   ooo', '   ooo', '   ooo', '   ccc', '   ccc', 'ggggggggg'], ['', '   rrr', '   ooo', '   ooo', '   ooo', '   ooo', '   ooo', '   ooo', '   ccc', '   ccc', 'ggggggggg']], [['', '    p', '    p', '    p', '    p', 'pppp pppp', '    p', '    p', '    p', '    p', '']], [['', '     w', '     w', '     w', 'wwww w', '', '   w wwww', '   w', '   w', '   w', '']]]},
  steps=["Build a tower. Set the hub on its front, at least five blocks up.", "Build even arms of any wood on the hub, at most 12 long.", "Add wool. Right-click the hub with an empty hand: it turns. Again: it stops."])
page("own_rules", "If it will not turn", """The hub tells you what is wrong and shows the block in red. Mostly:
Two arms must stand opposite each other. Or build four.
Each arm needs wool.
Opposite arms need nearly the same number of blocks.
The arms touch the house or the ground. Keep the whole circle free.""")
page("sawmill", "Sawmill", """One log gives six planks. Crouch and right-click with an empty hand to choose slabs, stairs or sticks. The shaft goes in at the side.""", recipe=M+"sawmill")
page("belt", "Belts", """Lay them in a row and run one shaft across one of them. They carry items from chest to machine to chest, and you too.""", recipe=M+"belt")
page("mill_line", "A mill line", """*1.* Put a chest with wheat at the start of a belt.
*2.* End the belt at the millstone.
*3.* Lead a second belt from the stone to another chest.
*4.* Turn all three from one windmill.""", items=["minecraft:chest", M+"belt", M+"millstone"])
page("bellows", "Bellows", """Point it at a furnace that burns. The furnace works up to three times as fast and burns its fuel faster too.""", recipe=M+"bellows")
page("cinderwheel", "Cinderwheel", """An engine that burns coal or wood. Strength 16, anywhere. Redstone lets it rest. It is loud.""", recipe=M+"cinderwheel")
page("gristjaw", "Gristjaw", """Grinds raw ore into twice as much scree. Smelt the scree: two ingots from one ore. It is the loudest machine of all.""", recipe=M+"gristjaw")
page("gremlins", "Gremlins", """Wild ones jam a running machine or steal from it. Hit one, and it drops what it took and runs.
They live in mountains, badlands, snow, swamps, pale gardens and the Nether.""", creature=M+"gremlin")
page("gremlin_work", "A gremlin helps", """A *small gear* wins one over.
It lives at the nearest machine. It feeds machines from chests nearby, empties them and frees jammed ones.
*Empty hand:* it comes along, or works here.
Another gear heals it.""", items=[M+"small_gear", "minecraft:chest"])
page("windlass", "Windlass", """Hang it over a gate or platform. Its shaft lifts what is below, up to 64 blocks of one kind. Redstone lowers it.""", recipe=M+"windlass")
page("rope", "Rope", """Ties different blocks into one load for the windlass. Right-click two opposite corners. Crouch to untie.""", recipe=M+"rope")
page("noise", "Machines are loud", """You can hear them from far off, and so can others:
Millstone and bellows 16 blocks, windlass 20, sawmill 24, cinderwheel 32, gristjaw 56.
@vailor_dread At night the noise draws something to your house. See [Signs](dread/signs).
Put loud machines away from your bed, or stop them with a [clutch](machina/clutch) before dark.""")

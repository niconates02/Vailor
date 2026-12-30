M = "vailor_machina:"
CHAPTER = {"name": "Metallurgy", "about": "Ores and alloys", "order": 5, "needs": ["vailor_machina"], "icon": M+"bronze_ingot"}
page("start", "Better metals", """Mix metals, and each mixture is good at one thing.
*1.* Dig for [new ores](metallurgy/ores).
*2.* Build a [crucible](metallurgy/crucible) and set it over a fire.
*3.* Melt three copper and one tin: [bronze](metallurgy/bronze).
*4.* Craft tools and armor from it as you always do.""")
page("ores", "New ores", """*Tin:* near the surface, most of all in hills and mountains. A stone pickaxe is enough.
*Nickel:* deep, in small veins.
*Silver:* deep, more of it under cold lands.
Nickel and silver need an iron pickaxe.""", items=[M+"tin_ore", M+"nickel_ore", M+"silver_ore"])
page("crucible", "Crucible", """A pot that melts metal. Set it on a campfire, or put the fire beside it. It holds nine ingots.""", recipe=M+"crucible")
page("crucible_plan", "Setting it up", "", plan={"key": {"f": "minecraft:campfire[lit=true]", "c": M+"crucible[stand=true]", "g": "minecraft:grass_block"},
  "steps": [[["", "", "ggg"], ["", " f", "ggg"], ["", "", "ggg"]], [["", "", ""], [" c", "", ""]]]},
  steps=["Light a campfire.", "Set the crucible on top. It stands on legs. Throw the metals in."])
page("melting", "Melting", """Look in: the pieces sink into the melt.
*Empty hand:* tells you what is in it and what is missing. When it is ready, you take the ingots.
*Crouch, empty hand:* takes everything out again.
*Hopper:* one above fills it, one below empties it. Then put the fire at its side.""")
page("alloys", "The mixtures", """Always three to one:
*Bronze:* copper, tin.
*Rose gold:* gold, copper.
*Sterling silver:* silver, copper.
*Red copper:* copper, redstone.
*Blue gold:* gold, lapis.
*Silicon iron:* iron, quartz.
*Emerald silver:* silver, emerald.""")
page("netherite", "With netherite", """Three to one as well:
*Netherite bronze:* bronze, netherite.
*Netherite silver:* sterling silver, netherite.
*Gilded netherite:* netherite, gold.
One netherite makes four ingots of the first two. They do not burn in lava.""", items=[M+"netherite_bronze_ingot", M+"netherite_silver_ingot", M+"gilded_netherite_ingot"])
page("muddled", "A wrong mixture", """It becomes Muddled Metal, but nothing is lost.
*Melt it again* and add what is missing.
*Or* use the lump on a cauldron of water: it cracks into its parts.""", items=[M+"muddled_metal", "minecraft:cauldron"])
page("heat", "More heat", """[Bellows](machina/bellows) make the fire hotter. Point them at the crucible.
*Silicon iron:* one.
*Netherite bronze and silver, and all steels:* two.
*Gilded netherite:* two, and a soul campfire.""", items=["minecraft:campfire", "minecraft:soul_campfire", M+"bellows"])
page("bronze", "Bronze", """Between stone and iron, but it lasts longer than iron. A good first metal: you need no iron for it.""", recipe=M+"bronze_pickaxe")
page("rose_gold", "Rose gold", """Digs fast, takes enchantments well and lasts much longer than gold. Piglins leave you alone while you wear it.""", items=[M+"rose_gold_pickaxe", M+"rose_gold_helmet", M+"rose_gold_chestplate"])
page("sterling_silver", "Sterling silver", """Its weapons hurt the undead more. Its armor shortens Wither and Poison, more with each piece.""", items=[M+"sterling_silver_sword", M+"sterling_silver_spear", M+"sterling_silver_chestplate"])
page("red_copper", "Red copper", """Its tools dig faster the longer you dig. Stop for two seconds, and they start slow again.""", items=[M+"red_copper_pickaxe", M+"red_copper_shovel", M+"red_copper_axe"])
page("blue_gold", "Blue gold", """Takes enchantments best of all. Monsters slain with it give more experience.""", items=[M+"blue_gold_sword", M+"blue_gold_helmet", M+"blue_gold_chestplate"])
page("silicon_iron", "Silicon iron", """Springy. Its tools last nearly three times as long as iron ones. Its boots soften falls.""", items=[M+"silicon_iron_pickaxe", M+"silicon_iron_boots"])
page("emerald_silver", "Emerald silver", """Brings luck: one time in four, an ore or a creature drops one more.""", items=[M+"emerald_silver_pickaxe", M+"emerald_silver_sword"])
page("netherite_gear", "Netherite gear", """*Netherite bronze:* the longest lasting tools.
*Netherite silver:* the bane of the undead and of Nether creatures.
*Gilded netherite:* takes enchantments like gold.
Plain netherite is still the best all round.""", items=[M+"netherite_bronze_pickaxe", M+"netherite_silver_sword", M+"gilded_netherite_chestplate"])
page("trims", "Armor trims", """All mixtures color armor trims. Use an ingot with a trim template at the smithing table.""", items=["minecraft:smithing_table", "minecraft:coast_armor_trim_smithing_template", M+"blue_gold_ingot"])
page("bloomery", "Bloomery", """A brick furnace two blocks high. It gives a little more metal than a furnace, and slag.""", recipe=M+"bloomery")
page("bloomery_use", "Firing it", """*1.* Put in one charcoal, then two raw ore of one kind. Repeat up to four times. Coal will not do.
*2.* Light it with flint and steel.
*3.* Take metal and slag with an empty hand, or with a hopper below.
Bellows make it twice as fast.""", items=["minecraft:charcoal", "minecraft:raw_iron", "minecraft:flint_and_steel"])
page("slag", "Slag", """What is left of the stone. Make bricks, stairs, slabs, walls or gravel for paths from it.""", items=[M+"slag", M+"slag_bricks", M+"slag_brick_stairs", M+"slag_gravel"])
page("steel", "Making steel", """Better than iron. It takes three steps:
*1.* Build a [blast tower](metallurgy/tower). It turns iron into pig iron.
*2.* Blow air through the pig iron in a [converter](metallurgy/converter).
*3.* Pour it out in time, and it is steel.""", items=["minecraft:raw_iron", M+"pig_iron_ingot", M+"steel_ingot"])
page("tower", "Blast tower", "", plan={"key": {"b": "minecraft:bricks", "H": M+"tower_hearth[facing=south]", "M": M+"tower_mouth"},
  "steps": [[["", "", "", "", "bbb"], ["", "", "", "", "b b"], ["", "", "", "", "bHb"]],
            [["", "bbb", "bbb", "bbb", ""], ["", "b b", "b b", "b b", ""], ["", "bbb", "bbb", "bbb", ""]],
            [["bbb", "", "", "", ""], ["bMb", "", "", "", ""], ["bbb", "", "", "", ""]]]},
  steps=["Lay a ring of bricks with the hearth in front.", "Build it up, hollow inside. Up to nine high: taller ones save fuel.", "Close the top around the mouth. The hearth tells you what is wrong."])
page("tower_use", "Running the tower", """*1.* Put bellows against the lowest bricks and turn them.
*2.* Throw iron and charcoal or coal into the mouth.
*3.* Light the hearth with flint and steel.
*4.* Take pig iron and slag from the hearth, or put a hopper below it.""", items=["minecraft:raw_iron", "minecraft:charcoal", "minecraft:flint_and_steel", M+"bellows"])
page("coke_oven", "Coke oven", """An oven two blocks high that bakes coal into coke. Put coal in, light it, and take the coke with an empty hand. It needs no other fuel.""", recipe=M+"coke_oven")
page("coke", "Coke", """Burns twice as long as coal, and smelts twice as much in the [blast tower](metallurgy/tower_use).
Melt one with three steel: *carbon steel*, the hardest without diamond.""", items=[M+"coke", M+"steel_ingot", M+"carbon_steel_ingot"])
page("limestone", "Limestone", """Throw calcite or dripstone blocks into the tower too. Raw iron then gives a quarter more. One block is enough for eight.""", items=["minecraft:calcite", "minecraft:dripstone_block", "minecraft:raw_iron"])
page("scrap", "Old gear", """Throw worn tools and armor into a [crucible](metallurgy/crucible), or feed them in with a hopper. You get a third of their metal back. Enchanted gear stays out.""", items=["minecraft:iron_pickaxe", M+"steel_chestplate", M+"crucible"])
page("tower_parts", "Hearth", """The foot of the tower. Its [mouth](metallurgy/tower_mouth) goes on top. All kinds of bricks will do.""", recipe=M+"tower_hearth")
page("tower_mouth", "Mouth", """The top of the tower. A hopper above it feeds it.""", recipe=M+"tower_mouth")
page("converter", "Converter", """A vessel two blocks high. Put pig iron in and point turning bellows at it. Turn its shaft, and it tips over and pours.""", recipe=M+"converter")
page("converter_use", "The right moment", """Watch the color, or ask with an empty hand.
*Too early:* still pig iron.
*In time:* steel, after about 20 seconds.
*Too late:* plain iron.
A comparator gives 10 for steel. With a [clutch](machina/clutch) it can pour by itself.""", items=[M+"converter", "minecraft:comparator", M+"clutch"])
page("steel_gear", "Four steels", """*Steel:* between iron and diamond.
*Carbon steel:* three steel, one coke. Harder.
*Diamond steel:* three steel, one diamond. Mines what diamond mines.
*Netherite steel:* three steel, one netherite. Does not burn.""", items=[M+"steel_pickaxe", M+"carbon_steel_pickaxe", M+"diamond_steel_pickaxe", M+"netherite_steel_pickaxe"])
page("trip_hammer", "Trip hammer", """Two blocks high. Beats ingots into plates, and raw metal into nuggets without fire. A hand crank can drive it.""", recipe=M+"trip_hammer")
page("rolling_mill", "Rolling mill", """Two blocks high. Makes plates three times as fast. It needs strength 8.""", recipe=M+"rolling_mill")
page("plates", "Plates", """Craft a helmet, chestplate or leggings from plates, and you need one less than of ingots.""", items=[M+"iron_plate", M+"bronze_plate", M+"steel_plate"])
page("drawing_bench", "Drawing bench", """Two blocks high. Pulls an iron or copper ingot into three wires. A hand crank can drive it.""", recipe=M+"drawing_bench")
page("wire", "Wire", """*Three in a column:* two chains.
*Two rows of three:* eight bars.
*Iron wire in the shape of armor:* chainmail.""", items=[M+"iron_wire", M+"copper_wire", "minecraft:iron_chain", "minecraft:chainmail_chestplate"])
page("lathe", "Lathe", """Two blocks high. Turns round things. A hand crank can drive it. [What it makes](metallurgy/lathe_use)""", recipe=M+"lathe")
page("lathe_use", "Turning", """*Crouch with an empty hand* to choose what comes next.
*A log:* four shafts, twelve sticks or eight bowls.
*Quartz or purpur:* two pillars.
*Copper block:* four lightning rods.""", items=[M+"shaft", "minecraft:stick", "minecraft:lightning_rod"])
page("stamping_press", "Stamping press", """Two blocks high. Stamps things from plates. It needs strength 8. [What it makes](metallurgy/press_use)""", recipe=M+"stamping_press")
page("press_use", "Stamping", """*Crouch with an empty hand* to choose what comes next.
*Iron plate:* four small gears, two large ones, a door, a trapdoor or a pressure plate.
*Steel plate:* twice as many gears.
*Copper and gold* work too.""", items=[M+"iron_plate", M+"small_gear", M+"large_gear"])
page("plating_bath", "Plating bath", """Coats finished gear with a thin rim of metal. Set it over a fire. [How to plate](metallurgy/plating)""", recipe=M+"plating_bath")
page("plating", "Plating", """*1.* Put tin, nickel, silver or gold ingots in.
*2.* Hang a tool, weapon or piece of armor in it. It costs one ingot.
*3.* Wait five seconds and take it with an empty hand.
Trims and enchantments stay. A new coat replaces the old one. [What each does](metallurgy/coats)""")
page("coats", "Four coats", """*Tin:* wears a quarter slower.
*Nickel:* tools hit harder, armor is tougher.
*Silver:* hurts the undead more. Worn, it shortens Wither and Poison.
*Gold:* takes enchantments better. Worn, it calms piglins.""", items=[M+"tin_ingot", M+"nickel_ingot", M+"silver_ingot", "minecraft:gold_ingot"])
page("wash_trough", "Wash trough", """Set it beside or under running water and put scree in. Now and then a nugget of another metal turns up.""", recipe=M+"wash_trough")
page("more_metal", "More from one ore", """*1.* Grind raw ore in the [gristjaw](machina/gristjaw): two scree.
*2.* Wash the scree.
*3.* Roast it on a campfire or in a smoker.
*4.* Smelt it.
Each step gives a little more, and you can skip any. All of them: nearly three ingots from one ore.""", items=[M+"iron_scree", M+"wash_trough", "minecraft:campfire"])

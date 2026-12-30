CHAPTER = {"name": "Together", "about": "All mods as one", "order": 10, "needs": [], "icon": "minecraft:cake"}
page("start", "Better together", """What you make in one chapter helps you in another.
*1.* Choose one chain. Each of the next pages is one.
*2.* Do the first step only. The blue words lead to it.
*3.* When it works, do the next step. There is no hurry.""")
page("bread", "From wind to bread", """*1.* [Grow](harvest/growing) or find wheat.
*2.* Grind it in a [mill](machina/first_mill): one wheat gives two flour, four times as much as by hand.
*3.* Make [dough](harvest/dough) from two flour and a bucket of water.
*4.* Bake it in the [clay oven](harvest/clay_oven).""", needs=["vailor_harvest", "vailor_machina"])
page("cheese", "From bee to elf", """*1.* A bee visits a [moobloom](encore/moobloom).
*2.* A bucket gives [golden milk](encore/golden_milk).
*3.* Two buckets and a [salt](harvest/salt) make two golden cheeses in the [hearthpot](harvest/hearthpot).
*4.* Give one to each of two house elves. Soon there is a [young one](household/young).""", needs=["vailor_encore", "vailor_harvest", "vailor_household"])
page("elf_mill", "Elves at the mill", """An elf keeps your mill going.
*1.* Build a [windmill](machina/sail_mill) with a millstone.
*2.* Write a [slip](household/tend): first the wheat chest, then the millstone, then a chest for the flour.
*3.* A second elf can [farm](household/farm) the wheat.""", needs=["vailor_machina", "vailor_household"])
page("elf_kitchen", "Elves in the kitchen", """An elf can fill your [clay oven](harvest/clay_oven) as it does a furnace. Write a [slip](household/tend) for it.
Put good dishes on the shelf of its [nook](household/nook). An elf that eats well works faster.""", needs=["vailor_harvest", "vailor_household"])
page("quiet_mill", "The quiet mill", """Machines are heard far away, and at night something listens.
*1.* Build the mill away from your bedroom.
*2.* Put a [clutch](machina/clutch) in the shaft and a lever beside it.
*3.* Pull the lever in the evening. Then [nothing](dread/start) hears it.""", needs=["vailor_machina", "vailor_dread"])
page("brave_supper", "A brave supper", """Keep two or three comforting dishes for the night, such as pancakes or [dandelion tea](harvest/calm_food). Each takes away a quarter of the greatest fear.
[Rock salt](harvest/salt) also makes [hearth salt](dread/salt).""", needs=["vailor_harvest", "vailor_dread"])
page("pets_night", "Silent animals", """If all animals fall silent at once, go inside. They notice it before you do.
Count your animals in the evening. Count them again in the morning.""", needs=["vailor_wilds", "vailor_dread"])

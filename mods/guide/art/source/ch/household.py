H = "vailor_household:"
CHAPTER = {"name": "Household", "about": "House elves", "order": 7, "needs": ["vailor_household"], "icon": H+"nook"}
page("start", "House elves", """Small people who carry, cook, craft and farm for you. First you must find a wild one.
*1.* Make [shackles](household/shackles) and carry them with you.
*2.* Look for [wild elves](household/finding). Try a Pale Garden first.
*3.* [Creep up](household/catching) and put the shackles on one. Then give it a [nook](household/nook).""")
page("finding", "Finding wild elves", """Look in a *Pale Garden* first. Nowhere are there more elves. Next best are the *Dappled Forest* and the *End*, far from the dragon.
Anywhere else they are very rare: on the surface, in caves, in amethyst geodes and in the Nether.
They stay three to five days after you first come near.""")
page("elf_signs", "Signs of elves", """They walk by day, in groups of three to nine, in pairs or alone.
At night a group sits at a tiny fire. Listen for soft music.
A cold little fire is a good sign too: its stick points the way they went.
A lone elf has no fire and plays no music. It is the shyest.""")
page("elf_kinds", "Kinds of elves", """*Pale elves* live in the Pale Garden. They have moss on their heads.
*Dappled elves* live in the Dappled Forest. They wear leaves.
*Cave elves* go in rags. [See them all](household/cave_elves).
All others are common elves. All do the same work. Falls never hurt them.
Two of one kind have a young one of that kind.""")
page("cave_elves", "Cave elves", """All wear rags. Some have hair.
*Stone:* freckles
*Deepslate:* dark bands
*Dripstone:* streaks
*Lush:* green spots
*Sulfur:* yellow crusts
*Geode:* purple spots
*Ice:* blue hands. Never freeze.
*Deep dark:* dark veins. Walk silently.""")
page("catching", "Catching one", """*1.* Crouch all the way. If you walk or run, they step away through the air.
*2.* Best is late at night, when they sleep.
*3.* Right-click a grown one with the shackles. It works every time. The others flee.
A wild elf that you have fed lets you walk up to it.""")
page("shackles", "Shackles", """With these on, a wild elf is your house elf. It follows you home.""", recipe=H+"shackles")
page("nook", "Nook", """An elf's bed. Set it up near your elf, and it moves in. It wants a roof, light and free space in front.""", recipe=H+"nook")
page("food", "Food and mood", """Put meals on the shelf of the nook: right-click it with food. Five kinds fit.
A new elf is slow and sullen. Good meals, sleep and a good nook make it quick. A hungry one is slow. It never runs away and never starves.
Right-click it to see how it is, what it carries and what troubles it.""")
page("slip", "Chore slip", """One slip is one job. Show it the places, then right-click your elf with it.""", recipe=H+"chore_slip")
page("carry", "Job: carry", """*1.* Right-click a chest with the slip. The elf takes from there.
*2.* Right-click another chest. The elf brings it there.
*3.* Give the slip to the elf.
Right-click into the air to open the slip. There you choose which things, and how many.""", items=[H+"chore_slip", "minecraft:chest"])
page("tend", "Job: tend", """The elf keeps a furnace going.
*1.* Click the chest with ore or raw food.
*2.* Click up to eight furnaces.
*3.* Give the slip to the elf.
Coal must be in that chest.
@vailor_machina It works with [machines](machina/start) too.""", items=[H+"chore_slip", "minecraft:furnace"])
page("farm", "Job: farm", """The elf brings in what is ripe and plants it again.
*1.* Click one corner of the field with the slip.
*2.* Click the other corner. 32 by 32 is the most.
*3.* Click a chest for the harvest.
*4.* Give the slip to the elf.""", items=[H+"chore_slip", "minecraft:wheat"])
page("stock", "Job: keep in stock", """The elf crafts something whenever it runs low.
*1.* Click a crafting table with the slip.
*2.* Click the chest for the things.
*3.* Right-click into the air. Set the recipe and how many.
*4.* Give the slip to the elf.""", items=[H+"chore_slip", "minecraft:crafting_table"])
page("larder", "Larder", """Tells an elf which chests it may use for all its jobs, such as coal and wood.
*1.* Click its nook with a slip.
*2.* Click the chests, up to twelve.
*3.* Give the slip to the elf.""", items=[H+"chore_slip", "minecraft:barrel"])
page("limits", "Why does it wait?", """Come close: it tells you what is wrong. Mostly it is this:
A place is more than 32 blocks from its nook.
A chest is full, or empty.
There is no fuel.
It has six slips already. That is the most.
Elves work at night and nap around noon.""")
page("orders", "Take it along", """Right-click your elf: *Come*, *Stay* or *Work*. It carries things for you. Stay close to it, and it comes through portals too. If it cannot, you are told where it waits.
Or say it in the chat, with its name: Hob, come. Hob, stay. Hob, go home.
At home it fetches: Hob, bring me 10 torches.""")
page("young", "Young elves", """Two house elves can have a young one.
*1.* Both need a nook, good food and a good mood.
*2.* Give each a [golden cheese](encore/golden_milk).
*3.* After two days the young one is grown. More cheese makes it quicker. Then it needs shackles and a nook.""", items=["vailor_harvest:golden_cheese"], needs=["vailor_harvest", "vailor_encore"])
page("lantern", "Lanterns", """Right-click an elf with a lantern. It carries it wherever it goes, also at work, and lights up the dark. Any kind will do.
Another lantern swaps them. To take it back, open its screen and empty the slot with the lantern.
Wild elves take one too, and trust you for it.""", items=["minecraft:lantern", "minecraft:soul_lantern"])
page("free", "Setting one free", """Crouch and right-click your elf with an empty hand. It asks if you mean it. Click *Take them off*.
You get back the shackles and all it carried for you. Then it goes back to the wild.""", items=[H+"shackles"])

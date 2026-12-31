G = "vailor_stonewake:"
CHAPTER = {"name": "Golems Galore", "about": "Golems to build", "order": 8, "needs": ["vailor_stonewake"], "icon": "minecraft:carved_pumpkin"}
page("start", "Golems", """Five golems work for you, and you build them yourself. A sixth one is your enemy.
*1.* Use shears on a pumpkin. Now it has a face.
*2.* Beside your field, [build](stonewake/build) a [hay golem](stonewake/hay_golem).
*3.* Put a chest there. The golem starts to work by itself.""")
page("build", "Building a golem", "", plan={"key": {"h": "minecraft:hay_block", "p": "minecraft:carved_pumpkin[facing=south]", "g": "minecraft:grass_block"},
  "steps": [[["", "", "", "ggg"], ["", "", " h", "ggg"], ["", "", "", "ggg"]], [["", "", "", ""], ["", " p", "", ""]]]},
  steps=["Set down one hay bale or clay block. Others need two, stacked. See [Which block?](stonewake/blocks)", "Set the carved pumpkin on top, and it comes to life. Always place it last."])
page("blocks", "Which block?", """A carved pumpkin goes on top.
*One hay bale:* [hay golem](stonewake/hay_golem).
*One clay:* [clay golem](stonewake/clay_golem).
*Two mossy cobble:* [mossy golem](stonewake/mossy_golem).
*Two amethyst:* [amethyst golem](stonewake/amethyst_golem).
*Obsidian:* [obsidian golem](stonewake/obsidian_golem), in [three sizes](stonewake/obsidian_sizes).""", items=["minecraft:hay_block", "minecraft:clay", "minecraft:mossy_cobblestone", "minecraft:amethyst_block", "minecraft:obsidian", "minecraft:carved_pumpkin"])
page("orders", "Golem orders", """Right-click it with an empty hand. Each click gives the next order:
*Rest:* it stands still.
*Follow:* it goes with you, through portals too. If it cannot, you are told where it waits.
*Work:* where it stands is its home now.
A new golem works at once, one of obsidian follows you. It obeys only whoever built it.""")
page("mending", "Mending a golem", """Hold what it is made of and right-click it. Five pieces make it whole.
*Hay:* wheat.
*Clay:* clay balls.
*Mossy:* moss or vines.
*Amethyst:* amethyst shards.
*Obsidian:* obsidian. A small one needs two blocks, the next four, a great one eight.""", items=["minecraft:wheat", "minecraft:clay_ball", "minecraft:moss_block", "minecraft:vine", "minecraft:amethyst_shard", "minecraft:obsidian"])
page("never", "What they never do", """Your golems never hit people, villagers, pets or other golems.
They never go through a portal alone.
They never work far from home. To move one, let it *follow* you. At the new place click until it *works* again.
A golem that dies is gone. It leaves only a little of what it was made of.""")
page("hay_golem", "Hay golem", """Your farmer. It cuts what is ripe, plants it again and puts the harvest into a chest or barrel. It works by day and rests at night.""", creature=G+"hay_golem")
page("hay_field", "A field for it", """Build it in the field, near a chest. It works 16 blocks around, and picks fruit and sugar cane too.
*Seeds* in the chest: it sows empty farmland, to match the row.
*Bone meal* helps slow plants.
Is its back full? Then no chest has room.""", items=["minecraft:chest", "minecraft:bone_meal", "minecraft:wheat_seeds"])
page("hay_danger", "Keep it safe", """A hay golem cannot fight. Zombies and raiders hunt it, as they hunt iron golems.
*1.* Put a fence around the field.
*2.* Light it well.
*3.* Build a [clay golem](stonewake/clay_golem) beside it. That one hits whoever comes for it.""")
page("clay_golem", "Clay golem", """Your guard and herdsman. At work it protects villagers and hay golems. When it follows you, it protects you. It also leads [animals](stonewake/leads).""", creature=G+"clay_golem")
page("leads", "Animals on a lead", """Right-click it with up to four leads, or put them in a chest nearby.
*At work* it brings strays home and shuts the gate.
*Told to follow*, it takes animals near its home along.
Crouch-click it with an empty hand to take them.""", items=["minecraft:lead", "minecraft:chest"])
page("clay_guard", "How it guards", """It goes for monsters that are after somebody it protects. A creeper it pushes away.
Following you, it also hits the monster that you hit.
It does not hunt monsters that leave everybody alone. So you still need light and walls.
Resting, it guards nobody.""")
page("mossy_golem", "Mossy golem", """Your healer. It walks to whoever is hurt and lays its hands on them. You come first. Then it goes to whoever is worst off: people, villagers, golems, pets or farm animals.""", creature=G+"mossy_golem")
page("healing", "How it heals", """Stand still beside it. After a few hearts it is tired and needs a short pause.
It stays away from fights and heals nobody close to a monster. *Step back first*, then let it come.
It never heals monsters.
In the rain, or standing on moss, it mends itself.""")
page("obsidian_golem", "Obsidian golem", """Your bodyguard, as tall as you. Build it from two blocks of obsidian. It follows you at once and steps between you and danger. Fire, lava and explosions do nothing to it. It glows while it heals.""", creature=G+"obsidian_golem{look:\"bull\"}")
page("obsidian_sizes", "Three sizes", """More obsidian, bigger golem, bigger horns. Chance picks one of three faces.
*One block:* small and quick.
*Two blocks:* as tall as you. Fits through doors.
*Four blocks:* a [great one](stonewake/great_golem), stronger than an iron golem.""", items=["minecraft:obsidian", "minecraft:crying_obsidian", "minecraft:carved_pumpkin"])
page("great_golem", "The great golem", "", plan={"key": {"o": "minecraft:obsidian", "c": "minecraft:crying_obsidian", "p": "minecraft:carved_pumpkin[facing=south]", "g": "minecraft:grass_block"},
  "steps": [[["", "", "", "ggg"], ["", "oco", " o", "ggg"], ["", "", "", "ggg"]], [["", "", "", ""], [" p", "", "", ""]]]},
  steps=["Three blocks of obsidian. *Crying obsidian* goes in the middle.", "Set the carved pumpkin on the crying one. Always place it last."])
page("bodyguard", "How it protects you", """*Following*, it hits monsters that are after you, and what you hit.
*At work* it patrols 12 blocks for you, villagers and golems.
*Resting*, it guards nobody.
It never hits people, villagers or pets.
*Obsidian* mends it.""", items=["minecraft:obsidian"])
page("amethyst_golem", "Amethyst golem", """It hums to itself. Wild allays that serve nobody float along behind it, and dance when it hums.
@vailor_household It also sees [elves](stonewake/elf_finder).""", creature=G+"amethyst_golem")
page("elf_finder", "It sees elves", """An amethyst golem feels an elf from 48 blocks away, even through walls.
*1.* Let it follow you to where [elves live](household/finding).
*2.* It chimes, and you are told. Go where it looks.
*3.* Creep up with [shackles](household/shackles). The golem does not catch elves.
At work, it walks after them itself.""", needs=["vailor_household"])
page("swamp_golem", "Swamp golem", """*Careful:* nobody built this one, and nobody can tame it. It attacks you, villagers and your golems. It hits hard, and its mud slows you down.""", creature=G+"swamp_golem{lurking:0b}")
page("mound", "A mound with eyes", """It comes to swamps at night, or in rain. There it lies in wait, on mud or in shallow water. Go round it. If you come close, it gets up.""", creature=G+"swamp_golem")
page("swamp_fight", "How to survive it", """*Walk away.* It is slow. Later it lies down again.
*Watch its arm.* It goes up before it comes down. Step aside.
*Use an axe or fire.* Both hurt it more, but not in water.
*Bring light.* It does not come up beside torches.""", items=["minecraft:iron_axe", "minecraft:flint_and_steel", "minecraft:torch"])

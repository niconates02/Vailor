CHAPTER = {"name": "Adding Allays", "about": "Colored allays", "order": 9, "needs": ["vailor_refrain"], "icon": "minecraft:note_block"}
def allay(color):
    return 'minecraft:allay{"fabric:attachments":{"vailor_refrain:color":"%s"}}' % color
page("start", "Colored allays", """Not every allay is blue. Six other colors live in the wild. All are rare.
*1.* Choose a color and go [where it lives](refrain/where).
*2.* Stay there for a while and look around. They appear not far from you.
*3.* Right-click one with any item. [Now it is yours](refrain/yours).""")
page("where", "Where they live", """*Lush caves:* [green](refrain/green).
*Dappled forest:* [red](refrain/red), [orange](refrain/orange) and [pink](refrain/pink).
*Meadow, flower forest and sunflower plains:* [yellow](refrain/yellow).
*Dark caves:* [gray](refrain/gray).
You meet green ones soonest, pink and yellow ones last.""")
page("yours", "Make it yours", """Right-click it with an item. From now on it is like any allay: it follows you and brings you more of that item.
Take the item back with an empty hand.
A wild one leaves some minutes after you go away. One that you gave an item, named or put on a lead stays for good.
A color changes only its looks.""")
page("note", "Call it with a note", """*1.* Put a note block where you want the things.
*2.* Give your allay the item to collect.
*3.* Play the note block. For half a minute the allay drops its things there. Play it again to go on.
Wool in between keeps the sound from it.""", items=["minecraft:note_block"])
page("two", "One becomes two", """*1.* Play a music disc in a jukebox. Your allay dances.
*2.* Right-click it with an amethyst shard while it dances.
The new one gets the *same color*. Both must wait five minutes to do it again.
@vailor_stonewake Wild ones also dance to an [amethyst golem](stonewake/amethyst_golem).""", items=["minecraft:jukebox", "minecraft:amethyst_shard"])
page("green", "Green allay", """Lives in *lush caves*, and only down there. It has a leaf on its head. Among moss and vines it is easy to miss: look for what moves.""", creature=allay("green"))
page("red", "Red allay", """Lives in the *dappled forest*. Its wings look like red leaves. It stays near the place where it came.""", creature=allay("red"))
page("orange", "Orange allay", """Lives in the *dappled forest*, as the red one does. It has oak leaves for wings, with a golden rim.""", creature=allay("orange"))
page("pink", "Pink allay", """Lives in the *dappled forest* too, but you meet it less often than the red and the orange one. Give it something, and it stays.""", creature=allay("pink"))
page("yellow", "Yellow allay", """Lives where flowers grow: *meadow*, *flower forest* and *sunflower plains*. It has stripes like a bee. It is very rare, like the pink one.""", creature=allay("yellow"))
page("gray", "Gray allay", """Drifts through *dark caves* with its head hanging.
@vailor_household Only a [house elf](household/start) at work cheers it up. It hovers near and watches, but never gets in the way.""", creature=allay("gray"))

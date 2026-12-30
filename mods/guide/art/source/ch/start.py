CHAPTER = {"name": "Start here", "about": "First things first", "order": 1, "needs": [], "icon": "minecraft:campfire"}
page("start", "Welcome", """This world is Minecraft with more in it. Everything you know still works.
*1.* Begin as always: wood, food, a bed, light.
*2.* Read [First days](start/first_days).
*3.* Pick what you like best at the tabs on the right. Each chapter starts with three steps. Follow those.""")
page("using", "Using this book", """*Turn pages:* mouse wheel, arrow keys or the arrows below.
*Blue words* lead to another page.
*Items:* point at one for its name. Click it to open its page, if it has one.
*Contents:* the Home key.
The command /guide wilds opens a chapter.""")
page("words", "Three words", """*Right-click* means the use key: the one that opens doors and places blocks.
*Crouch* means the sneak key.
If you changed your keys or play with a controller, use what you set there. You find both under Options, Controls.
*Empty hand* means that the chosen slot of your hotbar is empty.""")
page("book", "Lost your book?", """Make a new one from a book and any flower.""", recipe="vailor_guide:guide")
page("first_days", "First days", """What to try first, easy things on top:
@vailor_harvest [Cook a stew](harvest/hearthpot). It fills far more than bread.
@vailor_wilds [Win a pet](wilds/taming). Dogs are quickest.
@vailor_machina [Grind flour](machina/first_mill) with a hand crank.
@vailor_encore [Look for new animals](encore/start).
@vailor_household [Find the house elves](household/start).
@vailor_stonewake [Build a golem](stonewake/start) for your field.""")
page("nights", "First nights", """Have a roof, a door and light before dark.
@vailor_dread Some nights here are worse. Read [Dread](dread/start) before your first one.
@vailor_wilds Some animals hunt at night. Keep away from riverbanks and tall grass.
@vailor_stonewake Be careful in [swamps](stonewake/swamp_golem).
@vailor_machina Stop loud machines in the evening. [Why](machina/noise)
A bed is still the best answer.""")

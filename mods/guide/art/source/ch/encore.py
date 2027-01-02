E = "vailor_encore:"
CHAPTER = {"name": "Encore", "about": "New creatures", "order": 6, "needs": ["vailor_encore"], "icon": E+"firefly_bottle"}
page("start", "New creatures", """Fifteen creatures, and each has one good trick.
*1.* Build a [tuff golem](encore/tuff_golem). You can do that at home.
*2.* Catch [fireflies](encore/fireflies) in a swamp at night. All you need is a glass bottle.
*3.* Look up [where they live](encore/where) and visit the next one.""")
page("where", "Where they live", """*Flower forest:* moobloom.
*Savanna:* ostrich, termite.
*Desert:* meerkat, vulture.
*Badlands:* vulture.
*Swamp:* fireflies, great hunger.
*Beach:* crab.""")
page("where_far", "Further away", """*Snowy or stony shore:* penguin.
*Lush caves:* glare.
*Below height 0:* rascal.
*Snowy peaks:* iceologer.
*Deep ocean:* barnacle.
*Nether fortress:* wildfire.""")
page("tuff_golem", "Tuff golem", """Put chiseled tuff on a block of wool. Give the golem a thing, and it shows it. Take it back with an empty hand. Crouch and right-click: it stands still or takes walks. Dye colors its cloak.""", creature=E+"tuff_golem")
page("glare", "Glare", """Give it glow berries until it is yours. It grumbles where monsters could appear. Hand it torches, then crouch and right-click with an empty hand: now it lights dark places for you.""", creature=E+"glare")
page("moobloom", "Moobloom", """Wait until a bee has visited it: golden dust falls. Then use a bowl for stew, or a bucket for [golden milk](encore/golden_milk). One visit fills one of them. Shears turn it into a plain cow.""", creature=E+"moobloom")
page("golden_milk", "Golden milk", """You need a moobloom and a bee. Flowers and a bee nest nearby help. After each bucket or bowl a bee must come again.
@vailor_harvest Cook it to golden cheese in the [hearthpot](harvest/hearthpot): two buckets and one salt.
@vailor_household House elves love that cheese. See [Young elves](household/young).""", items=[E+"golden_milk_bucket"])
page("rascal", "Rascal", """Follow the giggling, deep below ground. Look at it from close by to find it. It runs and hides again. Find it three times, and it gives you a present. One a day. Never hit it.""", creature=E+"rascal")
page("meerkat", "Meerkat", """One of the group stands guard. When it calls, a monster is near, and you see it outlined. It eats rabbit, chicken and spider eyes.""", creature=E+"meerkat")
page("ostrich", "Ostrich", """Feed it seeds or sweet berries: five meals, two a day at most. Then saddle it. Nothing on legs is faster. Near a monster it takes fright and throws you: turn away in time.""", creature=E+"ostrich")
page("penguin", "Penguin", """Row a boat past them. Up to three swim along, and your boat goes faster. They like cod and salmon.""", creature=E+"penguin")
page("crab", "Crab", """Walk slowly, or it digs itself in. Wear boots, or it pinches you. A crab that is hit may drop its [claw](encore/crab_claw).""", creature=E+"crab")
page("crab_claw", "Crab claw", """Hold it in one hand and a block in the other. You can now place the block two blocks further away. Good for bridges and roofs.""", items=[E+"crab_claw"])
page("termite", "Termite", """It carries dead wood to its mound and grows mushrooms there. Give it four sticks, one after the other, and a brown mushroom pops out. It never eats what you built.""", creature=E+"termite")
page("fireflies", "Fireflies", """Go to a swamp at night. Right-click a swarm with a glass bottle. The bottle is a lamp. To let them go, crouch and right-click into the air.""", items=[E+"firefly_bottle"])
page("vulture", "Vulture", """It circles over the dead. If you died in its land, look up: it keeps circling over your things and takes none of them.""", creature=E+"vulture")
page("great_hunger", "Great hunger", """*Careful:* a flat patch of ground with eyes. Step off quickly. Crouch and right-click it with an enchanted item: it eats the item and gives you the enchantments as a book.""", creature=E+"great_hunger")
page("iceologer", "Iceologer", """It drops ice on you. Watch the shadow on the ground and step out of it. Under a low roof it cannot reach you.""", creature=E+"iceologer")
page("barnacle", "Barnacle", """It waits deep down and pulls you in with its tongue. Hit the tongue with a sword to cut it, or swim away hard. It lets go after a few seconds.""", creature=E+"barnacle")
page("wildfire", "Wildfire", """Rare, and the hardest fight here. Break its four shields first. Do not let it rest, or they come back. It leaves an ember heart: right-click with it to send out a wave of fire.""", creature=E+"wildfire")

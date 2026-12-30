CHAPTER = {"name": "Wilds", "about": "Animals and plants", "order": 2, "needs": ["vailor_wilds"], "icon": "vailor_wilds:lavender"}
W = "vailor_wilds:"
# Line breaks are kept. One text line is one paragraph.
page("start", "Animals and plants", """Real animals now live in every land, river and sea. Many can be your pets. A few can hurt you.
*1.* Go to the land where your animal lives: [Where they live](wilds/woods).
*2.* Hold its food and walk up slowly. Feed it on two or three days until you see hearts.
*3.* Make it a [pet bed](wilds/pet_bed) at home.""")
page("taming", "Making friends", """Each animal likes its own food. Right-click a grown one with that food. (Right-click means your use key.)
Green sparkles: it likes you more.
Smoke: enough for today.
Hearts: it is yours.
Never hit it: it forgets every meal.""",
     items=["minecraft:apple", "minecraft:carrot", "minecraft:salmon", "minecraft:sweet_berries", "minecraft:melon_slice", "minecraft:wheat_seeds"])
page("shy", "When it runs away", """Many small animals run from people. Two things stop that:
*Crouch.* Creep up to it.
*Hold its food.* It will even come to you.
Holding its food also keeps a bear, lion or tiger from attacking you first. It does not help once you have hurt it.""")
page("orders", "Pet orders", """Right-click your pet with an empty hand. Each click gives the next order:
*Follow* you, through portals too.
*Sit* and wait.
*Stay* around its bed.
Crouch and right-click with an empty hand to pat it. Its own food heals it. A dye colors its collar, shears take the collar off.""")
page("pet_bed", "Pet bed", """Put it down at home and tell your pet to stay. It finds a free bed within 12 blocks and sleeps there. One pet to a bed. A dye changes the cushion.""", recipe=W+"pet_bed")
page("pet_hutch", "Pet hutch", """A bed for small rodents. Up to four hamsters or guinea pigs share one. Both are happier with friends.""", recipe=W+"pet_hutch")
page("hamster_wheel", "Hamster wheel", """Put it near your hamster. At night the hamster runs in it.""", recipe=W+"hamster_wheel")
page("shoulder", "Shoulder pets", """Raccoon, monkey, otter, ferret, owl, macaw, toucan and chameleon ride on your shoulder.
*Up:* crouch and right-click it with an empty hand.
*Down:* crouch and jump.
You have room for two. A long fall or deep water shakes them off. They climb back up.""")
page("dogs", "Dogs", """Stray dogs turn up near villages. Wait there a while.
Three meals of meat or bones and one is yours, even on one day.
Crouch and show it an item, and it works for you:
[Sheepdog](wilds/sheepdog)
[Hound](wilds/hound)
[Terrier](wilds/terrier)
[Mountain dog](wilds/mountain_dog)""")
page("sheepdog", "Sheepdog", """Brings farm animals to you. Crouch and show it wheat, and it gathers what eats wheat. Show it a stick, and it gathers them all. Open the fence first.""", creature=W+"sheepdog")
page("hound", "Hound", """Finds animals. Crouch and show it what the animal eats or drops, such as leather. It leads you there and waits if you fall behind.""", creature=W+"hound")
page("terrier", "Terrier", """Finds buried things: suspicious sand and gravel, and chests nobody has opened. Crouch and show it any item. It digs, you take the find.""", creature=W+"terrier")
page("mountain_dog", "Mountain dog", """Lives near cold villages. Beside it nobody freezes. Right-click with a chest to give it a pack, crouch and click to open it.""", creature=W+"mountain_dog")
page("riding", "Animals to ride", """Win it, then right-click with a saddle. Right-click again to get on.""" + """
[Zebra](wilds/zebra): the fastest.
[Moose](wilds/moose): swims rivers.
[Elephant](wilds/elephant): carries a chest.
They need 7 to 10 meals. Count on four days.""", items=["minecraft:saddle"])
page("zebra", "Zebra", """Savanna. Likes wheat, carrots and apples. Eight meals, two a day. Faster than nearly any horse. Hold the jump key for a long leap.""", creature=W+"zebra")
page("moose", "Moose", """Taiga, swamps and snowy woods. Likes sweet berries and apples. Too near, and it charges. Ridden, it steps over walls and swims with you.""", creature=W+"moose")
page("bear", "Bear", """Every wood has its own bear. Likes salmon, berries and honeycomb. If it roars, back away. Never go near a cub. Tame, it fights for you. Old chests rarely hold *spiked armor* for it.""", creature=W+"bear")
page("elephant", "Elephant", """Savanna. Likes melon, apples and sugar cane. Keep off its young. It remembers who hurt its family. Right-click with a chest to load it.""", creature=W+"elephant")
page("otter", "Otter", """Rivers. Likes fish. Brings you things that lie about, and every few minutes dives up a find: clay, fish, gold bits, rarely an emerald.""", creature=W+"otter")
page("owl", "Owl", """Woods, by night. Likes raw rabbit, chicken and mutton. No phantom attacks you while your owl is near. It also hunts silverfish.""", creature=W+"owl")
page("raccoon", "Raccoon", """Woods and swamps. At night, wild ones take food from chests. Protected land is safe. Yours stops stealing and brings you things. Likes berries, apples and fish.""", creature=W+"raccoon")
page("monkey", "Monkey", """Jungle. Snatches food from your hand if you do not look. It drops it again. Won with fruit, it picks ripe cocoa and berries for you.""", creature=W+"monkey")
page("macaw", "Macaw", """Jungle treetops. Likes seeds, melon and berries. When a monster comes near, it repeats the monster's voice. Listen to it in the dark.""", creature=W+"macaw")
page("ferret", "Ferret", """Plains, hills and taiga. Likes chicken, rabbit and eggs. Fetches things from holes one block high. It borrows shiny things: right-click it to get them back.""", creature=W+"ferret")
page("hamster", "Hamster", """Sunflower plains and deserts. Likes seeds. Collects seeds that lie about. Crouch and right-click with an empty hand, and you get them all.""", creature=W+"hamster")
page("small_pets", "More small pets", """*Gecko* and *hedgehog* eat pests.
*Red panda* stands up when a monster is near.
*Chameleon* takes the color of what it sits on.
*Tortoise* can be sat on.
*Capybara* calms angry animals.
*Roadrunner* keeps snakes and scorpions away.""")
page("fennec", "Fennec fox", """Desert, by night. Likes berries, rabbit and eggs. It hears what moves under the ground and points its nose there. Dig with care: it may be a monster.""", creature=W+"fennec")
page("woods", "Where: woods", """*Forest:* deer, boar, bear, raccoon, owl, skunk, snake, hedgehog.
*Taiga:* bear, moose, deer, owl, ferret.
*Plains and meadow:* bison, thrumhorn, hedgehog, ferret, duck, snake.
*Mountains:* eagle, guinea pig.
*Cherry grove:* red panda, guinea pig, butterfly.""")
page("thrumhorn", "Thrumhorn", """Plains and savanna. The herd hums while all is well. If the hum stops, danger is near: look around. Likes wheat and beetroot.""", creature=W+"thrumhorn")
page("hot_lands", "Where: hot lands", """*Savanna:* elephant, lion, zebra, giraffe, rhino, hyena, tortoise.
*Desert:* fennec fox, hamster, roadrunner, scorpion, rattlesnake, lizard.
*Badlands:* roadrunner, scorpion, rattlesnake, tortoise.
*Jungle:* monkey, macaw, toucan, gorilla, tiger, anaconda, chameleon.""")
page("waters", "Where: water", """*Rivers:* otter, duck, heron, catfish, alligator.
*Savanna rivers:* hippo.
*Jungle rivers:* capybara, piranha.
*Swamp:* alligator, capybara, moose.
*Warm sea:* hammerhead, stingray.
*Cold sea:* orca, seal, walrus.
*Deep sea:* whale.""")
page("warnings", "They warn you first", """Most only attack if you stay too close.
Roars, growls, gapes or paws the ground: *walk backwards.*
Rattles: *stop.*
*Rhino:* stand still or crouch.
*Tiger:* look at it. It attacks from behind.
*Gorilla:* crouch.
Keep away from young ones and nests.""")
page("grabbed", "If you are grabbed", """Alligators and anacondas grab what comes close to the water, mostly at night.
If one has you: *press crouch again and again*, quickly. Or hit it twice.
If you were healthy, you live.
Alligators guard their nests. Do not step near one.""")
page("sharks", "Sharks", """They smell blood in the water. Never swim when you are hurt: eat and heal first.
The great white hunts by day and may try you even when you are well. Hammerheads feed at night.
Piranhas do nothing until somebody bleeds.
Orcas scare sharks away, and they lift you up for air if you are drowning.""")
page("flowers", "Wild flowers", """Each land has its own. Make dye from them, or suspicious stew.
*Ghost pipe* stew makes you invisible, *tiger orchid* stew strong, but only for some seconds.
*Foxfire* glows. It grows in caves.""", items=[W+"lavender", W+"bluebell", W+"edelweiss", W+"tiger_orchid", W+"ghost_pipe", W+"foxfire"])
page("useful_plants", "Useful plants", """*Aloe* (dry lands): right-click a ripe one. Its leaf puts out fire on you and heals a fresh burn.
*Prickly pear* (desert): eat the fruit. The plant pricks.
*Four-leaf clover:* one clover in a hundred. Five minutes of luck, best for fishing.""", items=[W+"aloe_leaf", W+"prickly_pear_fruit", W+"four_leaf_clover"])
page("trees", "New woods", """*Willow* grows at rivers and in swamps, *palm* on beaches, *baobab* in the savanna.
Each gives planks and everything made of them: stairs, doors, signs, shelves, boats.
Take saplings home and plant them.""", items=[W+"willow_sapling", W+"palm_sapling", W+"baobab_sapling", W+"willow_planks", W+"palm_planks", W+"baobab_planks"])

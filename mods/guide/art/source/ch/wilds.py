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
page("shoulder", "Shoulder pets", """Raccoon, monkey, otter, ferret, owl, macaw, toucan, budgie, cockatiel and chameleon ride on your shoulder.
*Up:* crouch and right-click it with an empty hand.
*Down:* crouch and jump.
You have room for two. A long fall or deep water shakes them off. They climb back up.""")
page("dogs", "Dogs", """Stray dogs turn up near villages. Wait there a while.
Three meals of meat or bones and one is yours, even on one day.
Each [breed](wilds/dog_breeds) has its own talent. All of them learn [tricks](wilds/dog_tricks).
Throw a single stick (your drop key) and your dog brings it back.""")
page("dog_breeds", "Dog breeds", """*Herd:* [Sheepdog](wilds/sheepdog), [Corgi](wilds/corgi)
*Find:* [Hound](wilds/hound), [Terrier](wilds/terrier), [Stabyhoun](wilds/stabyhoun)
*Guard:* [Doberman](wilds/doberman), [Pomeranian](wilds/pomeranian)
*Hunt:* [Greyhound](wilds/greyhound), [Dachshund](wilds/dachshund)
*Snow:* [Husky](wilds/husky), [Mountain dog](wilds/mountain_dog)""")
page("dog_tricks", "Dog tricks", """Right-click your dog with a stick to ask for a trick. At first it works about half the time.
Did it do it? Give it meat right away. After three treats it knows the trick for good.
The order: sit, give paw, lie down, roll over, speak.""", items=["minecraft:stick", "minecraft:beef", "minecraft:bone"])
page("sheepdog", "Sheepdog", """Brings farm animals to you. Crouch and show it wheat, and it gathers what eats wheat. Show it a stick, and it gathers them all. Open the fence first.""", creature=W+"sheepdog")
page("hound", "Hound", """Finds animals. Crouch and show it what the animal eats or drops, such as leather. It leads you there and waits if you fall behind.""", creature=W+"hound")
page("terrier", "Terrier", """Finds buried things: suspicious sand and gravel, and chests nobody has opened. Crouch and show it any item. It digs, you take the find.""", creature=W+"terrier")
page("mountain_dog", "Mountain dog", """Lives near cold villages. Beside it nobody freezes. Right-click with a chest to give it a pack, crouch and click to open it.""", creature=W+"mountain_dog")
page("doberman", "Doberman", """Tell it to stay, and it guards your home. It barks at monsters and fights those that come close. At creepers it only barks.""", creature=W+"doberman")
page("pomeranian", "Pomeranian", """Tiny, with sharp ears. It barks at monsters, even behind a wall, and you can read what it heard.""", creature=W+"pomeranian")
page("stabyhoun", "Stabyhoun", """Stands still and points at animals in the grass. It brings you meat, feathers and hides, and things that float on water.""", creature=W+"stabyhoun")
page("husky", "Husky", """From cold villages. It never freezes and is fast on snow. Take it on a lead there, and you are faster too.""", creature=W+"husky")
page("corgi", "Corgi", """Brings cows and bison to you. Crouch and show it wheat.""", creature=W+"corgi")
page("dachshund", "Dachshund", """Hunts silverfish, scorpions and rattlesnakes. It points at stone with silverfish inside.""", creature=W+"dachshund")
page("greyhound", "Greyhound", """The fastest dog, mostly from hot villages. It catches a wild rabbit and brings you what it drops. Then it rests a while.""", creature=W+"greyhound")
page("cats", "Cats", """New breeds turn up in villages. Three meals of raw cod or salmon and one is yours.
[Maine coon](wilds/maine_coon)
[Sphynx](wilds/sphynx)
[Bengal](wilds/bengal)
[Scottish fold](wilds/scottish_fold)
Creepers and phantoms keep away from them all.""")
page("maine_coon", "Maine coon", """Big and shaggy. Villages in cold and mild lands. It hunts silverfish and endermites.""", creature=W+"maine_coon")
page("sphynx", "Sphynx cat", """No fur at all. Villages in hot lands. Stand still beside yours when you are hurt: it warms you, and you slowly heal.""", creature=W+"sphynx")
page("bengal", "Bengal", """Spotted like a small leopard. Villages in mild and hot lands. It likes water and catches one fish a day.""", creature=W+"bengal")
page("scottish_fold", "Scottish fold", """Round, with folded ears. Villages in cold and mild lands. Sleep beside it, and it has a gift for you every morning.""", creature=W+"scottish_fold")
page("budgie", "Budgie", """Savanna and wooded badlands, in small flocks. Likes seeds. It copies the voices of creatures nearby. It rides on your shoulder and lives in a [cage](wilds/bird_cage).""", creature=W+"budgie")
page("cockatiel", "Cockatiel", """Savanna and wooded badlands. Likes seeds. Play it some notes on a note block and it whistles them back. Its crest goes up when a monster is near.""", creature=W+"cockatiel")
page("bird_cage", "Bird cage", """Stands or hangs. Holds two birds. Click to open or shut it. With a bird on your shoulder, a click puts it in. Crouch and click with an empty hand to take it out. At night your birds come home.""", recipe=W+"bird_cage")
page("lop_rabbit", "Lop rabbit", """Flower forest and sunflower plains. Likes carrots. It thumps its foot when a monster is near.""", creature=W+"lop_rabbit")
page("angora_rabbit", "Angora rabbit", """Birch forest and groves. Likes carrots and dandelions. Brush yours once a day for wool. It thumps too.""", creature=W+"angora_rabbit")
page("rabbit_hutch", "Rabbit hutch", """A home for two rabbits, one in each half. Click to open or shut it. Food and a brush reach through the bars.""", recipe=W+"rabbit_hutch")
page("riding", "Animals to ride", """Win it, then right-click with a saddle. Right-click again to get on.""" + """
[Moose](wilds/moose): the best jumper. Swims rivers.
[Elephant](wilds/elephant): carries a chest.
They need 7 to 10 meals. Count on four days.""", items=["minecraft:saddle"])
page("moose", "Moose", """Taiga, swamps and snowy woods. Likes sweet berries and apples. Too near, and it charges. Ridden, it leaps (hold the jump key), steps over walls and swims with you.""", creature=W+"moose")
page("bear", "Bear", """Every wood has its own bear. Likes salmon, berries and honeycomb. If it roars, back away. Never go near a cub. Tame, it fights for you. Old chests rarely hold *spiked armor* for it.""", creature=W+"bear")
page("elephant", "Elephant", """Savanna. Likes melon, apples and sugar cane. Keep off its young. It remembers who hurt its family. Right-click with a chest to load it.""", creature=W+"elephant")
page("otter", "Otter", """Rivers. Likes fish. Brings you things that lie about, and every few minutes dives up a find: clay, fish, gold bits, rarely an emerald.""", creature=W+"otter")
page("beaver", "Beaver", """Rivers. Likes saplings and apples. At dusk it gnaws a wild tree and builds a lodge of sticks in the shallows, never near your house. The tree lives on. Come close and it slaps its tail and dives.""", creature=W+"beaver")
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
page("woods", "Where: woods", """*Forest:* deer, boar, bear, raccoon, owl, skunk, snake, hedgehog, squirrel, woodpecker.
*Taiga:* bear, moose, deer, owl, ferret, squirrel, woodpecker.
*Plains and meadow:* bison, thrumhorn, hedgehog, ferret, duck, snake.""")
page("dappled", "The autumn forest", """Here it is always autumn, and the animals wear autumn coats.
*Among the trees:* lynx, turkey, deer, bear, squirrel, owl.
*In its rivers:* goose, duck, giant salamander, crayfish, red salmon.
Pick *cranberries* at the water. They grow back.""", items=[W+"cranberries", W+"autumn_fern", W+"autumn_cattail", W+"red_drifting_leaves", W+"orange_drifting_leaves", W+"yellow_drifting_leaves"])
page("lynx", "Lynx", """Dappled forest and taiga. It creeps up flat on the ground, then takes its prey in one leap. It keeps away from people and nobody tames it.""", creature=W+"lynx")
page("turkey", "Wild turkey", """Dappled forest, in small flocks. A tom opens his tail when you come near. At dusk they fly up into the trees to sleep. Likes seeds.""", creature=W+"turkey")
page("goose", "Wild goose", """Rests on rivers of the dappled forest. The flock flies in a V. Hissing means goslings are near: go back, or it bites. Likes seeds.""", creature=W+"goose")
page("giant_salamander", "Giant salamander", """Lies on the river bottom by day. At night it eats crayfish and small fish. It leaves you alone.""", creature=W+"giant_salamander")
page("crayfish", "Crayfish", """Hides beside stones in the river. Catch it with an empty hand. *Crouch* first, or it pinches you. Cook it.""", creature=W+"crayfish")
page("red_salmon", "Red salmon", """Swims up the rivers of the dappled forest and leaps up small falls. Where they leap, a bear is often fishing.""", creature=W+"red_salmon")
page("hills", "Where: hills", """*Mountains:* eagle, guinea pig.
*Cherry grove:* red panda, guinea pig, butterfly.""")
page("squirrel", "Squirrel", """Woods, by day. Red or gray. It runs up a trunk when you come near: crouch, or hold seeds. It buries nuts, and rarely a tree grows where it forgot one. Likes seeds, apples and berries.""", creature=W+"squirrel")
page("woodpecker", "Woodpecker", """Woods, by day. Follow the drumming and look up: it clings to a trunk. It does not harm the tree. At night it sleeps there. Likes seeds and berries.""", creature=W+"woodpecker")
page("thrumhorn", "Thrumhorn", """Plains and savanna. The herd hums while all is well. If the hum stops, danger is near: look around. Likes wheat and beetroot.""", creature=W+"thrumhorn")
page("zebra", "Zebra", """Savanna, in herds, often beside giraffes. When a giraffe runs, they all run. Wild for good: nobody tames or rides one. Two fed with wheat, carrots or apples have a foal.""", creature=W+"zebra")
page("gazelle", "Gazelle", """Savanna, in herds, often among zebras. It sees you early and leaves in high leaps. Bucks have long horns, does short ones. Two fed with wheat, carrots or apples have a fawn.""", creature=W+"gazelle")
page("warthog", "Warthog", """Savanna, in small families. It kneels to eat, and runs with its tail straight up. Do not hit one that has piglets near: it charges once. Likes beetroot, carrots, potatoes and mushrooms.""", creature=W+"warthog")
page("savanna", "Where: savanna", """Elephant, lion, zebra, gazelle, warthog, giraffe, rhino, hyena, tortoise, budgie, cockatiel.""")
page("hot_lands", "Where: hot lands", """*Desert:* jackal, fennec fox, hamster, roadrunner, scorpion, rattlesnake, lizard.
*Badlands:* coyote, bighorn, roadrunner, scorpion, rattlesnake, tortoise.
*Jungle:* monkey, macaw, toucan, gorilla, tiger, anaconda, chameleon.""")
page("coyote", "Coyote", """Badlands. It hunts rabbits and chickens at night. One howls, and all the others answer. It keeps away from you, but it eats meat that lies around.""", creature=W+"coyote")
page("jackal", "Jackal", """Deserts, always in pairs. They walk, hunt and sleep together. They follow whoever hunts, and you too, to clean up what is left. When you come near the pups, they snarl.""", creature=W+"jackal")
page("bighorn", "Desert bighorn", """Slopes of the badlands. It leaps from ledge to ledge and flees uphill. By day the rams knock heads. It eats wheat.""", creature=W+"bighorn")
page("oasis", "Oases", """A pool under palms in the desert. It is rare, so remember the place. Here you find water, grass, reeds and palm saplings.""", items=["minecraft:water_bucket", W+"palm_sapling"])
page("desert_plants", "Desert plants", """*Saguaro:* the tall cactus of the badlands. Cut an arm and it grows back.
*Barrel cactus:* small and round. Both prick.
*Desert lily* and *sand verbena* open for three days after rain, or when you pour a water bottle on them. All make dye.""", items=[W+"saguaro", W+"yellow_barrel_cactus", W+"pink_barrel_cactus", W+"desert_lily", W+"sand_verbena"])
page("buried_bones", "Bones in the sand", """Huge old skeletons stick out of deserts and badlands. They are rare. Look for suspicious sand between the bones and *brush it*.""", items=["minecraft:bone_block", "minecraft:brush"])
page("sandstorm", "Sandstorms", """Now and then a storm blows over deserts and badlands. You see it coming for some seconds.
It does not hurt you, but you hardly see anything. Animals lie down. *Go indoors* or wait: it is over after a few minutes.""")
page("waters", "Where: water", """*Rivers:* otter, beaver, duck, heron, kingfisher, catfish, alligator.
*Savanna rivers:* hippo.
*Jungle rivers:* capybara, piranha.
*Swamp:* alligator, capybara, moose.
The sea has pages of its own: [Where: the sea](wilds/sea).""")
page("sea", "Where: the sea", """*Coast:* sea otter, seagull, pelican, seal, walrus.
*Warm sea:* tiger shark, hammerhead, manta ray, whale shark, octopus.
*Cold sea:* great white, orca.
*Among the ice:* narwhal, seal, walrus.
*Deep sea:* whales, tuna, giant squid.""")
page("sea_otter", "Sea otter", """Beside kelp, close to land. It floats on its back and knocks a shell open on its belly. Give it raw fish: now and then it leaves you a scallop shell.""", creature=W+"sea_otter")
page("seagull", "Seagull", """Beaches. It steals food that lies on the ground near you. Hit it and it drops the food again. Crouch to come close.""", creature=W+"seagull")
page("pelican", "Pelican", """Beaches and mangroves. It dives for fish and carries them ashore in its bill. Likes raw fish.""", creature=W+"pelican")
page("tuna", "Tuna", """Fast shoals in the open sea. They flee from sharks, orcas and you. Cooked, it fills you more than cod.""", creature=W+"tuna")
page("manta_ray", "Manta ray", """Warm seas. It harms nobody. Swim calmly and it may glide along beside you for a while. Sometimes it leaps out of the water.""", creature=W+"manta_ray")
page("whale_shark", "Whale shark", """Warm, deep seas, and very rare. The biggest fish of all, and quite harmless. Small fish travel with it.""", creature=W+"whale_shark")
page("jellyfish", "Jellyfish", """They drift in groups and glow at night. *Do not touch:* they sting and poison you for a moment. Turtles eat them.""", creature=W+"jellyfish")
page("octopus", "Octopus", """Coral reefs. It takes the color of the ground and lies still. Come too close and it shoots away in a cloud of ink. Likes raw fish.""", creature=W+"octopus")
page("sperm_whale", "Sperm whale", """Deep seas. It clicks instead of singing and dives far down for squid. It leaves you alone. When a whale sleeps at the surface you can stand on it.""", creature=W+"sperm_whale")
page("narwhal", "Narwhal", """Frozen seas, in small pods. Only bulls have the tusk. Sometimes two rise and cross their tusks. They do not hurt each other.""", creature=W+"narwhal")
page("giant_squid", "Giant squid", """Deep seas, far down by day and higher at night. It is shy: come near and it is gone in a cloud of ink. Sperm whales hunt it. Drops ink sacs.""", creature=W+"giant_squid")
page("colossal_squid", "Colossal squid", """At the bottom of cold, deep seas. It spreads its arms to warn you: *swim away*.
If it grabs you, hit it twice, swim against it or press crouch three times.""", creature=W+"colossal_squid")
page("reef", "Reefs", """*Warm reefs:* sea anemones, starfish and the giant clam. The clam grows a pearl every few days. Take it by hand *while it is open*. Breaking the clam loses it.
Pearl and scallop shell make a *pearl lamp*.""", items=[W+"giant_clam", W+"pearl", W+"pearl_lamp", W+"pink_sea_anemone", W+"orange_starfish", W+"scallop_shell", W+"conch_shell"])
page("tide_pools", "Tide pools", """Small pools the sea leaves behind on beaches and rocky shores. Look into them for starfish, anemones and shells. A conch shell makes bone meal.""", items=[W+"red_starfish", W+"green_sea_anemone", W+"conch_shell"])
page("whale_fall", "Whale fall", """A whole whale's skeleton on the floor of the deep sea. It is rare. Look for suspicious sand between the bones and *brush it*.""", items=["minecraft:bone_block", "minecraft:brush"])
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
page("sharks", "Sharks", """They smell blood. Never swim when you are hurt.
The great white hunts by day and may try you even when you are well. So does the *tiger shark* in warm seas. Hammerheads feed at night.
Piranhas do nothing until somebody bleeds.
Orcas scare sharks away and lift the drowning up for air.""")
page("flowers", "Wild flowers", """Each land has its own. Make dye from them, or suspicious stew.
*Ghost pipe* stew makes you invisible, *tiger orchid* stew strong, but only for some seconds.
*Foxfire* glows. It grows in caves.""", items=[W+"lavender", W+"bluebell", W+"edelweiss", W+"tiger_orchid", W+"ghost_pipe", W+"foxfire"])
page("useful_plants", "Useful plants", """*Aloe* (dry lands): right-click a ripe one. Its leaf puts out fire on you and heals a fresh burn.
*Prickly pear* (desert, badlands): eat the fruit. The plant pricks.
*Four-leaf clover:* one clover in a hundred. Five minutes of luck, best for fishing.""", items=[W+"aloe_leaf", W+"prickly_pear_fruit", W+"four_leaf_clover"])
page("trees", "New woods", """*Willow* grows at rivers and in swamps, *palm* on beaches, *baobab* in the savanna.
Each gives planks and everything made of them: stairs, doors, signs, shelves, boats.
Take saplings home and plant them.""", items=[W+"willow_sapling", W+"palm_sapling", W+"baobab_sapling", W+"willow_planks", W+"palm_planks", W+"baobab_planks"])

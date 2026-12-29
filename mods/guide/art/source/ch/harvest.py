H = "vailor_harvest:"
CHAPTER = {"name": "Harvest", "about": "Crops and cooking", "order": 3, "needs": ["vailor_harvest"], "icon": H+"tomato"}
page("start", "Growing and cooking", """New crops, and over eighty dishes. Good food fills you longer, and some of it helps you.
*1.* Break [wild plants](harvest/wild) and take home what they drop.
*2.* Plant that on wet farmland.
*3.* Make a [hearthpot](harvest/hearthpot), put it on a campfire and cook two or more things in it.""")
page("wild", "Wild crops", """*Onion, tomato:* plains and forest.
*Corn:* plains and savanna.
*Cabbage:* taiga, meadow.
*Chilli:* savanna and jungle.
*Rice:* swamps, rivers.""", items=[H+"onion", H+"tomato", H+"corn", H+"cabbage", H+"chilli", H+"rice"])
page("growing", "Growing them", """*Onion* grows anywhere.
*Cabbage* wants it cool, *chilli* wants it hot. In the wrong land they only grow slower.
*Tomato* and *chilli:* do not break them. Right-click ripe ones to pick, again and again.
*Corn:* plant a block of it, not a row.
*Rice:* plant it in water one block deep.""")
page("soil", "Tired soil", """These crops wear out the soil. Poor soil gives less. Wheat and carrots do not mind.
Right-click with a hoe to read the soil: barren, poor, fair or rich.
*To help it:* let it rest empty, or use [compost](harvest/compost).
Corn and cabbage take the most, onions the least.""", items=["minecraft:iron_hoe"])
page("compost", "Dark compost", """Right-click the soil with it. Rich soil gives the most.""", recipe=H+"compost")
page("hearthpot", "Hearthpot", """Stands on a campfire or other fire. Right-click to put food in, up to six things. Take it out with a bowl.""", recipe=H+"hearthpot")
page("first_stew", "Your first stew", """Two foods that match no recipe give plain stew. Here is a better one. It heals you a little.""", recipe=H+"hearthpot/tomato_soup", station=H+"hearthpot")
page("salt", "Salt", """You need it for cheese, butter and food that keeps. Mine rock salt: a pale stone in hills and shallow caves, between heights 20 and 110.""", items=[H+"rock_salt", H+"salt"])
page("butter", "Butter", """You get the bucket back.""", recipe=H+"butter")
page("cheese", "Cheese", """Take it out with an empty hand.""", recipe=H+"hearthpot/cheese", station=H+"hearthpot")
page("flour", "Flour", """Two wheat by hand give one flour.
@vailor_machina A [millstone](machina/millstone) gives two flour for one wheat.""", recipe=H+"flour")
page("dough", "Dough", """Bake it to bread in the clay oven, or fry it to flatbread in the skillet.""", recipe=H+"dough")
page("clay_oven", "Clay oven", """Stands over a fire and bakes six things at once. Nothing burns in it. Right-click to put food in, empty hand to take it out.""", recipe=H+"clay_oven")
page("skillet", "Skillet", """Fries one thing quickly over a fire. Take it out when it is done: food left in it burns.""", recipe=H+"skillet")
page("knife", "Knife and board", """Lay food on the board. Right-click it with a knife or an axe. That gives bread slices, fish fillets, bacon and more.""", recipe=H+"cutting_board")
page("flint_knife", "Flint knife", """Good enough for every dish. An iron knife lasts longer.""", recipe=H+"flint_knife")
page("cookbook", "Cookbook", """Writes down every dish you cook or taste. For the others it gives a hint. If you lose it, nothing you learned is lost.""", recipe=H+"cookbook")
page("change", "Eat something else", """If you eat the same dish again and again, it fills you less: down to a quarter.
The game remembers your last five meals. Change between three or four dishes, and each gives all it has.
Preserves such as jerky and hardtack never grow dull. Take those on journeys.""", items=[H+"jerky", H+"hardtack", H+"sauerkraut"])
page("helping", "Dishes that help", """The label of a dish says it:
*For the road:* you run faster. Chicken pie, fish cakes.
*For work:* you dig faster. Omelette, meat pie.
*Warming:* heals you a little. Soups.
*Comforting:* takes the edge off a blow.
@vailor_dread Comforting food also [calms your fear](dread/calm).""")
page("calm_food", "Food that calms", """Keep some of these for a bad night: apple pie, corn chowder, pancakes, roast mutton or stuffed potato.
The easiest is a drink. Two dandelions and sugar in the hearthpot give two bottles of tea.""", recipe=H+"hearthpot/dandelion_tea", station=H+"hearthpot")
page("feasts", "Feasts", """Four great dishes feed six. Set one down like a block. Everybody who right-clicks it gets a helping, and it counts as a meal for each.""", items=[H+"harvest_roast", H+"stuffed_pumpkin", H+"fishers_platter", H+"honey_layer_cake"])

D = "vailor_dread:"
CHAPTER = {"name": "Dread", "about": "Fear and the night", "order": 10, "needs": ["vailor_dread"], "icon": D+"steadfast_candle"}
page("start", "The night", """Something is out there. This book does not know what. It only knows how others came home.
*1.* Before dark, go inside and light every room.
*2.* Hang a [bone chime](dread/chime) at your house.
*3.* If the edges of your view turn dark, you are afraid. Go where it is light, and [calm down](dread/calm).""")
page("fear", "Fear", """Fear grows when something bad is near, and faster while you see it.
*The signs:* the edges turn dark. Your heart beats. You see your breath. At last you hear things that are not there.
Fear itself does not hurt you. But stay afraid for long, and worse things notice.""")
page("calm", "How to calm down", """*Light* is best. In the dark, fear hardly fades.
*Get away* from whatever scares you.
*Sit by a* [steadfast candle](dread/candle).
@vailor_harvest *Eat comforting food.* See [Food that calms](harvest/calm_food).""")
page("signs", "Signs", """Look around in the morning. These marks never lie:
Round holes, two and two.
Pale footprints.
A wet trail away from water.
A hide on a branch.
Wax on a wall.
Scratches beside a door.
Guarded land? Look outside.""")
page("wights", "Forest at night", """Something may follow you from tree to tree. Look at it, and it is gone.
Do not go to an animal you only hear, or to a friend who does not answer.
If it hunts you, run to *light* or out of the forest.""")
page("home", "A safe house", """Light in every room.
A shut door. If somebody knocks at night, do not open.
A line of [hearth salt](dread/salt) without a gap.
A [bone chime](dread/chime) under the roof.
@vailor_machina Stop your [machines](machina/noise) before dark.""")
page("chime", "Bone chime", """Hang it under a roof. It rings when something is within 24 blocks. Learn the notes: each means something else.""", recipe=D+"bone_chime")
page("salt", "Hearth salt", """Lay it in an unbroken line. They do not cross it. Rain and feet wear it away, so look after it.""", recipe=D+"hearth_salt")
page("ruins", "Old camps", """Others were here before you. Look for a watcher's camp in open land, a barred cellar in the forest and a lantern shrine in swamps and dark woods.
In their chests lie torn pages. Right-click a page to put it into your [night book](dread/night_book).""", items=[D+"torn_page"])
page("night_book", "Night book", """Holds the torn pages. There are 18. What they say is true, and it is worth your life.""", recipe=D+"night_book")
page("lights", "Lights go out", """If your torches are dark behind you, they are not broken. Use flint and steel to light them again. Always keep one in your hand, and turn back.""", items=["minecraft:torch", "minecraft:lantern", "minecraft:flint_and_steel"])
page("win", "What they leave", """If you kill one, it leaves a thing you have never seen. Each makes something useful. The next pages show what.
Look it up before you throw it away.""", items=[D+"worn_latch", D+"cold_wick", D+"borrowed_hide", D+"mire_heart", D+"amber_eye"])
page("bar", "Door bar", """Hang it inside a door. From the outside nothing opens it any more, not even a friend.""", recipe=D+"door_bar")
page("candle", "Steadfast candle", """Nothing puts it out, not even rain. Beside it your fear fades faster.""", recipe=D+"steadfast_candle")
page("cloak", "Borrowed cloak", """Animals do not run from you, and monsters notice you later. If you attack, it stops working for a minute.""", recipe=D+"borrowed_cloak")
page("boots", "Hushed boots", """Your steps and splashes make no sound.""", recipe=D+"hushed_boots")
page("lens", "Watching lens", """Hold it up and turn around. Whatever is looking at you glows.""", recipe=D+"watching_lens")
page("setting", "Too scary?", """Open Options, then Accessibility Settings, and look for *Feeling Dread*.
*Gentle* is weaker and leaves out the sounds that are not there.
*Off* shows and plays nothing.
The creatures stay the same with every choice.""")

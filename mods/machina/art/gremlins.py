"""Paints the gremlins: python gremlins.py. One picture for each look of each family, and one of what glows in the dark.

The boxes are those of GremlinShapes. All colors are ramps from dark to light, and light falls from above.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/vailor_machina/textures/entity/gremlin"


def ramp(text):
    return [tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) for s in text.split()]


def mix(a, b, part):
    return tuple(round(x + (y - x) * part) for x, y in zip(a, b))


IRON = ramp("2b2c2e 47484b 66686b 85878a a5a7aa c6c8ca")
GOLD = ramp("6b3f0a 98600f c98a1b e8b130 f8d95a fff3a8")
WOOD = ramp("2f2112 46331b 5f4626 7a5c33 94733f ab8a50")
LEATHER = ramp("2c1b12 452c1d 5e3e29 785238 8f6748 a67e5c")
BONE = ramp("6f6a55 958f75 b5af94 d0cbb2 e4e0cc f4f1e2")
TEETH = ramp("7d6a3d a48f55 c9b673 e2d396 f1e8bb fbf6dc")
MOUTH = ((0x24, 0x0D, 0x0D), (0x3A, 0x14, 0x12))
EYES = {"pale": ((0xD9, 0x5F, 0x10), (0xFF, 0x9A, 0x2E), (0xFF, 0xD0, 0x7A)), "fire": ((0xE8, 0x7A, 0x12), (0xFF, 0xD8, 0x3A), (0xFF, 0xF3, 0x9C)), "soul": ((0x1E, 0x9C, 0xA8), (0x5F, 0xE3, 0xE6), (0xD2, 0xFF, 0xFA)),
        "teal": ((0xD8, 0x7A, 0x1C), (0xFF, 0xC0, 0x40), (0xFF, 0xEE, 0xA0))}


class Sheet:
    def __init__(self, seed):
        self.im = Image.new("RGBA", (64, 64))
        self.glow = Image.new("RGBA", (64, 64))
        self.rng = random.Random(seed)

    def faces(self, u, v, w, h, d):
        """The six areas of a box, as the game unwraps it: x, y, width, height."""
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
                "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def box(self, u, v, w, h, d, colors, low=1.0, high=3.6, rough=0.5, streak=False):
        """Light above, dark below, in patches of two or three pixels."""
        for face, (x0, y0, fw, fh) in self.faces(u, v, w, h, d).items():
            patch = {}
            for y in range(fh):
                for x in range(fw):
                    key = (x, y // 3) if streak else ((x + y % 2) // 2, y // 2)
                    lump = patch.setdefault(key, self.rng.uniform(-rough, rough))
                    if face == "top":
                        shade = high + 0.3
                    elif face == "bottom":
                        shade = low - 0.4
                    else:
                        shade = high - (high - low) * (y + 0.5) / max(fh, 2)
                        if fw > 3 and x in (0, fw - 1):
                            shade -= 0.35
                    self.put(x0 + x, y0 + y, tone(colors, shade + lump))

    def put(self, x, y, color, shine=False):
        if color is None:
            self.im.putpixel((x, y), (0, 0, 0, 0))
            return
        self.im.putpixel((x, y), color + (255,))
        if shine:
            self.glow.putpixel((x, y), color + (255,))

    def draw(self, x0, y0, rows, key, shine=""):
        """A picture in letters. A dot leaves what is there, a blank cuts a hole."""
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                if letter == " ":
                    self.put(x0 + x, y0 + y, None)
                elif letter != ".":
                    self.put(x0 + x, y0 + y, key[letter], letter in shine)


def tone(colors, shade):
    shade = max(0, min(len(colors) - 1.001, shade))
    # Half steps only, so that the picture keeps few colors.
    shade = round(shade * 2) / 2
    low = min(int(shade), len(colors) - 2)
    return mix(colors[low], colors[low + 1], shade - low)


def digits(colors, letters="012345"):
    return dict(zip(letters, colors))


def body(s, skin, eyes, cloth, belt, metal, handle, hammer, trousers, glove=None, gold_tooth=False):
    """What all of them have."""
    k = {**digits(skin), "m": MOUTH[0], "n": MOUTH[1], "t": TEETH[3], "T": TEETH[4], "u": TEETH[2], "g": GOLD[4] if gold_tooth else TEETH[4],
         "o": EYES[eyes][0], "y": EYES[eyes][1], "w": EYES[eyes][2]}
    # Skull: heavy brows that slope to the nose, narrow eyes below them, and the upper row of teeth.
    s.box(0, 0, 10, 6, 7, skin, 1.7, 3.7)
    s.draw(7, 7, ["..........", "4420..0244", "3y003300y3", "2oy0330yo2", "2111221112", "mtmTmmTmtm"], k, "oyw")
    s.draw(0, 7 + 4, ["......1", ".....1n"], k)
    s.draw(17, 7 + 4, ["1......", "n1....."], k)
    s.box(34, 2, 2, 2, 1, skin, 2.4, 4.4, 0.2)
    s.draw(35, 4, ["00"], k)
    s.draw(35, 3, ["44", "00"], k)
    # Jaw: a wide lip, with the teeth of the lower row before the upper ones.
    s.box(0, 13, 10, 2, 7, skin, 1.4, 3.2)
    s.draw(7, 13, ["mmmmmmmmmm"] + ["mnnnnnnnnm"] * 5 + ["mmmmmmmmmm"], k)
    s.draw(7, 20, ["4333443334", "2112211221"], k)
    s.draw(34, 0, ["T   t  g T", "tuT tTut u"], k)
    s.draw(44, 0, ["T g  t   T", "u tuTt Tut"], k)
    # Ears, dark inside.
    s.box(34, 5, 3, 4, 1, skin, 2, 3.6, 0.3)
    s.draw(35, 6, ["333", "110", "110", "322"], k)
    s.box(42, 5, 3, 3, 1, skin, 2, 3.6, 0.3)
    s.draw(43, 6, ["333", "211", "322"], k)
    s.box(50, 5, 3, 1, 1, skin, 3, 3.8, 0.2)
    s.box(0, 22, 8, 8, 5, skin, 1.4, 3.4)
    s.draw(5, 27, ["........", ".3444433", ".3422432", "..3223..", "..2332.."], k)
    if cloth:
        # A shirt without sleeves, torn at the neck.
        s.box(0, 22, 8, 8, 5, cloth, 1.2, 3.2)
        s.draw(5, 27, ["..3443..", "...33..."], k)
    for u in (26, 38):
        s.box(u, 22, 3, 9, 3, skin, 1.4, 3.6)
        for x in range(12):
            s.put(u + x, 33, tone(skin, 0.8))
    if glove:
        # A sooty glove on one hand and a strap on the other wrist.
        for x in range(12):
            for y in (30, 31, 32, 33):
                s.put(38 + x, y, tone(glove, 3.4 - (y - 30) * 0.7 + (0.4 if x % 3 == 1 else 0)))
            s.put(26 + x, 30, tone(glove, 3 if x % 3 else 2))
        for x in range(3):
            for y in range(3):
                s.put(38 + 6 + x, 22 + y, tone(glove, 0.8))
    s.box(50, 22, 3, 7, 3, skin, 1, 2.8)
    if trousers:
        for x in range(12):
            for y in (25, 26, 27 if x % 4 else 26):
                s.put(50 + x, y, tone(trousers, 3.2 - (y - 25) * 0.8))
    # Belt with a buckle, a rag before it and a pouch.
    s.box(0, 34, 8, 2, 5, belt, 1.6, 3, 0.2)
    b = digits(metal)
    s.draw(5 + 3, 39, ["45", "23"], b)
    for u in (5 + 0, 5 + 6, 18 + 1, 18 + 5):
        s.put(u, 39, metal[4])
    rag = cloth or belt
    for back in (0, 6):
        for x in range(6):
            for y in range(4):
                hem = (3, 4, 4, 3, 4, 2)[x if back == 0 else 5 - x]
                s.put(26 + back + x, 34 + y, tone(rag, 2.7 - y * 0.5 + (0.4 if x % 3 == 1 else 0)) if y < hem else None)
    s.box(38, 34, 2, 3, 1, LEATHER, 1.8, 3.8, 0.2)
    s.box(44, 34, 1, 1, 7, handle, 1.6, 3.4, 0.3, True)
    if hammer:
        s.box(34, 10, 3, 5, 3, metal, 1.4, 3.8, 0.25)
        for x in range(12):
            s.put(34 + x, 13, tone(metal, 4.6))
            s.put(34 + x, 17, tone(metal, 1))
    else:
        s.box(46, 10, 1, 4, 2, metal, 2, 4, 0.2)
        s.box(52, 10, 1, 1, 2, metal, 3, 4.4, 0.2)


def cracks(s, area, count, colors):
    """Thin branching cracks with fire in them."""
    x0, y0, w, h = area
    for _ in range(count):
        x, y = s.rng.randrange(w), s.rng.randrange(h)
        for step in range(s.rng.randint(3, 5)):
            if s.im.getpixel((x0 + x, y0 + y))[3]:
                s.put(x0 + x, y0 + y, colors[1 if step in (1, 2) else 0], True)
            if s.rng.random() < 0.5:
                x = (x + s.rng.choice((-1, 1))) % w
            else:
                y = min(h - 1, y + 1)


HOT = ((0xD9, 0x4E, 0x0E), (0xFF, 0xA8, 0x2E))
BACK, CROWN, BELLY = (18, 27, 8, 6), (7, 0, 10, 7), (5, 27, 8, 5)
CHEEKS = ((0, 7, 7, 4), (17, 7, 7, 4))
NAPE, ARM, OTHER_ARM = (24, 7, 10, 5), (26, 25, 12, 5), (38, 25, 12, 4)


def spots(s, area, count, colors):
    """Freckles of one or two pixels."""
    x0, y0, w, h = area
    for _ in range(count):
        x, y = s.rng.randrange(w), s.rng.randrange(h)
        s.put(x0 + x, y0 + y, s.rng.choice(colors))
        if x + 1 < w and s.rng.random() < 0.4:
            s.put(x0 + x + 1, y0 + y, s.rng.choice(colors))


def bands(s, rows, color):
    """Stripes right round the skull, at these heights, and across the arms."""
    for x in range(34):
        for y in rows:
            if s.im.getpixel((x, 7 + y)) != color and not (7 <= x < 17):
                s.put(x, 7 + y, color)
    for x in range(12):
        s.put(26 + x, 27, color)
        s.put(38 + x, 27, color)
    for y in (1, 4):
        for x in range(10):
            s.put(7 + x, y, color)


def fringe(s, u, v, w, h, colors, seed, wide=True):
    """A hanging sheet with a ragged hem, painted on both of its sides."""
    dice = random.Random(seed)
    hems = [max(1, h - dice.choice((0, 0, 1, 2, 3))) for _ in range(w)]
    lights = [dice.choice((0, 0.5, 1)) for _ in range(w)]
    for back in (0, 1) if wide else (0,):
        for x in range(w):
            at = x if not back else w - 1 - x
            for y in range(h):
                s.put(u + back * w + x, v + y, tone(colors, 3.6 - y * 0.35 - lights[at]) if y < hems[at] else None)


def scarf(s, u, v, h, red):
    s.box(u, v, 8, h, 6, red, 1.4, 3.4, 0.4)
    for x in range(28):
        s.put(u + x, v + 6 + h // 2, tone(red, 1.2 if x % 3 else 2.2))


def goggles(s):
    s.box(34, 43, 3, 3, 1, IRON, 1, 2.4, 0.1)
    s.draw(35, 44, ["343", "3ab", "2aa"], {**digits(IRON), "a": (0x17, 0x22, 0x27), "b": (0x4C, 0x6C, 0x74)})


def tail(s, cloth):
    for back in (0, 4):
        for x in range(4):
            for y in range(6):
                hem = (6, 5, 6, 4)[x if back == 0 else 3 - x]
                s.put(34 + back + x, 47 + y, tone(cloth, 3.2 - y * 0.35 - (x % 2) * 0.4) if y < hem else None)


def bald(s, skin, marks):
    """Nothing on the head but freckles and a shine."""
    spots(s, CROWN, 9, marks)
    for x, y in ((9, 4), (10, 4), (9, 3)):
        s.put(x, y, skin[5])


def mountain(s, look):
    skin = ramp(("4d4a45 716c64 958f85 b5aea3 d1cbc0 ebe7de", "5a4644 806764 a68b86 c5aaa4 decbc4 f3e8e2", "47474d 696a72 8d8f98 aeb0b8 cccfd5 e8eaed", "554c3d 7a6e5a a09379 bfb397 d9cfb6 f0e9d7")[look])
    cloth = ramp(("2c3034 42484e 5b636a 78818a 969fa7 b5bcc2", "3a2c26 544138 71594d 8f7565 ad9382 c9b3a4", "28302c 3d4943 55645c 708177 8d9d93 abb9b0", "38302a 51473e 6d6154 8a7c6c a79986 c3b7a5")[look])
    wool = ramp("8f8a82 aaa59c c3beb5 d8d4cc e9e6e0 f8f6f2")
    body(s, skin, "fire", cloth, LEATHER, IRON, WOOD, look % 2 == 0, cloth, None)
    bald(s, skin, ([skin[2]], [skin[2], skin[5]], [skin[2]], [skin[1], skin[2]])[look])
    if look == 0:
        fringe(s, 0, 50, 4, 6, wool, 21)
        # Lichen, as on old stone.
        for area in (CROWN, BACK, ARM):
            spots(s, area, 4, [(0x9A, 0xA5, 0x78), (0xB4, 0xBC, 0x92)])
    elif look == 1:
        s.box(0, 55, 9, 3, 5, wool, 2.2, 4.4, 0.7)
        for x in range(28):
            if x % 3 == 1:
                s.put(x, 62, tone(wool, 1))
    elif look == 2:
        scarf(s, 0, 53, 3, ramp("1b2a44 28406a 385a8e 5079ae 7a9cc6 a9c1dc"))
        # An old scar across the brow.
        for x, y in ((9, 7), (10, 8), (10, 9)):
            s.put(x, y, skin[1])
    else:
        s.box(34, 43, 1, 3, 1, TEETH, 2, 5, 0.1)
        bands(s, (1,), skin[2])
        spots(s, CHEEKS[0], 5, [skin[2]])
        spots(s, CHEEKS[1], 5, [skin[2]])


def mesa(s, look):
    skin = ramp(("4a2313 6f3a1e 95552c b8743f d19558 e6b97d", "44200f 6b351a 8d4b25 ab6635 c78648 dfab70", "4c1f14 742f1c 9c4526 bd6236 d58450 e9ad7e",
                 "4e2a14 774522 9e6432 bf8447 d6a363 e9c48b")[look])
    cloth = ramp("54402a 7c6340 a3885a c4ab78 dcc797 eee0b8")
    red = ramp("421510 641f17 8a2f20 ab4730 c4664a d98a6b")
    teal = ramp("12302f 1c4744 2b625d 418079 62a097 8dc0b5")
    body(s, skin, "fire", (cloth, LEATHER, None, red)[look], LEATHER, IRON, WOOD, look % 2 == 0, LEATHER, LEATHER)
    if look == 0:
        s.box(0, 41, 10, 3, 7, cloth, 1.6, 3.8, 0.2)
        for face, (x0, y0, w, h) in s.faces(0, 41, 10, 3, 7).items():
            if face in ("front", "back", "left", "right"):
                for x in range(w):
                    s.put(x0 + x, y0 + (x // 4 + (1 if face in ("front", "left") else 0)) % 3, tone(cloth, 1.4))
        for y in range(7):
            for x in range(10):
                s.put(7 + x, 41 + y, tone(cloth, 3.8 if (x + y) % 4 else 2.2))
        tail(s, cloth)
        scarf(s, 0, 53, 3, red)
    elif look == 1:
        bald(s, skin, [skin[4], skin[2]])
        s.box(30, 54, 8, 2, 6, teal, 1.4, 3.6, 0.4)
    elif look == 2:
        # The bands of the canyon, painted across head and arms, and black hair in a knot.
        bands(s, (1,), tone(cloth, 4))
        spots(s, BELLY, 7, [cloth[4]])
        s.box(0, 41, 10, 1, 7, red, 2.4, 3.8, 0.4)
        for x in range(34):
            if x % 4 == 1:
                s.put(x, 48, cloth[4])
        s.box(0, 50, 3, 4, 3, ramp("17110f 251b18 352823 483831 5f4c43 7a655a"), 1.2, 3.6, 0.5, True)
        for x in range(12):
            s.put(x, 56, tone(red, 3))
        tail(s, red)
    else:
        s.box(0, 41, 10, 2, 7, LEATHER, 1.8, 3.6, 0.3)
        for y in range(7):
            s.put(7 + 4, 41 + y, LEATHER[1])
            s.put(7 + 5, 41 + y, LEATHER[4])
        s.box(44, 41, 1, 4, 4, LEATHER, 1.4, 3.4, 0.3)
        goggles(s)
        scarf(s, 0, 53, 3, cloth)
    if look == 0:
        goggles(s)
    if look in (1, 3):
        spots(s, CHEEKS[0], 5, [skin[4]])
        spots(s, CHEEKS[1], 5, [skin[4]])


def cold(s, look):
    skin = ramp(("2c3843 43525f 5e707e 7b8f9c 9aadb8 bccbd2", "303a4c 48566c 64758c 8193a9 a0b0c2 c1cedb", "2a3d44 3f5a62 587b84 759aa2 96b6bb b9d1d3", "2b3140 414a5e 5b667e 78849c 97a2b7 b9c2d1")[look])
    fur = ramp(("3f3129 5b483b 7a6453 a08a75 cdbdaa efe6d8", "8d9aa4 a4b0b8 bbc5cb d0d8dc e3e8ea f6f9f9", "33302f 4b4745 67625f 87817c b9b4ae ece9e4", "2f231d 46352b 60493b 7d6350 b8a48f ebe0d0")[look])
    coat = ramp(("231d22 36303a 4c4652 645e6c 7d7886 98949f", "2c2620 43392f 5c4f41 776756 93826e af9f8a", "1f2937 2f3c50 43536b 5a6c86 7687a0 97a5ba", "2f1d1f 482c2e 633e40 7f5455 9a6f6e b58f8c")[look])
    body(s, skin, "fire", coat, LEATHER, IRON, WOOD, look % 2 == 0, coat, fur)
    s.box(0, 55, 9, 3, 5, fur, 2.2, 4.2, 0.7, True)
    for x in range(28):
        if x % 3 == 1:
            s.put(x, 62, tone(fur, 1.6))
    if look in (0, 3):
        s.box(0, 41, 10, 8, 6, fur, 0.8, 2.4, 0.5, True)
        # Light fur all round the opening, which is all of the front that shows.
        x0, y0, w, h = s.faces(0, 41, 10, 8, 6)["front"]
        for y in range(h):
            for x in range(w):
                s.put(x0 + x, y0 + y, tone(fur, 5 if (x + y) % 3 else 4.2))
        for face, edge in (("right", 5), ("left", 0)):
            x0, y0, w, h = s.faces(0, 41, 10, 8, 6)[face]
            for y in range(h):
                s.put(x0 + edge, y0 + y, tone(fur, 5 if y % 3 else 4.2))
        for x in range(10):
            s.put(6 + x, 46, tone(fur, 5 if x % 3 else 4.2))
    if look == 1:
        bald(s, skin, [skin[2]])
    if look == 2:
        s.box(0, 41, 10, 4, 8, coat, 1.6, 3.6, 0.4)
        s.box(38, 41, 10, 2, 1, fur, 3.6, 4.8, 0.6)
        s.box(40, 45, 1, 5, 4, fur, 2.2, 4.4, 0.7)
    if look == 3:
        antler = ramp("3b2b20 57422f 755c42 927757 b09672 cdb794")
        s.box(40, 43, 1, 6, 1, antler, 1.4, 4.4, 0.2)
        s.box(46, 43, 3, 1, 1, antler, 2.6, 4, 0.2)
        s.box(56, 43, 1, 2, 1, antler, 3.4, 4.8, 0.2)
        spots(s, CHEEKS[0], 4, [skin[5]])
        spots(s, CHEEKS[1], 4, [skin[5]])
    s.box(34, 43, 1, 4, 1, TEETH, 2, 5, 0.1)


def swamp(s, look):
    skin = ramp(("3f4a33 5c6a49 7e8f66 a1b385 c1d0a6 dce6c6", "444b35 646d4d 88926b acb68c cbd3ae e4e9cd", "384a38 526a50 728d6f 94ae8f b5caaf d4e2cf", "474a30 696d46 8f9462 b3b884 d0d4a7 e7eac8")[look])
    cloth = ramp(("2b2a1e 40402d 58583f 727254 8e8e6e abab8c", "33241b 4b3628 664b38 82644c 9e8067 bb9f87", "26302a 39473e 506055 6a7b6f 88998c a7b6aa", "2b2a1e 40402d 58583f 727254 8e8e6e abab8c")[look])
    moss = ramp("223a14 33531d 48702a 60903a 80ac52 a5c878")
    body(s, skin, "fire", cloth, LEATHER, IRON, WOOD, look % 2 == 0, cloth, None)
    # Darker freckles, as frogs have.
    for area, count in ((CROWN, 9), (BACK, 6), (*CHEEKS[:1], 4), (CHEEKS[1], 4), (NAPE, 6), (ARM, 7), (OTHER_ARM, 6)):
        spots(s, area, count + look % 2 * 2, [skin[2], mix(skin[2], moss[3], 0.5)])
    if look < 3:
        bald(s, skin, ([skin[2]], [mix(skin[2], moss[3], 0.5)], [skin[2]])[look])
    if look == 1:
        fringe(s, 0, 50, 8, 5, moss, 5)
    elif look == 2:
        # Larger dark patches, as a toad has.
        for x, y in ((8, 1), (13, 4), (20, 28), (23, 30), (28, 27), (41, 28), (29, 9)):
            for dx in (0, 1):
                for dy in (0, 1):
                    s.put(x + dx, y + dy, skin[1 + (dx + dy) % 2])
    elif look == 3:
        s.box(0, 41, 10, 1, 7, moss, 2, 3.8, 0.8)
        fringe(s, 0, 57, 6, 5, moss, 7)
        fringe(s, 14, 57, 6, 5, moss, 8)
        fringe(s, 28, 51, 10, 6, moss, 9)
        for x in range(0, 10, 3):
            s.put(7 + x, 49, None)
        spots(s, (7, 41, 10, 7), 3, [(0xE8, 0x9A, 0xC0)])


def pale(s, look):
    skin = ramp(("3c4a4e 576a6e 778c8f 98adad b9caca d9e5e3", "434a4e 60696d 828c8f a4aeae c4cccb e0e6e4", "36474f 50666f 6f8791 90a8b0 b2c6cc d4e2e5", "46504f 647170 879493 a9b5b3 c8d1cf e4eae8")[look])
    cloth = ramp(("2f2a30 454047 5f5961 7b757d 98929a b5b0b6", "3a3532 544d49 70685f 8d857b aaa298 c6bfb6", "2d2f33 43464b 5c6066 777b81 94989d b1b5b8", "2f2a30 454047 5f5961 7b757d 98929a b5b0b6")[look])
    moss = ramp("4f5a55 6a7670 86928b a2ada6 bfc8c1 dbe1db")
    resin = ramp("7a2c08 a8420c d65f12 f28120 ffa648 ffd08a")
    body(s, skin, "pale", cloth, LEATHER, IRON, ramp("4a4442 625b58 7c7470 979089 b2aca5 cdc8c1"), look % 2 == 0, cloth, None)
    if look % 2 == 0:
        fringe(s, 0, 50, 8, 5, moss, 11 + look)
    if look == 0:
        spots(s, CROWN, 10, [moss[4], moss[5]])
        spots(s, BACK, 5, [moss[4]])
    elif look == 1:
        s.box(0, 41, 10, 1, 6, moss, 2.4, 4.2, 0.8)
        fringe(s, 28, 51, 10, 6, moss, 12)
        for x in range(1, 10, 3):
            s.put(6 + x, 47, None)
    elif look == 2:
        # Resin seeps from it and still glows a little.
        for u, w, d in ((0, 3, 3), (12, 2, 2)):
            s.box(u, 41, w, 1, d, resin, 1.8, 4, 0.5)
            for x in range(w):
                s.put(u + d + x, 41, resin[4], True)
        for area, count in ((BACK, 2), (CHEEKS[1], 1), (ARM, 2), (BELLY, 1), (NAPE, 2)):
            cracks(s, area, count, (resin[2], resin[4]))
    else:
        petal = ramp("6d6a78 8b8896 aaa7b3 c6c4cc dddce1 f3f3f4")
        s.box(4, 41, 5, 1, 5, petal, 2, 3.6, 0.3)
        s.draw(9, 41, [" 454 ", "45354", "53335", "45354", " 454 "], digits(petal))
        s.draw(14, 41, [" 232 ", "23132", "31113", "23132", " 232 "], digits(petal))
        s.box(24, 41, 2, 1, 2, resin, 2, 4, 0.2)
        for x in range(2):
            for y in range(2):
                s.put(26 + x, 41 + y, resin[4 + (x + y) % 2], True)
        s.draw(34, 43, ["4 3", "343", " 2 "], digits(moss))
        s.draw(37, 43, ["3 4", "343", " 2 "], digits(moss))
        spots(s, CHEEKS[0], 4, [skin[2]])
        spots(s, CHEEKS[1], 4, [skin[2]])


def nether(s, look):
    skin = ramp(("2a0f0e 451a18 652724 853632 a24a42 bd6758", "330d0d 541614 781f1b 9c2d26 bb4437 d4664f", "2a0d14 45161f 65212c 852f3b a24350 bd616a", "2e1410 4d221a 6f3325 904735 ac5f49 c57e64")[look])
    body(s, skin, "fire", None, LEATHER, GOLD if look % 2 == 0 else IRON, WOOD, look % 2 == 0, LEATHER, LEATHER, look in (0, 2))
    horn = ramp(("1f1716 352826 4f3d38 6f5a50 937c6d b8a48f", "4a3d30 675643 857159 a48e72 c1ad8f dccbb0", "17121a 27202a 3a313d 504553 6a5e6c 877b88", "1f1716 352826 4f3d38 6f5a50 937c6d b8a48f")[look])
    for area, count in ((BELLY, 3), (BACK, 3), (CHEEKS[0], 2), (CHEEKS[1], 2), (ARM, 3), (OTHER_ARM, 2), (NAPE, 3), (CROWN, (3, 5, 2, 4)[look])):
        cracks(s, area, count, HOT)
    if look == 0:
        s.box(0, 41, 2, 5, 2, horn, 1.2, 3.6, 0.2)
        s.box(8, 41, 2, 3, 1, horn, 3.2, 4.8, 0.2)
    elif look == 1:
        s.box(0, 41, 4, 2, 2, horn, 1.4, 3, 0.3)
        s.box(12, 41, 2, 5, 1, horn, 2, 4.8, 0.2)
    elif look == 2:
        s.box(0, 41, 2, 2, 5, horn, 1.8, 3.8, 0.3)
        s.box(14, 41, 2, 5, 2, horn, 1.6, 3.4, 0.3)
        s.box(22, 41, 1, 2, 3, horn, 2.6, 4.6, 0.2)
        # Rings round the horns.
        for z in (1, 3):
            for y in (46, 47):
                s.put(z, y, horn[1])
                s.put(7 + z, y, horn[1])
            s.put(5, 41 + z, horn[1])
            s.put(6, 41 + z, horn[1])
    else:
        for u, h in ((0, 4), (8, 3), (16, 2)):
            s.box(u, 41, 2, h, 2, horn, 1.4, 4, 0.3)
            for x in (1, 4, 6):
                s.put(u + x, 42 + h, HOT[0], True)
        s.box(24, 41, 1, 2, 1, horn, 2.6, 4.6, 0.2)


def soul(s, look):
    skin = ramp(("241b17 382b25 4e3e36 665349 7f6a5e 998477", "1e1a1b 302a2b 443c3c 5a504f 726765 8d817e", "1b1d1f 2b2f31 3e4346 545a5d 6d7477 899093", "2a1d14 402d1f 58402e 70553f 8a6d55 a48970")[look])
    body(s, skin, "soul", ramp("191c1f 282d31 3a4146 50585e 6a7379 879095") if look == 2 else None, LEATHER, BONE, BONE, look % 2 == 0, ramp("191310 2a201b 3c2f28 4f4037 635247 786658"))
    if look == 3:
        s.box(0, 41, 5, 3, 7, BONE, 2, 4.2, 0.4)
        s.draw(7, 48, ["34442", "4432 ", "31  1"], digits(BONE))
        s.draw(0, 50, ["323 3  "], digits(BONE))
        for y in range(7):
            if y % 3 != 1:
                s.put(7 + 4, 41 + y, BONE[1])
    elif look == 1:
        bald(s, skin, [skin[1], skin[2]])
    else:
        s.box(0, 41, 10, 3, 7, BONE, 2, 4.2, 0.4)
        # The brow of some larger beast: two hollows for the eyes to look out below, and a seam.
        s.draw(7, 48, ["3444224443", "4432114334", "3  .11.  3"], digits(BONE))
        s.draw(0, 50, ["323 3  "], digits(BONE))
        s.draw(17, 50, ["  3 323"], digits(BONE))
        s.draw(24, 50, ["33 332 33 "], digits(BONE))
        for y in range(7):
            s.put(12, 41 + y, BONE[1])
    if look == 2:
        s.box(0, 51, 1, 3, 2, BONE, 1.8, 4.4, 0.3)
        s.box(8, 51, 1, 5, 1, BONE, 1.6, 4.4, 0.2)
        cracks(s, BACK, 3, EYES["soul"][:2])
        cracks(s, ARM, 3, EYES["soul"][:2])
        cracks(s, NAPE, 2, EYES["soul"][:2])
    else:
        if look != 1:
            s.box(0, 51, 2, 2, 5, BONE, 1.6, 3.6, 0.3)
            s.box(14, 51, 1, 3, 1, BONE, 3.4, 4.8, 0.1)
        # Ribs, with nothing between them.
        x0, y0 = 18, 51
        s.box(x0, y0, 8, 5, 5, BONE, 2.4, 3.8, 0.3)
        for x in range(26):
            for y in range(5):
                front = 5 <= x < 13
                back = 18 <= x
                spine = back and x in (21, 22)
                chest = front and x in (8, 9) and y < 4
                if y % 2 and not spine and not chest or front and y == 4 and 7 <= x <= 10:
                    s.put(x0 + x, y0 + 5 + y, None)
        for x in range(16):
            for y in range(5):
                s.put(x0 + 5 + x, y0 + y, None)
    if look > 1:
        s.box(34, 43, 4, 3, 4, BONE, 1.8, 4, 0.4)
        for x in (1, 6, 10, 13):
            s.put(34 + x, 48, BONE[0])
            s.put(34 + x, 49, BONE[1])
    else:
        s.box(44, 51, 3, 4, 3, IRON, 0.8, 2.4, 0.2)
        flame = EYES["soul"]
        for side in range(4):
            s.put(44 + side * 3 + 1, 55, flame[1], True)
            s.put(44 + side * 3 + 1, 56, flame[2], True)


# The spawn egg: its ears stand out, its eyes glow, and it wears a leather apron.
EGG = """
................
......dddd......
.....deeedd.....
.a..deeeeedd..a.
.cb.deeeedddcbc.
.dccdeeedddcccd.
..dcoooddooocc..
...cofgcogfoc...
...ccffccffcb...
...cccccccccb...
...cohhhhhhob...
...chohhohobb...
...mnnnnnnnmm...
....mnnpnnmm....
.....mmmmmm.....
................
"""
EGG_COLORS = {**dict(zip("abcde", ramp("2f3a1c 46562a 61753a 7d934c 9bb066"))), "o": (0x24, 0x1A, 0x14), "h": TEETH[4], "f": EYES["fire"][0], "g": EYES["fire"][2],
              "m": LEATHER[1], "n": LEATHER[3], "p": GOLD[4]}


def egg():
    picture = Image.new("RGBA", (16, 16))
    for y, row in enumerate(EGG.split()):
        for x, letter in enumerate(row):
            if letter != ".":
                picture.putpixel((x, y), (*EGG_COLORS[letter], 255))
    return picture


KINDS = [mountain, mesa, cold, swamp, pale, nether, soul]
LOOKS = 4

if __name__ == "__main__":
    egg().save(OUT.parent.parent / "item/gremlin_spawn_egg.png")
    OUT.mkdir(parents=True, exist_ok=True)
    for i, kind in enumerate(KINDS):
        for look in range(LOOKS):
            sheet = Sheet(100 + 10 * i + look)
            kind(sheet, look)
            sheet.im.save(OUT / f"{kind.__name__}_{look + 1}.png")
            sheet.glow.save(OUT / f"{kind.__name__}_{look + 1}_glow.png")

"""Draws the wood, leaves and saplings of the three trees. Used by make_plant_textures.py."""
import math

from PIL import Image

from plant_canvas import BROWN, DEEP, GREEN, Canvas, ramp

BARK = {
    "willow": ramp("3f3a30", "565042", "6f6856", "8a826c"),
    "palm": ramp("6b5136", "8a6c48", "a5855b", "bd9d70"),
    "baobab": ramp("7a6a66", "938179", "aa988d", "c0afa2"),
}
INSIDE = {
    "willow": ramp("8b7f4e", "a89a62", "bfb277", "d2c68e"),
    "palm": ramp("a57a45", "c4975c", "d9b077", "e8c891"),
    "baobab": ramp("8f5f56", "ad786c", "c39083", "d5a799"),
}
LEAF = {
    "willow": ramp("4f6b2a", "6b8a38", "8aa94c", "adc76b"),
    "palm": ramp("2c6b2a", "3d8a36", "58a944", "85c95e"),
    "baobab": ramp("4a5f22", "61792d", "7b943c", "9aaf55"),
}


def bark(c, wood):
    tones = BARK[wood]
    for y in range(16):
        for x in range(16):
            if wood == "willow":  # deep furrows that wander sideways
                wave = (x + round(math.sin(y / 16 * 2 * math.pi) * 1.4)) % 4
                tone = 0 if wave == 0 and (y + x) % 7 else 3 if wave == 1 else 2 if wave == 2 else 1
            elif wood == "palm":  # rings left by old fronds
                ring = (y + abs(x % 8 - 4)) % 8
                tone = (0, 3, 2, 2, 1, 2, 1, 1)[ring] if c.rnd.random() < 0.9 else 1
            else:  # smooth skin with a few folds
                tone = 2 if c.rnd.random() < 0.8 else c.rnd.choice((1, 3))
                fold = (x + round(math.sin(y / 16 * 2 * math.pi + x // 8) * 0.8)) % 8
                tone = 0 if fold == 0 and y % 16 not in (4, 5, 12) else 3 if fold == 1 and c.rnd.random() < 0.6 else tone
            c.dot(x, y, tones[tone])


def stripped(c, wood):
    tones = INSIDE[wood]
    for x in range(16):
        streak = c.rnd.choice((1, 2, 2, 3))
        for y in range(16):
            tone = streak if c.rnd.random() < 0.86 else 2
            if wood == "palm" and (x * 3 + y * 5) % 11 == 0:
                tone = 0
            c.dot(x, y, tones[tone])


def rings(c, wood, rim):
    tones = INSIDE[wood]
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                c.dot(x, y, rim[1 if (x + y) % 3 else 0])
            elif wood == "palm":  # palms have no rings, only fibres
                c.dot(x, y, tones[0 if edge > 1 and c.rnd.random() < 0.14 else 1 if edge == 1 else 2])
            elif wood == "baobab":  # spongy, with wide pale rings
                c.dot(x, y, tones[1 if edge in (1, 4, 5) else 3 if edge == 7 or c.rnd.random() < 0.12 else 2])
            else:
                c.dot(x, y, tones[1 if edge % 2 else 2 if edge < 6 else 3])


def planks(c, wood):
    tones = INSIDE[wood]
    joints = {"willow": (4, 11, 7, 14), "palm": (9, 2, 13, 6), "baobab": (12, 6, 1, 9)}[wood]
    for y in range(16):
        row = y // 4
        for x in range(16):
            tone = 2 if (x + row * 5) % 7 > 1 else 3
            if y % 4 == 3:
                tone = 0
            elif x == joints[row]:
                tone = 1 if y % 4 else 0
            elif c.rnd.random() < 0.2:
                tone = 1
            elif wood == "palm" and (x * 3 + y * 5) % 13 == 0:
                tone = 0
            c.dot(x, y, tones[tone])
    if wood == "baobab":
        for x, y in ((4, 1), (10, 9)):
            c.stamp("11/10", x, y, tones)


def framed(c, wood, y0, y1):
    tones = INSIDE[wood]
    for y in range(y0, y1):
        for x in range(16):
            edge = min(x, 15 - x, y - y0, y1 - 1 - y)
            if edge == 0:
                c.dot(x, y, tones[0])
            elif edge == 1:
                c.dot(x, y, tones[3] if x == 1 or y == y0 + 1 else tones[1])
            else:
                c.dot(x, y, tones[2 if c.rnd.random() < 0.85 else 1])


def clear(c, x, y):
    c.img.putpixel((x, y), (0, 0, 0, 0))


def slats(c, wood, y0, y1):
    for y in range(y0, y1):
        for x in range(3, 13):
            c.dot(x, y, INSIDE[wood][(3, 2, 0)[(y - y0) % 3]])


def lattice(c, wood, y0, y1):
    for y in range(y0, y1):
        for x in range(3, 13):
            if (x - 3) % 5 in (4,) or (y - y0) % 5 == 4:
                c.dot(x, y, INSIDE[wood][1])
            elif (x - 3) % 5 == 0 and (y - y0) % 5 == 0:
                c.dot(x, y, INSIDE[wood][3])
            else:
                clear(c, x, y)


def trapdoor(c, wood):
    framed(c, wood, 0, 16)
    if wood == "willow":
        lattice(c, wood, 3, 13)
    elif wood == "palm":
        slats(c, wood, 3, 13)
    else:
        for i in range(3, 13):
            c.dot(i, i, INSIDE[wood][0])
            c.dot(15 - i, i, INSIDE[wood][0])
            c.dot(i, i - 1, INSIDE[wood][3])
        for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
            clear(c, x, y)


def door(c, wood):
    framed(c, wood, 0, 32)
    tones = INSIDE[wood]
    if wood == "willow":
        lattice(c, wood, 3, 13)
        for y in range(17, 29):
            for x in range(3, 13):
                c.dot(x, y, tones[(0, 2, 3, 2, 1)[(x - 3) % 5]])
    elif wood == "palm":
        slats(c, wood, 3, 15)
        slats(c, wood, 18, 30)
    else:
        for y in range(2, 30):
            for x in (4, 8, 12):
                c.dot(x, y, tones[0])
        for y in (6, 7, 24, 25):
            for x in range(2, 14):
                c.dot(x, y, BARK[wood][1 if y % 2 else 2])
        for y in range(9, 14):
            for x in range(5, 11):
                d = (x - 7.5) ** 2 + (y - 11) ** 2
                if d < 5:
                    clear(c, x, y)
                elif d < 10:
                    c.dot(x, y, tones[0])
    for y in (16, 17):
        c.dot(13, y, ramp("5a5a5a", "8f8f8f")[y % 2])


def leaves(c, wood):
    tones = LEAF[wood]
    if wood == "willow":  # narrow strands hanging down
        for x in range(16):
            start = c.rnd.randrange(16)
            for i in range(14 if x % 3 else 10):
                y = (start + i) % 16
                c.dot(x, y, tones[0 if i > 11 else 3 if i % 5 == 0 else 2 if x % 3 == 1 else 1])
    elif wood == "palm":  # blades slanting off two ribs
        for y in range(16):
            for x in range(16):
                rib = x % 8
                slant = (y + abs(rib - 4)) % 4
                if rib == 4:
                    c.dot(x, y, tones[3])
                elif slant < 3:
                    c.dot(x, y, tones[(2, 1, 0)[slant]])
    else:  # round leaflets in clumps
        for y in range(16):
            for x in range(16):
                if c.rnd.random() < 0.4:
                    c.dot(x, y, tones[0])
        for _ in range(17):
            x, y = c.rnd.randrange(16), c.rnd.randrange(16)
            for dx, dy, tone in ((1, 0, 3), (0, 1, 2), (1, 1, 2), (2, 1, 1), (1, 2, 1)):
                c.dot((x + dx) % 16, (y + dy) % 16, tones[tone])


def sapling(c, wood):
    tones = LEAF[wood]
    if wood == "willow":
        c.line([(8, 15), (8, 3)], BROWN)
        for x, top, length in ((3, 5, 7), (5, 3, 9), (7, 1, 5), (10, 2, 9), (12, 5, 6)):
            c.line([(8, 3), (x, top)], BROWN)
            for i in range(length):
                c.dot(x, top + i, tones[3 - i % 3])
                if i % 2:
                    c.dot(x + (1 if x > 8 else -1), top + i, tones[1])
    elif wood == "palm":
        c.stamp(".12./1231/1121/.11.", 6, 12, BROWN)
        for tip in ((1, 9), (2, 4), (7, 1), (13, 3), (14, 9)):
            c.blade((8, 12), tip, 3, tones)
    else:
        c.stamp("..12../.1123./.1223./112233/112223", 5, 11, BARK[wood])
        c.line([(7, 11), (5, 6)], BARK[wood])
        c.line([(8, 11), (11, 5)], BARK[wood])
        c.line([(8, 11), (8, 4)], BARK[wood])
        for x, y in ((2, 4), (6, 1), (10, 3)):
            c.stamp(".232./23332/12121", x, y, tones)


def panel(c, wood, x0, y0, w, h):
    """A board with a dark rim."""
    tones = INSIDE[wood]
    for y in range(h):
        for x in range(w):
            rim = h > 2 and w > 2 and (x in (0, w - 1) or y in (0, h - 1))
            c.dot(x0 + x, y0 + y, tones[1 if rim else 0 if h > 6 and y == h // 2 else 3 if c.rnd.random() < 0.15 else 2])


CHAIN = ramp("2b2f3a", "444a59", "6b7385")


def sign(c, wood):
    """Laid out for vanilla's template_sign: both faces of the board, its edges, and the post on the right."""
    for x, y, w, h in ((0, 0, 24, 2), (0, 2, 24, 12), (24, 2, 2, 12), (0, 16, 24, 12), (24, 16, 2, 12), (0, 28, 24, 2)):
        panel(c, wood, x, y, w, h)
    for y in range(32):
        for x in range(28, 32):
            c.dot(x, y, BARK[wood][1 + (x + y // 3) % 2])


def hanging_sign(c, wood):
    """Laid out for vanilla's template_hanging_sign: the bar at the top left, chains right of it, the board below."""
    panel(c, wood, 0, 0, 16, 4)
    for x, y, w, h in ((0, 4, 16, 2), (16, 4, 4, 2), (0, 7, 16, 2), (16, 7, 4, 2), (0, 9, 16, 4)):
        for dy in range(h):
            for dx in range(w):
                c.dot(x + dx, y + dy, BARK[wood][1 + (dx // 2 + dy) % 2])
    for x, y, w, h in ((2, 14, 14, 2), (0, 16, 2, 10), (2, 16, 14, 10), (16, 16, 2, 10), (18, 16, 14, 10), (2, 26, 14, 2)):
        panel(c, wood, x, y, w, h)
    for x0 in (22, 28):  # single links, alternating flat and edge-on
        for y in range(7, 13):
            if x0 == 22:
                c.dot(x0 + (0 if y % 2 else 2), y, CHAIN[1])
                c.dot(x0 + 1, y, CHAIN[2] if y % 2 else CHAIN[0])
            elif 8 <= y < 12:
                c.dot(x0 + 1, y, CHAIN[1 + y % 2])
    for i in range(6):  # the V of chains under a block
        for x in (21 + i, 31 - i):
            c.dot(x, i, CHAIN[1 + i % 2])


def shelf(c, wood):
    """Laid out for vanilla's template_shelf: front and back above, the four powered back walls below."""
    tones, edge = INSIDE[wood], BARK[wood]
    shade = [tuple(int(v * f) for v in tones[0][:3]) for f in (0.48, 0.62, 0.72)]

    def niche(x0, y0, w, h):
        """A hollow, darkest under its upper edge, with upright boards at the back."""
        for y in range(h):
            for x in range(w):
                c.dot(x0 + x, y0 + y, shade[0 if y == 0 else 1 if (x0 + x) % 4 == 3 else 2])

    for x0 in (0, 16):
        for y in range(16):
            for x in range(16):
                c.dot(x0 + x, y, tones[1 if y in (3, 15) else 3 if y in (0, 12) else 3 if c.rnd.random() < 0.12 else 2])
    for y in (1, 13):  # pegs holding the lips on
        for x in (2, 13):
            c.dot(x, y, edge[1])
            c.dot(x, y + 1, edge[2])
    for x in (1, 6, 11):
        niche(x, 4, 4, 7)
    for x in range(16):
        c.dot(x, 11, tones[1])
    for x0, y0, left, right in ((0, 16, 1, 0), (16, 16, 0, 1), (0, 24, 0, 0), (16, 24, 1, 1)):
        niche(x0, y0, 16, 7)
        for x in range(16):
            c.dot(x0 + x, y0 + 7, tones[1])
        for y in range(8):
            if left:
                c.dot(x0, y0 + y, tones[2])
            if right:
                c.dot(x0 + 15, y0 + y, tones[2])


def boat(c, wood):
    """Planks all over, each board shaded along its length. The hull's parts lie in bands from the top."""
    tones = INSIDE[wood]
    for y in range(64):
        for x in range(128):
            seam = y % 4 == 3
            c.dot(x, y, tones[0 if seam else 1 if (x + y // 4 * 9) % 23 == 0 or c.rnd.random() < 0.12 else 3 if y % 4 == 0 and c.rnd.random() < 0.5 else 2])
    for y in range(40):  # oars
        for x in range(62, 128):
            c.dot(x, y, BARK[wood][2 if (x + y) % 5 else 1])


def chest_boat(c, wood):
    boat(c, wood)
    oak = ramp("5b3f1c", "7f5a2a", "a5783a", "b98a4a")
    for y in range(59, 96):
        for x in range(48):
            edge = x % 12 in (0, 11) or y in (59, 75, 76, 95)
            c.dot(x, y, oak[0 if edge else 2 if (x + y * 3) % 7 else 1])
    for y in range(59, 64):
        for x in range(6):
            c.dot(x, y, ramp("4a4a4a", "8c8c8c", "c4c4c4")[(x + y) % 3])


def sign_icon(c, wood):
    tones = INSIDE[wood]
    c.line([(7, 11), (7, 15)], BARK[wood])
    c.line([(8, 11), (8, 15)], BARK[wood][1:])
    panel(c, wood, 1, 2, 14, 9)
    for x in range(3, 13):
        if x != 8:
            c.dot(x, 4, tones[0])
        if x < 11:
            c.dot(x, 8, tones[0])


def hanging_sign_icon(c, wood):
    for x in (3, 12):
        for y in range(1, 5):
            c.dot(x, y, CHAIN[1 + y % 2])
    c.line([(1, 0), (14, 0)], BARK[wood][1:])
    panel(c, wood, 1, 5, 14, 9)
    for x in range(4, 12):
        c.dot(x, 7, INSIDE[wood][0])
        if x != 7:
            c.dot(x, 11, INSIDE[wood][0])


def boat_icon(c, wood, chest=False):
    tones = INSIDE[wood]
    if chest:
        c.stamp("22222222/21111112/20033002/21111112", 4, 2, ramp("5b3f1c", "8a622e", "b98a4a", "c4c4c4"))
    c.line([(1, 3), (5, 8)], BARK[wood][1:])
    c.line([(14, 3), (10, 8)], BARK[wood][1:])
    c.stamp("3..............3/33............33/2333333333333332/1222222222222221/.12222222222221./..111111111111../...0000000000...", 0, 6, tones)


def sign_screen(c, wood):
    """The board and post shown while writing on a sign."""
    panel(c, wood, 0, 0, 24, 12)
    for y in range(12, 26):
        for x in range(11, 13):
            c.dot(x, y, BARK[wood][1 + (x + y // 3) % 2])


def hanging_sign_screen(c, wood):
    for x0 in (3, 10):
        for y in range(6):
            c.dot(x0 + (0 if y % 2 else 2), y, CHAIN[1])
            c.dot(x0 + 1, y, CHAIN[2] if y % 2 else CHAIN[0])
    panel(c, wood, 1, 6, 14, 10)


def register(textures):
    def add(kind, name, draw, wood, height=16, width=16):
        def make():
            c = Canvas(name, height, width)
            draw(c, wood)
            return c.img
        textures[(kind, name)] = (make, height)

    for wood in BARK:
        add("block", f"{wood}_log", bark, wood)
        add("block", f"{wood}_log_top", lambda c, w: rings(c, w, BARK[w]), wood)
        add("block", f"stripped_{wood}_log", stripped, wood)
        add("block", f"stripped_{wood}_log_top", lambda c, w: rings(c, w, INSIDE[w]), wood)
        add("block", f"{wood}_planks", planks, wood)
        add("block", f"{wood}_trapdoor", trapdoor, wood)
        add("block", f"{wood}_leaves", leaves, wood)
        add("block", f"{wood}_sapling", sapling, wood)
        add("block", f"{wood}_door", door, wood, 32)
        add("block", f"{wood}_sign", sign, wood, 32, 32)
        add("block", f"{wood}_hanging_sign", hanging_sign, wood, 32, 32)
        add("block", f"{wood}_shelf", shelf, wood, 32, 32)
        add("gui/signs", wood, sign_screen, wood, 26, 24)
        add("gui/hanging_signs", wood, hanging_sign_screen, wood)
        add("item", f"{wood}_sign", sign_icon, wood)
        add("item", f"{wood}_hanging_sign", hanging_sign_icon, wood)
        add("item", f"{wood}_boat", boat_icon, wood)
        add("item", f"{wood}_chest_boat", lambda c, w: boat_icon(c, w, True), wood)
        add("entity/boat", wood, boat, wood, 64, 128)
        add("entity/chest_boat", wood, chest_boat, wood, 128, 128)

        def icon(name=f"{wood}_door", wood=wood):
            c = Canvas(name, 32)
            door(c, wood)
            out = Image.new("RGBA", (16, 16))
            out.paste(c.img.resize((8, 16), Image.NEAREST), (4, 0))
            return out
        textures[("item", f"{wood}_door")] = (icon, 16)

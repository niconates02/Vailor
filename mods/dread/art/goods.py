"""Trophies, what is made of them, and what keeps the horrors out. Small things are drawn pixel by pixel: each letter is a colour."""
import math
import random

from PIL import Image

from canvas import box, save, vary

ITEMS = {
    # Torn down one side, folded once, written on in haste.
    "torn_page": ({
        "k": (86, 70, 50), "d": (150, 128, 94), "m": (190, 170, 130), "l": (212, 196, 158), "h": (230, 218, 186), "i": (52, 42, 44), "j": (104, 82, 72),
    }, """
................
....kkkkkkkk....
...klhhhhhhlk...
....khijijhhk...
...klhhhhhhlk...
..kmhjiijihhk...
...klhhhhhhlk...
...kmmmmmmmmk...
....kdjiijidk...
...klllllllmk...
..kmlijjijllk...
...klllllllmk...
....kmjijllk....
...kmlllllmk....
...kkmkkmkkk....
......k..k......
"""),
    # Bound in dark hide, closed with cord, more pages in it than it was made for.
    "night_book": ({
        "k": (20, 18, 24), "d": (36, 34, 46), "m": (52, 50, 66), "l": (72, 70, 90), "p": (196, 180, 142), "q": (150, 132, 98), "s": (138, 110, 70),
        "t": (92, 70, 44), "a": (214, 146, 48), "b": (146, 86, 30),
    }, """
................
....kkkkkkkkk...
...kllmmsmmmmk..
...klmmmsmmmdk..
...kmmmmsmmmdkp.
...kmmbaaabmdk..
...kmbaakaabdkq.
...ksssakasssk..
...kmbaakaabdkp.
...kmmbaaabmdk..
...kmmmmsmmmdkq.
...kmmmmsmmddk..
...kdddddddddk..
...kpqppqpqpqk..
....kkkkkkkkk...
................
"""),
    # An eye cut from resin: a slit of dark in old gold, with reed still stuck to it.
    "amber_eye": ({
        "k": (58, 32, 14), "d": (112, 62, 20), "m": (168, 100, 30), "a": (214, 146, 48), "l": (240, 190, 88),
        "w": (255, 232, 168), "s": (24, 14, 12), "r": (88, 80, 60), "q": (61, 57, 46),
    }, """
................
................
.....kkkkkk.....
...kkdmmmmdkk...
..kdmaalaaamdk..
..kmallssaaamk..
.kdaalwssaaamdk.
.kmaallssalaamk.
.kmaaalssaaaamk.
.kdaaalssaaamdk.
..kmaaassaaamkr.
..kdmaassaamdkrq
...kkdmmmmdkkrq.
..rqqkkkkkk.rq..
.rq........qq...
................
"""),
    # A folded pelt, hair out, with one eyehole that should not be there.
    "borrowed_hide": ({
        "k": (54, 38, 28), "d": (92, 66, 48), "m": (128, 96, 70), "l": (158, 124, 94), "h": (206, 198, 182),
        "g": (176, 164, 144), "p": (188, 128, 112), "q": (146, 92, 82), "s": (26, 18, 18),
    }, """
................
..kk.......kk...
.kmlk.kkk.kldk..
.kdmlkhhhklmdk..
..kdmhhhhhgmk...
...kmhhghhgmk...
...khhgmmhhgk...
..kmhgmssmhgmk..
..kmhhmssmhgmk..
..klhhgmmhhglk..
...kmhhhhhggk...
...kdmlhhgmdk...
..kdmpqmmqpmdk..
..kmpqkddkqpmk..
...kkk.kk.kkk...
................
"""),
    # A knot of mud and root that has not quite stopped.
    "mire_heart": ({
        "k": (28, 22, 22), "d": (48, 40, 34), "m": (68, 57, 46), "l": (90, 76, 60), "g": (74, 86, 44),
        "e": (102, 116, 60), "r": (104, 34, 38), "t": (150, 52, 50), "w": (150, 160, 146),
    }, """
................
......kk..kk....
.....kemkkgek...
......kmmmmk....
....kkmlmmmkk...
...kmlwlmmdmmk..
..kmlwlrmmdrmdk.
..kmllmtrmrmmdk.
..kmgmmmtrtmddk.
..kdmemmrtmmdk..
...kmmgmmrmddk..
...kdmmemmddk...
....kdmmgddk....
.....kddddk.....
......kkek......
........gk......
"""),
    # A thumb latch worn thin by whoever kept trying it.
    # A knot of wood that grew round a hole, the shape of an open mouth.
    "hollow_voice": ({
        "k": (34, 28, 26), "d": (62, 50, 42), "m": (88, 72, 58), "l": (118, 98, 78), "w": (150, 130, 104), "h": (14, 12, 14), "p": (196, 186, 164), "g": (74, 82, 52),
    }, """
................
......kkkk......
....kkmllmkk....
...kmlwwlmmdk...
...klwmmmmldk...
..kmlmkkkkmldk..
..klmkhhhhkmmk..
..klmkhhhhkmdk..
..kmmkhhhhkldk..
..kmlkphhpkmdk..
...kmmkkkkmdk...
...kgmlmmmddk...
....kgmddddk....
.....kkkkkk.....
................
................
"""),
    "worn_latch": ({
        "k": (36, 34, 36), "d": (66, 64, 66), "m": (98, 95, 94), "l": (136, 132, 126), "w": (184, 180, 170),
        "r": (120, 70, 44), "q": (90, 52, 36),
    }, """
................
.....kkkk.......
....kmllmk......
....kldldk......
....kmrlmkkkkk..
.kkkkkmllllllwk.
.kwwllllddddddk.
.kkkkkmdkkkkkk..
....kmlmk.......
....krldkk......
....kmlmmlk.....
....kldkkmlk....
....kmrk.kmk....
....kldkkldk....
....kmlmmdk.....
.....kkkkk......
"""),
    # Burnt rope in a stub of wax. The tip is blue where it should be red.
    "cold_wick": ({
        "k": (32, 28, 30), "d": (58, 50, 50), "m": (88, 78, 74), "w": (206, 198, 176), "v": (170, 160, 138),
        "u": (132, 122, 106), "c": (88, 138, 158), "b": (150, 196, 206),
    }, """
................
..........cb....
.........cbc....
.........kdk....
........kdk.....
.......kmk......
.......kdk......
........kmk.....
.........kdk....
........kmk.....
.....uukdkuu....
....uwwkkwwvu...
....uvwwwwvvu...
...uwuvwwvvvuu..
...uvvuuuuuvwu..
....uuuuuuuuu...
"""),
    # A ring of copper on a stick, the slit still in it.
    "watching_lens": ({
        "k": (84, 40, 26), "c": (150, 78, 52), "o": (194, 108, 74), "n": (228, 148, 108), "d": (150, 92, 28),
        "a": (214, 146, 48), "l": (244, 200, 104), "s": (30, 18, 14), "b": (58, 42, 24), "t": (104, 78, 46), "y": (136, 104, 62),
    }, """
................
.......kkkkk....
.....kknonock...
....knolaaadck..
....koalsaaack..
...konlassaadock
...knolassaaaock
...kooaassaadock
....koaaasadck..
....kocdaadcck..
.....tkkoockk...
....bytkkkk.....
...bytb.........
..bytb..........
.bytb...........
..bb............
"""),
    # A hide with the shoulders cut in. The hood is what is left of a face.
    "borrowed_cloak": ({
        "k": (54, 38, 28), "d": (92, 66, 48), "m": (128, 96, 70), "l": (158, 124, 94), "h": (206, 198, 182),
        "g": (176, 164, 144), "s": (26, 18, 18), "b": (190, 178, 150),
    }, """
................
....kk....kk....
...khgk..khgk...
..khhggkkhhggk..
.klhhhgbbhhggmk.
.kmlhhggghhgmdk.
.kmmkhhhhgdkmdk.
.kddkhhgggmkddk.
..kk.khhhgk.kk..
.....khghgk.....
.....kmhggk.....
.....klmhgk.....
.....kmlmmk.....
.....kdmdmk.....
......kkdk......
........k.......
"""),
    # Soft boots, mud to the ankle, with moss where the seams were.
    "hushed_boots": ({
        "k": (32, 26, 24), "d": (56, 46, 38), "m": (78, 65, 52), "l": (102, 86, 68), "g": (74, 86, 44),
        "e": (104, 118, 62), "w": (188, 180, 160), "v": (150, 142, 124),
    }, """
................
................
................
..kwvk....kwvk..
..kvwk....kvwk..
..kmlk....kmlk..
..kmgk....kgmk..
..kdmk....kmmk..
..kmlk....kmlk..
.kgmek....kemgk.
kmlmmk....kmmlmk
kmemdk....kdmemk
kgdddk....kdddgk
.kkkk......kkkk.
................
................
"""),
    # A rough beam in two iron straps, with the old latch in the middle.
    "door_bar": ({
        "k": (44, 32, 22), "d": (78, 56, 36), "m": (110, 80, 50), "l": (140, 106, 68), "h": (164, 128, 86),
        "e": (40, 38, 42), "i": (82, 80, 84), "j": (128, 124, 122), "r": (120, 70, 44),
    }, """
................
............kkk.
...........khlmk
..........khlmdk
........eejlmdk.
.......eijjidk..
......khjiiie...
.....khlrjie....
....ejlmdre.....
...eijjidk......
..khjiiie.......
.khlmjie........
khlmdke.........
kmmdk...........
.kkk............
................
"""),
    # Thick, pale and cold, and the flame stands as if there were no air.
    "steadfast_candle": ({
        "k": (72, 66, 62), "d": (150, 140, 120), "m": (190, 180, 156), "l": (214, 206, 184), "h": (236, 230, 212),
        "w": (52, 46, 46), "b": (88, 138, 158), "c": (150, 196, 206), "f": (232, 246, 244),
    }, """
.......b........
.......cb.......
......bfc.......
......cfcb......
......cffc......
......bfwb......
.....kkkwkk.....
....klhhwllk....
....khlllmdk....
....khlllmdk....
....kllllmdk....
....klhlmmdk....
....kmlmmddk....
...kdlhmmdmdk...
...kmlmmdmddk...
....kkkkkkkk....
"""),
    # Bones on strings from a crossed stick.
    "bone_chime": ({
        "k": (62, 46, 28), "t": (104, 78, 46), "y": (136, 104, 62), "s": (150, 146, 138), "b": (232, 228, 208),
        "o": (204, 198, 172), "u": (150, 142, 118),
    }, """
.......s........
......ksk.......
.ktytyttytytyk..
.kkkskkskkskkk..
...s...s...s....
...s...s..ouu...
..obu..s..bbu...
..bbo..s...b....
...b..obu..b....
...b..bbo..o....
...o...b..bbu...
..bbu..b..uou...
..uou..o........
.......b........
......bbu.......
......uou.......
"""),
    # A heap of pale dust with cinders in it.
    "hearth_salt": ({
        "k": (112, 106, 104), "d": (156, 150, 146), "m": (196, 191, 184), "l": (224, 220, 212), "w": (246, 243, 236), "c": (52, 48, 50),
    }, """
................
................
................
................
.......ll.......
......lwwm......
.....lwlwlm.....
.....wlcwmd.....
....lwwlmlmd....
...lwlmwlcmdk...
..lwwlwlmlmmdk..
..wlcwlmwlmdmk..
.lwwlmlwlmcmddk.
.mlmlmdmlmdmdkk.
..kdkddkdkdkkk..
................
"""),
    "cortege_lantern": ({
        "k": (44, 48, 54), "d": (72, 78, 86), "m": (104, 112, 120), "l": (142, 150, 156), "p": (150, 178, 176),
        "a": (196, 218, 208), "w": (236, 246, 234),
    }, """
................
.......kk.......
......k..k......
......kllk......
.....kkmmkk.....
....klmmmmdk....
...kkkkkkkkkk...
...kdpaaaapdk...
...kmpawwapdk...
...kmaawwaadk...
...kmaawwaadk...
...kmpawwapdk...
...kdpaaaapdk...
...kkkkkkkkkk...
....kddddddk....
................
"""),
}


def items():
    for name, (colours, rows) in ITEMS.items():
        img = Image.new("RGBA", (16, 16))
        lines = rows.split()
        assert len(lines) == 16 and all(len(line) == 16 for line in lines), (name, [len(line) for line in lines])
        for y, line in enumerate(lines):
            for x, letter in enumerate(line):
                if letter != ".":
                    img.putpixel((x, y), (*colours[letter], 255))
        save(img, f"item/{name}.png")


def chime(rng):
    """Read by chime_model.py: stick on top, string at the right, bone and knob on the left."""
    img = Image.new("RGBA", (16, 16))
    for x in range(12):
        img.putpixel((x, 0), (*vary(rng, [(104, 78, 46), (136, 104, 62)][x % 3 == 1], 8), 255))
    for y in range(4):
        img.putpixel((15, y), (*[(150, 146, 138), (120, 116, 110)][y % 2], 255))
    for y in range(4, 11):
        img.putpixel((0, y), (*vary(rng, (224, 218, 196), 6), 255))
        img.putpixel((1, y), (*vary(rng, (188, 180, 154), 6), 255))
    for top in (4, 8):
        for y in range(top, top + 3):
            for x, colour in enumerate([(236, 232, 214), (214, 208, 186), (176, 168, 142)]):
                img.putpixel((3 + x, y), (*vary(rng, colour, 5), 255))
        img.putpixel((4, top + 1), (150, 142, 118, 255))
    save(img, "block/bone_chime.png")


SALT = [(246, 243, 236), (224, 220, 212), (200, 195, 188), (172, 166, 160)]
CINDER = (70, 64, 64)


def salt(rng):
    """A dot and an arm that reaches north, each of them full, thinning and nearly gone."""
    for wear, left in enumerate((1, 0.62, 0.32)):
        for part in ("dot", "side"):
            img = Image.new("RGBA", (16, 16))
            for y in range(16):
                for x in range(16):
                    if part == "dot":
                        off = max(0, ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 - 2.4) / 2.2
                    else:
                        off = max(0, abs(x - 7.5) - 1.6) / 1.9 if y < 8 else 1
                    if off < 1 and rng.random() < left * (1 - off ** 1.5):
                        shade = CINDER if rng.random() < 0.07 else rng.choices(SALT, (4, 5, 3, 1 + int(3 * off)))[0]
                        img.putpixel((x, y), (*vary(rng, shade, 4), 255))
            save(img, f"block/hearth_salt_{part}{wear}.png")


def lantern(rng):
    """Laid out the way the game's own lantern models read it. Taller panes than a miner's lantern, and a colder light."""
    img = Image.new("RGBA", (16, 16))
    iron, edge, rim = (72, 78, 86), (44, 48, 54), (104, 112, 120)
    glass = [(150, 178, 176), (196, 218, 208), (236, 246, 234)]

    def put(x, y, colour, by=4):
        img.putpixel((x, y), (*vary(rng, colour, by), 255))

    for y in range(2):
        for x in range(1, 5):
            put(x, y, rim if y == 0 else iron)
    for y in range(2, 9):
        for x in range(6):
            if y in (2, 8) or x in (0, 5):
                put(x, y, edge if y == 8 or x == 5 else iron)
            else:
                put(x, y, glass[min(2, (x in (2, 3)) + (4 <= y <= 6))])
    for y in range(9, 15):
        for x in range(6):
            put(x, y, edge if x in (0, 5) or y in (9, 14) else rim if (x + y) % 2 else iron)
    # Chain links: three wide, seen edge on and flat.
    for y in range(1, 12):
        for x in range(11, 14):
            if (x == 12) != ((y - 1) % 5 in (1, 2, 3)):
                put(x, y, iron if x < 13 else edge)
    save(img, "block/cortege_lantern.png")


HIDE, HAIR, DARK = (128, 96, 70), (200, 192, 176), (84, 60, 44)


def worn(rng):
    """What it looks like on a player: the game's armour sheet, 64 by 32. Head at 0,0, legs at 0,16, body at 16,16, arms at 40,16."""
    img = Image.new("RGBA", (64, 32))

    def pelt(ragged, pale=True):
        edges = [rng.randint(0, 3) for _ in range(16)]
        # A pied hide: a few round patches of brown in the pale hair, or the other way about.
        patches = [(rng.uniform(0, 8), rng.uniform(0, 12), rng.uniform(1.4, 2.6)) for _ in range(4)]

        def shade(face, x, y):
            if face == "bottom" or face != "top" and y >= ragged + edges[(x * 3 + len(face)) % 16]:
                return None
            if face != "top" and y >= ragged - 1:
                return vary(rng, DARK, 8)
            spine = face == "back" and x in (3, 4)
            shift = {"front": 0, "back": 3, "left": 5, "right": 1, "top": 2}[face]
            patch = any(((x + shift) % 8 - px) ** 2 + (y - py) ** 2 < size ** 2 for px, py, size in patches)
            return vary(rng, DARK if spine else HIDE if patch == pale else HAIR, 9)
        return shade

    body = pelt(9)

    def torso(face, x, y):
        # Open at the front, tied at the neck.
        if face == "front" and x in (3, 4) and y > 1:
            return None
        if face == "front" and y == 1 and x in (2, 3, 4, 5):
            return (188, 178, 150)
        return body(face, x, y)

    box(img, 16, 16, 8, 12, 4, torso)
    box(img, 40, 16, 4, 12, 4, pelt(4))
    save(img, "entity/equipment/humanoid/borrowed_cloak.png")

    img = Image.new("RGBA", (64, 32))

    def boot(face, x, y):
        if face == "top" or face != "bottom" and y < 7:
            return None
        if face != "bottom" and y == 7:
            return vary(rng, (176, 168, 148), 8)
        mud = (52, 43, 36) if face == "bottom" or y >= 10 else (80, 67, 54)
        return vary(rng, (90, 104, 54) if rng.random() < 0.16 else mud, 7)

    box(img, 0, 16, 4, 12, 4, boot)
    save(img, "entity/equipment/humanoid/hushed_boots.png")


def bar(rng):
    """Read by bar_model.py: the beam's long side in the top six rows, its end below at the left, iron beside that."""
    img = Image.new("RGBA", (16, 16))
    grain = [(140, 106, 68), (110, 80, 50), (122, 90, 57), (104, 75, 47), (116, 85, 54), (78, 56, 36)]
    for y in range(6):
        for x in range(16):
            crack = y == 3 and x in (4, 5, 6, 11, 12)
            img.putpixel((x, y), (*vary(rng, (66, 46, 30) if crack else grain[y], 5), 255))
    for y in range(6):
        for x in range(4):
            ring = max(abs(x - 1.5), abs(y - 2.5) * 0.7)
            img.putpixel((x, 7 + y), (*vary(rng, (150, 116, 76) if ring < 1 else (112, 82, 52) if ring < 1.7 else (84, 60, 38), 5), 255))
    for y in range(9):
        for x in range(6, 14):
            iron = (128, 124, 122) if y in (1,) else (56, 54, 58) if y in (0, 8) or x in (6, 13) else (88, 86, 90)
            if (x, y) in ((8, 4), (11, 4)):
                iron = (150, 146, 140)
            elif rng.random() < 0.08:
                iron = (112, 68, 46)
            img.putpixel((x, 7 + y), (*vary(rng, iron, 5), 255))
    save(img, "block/door_bar.png")


def candle(rng):
    """Read by bar_model.py: wax at the left, its top below, and the flame at the right."""
    img = Image.new("RGBA", (16, 16))
    wax = [(170, 160, 138), (206, 198, 176), (232, 226, 208), (200, 191, 168), (150, 140, 118)]
    drips = (3, 1, 5, 2, 4)
    for y in range(8):
        for x in range(5):
            run = y <= drips[x]
            colour = tuple(min(255, part + 12) for part in wax[x]) if run else wax[x]
            img.putpixel((x, y), (*vary(rng, colour, 4), 255))
    for y in range(5):
        for x in range(5):
            edge = x in (0, 4) or y in (0, 4)
            img.putpixel((x, 9 + y), (*vary(rng, (222, 214, 194) if edge else (184, 174, 150), 4), 255))
    flame = ["..b..", ".bc..", ".cfb.", ".cfc.", "bcffb", "bfwfb", ".cwc."]
    colours = {"b": (88, 138, 158), "c": (150, 196, 206), "f": (236, 248, 246), "w": (52, 46, 46)}
    for y, line in enumerate(flame):
        for x, letter in enumerate(line):
            if letter != ".":
                img.putpixel((8 + x, y), (*colours[letter], 255))
    save(img, "block/steadfast_candle.png")


def dread_edges(rng):
    """What fear takes from the edges of the picture: light, most of it in the corners, nothing at all in the middle."""
    width, height = 128, 72
    img = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            off = ((abs((x + .5) / width * 2 - 1)) ** 2.6 + (abs((y + .5) / height * 2 - 1)) ** 2.6) ** (1 / 2.6)
            dark = max(0, min(1, (off - 0.62) / 0.5)) ** 1.6
            img.putpixel((x, y), (0, 0, 0, int(255 * dark)))
    save(img, "misc/dread_edges.png")


FROST = [(202, 222, 232), (150, 180, 200), (104, 136, 160)]
FROST_RINGS = 4


def frost(rng):
    """Needles that grow in from the rim, each with a few barbs. One picture for each ring, from the outermost inwards, so that they can come one after the other."""
    width, height, longest = 256, 144, 32
    rings = [Image.new("RGBA", (width, height)) for _ in range(FROST_RINGS)]

    def put(x, y, reached, alpha, late):
        x, y = round(x), round(y)
        if 0 <= x < width and 0 <= y < height:
            ring = rings[max(late, min(FROST_RINGS - 1, int(reached * FROST_RINGS)))]
            shade = FROST[min(2, int(reached * 2.2 + rng.random() * 0.9))]
            if ring.getpixel((x, y))[3] < alpha:
                ring.putpixel((x, y), (*vary(rng, shade, 6), alpha))

    def grow(x, y, angle, length, begun, barbs, late):
        for step in range(int(length)):
            reached = begun + step / longest
            if reached >= 1:
                return
            put(x, y, reached, int(195 - 85 * step / length), late)
            if barbs and step > 2 and step % barbs == 0:
                for side in (-1, 1):
                    if rng.random() < 0.72:
                        grow(x, y, angle + side * math.radians(60), (length - step) * rng.uniform(0.2, 0.42) + 1, reached, 0, late)
            x += math.cos(angle)
            y += math.sin(angle)

    # Stretches of the rim, not single needles, stay bare at first, so that it is no closed ring that gives itself away.
    gaps = random.Random(5)
    around = 2 * (width + height)
    at = 0
    change, late = 0, 0
    while at < around:
        if at < width:
            x, y, inward = at, 0, 90
        elif at < width + height:
            x, y, inward = width - 1, at - width, 180
        elif at < 2 * width + height:
            x, y, inward = 2 * width + height - at, height - 1, 270
        else:
            x, y, inward = 0, around - at, 0
        if at >= change:
            late = 1 - late
            change = at + (gaps.randint(30, 75) if late else gaps.randint(12, 32))
        # Longest in the corners, where the glass is coldest.
        corner = 1 - min(1, math.hypot(min(x, width - x), min(y, height - y)) / 60)
        length = rng.choice((4, 6, 9, 14, 22)) * (0.8 + 0.8 * corner)
        grow(x, y, math.radians(inward + rng.uniform(-28, 28)), length, 0, rng.choice((4, 5, 6)), late)
        # A thin crust where it touches the rim.
        for off in range(rng.randint(1, 4)):
            put(x + off * (inward % 180 != 0), y + off * (inward % 180 == 0), 0, 150, late)
        at += rng.randint(4, 11)
    for i, ring in enumerate(rings):
        save(ring, f"misc/dread_frost_{i}.png")


BREATH_STAGES = 5


def breath():
    """A puff in five stages side by side, 32 by 20 each: small and close, then wider, thinner and full of holes. Never more than a third there."""
    rng = random.Random(11)
    img = Image.new("RGBA", (32 * BREATH_STAGES, 32))
    for stage in range(BREATH_STAGES):
        spread = 0.38 + 0.15 * stage
        lumps = [(16 + rng.uniform(-9, 9) * spread, 10 + rng.uniform(-4, 4) * spread, rng.uniform(3.2, 5.2) * (0.6 + 0.12 * stage)) for _ in range(6)]
        for y in range(20):
            for x in range(32):
                thick = max(1 - math.hypot(x + .5 - cx, (y + .5 - cy) * 1.25) / size for cx, cy, size in lumps)
                if thick <= 0 or rng.random() < 0.09 * stage + 0.25 * (thick < 0.25):
                    continue
                alpha = 84 if thick > 0.45 else 60 if thick > 0.2 else 36
                img.putpixel((32 * stage + x, y), (*((226, 234, 238) if thick > 0.3 else (204, 216, 224)), int(alpha * (1 - 0.17 * stage))))
    save(img, "misc/dread_breath.png")


def lens_view(rng):
    """Held to the eye: a thin copper rim right at the edge of the screen, and a breath of amber over the rest. The middle is left clear."""
    width, height = 128, 72
    img = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            # 1 is the edge of the glass. Close to square, so that only the corners lose anything.
            off = (abs((x + .5) / width * 2 - 1) ** 7 + abs((y + .5) / height * 2 - 1) ** 7) ** (1 / 7)
            if off > 0.985:
                img.putpixel((x, y), (*vary(rng, (38, 20, 16), 4), 255))
            elif off > 0.955:
                img.putpixel((x, y), (*vary(rng, (104, 54, 36), 10), 235))
            else:
                img.putpixel((x, y), (214, 146, 48, int(16 + 60 * max(0, off - 0.8) / 0.155)))
    save(img, "misc/watching_lens_view.png")


def draw(rng):
    items()
    chime(rng)
    salt(rng)
    lantern(rng)
    worn(rng)
    lens_view(rng)
    bar(rng)
    candle(rng)
    dread_edges(rng)
    frost(rng)
    breath()


if __name__ == "__main__":
    draw(random.Random(47))

"""Draws every texture of the mod: python make_textures.py. Needs Pillow."""
import random

from PIL import Image

from canvas import TEXTURES, box, save, vary

# dark, base, light, inside of the ears: nothing bright, and nothing pink
SKINS = {
    "tan": ((104, 84, 66), (148, 124, 100), (170, 147, 122), (126, 104, 86)),
    "olive": ((88, 88, 70), (128, 127, 105), (150, 149, 126), (118, 106, 86)),
    "dust": ((92, 74, 62), (131, 109, 94), (152, 130, 113), (110, 91, 78)),
    "umber": ((60, 53, 48), (90, 80, 73), (110, 99, 90), (84, 68, 60)),
    "parchment": ((146, 130, 104), (194, 178, 148), (212, 198, 170), (160, 138, 112)),
    "ashen": ((136, 132, 128), (186, 182, 177), (207, 204, 199), (148, 138, 127)),
    "sallow": ((140, 130, 96), (186, 175, 138), (205, 195, 160), (158, 134, 104)),
    "waxen": ((142, 136, 112), (190, 184, 158), (209, 204, 180), (160, 140, 118)),
    "greige": ((130, 118, 106), (176, 164, 151), (197, 186, 173), (144, 127, 111)),
    "bone": ((158, 148, 132), (206, 197, 181), (222, 215, 201), (166, 149, 129)),
}
# The elves of the Pale Garden: ash, birch bark, chalk, and one gone a little green.
PALE = {
    "ash": ((98, 97, 97), (143, 142, 141), (166, 165, 163), (112, 108, 106)),
    "birchen": ((128, 121, 118), (178, 171, 167), (201, 195, 191), (138, 128, 124)),
    "chalk": ((154, 149, 146), (204, 200, 196), (222, 219, 215), (160, 150, 146)),
    "lichen": ((106, 111, 104), (152, 157, 148), (175, 180, 171), (118, 118, 110)),
}
# The elves of the Dappled Forest: the wood of the poplar, darker and lighter.
DAPPLED = {
    "russet": ((94, 66, 48), (142, 106, 80), (164, 128, 98), (112, 80, 60)),
    "fawn": ((118, 98, 76), (168, 146, 118), (190, 168, 138), (134, 110, 86)),
    "loam": ((60, 46, 36), (96, 76, 60), (118, 96, 76), (78, 58, 46)),
    "honey": ((130, 100, 62), (180, 146, 100), (202, 170, 122), (144, 112, 76)),
}
# What the caves are made of: dark, middle, light, and something bright in it.
CAVES = {
    "stone": ((92, 92, 92), (122, 122, 122), (146, 146, 146), (54, 54, 56)),
    "deepslate": ((50, 50, 55), (74, 74, 78), (102, 102, 104), (130, 132, 126)),
    "dripstone": ((96, 70, 62), (131, 99, 86), (160, 134, 110), (184, 158, 130)),
    "lush": ((62, 82, 36), (82, 107, 45), (110, 134, 52), (238, 158, 60)),
    "sulfur": ((166, 144, 84), (194, 179, 107), (212, 208, 104), (146, 82, 76)),
    "ice": ((134, 170, 226), (168, 200, 246), (212, 228, 248), (240, 246, 250)),
    "sculk": ((10, 24, 30), (14, 42, 50), (20, 70, 82), (42, 150, 160)),
    "amethyst": ((92, 66, 146), (130, 98, 188), (170, 128, 226), (220, 184, 246)),
}
# The people of the caves have the skins of the others, one light, one between and one dark, with a breath of their rock.
CAVE_SKINS = {
    "stone": ("flint", "gravel", "cobble"), "deepslate": ("slate", "tuff", "soot"), "dripstone": ("clay", "rust", "silt"), "lush": ("mossy", "root", "fern"),
    "sulfur": ("brimstone", "ochre", "cinnabar"), "ice": ("frost", "rime", "sleet"), "sculk": ("gloam", "hush", "murk"), "amethyst": ("geode", "quartz", "lilac"),
}
CAVE_CLOTHS = {"stone": ("torn_sack", "striped_rag"), "deepslate": ("black_rag", "tied_scraps"), "dripstone": ("rust_rag", "patched_rag"), "lush": ("green_rag", "frayed_net"), "sulfur": ("yellowed_rag", "stained_linen"), "ice": ("pale_rag", "fur_scraps"), "sculk": ("blue_rag", "shroud"), "amethyst": ("faded_velvet", "checked_rag")}
CAVE_EYES = {"stone": "pebble", "deepslate": "pale_slate", "dripstone": "drip", "lush": "glow_berry", "sulfur": "sulfur", "ice": "ice_blue", "sculk": "echo", "amethyst": "violet"}
CAVE_OF = {skin: cave for cave, skins in CAVE_SKINS.items() for skin in skins}
# Of the blocks themselves: dark, middle, light.
PALE_MOSS = ((106, 112, 104), (129, 137, 127), (137, 146, 135))
HANGING = ((81, 85, 81), (98, 103, 97), (119, 125, 116))
PALE_LEAVES = ((78, 82, 78), (116, 121, 114), (157, 163, 153))
PALE_LOG = ((64, 56, 54), (87, 77, 75), (108, 98, 95))
POPLAR_LOG = ((65, 49, 37), (79, 60, 42), (91, 71, 44))
LEAVES = {"orange": ((139, 61, 27), (188, 86, 23), (237, 125, 26)), "red": ((105, 31, 35), (153, 44, 39), (212, 60, 47)), "yellow": ((171, 89, 37), (214, 133, 40), (255, 196, 36))}
EYES = {
    "amber": (132, 100, 50),
    "hazel": (102, 88, 58),
    "water": (112, 132, 142),
    "grey": (106, 108, 110),
    "peat": (78, 62, 50),
    "clouded": (158, 160, 154),
    "resin": (223, 111, 27),
    "dull_resin": (187, 88, 38),
    "leaf_gold": (236, 180, 84),
    "bark": (79, 60, 42),
    "pebble": (92, 94, 98),
    "pale_slate": (150, 156, 160),
    "drip": (120, 84, 66),
    "glow_berry": (238, 158, 60),
    "sulfur": (206, 190, 70),
    "ice_blue": (110, 164, 240),
    "echo": (40, 176, 186),
    "violet": (150, 100, 220),
}
# Long, with a nick or two, from the tip to the head.
EARS = (("0001110", "0111111", "1111111", "0010111"), ("0010110", "0111111", "1111111", "0001111"))
SCLERA = (176, 169, 150)


def mix(one, other, part):
    return tuple(int(a + (b - a) * part) for a, b in zip(one, other))


def cave_tones(name):
    """Close to the common skins, and a fifth of the way to the rock."""
    cave = CAVE_OF[name]
    base = SKINS[("greige", "tan", "dust")[CAVE_SKINS[cave].index(name)]]
    rock = CAVES[cave]
    return tuple(mix(tone, rock[min(i, 2)], .2 if i < 3 else .15) for i, tone in enumerate(base))


def cave_mark(cave, part, face, x, y, colour):
    """In the skin itself, and never over the brow, the eyes and the mouth."""
    rock = CAVES[cave]
    if part == "head" and face == "front" and 0 < x < 4 and y > 0 or face == "bottom":
        return colour
    at = x * 5 + y * 3 + {"top": 1, "back": 4, "left": 2, "right": 6, "front": 0}[face] + {"head": 0, "arm": 2, "leg": 5, "ear": 1}[part]
    end = part == "arm" and y > 4 or part == "leg" and y > 2 or part == "ear" and (x < 2 or x > 4)
    if cave == "stone":  # Freckled like granite.
        return mix(colour, rock[0] if at % 2 else rock[2], 0.33) if at % 7 in (0, 3) else colour
    if cave == "deepslate":  # Dark in bands.
        return mix(colour, rock[0], 0.3) if y % 3 == 1 and at % 5 else colour
    if cave == "dripstone":  # As if water had run down it for years.
        return mix(colour, rock[0] if x % 4 == 0 else rock[2], 0.3) if x % 2 == 0 and y < 6 - at % 3 else colour
    if cave == "lush":  # Green in the folds.
        return mix(colour, rock[1], 0.3) if at % 11 in (0, 1, 5) or end and at % 2 else colour
    if cave == "sulfur":  # Crusted, and red where it itches.
        return mix(colour, rock[2], 0.33) if at % 8 in (0, 3) else mix(colour, rock[3], 0.3) if at % 13 == 6 else colour
    if cave == "ice":  # Blue at the ends, where it is coldest.
        return mix(colour, rock[0], 0.33) if end else mix(colour, rock[3], 0.3) if at % 9 == 0 else colour
    if cave == "sculk":  # Veins, and here and there a spark in them.
        return mix(colour, rock[3], 0.42) if at % 17 == 4 else mix(colour, rock[1], 0.36) if at % 6 in (0, 1) or end and at % 3 == 0 else colour
    return mix(colour, rock[3], 0.33) if at % 12 == 5 else mix(colour, rock[1], 0.27) if (x + y) % 4 == 0 else colour  # Facets, as amethyst has.


def skin(name, tones):
    """Broad shades and hardly a spot, as on the people of the villages. Its age is in the lines of its face."""
    dark, base, light, flesh = tones
    shade, lines, deep = mix(base, dark, .35), mix(base, dark, .6), mix(dark, (40, 32, 36), .3)
    img = Image.new("RGBA", (64, 32))
    pale, dappled, cave = name in PALE, name in DAPPLED, CAVE_OF.get(name)
    sun, shadow = mix(light, (244, 206, 130), .4), mix(dark, base, .25)

    def marked(part, paint):
        """What grows on it, or the light and shadow that never leave it. Its brow, eyes and mouth stay as they are."""
        def paint_marked(face, x, y):
            colour = paint(face, x, y)
            if colour is None:
                return None
            if pale:
                on = part == "head" and (face == "top" and (x * 3 + y * 5) % 7 < 5 or face == "back" and y < (2, 3, 1, 3, 2)[x % 5] or face in ("left", "right") and y < (1, 2, 1, 1, 0)[x if face == "left" else 4 - x])
                on = on or part == "arm" and (face == "top" or y == 0 and face != "front")
                return PALE_MOSS[(x * 5 + y * 3) % 3] if on else colour
            if cave:
                return cave_mark(cave, part, face, x, y, colour)
            if dappled and not (part == "head" and face == "front" and 1 < y < 5):
                spot = (x * 5 + y * 3 + {"top": 1, "back": 4, "left": 2, "right": 6, "front": 0, "bottom": 3}[face] + {"head": 0, "arm": 2, "leg": 5, "ear": 1}[part]) % 11
                return sun if spot in (0, 5) else shadow if spot == 8 else colour
            return colour
        return paint_marked

    def head(face, x, y):
        if face == "front":
            return ((base, light, light, light, base),
                    (base, lines, lines, lines, base),    # A furrow across its forehead.
                    (lines, dark, lines, dark, lines),    # A heavy brow,
                    (dark, deep, shade, deep, dark),      # sockets with the lids closed,
                    (base, lines, base, lines, base),     # bags beneath,
                    (shade, mix(base, dark, .45), base, mix(base, dark, .45), shade),  # sunken cheeks,
                    (shade, dark, dark, dark, shade))[y][x]  # and a mouth without lips.
        if face == "top":
            return light if 0 < x < 4 and 0 < y < 4 else base
        if face == "bottom":
            return dark
        return light if (face, x, y) == ("back", 1, 2) else lines if y == 6 else shade if y > 3 else base

    def ear(shape, first):
        def paint(face, x, y):
            along = x if (face == "front") == first else 6 - x
            if shape[y][along] == "0":
                return None
            if face == "front" and along > 0 and y > 0 and shape[y - 1][along] == "1":
                return mix(flesh, dark, .3) if along == 6 else flesh
            return shade if y == 3 else base
        return paint

    def arm(face, x, y):
        if face in ("top", "bottom"):
            return base if face == "top" else dark
        return (base, base, base, light, base, shade, lines)[y]  # An elbow, and a hand.

    def leg(face, x, y):
        if face in ("top", "bottom"):
            return base if face == "top" else dark
        return (base, base, light, shade, lines)[y]  # A knee, and a foot.

    box(img, 0, 0, 5, 7, 5, marked("head", head))
    box(img, 20, 0, 1, 3, 2, lambda face, x, y: light if face == "top" else dark if face == "bottom" else (light, light, mix(base, flesh, .25))[y])
    box(img, 26, 0, 7, 4, 0, marked("ear", ear(EARS[0], True)))
    box(img, 26, 4, 7, 4, 0, marked("ear", ear(EARS[1], False)))
    box(img, 0, 12, 3, 5, 2, lambda face, x, y: lines if y % 2 else base)
    box(img, 12, 12, 1, 7, 1, marked("arm", arm))
    box(img, 20, 12, 1, 5, 1, marked("leg", leg))
    save(img, f"entity/elf/skin_{name}.png")


def eyes(name, iris):
    """Two pixels each, dull and in the shadow of the brow. They lie over the closed ones on the skin."""
    img = Image.new("RGBA", (64, 32))
    white = mix(SCLERA, (120, 120, 118), .35) if "resin" in name else SCLERA
    # Gold lies on the darkest skins, and has to be seen there.
    iris = mix(iris, (30, 26, 26), .15 if name in ("leaf_gold", *CAVE_EYES.values()) else .45)
    for x, colour in ((0, white), (1, iris), (3, iris), (4, white)):
        img.putpixel((5 + x, 5 + 3), (*colour, 255))
    save(img, f"entity/elf/eyes_{name}.png")


def cloth(name):
    img = Image.new("RGBA", (64, 32))
    grime = (98, 88, 72)

    def flour_sack(face, x, y):
        if face == "front" and y in (2, 3) and x in (1, 2):
            return (146, 148, 150)  # What is left of the miller's mark.
        if y == 0:
            return (142, 124, 96)
        return (180, 170, 146)

    def old_curtain(face, x, y):
        if y == 5 or face == "front" and x == 0:
            return (142, 126, 92)
        return (106, 74, 70) if x % 2 else (94, 64, 62)

    def patched_apron(face, x, y):
        if face == "front" and 1 <= x <= 2 and y == 1:
            return (92, 80, 66)
        if face == "front" and x >= 2 and y in (3, 4):
            return (138, 112, 90)
        if face == "back" and x == 1 and y in (3, 4):
            return (104, 108, 92)
        return (96, 101, 107) if face in ("front", "back") else (84, 89, 95)

    def tea_towel(face, x, y):
        return (118, 132, 132) if y in (1, 4) or x == 1 else (186, 181, 167)

    def quilt(face, x, y):
        scraps = ((134, 108, 100), (156, 143, 114), (108, 116, 122), (116, 118, 98), (128, 114, 122))
        return scraps[(x // 2 + 2 * (y // 2) + len(face)) % len(scraps)]

    def potato_sacking(face, x, y):
        if face == "front" and (x, y) in ((1, 1), (2, 1), (1, 2)):
            return (78, 66, 52)
        return (132, 114, 88) if y % 2 else (122, 105, 80)

    def bark(log):
        return lambda face, x, y: log[1] if (x + len(face)) % 2 else log[0] if (y + x) % 4 == 0 else log[2]

    def grey_bark(face, x, y):
        return PALE_MOSS[(x + len(face)) % 3] if y == 0 or y == 1 and (x + len(face)) % 3 == 0 else bark(PALE_LOG)(face, x, y)

    def hanging_moss(face, x, y):
        return HANGING[(x * 2 + len(face) + y // 3) % 3]

    def leaves(tones):
        return lambda face, x, y: mix(tones[(x * 2 + y + len(face) + (x * y) % 2) % 3], (112, 92, 74), .28)

    def poplar_bark(face, x, y):
        return LEAVES["red"][x % 2] if y == 3 else bark(POPLAR_LOG)(face, x, y)

    def plain(dark, light, spots=None, every=9):
        """Coarse stuff, with darns and stains."""
        return lambda face, x, y: spots if spots and (x * 5 + y * 3 + len(face)) % every == 0 else mix(dark, light, ((x * 3 + y * 5 + len(face)) % 4) / 3)

    def striped(one, other, across=False):
        return lambda face, x, y: one if (y if across else x + len(face)) % 2 else other

    def pieces(*colours):
        """Sewn together from what was there."""
        return lambda face, x, y: colours[((x + 1) // 2 + (y // 2) * 2 + len(face)) % len(colours)]

    rags = {
        "torn_sack": plain((124, 108, 84), (146, 128, 102), (92, 78, 60)), "striped_rag": striped((122, 118, 112), (92, 88, 88), True),
        "black_rag": plain((54, 52, 54), (72, 70, 72), (104, 100, 96)), "tied_scraps": pieces((92, 78, 66), (70, 68, 72), (112, 100, 86), (82, 62, 52)),
        "rust_rag": plain((112, 70, 52), (134, 88, 66), (84, 52, 42)), "patched_rag": pieces((130, 112, 92), (108, 84, 70), (142, 126, 106), (94, 80, 72)),
        "green_rag": plain((84, 66, 48), (104, 84, 62), (74, 88, 48)), "frayed_net": lambda face, x, y: None if (x + y) % 3 == 0 and y > 1 else (168, 156, 124) if (x + y) % 2 else (142, 130, 100),
        "yellowed_rag": plain((88, 78, 68), (110, 98, 86), (168, 152, 84)), "stained_linen": plain((168, 156, 130), (186, 176, 150), (138, 84, 74), 7),
        "pale_rag": plain((86, 96, 108), (106, 116, 126), (150, 158, 164)), "fur_scraps": pieces((178, 174, 166), (148, 136, 122), (194, 192, 186), (126, 112, 100)),
        "blue_rag": plain((104, 114, 122), (126, 136, 142), (78, 88, 98)), "shroud": striped((108, 110, 108), (126, 128, 124)),
        "faded_velvet": plain((94, 76, 104), (114, 94, 122), (74, 60, 84)), "checked_rag": lambda face, x, y: ((172, 164, 160), (96, 82, 104))[(x // 2 + y // 2 + len(face)) % 2],
    }
    if name in ("grey_bark", "hanging_moss", "withered_leaves"):
        grime = (92, 90, 88)
    pattern = {"grey_bark": grey_bark, "hanging_moss": hanging_moss, "withered_leaves": leaves(PALE_LEAVES), "poplar_bark": poplar_bark,
               **{f"{colour}_leaves": leaves(tones) for colour, tones in LEAVES.items()},
               "flour_sack": flour_sack, "old_curtain": old_curtain, "patched_apron": patched_apron, "tea_towel": tea_towel, "quilt": quilt,
               "potato_sacking": potato_sacking, **rags}[name]

    hem = {"front": "101", "back": "110", "left": "10", "right": "01"}
    # A rag ends anywhere, has lost its shoulders on one side and has a hole or two.
    torn = sum(map(ord, name))
    ends = {side: [6 - (torn + 3 * i + 5 * x) % 4 % 3 for x in range(3)] for i, side in enumerate(("front", "back", "left", "right"))}
    holes = {("front", torn % 3, 2 + torn % 2), ("back", (torn + 1) % 3, 1 + torn % 3), ("front" if torn % 2 else "back", 2 * (torn // 2 % 2), 0)}

    def worn(face, x, y):
        """Washed too often and still not clean, most of all towards the hem, which was never sewn."""
        if name in rags and (face == "bottom" or face != "top" and y >= ends[face][x] or (face, x, y) in holes):
            return None
        if name in rags and pattern(face, x, y) is None:
            return None
        if name not in rags and face == "bottom" or name not in rags and face in hem and y == 5 and hem[face][x] == "0":
            return None
        return mix(pattern(face, x, y), grime, .06 + .05 * y)

    box(img, 0, 0, 3, 6, 2, worn)
    save(img, f"entity/elf/cloth_{name}.png")


HAIRS = {"grey": ((92, 90, 90), (122, 120, 118), (146, 144, 140)), "white": ((166, 164, 158), (192, 190, 184), (212, 210, 204)), "dark": ((44, 38, 36), (62, 54, 50), (80, 70, 64))}
HAIR = ("grey_wisps", "white_wisps", "dark_lank", "grey_lank", "white_lank", "dark_tuft", "grey_ring", "white_ring")


def hair(name):
    """Thin, uncombed, and never in front of its eyes."""
    colour, style = name.split("_")
    tones, img = HAIRS[colour], Image.new("RGBA", (64, 32))

    def strands(face, x, y):
        tone = tones[(x * 2 + y // 3 + len(face)) % 3]
        side = x if face == "right" else 4 - x  # From the back of its head to the front.
        if face == "bottom":
            return None
        if style == "wisps":
            here = face == "top" and (x + 2 * y) % 5 in (0, 2) or face == "back" and x % 2 == 0 and y < (4, 0, 2, 0, 5)[x] or face in ("left", "right") and side in (0, 2) and y < 3 - side // 2 * 2
        elif style == "lank":
            here = face == "top" and not (y > 3 and x == 2) or face == "back" and y < (6, 7, 5, 7, 6)[x] or face in ("left", "right") and y < (7, 6, 1, 1, 3)[side] or face == "front" and (x, y) in ((0, 0), (4, 0), (0, 1))
        elif style == "ring":
            here = face == "back" and 1 < y < (6, 5, 6, 5, 6)[x] or face in ("left", "right") and side < 2 and 1 < y < 5 - side
        else:
            here = face == "top" and x == 2 or face == "back" and x == 2 and y < 3
        return tone if here else None

    box(img, 0, 0, 5, 7, 5, strands)
    if style == "tuft":
        rows = (".c.b.", "cbcab", "babab")
        box(img, 20, 0, 0, 3, 5, lambda face, x, y: None if rows[y][x if face == "right" else 4 - x] == "." else tones["abc".index(rows[y][x if face == "right" else 4 - x])])
    save(img, f"entity/elf/hair_{name}.png")


def pack():
    """Sacking tied with cord, and a blanket the colour of heather."""
    img, rng = Image.new("RGBA", (64, 32)), random.Random("pack")

    def sack(face, x, y):
        if face in ("front", "back") and x == 1 or face == "top" and x == 1:
            return (92, 72, 46)
        return vary(rng, (112, 96, 70) if face in ("bottom", "left", "right") else (128, 110, 82), 5)

    box(img, 0, 0, 3, 3, 2, sack)
    box(img, 0, 6, 4, 1, 1, lambda face, x, y: (92, 72, 46) if face in ("front", "back", "top", "bottom") and x == 1 else vary(rng, (104, 90, 108), 4))
    save(img, "entity/elf/pack.png")


def fireplace():
    """Pebbles, ash and charred sticks, and a flame of four pictures."""
    rng = random.Random("fireplace")
    ash, stick = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            ash.putpixel((x, y), (*vary(rng, (112, 112, 114) if y < 8 else (74, 70, 68), 12), 255))
            stick.putpixel((x, y), (*vary(rng, (52, 42, 36) if y < 8 else (96, 74, 50), 8), 255))
    save(ash, "block/elf_fireplace_ash.png")
    save(stick, "block/elf_fireplace_stick.png")
    shapes = (("..a.....", "..a..a..", ".ab..a..", ".abaab..", ".bbbbba.", "abcccba.", ".bcccb..", "..ccc..."),
              ("....a...", "..a.a...", "..aba...", ".abbba..", ".abbbba.", ".bcccba.", ".bcccb..", "..ccc..."),
              ("...a....", "...a..a.", "..aba.a.", "..abbba.", ".abbbb..", ".abcccba", "..bcccb.", "..ccc..."),
              (".a......", ".a..a...", ".ab.ba..", "..bbba..", ".abbbba.", ".abcccb.", "..bcccb.", "..ccc..."))
    tones = {"a": (214, 104, 40), "b": (238, 158, 58), "c": (250, 220, 130)}
    flame = Image.new("RGBA", (16, 64))
    for frame, rows in enumerate(shapes):
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                if letter != ".":
                    flame.putpixel((4 + x, frame * 16 + 8 + y), (*tones[letter], 255))
    save(flame, "block/elf_fireplace_flame.png")


def shackles():
    """A cuff of dark iron, a pixel to a side, and two links of the chain, a light one and a dark one."""
    img = Image.new("RGBA", (64, 32))
    iron = {"top": (112, 116, 126), "bottom": (44, 46, 54), "front": (84, 88, 98), "back": (70, 74, 84), "left": (76, 80, 90), "right": (76, 80, 90)}
    box(img, 0, 0, 1, 1, 1, lambda face, x, y: iron[face])
    for u, by in ((8, 1.35), (14, .95)):
        box(img, u, 0, 1, 2, 1, lambda face, x, y: tuple(int(part * by * (1.1 if y == 0 else .9)) for part in iron[face]))
    save(img, "entity/elf/shackles.png")


WOOD = ((74, 52, 30), (112, 82, 48), (138, 104, 62), (160, 124, 76))


def boards(rng, x, y, high=8, tone=0):
    """Boards that lie side by side."""
    row, seam = y // high, y % high
    if seam == high - 1:
        return vary(rng, WOOD[0], 4)
    if x == (row * 5 + 3) % 16:
        return vary(rng, WOOD[1], 4)
    grain = (x * 3 + row * 7 + (y % 3) * 5) % 11
    colour = WOOD[1] if grain in (0, 4) else WOOD[3] if grain == 7 else WOOD[2]
    return vary(rng, tuple(max(0, part + tone) for part in colour), 5)


def nook():
    rng = random.Random("nook")
    side, inside, frame, cushion = (Image.new("RGBA", (16, 16)) for _ in range(4))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            side.putpixel((x, y), (*(vary(rng, WOOD[1], 4) if edge else boards(rng, x, y, 5)), 255))
            inside.putpixel((x, y), (*boards(rng, x, y, 4, -34), 255))
            pin = (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14))
            frame.putpixel((x, y), (*((62, 60, 62) if pin else vary(rng, WOOD[3] if (x + y) % 5 else WOOD[2], 5)), 255))
            check = (x // 4 + y // 4) % 2
            stitched = x in (0, 15) or y in (0, 15)
            cushion.putpixel((x, y), (*vary(rng, (226, 206, 160) if stitched else (152, 66, 58) if check else (190, 104, 82), 5), 255))
    curtain = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(4 - (x * 5 % 3 == 0)):
            curtain.putpixel((x, y), (*vary(rng, (206, 176, 104) if y == 3 or y == 2 and x * 5 % 3 == 0 else (74, 98, 112) if x % 3 else (58, 80, 94), 5), 255))
    for name, img in (("side", side), ("inside", inside), ("frame", frame), ("cushion", cushion), ("curtain", curtain)):
        save(img, f"block/nook_{name}.png")


ITEMS = {
    "chore_slip": ({"a": (120, 96, 60), "b": (226, 212, 172), "c": (242, 232, 200), "d": (196, 178, 134), "e": (88, 74, 66), "f": (150, 54, 50), "g": (178, 146, 96)}, """
................
.gg.............
g..g............
g...aaaaa.......
.g.acccccaa.....
..gacaccccbaa...
...acccccccbba..
...abceeeccccba.
...adcccceeeccba
....abceecccccda
....adccceeecba.
.....abccccccda.
.....adbccffcba.
......aabbffda..
........aaaaa...
................
"""),
    "shackles": ({"a": (40, 42, 50), "b": (72, 76, 87), "c": (104, 109, 121), "d": (150, 156, 168)}, """
................
...dccb.........
..dcbbba........
..cb...a........
..cb............
..cb...a........
..bb..aa........
...bbaa.........
....cb....dccb..
....ba...dcbbba.
.....cb..cb...a.
.....ba..cb.....
......cbccb...a.
.......babb..aa.
..........bbaa..
................
"""),
    "elf_spawn_egg": ({"a": (72, 52, 38), "b": (176, 164, 151), "c": (197, 186, 173), "d": (150, 126, 112), "e": (120, 104, 92), "f": (132, 100, 50), "g": (26, 20, 24),
                       "h": (184, 174, 150), "i": (160, 146, 118)}, """
................
......aaaa......
.....abccba.....
....abccccba....
.aa.abcccbba.aa.
adda.bbbbbb.adda
.adbabbbbbbabda.
..abefbbbfebaa..
..abgebccegbba..
..abbbbccbbbba..
..ahhhbaabhhha..
...ahihhhhiha...
...aihhhihhia...
....ahihhhha....
.....aaaaaa.....
................
"""),
}


def item(name):
    key, rows = ITEMS[name]
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows.strip().splitlines()):
        for x, letter in enumerate(row):
            if letter != ".":
                img.putpixel((x, y), (*key[letter], 255))
    save(img, f"item/{name}.png")


PANEL, LIGHT, SHADE, SLOT = (198, 198, 198), (255, 255, 255), (85, 85, 85), (139, 139, 139)


def panel(width, height, squares, name, boards_at=()):
    """A screen in the game's own manner. squares: where the 18-pixel frames of slots begin."""
    img = Image.new("RGBA", (256, 256))
    put = lambda x, y, colour: img.putpixel((x, y), (*colour, 255))
    for y in range(height):
        for x in range(width):
            corner = min(x, width - 1 - x) + min(y, height - 1 - y)
            if corner < 2:
                continue
            if corner == 2 or x in (0, width - 1) or y in (0, height - 1):
                put(x, y, (0, 0, 0))
            elif x < 3 or y < 3:
                put(x, y, LIGHT)
            elif x > width - 4 or y > height - 4:
                put(x, y, SHADE)
            else:
                put(x, y, PANEL)
    for left, top, wide, high in boards_at:
        for y in range(high):
            for x in range(wide):
                rim = x == 0 or y == 0
                put(left + x, top + y, SHADE if rim else LIGHT if x == wide - 1 or y == high - 1 else (226, 212, 172))
    for left, top in squares:
        for y in range(18):
            for x in range(18):
                put(left + x, top + y, (55, 55, 55) if x == 0 and y < 17 or y == 0 and x < 17 else LIGHT if x == 17 and y > 0 or y == 17 and x > 0 else SLOT)
    save(img, f"gui/container/{name}.png")


def lantern_goes_here(name, left, top):
    """The shape of a lantern in an empty slot, as the game marks its own."""
    path = TEXTURES / f"gui/container/{name}.png"
    img = Image.open(path)
    for y, row in enumerate(("..###..", "..#.#..", ".#####.", "#.....#", "#.....#", "#.....#", "#.....#", "#######")):
        for x, dot in enumerate(row):
            if dot == "#":
                img.putpixel((left + 4 + x, top + 4 + y), (98, 98, 98, 255))
    img.save(path)


def pockets(top):
    return [(7 + i * 18, top - 1 + row * 18) for row in range(3) for i in range(9)] + [(7 + i * 18, top + 57) for i in range(9)]


if __name__ == "__main__":
    for old in (TEXTURES / "entity/elf").glob("*.png"):
        old.unlink()
    for name, tones in {**SKINS, **PALE, **DAPPLED}.items():
        skin(name, tones)
    for name in CAVE_OF:
        skin(name, cave_tones(name))
    for cave, names in CAVE_CLOTHS.items():
        for name in names:
            cloth(name)
    for name in HAIR:
        hair(name)
    for name, tones in EYES.items():
        eyes(name, tones)
    for name in ("flour_sack", "old_curtain", "patched_apron", "tea_towel", "quilt", "potato_sacking", "grey_bark", "hanging_moss", "withered_leaves", "orange_leaves", "red_leaves", "yellow_leaves", "poplar_bark"):
        cloth(name)
    shackles()
    pack()
    fireplace()
    nook()
    for name in ITEMS:
        item(name)
    panel(176, 186, [(13 + i % 3 * 18, 33 + i // 3 * 18) for i in range(9)] + pockets(104), "chore_slip")
    panel(176, 233, [(7 + i * 18, 17) for i in range(6)] + [(7 + i * 18, 107) for i in range(9)] + [(151, 128)] + pockets(151), "elf", [(7, 38, 162, 66)])
    lantern_goes_here("elf", 152, 129)

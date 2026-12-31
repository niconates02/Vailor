"""Draws the six allays, pixel by pixel, on the layout of the game's allay model: python make_textures.py

Every letter is a colour of that allay's own list. The parts and where they lie on the sheet are at the bottom.
"""
from pathlib import Path

from PIL import Image

ART = Path(__file__).resolve().parent
TEXTURES = ART.parent / "src/main/resources/assets/vailor_refrain/textures"

# 0 darkest to 4 lightest is the skin; w is the eyes, plain and white as those of the game's allay; a to d are what makes this one itself.
# A fourth number is how solid it is. Red is the darkest and yellow the lightest: they are told apart without the hue.
# e is a lid, half over the eye: a paler one, so that the eye is still as large as that of the others.
COLOURS = {
    "green": {"0": (48, 92, 58), "1": (74, 128, 72), "2": (104, 164, 88), "3": (138, 194, 108), "4": (182, 222, 142),
              "a": (62, 108, 46), "b": (92, 146, 60), "c": (196, 226, 120), "w": (255, 255, 255)},
    "red": {"0": (112, 28, 36), "1": (148, 40, 42), "2": (184, 56, 50), "3": (210, 80, 62), "4": (232, 116, 84),
            "a": (104, 22, 36), "b": (240, 162, 88), "c": (160, 44, 44), "w": (255, 255, 255)},
    "orange": {"0": (148, 64, 20), "1": (188, 88, 26), "2": (220, 116, 34), "3": (238, 144, 52), "4": (250, 180, 92),
               "a": (128, 62, 28), "b": (252, 212, 96), "c": (178, 72, 28), "w": (255, 255, 255)},
    "pink": {"0": (164, 40, 104), "1": (206, 64, 136), "2": (238, 96, 164), "3": (252, 132, 188), "4": (255, 172, 210),
             "a": (212, 44, 120), "b": (255, 190, 220), "c": (250, 206, 100), "w": (255, 255, 255)},
    "yellow": {"0": (196, 146, 42), "1": (226, 182, 58), "2": (246, 214, 84), "3": (254, 234, 124), "4": (255, 248, 184),
               "a": (150, 98, 26), "b": (232, 160, 30), "c": (255, 252, 220), "w": (255, 255, 255)},
    "gray": {"0": (98, 102, 115), "1": (126, 131, 144), "2": (156, 162, 175), "3": (182, 188, 199), "4": (208, 213, 222),
             "a": (100, 108, 132), "b": (126, 136, 162), "c": (178, 188, 208), "e": (214, 219, 229), "w": (255, 255, 255)},
}
# The light of each, drawn over it unshaded: its own hue, clear and full. What is dark on the allay stays darker in its light too.
LIGHTS = {"green": (120, 240, 84), "red": (255, 58, 44), "orange": (255, 146, 34), "pink": (255, 78, 166), "yellow": (255, 216, 58), "gray": (186, 208, 246)}
# How much of the light covers the skin, up to 255. That of the gray one, which only shows when it is cheered, is the faintest.
GLOWS = {"gray": 90}
GLOW = 150
# How solid the wings are, from the root to the tip.
WING = (235, 225, 215, 205, 195, 185, 175, 165)

FACE = """
23332
34443
2w2w2
2w2w2
12221
"""
SIDE = """
12332
23433
23332
12322
11221
"""
BACK = """
23332
23432
23332
12321
11211
"""
CROWN = """
23332
34443
34443
34443
23332
"""
CHIN = """
11111
11211
12221
11211
11111
"""
BODY = {"front": "232|343|232|121", "back": "232|232|121|121", "side": "12|23|12|11"}
ARM = {"side": "23|23|12|34", "edge": "3|2|1|4"}

LOOKS = {
    # A leaf lies on its head, stem to the brow. Moss creeps up from the hem.
    "green": {
        "CROWN": "2ab32|2abb2|abcba|abcb3|2ac32",
        "FACE": "23a32|34443|2w2w2|2w2w2|12221",
        "BACK": "23a32|23432|23332|12321|12121",
        "BODY": {"front": "232|343|2b2|bab", "back": "232|232|b2b|aba", "side": "12|23|1b|ba"},
        "HEM": "aba",
        "ARM": {"side": "23|23|12|bb", "edge": "3|2|1|b"},
        # One pointed leaf with its midrib.
        "WING": "..2333..|.233343.|bbbbbbbb|.122232.|..1122..",
    },
    # A maple leaf: three points at the tip, dark where the frost has been.
    "red": {
        "CROWN": "23332|34a43|3aba3|34a43|23a32",
        "FACE": "2aaa2|34a43|2w2w2|2w2w2|12221",
        "BACK": "23332|23432|23332|12321|11211",
        "BODY": {"front": "232|343|232|1a1", "back": "232|232|121|1a1", "side": "12|23|12|11"},
        "HEM": "aaa",
        "ARM": {"side": "23|23|12|aa", "edge": "3|2|1|a"},
        "WING": "..3a.3a.|.2333a..|2bbbb33a|.2333a..|..3a.3a.",
    },
    # An oak leaf: round lobes, gold at the rim.
    "orange": {
        "CROWN": "23332|34443|34443|34443|23332",
        "FACE": "b2b2b|34443|2w2w2|2w2w2|12221",
        "BACK": "b2b2b|23432|23332|12321|11211",
        "SIDE": "b2b2b|23433|23332|12322|11221",
        "BODY": {"front": "232|343|232|bcb", "back": "232|232|121|bcb", "side": "12|23|12|cb"},
        "HEM": "bbb",
        "ARM": {"side": "23|23|12|bb", "edge": "3|2|1|b"},
        "WING": "..bb.bb.|.33b33b.|cccc333b|.33b33b.|..bb.bb.",
    },
    # Petals: a notch in each, a blossom on the brow, cheeks.
    "pink": {
        "CROWN": "23332|34443|34b43|3bcb3|23b32",
        "FACE": "23b32|23332|2w2w2|2w2w2|a222a",
        "BODY": {"front": "232|343|3b3|bbb", "back": "232|232|2b2|bbb", "side": "12|23|2b|bb"},
        "HEM": "aba",
        "ARM": {"side": "23|23|33|bb", "edge": "3|2|3|b"},
        "WING": "..344bb.|.2344bbb|a23344b.|.2344bbb|..344bb.",
    },
    # Dusted with pollen, and two bands like those of a bee.
    "yellow": {
        "CROWN": "23332|3b443|344b3|34443|2b332",
        "FACE": "23332|23332|2w2w2|2w2w2|12221",
        "BODY": {"front": "232|aba|343|aba", "back": "232|aba|232|aba", "side": "12|ab|23|ab"},
        "HEM": "232",
        "ARM": {"side": "23|23|12|bb", "edge": "3|2|1|b"},
        "WING": "..344b..|.34444b.|23444c4b|.344b4b.|..344b..",
    },
    # The plainest of them: a wisp of mist at the hem and on the wings, and a tear's trace under each eye. Its lids are heavy.
    "gray": {
        "CROWN": "12221|23332|23432|23332|12221",
        "FACE": "12221|23332|2e2e2|2w2w2|1b2b1",
        "BODY": {"front": "232|232|121|1a1", "back": "232|121|121|1a1", "side": "12|12|11|1a"},
        "HEM": "aba",
        "ARM": {"side": "23|12|12|bb", "edge": "2|2|1|b"},
        "WING": "..233...|.2333cb.|b333ccbb|.223bb..|..12b...",
    },
}
# The same one while it watches somebody work.
AWAKE = {"gray_awake": ("gray", {"FACE": "12221|23332|2w2w2|2w2w2|12221"})}


# One egg for all: two wings folded over it, and a face. The letters are those above, x is the outline.
EGG = """
................
......xxxx......
.....x3443x.....
....x344443x....
....x344443x....
...x33444433x...
...x3w3443w3x...
..xb2w2332w2bx..
..xbb222222bbx..
..x3bb1221bb3x..
..x33bb11bb33x..
...x33b11b33x...
...xx1a11a1xx...
.....x1111x.....
......xxxx......
................
"""


def egg(name):
    colours = {**COLOURS[name], "x": tuple(part * 3 // 5 for part in COLOURS[name]["0"])}
    icon = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows(EGG)):
        for x, letter in enumerate(row):
            if letter != ".":
                icon.putpixel((x, y), (*colours[letter], 255))
    return icon


def rows(text):
    return text.split("|") if "|" in text else text.split()


def draw(name):
    base, changes = AWAKE.get(name, (name, {}))
    colours, look = COLOURS[base], {**LOOKS[base], **changes}
    sheet = Image.new("RGBA", (32, 32))

    def put(text, x, y, solid=255, mirrored=False):
        for dy, row in enumerate(rows(text)):
            for dx, letter in enumerate(reversed(row) if mirrored else row):
                if letter != ".":
                    alpha = solid if isinstance(solid, int) else solid[len(row) - 1 - dx if mirrored else dx]
                    sheet.putpixel((x + dx, y + dy), (*colours[letter], alpha))

    def box(x, y, wide, deep, parts, solid=255):
        """The four sides of a box in a row: right, front, left, back."""
        # The letters of a side run from the back to the front.
        put(parts["side"], x, y + deep, solid)
        put(parts["front"], x + deep, y + deep, solid)
        put(parts["side"], x + deep + wide, y + deep, solid, mirrored=True)
        put(parts["back"], x + 2 * deep + wide, y + deep, solid)

    box(0, 0, 5, 5, {"front": look.get("FACE", FACE), "side": look.get("SIDE", SIDE), "back": look.get("BACK", BACK)})
    put(look.get("CROWN", CROWN), 5, 0)
    put(CHIN, 10, 0)
    box(0, 10, 3, 2, look.get("BODY", BODY))
    put("222|222", 2, 10)
    put("000|000", 5, 10)
    hem = look["HEM"]
    # Only the last row of this one looks out from under the body.
    box(0, 16, 3, 2, {side: "|".join([text] * 5) for side, text in (("front", hem), ("back", hem), ("side", hem[:2]))}, 225)
    put("111|111", 2, 16)
    put("000|000", 5, 16, 225)
    for y in (0, 6):
        arm = {"side": look["ARM"]["side"], "front": look["ARM"]["edge"], "back": look["ARM"]["edge"]}
        box(23, y, 1, 2, arm)
        put("3|3", 25, y)
        put("1|1", 26, y)
    # Both faces of the one wing on the sheet, root in the middle.
    put(look["WING"], 24, 22, WING)
    put(look["WING"], 16, 22, WING, mirrored=True)
    return sheet


def glow(name):
    """The same allay as light only. Its eyes stay white."""
    sheet, light = draw("gray_awake" if name == "gray" else name), LIGHTS[name]
    for y in range(sheet.height):
        for x in range(sheet.width):
            *colour, solid = sheet.getpixel((x, y))
            if not solid:
                continue
            if tuple(colour) != COLOURS[name]["w"]:
                tone = sum(part * weight for part, weight in zip(colour, (.3, .59, .11))) / 255
                bright = max(colour) / 255
                pale = max(0, tone - .75) * .8
                colour = [round(min(255, part * (.35 + .65 * bright)) * (1 - pale) + 255 * pale) for part in light]
            sheet.putpixel((x, y), (*colour, GLOWS.get(name, GLOW) * solid // 255))
    return sheet


if __name__ == "__main__":
    folder = TEXTURES / "entity/allay"
    folder.mkdir(parents=True, exist_ok=True)
    (TEXTURES / "item").mkdir(exist_ok=True)
    for name in COLOURS:
        draw(name).save(folder / f"{name}.png")
        glow(name).save(folder / f"{name}_glow.png")
        egg(name).save(TEXTURES / f"item/{name}_allay_spawn_egg.png")
    for name in AWAKE:
        draw(name).save(folder / f"{name}.png")

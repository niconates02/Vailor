"""The traces the horrors leave: textures in three stages of fading, their models and block states. North is up."""
import json
import random

from PIL import Image

from canvas import TEXTURES, save, vary

ASSETS = TEXTURES.parent
LEFT_AT = (1, 0.66, 0.36)
TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}

DRAWINGS = {
    # Two round holes, one before the other, with the mud pushed up behind them.
    "stilt_holes": ({"k": (30, 24, 24), "d": (48, 38, 34), "m": (92, 74, 58), "l": (116, 96, 76)}, """
................
................
..........ddd...
.........dkkkd..
.........dkkkd..
.........mkkkm..
.........lmmml..
..........lll...
...ddd..........
..dkkkd.........
..dkkkd.........
..mkkkm.........
..lmmml.........
...lll..........
................
................
"""),
    # Bare and narrow, and white as if it had walked through ash.
    "pale_footprints": ({"w": (226, 232, 226), "l": (204, 214, 208), "m": (176, 190, 186)}, """
................
..........w.....
.........wlwl...
..........wlm...
..........wwl...
..........lwm...
...........wm...
...........lm...
....w.....lwl...
..lwlw....mlm...
..mlw...........
..lww...........
..mwl...........
..mw............
..mlw...........
..mlm...........
"""),
    # Four fingers, twice, down to the pale wood or stone.
    "door_scratches": ({"k": (34, 28, 26), "d": (60, 50, 44), "l": (186, 172, 150)}, """
................
...k............
...kl..k........
...dl..kl..k....
....kl.kl..kl...
....kl.kl..kl.k.
....kl.dl..kl.kl
....dl..kl.kl.kl
.....kl.kl.dl.dl
.....kl.kl..kl.k
.....dl.kl..kl.k
......k.dl..kl.k
......k..k..dl.d
.........k...k..
.............k..
................
"""),
    # Wax that ran down from something that sat on the wall, with its soot above.
    "dripped_wax": ({"s": (40, 35, 36), "t": (62, 56, 56), "w": (222, 214, 192), "v": (198, 188, 164), "u": (164, 152, 130), "n": (128, 116, 98)}, """
.....s..ts......
...t.sssst.s....
....tsssssst....
..uwwvwwwvwwvu..
.uwwwwwvwwwwwvn.
.uvwwvwwwwvwwun.
..uwvnuwwunvwn..
..uwvn.uwvn.uwn.
...wv..uwvn.uvn.
...wvn..wv...wn.
...uvn..wvn..vn.
....w...wvn..un.
....vn..uvn.....
....un...w......
.........vn.....
.........n......
"""),
    # Somebody's coat. The holes where the eyes were are the wrong way up.
    "hanging_hide": ({"k": (54, 38, 28), "d": (92, 66, 48), "m": (128, 96, 70), "l": (158, 124, 94), "h": (206, 198, 182), "g": (176, 164, 144),
                      "s": (24, 16, 16), "q": (146, 92, 82), "r": (120, 96, 60)}, """
.....r....r.....
.....rk..kr.....
...kkmlkkmmkk...
..kmlhhhhhggmk..
.kmlhhhhhhhggmk.
.kmkhhmmhhhgkdk.
.kdkhmmmmhggkdk.
..kkhhmmhhggkkk.
...khhhhhhggk...
...khhhhhmmgk...
...kmhhhmmmgk...
...kmhshhsgdk...
...kdlhhhggdk...
...kdqmhgmqdk...
....kk.kk.kkk...
....d...d..d....
"""),
}


def wet_trail(rng):
    """Mud and weed, dragged. It runs on from block to block."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        left, right = 3 + (y % 5 == 0) + (y % 7 == 3), 12 - (y % 4 == 1) - (y % 8 == 6)
        for x in range(left, right + 1):
            edge = x in (left, right)
            if edge and rng.random() < 0.35:
                continue
            streak = x in (5, 9)
            colour = (84, 92, 52) if rng.random() < 0.06 else (44, 38, 32) if streak else (76, 64, 50) if edge else (58, 49, 40)
            img.putpixel((x, y), (*vary(rng, colour, 5), 255))
    for x, y in ((1, 4), (14, 9), (1, 12), (13, 2)):
        img.putpixel((x, y), (58, 49, 40, 255))
    return img


def drawing(name):
    colours, rows = DRAWINGS[name]
    lines = rows.split()
    assert len(lines) == 16 and all(len(line) == 16 for line in lines), (name, [len(line) for line in lines])
    img = Image.new("RGBA", (16, 16))
    for y, line in enumerate(lines):
        for x, letter in enumerate(line):
            if letter != ".":
                img.putpixel((x, y), (*colours[letter], 255))
    return img


def lasts(name, x, y, chance):
    """When a pixel goes, from 0, the last, to 1. Hides and wax go from below, and holes close from their rims."""
    if name in ("hanging_hide", "dripped_wax"):
        return 0.8 * y / 15 + 0.2 * chance
    if name == "stilt_holes":
        letter = DRAWINGS[name][1].split()[y][x]
        return {"l": 0.95, "m": 0.85, "d": 0.6, "k": 0.3}.get(letter, 0) * 0.85 + 0.15 * chance
    return chance


def write(path, data):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent="\t") + "\n", newline="\n")


def plane(axis, at, across, texture="#sign"):
    """Both sides of a sheet. The far side is the mirror of the near one, as with anything one can see through."""
    lo, hi = across
    if axis == "y":
        return {"from": [0, at, 0], "to": [16, at, 16], "shade_direction_override": "up",
                "faces": {"up": {"uv": [0, 0, 16, 16], "texture": texture}, "down": {"uv": [0, 16, 16, 0], "texture": texture}}}
    if axis == "z":
        return {"from": [lo, 0, at], "to": [hi, 16, at],
                "faces": {"north": {"uv": [16 - lo, 0, 16 - hi, 16], "texture": texture}, "south": {"uv": [lo, 0, hi, 16], "texture": texture}}}
    return {"from": [at, 0, lo], "to": [at, 16, hi],
            "faces": {"west": {"uv": [lo, 0, hi, 16], "texture": texture}, "east": {"uv": [16 - lo, 0, 16 - hi, 16], "texture": texture}}}


def models(name):
    shapes = {
        "hanging_hide": {"": [plane("z", 7.5, (0, 16)), plane("x", 8, (5, 11))]},
        # The wall is to the south of a mark that faces north.
        "door_scratches": {"": [plane("z", 15.9, (0, 16))]},
        "dripped_wax": {"": [plane("z", 15.9, (0, 16))]},
    }.get(name, {"": [plane("y", 0.25, (0, 16))], "_on_snow": [plane("y", -13.75, (0, 16))]})
    states = {}
    for fade in range(3):
        for kind, elements in shapes.items():
            texture = f"vailor_dread:block/{name}{fade}"
            write(f"models/block/{name}{fade}{kind}.json",
                  {"ambientocclusion": False, "textures": {"particle": texture, "sign": texture}, "elements": elements})
            for facing, turn in TURNS.items():
                key = f"facing={facing},fade={fade}" + ("" if len(shapes) == 1 else f",on_snow={'true' if kind else 'false'}")
                states[key] = {"model": f"vailor_dread:block/{name}{fade}{kind}"} | ({"y": turn} if turn else {})
    write(f"blockstates/{name}.json", {"variants": states})


def draw(rng):
    for name in [*DRAWINGS, "wet_trail"]:
        img = wet_trail(rng) if name == "wet_trail" else drawing(name)
        luck = [[lasts(name, x, y, rng.random()) for x in range(16)] for y in range(16)]
        for fade, left in enumerate(LEFT_AT):
            faded = img.copy()
            for y in range(16):
                for x in range(16):
                    if luck[y][x] > left:
                        faded.putpixel((x, y), (0, 0, 0, 0))
            save(faded, f"block/{name}{fade}.png")
        models(name)


if __name__ == "__main__":
    draw(random.Random(53))

"""Bird cage and rabbit hutch: textures, models, block states and eggs of the new pets. Run from mods/wilds: python art/new_pets_blocks.py"""
import json
from pathlib import Path

from PIL import Image

from animal_canvas import mix
from spawn_eggs import egg

ASSETS = Path("src/main/resources/assets/vailor_wilds")
IRON, BRIGHT, DARK = (168, 170, 176), (212, 214, 218), (112, 114, 122)
TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}


def write(path, data):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent="\t") + "\n", encoding="utf-8", newline="\n")


def picture(name, paint):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = paint(x, y)
            if c:
                img.putpixel((x, y), tuple(round(v) for v in c) + (255,))
    img.save(ASSETS / f"textures/block/{name}.png")


def textures():
    def wire(x, y):
        return BRIGHT if y % 5 == 1 else IRON if (x + y) % 7 else DARK

    # Eleven pixels wide and high: four wires and a hoop.
    def bars(x, y):
        if x > 10 or y > 10:
            return None
        return DARK if y == 5 else wire(x, y) if x in (0, 3, 7, 10) else None

    def front(x, y):
        return None if 3 <= x <= 7 and y >= 3 else bars(x, y)

    # Five by eight.
    def door(x, y):
        if x > 4 or y > 7:
            return None
        return DARK if y in (0, 7) else wire(x, y) if x in (0, 2, 4) else None

    picture("bird_cage_bars", bars)
    picture("bird_cage_front", front)
    picture("bird_cage_door", door)
    # Seen from above a rim and calm metal, from the side its two top rows.
    picture("bird_cage_metal", lambda x, y: BRIGHT if y == 2 or x == 2 else DARK if y == 13 or x == 13 else mix(IRON, DARK, 0.2 if (x + y * 2) % 5 == 0 else 0))
    wood = (172, 132, 80)
    picture("bird_cage_wood", lambda x, y: mix(wood, (110, 78, 44), 0.5 if y % 4 == 3 else 0.12 * ((x * 5 + y // 4 * 3) % 3)))
    # Clean sand with a few seed husks.
    picture("bird_cage_sand", lambda x, y: (196, 168, 108) if (x * 7 + y * 5) % 17 == 0 else mix((226, 210, 164), (206, 188, 140), 0.5 * ((x + y * 3) % 3 == 0)))


SIDES = ("north", "south", "east", "west", "up", "down")


def box(x0, y0, z0, x1, y1, z1, texture, faces=SIDES, uv=None, **special):
    return {"from": [x0, y0, z0], "to": [x1, y1, z1],
            "faces": {f: {**({"uv": uv} if uv else {}), "texture": "#" + special.get(f, texture)} for f in faces}}


def cage(hanging, is_open):
    pane = [0, 0, 11, 11]
    parts = [
        box(2, 0, 2, 14, 2, 14, "metal", up="sand", down="wood", north="wood", south="wood", east="wood", west="wood"),
        box(2.5, 2, 2.5, 2.5, 13, 13.5, "bars", ("east", "west"), pane),
        box(13.5, 2, 2.5, 13.5, 13, 13.5, "bars", ("east", "west"), pane),
        box(2.5, 2, 13.5, 13.5, 13, 13.5, "bars", ("north", "south"), pane),
        box(2.5, 2, 2.5, 13.5, 13, 2.5, "front", ("north", "south"), pane),
        box(2.5, 3, 6, 13.5, 4, 7, "wood"),
        # A lid in two steps, and what it is carried by.
        box(2, 13, 2, 14, 14, 14, "metal"),
        box(3, 14, 3, 13, 14.5, 13, "metal"),
        box(5, 14.5, 5, 11, 15, 11, "metal"),
    ]
    if hanging:
        parts.append(box(7, 15, 7, 9, 16, 9, "metal"))
    if is_open:
        parts.append(box(5.5, 2, -2.5, 5.5, 10, 2.5, "door", ("east", "west"), [0, 0, 5, 8]))
    else:
        parts.append(box(5.5, 2, 2.4, 10.5, 10, 2.4, "door", ("north", "south"), [0, 0, 5, 8]))
    return {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"particle": "vailor_wilds:block/bird_cage_metal", **{t: f"vailor_wilds:block/bird_cage_{t}" for t in ("bars", "front", "door", "metal", "wood", "sand")}},
            "elements": parts}


def gate(x0, x1, z0, z1):
    """One leaf: a frame with wire in it. It is a pixel thin one way."""
    along_x = x1 - x0 > z1 - z0
    parts = [box(x0, 3, z0, x1, 4, z1, "planks"), box(x0, 13, z0, x1, 14, z1, "planks")]
    if along_x:
        parts += [box(x0, 4, z0, x0 + 1, 13, z1, "planks"), box(x1 - 1, 4, z0, x1, 13, z1, "planks"),
                  box(x0 + 1, 4, z0 + 0.5, x1 - 1, 13, z0 + 0.5, "mesh", ("north", "south"))]
    else:
        parts += [box(x0, 4, z0, x1, 13, z0 + 1, "planks"), box(x0, 4, z1 - 1, x1, 13, z1, "planks"),
                  box(x0 + 0.5, 4, z0 + 1, x0 + 0.5, 13, z1 - 1, "mesh", ("east", "west"))]
    return parts


def fitted(part):
    """The game's own choice of texture pixels, moved where it would reach past the picture (the eaves, and the wide model in the hand)."""
    (x0, y0, z0), (x1, y1, z1) = part["from"], part["to"]
    sides = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0),
             "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0), "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}

    def inside(low, high):
        by = -low if low < 0 else min(0, 16 - high)
        return max(0, low + by), min(16, high + by)

    faces = {}
    for side, face in part["faces"].items():
        u0, v0, u1, v1 = sides[side]
        (u0, u1), (v0, v1) = inside(u0, u1), inside(v0, v1)
        faces[side] = {"uv": [u0, v0, u1, v1], **face}
    return {**part, "faces": faces}


def half(right, is_open):
    """The front looks north, so whoever stands before it has x = 0 on the right."""
    outer = lambda x0, x1: (x0, x1) if right else (16 - x1, 16 - x0)

    def out(x0, y0, z0, x1, y1, z1, *rest):
        a, b = outer(x0, x1)
        return box(a, y0, z0, b, y1, z1, *rest)

    parts = [
        box(0, 0, 0, 16, 2, 16, "planks"),
        out(1, 2, 1, 16, 3, 14, "straw", ("up", "north")),
        box(0, 2, 14, 16, 14, 16, "planks"),
        out(0, 2, 0, 2, 14, 2, "planks"),
        out(0, 12, 2, 1, 14, 14, "planks"),
        out(0.5, 2, 2, 0.5, 12, 14, "mesh", ("east", "west")),
        box(0, 14, -1, 16, 15, 16, "roof"),
        box(0, 15, 4, 16, 16, 16, "roof"),
    ]
    if is_open:
        parts += gate(*outer(1, 2), 2, 14)
    else:
        parts += gate(*outer(2, 16), 0, 1)
    return [fitted(part) for part in parts]


HUTCH = {"particle": "vailor_wilds:block/pet_hutch_planks", **{t: f"vailor_wilds:block/pet_hutch_{t}" for t in ("planks", "roof", "straw", "mesh")}}


def models():
    states = {}
    for hanging in (False, True):
        for is_open in (False, True):
            name = "bird_cage" + ("_hanging" if hanging else "") + ("_open" if is_open else "")
            write(f"models/block/{name}.json", cage(hanging, is_open))
            for way, turn in TURNS.items():
                states[f"facing={way},hanging={str(hanging).lower()},open={str(is_open).lower()}"] = {"model": f"vailor_wilds:block/{name}", **({"y": turn} if turn else {})}
    write("blockstates/bird_cage.json", {"variants": states})
    states = {}
    for right in (False, True):
        for is_open in (False, True):
            name = "rabbit_hutch_" + ("right" if right else "left") + ("_open" if is_open else "")
            write(f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": HUTCH, "elements": half(right, is_open)})
            for way, turn in TURNS.items():
                states[f"facing={way},open={str(is_open).lower()},right={str(right).lower()}"] = {"model": f"vailor_wilds:block/{name}", **({"y": turn} if turn else {})}
    write("blockstates/rabbit_hutch.json", {"variants": states})
    # In the hand both halves together, half as big.
    whole = []
    for right in (False, True):
        for part in half(right, False):
            shift = -8 if right else 8
            whole.append({**part, "from": [part["from"][0] + shift, *part["from"][1:]], "to": [part["to"][0] + shift, *part["to"][1:]]})
    write("models/item/rabbit_hutch.json", {"parent": "minecraft:block/block", "textures": HUTCH, "elements": whole, "display": {
        "gui": {"rotation": [30, 225, 0], "scale": [0.42, 0.42, 0.42]},
        "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
        "fixed": {"rotation": [0, 180, 0], "scale": [0.45, 0.45, 0.45]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.28, 0.28, 0.28]},
        "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3, 0.3, 0.3]},
        "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.3, 0.3, 0.3]}}})
    write("items/bird_cage.json", {"model": {"type": "minecraft:model", "model": "vailor_wilds:block/bird_cage"}})
    write("items/rabbit_hutch.json", {"model": {"type": "minecraft:model", "model": "vailor_wilds:item/rabbit_hutch"}})


EGGS = {
    "maine_coon": (dict(b=(142, 100, 66), d=(78, 52, 36), c=(228, 208, 176), y=(214, 178, 62), p=(206, 134, 128)),
                   {0: ".d......", 1: ".bb.....", 2: ".bpb....", 3: "..bbb.d.", 4: "...b..d.", 5: "......d.", 7: "...yk...", 8: "d.......", 9: "dd...ccc", 10: "...ccccp", 11: ".ccccccc", 12: "cccccccc", 13: "..cccccc", 14: "...ccccc"}),
    "sphynx": (dict(b=(226, 180, 158), d=(194, 142, 124), P=(230, 156, 144), p=(230, 156, 144), i=(120, 190, 214)),
               {0: "bb......", 1: "bpb.....", 2: "bppb....", 3: ".bppb...", 4: "..bbb.dd", 6: "......dd", 7: "...ik...", 10: ".......P", 11: "..d.....", 13: "...ddddd"}),
    "bengal": (dict(b=(222, 162, 90), d=(66, 42, 32), c=(244, 226, 194), g=(108, 176, 88), P=(196, 118, 108)),
               {1: "..bb....", 2: "..bbb...", 3: ".....d.d", 4: "...d.d.d", 6: "..d.....", 7: "...gk...", 8: "..d.....", 9: ".dd..ccc", 10: "....cccP", 11: "..d.cccc", 12: ".dd..ccc", 13: "....d...", 14: "......d."}),
    "scottish_fold": (dict(b=(140, 148, 162), d=(98, 106, 120), c=(190, 196, 206), o=(232, 164, 58), P=(168, 130, 136)),
                      {2: "..ddd...", 3: "..dddd..", 4: "...ddd..", 7: "..ok....", 9: "....cccc", 10: "...ccccP", 11: "...ccccc", 12: "....cccc", 14: "....cccc"}),
    "budgie": (dict(b=(124, 208, 78), y=(250, 226, 78), d=(70, 82, 46), O=(226, 176, 88), v=(92, 92, 190), B=(86, 126, 206)),
               {2: "......yy", 3: "....yyyy", 4: "....yyyy", 5: "...yyyyy", 6: "..dyyyyy", 7: "..yykyyB", 8: "..dyyyyO", 9: "..yyvyyO", 10: "...yyyyy", 11: ".d......", 12: ".yy.....", 13: "..d....."}),
    "cockatiel": (dict(b=(134, 134, 140), y=(246, 222, 96), h=(240, 214, 92), O=(150, 140, 142), o=(228, 122, 54), W=(240, 240, 236)),
                  {0: ".......h", 1: "......hh", 2: "......hh", 3: "....yyyy", 4: "....yyyy", 5: "...yyyyy", 6: "...yyyyy", 7: "...ykyyO", 8: "...yyyyO", 9: "...ooyyy", 10: "....yyyy", 11: ".W......", 12: ".WW.....", 13: "..W....."}),
    "lop_rabbit": (dict(b=(172, 124, 82), d=(118, 80, 52), c=(236, 218, 194), P=(220, 146, 150)),
                   {2: "......cc", 3: "...bbbcc", 4: ".dddbbbc", 5: "dddd...c", 6: "dddd...c", 7: "ddddk..c", 8: "dddd...c", 9: "dddd..cc", 10: ".dd..ccP", 11: ".....ccc", 12: "....cccc", 13: "...ccccc", 14: "....cccc"}),
    "angora_rabbit": (dict(b=(238, 234, 230), p=(226, 178, 176), g=(206, 200, 198), P=(220, 146, 150)),
                      {0: "...bb...", 1: "...pb...", 2: "...pb...", 3: "...pb...", 4: "..bpb...", 6: ".g......", 7: "....k...", 8: "g.......", 10: ".g.....P", 11: "g..g....", 12: "..g..g..", 13: "...g..g."}),
}


def eggs():
    for name, (palette, face) in EGGS.items():
        egg(palette, face).save(ASSETS / f"textures/item/{name}_spawn_egg.png")
        write(f"items/{name}_spawn_egg.json", {"model": {"type": "minecraft:model", "model": f"vailor_wilds:item/{name}_spawn_egg"}})
        write(f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"vailor_wilds:item/{name}_spawn_egg"}})


if __name__ == "__main__":
    textures()
    models()
    eggs()

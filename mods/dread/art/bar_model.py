"""Writes the block models of the door bar and the steadfast candle, and which way each hangs. Run from anywhere."""
import json

from canvas import ART

ASSETS = ART.parent / "src/main/resources/assets/vailor_dread"
SIDES = ("north", "south", "east", "west")


def box(lo, hi, uvs, texture="t", **more):
    return {"from": lo, "to": hi, **more, "faces": {side: {"uv": uv[:4], "texture": f"#{texture}", **({"rotation": uv[4]} if len(uv) > 4 else {})}
                                                    for side, uv in uvs.items()}}


def around(uv, ends):
    return {**{side: uv for side in SIDES}, "up": ends, "down": ends}


def shift(element, z):
    return {**element, "from": element["from"][:2] + [element["from"][2] + z], "to": element["to"][:2] + [element["to"][2] + z]}


def model(name, elements):
    return {"parent": "minecraft:block/block", "textures": {"t": f"vailor_dread:block/{name}", "particle": f"vailor_dread:block/{name}"}, "elements": elements}


BEAM, END, STRAP, IRON = [0, 0, 16, 6], [0, 7, 2, 13], [6, 7, 10, 16], [7, 9, 9, 11]
# Against a door to the north. Two straps hold it, and the latch sits in the middle.
SHUT = [
    box([0, 4.5, 0.5], [16, 9.5, 2.5], {"north": BEAM, "south": BEAM, "up": [0, 0, 16, 2], "down": [0, 4, 16, 6], "east": END, "west": END}),
    box([2, 4, 0], [4, 10, 3], around([6, 7, 8, 13], IRON)),
    box([12, 4, 0], [14, 10, 3], around([6, 7, 8, 13], IRON)),
    box([6.5, 5.5, 2.5], [9.5, 8.5, 3], around([9, 9, 12, 12], IRON)),
]
# Swung up beside the way through.
ALONG = [0, 0, 16, 5]
LIFTED = [
    box([0.5, 0, 0.5], [3.5, 16, 2.5], {"north": [*ALONG, 90], "south": [*ALONG, 90], "east": [0, 0, 16, 2, 90], "west": [0, 4, 16, 6, 90],
                                        "up": END, "down": END}),
    box([0, 6, 0], [4, 8, 3], around([6, 8, 10, 10], IRON)),
]
FLAME = [8, 0, 13, 7]
TURNED = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
CANDLE = [
    box([5.5, 0, 5.5], [10.5, 8, 10.5], around([0, 0, 5, 8], [0, 9, 5, 14])),
    box([5.5, 7, 8], [10.5, 14, 8], {"north": FLAME, "south": FLAME}, shade=False, light_emission=15, rotation=TURNED),
    box([8, 7, 5.5], [8, 14, 10.5], {"east": FLAME, "west": FLAME}, shade=False, light_emission=15, rotation=TURNED),
]


def write(path, content):
    path.write_text(json.dumps(content, indent="\t") + "\n", newline="\n")


def draw():
    models = ASSETS / "models/block"
    write(models / "door_bar.json", model("door_bar", SHUT))
    write(models / "door_bar_deep.json", model("door_bar", [shift(element, -13) for element in SHUT]))
    write(models / "door_bar_lifted.json", model("door_bar", LIFTED))
    write(models / "steadfast_candle.json", model("steadfast_candle", CANDLE))
    variants = {}
    for turn, facing in enumerate(("north", "east", "south", "west")):
        for deep in (False, True):
            for lifted in (False, True):
                name = "lifted" if lifted else "deep" if deep else ""
                variant = {"model": "vailor_dread:block/door_bar" + (f"_{name}" if name else "")}
                if turn:
                    variant["y"] = 90 * turn
                variants[f"deep={str(deep).lower()},facing={facing},lifted={str(lifted).lower()}"] = variant
    write(ASSETS / "blockstates/door_bar.json", {"variants": variants})
    write(ASSETS / "blockstates/steadfast_candle.json", {"variants": {"": {"model": "vailor_dread:block/steadfast_candle"}}})


if __name__ == "__main__":
    draw()

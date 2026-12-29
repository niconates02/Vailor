"""Writes the bone chime's block models: the same bones, hanging four ways. Run from anywhere."""
import json

from canvas import ART

MODELS = ART.parent / "src/main/resources/assets/vailor_dread/models/block"
# Where each string is tied, how long it is, how long its bone is, and how it takes part in a tremble.
BONES = [(3, 8, 2, 5, 9), (13, 8, 3, 4, -7), (8, 3, 4, 5, -8), (8, 13, 2, 4, 6), (8, 8, 3, 7, 5)]
TOP = 14
STICK, STRING, BONE, KNOB = [0, 0, 12, 1], [15, 0, 16, 4], [0, 4, 2, 11], [3, 4, 6, 7]


def box(lo, hi, uvs, rotation=None):
    faces = {side: {"uv": uv, "texture": "#chime"} for side, uv in uvs.items()}
    element = {"from": lo, "to": hi, "faces": faces}
    if rotation:
        element["rotation"] = rotation
    return element


def sides(uv, ends):
    return {**{s: uv for s in ("north", "south", "east", "west")}, "up": ends, "down": ends}


def model(lean):
    """lean(index) gives the angle a bone hangs at."""
    stick_x = {"north": STICK, "south": STICK, "up": STICK, "down": STICK, "east": [0, 0, 1, 1], "west": [0, 0, 1, 1]}
    stick_z = {"east": STICK, "west": STICK, "up": {}, "down": {}, "north": [0, 0, 1, 1], "south": [0, 0, 1, 1]}
    elements = [
        box([7.5, 15, 7.5], [8.5, 16, 8.5], sides([15, 0, 16, 1], [15, 0, 16, 1])),
        box([2, 14, 7.5], [14, 15, 8.5], stick_x),
        box([7.5, 13.9, 2], [8.5, 14.9, 14], {**stick_z, "up": [0, 0, 1, 12], "down": [0, 0, 1, 12]}),
    ]
    # Along the grain, seen from above and below.
    for face in ("up", "down"):
        elements[2]["faces"][face] = {"uv": STICK, "rotation": 90, "texture": "#chime"}
    for i, (x, z, string, length, _) in enumerate(BONES):
        angle = lean(i)
        turn = {"origin": [x, TOP, z], "axis": "z", "angle": angle} if angle else None
        y = TOP - string
        elements.append(box([x - 0.5, y, z], [x + 0.5, TOP, z],
                            {"north": [15, 0, 16, string], "south": [15, 0, 16, string]}, turn))
        elements.append(box([x, y, z - 0.5], [x, TOP, z + 0.5],
                            {"east": [15, 0, 16, string], "west": [15, 0, 16, string]}, turn))
        elements.append(box([x - 1.5, y - 1.5, z - 1], [x + 1.5, y, z + 1], sides([3, 4, 6, 5.5], KNOB), turn))
        elements.append(box([x - 1, y - length, z - 1], [x + 1, y - 1.5, z + 1], sides([0, 4, 2, 4 + length - 1.5], [0, 4, 2, 6]), turn))
        elements.append(box([x - 1.5, y - length - 1.5, z - 1], [x + 1.5, y - length, z + 1], sides([3, 8, 6, 9.5], KNOB), turn))
    return {"parent": "minecraft:block/block", "textures": {"chime": "vailor_dread:block/bone_chime", "particle": "vailor_dread:block/bone_chime"},
            "elements": elements}


def draw():
    MODELS.mkdir(parents=True, exist_ok=True)
    ways = {"still": lambda i: 0, "left": lambda i: -14 - 3 * (i % 3), "right": lambda i: 14 + 3 * (i % 3), "trembling": lambda i: BONES[i][4]}
    for name, lean in ways.items():
        (MODELS / f"bone_chime_{name}.json").write_text(json.dumps(model(lean), indent="\t") + "\n", newline="\n")


if __name__ == "__main__":
    draw()

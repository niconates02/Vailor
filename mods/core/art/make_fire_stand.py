"""Writes the model and the texture of the iron legs that hold pots over an open fire. Run from anywhere."""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/vailor_core"
IRON = [(0x26, 0x26, 0x27), (0x34, 0x34, 0x36), (0x45, 0x45, 0x47), (0x58, 0x58, 0x5B), (0x70, 0x70, 0x73)]


def iron():
    """Black wrought iron, light on one edge: upright bars on the left, lying ones on the right."""
    rng = random.Random(4)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            level = (3 if (x if x < 8 else y) % 2 == 0 else 1) + rng.choice((-1, 0, 0, 0, 0, 1))
            im.putpixel((x, y), IRON[max(0, min(4, level))] + (255,))
    return im


def box(low, high, upright):
    (x0, y0, z0), (x1, y1, z1) = low, high
    sides = {f: {"uv": [0, 0, 2, 16] if upright else [8, 0, 16, 2], "texture": "#iron"} for f in ("north", "south", "east", "west")}
    ends = {f: {"uv": [8, 0, 16, 2] if x1 - x0 >= z1 - z0 else [0, 0, 2, 16], "texture": "#iron"} for f in ("up", "down")}
    return {"from": low, "to": high, "faces": {**sides, **ends}}


def main():
    legs = [box([x, -16, z], [x + 2, 0, z + 2], True) for x in (-0.3, 14.3) for z in (-0.3, 14.3)]
    feet = [box([x, -16, z], [x + 3, -15, z + 3], False) for x in (-0.8, 13.8) for z in (-0.8, 13.8)]
    # The ring that the pot sits in, just under it, and two bars across the fire.
    ring = [box([1.7, -1.8, z], [14.3, -0.2, z + 1.6], False) for z in (-0.1, 14.5)] + [box([x, -1.8, 1.7], [x + 1.6, -0.2, 14.3], False) for x in (-0.1, 14.5)]
    bars = [box([1.4, -1.2, z], [14.6, 0, z + 1.4], False) for z in (4.3, 10.3)] + [box([x, -1.3, 1.4], [x + 1.4, -0.1, 14.6], False) for x in (4.3, 10.3)]
    path = ASSETS / "models/block/fire_stand.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps({"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {
        "iron": "vailor_core:block/fire_stand", "particle": "vailor_core:block/fire_stand"}, "elements": legs + feet + ring + bars}, indent="\t") + "\n", encoding="utf-8")
    path = ASSETS / "textures/block/fire_stand.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    iron().save(path)


if __name__ == "__main__":
    main()

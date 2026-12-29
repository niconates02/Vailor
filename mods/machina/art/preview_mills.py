"""Draws the example windmills to preview_mills.png from the game's own block models, turned the way TurningRenderer turns them.

Run from anywhere: python preview_mills.py [folder]. Reads the unpacked game assets in .mc-sources, which are never copied into the mod.
"""
import json
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

import make_mill_commands as mills
from preview import ASSETS, CORNERS, Scene, move, rot

VANILLA = Path(__file__).resolve().parents[3] / ".mc-sources/minecraft-client/assets"
cache = {}
FULL = {"wool", "log", "planks", "terracotta", "cobblestone"}
SIDES = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}


def read(kind, name):
    space, path = name.split(":") if ":" in name else ("minecraft", name)
    root = ASSETS.parent if space == "vailor_machina" else VANILLA
    return root / space / kind / path


def model(name):
    if name not in cache:
        m = json.loads(Path(str(read("models", name)) + ".json").read_text(encoding="utf-8"))
        above = model(m["parent"]) if m.get("parent") and not m["parent"].startswith("builtin") else {}
        cache[name] = {"textures": {**above.get("textures", {}), **m.get("textures", {})}, "elements": m.get("elements", above.get("elements", []))}
    return cache[name]


def texture(m, ref):
    while isinstance(ref, str) and ref.startswith("#"):
        ref = m["textures"][ref[1:]]
    ref = ref["sprite"] if isinstance(ref, dict) else ref
    if "tex:" + ref not in cache:
        im = Image.open(Path(str(read("textures", ref)) + ".png")).convert("RGBA")
        cache["tex:" + ref] = np.asarray(im.crop((0, 0, 16, 16)), dtype=float)
    return cache["tex:" + ref]


def variants(state):
    """Every model a block state is drawn from, with its turns."""
    name, props = re.fullmatch(r"([^\[]+)(?:\[(.*)])?", state).groups()
    props = dict(p.split("=") for p in props.split(",")) if props else {}
    data = json.loads(Path(str(read("blockstates", name)) + ".json").read_text(encoding="utf-8"))

    def fits(when):
        return all(props.get(k, "false") in str(v).lower().split("|") for k, v in when.items())
    if "variants" in data:
        picks = [v for k, v in data["variants"].items() if all(props.get(p.split("=")[0], p.split("=")[1]) == p.split("=")[1] for p in k.split(",") if p)][:1]
    else:
        picks = [part["apply"] for part in data["multipart"] if "when" not in part or fits(part["when"])]
    return [p[0] if isinstance(p, list) else p for p in picks]


def default_uv(face, a, b):
    return {"north": (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]), "south": (a[0], 16 - b[1], b[0], 16 - a[1]),
            "west": (a[2], 16 - b[1], b[2], 16 - a[1]), "east": (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]),
            "up": (a[0], a[2], b[0], b[2]), "down": (a[0], 16 - b[2], b[0], 16 - a[2])}[face]


def add(scene, state, pose, hidden=()):
    """Adds one block, whose corner is at the origin of pose, without the full faces in hidden."""
    for pick in variants(state):
        m = model(pick["model"])
        turn = move(0.5, 0.5, 0.5) @ rot("y", -pick.get("y", 0)) @ rot("x", -pick.get("x", 0)) @ move(-0.5, -0.5, -0.5)
        for e in m["elements"]:
            for face, f in e["faces"].items():
                out = tuple(np.rint((turn[:3, :3] @ np.array(SIDES[face]))).astype(int))
                if out in hidden:
                    continue
                pts = [np.append([(e["to"] if c[i] else e["from"])[i] / 16 for i in range(3)], 1) for c in CORNERS[face]]
                scene.quads.append(([(pose @ turn @ p)[:3] for p in pts], f.get("uv", default_uv(face, e["from"], e["to"])), texture(m, f["texture"])))


def is_full(state):
    return any(word in state for word in FULL)


def build(mill):
    """What stands after the commands: the blocks in front of the shaft that turn, and the rest."""
    hub, lines = mill
    blocks = {}
    for line in lines:
        words = line.split(" ")
        if words[0] == "setblock":
            blocks[tuple(map(int, words[1:4]))] = words[4]
            continue
        a, b = np.array(words[1:4], int), np.array(words[4:7], int)
        low, high = np.minimum(a, b), np.maximum(a, b)
        for x in range(low[0], high[0] + 1):
            for y in range(low[1], high[1] + 1):
                for z in range(low[2], high[2] + 1):
                    inside = low[0] < x < high[0] and low[1] < y < high[1] and low[2] < z < high[2]
                    if words[-1] == "hollow" and inside:
                        blocks.pop((x, y, z), None)
                    else:
                        blocks[x, y, z] = words[7]
    blocks = {at: b for at, b in blocks.items() if not b.endswith(":air")}
    for at, block in blocks.items():
        if block.endswith("_fence"):
            joined = [side for side in ("north", "south", "east", "west") if is_full(blocks.get(tuple(np.add(at, SIDES[side])), "")) or
                      blocks.get(tuple(np.add(at, SIDES[side])), "").endswith("_fence")]
            blocks[at] = block + "[" + ",".join(f"{side}=true" for side in joined) + "]" if joined else block
    return hub, blocks


def scene(mill, angle):
    hub, blocks = build(mill)
    s = Scene()
    middle = move(0.5, hub + 0.5, 0.5)
    turn = middle @ rot("z", angle) @ np.linalg.inv(middle)
    for (x, y, z), block in blocks.items():
        if "shaft" in block:
            s.axle((x, y, z), "z", angle)
            continue
        arm = z >= 0
        hidden = [d for d in SIDES.values() if is_full(block) and is_full(blocks.get((x + d[0], y + d[1], z + d[2]), "")) and ((z + d[2]) >= 0) == arm]
        add(s, block, (turn if arm else np.eye(4)) @ move(x, y, z), hidden)
    s.turning("mill_hub", (0, hub, 0), "south", angle)
    return s


def main():
    folder = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent
    wool, log = mills.wool_mill(), mills.log_mill()
    shots = [scene(wool, 0).draw((560, 640), 0, 0, 40, (0.5, 7, 0)), scene(wool, -25).draw((560, 640), -30, 12, 40, (0.5, 7, 0)),
             scene(log, 0).draw((560, 640), 0, 0, 23, (0.5, 12.5, 0)), scene(log, -25).draw((560, 640), -35, 12, 23, (0.5, 12.5, -2))]
    sheet = Image.new("RGB", (1120, 1280))
    for i, shot in enumerate(shots):
        sheet.paste(shot, (i % 2 * 560, i // 2 * 640))
    sheet.save(folder / "preview_mills.png")


if __name__ == "__main__":
    main()

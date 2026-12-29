"""Draws the block models as they look in the game, from the real model files: python blocks.py <out.png>"""
import json
import os
import sys
import numpy as np
from PIL import Image
from people import turn

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "vailor_kingdom")
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def corners(side, a, b):
    """The top left corner of a side as seen from outside, then the corners right of it and below it."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)),
            "north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)),
            "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)), "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0))}[side]


def natural(side, a, b):
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0], "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
            "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0]}[side]


def load(name):
    model = json.load(open(os.path.join(ASSETS, "models", "block", name + ".json"), encoding="utf8"))
    if "elements" not in model:
        parent = load(model["parent"].split("block/")[1])
        return {"elements": parent["elements"], "textures": parent["textures"] | model["textures"]}
    return model


def draw(name, yaw, pitch=30, scale=8):
    model = load(name)
    size = 28 * scale
    image, depth = np.zeros((size, size, 4)), np.full((size, size), np.inf)
    # Seen from the north, with the world's y pointing up and the picture's down.
    view = turn("x", pitch) @ np.diag([-1, -1, 1]) @ turn("y", yaw)
    for element in model["elements"]:
        for side, face in element["faces"].items():
            a, b, c = [view @ (np.array(p, float) - 8) for p in corners(side, element["from"], element["to"])]
            across, down = b - a, c - a
            det = across[0] * down[1] - across[1] * down[0]
            if det <= 1e-6:
                continue
            texture = model["textures"][face["texture"][1:]].split("block/")[1]
            pixels = np.asarray(Image.open(os.path.join(ASSETS, "textures", "block", texture + ".png")).convert("RGBA")).astype(float)
            u0, v0, u1, v1 = face.get("uv") or natural(side, element["from"], element["to"])
            gy, gx = np.mgrid[0:size, 0:size]
            px, py = (gx + 0.5 - size / 2) / scale - a[0], (gy + 0.5 - size / 2) / scale - a[1]
            s, t = (px * down[1] - py * down[0]) / det, (py * across[0] - px * across[1]) / det
            z = a[2] + s * across[2] + t * down[2]
            inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z < depth)
            colour = pixels[np.clip((v0 + t * (v1 - v0)).astype(int), 0, 15), np.clip((u0 + s * (u1 - u0)).astype(int), 0, 15)]
            inside &= colour[..., 3] > 25
            image[inside, :3], image[inside, 3], depth[inside] = colour[inside][:, :3] * SHADE[side], 255, z[inside]
    return Image.fromarray(image.clip(0, 255).astype("uint8"), "RGBA")


if __name__ == "__main__":
    names, yaws = ("hearthstone", "hearthstone_lit", "charter", "charter_sealed", "boundary_stake", "patrol_post_1", "patrol_post_2", "patrol_post_3", "patrol_post_4"), (35, 215)
    pictures = [[draw(name, yaw) for name in names] for yaw in yaws]
    w = pictures[0][0].width
    out = Image.new("RGBA", (w * len(names), w * len(yaws)), (126, 158, 104, 255))
    for y, row in enumerate(pictures):
        for x, picture in enumerate(row):
            out.alpha_composite(picture, (x * w, y * w))
    out.convert("RGB").save(sys.argv[1])

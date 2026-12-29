"""Draws the plants whose models are more than two crossed pictures, so their shape can be judged without the game.

Run from mods/wilds: python art/preview_plants.py
Reads the generated model files, so what is drawn is what the game gets.
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).parent
ASSETS = HERE.parent / "src/main/resources/assets/vailor_wilds"
SIZE, SCALE = 300, 11
YAW, PITCH = math.radians(28), math.radians(28)
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.62, "west": 0.62}
# Corner, then the directions in which the picture's x and y run, as (axis, from-or-to) choices of the box.
CORNERS = {
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
}


def default_uv(face, a, b):
    if face in ("up", "down"):
        return [a[0], a[2], b[0], b[2]]
    if face in ("north", "south"):
        return [a[0], 16 - b[1], b[0], 16 - a[1]]
    return [a[2], 16 - b[1], b[2], 16 - a[1]]


def turn(p, rotation):
    if not rotation:
        return p
    ox, _, oz = rotation["origin"]
    a = math.radians(rotation["angle"])
    x, z = p[0] - ox, p[2] - oz
    return (ox + x * math.cos(a) + z * math.sin(a), p[1], oz - x * math.sin(a) + z * math.cos(a))


def project(p):
    x, y, z = p[0] - 8, p[1] - 6, p[2] - 8
    x, z = x * math.cos(YAW) - z * math.sin(YAW), x * math.sin(YAW) + z * math.cos(YAW)
    y, z = y * math.cos(PITCH) - z * math.sin(PITCH), y * math.sin(PITCH) + z * math.cos(PITCH)
    return SIZE / 2 + x * SCALE, SIZE / 2 - y * SCALE, z


def draw(name):
    model = json.loads((ASSETS / f"models/block/{name}.json").read_text())
    pictures = {k: Image.open(ASSETS / "textures" / (v.split(":")[1] + ".png")).convert("RGBA") for k, v in model["textures"].items()}
    canvas = Image.new("RGB", (SIZE, SIZE), (150, 180, 205))
    depth = {}
    for element in model["elements"]:
        a, b = element["from"], element["to"]
        for face, facts in element["faces"].items():
            u0, v0, u1, v1 = facts.get("uv", default_uv(face, a, b))
            corners = [turn([(a, b)[pick][axis] for axis, pick in enumerate(c)], element.get("rotation")) for c in CORNERS[face]]
            origin, right, down = corners
            picture = pictures[facts["texture"][1:]]
            steps = 7 * max(1, int(max(abs(u1 - u0), abs(v1 - v0)))) * 2
            for i in range(steps):
                for j in range(steps):
                    s, t = (i + 0.5) / steps, (j + 0.5) / steps
                    u, v = u0 + (u1 - u0) * s, v0 + (v1 - v0) * t
                    colour = picture.getpixel((min(15, int(u)) % 16, min(15, int(v)) % 16))
                    if colour[3] == 0:
                        continue
                    x, y, z = project([origin[k] + (right[k] - origin[k]) * s + (down[k] - origin[k]) * t for k in range(3)])
                    spot = (int(x), int(y))
                    if 0 <= spot[0] < SIZE and 0 <= spot[1] < SIZE and z > depth.get(spot, -99):
                        depth[spot] = z
                        light = 1 if "shade_direction_override" in element else SHADE[face]
                        canvas.putpixel(spot, tuple(round(v * light) for v in colour[:3]))
    ImageDraw.Draw(canvas).text((6, 6), name, fill=(20, 20, 20))
    return canvas


if __name__ == "__main__":
    names = ["prickly_pear", "prickly_pear_ripe", "tumbleweed", "moss_campion", "lotus", "water_lettuce"]
    sheet = Image.new("RGB", (SIZE * 3, SIZE * 2))
    for i, name in enumerate(names):
        sheet.paste(draw(name), (i % 3 * SIZE, i // 3 * SIZE))
    sheet.save(HERE / "plants_models_preview.png")

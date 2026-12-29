"""Draws the real models and textures to preview.png the way TurningRenderer places them, without the game.

Run from anywhere: python preview.py [folder]. Shows meshing gears, each source, each machine and a windmill.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parent / "src/main/resources/assets/vailor_machina"
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}
cache = {}


def rot(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    m = np.eye(4)
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    m[i, i] = m[j, j] = c
    m[i, j], m[j, i] = -s, s
    return m


def move(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


STAND = {"up": np.eye(4), "down": rot("x", 180), "east": rot("z", -90), "west": rot("z", 90), "south": rot("x", 90), "north": rot("x", -90)}
SIGN = {"up": 1, "south": 1, "east": 1, "down": -1, "north": -1, "west": -1}


def load(name):
    if name not in cache:
        cache[name] = json.loads((ASSETS / f"models/block/{name}.json").read_text(encoding="utf-8"))
    return cache[name]


def texture(ref):
    key = "tex:" + ref
    if key not in cache:
        im = Image.open(ASSETS / "textures" / (ref.split(":")[1] + ".png")).convert("RGBA")
        cache[key] = np.asarray(im.crop((0, 0, 16, 16)), dtype=float)
    return cache[key]


CORNERS = {  # top left, bottom left, top right of each face, as picks of (x, y, z) from low 0 / high 1
    "north": ((1, 1, 0), (1, 0, 0), (0, 1, 0)), "south": ((0, 1, 1), (0, 0, 1), (1, 1, 1)),
    "west": ((0, 1, 0), (0, 0, 0), (0, 1, 1)), "east": ((1, 1, 1), (1, 0, 1), (1, 1, 0)),
    "up": ((0, 1, 0), (0, 1, 1), (1, 1, 0)), "down": ((0, 0, 1), (0, 0, 0), (1, 0, 1))}


class Scene:
    def __init__(self):
        self.quads = []

    def add(self, name, pose):
        """pose places a model whose block spans 0..1."""
        m = load(name)
        if m.get("parent", "").endswith("orientable"):
            t = m["textures"]
            m = {"textures": t, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                f: {"uv": [0, 0, 16, 16], "texture": "#front" if f == "north" else "#top" if f in ("up", "down") else "#side"} for f in SHADE}}]}
        for e in m["elements"]:
            local = np.eye(4)
            if "rotation" in e:
                r = e["rotation"]
                o = np.array(r["origin"]) / 16
                local = move(*o) @ rot(r["axis"], r["angle"]) @ move(*-o)
            for face, f in e["faces"].items():
                pts = [np.append([(e["to"] if c[i] else e["from"])[i] / 16 for i in range(3)], 1) for c in CORNERS[face]]
                pts = [(pose @ local @ p)[:3] for p in pts]
                self.quads.append((pts, f["uv"], texture(m["textures"][f["texture"][1:]])))

    def turning(self, name, at, out, angle):
        """Like TurningRenderer: angle is about the positive axis."""
        pose = move(*(np.array(at) + 0.5)) @ STAND[out] @ rot("y", angle * SIGN[out])
        self.add("moving/" + name, pose @ move(-0.5, -0.5, -0.5))
        return pose

    def axle(self, at, axis, angle, teeth=None):
        out = {"x": "east", "y": "up", "z": "south"}[axis]
        self.turning("shaft", at, out, angle)
        if teeth:
            odd = sum(at) % 2
            offset = (22.5 if odd else 0) if teeth == 8 else (0 if odd else 11.25)
            self.turning("small_wheel" if teeth == 8 else "large_wheel", at, out, angle + offset)

    def mill(self, at, out, angle, length, colors=("",)):
        pose = self.turning("mill_hub", at, out, angle)
        for arm in range(4):
            for i in range(1, length + 1):
                self.add(f"moving/{colors[(i - 1) % len(colors)]}sail", pose @ rot("y", arm * 90) @ move(0, 0, i) @ rot("x", 90) @ move(-0.5, -0.5, -0.5))

    def draw(self, size, yaw, pitch, scale, look, back=(148, 176, 214)):
        w, h = size
        image = np.zeros((h, w, 3)) + np.array(back)
        depth = np.full((h, w), np.inf)
        view = rot("x", pitch) @ rot("y", yaw)
        for pts, uv, tex in self.quads:
            v = [(view[:3, :3] @ (p - np.array(look))) for p in pts]
            normal = np.cross(pts[1] - pts[0], pts[2] - pts[0])
            normal = normal / (np.linalg.norm(normal) + 1e-12)
            if np.cross(v[1] - v[0], v[2] - v[0])[2] <= 1e-9:
                continue
            light = 0.8 * abs(normal[2]) ** 2 + 0.6 * abs(normal[0]) ** 2 + (1.0 if normal[1] > 0 else 0.5) * normal[1] ** 2
            s = [np.array((w / 2 + p[0] * scale, h / 2 - p[1] * scale)) for p in v]
            down, right = s[1] - s[0], s[2] - s[0]
            corners = np.array([s[0], s[1], s[2], s[1] + right])
            x0, y0 = np.maximum(np.floor(corners.min(0)).astype(int), 0)
            x1, y1 = np.minimum(np.ceil(corners.max(0)).astype(int) + 1, (w, h))
            if x0 >= x1 or y0 >= y1:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
            det = right[0] * down[1] - right[1] * down[0]
            if abs(det) < 1e-9:
                continue
            dx, dy = gx - s[0][0], gy - s[0][1]
            a = (dx * down[1] - dy * down[0]) / det
            b = (right[0] * dy - right[1] * dx) / det
            z = -(v[0][2] + a * (v[2][2] - v[0][2]) + b * (v[1][2] - v[0][2]))
            tu = np.clip((uv[0] + a * (uv[2] - uv[0])).astype(int), 0, 15)
            tv = np.clip((uv[1] + b * (uv[3] - uv[1])).astype(int), 0, 15)
            color = tex[tv, tu]
            hit = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z < depth[y0:y1, x0:x1]) & (color[..., 3] > 127)
            depth[y0:y1, x0:x1][hit] = z[hit]
            image[y0:y1, x0:x1][hit] = color[..., :3][hit] * light
        return Image.fromarray(np.clip(image, 0, 255).astype("uint8"))


def gears(angle):
    s = Scene()
    s.turning("crank", (0, 0, 1), "south", angle)
    s.axle((0, 0, 0), "z", angle, 8)
    s.axle((1, 0, 0), "z", -angle, 8)
    s.axle((2, 1, 0), "z", angle / 2, 16)
    s.axle((3, 2, 0), "z", -angle, 8)
    s.axle((3, 2, 1), "z", -angle)
    return s


def yard():
    s = Scene()
    s.add("millstone", np.eye(4))
    s.turning("runner_stone", (0, 0, 0), "up", 20)
    s.axle((0, 1, 0), "y", 20)
    s.add("corner_gearbox", move(0, 2, 0))
    s.turning("half_shaft", (0, 2, 0), "down", 20)
    s.turning("half_shaft", (0, 2, 0), "east", 20)
    s.axle((1, 2, 0), "x", 20)
    s.add("clutch_powered", move(2, 2, 0))
    s.turning("half_shaft", (2, 2, 0), "west", 20)
    s.turning("half_shaft", (2, 2, 0), "east", 20)
    facing_south = move(0.5, 0, 0.5) @ rot("y", 180) @ move(-0.5, 0, -0.5)
    s.add("cinderwheel_lit", move(2, 0, 0) @ facing_south)
    s.add("gristjaw", move(4, 0, 0) @ facing_south)
    for x in (2, 4):
        for out in ("east", "west"):
            s.turning("shaft_end", (x, 0, 0), out, 30)
    s.axle((3, 0, 0), "x", 30)
    s.add("sail", move(5.5, 0, 0))
    s.add("sail", move(5.5, 1, 0))
    s.add("sail_lying", move(5.5, 2, 0))
    return s


YAW = {"north": 0, "west": 90, "south": 180, "east": 270}


def standing(at, facing):
    """The pose of a block whose model faces north."""
    return move(*(np.array(at) + 0.5)) @ rot("y", YAW[facing]) @ move(-0.5, -0.5, -0.5)


def belt(s, at, facing, rising, gone, loads=()):
    """gone: blocks the belt has moved. loads: (texture, place). Like BeltRenderer."""
    s.add("belt_rising" if rising else "belt", standing(at, facing))
    pose = move(*(np.array(at) + 0.5)) @ rot("y", YAW[facing])
    lie = pose
    if rising:
        stretch = np.diag([1, 1, math.sqrt(2), 1])
        lie = pose @ move(0, 11 / 16, 0) @ rot("x", 45) @ move(0, -3 / 16, 0) @ stretch
    s.add("moving/belt_slats", lie @ move(0, 0, 0.25 - gone % 0.25) @ move(-0.5, -0.5, -0.5))
    for ref, place in loads:
        here = pose @ move(0, 11.5 / 16 - 0.5 + (place if rising else 0), 0.5 - place)
        if rising:
            here = here @ rot("x", 45)
        here = here @ move(0, 0.45 / 32, 0) @ rot("x", 90) @ np.diag([0.45, 0.45, 0.45, 1])
        for back in (False, True):
            pts = [here @ np.array([x, y, 0, 1]) for x, y in (((0.5, 0.5), (0.5, -0.5), (-0.5, 0.5)) if back else ((-0.5, 0.5), (-0.5, -0.5), (0.5, 0.5)))]
            s.quads.append(([q[:3] for q in pts], [0, 0, 16, 16], texture(ref)))


def works():
    s = Scene()
    flour, scree = "vailor_machina:item/flour", "vailor_machina:item/iron_scree"
    belt(s, (0, 0, 0), "east", False, 0.1, [(flour, 0.2), (scree, 0.7)])
    belt(s, (1, 0, 0), "east", True, 0.1, [(flour, 0.5)])
    belt(s, (2, 1, 0), "east", False, 0.1, [(scree, 0.4)])
    belt(s, (3, 0, 0), "west", True, -0.1, [(flour, 0.6)])
    belt(s, (4, 0, 0), "east", False, 0.1, [(scree, 0.3)])
    for x, y in ((0, 0), (1, 0), (2, 1), (3, 0), (4, 0)):
        for out in ("south", "north"):
            s.turning("shaft_end", (x, y, 0), out, 20)
    s.axle((0, 0, 1), "z", 20)
    for x, cut, lift in ((0, "planks", 0.12), (1.3, "slabs", 0), (2.6, "stairs", -0.12), (3.9, "sticks", 0.06)):
        s.add("sawmill_" + cut, standing((x, 0, 3), "south"))
        s.add("moving/saw_frame", standing((x, lift, 3), "south"))
    for x, pitch in ((5.5, 4), (7, 24)):
        s.add("bellows", standing((x, 0, 3), "west"))
        for name, by in (("bellows_fold", pitch / 2), ("bellows_lid", pitch)):
            hinge = move(0.5, 6 / 16, 3 / 16)
            s.add("moving/" + name, standing((x, 0, 3), "west") @ hinge @ rot("x", -by) @ np.linalg.inv(hinge))
        for out in ("north", "south"):
            s.turning("shaft_end", (x, 0, 3), out, 20)
    s.add("windlass", move(7, 1.6, 0))
    for out in ("east", "west"):
        s.turning("shaft_end", (7, 1.6, 0), out, 20)
    s.turning("windlass_drum", (7, 1.6, 0), "east", 20)
    s.add("moving/rope", move(7, 1.1, 0))
    s.add("moving/rope", move(7, 0.1, 0))
    return s


def main():
    folder = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE
    wheel = Scene()
    wheel.turning("water_wheel", (0, 0, 0), "south", 10)
    wheel.axle((0, 0, 1), "z", 10)
    mill = Scene()
    mill.mill((0, 0, 0), "south", 25, 5, ("red_", "white_", "", "blue_", "yellow_"))
    mill.axle((0, 0, -1), "z", 25)
    shots = [gears(8).draw((620, 460), -28, 20, 118, (1.9, 1.4, 0.5)), gears(8).draw((620, 460), 0, 0, 118, (1.9, 1.4, 0.5)),
             yard().draw((760, 460), -24, 22, 100, (3.2, 1.4, 0.5)), wheel.draw((480, 460), -35, 18, 118, (0.5, 0.5, 0.8)),
             mill.draw((620, 620), -30, 10, 54, (0.5, 0.5, 0.5))]
    width = max(shots[0].width + shots[1].width, shots[2].width + shots[3].width)
    sheet = Image.new("RGB", (width, 460 * 2 + 620), (40, 40, 44))
    sheet.paste(shots[0], (0, 0))
    sheet.paste(shots[1], (620, 0))
    sheet.paste(shots[2], (0, 460))
    sheet.paste(shots[3], (760, 460))
    sheet.paste(shots[4], (0, 920))
    names = ["shaft", "shaft_end", "gear_wood", "dark_wood", "iron_fitting", "gearbox", "clutch", "clutch_powered", "millstone_side",
             "millstone_bed", "runner_stone", "runner_stone_side", "sail"]
    for i, name in enumerate(names):
        tile = Image.open(ASSETS / f"textures/block/{name}.png").convert("RGB").resize((112, 112), Image.NEAREST)
        sheet.paste(tile, (640 + (i % 5) * 118, 940 + (i // 5) * 118))
    flour = Image.open(ASSETS / "textures/item/flour.png").resize((112, 112), Image.NEAREST)
    sheet.paste(flour, (640 + 3 * 118, 940 + 2 * 118), flour)
    sheet.save(folder / "preview.png")

    shots = [works().draw((1240, 560), -24, 24, 130, (3.6, 0.6, 1.8)), works().draw((1240, 460), 150, 24, 130, (3.6, 0.6, 1.8))]
    sheet = Image.new("RGB", (1240, 1140), (40, 40, 44))
    sheet.paste(shots[0], (0, 0))
    sheet.paste(shots[1], (0, 560))
    names = ["sawmill_planks", "sawmill_slabs", "sawmill_stairs", "sawmill_sticks", "sawmill_top", "saw_blade", "belt_top", "belt_slat",
             "bellows_leather", "rope"]
    for i, name in enumerate(names):
        tile = Image.open(ASSETS / f"textures/block/{name}.png").convert("RGB").resize((112, 112), Image.NEAREST)
        sheet.paste(tile, (8 + i * 118, 1024))
    sheet.save(folder / "preview_works.png")


if __name__ == "__main__":
    main()

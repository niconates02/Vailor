"""Draws the items large and the block models from two sides, straight from the mod's own files, to goods_preview.png."""
import json
import math

from PIL import Image, ImageDraw

from canvas import ART, TEXTURES

MODELS = TEXTURES.parent / "models/block"
SCALE = 9


def turn(p, axis, degrees, origin=(8, 8, 8)):
    a = math.radians(degrees)
    x, y, z = (p[i] - origin[i] for i in range(3))
    c, s = math.cos(a), math.sin(a)
    x, y, z = {"x": (x, y * c - z * s, y * s + z * c), "y": (x * c + z * s, y, -x * s + z * c), "z": (x * c - y * s, x * s + y * c, z)}[axis]
    return x + origin[0], y + origin[1], z + origin[2]


CORNERS = {  # top left, top right, bottom left of each face as the game reads its texture
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
}
LIGHT = {"up": 1, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def quads(model, offset=(0, 0, 0), spin=0):
    textures = model["textures"]
    for element in model["elements"]:
        lo, hi = element["from"], element["to"]
        for side, face in element["faces"].items():
            if lo[1] == hi[1] and side == "down":
                continue
            img = Image.open(TEXTURES / (textures[face["texture"][1:]].split(":")[1] + ".png")).convert("RGBA")
            a, b, c = ([lo[i] if not k[i] else hi[i] for i in range(3)] for k in CORNERS[side])
            u0, v0, u1, v1 = face["uv"]
            if face.get("rotation") == 90:
                a, b, c = c, a, [c[i] + b[i] - a[i] for i in range(3)]
            nu, nv = max(1, math.ceil(abs(u1 - u0))), max(1, math.ceil(abs(v1 - v0)))
            for i in range(nu):
                for j in range(nv):
                    texel = img.getpixel((min(15, int(u0 + (u1 - u0) * (i + .5) / nu)), min(15, int(v0 + (v1 - v0) * (j + .5) / nv))))
                    if texel[3] == 0:
                        continue
                    points = []
                    for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1)):
                        s, t = (i + di) / nu, (j + dj) / nv
                        p = [a[k] + (b[k] - a[k]) * s + (c[k] - a[k]) * t for k in range(3)]
                        r = element.get("rotation")
                        if r:
                            p = turn(p, r["axis"], r["angle"], r["origin"])
                        p = turn(p, "y", -spin)
                        points.append([p[k] + offset[k] for k in range(3)])
                    yield points, tuple(int(part * LIGHT[side]) for part in texel[:3])


def picture(faces, yaw, pitch, size, centre=(8, 8, 8)):
    img = Image.new("RGB", size, (112, 124, 104))
    draw = ImageDraw.Draw(img)
    ready = []
    for points, colour in faces:
        seen = [turn(turn(p, "y", yaw, centre), "x", pitch, centre) for p in points]
        ready.append((sum(p[2] for p in seen), [(size[0] / 2 + (p[0] - centre[0]) * SCALE, size[1] / 2 - (p[1] - centre[1]) * SCALE) for p in seen], colour))
    for _, points, colour in sorted(ready, key=lambda r: r[0]):
        draw.polygon(points, fill=colour)
    return img


def load(name):
    return json.loads((MODELS / f"{name}.json").read_text())


def salt_scene(wear):
    dot, side = load(f"hearth_salt_dot{wear}"), load(f"hearth_salt_side{wear}")
    for x, arms in ((0, (90,)), (16, (90, 270)), (32, (270, 180))):
        yield from quads(dot, (x, 0, 0))
        for spin in arms:
            yield from quads(side, (x, 0.05, 0), spin)
    yield from quads(dot, (32, 0, 16))
    yield from quads(side, (32, 0.05, 16), 0)


def draw():
    names = sorted(p.stem for p in (TEXTURES / "item").glob("*.png") if "spawn_egg" not in p.stem)
    sheet = Image.new("RGB", (1400, 880), (139, 139, 139))
    for i, name in enumerate(names):
        img = Image.open(TEXTURES / f"item/{name}.png").convert("RGBA")
        x, y = 10 + (i % 7) * 170, 10 + (i // 7) * 190
        sheet.paste(img.resize((160, 160), 0), (x, y), img.resize((160, 160), 0))
        sheet.paste(img, (x, y + 164), img)
    for i, way in enumerate(("still", "left", "right", "trembling")):
        sheet.paste(picture(quads(load(f"bone_chime_{way}")), 25 if i % 2 == 0 else 50, 12, (190, 210)), (10 + i * 200, 400))
    for i, name in enumerate(("door_bar", "door_bar_lifted", "steadfast_candle")):
        sheet.paste(picture(quads(load(name)), 205, 25, (190, 210)), (810 + i * 195, 400))
    for i in range(3):
        sheet.paste(picture(salt_scene(i), 15, 55, (380, 230), (24, 0, 12)), (10 + i * 395, 630))
    sheet.save(ART / "goods_preview.png")


if __name__ == "__main__":
    draw()

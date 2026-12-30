"""Draws all six allays without starting the game: python preview.py -> allays_preview.png

The parts below are the boxes of the game's allay model, resting in the air, with the bare layout in grey beside them.
The gray one droops as AllayModelMixin has it, and once more as it is while it watches somebody work.
"""
from math import cos, pi, sin

import numpy as np
from PIL import Image, ImageDraw

from make_textures import ART, AWAKE, COLOURS, TEXTURES

# Box: texture corner, corner, size, shrunk by. Then where it hangs, how it is turned, and on what.
HEAD, BODY, RIGHT, LEFT = (0, -3.99, 0), (0, -4, 0), (-1.75, .5, 0), (1.75, .5, 0)
ARM, WING = .436, .436
CELL, SCALE = (264, 236), 13


def turned(points, x=0, y=0, z=0):
    for angle, (a, b) in ((x, (1, 2)), (y, (2, 0)), (z, (0, 1))):
        points = points.copy()
        points[..., a], points[..., b] = points[..., a] * cos(angle) - points[..., b] * sin(angle), points[..., a] * sin(angle) + points[..., b] * cos(angle)
    return points


def texels(sheet, corner, at, size, shrunk=0.0):
    """Every pixel of a box as a little square with its colour."""
    (tx, ty), (w, h, d) = corner, size
    lo = np.array(at, float) - shrunk
    span = np.array(size, float) + 2 * shrunk
    x, y, z = np.eye(3) * span
    faces = [  # Texture corner, size there, and in space: origin, along u, along v.
        (tx + d, ty, w, d, lo + z, x, -z), (tx + d + w, ty, w, d, lo + y + z, x, -z),
        (tx, ty + d, d, h, lo + z, -z, y), (tx + d, ty + d, w, h, lo, x, y),
        (tx + d + w, ty + d, d, h, lo + x, z, y), (tx + 2 * d + w, ty + d, w, h, lo + x + z, -x, y)]
    for u0, v0, nu, nv, origin, du, dv in faces:
        for u in range(nu):
            for v in range(nv):
                colour = sheet[v0 + v, u0 + u]
                if colour[3]:
                    a, b = origin + du * u / nu + dv * v / nv, origin + du * (u + 1) / nu + dv * v / nv
                    yield np.array([a, b, b + dv / nv, a + dv / nv]), colour


def allay(sheet, holds=None, flap=.25, droop=0):
    """The whole creature. Holding something, it stretches its arms out before it."""
    reach, spread, inward = (-1.047, .436, .28) if holds is not None else (0, .436, 0)
    nod, spread = .4 * droop, spread + (.06 - spread) * droop * (holds is None)
    reach -= .12 * droop * (holds is None)
    lift, fold = WING + (-.45 - WING) * droop, (pi / 4 - flap) + (.35 - (pi / 4 - flap)) * .65 * droop
    sunk = np.array((0, droop, 0))
    parts = [
        (((0, 0), (-2.5, -5, -2.5), (5, 5, 5)), HEAD, dict(x=nod), False),
        (((0, 10), (-1.5, 0, -1), (3, 4, 2)), (0, 0, 0), {}, True),
        (((0, 16), (-1.5, 0, -1), (3, 5, 2), -.2), (0, 0, 0), {}, True),
        (((23, 0), (-.75, -.5, -1), (1, 4, 2)), RIGHT, dict(x=reach, y=inward, z=spread), True),
        (((23, 6), (-.25, -.5, -1), (1, 4, 2)), LEFT, dict(x=reach, y=-inward, z=-spread), True),
        (((16, 14), (0, 1, 0), (0, 5, 8)), (-.5, 0, .6), dict(x=lift, y=-fold), True),
        (((16, 14), (0, 1, 0), (0, 5, 8)), (.5, 0, .6), dict(x=lift, y=fold), True)]
    for box, hangs, turn, on_body in parts:
        for square, colour in texels(sheet, *box):
            yield turned(square, **turn) + hangs + (BODY if on_body else (0, 0, 0)) + sunk, colour
    if holds is not None:
        # About where the game puts it: flat, upright, between the hands.
        n, size = holds.shape[0], .42
        for v in range(n):
            for u in range(n):
                if holds[v, u, 3]:
                    z, y = -2.2 - (u - 3) * size, 1.8 + (v - 13) * size
                    yield np.array([[0, y, z], [0, y, z - size], [0, y + size, z - size], [0, y + size, z]], float) + BODY, holds[v, u]


def view(sheet, yaw, holds=None, back=(150, 178, 204), dim=1.0, pitch=.14, droop=0):
    big = Image.new("RGBA", CELL, (*back, 255))
    squares = []
    for square, colour in allay(sheet, holds, droop=droop):
        a, b, _, d = square
        normal = np.cross(b - a, d - a)
        normal = turned(normal / (np.linalg.norm(normal) or 1), y=yaw)
        light = (.8 + .2 * abs(normal[1]) + (.1 * abs(normal[2]) if abs(normal[1]) < .7 else 0)) * dim
        seen = turned(turned(square, y=yaw), x=-pitch)
        squares.append((seen[:, 2].mean(), seen, tuple(int(min(255, c * light)) for c in colour[:3]) + (int(colour[3]),)))
    for _, seen, colour in sorted(squares, key=lambda s: -s[0]):
        layer = Image.new("RGBA", CELL)
        ImageDraw.Draw(layer).polygon([(CELL[0] / 2 + p[0] * SCALE, 160 + p[1] * SCALE) for p in seen], fill=colour)
        big.alpha_composite(layer)
    return big


def layout():
    """The bare boxes: every face in its own grey, a line round each."""
    sheet = np.zeros((32, 32, 4), np.uint8)
    for x, y, w, h, d in ((0, 0, 5, 5, 5), (0, 10, 3, 4, 2), (0, 16, 3, 5, 2), (23, 0, 1, 4, 2), (23, 6, 1, 4, 2), (16, 14, 0, 5, 8)):
        for i, (u, v, a, b) in enumerate(((d, 0, w, d), (d + w, 0, w, d), (0, d, d, h), (d, d, w, h), (d + w, d, d, h), (2 * d + w, d, w, h))):
            for px in range(a):
                for py in range(b):
                    sheet[y + v + py, x + u + px] = (*(150 + 12 * i + 12 * ((px + py) % 2),) * 3, 255)
    return sheet


def without_red_and_green(image):
    """Roughly what somebody sees who cannot tell red from green."""
    rgb = np.asarray(image.convert("RGB")).astype(float) @ np.array([[.625, .7, 0], [.375, .3, .3], [0, 0, .7]])
    return Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8))


def amethyst():
    """Something of our own to hold: a plain shard."""
    img = np.zeros((16, 16, 4), np.uint8)
    for i in range(3, 13):
        for w in range(-1, 2):
            img[15 - i, i + w] = ((198, 156, 240), (150, 100, 206), (108, 66, 168))[w + 1] + (255,)
    return img


def sheet():
    looks = {"layout": layout(), **{name: np.asarray(Image.open(TEXTURES / f"entity/allay/{name}.png").convert("RGBA")) for name in (*COLOURS, *AWAKE)}}
    views = [("front", 0), ("from the side", .7), ("side", pi / 2), ("back", pi), ("back, from the side", pi + .7)]
    wide, tall = CELL
    page = Image.new("RGB", (wide * (len(views) + 4), tall * len(looks)))
    pen = ImageDraw.Draw(page)
    for row, (name, look) in enumerate(looks.items()):
        droop = name == "gray"
        pictures = [(title, view(look, yaw, droop=droop)) for title, yaw in views]
        pictures.append(("holding", view(look, .7, amethyst(), droop=droop)))
        pictures.append(("dusk", view(look, .5, back=(38, 44, 66), dim=.72, droop=droop)))
        pictures.append(("no red or green", without_red_and_green(view(look, .5, droop=droop))))
        flat = Image.fromarray(look).resize((192, 192), Image.NEAREST)
        texture = Image.new("RGBA", CELL, (70, 70, 74, 255))
        texture.alpha_composite(flat, (36, 30))
        pictures.append(("texture", texture))
        for column, (title, picture) in enumerate(pictures):
            page.paste(picture.convert("RGB"), (column * wide, row * tall))
            pen.text((column * wide + 6, row * tall + 5), f"{name}: {title}", fill=(255, 255, 255))
    page.save(ART / "allays_preview.png")


if __name__ == "__main__":
    sheet()

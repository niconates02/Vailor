"""Draws people as they look in the game, from the real model, textures and rules for looks.

    python people.py <file with one encoded person per line> <out.png> [columns] [view ...]

Lines come from SamplePeople.java; a post and a realm colour may follow the looks after a '|'."""
import os
import re
import sys
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "..", "src")
JAVA = "java/com/vailor/kingdom"
TEXTURES = os.path.join(SRC, "main/resources/assets/vailor_kingdom/textures/entity/settler")
DYES = {"red": 0xA8322B, "orange": 0xD9772B, "yellow": 0xDDB33C, "green": 0x5C7A2A, "cyan": 0x2A8586, "blue": 0x3A4A9C, "purple": 0x74389A, "white": 0xE8E6DE}


def read(*path):
    return open(os.path.join(SRC, *path), encoding="utf8").read()


def colours():
    text = read("main", JAVA, "domain/person/Looks.java")
    return {name.lower(): int(value, 16) for name, value in re.findall(r"\b([A-Z_]+)\(0x([0-9A-F]{6})\)", text)}


def model(build):
    text = read("client", JAVA, "client/SettlerModel.java")
    body = lambda name: re.search(name + r"\([^)]*\) \{(.*?)\n\t\}", text, re.S).group(1)
    parts, variables = {}, {}
    source = body("createSlim" if build == "slim" else "createBroad") + body("void common")
    for var, parent, name, numbers in re.findall(r'(?:PartDefinition (\w+) = )?part\((\w+), "(\w+)", ([^;]*)\);', source):
        n = [w.strip() for w in numbers.split(",")]
        v = [float(w.rstrip("F")) for w in n[:-1]]
        variables[var] = name
        parts[name] = dict(parent=variables.get(parent), uv=v[:2], at=v[2:5], size=v[5:8], swell=v[8], pivot=v[9:12], mirror=n[-1] == "true")
    return parts


def turn(axis, degrees):
    a = np.radians(degrees)
    c, s = np.cos(a), np.sin(a)
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]]}[axis])


def faces(part):
    """Each side as its texture rectangle, one corner and two edges."""
    (u, v), (w, h, d), g = part["uv"], part["size"], part["swell"]
    x0, y0, z0 = [a - g for a in part["at"]]
    x1, y1, z1 = [a + s + g for a, s in zip(part["at"], part["size"])]
    if part["mirror"]:
        x0, x1 = x1, x0
    p = lambda *a: np.array(a, float)
    return [((u + d, v + d, w, h), p(x0, y0, z0), p(x1, y0, z0), p(x0, y1, z0), 0.86), ((u + 2 * d + w, v + d, w, h), p(x1, y0, z1), p(x0, y0, z1), p(x1, y1, z1), 0.86),
            ((u, v + d, d, h), p(x0, y0, z1), p(x0, y0, z0), p(x0, y1, z1), 0.66), ((u + d + w, v + d, d, h), p(x1, y0, z0), p(x1, y0, z1), p(x1, y1, z0), 0.66),
            ((u + d, v, w, d), p(x0, y0, z1), p(x1, y0, z1), p(x0, y0, z0), 1.0), ((u + d + w, v, w, d), p(x0, y1, z1), p(x1, y1, z1), p(x0, y1, z0), 0.5)]


def layers(looks, post, realm):
    c = colours()
    build, age, skin, eyes, hair, hair_colour, beard, top, top_colour, bottom, bottom_colour = looks.split()
    plain = 0xFFFFFF
    out = [(f"skin_{build}_{age}", c[skin]), (f"eyes_{eyes}", plain), (f"bottom_{bottom}", c[bottom_colour]), (f"top_{top}_{build}", c[top_colour]),
           (f"trim_{top}_{build}", plain), (f"hair_{hair}", c[hair_colour])]
    if beard != "none":
        out.append((f"beard_{beard}", c[hair_colour]))
    if post == "farmer":
        out.append((f"farmer_{build}", plain))
    post, _, rank = post.partition("+")
    if post not in ("", "farmer", "guard", "archer"):
        out.append((f"{post}_{build}", plain))
    if post in ("guard", "archer"):
        out += [(f"tabard_{build}", DYES.get(realm, plain)), (f"{post}_{build}", plain)]
        out += [("guard_helmet", plain)] if post == "guard" else []
        out += [(f"rank_{rank}_{build}", plain)] if rank else []
    if realm and post not in ("guard", "archer"):
        out.append((f"armband_{build}", DYES.get(realm, plain)))
    return build, out


def draw(looks, post="", realm="", yaw=25, pitch=12, scale=5, stride=18):
    build, passes = layers(looks, post, realm)
    parts = model(build)
    wide, tall = 30 * scale, 40 * scale
    image, depth = np.zeros((tall, wide, 4)), np.full((tall, wide), np.inf)
    view = turn("x", pitch) @ turn("y", yaw)
    swing = {"right_leg": stride, "left_leg": -stride, "right_arm": -stride, "left_arm": stride}
    placed = {}
    for name, part in parts.items():
        inner, offset = turn("x", swing.get(name, 0)), np.array(part["pivot"])
        if part["parent"]:
            m, o = placed[part["parent"]]
            placed[name] = (m @ inner, m @ offset + o)
        else:
            placed[name] = (inner, offset)
    for order, (texture, tint) in enumerate(passes):
        pixels = np.asarray(Image.open(os.path.join(TEXTURES, texture + ".png")).convert("RGBA")).astype(float)
        tinting = np.array([tint >> 16, tint >> 8 & 255, tint & 255]) / 255
        for name, part in parts.items():
            m, o = placed[name]
            for (u, v, w, h), a, b, c, shade in faces(part):
                a, b, c = [view @ (m @ q + o) for q in (a, b, c)]
                across, down = b - a, c - a
                det = across[0] * down[1] - across[1] * down[0]
                if abs(det) < 1e-6:
                    continue
                to = lambda q: (q[0] * scale + wide / 2, (q[1] + 11) * scale)
                corners = [to(q) for q in (a, b, c, b + down)]
                xs, ys = [q[0] for q in corners], [q[1] for q in corners]
                gx, gy = np.meshgrid(np.arange(max(0, int(min(xs))), min(wide, int(max(xs)) + 2)), np.arange(max(0, int(min(ys))), min(tall, int(max(ys)) + 2)))
                if not gx.size:
                    continue
                px, py = (gx + 0.5 - wide / 2) / scale - a[0], (gy + 0.5) / scale - 11 - a[1]
                s, t = (px * down[1] - py * down[0]) / det, (py * across[0] - px * across[1]) / det
                z = a[2] + s * across[2] + t * down[2] - order * 1e-4
                inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z < depth[gy, gx])
                sx, sy = np.clip((u + s * w).astype(int), 0, 63), np.clip((v + t * h).astype(int), 0, 127)
                colour = pixels[sy, sx]
                inside &= colour[..., 3] > 25
                image[gy[inside], gx[inside], :3] = colour[inside][:, :3] * tinting * shade
                image[gy[inside], gx[inside], 3] = 255
                depth[gy[inside], gx[inside]] = z[inside]
    return Image.fromarray(image.clip(0, 255).astype("uint8"), "RGBA")


def main():
    lines = [line.strip() for line in open(sys.argv[1], encoding="utf8") if line.strip()]
    columns = int(sys.argv[3]) if len(sys.argv) > 3 else 8
    yaws = [float(a) for a in sys.argv[4:]] or [25]
    pictures = []
    for line in lines:
        looks, _, rest = line.partition("|")
        post, _, realm = rest.strip().partition(" ")
        pictures += [draw(looks, post, realm, yaw) for yaw in yaws]
    w, h = pictures[0].size
    rows = -(-len(pictures) // columns)
    out = Image.new("RGBA", (w * columns, h * rows), (126, 158, 104, 255))
    for i, picture in enumerate(pictures):
        out.alpha_composite(picture, (i % columns * w, i // columns * h))
    out.convert("RGB").save(sys.argv[2])


if __name__ == "__main__":
    main()

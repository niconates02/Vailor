"""Draws the elf's real model in its real poses, without starting the game: python preview.py

Compiles the model together with ModelDump.java, which writes each pose as polygons, then draws those with
the current textures into art/elf_preview.png and art/variations_preview.png. Needs numpy and Pillow, and a
JDK 25 in JAVA_HOME or ~/.jdks. Pass --classpath after dependencies change: it asks Gradle for a new one.
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile
from math import cos, pi, sin
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

from canvas import ART, TEXTURES
from make_textures import CAVE_CLOTHS, CAVE_EYES, CAVE_SKINS, DAPPLED, EYES, HAIR, PALE, SKINS

ROOT = ART.parents[2]
MODELS = ART.parent / "src/client/java/com/vailor/household/client"
RULES = ART.parent / "src/main/java/com/vailor/household/domain"
WORK = Path(tempfile.gettempdir()) / "vailor-household-preview"
CLASSPATH = WORK / "classpath.txt"
GROUND, SCALE = 24, 15
CLOTHS = ("flour_sack", "old_curtain", "patched_apron", "tea_towel", "quilt", "potato_sacking")
PLAIN = ("greige", "water", "flour_sack")
VIEWS = [
    [("glad", 0), ("glad", pi / 2), ("glad", pi), ("glad", .6), ("so_so", 0), ("sad", 0), ("sad", .6)],
    [("walk1", .7), ("walk2", .7), ("carrying", .6), ("carrying", 0), ("gathering", .4), ("nook", 0), ("nook", .5)],
    [("wild", 0), ("wild", .6), ("wild", pi / 2), ("wild", 2.6), ("sitting", 0), ("sitting", .6), ("sitting", pi / 2)],
    [("lying", 0), ("lying", .6), ("lying", pi / 2), ("lying", 2.6), ("lying", pi), ("lying", -.6), ("lying", -pi / 2)],
    [("glad", 0), ("glad", .6), ("glad", pi / 2), ("walk2", pi / 2), ("walk3", pi / 2), ("shackled_sitting", .7), ("nook", .5)],
]


def tool(name):
    homes = [Path(os.environ["JAVA_HOME"])] if "JAVA_HOME" in os.environ else []
    homes += sorted((Path.home() / ".jdks").glob("jdk-25*"))
    for home in homes:
        found = shutil.which(name, path=str(home / "bin"))
        if found:
            return found
    raise SystemExit("no JDK 25 found: set JAVA_HOME")


def classpath():
    if "--classpath" in sys.argv or not CLASSPATH.exists():
        bash = shutil.which("bash", path=r"C:\Program Files\Git\bin") or "bash"
        subprocess.run([bash, "gradlew", "-I", (ART / "classpath.gradle").as_posix(), ":household:writeClientClasspath"],
                       cwd=ROOT, env={**os.environ, "CLASSPATH_OUT": str(CLASSPATH)}, check=True)
    return CLASSPATH.read_text()


def dump():
    classes = WORK / "classes"
    path = classpath()
    sources = [str(MODELS / "ElfModel.java"), str(MODELS / "ElfRenderState.java"), str(MODELS / "ShacklesModel.java"), *map(str, RULES.rglob("*.java"))]
    subprocess.run([tool("javac"), "-proc:none", "-nowarn", "-cp", path, "-d", str(classes), str(ART / "ModelDump.java"), *sources], check=True)
    subprocess.run([tool("java"), "-cp", f"{classes}{os.pathsep}{path}", "com.vailor.household.client.ModelDump", str(WORK)],
                   cwd=WORK, check=True)  # The game writes a logs folder wherever it starts.


def polygons(pose, layer):
    lines = (WORK / f"{pose}-{layer}.txt").read_text().splitlines()
    return [np.array(line.split()[:20], float).reshape(4, 5) for line in lines]


def cupboard():
    """The nook around the sleeper, from its block model: (texture, corners) for each face."""
    model = json.loads((TEXTURES.parent / "models/block/nook.json").read_text())
    faces = []
    for element in model["elements"]:
        (x0, y0, z0), (x1, y1, z1) = element["from"], element["to"]
        corners = {"north": ((x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)), "south": ((x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)),
                   "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)), "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)),
                   "up": ((x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)), "down": ((x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0))}
        for side, face in element["faces"].items():
            flat = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2)}[side]
            points = [[x - 8, GROUND - y, z - 8, (x, y, z)[flat[0]] / 16, 1 - (x, y, z)[flat[1]] / 16] for x, y, z in corners[side]]
            faces.append((model["textures"][face["texture"][1:]].split(":")[1], np.array(points, float)))
    return faces


def view(pose, yaw, looks=PLAIN, width=330, height=320, pitch=0.2):
    picture = np.full((height, width, 3), (150, 170, 190), np.uint8)
    depth = np.full((height, width), 1e9)
    picture[height - 60:] = (96, 120, 80)
    turn = np.array([[cos(yaw), 0, sin(yaw)], [0, 1, 0], [-sin(yaw), 0, cos(yaw)]])
    tilt = np.array([[1, 0, 0], [0, cos(pitch), -sin(pitch)], [0, sin(pitch), cos(pitch)]])

    def plot(points, colours):
        seen = points @ turn.T @ tilt.T
        x = (width / 2 + seen[:, 0] * SCALE).astype(int)
        y = (height - 50 + seen[:, 1] * SCALE).astype(int)
        inside = (x >= 0) & (x < width) & (y >= 0) & (y < height)
        x, y, z, colours = x[inside], y[inside], seen[inside, 2], colours[inside]
        order = np.argsort(-z)
        x, y, z, colours = x[order], y[order], z[order], colours[order]
        near = z <= depth[y, x]
        x, y, z, colours = x[near], y[near], z[near], colours[near]
        depth[y, x] = z
        picture[y, x] = colours

    names = [("skin", f"entity/elf/skin_{looks[0]}"), ("eyes", f"entity/elf/eyes_{looks[1]}"), ("cloth", f"entity/elf/cloth_{looks[2]}"), *([("hair", f"entity/elf/hair_{looks[3]}")] if len(looks) > 3 else []), ("shackles", "entity/elf/shackles"), ("pack", "entity/elf/pack"), ("item", "item/chore_slip")]
    drawn = [(name, polygon) for layer, name in names for polygon in polygons("asleep" if pose == "nook" else pose, layer)]
    if pose == "nook":
        drawn = [(name, points - [0, 2, 0, 0, 0]) for name, points in drawn] + cupboard()  # Where an elf is put to sleep.
    for name, polygon in drawn:
        texture = np.array(Image.open(TEXTURES / f"{name}.png").convert("RGBA")).astype(float)
        tall, wide = texture.shape[:2]
        a, b, c, d = polygon[:, :3] - [0, GROUND, 0]
        normal = np.cross(b - a, d - a)
        length = np.linalg.norm(normal)
        if length < 1e-6 or "skin_" in name and (tilt @ turn @ normal)[2] > 0:
            continue  # The game does not draw the back of a face of it either.
        if "eyes_" in name:
            a, b, c, d = (corner - normal / length * -.02 for corner in (a, b, c, d))
        upright = abs(normal[1] / length)
        light = .62 + .38 * upright if upright > .5 else .7 + .2 * abs(normal[2] / length)
        samples = int(max(np.linalg.norm(b - a), np.linalg.norm(d - a)) * SCALE * 1.5) + 2
        grid = (np.arange(samples) + .5) / samples
        u, v = (part.ravel()[:, None] for part in np.meshgrid(grid, grid))

        def across(p, q, r, s):
            return p * (1 - u) * (1 - v) + q * u * (1 - v) + r * u * v + s * (1 - u) * v

        spots = across(*polygon[:, 3:])
        tx = np.clip((spots[:, 0] * wide).astype(int), 0, wide - 1)
        ty = np.clip((spots[:, 1] * tall).astype(int), 0, tall - 1)
        pixels = texture[ty, tx]
        solid = pixels[:, 3] > 25
        plot(across(a, b, c, d)[solid], pixels[solid, :3] * light)
    image = Image.fromarray(picture)
    ImageDraw.Draw(image).text((6, 6), pose if looks == PLAIN else " ".join(looks), fill=(255, 255, 255))
    return np.array(image)


if __name__ == "__main__":
    WORK.mkdir(exist_ok=True)
    dump()
    Image.fromarray(np.vstack([np.hstack([view(*picture) for picture in row]) for row in VIEWS])).save(ART / "elf_preview.png")
    everyone = [(skin, list(EYES)[i % 6], CLOTHS[i % len(CLOTHS)]) for i, skin in enumerate(SKINS)]
    Image.fromarray(np.vstack([np.hstack([view("glad", turned, looks) for looks in everyone]) for turned in (0, .5, pi / 2, pi)])).save(ART / "variations_preview.png")
    forests = [PLAIN] + [(skin, ("resin", "dull_resin")[i % 2], ("grey_bark", "hanging_moss", "withered_leaves")[i % 3]) for i, skin in enumerate(PALE)] \
        + [(skin, ("leaf_gold", "bark")[i % 2], ("orange_leaves", "red_leaves", "yellow_leaves", "poplar_bark")[i]) for i, skin in enumerate(DAPPLED)]
    Image.fromarray(np.vstack([np.hstack([view(pose, turned, looks) for looks in forests]) for pose, turned in (("wild", 0), ("wild", .6), ("wild", pi / 2), ("wild", pi), ("glad", .6))])).save(ART / "forests_preview.png")
    caves = [(skins[which], CAVE_EYES[cave], CAVE_CLOTHS[cave][which % 2], *((HAIR[i],) if which == 1 or i in (2, 5) else ())) for which in (0, 1) for i, (cave, skins) in enumerate(CAVE_SKINS.items())]
    Image.fromarray(np.vstack([np.hstack([view("glad", turned, looks) for looks in caves[row:row + 8]]) for row in (0, 8) for turned in (.5, pi - .5)])).save(ART / "caves_preview.png")
    for pose in sorted({picture[0] for row in VIEWS for picture in row if picture[0] != "nook"}):
        points = np.vstack(polygons(pose, "skin"))
        print(f"{pose}: {GROUND - points[:, 1].min():.1f} tall, lowest {GROUND - points[:, 1].max():.1f} above ground")

"""Draws the real models in their real poses, without starting the game: python preview.py [creature ...]

Compiles the model classes together with ModelDump.java, which writes each pose as polygons, then
draws those with the current textures into art/<creature>_preview.png. Needs numpy and Pillow, and a
JDK 25 in JAVA_HOME or ~/.jdks. Pass --classpath after dependencies change: it asks Gradle for a new one.
"""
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

ROOT = ART.parents[2]
MODELS = ART.parent / "src/client/java/com/vailor/dread/client"
WORK = Path(tempfile.gettempdir()) / "vailor-dread-preview"
CLASSPATH = WORK / "classpath.txt"
GROUND = 24
WATER_LEVEL = 12
# Pixels per model unit. The tallest needs a smaller scale to fit.
SCALES = {"cortege": 8.4, "snuffwick": 13, "undermire": 5.4, "latchwight": 7.4}
WATER = np.array((52, 72, 58))

# Each row: pose, turned by how many radians, and what is special about the picture.
VIEWS = {
    "tarrier": [
        [("idle", 0), ("idle", pi / 2), ("idle", .7), ("idle", pi + .6), ("idle", 0, "silhouette"), ("idle", .8, "silhouette")],
        [("walk1", .7), ("walk2", .7), ("walk3", pi / 2), ("strike1", .7), ("strike2", pi / 2), ("idle", .5, "night")],
    ],
    "semblant": [
        [("idle", 0), ("idle", pi / 2), ("idle", .7), ("idle", pi + .6), ("idle", 0, "silhouette"), ("idle", .8, "silhouette")],
        [("walk1", .7), ("walk2", .7), ("walk3", pi / 2), ("strike1", .7), ("strike2", pi / 2), ("fold", .7)],
    ],
    "undermire": [
        [("settled", .6, "water"), ("settled", .4), ("listening", .3), ("swim1", .7), ("swim2", .7), ("settled", 0, "silhouette")],
        [("rising", .6), ("reared", 0), ("reared", .7), ("reared", pi / 2), ("reared", pi + .6), ("reared", .3, "silhouette")],
        [("reared", .5, "water"), ("falling", pi / 2), ("slam", pi / 2), ("slam", .7), ("reared", .5, "night"), ("slam", .7, "silhouette")],
    ],
    "snuffwick": [
        [("idle", 0), ("idle", pi / 2), ("idle", .7), ("idle", pi + .6), ("idle", 0, "silhouette"), ("idle", .8, "silhouette")],
        [("walk1", .7), ("walk2", .7), ("draw", .7), ("strike", .7), ("recoil", .7), ("idle", .5, "night")],
    ],
    "cortege": [
        [("idle", 0), ("idle", pi / 2), ("idle", .7), ("idle", pi + .6), ("idle", 0, "silhouette"), ("idle", .8, "silhouette")],
        [("walk1", .7), ("walk2", .7), ("bowed", .7), ("straight", .7), ("bowed", pi / 2, "silhouette"), ("idle", .5, "night")],
        [("turned", 0), ("turned", .7), ("reach", 0), ("reach", .7), ("reach", pi / 2), ("turned", .3, "night")],
    ],
    "latchwight": [
        [("idle", 0), ("idle", pi / 2), ("idle", .7), ("idle", pi + .6), ("idle", 0, "silhouette"), ("idle", .8, "silhouette")],
        [("walk1", .7), ("walk2", .7), ("walk3", pi / 2), ("knock1", .7), ("inside", .7, "silhouette"), ("idle", .5, "night")],
        [("inside", 0), ("inside", pi / 2), ("inside", .7), ("inside_walk", .7), ("slam", .7), ("slam", 0)],
    ],
}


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
        subprocess.run([bash, "gradlew", "-I", (ART / "classpath.gradle").as_posix(), ":dread:writeClientClasspath"],
                       cwd=ROOT, env={**os.environ, "CLASSPATH_OUT": str(CLASSPATH)}, check=True)
    return CLASSPATH.read_text()


def dump():
    classes = WORK / "classes"
    path = classpath()
    sources = [str(MODELS / f"{name.capitalize()}{part}.java") for name in VIEWS for part in ("Model", "RenderState")]
    subprocess.run([tool("javac"), "-proc:none", "-nowarn", "-cp", path, "-d", str(classes), str(ART / "ModelDump.java"),
                    str(MODELS / "Footing.java"), *sources], check=True)
    subprocess.run([tool("java"), "-cp", f"{classes}{os.pathsep}{path}", "com.vailor.dread.client.ModelDump", str(WORK)],
                   cwd=WORK, check=True)  # The game writes a logs folder wherever it starts.


def polygons(creature, pose):
    lines = (WORK / f"{creature}_{pose}.txt").read_text().splitlines()
    return [np.array(line.split()[:20], float).reshape(4, 5) for line in lines]


def view(creature, texture, eyes, pose, yaw, style=None, width=380, height=440, scale=8.2, pitch=0.12):
    night = style == "night"
    picture = np.full((height, width, 3), (14, 16, 24) if night else (150, 170, 190), np.uint8)
    depth = np.full((height, width), 1e9)
    picture[height - 60:] = (10, 14, 12) if night else (96, 120, 80)
    turn = np.array([[cos(yaw), 0, sin(yaw)], [0, 1, 0], [-sin(yaw), 0, cos(yaw)]])
    tilt = np.array([[1, 0, 0], [0, cos(pitch), -sin(pitch)], [0, sin(pitch), cos(pitch)]])
    tall, wide = texture.shape[:2]

    def plot(points, colours, opacity=1):
        seen = points @ turn.T @ tilt.T
        x = (width / 2 + seen[:, 0] * scale).astype(int)
        y = (height - 50 + seen[:, 1] * scale).astype(int)
        inside = (x >= 0) & (x < width) & (y >= 0) & (y < height)
        x, y, z, colours = x[inside], y[inside], seen[inside, 2], colours[inside]
        order = np.argsort(-z)
        x, y, z, colours = x[order], y[order], z[order], colours[order]
        near = z < depth[y, x]
        x, y, z, colours = x[near], y[near], z[near], colours[near]
        depth[y, x] = z
        picture[y, x] = colours if opacity == 1 else picture[y, x] * (1 - opacity) + colours * opacity

    for polygon in polygons(creature, pose):
        a, b, c, d = polygon[:, :3] - [0, GROUND, 0]
        normal = np.cross(b - a, d - a)
        length = np.linalg.norm(normal)
        if length < 1e-6:
            continue
        upright = abs(normal[1] / length)
        light = .62 + .38 * upright if upright > .5 else .62 + .2 * abs(normal[2] / length)
        samples = int(max(np.linalg.norm(b - a), np.linalg.norm(d - a)) * scale * 1.5) + 2
        grid = (np.arange(samples) + .5) / samples
        u, v = (part.ravel()[:, None] for part in np.meshgrid(grid, grid))

        def across(p, q, r, s):
            return p * (1 - u) * (1 - v) + q * u * (1 - v) + r * u * v + s * (1 - u) * v

        spots = across(*polygon[:, 3:])
        tx = np.clip((spots[:, 0] * wide).astype(int), 0, wide - 1)
        ty = np.clip((spots[:, 1] * tall).astype(int), 0, tall - 1)
        pixels = texture[ty, tx]
        colours = pixels[:, :3] * light * (.25 if night else 1)
        if eyes is not None:
            glow = eyes[ty, tx]
            colours[glow[:, 3] > 25] = glow[glow[:, 3] > 25, :3]
        if style == "silhouette":
            colours = np.zeros_like(colours)
        solid = pixels[:, 3] > 25
        plot(across(a, b, c, d)[solid], colours[solid])
    if style == "water":
        x, z = (part.ravel() for part in np.meshgrid(np.arange(-40, 40, .08), np.arange(-22, 22, .08)))
        plot(np.stack([x, np.full_like(x, WATER_LEVEL - GROUND), z], 1), np.tile(WATER, (x.size, 1)), .72)
    image = Image.fromarray(picture)
    ImageDraw.Draw(image).text((6, 6), f"{pose} {style or ''}".strip(), fill=(255, 255, 255))
    return np.array(image)


def draw(creature):
    texture = np.array(Image.open(TEXTURES / f"entity/{creature}.png").convert("RGBA"))
    glow = TEXTURES / f"entity/{creature}_eyes.png"
    eyes = np.array(Image.open(glow).convert("RGBA")) if glow.exists() else None
    rows = [np.hstack([view(creature, texture, eyes, *picture, scale=SCALES.get(creature, 8.2)) for picture in row]) for row in VIEWS[creature]]
    Image.fromarray(np.vstack(rows)).save(ART / f"{creature}_preview.png")
    for pose in sorted({picture[0] for row in VIEWS[creature] for picture in row}):
        points = np.vstack(polygons(creature, pose))
        print(f"{creature} {pose}: {GROUND - points[:, 1].min():.1f} tall, lowest {GROUND - points[:, 1].max():.1f} above ground,"
              f" x {points[:, 0].min():.0f} to {points[:, 0].max():.0f}, z {points[:, 2].min():.0f} to {points[:, 2].max():.0f}")


if __name__ == "__main__":
    WORK.mkdir(exist_ok=True)
    dump()
    for creature in [name for name in sys.argv[1:] if not name.startswith("-")] or VIEWS:
        draw(creature)

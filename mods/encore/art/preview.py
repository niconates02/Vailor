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
MODELS = ART.parent / "src/client/java/com/vailor/encore/client"
RULES = ART.parent / "src/main/java/com/vailor/encore/domain"
WORK = Path(tempfile.gettempdir()) / "vailor-encore-preview"
CLASSPATH = WORK / "classpath.txt"
GROUND = 24
SCALES = {"tuff_golem": 11.5, "glare": 13, "moobloom": 7, "rascal": 12, "meerkat": 15, "iceologer": 7.5, "conjured_ice": 7, "wildfire": 6.2, "barnacle": 4.2, "great_hunger": 8, "termite": 24, "firefly": 10}
WHITE = (255, 255, 255)
RED, BLUE, YELLOW, LIME, BLACK = (192, 46, 39), (60, 72, 184), (255, 213, 48), (132, 207, 31), (37, 37, 44)

# Each creature: its layers with their textures, in the order the game draws them.
LAYERS = {
    "tuff_golem": [("main", "entity/tuff_golem.png"), ("cloak", "entity/tuff_golem_cloak.png"), ("item", "item/moobloom_spawn_egg.png")],
    "glare": [("main", "entity/glare.png")],
    "moobloom": [("main", "entity/moobloom.png"), ("pollen", "entity/moobloom_pollen.png")],
    "rascal": [("main", "entity/rascal.png"), ("item", "item/ember_heart.png")],
    "meerkat": [("main", "entity/meerkat.png")],
    "iceologer": [("main", "entity/iceologer.png")],
    "conjured_ice": [("main", "entity/conjured_ice.png"), ("shadow", "entity/conjured_ice_shadow.png")],
    "wildfire": [("main", "entity/wildfire.png")],
    "barnacle": [("main", "entity/barnacle.png"), ("tongue", "entity/barnacle_tongue.png"), ("tip", "entity/barnacle_tongue.png")],
    "great_hunger": [("main", "entity/great_hunger.png")],
    "termite": [("main", "entity/termite.png")],
    "firefly": [("main", "entity/firefly.png")],
}
# Each row: pose, turned by how many radians, the colour of the cloak, and what is special about the picture.
VIEWS = {
    "tuff_golem": [
        [("statue", 0, RED), ("statue", pi / 2, RED), ("statue", pi, RED), ("statue", -pi / 2, RED), ("statue", .6, RED), ("statue_empty", .6, YELLOW)],
        [("awake", .6, BLUE), ("walk1", .6, BLUE), ("walk2", .6, BLUE), ("walk3", .6, BLUE), ("walk2", pi + .6, LIME), ("walk_empty", .2, BLACK)],
    ],
    "glare": [
        [("content", 0), ("content", pi / 2), ("content", pi), ("content", -pi / 2)],
        [("content2", .6), ("flying", .6), ("grumpy", 0), ("grumpy", .6)],
    ],
    "moobloom": [
        [("standing", 0), ("standing", pi / 2), ("standing", pi), ("standing", -pi / 2)],
        [("standing", .7), ("walk", .7), ("walk", pi + .7), ("young", .7)],
        [("pollinated", .7), ("pollinated", pi / 2), ("pollinated", pi + .7), ("pollinated", 0)],
    ],
    "rascal": [
        [("standing", 0), ("standing", pi / 2), ("standing", pi), ("standing", -pi / 2), ("standing", .6)],
        [("hiding", 0), ("hiding", .6), ("peeking", .4), ("telling", 0), ("running", .8)],
    ],
    "meerkat": [
        [("walking", 0), ("walking", pi / 2), ("walking", pi), ("walking", -pi / 2), ("walking", .7)],
        [("upright", 0), ("upright", pi / 2), ("upright", .6), ("upright", pi + .5), ("young", .6)],
    ],
    "iceologer": [
        [("standing", 0), ("standing", pi / 2), ("standing", pi), ("standing", .6)],
        [("walking", .6), ("casting", 0), ("casting", .6), ("casting", pi + .6)],
    ],
    "conjured_ice": [[("hanging", 0), ("hanging", .7), ("hanging", pi)]],
    "wildfire": [
        [("guarded", 0), ("guarded", pi / 2), ("guarded", pi), ("before_wave", .4)],
        [("before_volley", 0), ("two_left", .5), ("reeling", 0), ("reeling", .6)],
    ],
    "barnacle": [
        [("shut", 0), ("shut", pi / 2), ("shut", pi), ("shut", .6)],
        [("gaping", 0), ("gaping", .6), ("holding", -.9), ("holding", -pi / 2)],
    ],
    "great_hunger": [
        [("hidden", 0), ("hidden", .6), ("peeping", .6), ("gaping", .6)],
        [("standing", 0), ("standing", pi / 2), ("walking", .6), ("open", .5)],
    ],
    "termite": [
        [("standing", 0), ("standing", pi / 2), ("standing", pi), ("standing", .7)],
        [("walking", .7), ("carrying", .7), ("carrying", 0), ("young", .7)],
    ],
    "firefly": [[("night", 0), ("night", .7), ("later", 0), ("day", 0)]],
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
        subprocess.run([bash, "gradlew", "-I", (ART / "classpath.gradle").as_posix(), ":encore:writeClientClasspath"],
                       cwd=ROOT, env={**os.environ, "CLASSPATH_OUT": str(CLASSPATH)}, check=True)
    return CLASSPATH.read_text()


def dump():
    classes = WORK / "classes"
    path = classpath()
    sources = [str(path) for path in MODELS.glob("*.java") if path.stem.endswith(("Model", "RenderState"))]
    # The models ask the rules when a light is on.
    sources += [str(path) for path in RULES.rglob("*.java")]
    # In a file: Windows allows no command line this long.
    arguments = WORK / "javac.txt"
    arguments.write_text("\n".join('"%s"' % word.replace("\\", "/") for word in
                                   ["-proc:none", "-nowarn", "-cp", path, "-d", str(classes), str(ART / "ModelDump.java"), *sources]))
    subprocess.run([tool("javac"), f"@{arguments}"], check=True)
    subprocess.run([tool("java"), "-cp", f"{classes}{os.pathsep}{path}", "com.vailor.encore.client.ModelDump", str(WORK)],
                   cwd=WORK, check=True)  # The game writes a logs folder wherever it starts.


def polygons(creature, pose, layer):
    file = WORK / f"{creature}-{pose}-{layer}.txt"
    if layer != "main" and not file.exists():
        return []  # Not every pose wears every layer.
    lines = file.read_text().splitlines()
    return [np.array(line.split()[:20], float).reshape(4, 5) for line in lines]


def view(creature, pose, yaw, tint=WHITE, width=300, height=340, pitch=0.2):
    scale = SCALES[creature]
    picture = np.full((height, width, 3), (150, 170, 190), np.uint8)
    depth = np.full((height, width), 1e9)
    picture[height - 60:] = (96, 120, 80)
    turn = np.array([[cos(yaw), 0, sin(yaw)], [0, 1, 0], [-sin(yaw), 0, cos(yaw)]])
    tilt = np.array([[1, 0, 0], [0, cos(pitch), -sin(pitch)], [0, sin(pitch), cos(pitch)]])

    def plot(points, colours):
        seen = points @ turn.T @ tilt.T
        x = (width / 2 + seen[:, 0] * scale).astype(int)
        y = (height - 50 + seen[:, 1] * scale).astype(int)
        inside = (x >= 0) & (x < width) & (y >= 0) & (y < height)
        x, y, z, colours = x[inside], y[inside], seen[inside, 2], colours[inside]
        order = np.argsort(-z)
        x, y, z, colours = x[order], y[order], z[order], colours[order]
        near = z <= depth[y, x] + 1e-9  # A later layer lies exactly on the one before.
        x, y, z, colours = x[near], y[near], z[near], colours[near]
        depth[y, x] = z
        picture[y, x] = colours

    for layer, name in LAYERS[creature]:
        texture = np.array(Image.open(TEXTURES / name).convert("RGBA")).astype(float)
        if layer == "cloak":
            texture[:, :, :3] *= np.array(tint) / 255
        tall, wide = texture.shape[:2]
        for polygon in polygons(creature, pose, layer):
            a, b, c, d = polygon[:, :3] - [0, GROUND, 0]
            normal = np.cross(b - a, d - a)
            length = np.linalg.norm(normal)
            if length < 1e-6:
                continue
            upright = abs(normal[1] / length)
            light = .62 + .38 * upright if upright > .5 else .7 + .2 * abs(normal[2] / length)
            samples = int(max(np.linalg.norm(b - a), np.linalg.norm(d - a)) * scale * 1.5) + 2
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
    ImageDraw.Draw(image).text((6, 6), pose, fill=WHITE)
    return np.array(image)


def draw(creature):
    rows = [np.hstack([view(creature, *picture) for picture in row]) for row in VIEWS[creature]]
    Image.fromarray(np.vstack(rows)).save(ART / f"{creature}_preview.png")
    for pose in sorted({picture[0] for row in VIEWS[creature] for picture in row}):
        points = np.vstack(polygons(creature, pose, "main"))
        print(f"{creature} {pose}: {GROUND - points[:, 1].min():.1f} tall, lowest {GROUND - points[:, 1].max():.1f} above ground")


if __name__ == "__main__":
    WORK.mkdir(exist_ok=True)
    dump()
    for creature in [name for name in sys.argv[1:] if not name.startswith("-")] or VIEWS:
        draw(creature)

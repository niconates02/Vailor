"""Draws the real models in their real poses beside a player, without starting the game: python preview.py [golem ...]

Compiles the model classes together with ModelDump.java, which writes each pose as polygons, then draws those with the
current textures: art/<golem>_preview.png for each, and art/golems_preview.png with the others. art/local/family.png shows the small ones next to the
game's copper golem, whose texture is read from the game's jar: it stays on this PC. Needs numpy and Pillow, and a JDK 25 in JAVA_HOME or ~/.jdks.
Pass --classpath after dependencies change: it asks Gradle again.
"""
import os
import shutil
import subprocess
import sys
import tempfile
import zipfile
from functools import cache
from math import cos, pi, sin

import numpy as np
from pathlib import Path
from PIL import Image, ImageDraw

from canvas import ART, TEXTURES, keep

MODELS = ART.parent / "src/client/java/com/vailor/stonewake/client"
GOLEMS = ["hay_golem", "clay_golem", "mossy_golem", "amethyst_golem", "swamp_golem"]
# The nine obsidian golems, by their looks.
LOOKS = {"kid": 12, "cube": 12, "ramling": 12, "bull": 8, "stack": 8, "ram": 8, "longhorn": 5.4, "yoke": 5.4, "demon": 5.2}
GAME = Path.home() / ".gradle/caches/fabric-loom/26.4.1/minecraft-client-only.jar"

ROOT = ART.parents[2]
WORK = Path(tempfile.gettempdir()) / "vailor-stonewake-preview"
CLASSPATH = WORK / "classpath.txt"
SKY, GRASS = (150, 170, 190), (96, 120, 80)
GROUND = 24
AROUND = (0, pi / 2, pi, .6)
# The second row of each sheet: pose and how far it is turned.
POSES = {
    "hay_golem": [("walk", .6), ("harvesting", .8), ("full", pi + .6), ("resting", .4), ("standing", pi + .6)],
    "clay_golem": [("walk", .6), ("leads", -.6), ("striking", .7), ("resting", .5), ("standing", pi + .6)],
    "mossy_golem": [("walk", .6), ("healing", .7), ("resting", .5), ("standing", -.6), ("standing", pi + .6)],
    "amethyst_golem": [("walk", .6), ("humming", .3), ("resting", .5), ("standing", -.6), ("standing", pi + .6)],
    **dict.fromkeys(LOOKS, [("walk1", .6), ("run1", 1.2), ("blow12", .7), ("blow30", .7), ("covering", .5), ("resting", .5), ("mending", .6), ("standing", pi + .6)]),
    "swamp_golem": [("walk", .6), ("raised", .6), ("struck", .6), ("rising", .4), ("lurking", .4)],
}
SCALES = {"swamp_golem": 5.6, **LOOKS}


def tool(name):
    homes = [Path(os.environ["JAVA_HOME"])] if "JAVA_HOME" in os.environ else []
    for home in homes + sorted((Path.home() / ".jdks").glob("jdk-25*")):
        found = shutil.which(name, path=str(home / "bin"))
        if found:
            return found
    raise SystemExit("no JDK 25 found: set JAVA_HOME")


def classpath():
    if "--classpath" in sys.argv or not CLASSPATH.exists():
        bash = shutil.which("bash", path=r"C:\Program Files\Git\bin") or "bash"
        subprocess.run([bash, "gradlew", "-I", (ART / "classpath.gradle").as_posix(), ":stonewake:writeClientClasspath"],
                       cwd=ROOT, env={**os.environ, "CLASSPATH_OUT": str(CLASSPATH)}, check=True)
    return CLASSPATH.read_text()


def dump():
    classes, path = WORK / "classes", classpath()
    sources = [str(each) for each in MODELS.glob("*.java") if each.stem.endswith(("Model", "RenderState"))]
    # In a file: Windows allows no command line this long.
    arguments = WORK / "javac.txt"
    arguments.write_text("\n".join('"%s"' % word.replace("\\", "/") for word in
                                   ["-proc:none", "-nowarn", "-cp", path, "-d", str(classes), str(ART / "ModelDump.java"), *sources]))
    subprocess.run([tool("javac"), f"@{arguments}"], check=True)
    subprocess.run([tool("java"), "-cp", f"{classes}{os.pathsep}{path}", "com.vailor.stonewake.client.ModelDump", str(WORK)],
                   cwd=WORK, check=True)  # The game writes a logs folder wherever it starts.


@cache
def polygons(golem, pose):
    lines = (WORK / f"{golem}-{pose}.txt").read_text().splitlines()
    return [np.array(line.split()[:20], float).reshape(4, 5) for line in lines]


@cache
def texture(name):
    return np.array(Image.open(TEXTURES / name).convert("RGBA")).astype(float)


def player():
    """A plain grey figure, 1.8 blocks high, for scale."""
    out = []
    for x, y, z, w, h, d in ((-4, 0, -4, 8, 8, 8), (-4, 8, -2, 8, 12, 4), (-8, 8, -2, 4, 12, 4), (4, 8, -2, 4, 12, 4), (-4, 20, -2, 4, 12, 4), (0, 20, -2, 4, 12, 4)):
        k = .9
        x, y, z, w, h, d = x * k, GROUND - 28.8 + y * k, z * k, w * k, h * k, d * k
        p = lambda i, j, l: [x + w * i, y + h * j, z + d * l, 0, 0]
        for corners in (((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)), ((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)), ((0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)),
                        ((1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)), ((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1))):
            out.append(np.array([p(*corner) for corner in corners], float))
    return out


GREY = np.full((1, 1, 4), 255.) * [.62, .62, .66, 1]


def picture(things, scale, width, height, pitch=.2, label=""):
    """things: (polygons, texture, glow or None, turned, how far to the side)"""
    image = np.full((height, width, 3), SKY, np.uint8)
    image[height - 60:] = GRASS
    depth = np.full((height, width), 1e9)
    tilt = np.array([[1, 0, 0], [0, cos(pitch), -sin(pitch)], [0, sin(pitch), cos(pitch)]])
    for shapes, skin, glow, yaw, aside in things:
        turn = np.array([[cos(yaw), 0, sin(yaw)], [0, 1, 0], [-sin(yaw), 0, cos(yaw)]])
        tall, wide = skin.shape[:2]
        for polygon in shapes:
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
            pixels = skin[ty, tx]
            points = across(a, b, c, d)
            solid = (pixels[:, 3] > 25) & (points[:, 1] < .2)  # What is in the ground is not seen.
            colours = pixels[:, :3] * light
            if glow is not None:
                shines = glow[ty, tx, 3] > 25
                strong = glow[ty, tx][shines, 3:] / 255
                colours[shines] = glow[ty, tx][shines, :3] * strong + colours[shines] * (1 - strong)
            seen = (points[solid] @ turn.T + [aside, 0, 0]) @ tilt.T
            colours = colours[solid]
            x = (width / 2 + seen[:, 0] * scale).astype(int)
            y = (height - 40 + seen[:, 1] * scale).astype(int)
            inside = (x >= 0) & (x < width) & (y >= 0) & (y < height)
            x, y, z, colours = x[inside], y[inside], seen[inside, 2], colours[inside]
            order = np.argsort(-z)
            x, y, z, colours = x[order], y[order], z[order], colours[order]
            near = z <= depth[y, x] + 1e-9
            depth[y[near], x[near]] = z[near]
            image[y[near], x[near]] = colours[near]
    image = Image.fromarray(image)
    ImageDraw.Draw(image).text((6, 6), label, fill=(255, 255, 255))
    return np.array(image)


@cache
def from_game(name):
    with zipfile.ZipFile(GAME) as jar, jar.open(f"assets/minecraft/textures/{name}.png") as file:
        return np.array(Image.open(file).convert("RGBA")).astype(float)


def thing(golem, pose, yaw, aside=0):
    name = f"obsidian_golem/{golem}" if golem in LOOKS else golem
    glow = f"entity/{name}_glow.png"
    if golem in GOLEMS or golem in LOOKS:
        skin, shine = texture(f"entity/{name}.png"), texture(glow) if (TEXTURES / glow).exists() else None
    else:
        skin, shine = from_game(f"entity/{golem}/{golem}"), None
    return [(polygons(golem, pose), skin, shine, yaw, aside)]


def sheet(rows, name):
    keep(Image.fromarray(np.vstack(rows)), ART / name)


def draw(golem):
    scale = SCALES.get(golem, 11)
    first = [picture(thing(golem, "standing", yaw), scale, 300, 360, label="standing") for yaw in AROUND]
    first.append(picture(thing(golem, "standing", .4, -13) + [(player(), GREY, None, .4, 13)], min(scale, 8) * .68, 300, 360, label="beside a player"))
    second = [picture(thing(golem, pose, yaw), scale * (.85 if golem == "swamp_golem" else 1), 300, 360, label=pose) for pose, yaw in POSES[golem]]
    if len(second) > len(first):
        first += [picture([], 1, 300, 360)] * (len(second) - len(first))
    sheet([np.hstack(first), np.hstack(second)], f"local/pose_{golem}.png" if golem in LOOKS else f"{golem}_preview.png")
    for pose in ["standing"] + [pose for pose, _ in POSES[golem]]:
        points = np.vstack(polygons(golem, pose))
        print(f"{golem} {pose}: {GROUND - points[:, 1].min():.1f} high, lowest {GROUND - points[:, 1].max():.1f}, {np.ptp(points[:, 0]):.0f} wide")


def draw_all():
    places = dict(zip(GOLEMS, (-62, -35, -9, 14, 52)))
    row = lambda yaw: picture(sum((thing(golem, "standing", yaw, places[golem]) for golem in GOLEMS), [(player(), GREY, None, yaw, -92)]), 8, 1740, 460)
    close = np.hstack([picture(thing(golem, "standing", .55), {"swamp_golem": 6.5}.get(golem, 12), 290, 390, label=golem) for golem in GOLEMS])
    sheet([row(0.0), row(pi + .5), close], "golems_preview.png")


def draw_family():
    """For our eyes only: would anybody believe that they are all the game's?"""
    (ART / "local").mkdir(exist_ok=True)
    small = ["copper_golem", "hay_golem", "clay_golem", "mossy_golem", "amethyst_golem"]
    sheet([np.hstack([picture(thing(golem, "standing", yaw), 9, 300, 310, label=golem) for golem in small]) for yaw in (.55, 0, pi + .55)], "local/family.png")


if __name__ == "__main__":
    WORK.mkdir(exist_ok=True)
    dump()
    for each in [name for name in sys.argv[1:] if not name.startswith("-")] or [*GOLEMS, *LOOKS]:
        draw(each)
    if sys.argv[1:]:
        sys.exit()
    draw_all()
    if GAME.exists():
        draw_family()

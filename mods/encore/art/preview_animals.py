"""Draws the penguin and its companions in their real poses, without starting the game: python preview_animals.py [animal ...]

Works like preview.py, whose drawing it uses, but compiles only these models."""
import os
import subprocess
import sys
from math import pi

import preview
from canvas import ART

NAMES = {"penguin": "Penguin", "ostrich": "Ostrich", "vulture": "Vulture", "crab": "Crab"}
preview.SCALES.update({"penguin": 13, "ostrich": 6.4, "vulture": 11, "crab": 15})
preview.LAYERS.update({"penguin": [("main", "entity/penguin.png")], "ostrich": [("main", "entity/ostrich.png")],
                       "vulture": [("main", "entity/vulture.png")], "crab": [("main", "entity/crab.png")]})
VIEWS = {
    "penguin": [
        [("standing", 0), ("standing", pi / 2), ("standing", pi), ("standing", .6), ("standing", -.5)],
        [("waddling", .3), ("huddled", .5), ("sliding", .8), ("swimming", .8), ("chick", .5)],
    ],
    "ostrich": [
        [("standing", -pi / 2), ("standing", 0), ("standing", pi), ("standing", .7), ("saddled", -.9)],
        [("running", -pi / 2), ("ruffled", .5), ("head_down", -pi / 2), ("sitting", .7), ("chick", .7)],
    ],
    "vulture": [
        [("standing", -pi / 2), ("standing", 0), ("standing", pi), ("standing", .8), ("standing", -2.4)],
        [("walking", -pi / 2), ("eating", -pi / 2), ("flying", .7), ("flying", 0), ("flying", -2.4)],
    ],
    "crab": [
        [("standing", 0), ("standing", .5), ("standing", -.7), ("standing", pi / 2), ("standing", pi)],
        [("scuttling", 0), ("waving", .4), ("dug_in", .4), ("no_claw", .4), ("claw_growing", .4)],
    ],
}
# Poses drawn with another texture than the adult's.
TEXTURES = {("penguin", "chick"): "entity/penguin_chick.png"}
preview.VIEWS.update(VIEWS)


def dump():
    classes = preview.WORK / "animals"
    path = preview.classpath()
    models = [preview.MODELS / f"{name}{kind}.java" for name in NAMES.values() for kind in ("Model", "RenderState")]
    mod = preview.RULES.parent / "EncoreMod.java"
    source = preview.MODELS.parents[6] / "src/main/java"
    subprocess.run([preview.tool("javac"), "-proc:none", "-nowarn", "-implicit:class", "-sourcepath", str(source), "-cp", path, "-d", str(classes),
                    str(ART / "AnimalDump.java"), str(mod), *map(str, models)], check=True)
    subprocess.run([preview.tool("java"), "-cp", f"{classes}{os.pathsep}{path}", "com.vailor.encore.client.AnimalDump", str(preview.WORK)],
                   cwd=preview.WORK, check=True)


draw_view = preview.view


def view(creature, pose, *rest):
    usual = preview.LAYERS[creature]
    preview.LAYERS[creature] = [("main", TEXTURES.get((creature, pose), usual[0][1]))]
    try:
        return draw_view(creature, pose, *rest)
    finally:
        preview.LAYERS[creature] = usual


preview.view = view

if __name__ == "__main__":
    preview.WORK.mkdir(exist_ok=True)
    dump()
    for animal in sys.argv[1:] or VIEWS:
        preview.draw(animal)

"""What the texture scripts here share: where things go, and boxes laid out as Minecraft unwraps them."""
import time
from pathlib import Path

ART = Path(__file__).resolve().parent
ASSETS = ART.parent / "src/main/resources/assets/vailor_stonewake"
TEXTURES = ASSETS / "textures"


def box(img, u, v, width, height, depth, shade):
    """Fills all six faces of a model box. shade(face, x, y, wide, tall) gives a colour, or None for a hole."""
    faces = [("top", depth, 0, width, depth), ("bottom", depth + width, 0, width, depth), ("right", 0, depth, depth, height),
             ("front", depth, depth, width, height), ("left", depth + width, depth, depth, height), ("back", 2 * depth + width, depth, width, height)]
    for face, left, above, wide, tall in faces:
        for y in range(tall):
            for x in range(wide):
                colour = shade(face, x, y, wide, tall)
                if colour is not None:
                    img.putpixel((u + left + x, v + above + y), (*colour, 255))


def save(img, name):
    path = TEXTURES / name
    path.parent.mkdir(parents=True, exist_ok=True)
    keep(img, path)


def keep(img, path):
    """Right after the last run a virus scanner may still hold the old picture for a while."""
    for wait in (.5, 1, 2, 4, 8, 16, None):
        try:
            return img.save(path)
        except PermissionError:
            if wait is None:
                raise
            time.sleep(wait)

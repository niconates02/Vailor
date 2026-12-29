"""What every texture script here needs: colours that vary a little, and boxes laid out as Minecraft unwraps them."""
from pathlib import Path

ART = Path(__file__).resolve().parent
TEXTURES = ART.parent / "src/main/resources/assets/vailor_household/textures"


def vary(rng, colour, by=5):
    """The same colour, a little lighter or darker."""
    change = rng.randint(-by, by)
    return tuple(max(0, min(255, part + change)) for part in colour)


def box(img, u, v, width, height, depth, shade):
    """Fills all six faces of a model box. shade(face, x, y) gives a colour, or None for a hole."""
    for x in range(2 * (width + depth)):
        for y in range(depth + height):
            if y < depth:
                if not depth <= x < depth + 2 * width:
                    continue
                face = "top" if x < depth + width else "bottom"
                fx, fy = (x - depth) % width, y
            else:
                fy = y - depth
                if x < depth:
                    face, fx = "right", x
                elif x < depth + width:
                    face, fx = "front", x - depth
                elif x < 2 * depth + width:
                    face, fx = "left", x - depth - width
                else:
                    face, fx = "back", x - 2 * depth - width
            colour = shade(face, fx, fy)
            if colour is not None:
                img.putpixel((u + x, v + y), (*colour, 255))


def save(img, name):
    path = TEXTURES / name
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)

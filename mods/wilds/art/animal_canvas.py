"""Shared by the animal texture scripts: paints the boxes of a model onto its texture sheet."""
import random
from pathlib import Path
from PIL import Image

TEXTURES = Path(__file__).parent.parent / "src/main/resources/assets/vailor_wilds/textures"


def mix(a, b, t):
    t = max(0, min(1, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


class Sheet:
    """One entity texture. Give box() the numbers of the model's texOffs and addBox."""

    def __init__(self, seed, size=128, grain=0.07, even=False):
        """even leaves light and shade to the game and to coat(), without random grain. New work uses it."""
        self.even = even
        self.img = Image.new("RGBA", (size, size))
        self.rnd = random.Random(seed)
        self.grain = 0 if even else grain
        self.taken = {}
        self.colours = {}

    def box(self, u, v, w, h, d, paint):
        """paint(face, x, y, fw, fh) returns a colour, or None for a hole.
        Faces are up, down, front, back, right and left, the last two as the animal sees them.
        On a side, use ahead(face, x, fw) for the distance from the front edge."""
        faces = {"up": (u + d, v, w, d, 1.08), "down": (u + d + w, v, w, d, 0.78),
                 "right": (u, v + d, d, h, 0.95), "front": (u + d, v + d, w, h, 1.0),
                 "left": (u + d + w, v + d, d, h, 0.95), "back": (u + 2 * d + w, v + d, w, h, 0.9)}
        if self.even:
            faces = {face: at[:4] + (1,) for face, at in faces.items()}
        owner = (u, v, w, h, d)
        for face, (fx, fy, fw, fh, light) in faces.items():
            for y in range(fh):
                for x in range(fw):
                    at = (fx + x, fy + y)
                    if self.taken.setdefault(at, owner) != owner:
                        raise ValueError(f"box {owner} overlaps box {self.taken[at]} at {at}")
                    colour = paint(face, x, y, fw, fh)
                    if colour is not None:
                        self.colours[at] = tuple(colour)
                        f = light * self.rnd.uniform(1 - self.grain, 1 + self.grain * 0.7)
                        self.img.putpixel(at, tuple(max(0, min(255, round(c * f))) for c in colour) + (255,))

    def save(self, name):
        path = TEXTURES / f"entity/{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        self.img.save(path)

    def save_asleep(self, name, *eyes, lid=None):
        """The same coat with its eyes shut, as <name>_asleep, which PetRenderer shows while a pet lies down.
        Every pixel painted in the first colour of eyes becomes a lid; the other colours turn into coat.
        lid is its colour, for eyes in a dark mask; without it, a shade of the coat beside it."""
        shut = self.img.copy()
        eyes = [tuple(eye) for eye in eyes]
        for (x, y), colour in self.colours.items():
            if colour in eyes:
                beside = next((at for at in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1), (x + 2, y), (x - 2, y))
                               if at in self.colours and self.colours[at] not in eyes), (x, y))
                shade = 0.62 if colour == eyes[0] else 1
                shut.putpixel((x, y), tuple(lid) + (255,) if lid else
                              tuple(round(c * shade) for c in self.img.getpixel(beside)[:3]) + (255,))
        shut.save(TEXTURES / f"entity/{name}_asleep.png")


# One eye for every animal: a dark pupil with a pixel of white or iris beside it. Used for nothing else, so that it can be shut.
PUPIL = (22, 20, 21)
# The pixel of white beside it. An animal has two eyes: paint them on the front or on the sides, not on both unless they meet at the corner.
EYE_LIGHT = (229, 224, 213)


def chance(*numbers):
    """Between 0 and 1, the same for the same whole numbers."""
    n = 2166136261
    for number in numbers:
        n = ((n ^ (int(number) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
    n ^= n >> 15
    n = (n * 2246822519) & 0xFFFFFFFF
    return ((n ^ (n >> 13)) & 0xFFFF) / 0xFFFF


def tones(dark, base, light):
    """Five steps from shadow to light."""
    return [dark, mix(dark, base, 0.55), base, mix(base, light, 0.5), light]


def coat(steps, seed, top=0.5, low=-1.2, start=0, span=None, tufts=0.7, belly=None, back=None):
    """Fur or skin in a few tones: light along the back, darker below, broken up by short upright tufts.
    top and low are the tone at the upper and lower edge, counted from the middle one. start and span place this box
    in something taller, so that boxes side by side shade alike. belly and back colour the underside and the top."""
    def paint(face, x, y, fw, fh):
        offset = int(chance(x, seed, 7) * 3)
        tuft = chance(x, (y + offset) // 3, seed, len(face)) * 2 - 1
        if face == "down":
            return belly or steps[1]
        if face == "up":
            if back and fw // 2 - 1 <= x < fw - fw // 2 + 1:
                return back
            return steps[max(0, min(4, round(2 + top + tuft * tufts)))]
        down = (start + y) / max(1, (span or fh) - 1)
        return steps[max(0, min(4, round(2 + top + (low - top) * min(1, down) ** 1.4 + tuft * tufts)))]
    return paint


def ahead(face, x, fw):
    """Pixels behind the front edge, on a left or right face."""
    return x if face == "left" else fw - 1 - x


def spawn_egg(name, base, spots, extra=None, seed=1):
    """An egg in the shape every spawn egg shares, in two colours. extra(img) can add a feature."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    rows = {2: (6, 9), 3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (3, 12), 7: (3, 12), 8: (3, 12), 9: (2, 13),
            10: (2, 13), 11: (2, 13), 12: (3, 12), 13: (4, 11), 14: (6, 9)}
    for y, (left, right) in rows.items():
        for x in range(left, right + 1):
            edge = x in (left, right) or y in (2, 14)
            light = 0.62 if edge else 1.16 - (x + y) * 0.022
            colour = spots if (x * 7 + y * 5 + x * y) % 9 in (0, 1) and not edge else base
            img.putpixel((x, y), tuple(min(255, round(c * light * rnd.uniform(0.96, 1.04))) for c in colour) + (255,))
    if extra:
        extra(img)
    img.save(TEXTURES / f"item/{name}_spawn_egg.png")

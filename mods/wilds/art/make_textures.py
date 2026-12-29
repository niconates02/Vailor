"""Draws the thrumhorn texture and spawn egg. Run from mods/wilds: python art/make_textures.py"""
import random
from pathlib import Path
from PIL import Image
from animal_canvas import PUPIL, chance

OUT = Path(__file__).parent.parent / "src/main/resources/assets/vailor_wilds/textures"
rnd = random.Random(26)

OCHRE, CREAM, PLUM, TEAL = (168, 118, 66), (222, 200, 158), (74, 48, 62), (62, 128, 122)
HORN, HOOF, NOSE, EYE = (116, 104, 92), (48, 40, 38), (58, 42, 46), (20, 16, 18)


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c) + (255,)


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def box(img, u, v, w, h, d, paint):
    """Unwraps a w*h*d box the way the game does. paint(face, x, y, fw, fh) gives a colour."""
    faces = {
        "up": (u + d, v, w, d, 1.08), "down": (u + d + w, v, w, d, 0.72),
        "side_r": (u, v + d, d, h, 0.94), "front": (u + d, v + d, w, h, 1.0),
        "side_l": (u + d + w, v + d, d, h, 0.94), "back": (u + 2 * d + w, v + d, w, h, 0.88),
    }
    for face, (fx, fy, fw, fh, light) in faces.items():
        for y in range(fh):
            for x in range(fw):
                img.putpixel((fx + x, fy + y), shade(paint(face, x, y, fw, fh), light * (0.92 if chance(x, (y + x % 3) // 3, u, v) < 0.2 else 1)))


def hide(face, x, y, fw, fh):
    if face == "up":  # dark stripe along the spine
        return PLUM if abs(x - (fw - 1) / 2) < 1.6 else OCHRE
    if face == "down":
        return CREAM
    c = mix(OCHRE, CREAM, max(0, (y / fh - 0.55) * 2))
    # broken plum bars over the flank, each of its own length
    if face.startswith("side") and (x + y // 3) % 4 == 0 and y < 3 + chance((x + y // 3) // 4, 26) * 4:
        return mix(c, PLUM, 0.65)
    return c


def hump(face, x, y, fw, fh):
    return mix(PLUM, OCHRE, 0 if face == "up" or y == 0 else 0.35 if y == 1 else 0.7 if y == 2 else 1)


def neck(face, x, y, fw, fh):
    return mix(OCHRE, PLUM, 0.75) if face == "back" else mix(CREAM, OCHRE, min(1, y / fh + 0.25))


def sac(face, x, y, fw, fh):
    return mix(TEAL, CREAM, 0.35 if (x + y) % 3 == 0 else 0)


def head(face, x, y, fw, fh):
    if face == "front":
        return OCHRE if y < 2 or x == fw // 2 else CREAM
    if face.startswith("side"):
        ahead = x if face == "side_l" else fw - 1 - x  # 0 at the muzzle
        if y == 2 and ahead in (1, 2):
            return PUPIL if ahead == 1 else TEAL
        # A dark brow and a tear line, with a pale ring between them and the eye.
        return PLUM if y == 1 and ahead < 4 or y == 3 and ahead == 1 else CREAM if y == 3 else mix(CREAM, OCHRE, ahead / fw)
    return mix(CREAM, OCHRE, 0.6) if face == "up" else CREAM


def muzzle(face, x, y, fw, fh):
    if face == "front":
        return NOSE if y == 0 or y == 1 and 0 < x < fw - 1 else mix(CREAM, NOSE, 0.45) if y == 2 and 0 < x < fw - 1 else CREAM
    if face == "up":
        return NOSE if y == fh - 1 else mix(CREAM, OCHRE, 0.7)
    return CREAM


def thigh(face, x, y, fw, fh):
    return OCHRE if y < 4 else mix(OCHRE, CREAM, 0.2 * (y - 3))


def horn(face, x, y, fw, fh):
    return mix(HORN, CREAM, 0.45) if x % 2 else HORN


def horn_tip(face, x, y, fw, fh):
    return TEAL if face == "up" else mix(CREAM, HORN, y / fh)


def ear(face, x, y, fw, fh):
    return CREAM if face == "down" else OCHRE


def leg(face, x, y, fw, fh):
    if face == "down" or (face != "up" and y >= 8):
        return HOOF
    return mix(OCHRE, CREAM, min(1, y / 7))


def tail(face, x, y, fw, fh):
    return PLUM if y > 3 else OCHRE


CUBES = [
    (0, 0, 10, 9, 18, hide), (56, 0, 8, 4, 8, hump), (56, 13, 4, 10, 4, neck), (72, 13, 4, 4, 3, sac),
    (90, 0, 5, 5, 5, head), (110, 0, 4, 3, 4, muzzle), (24, 27, 4, 7, 5, thigh), (86, 13, 6, 2, 3, horn), (104, 13, 2, 5, 3, horn_tip), (86, 19, 3, 1, 2, ear),
    (0, 27, 3, 10, 3, leg), (12, 27, 2, 7, 1, tail),
]


def egg():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            half = [0, 0, 2, 3, 4, 4, 5, 5, 6, 6, 6, 6, 5, 4, 3, 0][y]
            dx = abs(x - 7.5)
            if dx < half:
                edge = dx > half - 1 or y in (2, 14)
                c = OCHRE
                if y in (6, 7) or (x * 3 + y * 5) % 11 == 0:
                    c = PLUM
                if y in (10, 11) and dx < 2:
                    c = TEAL
                img.putpixel((x, y), shade(c, (0.65 if edge else 1.1 - (x + y) * 0.012)))
    # horns
    for x, y in [(2, 5), (1, 4), (1, 3), (1, 2), (13, 5), (14, 4), (14, 3), (14, 2)]:
        img.putpixel((x, y), shade(CREAM, 0.95))
    return img


if __name__ == "__main__":
    skin = Image.new("RGBA", (128, 64))
    for *place, paint in CUBES:
        box(skin, *place, paint)
    skin.save(OUT / "entity/thrumhorn.png")
    egg().save(OUT / "item/thrumhorn_spawn_egg.png")

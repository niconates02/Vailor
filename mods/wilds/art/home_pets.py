"""Textures of the pets of house and garden, their hutch and their wheel. Run from mods/wilds: python art/home_pets.py"""
import json
import random
from PIL import Image
from animal_canvas import EYE_LIGHT, TEXTURES, Sheet, ahead, coat, mix, spawn_egg, tones
from pets import EYE, NOSE, SIDES, tile

WHITE, BLACK = (244, 240, 232), (38, 32, 34)


def eyes(f, x, y, fw, row, inset=0, side=True):
    """Whether this pixel of a head is an eye: seen from the front, and from each side."""
    return y == row and (f == "front" and x in (inset, fw - 1 - inset) or side and f in SIDES and ahead(f, x, fw) == 0)


def red_panda(name, seed, back, dark, pale, ring):
    s = Sheet(seed, 64, 0.08)

    def trunk(f, x, y, fw, fh):
        if f == "down" or f in SIDES + ("front",) and y == fh - 1:
            return dark
        if f in SIDES and y == fh - 2:
            return mix(back, dark, 0.5 if x % 2 else 0.2)
        return back

    def head(f, x, y, fw, fh):
        if f == "front":
            mid = abs(x - 3)
            if y == 2 and mid == 2:
                return EYE
            if y == 1 and mid in (2, 3) or y == 4 or y == 3 and mid == 3:
                return pale
            if mid == 2 and y == 3 or mid == 1 and y == 3:
                return mix(back, dark, 0.25)
            return back
        if f in SIDES:
            return pale if ahead(f, x, fw) in (0, 1) and y >= 3 else dark if y == 4 else back
        return dark if f == "down" else mix(back, pale, 0.12)

    s.box(0, 0, 6, 6, 10, trunk)
    s.box(32, 0, 3, 3, 10, lambda f, x, y, w, h: dark if f == "back" else
          (ring if ((ahead(f, x, w) if f in SIDES else h - 1 - y if f == "up" else y) // 2) % 2 else back) if f != "front" else back)
    s.box(0, 16, 7, 5, 5, head)
    s.box(24, 16, 3, 2, 2, lambda f, x, y, w, h: NOSE if y == 0 and x == 1 and f in ("front", "up") else pale)
    s.box(34, 16, 2, 3, 1, lambda f, x, y, w, h: dark if f == "front" and x == 0 and y else pale)
    for u in (40, 48):
        s.box(u, 16, 2, 4, 2, lambda f, x, y, w, h: mix(dark, BLACK, 0.3 * (y == h - 1)))
    s.save(name)
    s.save_asleep(name, EYE)


def fennec(name, seed, back, belly, ear, tip):
    s = Sheet(seed, 64, even=True)
    steps = tones(mix(back, tip, 0.35), back, mix(back, belly, 0.6))
    fur = coat(steps, seed, 0.3, 0.6, tufts=0.5, belly=belly, back=mix(back, ear, 0.5))
    pink = mix((232, 176, 158), belly, 0.3)

    def trunk(f, x, y, fw, fh):
        return belly if f in ("down", "front") or y == fh - 1 and f != "up" else fur(f, x, y, fw, fh)

    def head(f, x, y, fw, fh):
        near = ahead(f, x, fw)
        if f == "front":
            if y == 2 and x in (0, 4):
                return EYE
            # A pale mask with a sand coloured bridge.
            return back if y == 0 or x == 2 and y < 3 else belly
        if f in SIDES:
            return EYE if y == 2 and near == 0 else belly if y == 3 or y == 2 and near < 2 else back
        return belly if f == "down" else back

    def brush(f, x, y, fw, fh):
        along = ahead(f, x, fw) if f in SIDES else fh - 1 - y if f == "up" else y if f == "down" else 7 if f == "back" else 0
        return tip if along > 5 else mix(back, ear, 0.6) if f == "up" and along in (2, 3) else mix(back, belly, 0.6) if f == "down" else back

    def flap(f, x, y, fw, fh):
        # A broad triangle, furred with white inside and dark along the rim behind.
        if f in ("front", "back"):
            if y == 0 and x != 1 or y == 1 and x == 3:
                return None
            if f == "back":
                return mix(ear, tip, 0.4) if y < 2 else ear
            return ear if x == 3 or y == 0 or y == 1 and x == 2 else belly if x == 0 else pink
        return None if y == 0 or f == "up" and x != 1 else ear

    s.box(0, 0, 4, 4, 8, trunk)
    s.box(24, 0, 3, 3, 8, brush)
    s.box(0, 12, 5, 4, 4, head)
    s.box(18, 12, 2, 2, 2, lambda f, x, y, w, h: NOSE if y == 0 and f == "front" else mix(back, belly, 0.5) if f == "up" else belly)
    s.box(26, 12, 4, 5, 1, flap)
    s.box(36, 12, 1, 5, 1, lambda f, x, y, w, h: mix(back, belly, 0.3 if y < 3 else 0.7))
    s.box(40, 12, 1, 1, 2, lambda *a: belly)
    s.box(46, 12, 2, 3, 3, lambda f, x, y, w, h: steps[2] if y < 2 else mix(back, belly, 0.35))
    s.box(56, 12, 1, 3, 1, lambda *a: mix(back, belly, 0.5))
    s.save(name)
    s.save_asleep(name, EYE)


def tortoise(name, seed, shell, line, skin, rays=False):
    s = Sheet(seed, 64, 0.06)

    def plates(f, x, y, fw, fh, step):
        cx, cy = x % step, y % step
        if cx == 0 or f == "up" and cy == 0:
            return mix(line, BLACK, 0.55)
        if rays:
            return line if (cx + cy) % 2 == 0 else shell
        inner = 0 < cx - 1 < step - 2 and (f != "up" or 0 < cy - 1 < step - 2)
        return line if inner else shell

    def rim(f, x, y, fw, fh):
        if f == "down":
            return mix(line, skin, 0.4) if (x // 4 + y // 4) % 2 else mix(line, shell, 0.25)
        if y == fh - 1 and f != "up":
            return line if x % 3 else shell
        return plates(f, x, y, fw, fh, 4)

    def head(f, x, y, fw, fh):
        if y == 1 and f in SIDES and ahead(f, x, fw) in (1, 2):
            return BLACK if ahead(f, x, fw) == 1 else EYE_LIGHT
        return mix(skin, BLACK, 0.35) if f == "front" and y == 2 else mix(skin, line, 0.25 * (x % 2))

    scaly = lambda f, x, y, w, h: mix(skin, BLACK, 0.3) if (x * 3 + y * 2) % 5 == 0 else skin
    s.box(0, 0, 12, 4, 13, rim)
    s.box(0, 17, 10, 3, 11, lambda f, x, y, w, h: plates(f, x + 1, y + 1, w, h, 4))
    s.box(0, 31, 6, 1, 7, lambda f, x, y, w, h: plates(f, x + 2, y + 2, w, h, 4))
    s.box(26, 31, 3, 3, 3, scaly)
    s.box(38, 31, 4, 3, 5, head)
    s.box(0, 39, 3, 4, 3, lambda f, x, y, w, h: (214, 200, 168) if f == "front" and y == 3 else scaly(f, x, y, w, h))
    s.box(50, 0, 1, 1, 2, scaly)
    rnd = random.Random(seed)

    def earth(f, x, y, fw, fh):
        edge = f == "up" and (x in (0, fw - 1) or y in (0, fh - 1)) and rnd.random() < 0.5
        return None if edge else mix((122, 88, 60), (92, 66, 46), rnd.random())
    s.box(0, 46, 14, 2, 14, earth)
    s.save(name)
    s.save_asleep(name, BLACK, EYE_LIGHT)


def chameleon():
    """Shades of grey, for the game multiplies it with the colour of the moment."""
    s = Sheet(1, 64, 0.05)
    grey = lambda v: (v, v, v)

    def skin(f, x, y, fw, fh):
        if f == "down":
            return grey(236)
        band = x % 4 == (y // 2) % 2
        return grey(168 if band else 222 if (x + y) % 3 else 200)

    s.box(0, 0, 3, 5, 8, lambda f, x, y, w, h: grey(248) if f in SIDES and y == 2 and x % 4 < 2 else skin(f, x, y, w, h))
    s.box(22, 0, 0, 2, 8, lambda f, x, y, w, h: grey(190) if y == 1 or x % 2 == 0 else None)
    s.box(0, 13, 3, 4, 4, lambda f, x, y, w, h: grey(120) if f in SIDES and y == 3 else skin(f, x, y, w, h))
    s.box(14, 13, 2, 2, 3, lambda f, x, y, w, h: grey(150 if f == "back" else 206))
    s.box(24, 13, 1, 2, 2, lambda f, x, y, w, h: grey(24) if f in SIDES and x == (1 if f == "right" else 0) and y == 0 else grey(250))
    s.box(30, 13, 2, 2, 2, lambda f, x, y, w, h: grey(120 if y == 1 and f != "up" else 214))
    s.box(38, 13, 1, 4, 1, lambda f, x, y, w, h: grey(170 if y % 2 else 215))
    s.box(0, 21, 2, 2, 4, lambda f, x, y, w, h: grey(166 if x % 3 == 0 else 218))
    s.box(12, 21, 1, 2, 3, lambda f, x, y, w, h: grey(166 if x % 3 == 0 else 218))
    s.box(20, 21, 2, 1, 2, lambda *a: grey(196))
    s.save("chameleon")
    s.save_asleep("chameleon", grey(24))


def gecko(name, seed, back, spot, belly, eye):
    s = Sheet(seed, 64, 0.05)

    def skin(f, x, y, fw, fh):
        return belly if f == "down" else spot if (x * 2 + y * 3) % 7 in (0, 1) and f in ("up",) + SIDES else back

    s.box(0, 0, 3, 2, 6, skin)
    s.box(18, 0, 3, 2, 4, lambda f, x, y, w, h: mix(back, belly, 0.6) if y == 1 and f != "up" else skin(f, x, y, w, h))
    s.box(32, 0, 2, 1, 3, lambda f, x, y, w, h: spot if (y if f == "up" else x) % 3 == 1 else back)
    s.box(42, 0, 1, 1, 4, lambda f, x, y, w, h: spot if (y if f == "up" else x) % 2 else back)
    s.box(0, 8, 3, 1, 1, lambda *a: back)
    s.box(8, 8, 2, 0, 3, lambda f, x, y, w, h: None if y == 1 and x == (1 if f == "up" else 1) else mix(back, belly, 0.35))
    s.box(18, 8, 1, 1, 1, lambda f, x, y, w, h: BLACK if f in SIDES else eye)
    s.save(name)


def guinea_pig(name, seed, front, middle, rear, face, blaze=None, ear=(150, 104, 90), eye=EYE):
    s = Sheet(seed, 64, 0.09)

    def patched(f, x, y, fw, fh):
        if f == "front":
            return front
        if f == "back":
            return rear
        along = (ahead(f, x, fw) if f in SIDES else fh - 1 - y if f == "up" else y) + (x * 3 + y) % 2
        return front if along < 3 else middle if along < 6 else rear

    def head(f, x, y, fw, fh):
        if y == 1 and f in SIDES and ahead(f, x, fw) in (0, 1):
            return eye if ahead(f, x, fw) == 0 else EYE_LIGHT
        if y == 1 and f == "front" and x in (0, 3):
            return eye
        if f == "front":
            if y == 2 and x in (1, 2):
                return (206, 138, 130)
            return blaze if blaze and (x in (1, 2) or y == 3) else face
        return blaze if blaze and f == "up" and x in (1, 2) else face

    s.box(0, 0, 5, 5, 8, patched)
    s.box(26, 0, 4, 4, 4, head)
    s.box(42, 0, 2, 1, 1, lambda *a: ear)
    s.box(48, 0, 1, 1, 2, lambda *a: (222, 172, 158))
    s.box(54, 0, 2, 1, 2, lambda *a: blaze or face)
    s.save(name)
    s.save_asleep(name, eye, EYE_LIGHT)


def hamster(name, seed, back, belly, stripe=None):
    s = Sheet(seed, 64, even=True)

    def trunk(f, x, y, fw, fh):
        if f == "up" and stripe and x in (1, 2):
            return stripe
        return belly if f == "down" or y == fh - 1 and f != "up" or f == "front" else mix(back, belly, 0.35) if y == fh - 2 and f in SIDES else back

    def head(f, x, y, fw, fh):
        if y == 1 and (f in SIDES and ahead(f, x, fw) == 0 or f == "front" and x in (0, 3)):
            return BLACK
        if f == "front":
            return (228, 146, 142) if y == 1 and x in (1, 2) else belly if y == 2 else back
        return stripe if stripe and f == "up" and x in (1, 2) else belly if f == "down" or y == fh - 1 and f != "up" else back

    s.box(0, 0, 4, 4, 5, trunk)
    s.box(18, 0, 4, 3, 3, head)
    s.box(32, 0, 2, 2, 2, lambda f, x, y, w, h: mix(back, belly, 0.55 + 0.4 * (y == 1)))
    s.box(40, 0, 2, 1, 1, lambda f, x, y, w, h: (224, 160, 150) if f == "front" else mix(back, BLACK, 0.15))
    s.box(46, 0, 1, 1, 1, lambda *a: (232, 178, 166))
    s.box(50, 0, 1, 1, 1, lambda *a: (232, 178, 166))
    s.save(name)
    s.save_asleep(name, BLACK)


def blocks():
    wood, dark, straw = (176, 138, 88), (122, 88, 54), (218, 188, 98)
    tile("pet_hutch_planks", lambda x, y: dark if y % 4 == 3 else mix(wood, dark, 0.12 * ((x * 7 + y // 4 * 5) % 4)), 1)
    tile("pet_hutch_roof", lambda x, y: mix((124, 62, 48), (82, 40, 34), 0.8 if y % 4 == 3 else 0.5 if (x + (y // 4) * 4) % 8 == 0 else 0), 2)
    tile("pet_hutch_straw", lambda x, y: mix(straw, (158, 124, 54), 0.7 if (x * 5 + y * 11) % 7 == 0 else 0.3 if (x + y * 3) % 5 < 2 else 0), 3, 0.1)
    # A mesh, so with holes.
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x % 3 == 1 or y % 5 == 2:
                img.putpixel((x, y), tuple(round(c * (0.9 if x % 3 == 1 else 0.75)) for c in (196, 198, 202)) + (255,))
    img.save(TEXTURES / "block/pet_hutch_mesh.png")
    tile("hamster_wheel_wood", lambda x, y: mix(wood, dark, 0.35 if y % 5 == 0 else 0.1 * (x % 3)), 4)
    # The running surface: slats that pass by when it turns.
    slat = lambda x, y, move: dark if (x + move) % 4 == 0 else mix(wood, (236, 206, 154), 0.25 if (x + move) % 4 == 2 else 0)
    tile("hamster_wheel_slats", lambda x, y: slat(x, y, 0), 5, 0.02)
    strip = Image.new("RGBA", (16, 64))
    for frame in range(4):
        for y in range(16):
            for x in range(16):
                strip.putpixel((x, frame * 16 + y), tuple(round(c) for c in slat(x, y, frame)) + (255,))
    strip.save(TEXTURES / "block/hamster_wheel_slats_turning.png")
    (TEXTURES / "block/hamster_wheel_slats_turning.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 1}}, indent="\t") + "\n", encoding="utf-8")


def main():
    red_panda("red_panda_red", 1, (182, 84, 40), (54, 34, 32), (244, 232, 214), (222, 158, 98))
    red_panda("red_panda_dark", 2, (138, 54, 34), (40, 28, 28), (232, 214, 196), (184, 108, 68))
    red_panda("red_panda_pale", 3, (212, 138, 82), (88, 58, 46), (250, 242, 228), (240, 204, 154))
    fennec("fennec_sand", 1, (226, 190, 132), (248, 238, 216), (214, 172, 116), (70, 52, 44))
    fennec("fennec_russet", 2, (206, 146, 88), (244, 226, 198), (190, 126, 76), (58, 42, 38))
    fennec("fennec_cream", 3, (242, 226, 192), (252, 248, 238), (234, 212, 174), (134, 108, 86))
    tortoise("tortoise_leopard", 1, (98, 72, 44), (214, 182, 112), (176, 152, 104))
    tortoise("tortoise_dark", 2, (62, 54, 46), (134, 112, 74), (112, 100, 80))
    tortoise("tortoise_radiated", 3, (52, 42, 36), (232, 194, 88), (196, 170, 102), rays=True)
    chameleon()
    gecko("gecko_green", 1, (98, 188, 74), (216, 78, 48), (226, 238, 176), (240, 206, 72))
    gecko("gecko_spotted", 2, (236, 200, 96), (72, 54, 48), (250, 238, 206), (222, 226, 214))
    gecko("gecko_brown", 3, (156, 126, 98), (104, 80, 62), (224, 208, 182), (212, 168, 74))
    gecko("gecko_blue", 4, (112, 156, 186), (232, 122, 62), (214, 226, 232), (242, 226, 120))
    brown, cream = (168, 98, 52), (238, 214, 172)
    guinea_pig("guinea_pig_tricolour", 1, WHITE, brown, BLACK, brown, WHITE)
    guinea_pig("guinea_pig_golden", 2, (214, 148, 78), (214, 148, 78), (222, 162, 94), (208, 142, 74))
    guinea_pig("guinea_pig_black", 3, BLACK, WHITE, BLACK, BLACK, WHITE, ear=(84, 66, 64), eye=(178, 112, 62))
    guinea_pig("guinea_pig_grey", 4, (150, 142, 136), (164, 156, 148), cream, (142, 134, 130), cream)
    hamster("hamster_golden", 1, (212, 138, 66), (250, 240, 222))
    hamster("hamster_grey", 2, (150, 146, 148), (242, 240, 238), (78, 72, 76))
    hamster("hamster_cream", 3, (240, 214, 170), (252, 248, 240))
    blocks()
    for n, (name, base, spots) in enumerate((("red_panda", (182, 84, 40), (54, 34, 32)), ("fennec", (230, 196, 140), (84, 62, 50)),
            ("tortoise", (110, 82, 50), (214, 182, 112)), ("chameleon", (111, 168, 74), (232, 214, 96)), ("gecko", (98, 188, 74), (216, 78, 48)),
            ("guinea_pig", (238, 230, 214), (168, 98, 52)), ("hamster", (216, 146, 74), (250, 240, 222)))):
        spawn_egg(name, base, spots, seed=10 + n)


if __name__ == "__main__":
    main()

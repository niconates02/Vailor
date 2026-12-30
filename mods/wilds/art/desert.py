"""Textures of the desert animals and small life. Run from mods/wilds: python art/desert.py"""
from PIL import Image
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, TEXTURES, ahead, coat, mix, spawn_egg, tones

WHITE = (238, 236, 226)
SIDES = ("left", "right")


def save(sheet, name, height):
    """Sheets are square; the lower part is empty."""
    sheet.img = sheet.img.crop((0, 0, sheet.img.width, height))
    sheet.save(name)


def plain(colour):
    return lambda face, x, y, fw, fh: colour


def scorpion(name, back, pale, dark, seed, grain=0.06):
    def plates(face, x, y, fw, fh):
        if face == "up":
            return dark if y % 2 == 0 else mix(back, pale, 0.35 if x in (1, 2) else 0)
        return pale if face == "down" else mix(back, dark, 0.5 if ahead(face, x, fw) % 2 else 0.1) if y == 0 else mix(pale, back, 0.3)

    def head(face, x, y, fw, fh):
        if face == "up" and y == 1 and x == 1 or face == "front" and y == 0 and x != 1:
            return (14, 12, 14)
        return mix(back, dark, 0.15) if y == 0 or face == "up" else pale

    def link(face, x, y, fw, fh):
        along = y if face in ("up", "down") else ahead(face, x, fw)
        return dark if along == 2 and face not in ("front", "back") else back if face != "down" else pale

    def claw(face, x, y, fw, fh):
        if face == "front":
            return dark if x == y else None if name == "scorpion_glow" else mix(back, dark, 0.5)
        return mix(back, dark, 0.45 if face == "up" and y == 0 else 0)

    s = Sheet(seed, 48, grain)
    s.box(0, 0, 4, 2, 6, plates)
    s.box(20, 0, 3, 2, 2, head)
    s.box(30, 0, 1, 1, 3, plain(mix(back, pale, 0.3)))
    s.box(38, 0, 2, 2, 3, claw)
    s.box(20, 4, 4, 1, 1, lambda f, x, y, w, h: mix(pale, back, 0.3) if x % 3 else mix(back, dark, 0.35))
    s.box(0, 8, 2, 2, 3, link)
    s.box(10, 8, 2, 1, 3, link)
    s.box(20, 8, 2, 2, 2, plain(mix(back, dark, 0.4)))
    s.box(28, 8, 1, 1, 1, plain(mix(dark, (20, 12, 10), 0.5)))
    save(s, name, 16)


def rattlesnake():
    back, side, belly = (176, 142, 98), (196, 166, 120), (226, 208, 170)
    mark, rim = (92, 62, 40), (228, 212, 176)

    def scales(face, x, y, fw, fh):
        if face == "down":
            return mix(belly, side, 0.35 if y % 2 else 0)
        if face == "up":
            # A dark diamond on every link with a pale rim.
            wide = min(x, fw - 1 - x) > 0 or fw < 3
            return mark if y in (1, 2) and wide else rim if y in (0, 1, 2) else back
        a = ahead(face, x, fw)
        return mark if y == 0 and a in (1, 2) else mix(side, belly, 0.5 if y else 0)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 0:
            return PUPIL if a == 1 else (232, 186, 66) if a == 2 else side
        # A dark stripe from the eye to the corner of the mouth.
        if face in SIDES and y == 1 and a > 1:
            return mark
        if face == "up":
            return mix(back, mark, 0.6 if y == 0 and x in (1, 3) or y == 1 and x == 2 else 0.1)
        return belly if face == "down" or y == 2 else side

    def ringed(face, x, y, fw, fh):
        along = y if face in ("up", "down") else ahead(face, x, fw)
        return (34, 28, 26) if along % 2 else (232, 224, 206)

    horn = (206, 178, 116)
    s = Sheet(71, 48, even=True)
    s.box(0, 0, 3, 3, 4, scales)
    s.box(14, 0, 2, 2, 4, scales)
    s.box(26, 0, 1, 1, 4, ringed)
    s.box(36, 0, 2, 1, 1, plain(horn))
    s.box(36, 2, 1, 2, 2, lambda f, x, y, w, h: mix(horn, (120, 88, 48), 0.6 if (x if f in SIDES else y) % 2 else 0))
    s.box(0, 10, 4, 3, 4, scales)
    s.box(0, 20, 5, 3, 4, head)
    s.box(18, 20, 4, 2, 2, lambda f, x, y, w, h: belly if f == "down" or f != "up" and y else side if f != "up" else back)
    s.box(18, 8, 3, 0, 3, lambda f, x, y, w, h: (62, 34, 44) if (x == 1) != (y == 0) else None)
    save(s, "rattlesnake", 32)


def roadrunner():
    dark, brown, light = (54, 43, 42), (120, 95, 70), (168, 142, 108)
    cream = (230, 217, 190)
    steps = tones(dark, brown, light)
    blue, red, horn = (74, 132, 186), (206, 84, 52), (92, 88, 92)

    def body(face, x, y, fw, fh):
        # Dark streaks lie along the back; the breast has a few that run down, and the belly none.
        if face == "down" or face != "up" and y == fh - 1:
            return cream
        if face == "front":
            return steps[1] if x % 2 == 0 and y < 2 else cream
        if face == "up":
            return steps[1] if x % 2 else steps[3] if y % 3 == 0 else steps[2]
        return steps[1] if y % 2 == 0 and x % 3 else steps[3] if y % 2 == 0 else steps[2]

    def neck(face, x, y, fw, fh):
        if face == "front":
            return steps[1] if (x + y // 2) % 2 == 0 and y > 1 else cream
        return steps[1] if face == "back" else mix(cream, steps[2], 0.6) if y % 2 else steps[2]

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 1:
            return (steps[2], PUPIL, blue, red)[a]
        if face == "up":
            return steps[0] if x == 1 else steps[1]
        return cream if y == fh - 1 or face == "down" else steps[1]

    def crest(face, x, y, fw, fh):
        return steps[0] if face == "up" or y == 0 else steps[1]

    def tail(face, x, y, fw, fh):
        if face not in ("up", "down"):
            return dark
        if y == 0:
            return cream
        return mix(dark, (60, 92, 104), 0.6) if x == 1 else steps[1] if y < 4 else steps[0]

    def wing(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES:
            return cream if y == fh - 1 and a > 1 else steps[0] if a > 3 else steps[3] if (a + y) % 3 == 0 else steps[1]
        return steps[1]

    s = Sheet(72, 64, even=True)
    s.box(0, 0, 4, 4, 7, body)
    s.box(22, 0, 2, 5, 2, neck)
    s.box(30, 0, 3, 3, 4, head)
    s.box(44, 0, 1, 1, 4, lambda f, x, y, w, h: mix(horn, dark, 0.5 if f == "up" else 0))
    s.box(44, 5, 1, 2, 4, crest)
    s.box(0, 12, 3, 1, 10, tail)
    s.box(26, 12, 1, 3, 6, wing)
    s.box(40, 12, 1, 6, 1, plain((132, 146, 158)))
    s.box(44, 12, 2, 1, 4, lambda f, x, y, w, h: (104, 116, 128) if f == "front" and x == 0 else (120, 133, 145))
    save(s, "roadrunner", 32)
    s.save_asleep("roadrunner", PUPIL)


def lizard(name, back, side, belly, mark, seed, collar=None):
    def body(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face == "down" or face in SIDES and y == 1:
            return belly
        if collar and (a < 1 if face in SIDES else face == "up" and y == fh - 1):
            return collar
        if face == "up":
            return mark if x == 1 and y % 2 or x != 1 and y % 3 == 0 else back
        return mark if a % 3 == 1 else side

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw)
        if face in SIDES and y == 0 and a in (1, 2):
            return PUPIL if a == 1 else (232, 192, 84)
        if collar and (face in SIDES and a == fw - 1 or face == "up" and y == 0):
            return WHITE
        return belly if face == "down" or y == 1 and face != "up" else mix(back, side, 0.4 if y else 0)

    def tail(face, x, y, fw, fh):
        along = y if face in ("up", "down") else ahead(face, x, fw)
        return belly if face == "down" else mark if along % 2 else side

    s = Sheet(seed, 48, 0.05)
    s.box(0, 0, 3, 2, 6, body)
    s.box(18, 0, 3, 2, 4, head)
    s.box(0, 8, 2, 1, 5, tail)
    s.box(14, 8, 1, 1, 5, tail)
    s.box(26, 8, 3, 1, 1, lambda f, x, y, w, h: mix(side, mark, 0.4) if x == 2 else side)
    save(s, name, 16)


def lizard_tail():
    """Lying on the ground, still bent from its last twitch."""
    img = Image.new("RGBA", (16, 16))
    line = [(3, 11), (4, 12), (5, 12), (6, 12), (7, 11), (8, 10), (9, 9), (10, 8), (11, 8), (12, 7), (13, 6), (13, 5)]
    for i, (x, y) in enumerate(line):
        thick = 3 if i < 3 else 2 if i < 8 else 1
        for d in range(thick):
            colour = (150, 56, 48) if i == 0 else mix((206, 170, 112), (120, 86, 54), 0.75 if i % 3 == 0 else 0.35 if d == thick - 1 else 0)
            img.putpixel((x, y - 1 + d), tuple(round(c) for c in colour) + (255,))
    img.save(TEXTURES / "item/lizard_tail.png")


def snail(name, flesh, shell, band, seed):
    light = mix(shell, WHITE, 0.3)

    def whorl(face, x, y, fw, fh):
        """The outer turn, with a dark line along the ridge and growth lines across it."""
        if face not in SIDES:
            along = y if face in ("up", "down") else y + 1
            return band if x == fw // 2 and face != "down" else mix(shell, band, 0.25) if along % 2 else shell
        return light if y == 0 else mix(shell, band, 0.15 if (x + y) % 2 else 0)

    def heart(face, x, y, fw, fh):
        """The turns inside it: a dark line that winds in to a pale middle."""
        if face not in SIDES:
            return shell
        a = ahead(face, x, fw)
        return light if (a, y) == (1, 1) else shell if a == 0 and y > 0 else band

    skin = lambda f, x, y, w, h: mix(flesh, WHITE, 0.25) if f == "down" else mix(flesh, (60, 50, 40), 0.2 if f != "up" and y == h - 1 and h > 1 else 0)
    s = Sheet(seed, 48, even=True)
    s.box(0, 0, 2, 1, 7, skin)
    s.box(18, 0, 2, 2, 2, skin)
    s.box(26, 0, 1, 3, 1, lambda f, x, y, w, h: (34, 28, 26) if f == "up" or y == 0 and f != "down" else flesh)
    s.box(0, 8, 3, 5, 3, whorl)
    s.box(12, 8, 3, 3, 5, whorl)
    s.box(28, 8, 4, 3, 3, heart)
    save(s, name, 24)


def beetle(name, cover, shine, dark, seed, spots=False, horn=None, jaws=None):
    def covers(face, x, y, fw, fh):
        if face == "down":
            return dark
        inner = face == "up" and x == 0
        if spots:
            # Three to a side and one shared behind the head.
            dot = (x, y) in ((0, 3), (1, 1)) if face == "up" else face in SIDES and y == 0 and ahead(face, x, fw) in (1, 3)
            return dark if dot else mix(cover, dark, 0.22) if inner else mix(cover, dark, 0.2) if y and face != "up" else cover
        return mix(cover, dark, 0.55) if inner else shine if face == "up" and y in (1, 2) else mix(cover, dark, 0.3 if y else 0)

    def head(face, x, y, fw, fh):
        # A pale eye on each corner with the pupil to the side; a ladybird has white cheeks instead.
        if spots and y == 0 and (face in SIDES or face == "front" and x != 1):
            return WHITE
        if not spots and y == 1 and (face == "front" and x != 1 or face in SIDES):
            return PUPIL if face in SIDES and ahead(face, x, fw) == 0 else (236, 226, 170) if face == "front" else mix(cover, dark, 0.5)
        return dark if spots else mix(cover, dark, 0.5)

    def horned(colour):
        return lambda f, x, y, w, h: colour and mix(colour, WHITE, 0.2 if y == 0 and h > 1 else 0)

    s = Sheet(seed, 48, 0.05)
    s.box(0, 0, 3, 1, 4, plain(dark))
    s.box(14, 0, 3, 2, 2, head)
    s.box(24, 0, 2, 2, 4, covers)
    s.box(0, 6, 1, 3, 1, horned(horn))
    s.box(4, 6, 1, 1, 3, horned(jaws))
    s.box(12, 6, 6, 0, 3, lambda f, x, y, w, h: None if x == 5 and y != 1 else mix((206, 198, 170), dark, 0.4 if y == 0 or x % 3 == 2 else 0))
    s.box(32, 7, 2, 1, 1, plain(mix(dark, (70, 50, 36), 0.4)))
    save(s, name, 16)


if __name__ == "__main__":
    scorpion("scorpion", (202, 160, 92), (228, 200, 138), (128, 88, 48), 70)
    scorpion("scorpion_black", (58, 52, 60), (92, 82, 84), (28, 24, 30), 70)
    # What it adds to the light, so dark means little.
    scorpion("scorpion_glow", (22, 92, 84), (30, 116, 100), (8, 48, 52), 70)
    spawn_egg("scorpion", (202, 160, 92), (104, 68, 40), seed=70)
    rattlesnake()
    spawn_egg("rattlesnake", (190, 158, 112), (92, 62, 40), seed=71)
    roadrunner()
    spawn_egg("roadrunner", (112, 88, 64), (74, 132, 186), seed=72)
    lizard("lizard", (198, 160, 104), (212, 180, 126), (236, 222, 188), (142, 102, 64), 73)
    lizard("lizard_olive", (98, 112, 66), (124, 132, 82), (208, 206, 160), (54, 62, 40), 73)
    lizard("lizard_collared", (74, 142, 128), (98, 164, 142), (222, 222, 186), (214, 196, 104), 73, (24, 26, 30))
    lizard_tail()
    spawn_egg("lizard", (198, 160, 104), (74, 142, 128), seed=73)
    snail("snail", (176, 152, 118), (196, 148, 92), (112, 70, 42), 74)
    snail("snail_yellow", (190, 176, 140), (232, 206, 104), (142, 96, 48), 74)
    snail("snail_dark", (98, 92, 84), (92, 74, 62), (44, 36, 34), 74)
    spawn_egg("snail", (196, 148, 92), (112, 70, 42), seed=74)
    beetle("beetle_ladybird", (206, 44, 36), (206, 44, 36), (26, 22, 24), 75, spots=True)
    beetle("beetle_stag", (92, 46, 30), (128, 70, 44), (34, 22, 20), 75, jaws=(120, 52, 30))
    beetle("beetle_rhinoceros", (66, 40, 32), (104, 66, 48), (26, 18, 18), 75, horn=(62, 38, 30))
    beetle("beetle_jewel", (34, 142, 88), (92, 206, 150), (22, 52, 60), 75)
    beetle("beetle_scarab", (44, 48, 60), (88, 96, 116), (18, 18, 24), 75)
    spawn_egg("beetle", (34, 142, 88), (206, 44, 36), seed=75)

"""Textures of the cat breeds, small parrots and rabbits. Cage, hutch and eggs are in new_pets_blocks.py. Run from mods/wilds: python art/new_pets.py"""
from animal_canvas import PUPIL, Sheet, ahead, mix, tones

SIDES = ("left", "right")
WHITE = (240, 235, 226)
PINK = (206, 134, 128)

# Seen from the left, nose to the left. d is dark, b the brown inside a rosette, a dot the coat, w the pale belly.
ROSETTES = [".dd..dd...dd..dd",
            "dbd.dbd.d.bd.db.",
            ".d..dd..ddd...dd",
            "...d...d....d...",
            ".dd.dbd..dbd.dbd",
            "w.w..dd.w.dd..d."]
ROSETTE_BACK = [".d..", ".dd.", "....", "d.d.", ".d..", "..d.", ".d.d", "....", ".dd.", "d...", "..d.", ".d..", "..d.", "....", ".dd.", "..d."]
# Bands that lean back towards the belly.
TABBY = ["d.dd.dd.ddd.dddd",
         "..d..dd..dd..ddd",
         "d..d..dd..dd..dd",
         "d..dd..d..dd.d.d",
         "...d...dd..d.dd.",
         "w..d.w..d.w.d..d",
         "ww..www.www.ww.."]


def pattern(rows, legend, base):
    """Looks a pixel up from the front edge of a side; what the pattern leaves open is base(face, x, y, fw, fh)."""
    def paint(f, x, y, fw, fh):
        if f in SIDES and y < len(rows):
            mark = rows[y][ahead(f, x, fw) % len(rows[y])]
            if mark in legend:
                return legend[mark]
        return base(f, x, y, fw, fh)
    return paint


def fur(steps, belly=None, soft=0):
    """Light on the back, one tone darker low on the sides, with an uneven edge between them."""
    def paint(f, x, y, fw, fh):
        if f == "down":
            return belly or steps[1]
        if f == "up":
            return steps[3] if fw > 2 and 0 < x < fw - 1 and (x + y // 3) % 3 else steps[2]
        edge = fh * 0.6 + (x * 5 + x // 3) % 3 - 1
        if belly and y == fh - 1 and fh > 3:
            return mix(belly, steps[1], 0.25 if x % 3 else 0.5)
        return steps[2] if y < edge else mix(steps[2], steps[1], 0.8 - soft)
    return paint


class Cat:
    """The sheet of one cat. Boxes are those of HouseCatModel."""

    def __init__(self, name, width, height, length, head_width, head_height, ears, tail, tip, ruff=0):
        self.name, self.size, self.head_size = name, (width, height, length), (head_width, head_height, 5)
        self.ears, self.tail, self.tip, self.ruff = ears, tail, tip, ruff
        self.sheet = Sheet(1, 64, even=True)

    def paint(self, body, head, legs, tail, muzzle, ear, inner, iris, nose=PINK, paws=None, ruff=None, tuft=None, brow=None, tail_end=None):
        """head(face, x, y, fw, fh) colours the head; eyes, muzzle and nose come on top of it."""
        s = self.sheet
        s.box(0, 0, *self.size, body)
        if self.ruff:
            s.box(0, 24, self.ruff, 7, 4, ruff)
        row = self.head_size[1] - 3
        wide = self.head_size[0]

        def face(f, x, y, fw, fh):
            if f == "front":
                if y == row and x in (0, wide - 1):
                    return iris
                if y == row and x in (1, wide - 2):
                    return PUPIL
                if brow and y < row and brow[y][x] != ".":
                    return brow[y][x] if isinstance(brow[y][x], tuple) else self.mark
                if y > row:
                    return muzzle
            if f in SIDES and y == fh - 1 and ahead(f, x, fw) < 3:
                return muzzle
            if f == "down":
                return muzzle
            return head(f, x, y, fw, fh)

        s.box(24, 24, *self.head_size, face)
        s.box(44, 0, 3, 2, 2, lambda f, x, y, w, h: nose if f == "front" and x == 1 and y == 0 else
              mix(muzzle, nose, 0.35) if f == "front" and x == 1 else mix(muzzle, (0, 0, 0), 0.04) if y else muzzle)
        shape = {"small": (1, 1, 2), "tufted": (2, 2, 1), "large": (2, 3, 1), "folded": (2, 1, 2)}[self.ears]
        s.box(44, 6, *shape, lambda f, x, y, w, h: inner if f == "front" and (self.ears == "large" and x == 0 and y or
              self.ears == "tufted" and x == 0 and y or self.ears == "small") else ear)
        if tuft:
            s.box(56, 0, 1, 1, 0, lambda *a: tuft)
        socks = lambda f, x, y, w, h: paws if paws and (y >= h - 2 or f == "down") else legs(f, x, y, w, h)
        s.box(44, 12, 2, 10, 2, socks)
        s.box(52, 12, 2, 6, 2, socks)
        along = lambda f, x, y, w, h: ahead(f, x, w) if f in SIDES else h - 1 - y if f == "up" else y if f == "down" else w * 9 if f == "back" else 0
        s.box(0, 36, self.tail, self.tail, 8, lambda f, x, y, w, h: tail(along(f, x, y, w, h), f))
        s.box(22, 36, self.tip, self.tip, 5 if self.ears == "folded" else 8,
              lambda f, x, y, w, h: tail_end if tail_end and along(f, x, y, w, h) > 4 else tail(along(f, x, y, w, h) + 8, f))
        s.save(self.name)
        s.save_asleep(self.name, PUPIL, iris)


def maine_coon(name, dark, base, light, pale, iris, striped=True, bib=None):
    steps = tones(dark, base, light)
    coat = fur(steps, pale)
    cat = Cat(name, 5, 7, 16, 5, 4, "tufted", 2, 3, 7)
    cat.mark = dark
    spine = lambda f, x, y, fw, fh: mix(dark, base, 0.25) if f == "up" and (x == 2 or x in (1, 3) and y % 4 == 1) and striped else coat(f, x, y, fw, fh)
    body = pattern(TABBY, {"d": mix(dark, base, 0.2), "w": mix(pale, base, 0.35)}, spine) if striped else coat
    bib = bib or pale

    def ruff(f, x, y, fw, fh):
        # Long hair that ends in points.
        if f == "up":
            return base if x in (0, fw - 1) else mix(base, light, 0.5)
        if f in ("front", "back"):
            lock = 5 + (x % 2)
            return (mix(bib, base, 0.35) if y >= lock else bib) if 0 < x < fw - 1 else mix(base, bib, 0.5)
        return None if y == fh - 1 and x % 2 == 0 else mix(base, bib, 0.15 + 0.14 * y) if y > 1 else steps[2]

    cat.paint(body, lambda f, x, y, fw, fh: mix(dark, base, 0.2) if striped and (f == "up" and x in (1, 3) or f in SIDES and y == 2 and ahead(f, x, fw) > 1) else coat(f, x, y, fw, fh),
              lambda f, x, y, w, h: mix(dark, base, 0.35) if striped and y in (3, 6) else steps[2] if y < h - 3 else mix(base, pale, 0.4),
              lambda at, f: mix(dark, base, 0.2) if striped and at % 4 in (1, 2) or at > 13 and striped else mix(base, light, 0.3) if f == "up" else mix(base, dark, 0.15),
              pale, steps[1], mix(PINK, pale, 0.35), iris, paws=mix(pale, base, 0.15), ruff=ruff, tuft=dark if striped else steps[1],
              brow=[".d.d.", "....."] if striped else None)


def sphynx(name, skin, fold, warm, iris, patch=None):
    cat = Cat(name, 4, 5, 16, 5, 4, "large", 1, 1)
    fold = mix(fold, skin, 0.3)
    cat.mark = fold

    def patched(at, y):
        return patch and (2 <= at <= 6 and y < 3 or 11 <= at <= 14 and y < 4 or at == 7 and y == 1)

    def body(f, x, y, fw, fh):
        at = ahead(f, x, fw) if f in SIDES else fh - 1 - y if f == "up" else y
        if f in SIDES + ("up",) and patched(at, y if f in SIDES else 0):
            return patch
        if f in SIDES:
            # Folds behind the shoulder and before the thigh.
            if at in (2, 4) and y < 4 - at // 4 or at == 11 and y > 1:
                return fold
            return warm if y == fh - 1 or at in (3, 12) and y > 1 else skin
        return mix(warm, WHITE, 0.15) if f == "down" else fold if f == "up" and at in (1, 3) and 0 < x < 3 else skin

    def head(f, x, y, fw, fh):
        if patch and f == "up" and x > 2:
            return patch
        return fold if f == "up" and y == fh - 2 and 0 < x < 4 else skin

    cat.paint(body, head, lambda f, x, y, w, h: fold if y == h - 3 and f != "back" else skin if y < h - 3 else mix(skin, warm, 0.5),
              lambda at, f: mix(skin, fold, min(1, at / 18)), mix(skin, WHITE, 0.25), skin, warm, iris, nose=mix(warm, (150, 70, 70), 0.35),
              brow=[".ddd.", "....."])


def bengal(name, base, light, pale, dark, brown, iris, end):
    steps = tones(mix(base, brown, 0.45), base, light)
    coat = fur(steps, pale)
    cat = Cat(name, 4, 6, 16, 5, 4, "small", 1, 1)
    cat.mark = brown
    back = lambda f, x, y, fw, fh: dark if f == "up" and ROSETTE_BACK[y][x] == "d" else coat(f, x, y, fw, fh)
    cat.paint(pattern(ROSETTES, {"d": dark, "b": brown, "w": pale}, back),
              lambda f, x, y, fw, fh: dark if f == "up" and x in (1, 3) and y != 1 or f in SIDES and y == 2 and ahead(f, x, fw) in (1, 2, 4) else coat(f, x, y, fw, fh),
              lambda f, x, y, w, h: brown if y in (2, 5, 8) and (x + y) % 2 else steps[2] if y < h - 2 else mix(base, pale, 0.3),
              lambda at, f: dark if at % 4 == 2 else base, pale, steps[1], mix(PINK, pale, 0.3), iris, nose=mix(PINK, brown, 0.3),
              brow=[".d.d.", "....."], tail_end=end)


def scottish_fold(name, dark, base, light, pale, iris, mark=None, white=False):
    steps = tones(dark, base, light)
    coat = fur(steps, pale, 0.2)
    cat = Cat(name, 6, 7, 14, 6, 5, "folded", 2, 2)
    cat.mark = mark or dark
    body = lambda f, x, y, fw, fh: mix(pale, base, 0.25) if f == "front" and 0 < x < fw - 1 else coat(f, x, y, fw, fh)
    if mark:
        body = pattern([row[1:15] for row in TABBY[:5]], {"d": mark}, lambda f, x, y, fw, fh: mark if f == "up" and x in (2, 3) else coat(f, x, y, fw, fh))
    if white:
        body = lambda f, x, y, fw, fh: pale if f == "front" or f in SIDES and ahead(f, x, fw) < 2 + y % 2 else coat(f, x, y, fw, fh)
    muzzle = pale if mark or white else mix(pale, light, 0.2)
    cat.paint(body, lambda f, x, y, fw, fh: mark if mark and f == "up" and x in (1, 4) else coat(f, x, y, fw, fh),
              lambda f, x, y, w, h: mark if mark and y in (3, 6) else steps[2],
              lambda at, f: mark if mark and at % 4 == 2 else steps[2] if f == "up" else mix(base, dark, 0.3),
              muzzle, mix(base, dark, 0.65), dark, iris, nose=PINK if mark or white else mix(dark, PINK, 0.35),
              paws=pale if white else None, brow=[".d..d.", "......"] if mark else None, tail_end=pale if white else None)


def budgie(name, body, dark, face, bars, wing, tail, cheek, cere):
    s = Sheet(1, 32, even=True)
    s.box(0, 0, 3, 6, 3, lambda f, x, y, w, h: (dark if y % 2 else mix(bars, dark, 0.4)) if f == "back" and y < 4 else mix(body, dark, 0.2) if y == 5 or f == "down" else
          mix(body, (255, 255, 255), 0.22) if f == "front" and x == 1 and y < 4 else body)
    # Rows of dark feathers with a pale edge, and the colour of the body at the shoulder.
    s.box(12, 0, 1, 6, 3, lambda f, x, y, w, h: tail if y == 5 else body if y == 0 or f == "up" else wing if y % 2 or f in SIDES and ahead(f, x, w) == (y // 2) % 3 else bars)
    s.box(24, 0, 2, 6, 1, lambda f, x, y, w, h: mix(tail, body, 0.45) if y < 2 else tail)

    # On a white face the light pixel would not show.
    glint = (168, 180, 196) if min(face) > 215 else (250, 246, 236)

    def head(f, x, y, w, h):
        near = ahead(f, x, w) if f in SIDES else 9
        # One black pixel with a light one behind it. From the front only a shade: black there too would be sunglasses.
        if f in SIDES and y == 1 and near < 2:
            return PUPIL if near == 0 else glint
        if f in SIDES and y == 2 and near == 1:
            return cheek
        if f == "front":
            return mix(face, PUPIL, 0.36) if y == 1 and x != 1 else face
        if near == 2 or f == "back" or f == "up" and y == 0:
            return bars if y % 2 == 0 and f != "up" else wing
        return face if f != "down" else body
    s.box(0, 10, 3, 3, 3, head)
    s.box(12, 10, 1, 1, 1, lambda f, x, y, w, h: cere if f == "up" else (226, 188, 104))
    s.box(12, 13, 1, 2, 1, lambda *a: (170, 134, 132))
    s.save(name)
    s.save_asleep(name, PUPIL, glint)


def cockatiel(name, body, dark, light, wing, patch, face, cheek, crest, tail):
    s = Sheet(1, 32, even=True)
    s.box(0, 0, 3, 6, 3, lambda f, x, y, w, h: light if f == "front" and x == 1 and 0 < y < 5 else dark if y == 5 or f == "down" else body)
    # The white along the edge of the wing.
    s.box(12, 0, 1, 6, 3, lambda f, x, y, w, h: tail if y == 5 else patch if f in SIDES and ahead(f, x, w) == 0 and y > 0 or f == "front" and y > 0 else
          mix(wing, dark, 0.35 if y > 3 else 0))
    s.box(24, 0, 2, 8, 1, lambda f, x, y, w, h: mix(body, tail, 0.5) if y < 2 else tail)

    def head(f, x, y, w, h):
        near = ahead(f, x, w) if f in SIDES else 9
        if f in SIDES:
            if y == 1 and near < 2:
                return PUPIL if near == 0 else (250, 246, 236)
            if y == 2 and near == 1:
                return cheek
            return face if near < 2 else mix(face, body, 0.6)
        if f == "front" and y == 1 and x != 1:
            return mix(face, PUPIL, 0.36)
        return face if f in ("front", "up") else body
    s.box(0, 10, 3, 3, 3, head)
    s.box(12, 10, 1, 1, 1, lambda *a: (150, 140, 142))
    s.box(12, 13, 1, 2, 1, lambda *a: (142, 124, 124))
    # Two or three long feathers, one behind the other.
    shape = ["..#", ".##", "###", "##."]

    def feathers(f, x, y, w, h):
        near = ahead(f, x, w) if f in SIDES else 0 if f == "front" else 2
        there = y == 0 if f == "up" else f != "down" and shape[y][near] == "#"
        return (crest if y > 1 else mix(crest, body, 0.35)) if there else None
    s.box(20, 9, 1, 4, 3, feathers)
    s.save(name)
    s.save_asleep(name, PUPIL, (250, 246, 236))


def rabbit(name, dark, base, light, pale, lop, blaze=False, points=None, iris=(92, 62, 46)):
    s = Sheet(1, 64, even=True)
    steps = tones(dark, base, light)

    def body(f, x, y, fw, fh):
        if f == "down":
            return pale
        if f == "up":
            return steps[3] if (x * 3 + y * 2) % 7 < 2 else steps[2]
        if f in SIDES and blaze and ahead(f, x, fw) < 2 - (y % 2):
            return pale
        if f == "front":
            return pale if blaze or 2 < x < 5 else base
        edge = 4 if x % 3 else 3
        return steps[2] if y < edge else mix(base, dark, 0.35)

    def head(f, x, y, fw, fh):
        near = ahead(f, x, fw)
        if f == "front":
            if x in (1, 3) and y in (1, 2):
                return PUPIL if y == 2 else iris
            if y == 3 and x == 2:
                return (232, 160, 164)
            if points and y > 1:
                return points
            if y == 4 or y == 3 and x in (1, 3):
                return mix(pale, base, 0.25)
            return pale if blaze and x == 2 else base
        if f in SIDES:
            return mix(pale, base, 0.3) if y == 4 and near < 3 else steps[3] if (near + y * 2) % 5 == 0 else base
        return pale if f == "down" or blaze and f == "up" and x == 2 and y > 1 else base

    s.box(0, 0, 8, 6, 10, body)
    s.box(40, 16, 3, 3, 3, lambda f, x, y, w, h: pale if y > 0 or f == "down" else mix(pale, base, 0.4))
    s.box(0, 16, 5, 5, 5, head)
    ear = points or mix(base, dark, 0.45)
    pink = mix(PINK, pale, 0.45)
    if lop:
        s.box(36, 0, 1, 5, 3, lambda f, x, y, w, h: mix(ear, base, 0.6) if y < 2 else mix(ear, dark, 0.4) if y == 4 else ear)
    else:
        s.box(36, 0, 2, 5, 1, lambda f, x, y, w, h: pink if f == "front" and x == 0 and y > 1 else ear)
        s.box(44, 0, 3, 2, 1, lambda f, x, y, w, h: mix(ear, base, 0.6) if y == 0 else mix(ear, base, 0.25))
        s.box(20, 16, 7, 6, 3, lambda f, x, y, w, h: steps[3] if (x + y * 2) % 5 == 0 else
              mix(base, light, 0.3) if y < 4 else mix(base, pale, 0.5))
        lock = lambda x, y: (x * 2 + (y // 2) * 3) % 5

        def wool(f, x, y, w, h):
            tone = mix(base, light, 0.35)
            return light if lock(x, y) == 0 else mix(tone, dark, 0.14) if lock(x, y) == 2 or y == h - 1 and f != "up" else tone
        s.box(0, 32, 10, 8, 11, wool)
    s.box(52, 0, 2, 4, 2, lambda f, x, y, w, h: pale if blaze or f == "down" else mix(base, dark, 0.2) if not points else points)
    s.box(44, 6, 2, 1, 6, lambda f, x, y, w, h: pale if blaze else mix(base, dark, 0.3) if not points else points)
    s.save(name)
    s.save_asleep(name, PUPIL, iris)


def animals():
    maine_coon("maine_coon_brown", (66, 44, 32), (138, 98, 64), (174, 132, 90), (226, 206, 174), (214, 178, 62))
    maine_coon("maine_coon_silver", (72, 74, 80), (158, 160, 164), (196, 198, 200), (236, 236, 234), (134, 182, 92))
    maine_coon("maine_coon_red", (184, 96, 40), (222, 146, 74), (240, 178, 108), (246, 232, 208), (222, 170, 58))
    sphynx("sphynx_pink", (222, 176, 154), (192, 140, 122), (232, 158, 146), (120, 190, 214))
    sphynx("sphynx_gray", (142, 134, 140), (112, 104, 112), (176, 140, 144), (204, 190, 84))
    sphynx("sphynx_patched", (226, 190, 172), (196, 154, 140), (234, 166, 154), (126, 184, 98), (78, 70, 76))
    bengal("bengal_golden", (208, 148, 80), (226, 174, 108), (244, 226, 194), (62, 40, 30), (142, 86, 46), (108, 176, 88), (44, 30, 26))
    bengal("bengal_snow", (226, 212, 190), (240, 230, 214), (248, 244, 236), (124, 96, 78), (182, 150, 122), (112, 178, 222), (96, 72, 62))
    bengal("bengal_silver", (184, 184, 186), (208, 208, 208), (240, 240, 238), (44, 44, 50), (118, 118, 124), (126, 184, 96), (36, 36, 42))
    scottish_fold("scottish_fold_gray", (92, 100, 114), (134, 142, 156), (164, 172, 184), (190, 196, 206), (232, 164, 58))
    scottish_fold("scottish_fold_tabby", (120, 104, 92), (186, 170, 150), (212, 198, 180), (238, 230, 216), (226, 178, 66), mark=(112, 94, 82))
    scottish_fold("scottish_fold_cream", (204, 162, 116), (236, 204, 160), (248, 224, 188), WHITE, (214, 146, 62), white=True)
    budgie("budgie_green", (132, 218, 84), (62, 138, 44), (250, 226, 78), (70, 82, 46), (206, 206, 84), (38, 78, 118), (92, 92, 190), (86, 126, 206))
    budgie("budgie_blue", (120, 196, 242), (54, 120, 184), (240, 244, 244), (70, 82, 102), (206, 220, 230), (36, 62, 124), (98, 92, 192), (86, 126, 206))
    budgie("budgie_yellow", (255, 234, 108), (222, 180, 50), (252, 236, 130), (222, 184, 66), (252, 234, 128), (232, 226, 196), (244, 240, 226), (222, 160, 160))
    cockatiel("cockatiel_gray", (134, 134, 140), (96, 96, 104), (158, 158, 162), (118, 118, 126), (240, 240, 236), (246, 222, 96), (228, 122, 54), (240, 214, 92), (82, 82, 90))
    cockatiel("cockatiel_lutino", (255, 243, 184), (246, 226, 148), (255, 250, 214), (255, 240, 172), (255, 252, 228), (250, 228, 110), (232, 128, 60), (246, 214, 84), (238, 222, 166))
    rabbit("lop_rabbit_brown", (108, 72, 46), (164, 118, 78), (190, 146, 104), (232, 214, 190), True, blaze=True)
    rabbit("lop_rabbit_gray", (98, 98, 106), (146, 146, 152), (172, 172, 178), (206, 206, 208), True)
    rabbit("lop_rabbit_cream", (188, 142, 92), (230, 192, 142), (242, 212, 170), (248, 238, 220), True)
    rabbit("angora_rabbit_white", (208, 202, 200), (238, 234, 230), (252, 250, 248), (248, 246, 242), False, iris=(112, 74, 74))
    rabbit("angora_rabbit_gray", (126, 126, 134), (174, 174, 180), (204, 204, 208), (214, 214, 216), False)
    rabbit("angora_rabbit_fawn", (176, 128, 84), (220, 176, 128), (238, 204, 164), (244, 228, 204), False)


if __name__ == "__main__":
    animals()

"""Coats of the breeds that came later: Doberman, Pomeranian, Stabyhoun, husky, corgi, dachshund and greyhound.
Run from mods/wilds: python art/dogs.py. The measures are those in DogModel.java.

Faces are drawn by hand as letters, one per pixel; a letter means a colour of the coat's palette. The fur over them is
the wolf's: upright tufts two or three pixels long, in tones close together, a little darker towards the belly."""
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, mix

WHITE, BLACK, NOSE, PINK = (238, 234, 226), (43, 40, 45), (27, 23, 25), (196, 146, 136)
LEATHER, STRAP = (132, 88, 50), (84, 54, 32)
SIDES = ("left", "right")


def fur(colour, face, x, y, fh, seed, strength=1.0):
    """One of four close tones. Dark coats are broken up by lighter hairs, light ones by darker."""
    offset = int(chance(x, seed, 3) * 3)
    tuft = chance(x, (y + offset) // 3, seed, len(face) + ord(face[0]))
    dark = sum(colour) < 240
    step = (0.09 if tuft > 0.8 else 0.04 if tuft > 0.52 else 0) if dark else (0.03 if tuft > 0.75 else 0)
    shade = (0.13 if tuft < 0.14 else 0.07 if tuft < 0.42 else 0) if not dark else (0.12 if tuft < 0.2 else 0)
    if face in ("left", "right", "back", "front") and fh > 3:
        shade += 0.07 * (y / (fh - 1)) ** 2
    if face == "down":
        shade += 0.06
    colour = mix(colour, (255, 244, 228), step * strength)
    return mix(colour, (30, 24, 34), shade * strength)


class Dog:
    """One breed: its measures, its face in letters, and which letter goes where on the body."""

    def __init__(self, legs, chest, hips, neck, head, muzzle, ear, tail, front, side, top, snout, tip=None, fringe=None, leg=2, tuck=0):
        self.__dict__.update(locals())

    def paws(self, sheet, v, high, pal, legs):
        """The lowest two rows in one tone all round: paws, without a hint of toes."""
        def flat(f, x, y, w, h):
            letter = legs("left", 0, h - 1, w, h, 0)
            return pal[letter] if f == "down" or f != "up" and h - y <= 2 else None
        sheet.box(58, v, self.leg, high, self.leg, flat)

    def paint(self, name, seed, palette, body, legs, ears, tail, strength=1.0):
        s = Sheet(seed, 128, even=True)
        pal = dict(W=WHITE, N=NOSE, K=PUPIL, E=EYE_LIGHT, P=PINK, **{k: v for k, v in palette.items() if k not in "WNKEP"})
        pal.update({k: v for k, v in palette.items() if k in "WNKEP"})

        def hair(part, choose, much=1.0):
            def draw(f, x, y, fw, fh):
                letter = choose(f, x, y, fw, fh)
                if letter is None:
                    return None
                return pal[letter] if letter in "NKE" else fur(pal[letter], f, x, y, fh, seed * 7 + part, strength * much)
            return draw

        def ragged(x, part=0):
            """Where two colours meet, they meet in tufts."""
            return int(chance(x, seed, part, 11) * 2.6) - 1

        def skull(f, x, y, fw, fh):
            if f == "front":
                return self.front[y][x]
            if f in SIDES:
                return self.side[y][min(ahead(f, x, fw), len(self.side[y]) - 1)]
            if f == "up":
                return self.top[fh - 1 - y][x]
            return self.side[-1][0] if f == "down" else self.side[min(y, len(self.side) - 1)][-1]

        def snout(f, x, y, fw, fh):
            front, along, bridge = self.snout
            if f == "front":
                return front[y][x]
            if f in SIDES:
                return along[y][min(ahead(f, x, fw), len(along[y]) - 1)]
            if f == "up":
                return bridge[fh - 1 - y][x]
            return along[-1][0]

        def rump(f, x, y, w, h, r):
            # The front of it lies against the chest. If a sliver shows, it is a sliver of the back.
            return body("hips", *(("up", x, h - 1, w, h, 0) if f == "front" else (f, x, y, w, h, r)))

        def where(part, choose):
            return hair(part, lambda f, x, y, w, h: choose(f, x, y, w, h, ragged(x, part)), 1)

        s.box(0, 0, *self.chest, where(1, lambda f, x, y, w, h, r: body("chest", f, x, y, w, h, r)))
        s.box(36, 0, *self.hips, where(2, rump))
        s.box(70, 0, *self.neck, where(3, lambda f, x, y, w, h, r: body("neck", f, x, y, w, h, r)))
        s.box(0, 18, *self.head, hair(4, skull, 0.6))
        s.box(28, 18, *self.muzzle, hair(5, snout, 0.35))
        s.box(48, 18, *self.ear, hair(6, ears, 0.6))
        s.box(100, 0, *self.tail, where(7, lambda f, x, y, w, h, r: tail("tail", f, x, y, w, h, r)))
        if self.tip:
            s.box(100, 22, *self.tip, where(8, lambda f, x, y, w, h, r: tail("tip", f, x, y, w, h, r)))
        if self.fringe:
            s.box(72, 22, *self.fringe, where(9, lambda f, x, y, w, h, r: tail("fringe", f, x, y, w, h, r)))
        s.box(100, 18, 2, 1, 2, lambda *a: (222, 112, 120))
        s.box(58, 18, self.leg, self.legs, self.leg, where(10, legs))

        if self.tuck:
            s.box(58, 40, self.leg, self.legs + self.tuck, self.leg, where(10, legs))

        self.paws(s, 18, self.legs, pal, legs)
        if self.tuck:
            self.paws(s, 40, self.legs + self.tuck, pal, legs)

        def bag(f, x, y, fw, fh):
            if f == "up" or y == 1:
                return STRAP
            if f in SIDES and x == fw // 2 and y in (2, 3):
                return 214, 178, 86
            return mix(LEATHER, STRAP, 0.5 if x in (0, fw - 1) or y == fh - 1 else 0)

        s.box(0, 34, 3, 6, 7, bag)
        s.box(24, 34, self.chest[0] + 1, 1, 5, lambda f, x, y, w, h: STRAP if y % 4 == 0 else LEATHER)
        s.save(name)
        s.save_asleep(name, pal["K"], pal["E"])


def upright(outside, inside="P"):
    """Pricked ears: pink in the middle, a rim of fur."""
    def paint(f, x, y, fw, fh):
        return inside if f == "front" and y == fh - 1 and x == fw // 2 or f == "front" and fh > 2 and y == fh - 2 and x == fw // 2 else outside
    return paint


def hanging(colour):
    return lambda f, x, y, fw, fh: colour


def plain(colour, end=None, ends=1):
    """A tail of one colour, with a tip of another."""
    def paint(part, f, x, y, w, h, r):
        last = f == "back" or f in SIDES and ahead(f, x, w) >= w - ends or f in ("up", "down") and y < ends
        return end if end and last and part in ("tip", "tail") else colour
    return paint


def stocking(colour, sock, high):
    """Legs with the lower part in another colour; high counts pixels from the ground."""
    return lambda f, x, y, w, h, r: sock if f == "down" or f != "up" and h - y <= high else colour


# ---- Doberman: black and tan, brown and tan, blue and tan ----

DOBERMAN = Dog(legs=9, tuck=2, chest=(7, 8, 6), hips=(5, 6, 8), neck=(4, 5, 4), head=(5, 5, 5), muzzle=(3, 3, 4), ear=(2, 3, 1), tail=(1, 1, 6),
               front=("BTBTB", "EKBKE", "TTBTT", "TTBTT", "TTBTT"),
               side=("BBBBB", "BBBBB", "BBBBB", "TTBBB", "TTTBB"),
               top=("BBBBB",) * 5,
               snout=(("BNB", "TTT", "TTT"), ("BBBB", "TTTT", "TTTT"), ("BNB", "BBB", "BBB", "BBB")))


def doberman():
    def body(part, f, x, y, w, h, r):
        if part == "chest" and f == "front":
            return "T" if h - 4 <= y <= h - 2 and x not in (2, 3, 4) else "B"
        if part == "neck":
            return "T" if f == "front" and y < 1 + (x % 2) else "B"
        if part == "hips" and f == "back":
            return "T" if y > h - 3 and 0 < x < w - 1 else "B"
        return "B"

    for i, (name, coat, tan) in enumerate((("black", (42, 38, 42), (166, 98, 52)), ("brown", (92, 56, 42), (184, 118, 70)), ("blue", (94, 98, 112), (178, 124, 84)))):
        DOBERMAN.paint(f"doberman_{name}", 11 + i, dict(B=coat, T=tan, P=mix(coat, PINK, 0.5)), body, stocking("B", "T", 5), upright("B"), plain("B"), 0.8)


# ---- Pomeranian: orange, cream, black, white ----

POMERANIAN = Dog(legs=3, chest=(7, 7, 5), hips=(6, 6, 4), neck=(5, 2, 4), head=(6, 5, 4), muzzle=(2, 2, 2), ear=(2, 1, 1), tail=(3, 3, 3), tip=(4, 3, 4),
                 front=("BBBBBB", "BBBBBB", "BKBBKB", "LBLLBL", "LLLLLL"),
                 side=("BBBB", "BBBB", "BBBB", "LBBB", "LLLB"),
                 top=("BBBBBB",) * 4,
                 snout=(("NN", "LL"), ("LL", "LL"), ("NN", "BB")))


def pomeranian():
    def body(part, f, x, y, w, h, r):
        if part == "neck":
            return "L" if f == "front" else "R" if f in SIDES and ahead(f, x, w) < 2 else "B"
        if f == "down" or f == "front":
            return "L" if f == "down" or y > 1 + r else "R"
        if f in SIDES + ("back",):
            return "L" if y >= h - 1 - (r > 0) else "B" if part == "hips" or ahead(f, x, w) > 1 else "R"
        return "B"

    for i, (name, coat, ruff, light) in enumerate((
            ("orange", (206, 122, 56), (220, 146, 80), (240, 198, 142)), ("cream", (226, 200, 158), (234, 214, 178), (244, 232, 208)),
            ("black", (44, 41, 46), (52, 48, 53), (62, 56, 60)), ("white", (238, 235, 228), (242, 240, 234), (246, 244, 239)))):
        breed = POMERANIAN
        if name == "black":
            # Dark eyes in dark fur need the wolf's white beside them, and marks of tan above and below.
            breed = Dog(**{**{k: v for k, v in POMERANIAN.__dict__.items() if k != "self"}, "front": ("BBBBBB", "BTBBTB", "EKTTKE", "BTTTTB", "LTTTTL"), "snout": (("NN", "TT"), ("TT", "TT"), ("NN", "BB"))})
        breed.paint(f"pomeranian_{name}", 21 + i, dict(B=coat, R=ruff, L=light, T=(150, 98, 62), E=(206, 186, 160) if name == "black" else EYE_LIGHT), body, stocking("B", "L", 1), upright("B", "B"),
                         plain("R", "L", 2), 1.25)


# ---- Stabyhoun: black or brown with white and roan ----

STABYHOUN = Dog(legs=8, chest=(8, 7, 6), hips=(7, 6, 8), neck=(5, 4, 4), head=(6, 6, 4), muzzle=(3, 3, 4), ear=(1, 4, 3), tail=(2, 2, 9), fringe=(1, 2, 6),
                front=("BBWWBB", "BBWWBB", "EKWWKE", "BBWWBB", "BBWWBB", "BBWWBB"),
                side=("BBBB", "BBBB", "BBBB", "BBBB", "BBBB", "BBBB"),
                top=("BBWWBB", "BBWWBB", "BBBBBB", "BBBBBB"),
                snout=(("WNW", "WWW", "WWW"), ("WWWW", "WWWW", "WWWW"), ("WNW", "WWW", "WWW", "WWW")))


def stabyhoun():
    # A large patch on each side of the body, white between them, and ticks of the coat's colour in the white.
    def body(part, f, x, y, w, h, r):
        tick = "R" if chance(x, y, len(f), len(part), 5) > 0.82 else "W"
        if part == "neck":
            return "W" if f == "front" or f in SIDES and y > h - 2 else "B"
        if f == "down" or f == "front":
            return tick if part == "chest" and y > 1 else "W"
        if f == "back":
            return "B" if y < 4 + r else tick
        # From the front backwards: a blanket on the shoulders, white, and a second one over the rump.
        along = ahead(f, x, w) if f in SIDES else h - 1 - y
        covered = 0 < along < 5 if part == "chest" else along > 1 + (f in SIDES and y % 2)
        return "B" if covered and (f == "up" or y < 4 + r) else "W" if f == "up" else tick

    def tail(part, f, x, y, w, h, r):
        if part == "fringe":
            far = ahead(f, x, w) if f in SIDES else 2
            if y == h - 1 and (f not in SIDES or (far * 3 + 1) % 4 == 0 or far == 0):
                return None
            return "W" if far > 2 else "B"
        return plain("B", "W", 4)(part, f, x, y, w, h, r)

    legs = lambda f, x, y, w, h, r: "R" if f not in ("up", "down") and chance(x, y, len(f), 9) > 0.86 and y < h - 1 else "W"
    for i, (name, coat, roan) in enumerate((("black", (42, 39, 44), (148, 146, 150)), ("brown", (104, 62, 42), (184, 152, 130)), ("orange", (178, 108, 56), (216, 182, 146)))):
        STABYHOUN.paint(f"stabyhoun_{name}", 31 + i, dict(B=coat, R=roan), body, legs, hanging("B"), tail)


# ---- Husky: grey, black, red, and white with blue eyes ----

HUSKY = Dog(legs=8, chest=(8, 7, 6), hips=(6, 6, 8), neck=(6, 4, 4), head=(6, 6, 4), muzzle=(3, 3, 3), ear=(2, 2, 1), tail=(3, 3, 4), tip=(3, 3, 5),
            front=("BBBBBB", "BWBBWB", "EKBBKE", "WWBBWW", "WWWWWW", "WWWWWW"),
            side=("BBBB", "BBBB", "WBBB", "WWBB", "WWWB", "WWWW"),
            top=("BBBBBB",) * 4,
            snout=(("WNW", "WWW", "WWW"), ("WWW", "WWW", "WWW"), ("WNW", "WBW", "WBW")))


def husky():
    def body(part, f, x, y, w, h, r):
        if part == "neck":
            return "W" if f == "front" or f in SIDES and y > h - 3 + r else "B"
        if f == "front" or f == "down":
            return "W"
        if f in SIDES:
            low = y - (3 if part == "chest" else 2) - r
            return "B" if low < 0 else "S" if low < 1 + (part == "hips") else "W"
        return "S" if f == "back" and y > 2 + r else "B"

    def tail(part, f, x, y, w, h, r):
        # The far half lies upside down over the back, so its underside is what shows.
        return "W" if f == "down" and part == "tail" or f in ("up", "back") and part == "tip" else "B" if part == "tail" or f in SIDES and y > 0 else "S"

    for i, (name, coat, middle, eye) in enumerate((
            ("grey", (110, 112, 120), (158, 160, 166), PUPIL), ("black", (52, 52, 60), (112, 112, 120), (74, 146, 206)),
            ("red", (158, 92, 58), (200, 146, 108), PUPIL), ("white", (232, 231, 228), (236, 235, 231), PUPIL))):
        HUSKY.paint(f"husky_{name}", 41 + i, dict(B=coat, S=middle, K=eye), body, stocking("W" if name == "white" else "S", "W", 6), upright("B"), tail)


# ---- Corgi: red, sable, three colours ----

CORGI = Dog(legs=4, chest=(7, 6, 6), hips=(6, 6, 8), neck=(5, 4, 4), head=(6, 5, 4), muzzle=(3, 2, 3), ear=(2, 3, 1), tail=(3, 3, 2),
            front=("FFWWFF", "FFWWFF", "EKWWKE", "FWWWWF", "FWWWWF"),
            side=("FFFF", "FFFF", "FFFF", "FFFF", "WWFF"),
            top=("FFWWFF", "FFFFFF", "FFFFFF", "FFFFFF"),
            snout=(("WNW", "WWW"), ("WWW", "WWW"), ("WNW", "WWW", "WWW")))


def corgi():
    def body(part, f, x, y, w, h, r):
        if part == "neck":
            return "W" if f != "up" and (f == "front" or y > 0) else "B"
        if f == "front" or f == "down":
            return "W"
        if part == "chest" and f in SIDES and ahead(f, x, w) < 2 + (y % 2):
            return "W"
        if f == "back":
            return "W" if y > 2 and 0 < x < w - 1 else "F"
        if f in SIDES:
            return "W" if y == h - 1 else "F" if y > 2 + r else "B"
        return "B"

    for i, (name, back, face) in enumerate((("red", (204, 126, 62), (206, 130, 68)), ("sable", (128, 84, 54), (186, 118, 66)), ("tricolour", (46, 42, 46), (178, 106, 56)))):
        CORGI.paint(f"corgi_{name}", 51 + i, dict(B=back, F=face), body, stocking("F", "W", 2), upright("F"), plain("B", "W", 1))


# ---- Dachshund: red, black and tan, chocolate and tan, cream ----

DACHSHUND = Dog(legs=3, chest=(5, 5, 6), hips=(5, 5, 10), neck=(3, 4, 3), head=(4, 4, 4), muzzle=(2, 2, 4), ear=(1, 4, 2), tail=(1, 1, 6),
                front=("BBBB", "KBBK", "BBBB", "TTTT"),
                side=("BBBB", "EBBB", "BBBB", "TTBB"),
                top=("BBBB",) * 4,
                snout=(("NN", "TT"), ("BBBB", "TTTT"), ("NN", "BB", "BB", "BB")))


def dachshund():
    def body(part, f, x, y, w, h, r):
        if f == "front":
            return "T" if part == "chest" and h - 3 <= y and x != 2 or part == "neck" and y < 1 else "B"
        if f == "down" or f in SIDES and y == h - 1 and part != "neck":
            return "T" if f == "down" else "S"
        return "T" if part == "hips" and f == "back" and y > h - 3 and 0 < x < w - 1 else "B"

    for i, (name, coat, tan) in enumerate((("red", (168, 90, 50), (190, 116, 70)), ("black_tan", (44, 39, 42), (172, 104, 56)),
                                           ("chocolate", (88, 54, 42), (180, 118, 74)), ("cream", (214, 178, 124), (230, 204, 160)))):
        DACHSHUND.paint(f"dachshund_{name}", 61 + i, dict(B=coat, T=tan, S=mix(coat, tan, 0.35), D=mix(coat, NOSE, 0.18)), body, stocking("B", "T", 2), hanging("D"), plain("B"), 0.8)


# ---- Greyhound: fawn, brindle, blue, white with patches ----

GREYHOUND = Dog(legs=10, tuck=3, chest=(6, 8, 7), hips=(5, 5, 8), neck=(3, 5, 3), head=(4, 4, 4), muzzle=(2, 2, 5), ear=(1, 2, 2), tail=(1, 1, 6), tip=(1, 1, 4),
                front=("BBBB", "KBBK", "BBBB", "BBBB"),
                side=("BBBB", "EBBB", "BBBB", "LLBB"),
                top=("BBBB",) * 4,
                snout=(("NN", "MM"), ("BBBBB", "MMMMM"), ("NN", "BB", "BB", "BB", "BB")))


def greyhound():
    def coat_of(name):
        def body(part, f, x, y, w, h, r):
            if f == "front" and part == "chest":
                return "L" if 0 < x < w - 1 and y > 1 else "B"
            if f == "down":
                return "L"
            if name == "brindle" and f != "front":
                along = ahead(f, x, w) if f in SIDES else y
                return "D" if (along + (y // 2 if f in SIDES else 0)) % 3 == 0 and chance(along, y, len(part)) > 0.25 else "B"
            if name == "patched":
                along = ahead(f, x, w) if f in SIDES else h - 1 - y
                if part == "chest":
                    return "Q" if 1 < along < 6 and (f == "up" or y < 4 + r) else "B"
                return "Q" if part == "hips" and along > 3 and (f == "up" or y < 3 + r) else "B"
            return "S" if f in SIDES and y > h * 0.6 + r else "B"
        return body

    for i, (name, coat, light, muzzle) in enumerate((
            ("fawn", (204, 158, 106), (234, 210, 172), (74, 56, 50)), ("brindle", (150, 104, 66), (206, 172, 132), (62, 48, 44)),
            ("blue", (112, 116, 128), (176, 178, 184), (92, 94, 106)), ("patched", WHITE, WHITE, WHITE))):
        pal = dict(B=coat, L=light, M=muzzle, S=mix(coat, light, 0.4), D=mix(coat, NOSE, 0.45), Q=(184, 132, 82))
        breed = GREYHOUND
        if name == "patched":
            breed = Dog(**{**{k: v for k, v in GREYHOUND.__dict__.items() if k != "self"}, "front": ("QBBQ", "KBBK", "QBBQ", "BBBB"),
                           "side": ("QQQQ", "EQQQ", "QQQQ", "BBQQ"), "top": ("QBBQ", "QQQQ", "QQQQ", "QQQQ")})
        breed.paint(f"greyhound_{name}", 71 + i, pal, coat_of(name), stocking("B", "L", 2), hanging("Q" if name == "patched" else "D" if name != "brindle" else "B"), plain("B"), 0.8)


if __name__ == "__main__":
    for breed in (doberman, pomeranian, stabyhoun, husky, corgi, dachshund, greyhound):
        breed()

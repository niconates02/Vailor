"""Textures of the manta ray, whale shark, jellyfish, octopus and the two deep squids. Run from mods/wilds: python art/open_sea.py"""
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, mix, tones

BLACK, WHITE = (16, 18, 24), (255, 255, 255)
SIDES = ("left", "right")


def soft(a, b, seed, size=4):
    """Rolling patches from -1 to 1, several pixels wide, without hard edges."""
    a, b = a / size + 40, b / size + 40
    i, j = int(a), int(b)
    s, t = a - i, b - j
    s, t = s * s * (3 - 2 * s), t * t * (3 - 2 * t)
    near = chance(i, j, seed) * (1 - s) + chance(i + 1, j, seed) * s
    far = chance(i, j + 1, seed) * (1 - s) + chance(i + 1, j + 1, seed) * s
    return (near * (1 - t) + far * t) * 2 - 1


def step(shades, at):
    return shades[max(0, min(len(shades) - 1, round(at)))]


def upright(shades, hanging=False):
    """A solid fin that stands or hangs: lighter in front, darker behind and at its end."""
    def paint(face, x, y, fw, fh):
        out = fh - 1 - y if hanging else y
        if face in SIDES:
            behind = ahead(face, x, fw)
            at = 3 - 2.2 * behind / (fw - 1) - (1.2 if out < 2 else 0) + 0.6 * soft(behind, y, 5, 3)
            return step(shades, at)
        return shades[3] if face == "front" else shades[0]
    return paint


def cropped(sheet, width, height):
    sheet.img = sheet.img.crop((0, 0, width, height))
    return sheet


def manta(name, back, belly, patch, spot, blaze, seed):
    """patch colours the shoulders. blaze: the whole belly is white, not only its middle."""
    shades = tones(*back)

    def top(out, behind, rim):
        """Seen from above: out from the middle line, behind the front of the body."""
        at = 2.3 + 1.9 * soft(out, behind, seed, 6) - 1.2 * rim
        if not blaze:  # the light of the sky along its spine
            at += 1.1 - 0.35 * out if out < 5 else 0
        # Two pale hooks that run from the shoulders out and back.
        if patch:
            edge = min(behind - (1.5 + out * 0.22), 8.5 - abs(out - 9) * 0.45 - behind, out - 3) + 0.5 * soft(out, behind, seed + 1, 3)
            if edge > 1:
                return patch
            if edge > 0:
                return mix(patch, shades[2], 0.5)
        return step(shades, at)

    def under(out, behind, rim):
        depth = (37 if blaze else 8) - out + 1.4 * soft(out, behind, seed + 2, 4) - (3 if rim else 0)
        if depth < 0:
            return step(shades, 1.1 + 1.6 * soft(out, behind, seed + 5, 6))
        if depth < 1.5:
            return mix(belly, shades[1], 0.5)
        # A few blots, two pixels wide.
        if any((out - a) ** 2 + (behind - b) ** 2 < size for a, b, size in ((3, 10.5, 0.9), (5, 14.5, 0.9), (10.5, 12.5, 0.9))):
            return spot
        return belly if soft(out, behind, seed + 4, 5) > -0.35 else mix(belly, shades[2], 0.12)

    def slab(start_out, start_behind, middle=False):
        def paint(face, x, y, fw, fh):
            out = abs(x + 0.5 - fw / 2) if middle else start_out + x
            if face == "up":
                rim = 0 if middle else max(0, 1 - y / 2)
                return top(out, start_behind + fh - 1 - y, rim)
            if face == "down":
                return under(out, start_behind + fh - 1 - y, y < 2 and not middle)
            if face in SIDES:
                return mix(belly, shades[2], 0.5) if y == fh - 1 and blaze and middle else shades[1] if y >= fh / 2 else shades[2]
            return shades[2] if face == "front" and y == 0 else shades[1]
        return paint

    def head(face, x, y, fw, fh):
        if face == "front":
            edge = min(x, fw - 1 - x)
            if y == 0 or edge < 2:
                return shades[3] if y == 0 else shades[2]
            return mix(belly, shades[2], 0.25) if y == fh - 1 else BLACK if y == 1 else mix(BLACK, shades[1], 0.5)
        if face in SIDES:
            a = ahead(face, x, fw)
            if y == 1 and a in (1, 2):
                return PUPIL if a == 1 else EYE_LIGHT
            return mix(belly, shades[2], 0.4) if y == fh - 1 and blaze else shades[2] if y else shades[3]
        if face == "down":
            return belly if blaze or 3 < x < fw - 4 else shades[1]
        return step(shades, 2.4 + soft(x, y, seed, 4))

    def lobe(face, x, y, fw, fh):
        # Pale on the inside, as if one could see the roll of skin.
        if face == "right":
            return mix(belly, shades[2], 0.2 if y else 0.5)
        if face == "front":
            return shades[1]
        return step(shades, 2.4 - y * 0.6 + 0.5 * soft(x, y, seed, 3)) if face == "left" else shades[1] if face == "down" else shades[2]

    def rear(face, x, y, fw, fh):
        if face == "down":
            return belly if blaze else shades[1]
        return step(shades, (2.4 if face == "up" else 2 - 0.6 * y) + 0.7 * soft(x, y, seed, 4))

    s = Sheet(seed, 128, even=True)
    s.box(0, 0, 16, 5, 20, slab(0, 0, True))
    s.box(72, 0, 14, 4, 4, head)
    s.box(0, 25, 16, 2, 17, slab(7, 1))
    s.box(0, 44, 11, 1, 9, slab(23, 3))
    s.box(42, 44, 8, 1, 5, slab(34, 5))
    s.box(72, 8, 2, 3, 7, lobe)
    s.box(72, 18, 6, 3, 7, rear)
    s.box(66, 28, 1, 1, 22, lambda f, x, y, w, h: shades[1] if f == "down" or (x + y) // 5 % 2 else shades[2])
    cropped(s, 128, 64).save(name)


def whale_shark():
    blue, belly = (76, 103, 128), (216, 222, 220)
    shades = tones((54, 76, 98), blue, (100, 128, 150))
    dot, line = (190, 209, 214), 0.13
    seed = 77

    def spotted(l, m, long, wide, key, fade=None, bare=lambda l, m: False, gap=5):
        """Whether a pale spot covers this pixel: l along the animal, m across. Rows are loose, sizes differ, and every
        spot lies whole within the face. fade is the row where they have run out; bare names places without any."""
        for i in range(l // gap - 1, l // gap + 1):
            for j in range(m // 4 - 1, m // 4 + 1):
                if i < 0 or j < 0:
                    continue
                size = 2 if chance(i, j, key, 1) > 0.76 else 1
                a = i * gap + 1 + j % 2 * 2 + int(chance(i, j, key, 2) * 2)
                b = j * 4 + 1 + int(chance(i, j, key, 3) * 2)
                if a + size > long - 1 or b + size > wide - 1 or fade and chance(i, j, key, 4) < (b / fade) ** 2 - 0.05:
                    continue
                if any(bare(a + s, b + t) for s in range(size) for t in range(size)):
                    continue
                if a <= l < a + size and b <= m < b + size:
                    return True
        return False

    def hide(start, top, bare_top=lambda l, m: False, bare_side=lambda l, m: False):
        """start: pixels behind the snout. top: height of the upper edge below the highest point of its back."""
        def paint(face, x, y, fw, fh):
            if face == "down":
                return belly if soft(x, y, seed, 5) > -0.4 else mix(belly, blue, 0.12)
            if face == "up":
                l, a = fh - 1 - y, start + fh - 1 - y
                if spotted(l, x, fh, fw, seed + start, bare=bare_top):
                    return dot
                colour = step(shades, 3 + 0.9 * soft(a, x, seed, 5))
                return mix(colour, dot, line) if a % 5 == 3 else colour
            l = ahead(face, x, fw) if face in SIDES else x
            a = start + l
            down = top + y
            edge = down - 12 + 1.3 * soft(a, 3, seed + 1, 4)
            if edge > 1:
                return belly
            if edge > 0:
                return mix(belly, blue, 0.45)
            if spotted(l, y, fw, 12 - top, seed + start + len(face), 12 - top, bare_side):
                return dot
            colour = step(shades, 3 - 1.9 * down / 12 + 0.9 * soft(a, down, seed, 5))
            return mix(colour, dot, line) if a % 5 == 3 and edge < -2 else colour
        return paint

    def chest(face, x, y, fw, fh):
        if face in SIDES and ahead(face, x, fw) in (2, 5, 8, 11) and 4 <= y <= 11:
            return mix(shades[0], BLACK, 0.45)
        return hide(18, 0, bare_side=lambda l, m: l < 13 and m > 2)(face, x, y, fw, fh)

    def head(face, x, y, fw, fh):
        if face == "front":
            if y == fh - 1:
                return mix(shades[0], BLACK, 0.5)
            return step(shades, 3.2 - 0.3 * y + 1.1 * soft(x, y, seed, 5))
        if face == "down":
            return mix((74, 62, 72), BLACK, 0.2)
        if face == "up":  # closer together than on the back
            a = fh - 1 - y
            return dot if spotted(a, x, fh - 1, fw, seed + 9, gap=4) else step(shades, 2.6 + 0.9 * soft(a, x, seed, 5))
        a = ahead(face, x, fw)
        if face in SIDES:
            if a in (3, 4) and y in (3, 4):
                return EYE_LIGHT if a == 4 and y == 3 else PUPIL
            # A paler ring, so that the small eye shows from afar.
            if 2 <= a <= 5 and 2 <= y <= 5 and not (a in (2, 5) and y in (2, 5)):
                return mix(blue, belly, 0.55)
        if y == fh - 1:
            return mix(belly, blue, 0.45)
        if face in SIDES and spotted(a, y, fw - 1, fh - 1, seed + len(face), fh, lambda l, m: l < 7):
            return dot
        return step(shades, 3 - 0.3 * y + 0.8 * soft(a, y, seed, 5))

    def jaw(face, x, y, fw, fh):
        if face == "up":
            return (150, 104, 112) if 1 < x < fw - 2 and y < fh - 2 else mix(belly, (150, 104, 112), 0.3)
        return mix(belly, blue, 0.3) if y == 0 and face != "down" else belly

    def paddle(face, x, y, fw, fh):
        if face == "down":
            return mix(belly, blue, 0.1) if x < fw - 3 else mix(belly, blue, 0.5)
        if face != "up":
            return shades[1] if y == 0 else mix(belly, blue, 0.5)
        front = fh - 1 - y
        if x % 5 == 2 and front in (3, 6) and x < fw - 3:
            return dot
        return step(shades, 2.8 - 1.6 * front / fh - (0.8 if x > fw - 3 else 0) + 0.7 * soft(x, y, seed, 4))

    s = Sheet(seed, 256, even=True)
    s.box(0, 0, 26, 18, 26, chest)
    s.box(104, 0, 22, 15, 22, hide(44, 1, lambda l, m: 9 <= m <= 12 and 3 < l < 19))
    s.box(192, 0, 7, 7, 14, hide(90, 6, lambda l, m: l < 3 or l > 7, lambda l, m: l < 3 or l > 10))
    s.box(0, 44, 24, 8, 19, head)
    s.box(86, 44, 23, 4, 18, jaw)
    s.box(168, 44, 14, 11, 24, hide(66, 3, lambda l, m: l < 3 or l > 20, lambda l, m: l < 3 or l > 20))
    s.box(0, 72, 20, 2, 10, paddle)
    s.box(62, 72, 2, 12, 10, upright(shades))
    s.box(88, 72, 2, 22, 9, upright(shades))
    s.box(112, 72, 2, 12, 7, upright(shades, True))
    cropped(s, 256, 128).save("whale_shark")


def jellyfish(name, dark, base, light, heart, seed):
    """heart colours what shows through the bell. Clear parts are partly see-through; without that they are simply solid."""
    shades = tones(dark, base, light)
    clear = {}

    def see(sheet, u, v, w, h, d, paint, alpha):
        sheet.box(u, v, w, h, d, paint)
        for y in range(v, v + d + h):
            for x in range(u, u + 2 * (w + d)):
                if (x, y) in sheet.colours and sheet.taken[(x, y)] == (u, v, w, h, d):
                    clear[(x, y)] = alpha(y - v - d)

    def bell(face, x, y, fw, fh):
        out = max(abs(x + 0.5 - fw / 2), abs(y + 0.5 - fh / 2)) if face in ("up", "down") else abs(x + 0.5 - fw / 2)
        if face == "down":
            return shades[0] if out > 3 else heart
        if face == "up":
            return step(shades, 4 - 0.4 * max(0, out - 2.5) + 0.7 * soft(x, y, seed, 3))
        return step(shades, 4.2 - 0.52 * y - 0.12 * out + 0.4 * soft(x, y, seed, 3))

    def cap(face, x, y, fw, fh):
        if face == "up":
            # Four round spots show through the middle, as in a moon jelly.
            if x in (1, 2, 5, 6) and y in (1, 2, 5, 6):
                return mix(heart, shades[4], 0.2 if x in (2, 5) and y in (2, 5) else 0.42)
            return step(shades, 4.2 - 0.35 * (abs(x + 0.5 - fw / 2) + abs(y + 0.5 - fh / 2) > 5) + 0.6 * soft(x, y, seed, 3))
        return shades[3] if 1 < x < fw - 2 or face == "down" else mix(shades[3], shades[2], 0.5)

    def rim(face, x, y, fw, fh):
        if face in ("up", "down"):
            return shades[3] if face == "up" else shades[1]
        # Each side has a paler hem that waves a little.
        return shades[4] if y == fh - 1 or y == 1 and x % 4 == 2 else shades[3] if y else shades[2]

    s = Sheet(seed, 64, even=True)
    see(s, 0, 0, 10, 6, 10, bell, lambda y: 255)
    see(s, 0, 16, 12, 3, 12, rim, lambda y: 120)
    see(s, 40, 0, 1, 5, 1, lambda f, x, y, w, h: step(shades, 1.2 + y * 0.3), lambda y: 255)
    see(s, 52, 0, 1, 8, 1, lambda f, x, y, w, h: step(shades, 2.4 + y * 0.25), lambda y: 250 - 14 * max(0, y))
    see(s, 0, 32, 8, 1, 8, cap, lambda y: 255)
    see(s, 44, 0, 2, 7, 2, lambda f, x, y, w, h: mix(step(shades, 3.6 - (y + x) // 2 % 2), heart, max(0, 0.55 - y * 0.1)), lambda y: 255)
    for at, alpha in clear.items():
        s.img.putpixel(at, s.img.getpixel(at)[:3] + (alpha,))
    s.save(name)

    # What shines at night: the bell in its own colour, clearer where it shines more. Its colours are never dark,
    # so it can be laid over the bell or added to it.
    g = Sheet(seed, 64, even=True)
    glow = {}

    def shine(face, x, y, fw, fh):
        top = fw == 8  # the small box on the bell; the spots are there
        if face == "down":
            strength, colour = 0.4, heart
        elif face == "up":
            spot = top and x in (1, 2, 5, 6) and y in (1, 2, 5, 6)
            strength = 0.75 if spot else 0.55 - 0.07 * ((x + 0.5 - fw / 2) ** 2 + (y + 0.5 - fh / 2) ** 2) ** 0.5
            colour = mix(heart, light, 0.3) if spot else base
        else:
            strength, colour = (0.3 if top else 0.2 + 0.08 * y) - 0.02 * abs(x + 0.5 - fw / 2), base
        glow[(8 if top else 10, face, x, y)] = min(1, strength * 1.25)
        return colour

    def edge(face, x, y, fw, fh):
        # The bell behind the clear rim is hidden from the light laid over it, so the rim shines in its place.
        glow[(12, face, x, y)] = 0.3 if face in ("up", "down") else 0.6 - 0.12 * y
        return shades[3]

    g.box(0, 0, 10, 6, 10, shine)
    g.box(0, 32, 8, 1, 8, shine)
    g.box(0, 16, 12, 3, 12, edge)
    for (d, face, x, y), strength in glow.items():
        v = {8: 32, 10: 0, 12: 16}[d]
        corner = {"up": (d, 0), "down": (2 * d, 0), "right": (0, d), "front": (d, d), "left": (2 * d, d), "back": (3 * d, d)}[face]
        at = corner[0] + x, v + corner[1] + y
        g.img.putpixel(at, g.img.getpixel(at)[:3] + (round(255 * strength),))
    g.save(name + "_glow")


def octopus(name, dark, base, light, pale, blotch, seed):
    shades = tones(dark, base, light)

    def skin(face, x, y, fw, fh, start=0):
        spot = soft(x + len(face) * 9, y + start, seed + 1, 3)
        if face == "up":
            return blotch if spot > 0.62 else shades[2] if spot > 0.35 else step(shades, 3.4 + 0.9 * soft(x, y, seed, 4))
        at = 3.4 - 1.9 * (start + y) / 11 + 0.8 * soft(x + len(face) * 7, start + y, seed, 4)
        return step(shades, at - (0.8 if spot > 0.5 else 0))

    def head(face, x, y, fw, fh):
        if face in SIDES:
            a = ahead(face, x, fw)
            if y in (5, 6) and a < 2:
                return EYE_LIGHT if y == 5 and a == 1 else PUPIL
            if y == 4 and a < 3 or y == 5 and a == 2:
                return shades[4]
        # The eye reaches around the corner, so that it also has a face from the front.
        if face == "front" and 4 <= y <= 6:
            out = min(x, fw - 1 - x)
            if out == 0 and y > 4:
                return PUPIL
            if out == 1 and y == 5:
                return EYE_LIGHT
            if out < 2:
                return shades[4] if y == 4 else shades[2]
        return skin(face, x, y, fw, fh)

    def arm(start):
        def paint(face, x, y, fw, fh):
            if face == "down":  # suckers
                return mix(pale, shades[2], 0.4) if y % 3 == 1 and x == y // 3 % 2 else pale
            along = start + (fh - 1 - y if face == "up" else 6 - ahead(face, x, fw) if face in SIDES else 0)
            at = (3 if face == "up" else 1.8) - 0.09 * along + 0.8 * soft(along, x if face == "up" else 4, seed, 3)
            return step(shades, at)
        return paint

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 9, 9, 9, head)
    s.box(0, 18, 7, 4, 7, lambda f, x, y, w, h: pale if f == "down" else skin(f, x, y, w, h, 7))
    s.box(28, 18, 2, 2, 7, arm(0))
    s.box(46, 18, 2, 2, 7, arm(6))
    cropped(s, 64, 32).save(name)


def deep_squid(name, dark, base, light, pale, iris, seed, colossal=False):
    """The giant and the colossal squid. The front is the side it turns down when it swims."""
    shades = tones(dark, base, light)

    def skin(start, length):
        """start: pixels below the tip of its mantle."""
        def paint(face, x, y, fw, fh):
            if face in ("up", "down"):
                return step(shades, (1.6 if face == "up" else 0.6) + 0.8 * soft(x, y, seed, 4))
            down = start + y
            side = {"front": 0.7, "back": -0.2}.get(face, 0.3)
            at = (1.6 if colossal else 1.9) + side + 1.4 * down / length + 1.0 * soft(x + len(face) * 11, down, seed, 5)
            # Blots two pixels wide, as if the skin could change.
            if chance((x + len(face) * 11) // 2, down // 2, seed, 3) > 0.9:
                at -= 1.2
            return step(shades, at)
        return paint

    def eye(face, x, y, fw, fh):
        if face not in SIDES:
            return mix(pale, shades[1], 0.45)
        rim = min(x, y, fw - 1 - x, fh - 1 - y)
        a = ahead(face, x, fw)
        if fw == 5:
            return pale if rim == 0 else PUPIL
        if rim == 0:
            return mix(pale, shades[1], 0.35) if (a in (0, 5)) and (y in (0, 5)) else pale
        if rim == 1:
            return EYE_LIGHT if a == 1 and y == 1 else iris
        return PUPIL

    def fin(face, x, y, fw, fh):
        if face not in ("front", "back"):
            return shades[1]
        rim = min(x, y, fw - 1 - x, fh - 1 - y)
        return step(shades, (2.5 if face == "back" else 3.1) - (0.9 if rim < 1 else 0) + 0.9 * soft(x, y, seed + 3, 4))

    def round_fin(inner):
        def paint(face, x, y, fw, fh):
            if face not in ("front", "back"):
                return shades[1]
            # out: from the body to the edge, whichever face shows it
            along = x if face == "front" else fw - 1 - x
            out = (0 if inner else 8) + along
            rim = min(y, fh - 1 - y)
            ribs = 0.5 if (y + (0 if inner else 3)) % 4 == 0 else 0
            return step(shades, 3.0 - 0.13 * out - (0.7 if rim < 1 or out > 10 else 0) - ribs + 0.7 * soft(out, y, seed + 3, 4))
        return paint

    def arm(start, length):
        def paint(face, x, y, fw, fh):
            if face == "front":  # the inside, with two rows of suckers, or one of hooks and suckers
                if y % 2 == 0 and (fw == 2 and x == y // 2 % 2 or fw == 3 and x != 1):
                    return pale
                return mix(shades[3], pale, 0.25)
            along = start + (y if face not in ("up", "down") else 0)
            return step(shades, 3.0 - 2.0 * along / length + 0.8 * soft(along, x + len(face) * 5, seed + 4, 3))
        return paint

    def tentacle(start, length):
        def paint(face, x, y, fw, fh):
            return step(shades, 3.2 - 0.9 * (start + y) / length + (0.5 if face == "front" else 0) + 0.5 * soft(start + y, len(face), seed + 5, 3))
        return paint

    def club(face, x, y, fw, fh):
        if face == "front":
            edge = x in (0, fw - 1)
            if colossal:  # hooks: pairs of pale pixels along the middle, a small sucker at each side
                return (244, 232, 212) if not edge and y % 3 != 2 and (x == 1) == (y % 3 == 0) else pale if edge and y % 3 == 1 else shades[2]
            return pale if (x + y) % 2 == 0 and 0 < y else shades[3]
        return step(shades, 2.4 - 0.12 * y + 0.6 * soft(x + len(face), y, seed + 6, 3))

    s = Sheet(seed, 128, even=True)
    if colossal:
        s.box(0, 0, 14, 24, 14, skin(4, 30))
        s.box(56, 0, 10, 4, 10, skin(0, 30))
        s.box(64, 40, 8, 16, 2, round_fin(True))
        s.box(84, 40, 4, 10, 2, round_fin(False))
        s.box(0, 40, 12, 9, 12, skin(22, 30))
        s.box(48, 40, 2, 6, 6, eye)
        s.box(56, 64, 5, 5, 3, skin(24, 30))
        s.box(0, 64, 3, 9, 3, arm(0, 18))
        s.box(12, 64, 3, 9, 3, arm(9, 18))
        s.box(24, 64, 2, 15, 2, tentacle(0, 28))
        s.box(32, 64, 2, 13, 2, tentacle(15, 28))
        s.box(40, 64, 4, 9, 3, club)
        s.save(name)
        # The light of its eyes: the ring round the pupil, and a little of the pale rim.
        g = Sheet(seed, 128, even=True)
        g.box(48, 40, 2, 6, 6, lambda f, x, y, w, h: None if f not in SIDES else {0: mix(iris, (0, 0, 0), 0.55), 1: iris}.get(min(x, y, w - 1 - x, h - 1 - y)))
        g.save(name + "_glow")
        return
    s.box(0, 0, 8, 19, 8, skin(3, 26))
    s.box(32, 0, 6, 3, 6, skin(0, 26))
    s.box(0, 32, 16, 16, 2, fin)
    s.box(64, 0, 7, 7, 7, skin(19, 26))
    s.box(96, 0, 1, 5, 5, eye)
    s.box(84, 32, 3, 4, 2, skin(20, 26))
    s.box(38, 32, 2, 9, 2, arm(0, 18))
    s.box(47, 32, 2, 9, 2, arm(9, 18))
    s.box(56, 32, 1, 14, 1, tentacle(0, 27))
    s.box(62, 32, 1, 13, 1, tentacle(14, 27))
    s.box(68, 32, 3, 7, 2, club)
    cropped(s, 128, 64).save(name)


if __name__ == "__main__":
    manta("manta_ray", ((34, 42, 60), (54, 64, 86), (88, 102, 126)), (228, 232, 232), (170, 182, 192), (92, 102, 116), True, 71)
    manta("manta_ray_black", ((24, 26, 35), (42, 46, 58), (76, 82, 100)), (214, 218, 220), (92, 98, 116), (60, 64, 76), False, 72)
    whale_shark()
    jellyfish("jellyfish_pink", (172, 104, 142), (218, 150, 182), (246, 206, 222), (226, 92, 150), 81)
    jellyfish("jellyfish_blue", (62, 100, 168), (104, 154, 214), (176, 216, 242), (58, 92, 204), 82)
    jellyfish("jellyfish_orange", (176, 88, 40), (226, 138, 64), (250, 198, 126), (206, 74, 40), 83)
    octopus("octopus_red", (112, 36, 34), (164, 58, 48), (206, 98, 76), (232, 188, 166), (134, 42, 40), 91)
    octopus("octopus_sand", (138, 114, 78), (186, 162, 116), (220, 202, 160), (238, 228, 204), (160, 132, 88), 92)
    octopus("octopus_coral", (166, 78, 92), (222, 122, 122), (246, 170, 158), (252, 220, 206), (238, 146, 122), 93)
    deep_squid("giant_squid", (108, 38, 30), (168, 66, 46), (222, 124, 82), (238, 214, 184), (150, 120, 70), 101)
    deep_squid("colossal_squid", (48, 12, 22), (98, 24, 40), (150, 52, 66), (222, 190, 182), (206, 176, 92), 102, True)

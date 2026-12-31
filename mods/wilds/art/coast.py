"""Textures of the animals of the coast. Run from mods/wilds: python art/coast.py"""
from animal_canvas import EYE_LIGHT, PUPIL, TEXTURES, Sheet, ahead, chance, mix, tones
from item_icons import letters

SIDES = ("left", "right")
FLAT = ("up", "down")
BLACK = (34, 33, 38)


def drift(x, y, seed, wide=3.0, high=2.5):
    """Between -1 and 1, changing slowly from pixel to pixel: patches with soft, uneven edges instead of grain."""
    x, y = x / wide, y / high
    i, j = int(x // 1), int(y // 1)
    fx, fy = x - i, y - j
    top = chance(i + 90, j + 90, seed) * (1 - fx) + chance(i + 91, j + 90, seed) * fx
    low = chance(i + 90, j + 91, seed) * (1 - fx) + chance(i + 91, j + 91, seed) * fx
    return (top * (1 - fy) + low * fy) * 2 - 1


def pick(steps, level):
    """The tone nearest to level, 0 the darkest and 4 the lightest."""
    return steps[max(0, min(4, round(level)))]


def behind(face, x, y, fw, fh):
    """How far behind the front edge, on every face but front and back."""
    return ahead(face, x, fw) if face in SIDES else fh - 1 - y if face == "up" else y


def sea_otter(name, coat, face_shades, seed, pup=False):
    """Brown fur, a face and throat of cream that runs out unevenly behind the ears. The pup wears a second, lighter coat."""
    steps, cream = tones(*coat), tones(*face_shades)
    dark = tones(mix(coat[0], (20, 16, 16), 0.35), mix(coat[0], coat[1], 0.25), mix(coat[0], coat[1], 0.7))

    def body(start):
        """start counts pixels behind the throat, so that the patches run on from chest to hips."""
        def paint(face, x, y, fw, fh):
            if face == "front":
                return pick(cream, 1.7 + drift(x, y, seed) - 0.2 * y) if start == 0 else pick(steps, 2.6 - 0.45 * y)
            a = start + (behind(face, x, y, fw, fh) if face != "back" else fh)
            if face == "down":
                # The belly it shows to the sky: paler down the middle, most of all at the throat.
                pale = a + drift(x, y, seed + 3) * 2
                return pick(cream, 1.6 - pale * 0.25) if pale < 4 and 0 < x < fw - 1 else pick(steps, 2 + (0.9 if 1 < x < fw - 2 else 0) + drift(x, y, seed + 4))
            if a + drift(x, y, seed + 5) * 1.6 < 1.2:
                return mix(cream[1], steps[2], 0.45)
            d = drift(a if face in SIDES else x, y if face in SIDES else a, seed + len(face)) * 1.1
            return pick(steps, 3.1 + d if face == "up" else 3 - 0.45 * y + d)
        return paint

    def head(face, x, y, fw, fh):
        d = drift(x, y, seed + 6)
        if face == "front":
            out = min(x, fw - 1 - x)
            if y == 1 and out < 2:
                return PUPIL if out == 1 else EYE_LIGHT if not pup else (214, 206, 190)
            # Darker beside the eyes, so that the light in them shows.
            return pick(cream, (2.9, 1.9, 1.3 if out == 0 else 2, 1.7)[y] + d * 0.7)
        if face == "down":
            return pick(cream, 2 + d)
        edge = (behind(face, x, y, fw, fh) if face != "back" else 9) + d * 1.5
        if edge < (1.8 if face == "up" else 2.9):
            return pick(cream, 2.5 + d - 0.25 * (y if face in SIDES else 0))
        if edge < (3 if face == "up" else 4):
            return mix(cream[1], steps[3], 0.5)
        return pick(steps, 3 + d if face == "up" else 2.6 - 0.3 * y + d)

    def muzzle(face, x, y, fw, fh):
        # Two pale pads for the whiskers with a small nose between them.
        nose = (44, 32, 34)
        if face == "front":
            return (nose if y == 0 else cream[1]) if x == 2 else cream[4 if y == 0 else 3]
        if face == "up":
            return nose if y == fh - 1 and x == 2 else cream[3 if x == 2 else 4]
        return cream[2] if face == "down" else cream[3]

    def limb(face, x, y, fw, fh):
        return pick(dark, 3.2 - (0.6 * y if face not in FLAT else 0.5) + drift(x, y, seed + 8) * 0.8)

    def tail(start):
        def paint(face, x, y, fw, fh):
            if face in ("front", "back"):
                return steps[1]
            a = start + behind(face, x, y, fw, fh)
            return pick(steps, 3.1 - 0.14 * a + drift(x, a, seed + 9) * 0.9 - (0.7 if face in SIDES else 0))
        return paint

    pearl = tones((140, 128, 132), (196, 182, 176), (236, 226, 212))

    def shell(face, x, y, fw, fh):
        # Rings around the hinge.
        if face in FLAT:
            far = max(abs(x - 1.5), fh - 1 - y if face == "up" else y)
            return pearl[(4, 2, 3, 1)[int(far + 0.5) % 4]]
        return pearl[3 if y == 0 else 1]

    down = tones(steps[3], mix(steps[4], cream[3], 0.45), cream[4])

    def fluff(start):
        """The pup's loose outer coat: over the back, ending in tufts of two pixels down its sides."""
        def paint(face, x, y, fw, fh):
            a = start + (behind(face, x, y, fw, fh) if face in SIDES or face == "up" else x)
            if face == "down" or face == "front" or face == "back" and start == 0:
                return None
            if face == "up":
                return pick(down, 2.6 + drift(x, a, seed + 14) * 1.5)
            if y > 1 + int(chance(a // 2, seed, 15) * 3):
                return None
            return pick(down, 2.7 - 0.6 * y + drift(a, y, seed + 16))
        return paint

    def cheeks(face, x, y, fw, fh):
        # Behind the eyes only: the face stays clear.
        if face in SIDES and ahead(face, x, fw) > 0 and y > 0:
            a = ahead(face, x, fw)
            return pick(down, 3.6 - 0.5 * y + drift(x, y, seed + 17)) if a >= 1 + (y // 2 + 1) % 2 and not (y == 3 and a == 3) else None
        if face == "up" and fh - 1 - y > 1 + (x // 2) % 2:
            return pick(down, 2.8 + drift(x, y, seed + 18) * 1.4)
        return None

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, 6, 4, 8, body(0))
    s.box(28, 0, 7, 5, 7, body(7))
    s.box(0, 12, 7, 4, 5, head)
    s.box(24, 12, 5, 2, 2, muzzle)
    s.box(38, 12, 1, 1, 1, lambda *at: steps[1])
    s.box(44, 12, 2, 3, 2, limb)
    s.box(24, 18, 4, 1, 5, limb)
    s.box(0, 24, 5, 2, 8, tail(0))
    s.box(26, 24, 4, 2, 6, tail(8))
    s.box(46, 24, 4, 2, 4, shell)
    if pup:
        s.box(0, 35, 6, 4, 8, fluff(0))
        s.box(28, 35, 7, 5, 7, fluff(7))
        s.box(0, 47, 7, 4, 5, cheeks)
    s.save(name)
    s.save_asleep(name, PUPIL, EYE_LIGHT)


def seagull(name, plumage, wing_shades, bill, tip_of_bill, feet, iris, seed, young=False):
    white, grey = tones(*plumage), tones(*wing_shades)
    dark = tones((24, 24, 28), (40, 40, 46), (66, 66, 72)) if not young else tones((44, 36, 34), (62, 52, 48), (84, 72, 64))

    def speckle(face, x, y, fw, fh, level):
        """Soft brown mottling on a young one: patches two or three pixels wide."""
        return pick(white, level + (drift(x, y, seed + 20, 1.7, 1.5) * 2.6 if young else 0))

    def body(face, x, y, fw, fh):
        d = drift(x, y, seed + len(face)) * 0.8
        if face == "up":
            # The grey mantle between the wings; its front edge is uneven.
            return pick(grey, 3 + d * (1.7 if young else 1)) if behind(face, x, y, fw, fh) + d > 1.4 else speckle(face, x, y, fw, fh, 3.4)
        if face == "down":
            return speckle(face, x, y, fw, fh, 2.4 + d)
        return speckle(face, x, y, fw, fh, 3.6 - 0.45 * y + d)

    def head(face, x, y, fw, fh):
        d = drift(x, y, seed + 7) * 0.7
        if y == 1 and face in SIDES and ahead(face, x, fw) in (0, 1):
            return PUPIL if ahead(face, x, fw) == 0 else iris
        if y == 1 and face == "front" and x in (0, fw - 1):
            return PUPIL
        if face == "up":
            return speckle(face, x, y, fw, fh, 3.8 + d)
        return speckle(face, x, y, fw, fh, 3.8 - 0.35 * y + d)

    def beak(lower):
        def paint(face, x, y, fw, fh):
            if face == "front":
                return tip_of_bill if lower or young else mix(bill, (255, 240, 190), 0.15)
            a = behind(face, x, y, fw, fh) if face != "back" else 2
            if a == 0:
                return mix(bill, tip_of_bill, 0.9 if young else 0.75 if lower else 0)
            return mix(bill, (120, 70, 30), 0.22 if lower else 0) if face != "up" else mix(bill, (255, 240, 190), 0.25)
        return paint

    def tail(face, x, y, fw, fh):
        if face == "back" or behind(face, x, y, fw, fh) > 2:
            return dark[3] if young else white[2]
        return speckle(face, x, y, fw, fh, 3.4 if face == "up" else 2)

    def folded(face, x, y, fw, fh):
        a = behind(face, x, y, fw, fh) if face not in ("front", "back") else 9 if face == "back" else 0
        d = drift(a, y, seed + 9) * (1.1 if young else 0.85)
        if face == "back" or a + d > 7.2 - (y == 0):
            return pick(dark, 2.2 + d)
        if a + d > 6.2 and y or y == fh - 1 and face in SIDES:
            return white[3 if not young else 1]
        return pick(grey, (3.2 if face == "up" else 3 - 0.45 * y) + d)

    def inner(face, x, y, fw, fh):
        back = fh - 1 - y if face == "up" else y
        d = drift(x, y, seed + 11)
        if face == "down":
            return pick(white, 2.6 - (back > 3) + d * 0.6)
        if face == "up":
            return white[3 if not young else 1] if back == fh - 1 else pick(grey, 3.3 - 0.3 * back + d * 0.8)
        return white[3] if face == "back" else grey[3]

    def tip(face, x, y, fw, fh):
        back = fh - 1 - y if face == "up" else y
        d = drift(x, y, seed + 12)
        if face in FLAT:
            if x + back * 0.8 + d > 4.2:
                return pick(dark, 1.8 + d)
            return white[3 if not young else 1] if face == "up" and back == fh - 1 else pick(grey, 3 + d * 0.8) if face == "up" else pick(white, 2.4 + d * 0.6)
        return dark[2] if face == "left" or face != "right" and x > 3 else grey[3]

    s = Sheet(seed, 64, even=True)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 5, 5, 9, body)
    s.box(28, 0, 4, 5, 4, head)
    s.box(44, 0, 2, 1, 3, beak(False))
    s.box(44, 4, 2, 1, 3, beak(True))
    s.box(44, 8, 4, 1, 4, tail)
    s.box(0, 14, 1, 4, 10, folded)
    s.box(22, 14, 1, 3, 1, lambda f, x, y, w, h: mix(feet, (90, 60, 40), 0.12 * y))
    s.box(26, 14, 2, 1, 3, lambda f, x, y, w, h: mix(feet, (90, 60, 40), 0.25 if f != "up" else 0.12 if y == 2 else 0))
    s.box(22, 19, 8, 1, 5, inner)
    s.box(22, 25, 7, 1, 4, tip)
    s.save(name)


def pelican(name, plumage, crown, neck_shades, bill, pouch_shades, feet, iris, seed, brown=False, bare=None):
    white, nape = tones(*plumage), tones(*neck_shades)
    dark = tones((26, 25, 30), (44, 42, 48), (72, 68, 72)) if not brown else tones((40, 34, 34), (58, 50, 48), (82, 72, 66))
    skin = tones(*pouch_shades)
    bare = bare or skin[3]

    def feathers(face, x, y, fw, fh):
        d = drift(x, y, seed + len(face), 3, 2)
        if face == "up":
            return pick(white, 3.3 + d)
        if face == "down":
            return pick(white, 1.5 + d)
        return pick(white, 3.5 - 0.33 * y + d)

    def neck(face, x, y, fw, fh):
        d = drift(x, y, seed + 5)
        level = 3.2 + d * 0.8 - 0.1 * y
        if face == "back" or face in SIDES and ahead(face, x, fw) == 2 and brown:
            return pick(nape, level - 0.8)
        return mix(pick(nape, level), pick(white, 3), max(0, (y - 5) / 4))

    def head(face, x, y, fw, fh):
        d = drift(x, y, seed + 7) * 0.7
        a = ahead(face, x, fw) if face in SIDES else 9
        if y == 1 and (a in (0, 1) or face == "front" and x in (0, fw - 1)):
            return iris if a == 1 else PUPIL
        # Bare skin around the eye, in the colour of the pouch.
        if y == 2 and a < 2 or y == 1 and a == 2 or face == "front":
            return mix(bare, crown[1], 0.25)
        steps = tones(*crown)
        return pick(steps, 3.3 + d if face == "up" else 3.4 - 0.4 * y + d)

    def upper(face, x, y, fw, fh):
        a = behind(face, x, y, fw, fh) if face != "front" else 0
        hook = mix(bill, (196, 92, 48), 0.55)
        if a == 0:
            return hook
        if face == "up":
            return mix(bill, (255, 236, 200), 0.3) if x == 1 else mix(bill, (150, 104, 72), 0.12 + 0.03 * a)
        return mix(bill, (150, 104, 72), 0.3 + 0.02 * a)

    def pouch(face, x, y, fw, fh):
        d = drift(x, y, seed + 9)
        if face in SIDES:
            return pick(skin, 3.4 - 0.7 * y + d * 0.7)
        return skin[4] if face == "up" else pick(skin, 1.6 + d)

    def tail(face, x, y, fw, fh):
        return pick(white, (2.9 if face == "up" else 1.5) + drift(x, y, seed + 13) * 0.8 - (1.2 if behind(face, x, y, fw, fh) > 2 else 0)) if face in FLAT else white[1]

    def folded(face, x, y, fw, fh):
        a = behind(face, x, y, fw, fh) if face not in ("front", "back") else 11 if face == "back" else 0
        d = drift(a, y, seed + 9, 3, 1.6)
        if a * 0.55 + y + d * 1.3 > 7.1 or a > 9:
            return pick(dark, 2.2 + d)
        return pick(white, (3.4 if face == "up" else 3.4 - 0.4 * y) + d)

    def wing(outer):
        def paint(face, x, y, fw, fh):
            d = drift(x, y, seed + 11 + outer)
            if face not in FLAT:
                return dark[2] if outer and x > 2 or face == "back" else white[3]
            back = fh - 1 - y if face == "up" else y
            # Black flight feathers: a strip behind on the inner half, and the whole of the tip.
            if back + (x * 0.7 if outer else -0.6) + d > (4.1 if outer else 3.6):
                return pick(dark, 2 + d)
            return pick(white, (3.4 if face == "up" else 2.4) - 0.25 * back + d * 0.8)
        return paint

    s = Sheet(seed, 128, even=True)
    s.img = s.img.crop((0, 0, 128, 64))
    s.box(0, 0, 7, 7, 11, feathers)
    s.box(36, 0, 3, 8, 3, neck)
    s.box(48, 0, 4, 4, 5, head)
    s.box(66, 0, 3, 1, 10, upper)
    s.box(92, 0, 3, 3, 9, pouch)
    s.box(48, 12, 5, 1, 4, tail)
    s.box(0, 18, 1, 5, 12, folded)
    s.box(26, 18, 12, 1, 7, wing(False))
    s.box(26, 26, 10, 1, 6, wing(True))
    s.box(64, 18, 2, 3, 2, lambda f, x, y, w, h: mix(feet, (70, 46, 40), 0.12 * y + (0.15 if f == "back" else 0)))
    s.box(74, 18, 3, 1, 4, lambda f, x, y, w, h: mix(feet, (70, 46, 40), 0.05 + 0.3 * (drift(x, y, seed) > 0.2) if f == "up" else 0.3))
    s.save(name)


def tuna(name, back_shades, silver_shades, stripe, fin_shades, small_fins, seed):
    """Dark blue above and silver below; where they meet the edge wanders."""
    blue, silver = tones(*back_shades), tones(*silver_shades)
    fin = tones(*fin_shades)

    def hide(start, tall, first=0):
        """start counts pixels from the snout; first is how far this box lies below the top of the tallest one."""
        def paint(face, x, y, fw, fh):
            a = start + (behind(face, x, y, fw, fh) if face not in ("front", "back") else 0)
            d = drift(a, y + first, seed, 3.5, 2)
            if face == "up":
                return pick(blue, 1.7 + d + (0.6 if x in (0, fw - 1) else 0))
            if face == "down":
                return pick(silver, 3 + d * 0.7)
            down = (y + first) + d * 1.3
            if down < 2.1:
                return pick(blue, 1.6 + down * 0.7)
            if down < 3.1:
                return stripe or mix(blue[4], silver[2], 0.5)
            return pick(silver, 4.2 - 0.45 * (down - 3) + d * 0.6)
        return paint

    side = hide(0, 5, 1)

    def head(face, x, y, fw, fh):
        a = ahead(face, x, fw) if face in SIDES else 9
        if y == 2 and a in (1, 2):
            return PUPIL if a == 1 else EYE_LIGHT
        if face in SIDES and y == 3 and a < 2:
            return silver[0]
        if a == fw - 1 and y > 0:
            return mix(silver[2], blue[3], 0.25)
        if face == "front":
            return (blue[2], blue[3 if x == 1 else 2], mix(blue[3], silver[2], 0.7 if x == 1 else 0.45), mix(silver[0], blue[0], 0.35 if x == 1 else 0), silver[3])[y]
        return side(face, x, y, fw, fh)

    def blade(base, shades):
        def paint(face, x, y, fw, fh):
            up = fh - 1 - y if face not in FLAT else fh
            return pick(shades, base + 0.55 * up + drift(x, y, seed + 5) * 0.6)
        return paint

    s = Sheet(seed, 64, even=True)
    s.img = s.img.crop((0, 0, 64, 32))
    s.box(0, 0, 4, 7, 7, hide(4, 7))
    s.box(22, 0, 3, 5, 5, hide(11, 5, 1))
    s.box(38, 0, 3, 5, 4, head)
    s.box(52, 0, 2, 3, 3, hide(16, 3, 1.6))
    s.box(0, 14, 1, 3, 4, blade(1, fin))
    s.box(10, 14, 1, 3, 3, blade(1.4, tones(*small_fins)))
    s.box(18, 14, 1, 5, 3, blade(0.8, fin))
    s.box(26, 14, 1, 2, 5, lambda f, x, y, w, h: pick(fin, 2.4 - 0.3 * (behind(f, x, y, w, h) if f in SIDES else 0) + (y == 0)))
    s.save(name)


# n outline, b l s w from the back to the belly, g the shaded belly, y fins, k eye, c scorched when cooked.
TUNA = [
    "",
    "..........nn",
    "......n....bn",
    ".....nbn..nybn",
    ".....nbbnnbblbn",
    "....nbbbbblsnnn",
    "...nbbblbbsyg.n",
    "...nbblbcswg",
    "..nbbbblsswyg",
    "..nbblcsswwg",
    ".nbbblsscwg",
    ".nkblysswg",
    ".nbblsyygyg",
    ".nlsswgg.y",
    "..ngggg"]


def tuna_items():
    """Raw and cooked, lying as the fish of the game do."""
    raw = dict(n=(26, 34, 58), b=(44, 70, 116), l=(84, 120, 164), s=(170, 184, 198), w=(226, 231, 234), g=(98, 108, 126), y=(228, 184, 74), k=(12, 12, 16), c=(170, 184, 198))
    cooked = dict(n=(78, 48, 34), b=(132, 86, 54), l=(168, 116, 72), s=(214, 176, 132), w=(238, 216, 182), g=(140, 92, 60), y=(206, 146, 66), k=(12, 12, 16), c=(150, 100, 64))
    letters(TUNA, raw).save(TEXTURES / "item/raw_tuna.png")
    letters(TUNA, cooked).save(TEXTURES / "item/cooked_tuna.png")


if __name__ == "__main__":
    tuna_items()
    sea_otter("sea_otter", ((62, 40, 32), (104, 70, 52), (142, 100, 74)), ((168, 136, 104), (214, 188, 150), (240, 224, 194)), 201)
    sea_otter("sea_otter_dark", ((34, 26, 28), (62, 48, 46), (92, 74, 68)), ((142, 122, 104), (190, 172, 148), (224, 212, 190)), 202)
    sea_otter("sea_otter_pup", ((136, 104, 68), (182, 148, 102), (216, 186, 138)), ((190, 164, 124), (228, 208, 168), (248, 236, 208)), 203, pup=True)
    seagull("seagull", ((178, 184, 194), (220, 223, 227), (248, 248, 246)), ((112, 122, 136), (146, 156, 170), (180, 188, 198)),
            (240, 186, 60), (208, 62, 40), (226, 166, 92), (238, 206, 96), 204)
    seagull("seagull_young", ((124, 104, 86), (170, 150, 128), (212, 198, 178)), ((90, 74, 62), (128, 108, 90), (164, 144, 122)),
            (150, 118, 98), (52, 44, 44), (196, 150, 128), EYE_LIGHT, 205, young=True)
    pelican("pelican", ((186, 184, 186), (224, 221, 216), (250, 248, 242)), ((206, 200, 188), (236, 230, 216), (252, 248, 238)), ((206, 196, 172), (234, 226, 206), (250, 246, 234)),
            (232, 172, 92), ((188, 92, 40), (232, 140, 58), (250, 184, 98)), (228, 142, 84), EYE_LIGHT, 206)
    pelican("pelican_brown", ((72, 58, 52), (112, 94, 82), (152, 134, 118)), ((196, 176, 132), (232, 216, 172), (248, 238, 206)), ((84, 48, 38), (126, 76, 54), (162, 108, 78)),
            (186, 164, 142), ((150, 96, 62), (198, 140, 94), (228, 180, 130)), (92, 84, 84), (226, 214, 176), 207, brown=True, bare=(127, 108, 92))
    tuna("tuna", ((22, 38, 74), (40, 66, 114), (74, 110, 158)), ((134, 146, 162), (182, 192, 202), (228, 234, 236)), None,
         ((28, 38, 66), (50, 68, 104), (84, 108, 144)), ((196, 160, 62), (224, 190, 84), (240, 216, 128)), 208)
    tuna("tuna_yellowfin", ((24, 42, 66), (42, 74, 104), (78, 118, 142)), ((144, 148, 150), (194, 198, 194), (236, 236, 222)), (224, 188, 72),
         ((150, 112, 32), (212, 166, 46), (244, 208, 90)), ((190, 136, 30), (238, 188, 48), (252, 222, 100)), 209)

"""Textures of the coyote, the jackal and the desert bighorn. Run from mods/wilds: python art/dry_land.py"""
from animal_canvas import EYE_LIGHT, PUPIL, Sheet, ahead, chance, mix, tones

SIDES = ("left", "right")
NOSE = (34, 29, 31)
MOUTH = (122, 62, 60)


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


def wild_dog(name, build, coat, warm, pale, iris, seed, saddle=None, brush=5, grey_face=False):
    """coat covers the back and flanks, warm the legs, ears and the back of the head, pale the throat and belly.
    saddle is a cape of a darker colour over the back, brush the length of the black tip of the tail.
    With grey_face the head wears the coat too, and warm only the bridge of the snout and the backs of the ears."""
    chest, hips, neck, head, muzzle, ear, tail, leg = build
    fur, rust, cream = tones(*coat), tones(*warm), tones(*pale)
    black = tones((26, 24, 26), (40, 37, 38), (62, 57, 56))
    cape = tones(*saddle) if saddle else None
    mask = fur if grey_face else rust

    def body(start, tall, length):
        """start counts pixels behind the breast, so that patches run on from chest to hips."""
        def paint(face, x, y, fw, fh):
            d = drift(x, y, seed + len(face))
            if face == "front":
                # The breast, widest at the throat.
                return pick(cream, 3 - 0.4 * y + d * 0.6) if min(x, fw - 1 - x) >= (1 if y < 5 else 2) else pick(fur, 2 + d * 0.5)
            if face == "down":
                return pick(cream, 1.6 + d * 0.5)
            a = start + (behind(face, x, y, fw, fh) if face != "back" else fh)
            if face == "up":
                if cape:
                    return pick(cape, 2 + d)
                # A darker line along the spine, as grizzled guard hairs.
                return pick(fur, (1.3 if abs(x - (fw - 1) / 2) < 1 else 3) + d * 0.8)
            along = drift(a, y, seed + 2)
            if cape:
                # The saddle hangs lowest behind the shoulder and runs out towards the hips.
                hem = (2.6 if a > 1 else 1.7) - 0.12 * max(0, a - 4) + drift(a, 0, seed + 5, 2.0) * 0.8
                if y < hem - (0 if start == 0 else 1):
                    return pick(cape, 2.4 - 0.4 * y + along * 0.7)
            down = y / (fh - 1)
            if face in SIDES and y == fh - 1:
                return pick(cream, 1.4 + along * 0.5)
            if y == fh - 2 and drift(a, 0, seed + 6, 2.2) > -0.35:
                return mix(fur[2], rust[3], 0.6)
            return pick(fur, 3.3 - 1.7 * down + along * 0.9)
        return paint

    def nape(face, x, y, fw, fh):
        d = drift(x, y, seed + 11) * 0.7
        if face == "front" or face == "down":
            return pick(cream, 3.2 - 0.25 * y + d)
        if face in SIDES:
            return pick(cream, 2.6 + d) if ahead(face, x, fw) < 1 else pick(fur, 2.6 - 0.2 * y + d)
        return pick(cape if cape and face == "back" else fur, 2.4 + d)

    eye_row = head[1] - 4

    def skull(face, x, y, fw, fh):
        d = drift(x, y, seed + 13) * 0.6
        out = min(x, fw - 1 - x)
        if face == "front":
            if y == eye_row and out < 2:
                return PUPIL if out == 1 else iris
            if grey_face and out == 0 and y == eye_row + 1:
                return pick(mask, 2.6 + d)
            if y > eye_row:
                return pick(cream, 3.4 - 0.5 * (y - eye_row) + d) if out == 0 else cream[2]
            if y == eye_row - 1 and out < 2:
                return mask[1]
            return pick(mask, 2.8 + d)
        if face == "up":
            return pick(mask, 2.8 + d)
        if face == "down":
            return cream[2]
        if face == "back":
            return pick(mask, 2 + d)
        # Cheeks of cream, rising towards the ear; on a grey face only along the jaw.
        if y > eye_row + (2 if grey_face else 1 if ahead(face, x, fw) > 2 else 0):
            return pick(cream, 3 - 0.5 * (y - eye_row - 1) + d)
        return pick(mask, 2.7 - 0.35 * y + d)

    def snout(face, x, y, fw, fh):
        if face == "front":
            return NOSE if y == 0 and x == 1 else mix(cream[3], rust[2], 0.35) if y == 0 else cream[3]
        if face == "up":
            return NOSE if y == fh - 1 and x == 1 else pick(rust, 3 if x == 1 else 2.4)
        if face == "down":
            return MOUTH
        return pick(rust, 2.6) if y == 0 else cream[3]

    def chin(face, x, y, fw, fh):
        return MOUTH if face == "up" else cream[1] if face == "down" else cream[2]

    def lug(face, x, y, fw, fh):
        if face == "front" and y > 0 and (fw < 3 or 0 < x < fw - 1 or y > 1 and x > 0):
            return pick(cream, 1.4 + 0.5 * (y > 1)) if x or fw > 2 or grey_face else rust[2]
        if grey_face and face == "front":
            return pick(fur, 1.4)
        return pick(rust, 1 if y == 0 and face not in ("up", "down") else 2.4 if face != "back" else 2)

    def shank(face, x, y, fw, fh):
        if face == "down":
            return cream[1]
        if face == "up":
            return rust[2]
        level = 3.1 - 1.4 * y / (fh - 1) + drift(x, y, seed + 17) * 0.5
        # The front of the leg is paler, the way a wolf's is.
        return mix(pick(rust, level), pick(cream, level), 0.3 if face == "front" else 0.08)

    def brushed(face, x, y, fw, fh):
        # The tail's box points backwards: its last pixels are the tip.
        if face == "back":
            return black[2]
        a = behind(face, x, y, fw, fh) if face != "front" else 0
        d = drift(x + y, a, seed + 19) * 0.8
        if a + (1 if (x if face in ("up", "down") else y) % 3 == 1 else 0) >= tail[2] - brush + 1:
            return pick(black, 2.6 + d - (1 if face == "down" else 0))
        if face == "down":
            return pick(cream, 1.6 + d)
        if cape and face == "up" and a > 1:
            return pick(cape, 2.4 + d)
        return pick(fur, (3 if face == "up" else 2.6 - 0.5 * y) + d)

    s = Sheet(seed, 64, even=True)
    s.box(0, 0, *chest, body(0, chest[1], chest[2]))
    s.box(26, 0, *hips, body(chest[2], hips[1], hips[2]))
    s.box(0, 15, *neck, nape)
    s.box(18, 15, *head, skull)
    s.box(38, 15, 3, 2, muzzle, snout)
    s.box(38, 22, 3, 1, muzzle, chin)
    s.box(54, 15, *ear, lug)
    s.box(0, 25, 2, leg, 2, shank)
    s.box(8, 25, *tail, brushed)
    s.save(name)


def bighorn(name, coat, pale, seed, horn=((122, 104, 82), (184, 164, 130), (224, 208, 174))):
    fur, white = tones(*coat), tones(*pale)
    dark = tones(mix(coat[0], (30, 22, 20), 0.5), mix(coat[0], coat[1], 0.35), coat[1])
    keratin = tones(*horn)

    def body(start):
        rump = start > 0

        def paint(face, x, y, fw, fh):
            d = drift(x, y, seed + len(face)) * 0.9
            if face == "down":
                return pick(white, 1.8 + d * 0.5)
            if face == "front":
                return pick(fur, 2.8 - 0.22 * y + d)
            if face == "back":
                # The white patch, with a rim of brown at the top.
                if rump and y > 1:
                    return pick(white, 3.4 - 0.25 * y + d * 0.4)
                return pick(fur, 2 - 0.1 * y + d * 0.5)
            a = start + behind(face, x, y, fw, fh)
            along = drift(a, y, seed + 3, 3.5) * 0.9
            if face == "up":
                return pick(fur, 3 + drift(x, a, seed + 4, 3.5) * 0.9)
            # The patch on the rump shows from the side as well.
            if rump and face in SIDES and ahead(face, x, fw) == fw - 1 and y > 1:
                return pick(white, 3 - 0.2 * y)
            if y == fh - 1:
                return pick(white, 1.6 + along * 0.3)
            return pick(fur, 3.4 - 0.24 * y + along)
        return paint

    def nape(face, x, y, fw, fh):
        d = drift(x, y, seed + 9) * 0.8
        return pick(fur, (2.6 if face != "front" else 2.2) - 0.1 * y + d)

    def skull(face, x, y, fw, fh):
        d = drift(x, y, seed + 11) * 0.6
        out = min(x, fw - 1 - x)
        if face == "front":
            if y == 2 and out < 2:
                return PUPIL if out == 1 else EYE_LIGHT
            if y == 1 and out < 2:
                return fur[1]
            return pick(fur, 2.8 - 0.25 * y + d)
        if face == "up":
            return pick(fur, 3 + d)
        return pick(fur, 2.8 - 0.3 * y + d) if face != "down" else fur[1]

    def muzzle(face, x, y, fw, fh):
        if face == "front":
            # A nose like that of a sheep, over a line for the mouth.
            if y == 0:
                return (134, 100, 94) if x in (1, 2) else white[3]
            return white[2] if y == 1 else mix(white[1], (120, 92, 84), 0.5) if 0 < x < 3 else white[1]
        if face == "up":
            return mix(white[3], fur[3], 0.55) if y == 0 else white[4]
        if face == "down":
            return white[1]
        return mix(white[3], fur[2], 0.5) if ahead(face, x, fw) == 3 else pick(white, 3.5 - 0.6 * y)

    def ear(face, x, y, fw, fh):
        return mix(white[2], (190, 140, 126), 0.35) if face == "front" and y == 1 and 0 < x else pick(fur, 2.4 - 0.8 * (y == 1))

    def shank(hind):
        def paint(face, x, y, fw, fh):
            if face == "down":
                return dark[0]
            if face == "up":
                return fur[2]
            if y == fh - 1:
                return dark[0]
            # White down the back of the leg, dark down the front.
            if face == "back":
                return pick(white, 2.8 - 0.15 * y)
            level = 2.8 - 0.2 * y + drift(x, y, seed + 13) * 0.5
            return pick(dark, level + 1) if y > 2 else pick(fur, level)
        return paint

    def tail(face, x, y, fw, fh):
        return pick(dark, 2.6 - 0.5 * y)

    def ringed(offset, last=False):
        """Growth rings across the horn, a dark one every third pixel."""
        def paint(face, x, y, fw, fh):
            if face == "front":
                return keratin[3]
            if face == "back":
                return keratin[2 if not last else 1]
            a = offset + behind(face, x, y, fw, fh)
            level = 3 - (0 if face == "up" else 1.6 if face == "down" else 0.5 * y) - (1 if a % 3 == 2 else 0)
            return pick(keratin, level - (0.6 if last and behind(face, x, y, fw, fh) > 2 else 0))
        return paint

    s = Sheet(seed, 128, even=True)
    s.box(0, 0, 10, 10, 9, body(0))
    s.box(40, 0, 9, 9, 10, body(9))
    s.box(80, 0, 6, 9, 6, nape)
    s.box(0, 20, 6, 6, 6, skull)
    s.box(24, 20, 4, 3, 4, muzzle)
    s.box(40, 20, 3, 2, 1, ear)
    s.box(0, 34, 3, 10, 3, shank(False))
    s.box(12, 34, 3, 10, 3, shank(True))
    s.box(26, 34, 2, 4, 2, tail)
    s.box(0, 50, 3, 4, 6, ringed(0))
    s.box(18, 50, 3, 4, 6, ringed(1))
    s.box(36, 50, 3, 3, 5, ringed(1))
    s.box(54, 50, 2, 3, 5, ringed(1))
    s.box(0, 62, 2, 2, 5, ringed(0))
    s.box(16, 62, 1, 1, 4, ringed(1, True))
    s.box(80, 50, 2, 2, 4, ringed(0))
    s.box(92, 50, 1, 1, 3, ringed(1, True))
    s.save(name)


# chest, hips, neck, head, length of the muzzle, ear, tail, length of the legs; the numbers of WildDogModel
COYOTE = ((7, 7, 6), (5, 6, 9), (5, 5, 4), (6, 6, 4), 5, (2, 3, 1), (3, 3, 9), 8)
JACKAL = ((6, 5, 5), (4, 4, 8), (4, 4, 4), (5, 5, 4), 4, (3, 4, 1), (2, 2, 8), 9)
CREAM = ((168, 152, 130), (214, 202, 180), (238, 230, 214))
AMBER = (222, 172, 74)

if __name__ == "__main__":
    wild_dog("coyote", COYOTE, ((114, 103, 88), (166, 152, 129), (200, 186, 160)), ((118, 68, 40), (168, 104, 62), (198, 136, 88)), CREAM, AMBER, 611, grey_face=True)
    wild_dog("coyote_red", COYOTE, ((116, 84, 64), (166, 127, 98), (199, 164, 132)), ((110, 64, 42), (152, 94, 62), (184, 126, 90)), CREAM, AMBER, 612, grey_face=True)
    wild_dog("jackal", JACKAL, ((156, 108, 50), (208, 158, 84), (234, 194, 124)), ((160, 104, 46), (212, 152, 76), (236, 186, 112)), CREAM, AMBER, 613,
             saddle=((58, 46, 38), (88, 70, 54), (124, 100, 74)), brush=3)
    wild_dog("jackal_black", JACKAL, ((150, 92, 44), (198, 134, 70), (226, 172, 104)), ((152, 84, 38), (200, 124, 60), (226, 158, 90)), CREAM, AMBER, 614,
             saddle=((24, 23, 27), (44, 42, 46), (84, 80, 82)), brush=4)
    bighorn("bighorn", ((112, 82, 60), (160, 122, 90), (194, 156, 118)), ((176, 166, 150), (218, 210, 194), (242, 237, 226)), 621)
    bighorn("bighorn_ewe", ((128, 100, 76), (178, 146, 112), (208, 178, 142)), ((176, 166, 150), (218, 210, 194), (242, 237, 226)), 622)
    bighorn("bighorn_lamb", ((130, 106, 84), (178, 150, 120), (206, 182, 150)), ((182, 172, 156), (222, 214, 200), (244, 240, 230)), 623)

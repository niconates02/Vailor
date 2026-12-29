"""Textures of the pets and of what players make for them. Run from mods/wilds: python art/pets.py"""
import random
from PIL import Image
from animal_canvas import TEXTURES, Sheet, ahead, chance, coat, mix, spawn_egg, tones

SIDES = ("left", "right")
DYES = {"white": (233, 236, 236), "orange": (240, 118, 19), "magenta": (189, 68, 179), "light_blue": (58, 175, 217),
        "yellow": (248, 198, 39), "lime": (112, 185, 25), "pink": (237, 141, 172), "gray": (62, 68, 71),
        "light_gray": (142, 142, 134), "cyan": (21, 137, 145), "purple": (121, 42, 172), "blue": (53, 57, 157),
        "brown": (114, 71, 40), "green": (84, 109, 27), "red": (161, 39, 34), "black": (28, 28, 33)}


def tile(name, paint, seed, grain=0.05):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            f = rnd.uniform(1 - grain, 1 + grain)
            img.putpixel((x, y), tuple(max(0, min(255, round(c * f))) for c in paint(x, y)) + (255,))
    img.save(TEXTURES / f"block/{name}.png")


def bed():
    cane, gap = (178, 134, 78), (112, 78, 42)

    def weave(x, y):
        over = (x // 2 + y // 2) % 2
        return mix(cane, gap, 0.75 if (x % 4 == 0 and over) else 0.35 if over else 0.05)

    tile("pet_bed_basket", weave, 1)
    for name, colour in DYES.items():
        def cushion(x, y):
            edge = min(x, y, 15 - x, 15 - y)
            seam = (x in (5, 10) and y in (5, 10))
            light = mix(colour, (255, 255, 255), 0.10)
            return mix(colour, (0, 0, 0), 0.4) if seam else mix(colour, (0, 0, 0), 0.22) if edge == 1 else light if (x + y) % 3 else colour
        tile(f"pet_bed_{name}", cushion, 2)


def collar():
    s = Sheet(5, 64, 0.06)
    for y in range(64):
        for x in range(64):
            shade = 255 if (x + y) % 4 else 226
            s.img.putpixel((x, y), (shade, shade, shade, 255))
    s.save("pet_collar")


# legs, leg, chest, hips, neck, head, muzzle, ear, tail: the measures in DogModel.java
SHEEPDOG = dict(legs=7, leg=2, chest=(6, 7, 7), hips=(5, 6, 7), neck=(5, 5, 5), head=(5, 5, 5), muzzle=(3, 2, 3), ear=(2, 3, 1), tail=(3, 3, 9))
HOUND = dict(legs=9, leg=2, chest=(6, 8, 7), hips=(5, 6, 8), neck=(4, 6, 4), head=(5, 5, 5), muzzle=(3, 3, 5), ear=(1, 7, 3), tail=(1, 1, 10))
TERRIER = dict(legs=4, leg=2, chest=(5, 5, 5), hips=(5, 5, 5), neck=(3, 3, 3), head=(4, 4, 4), muzzle=(3, 3, 3), ear=(2, 2, 1), tail=(1, 1, 4))
MOUNTAIN_DOG = dict(legs=8, leg=3, chest=(9, 9, 8), hips=(8, 8, 9), neck=(7, 5, 6), head=(7, 6, 6), muzzle=(4, 3, 4), ear=(1, 4, 3), tail=(4, 4, 10))
NOSE, EYE = (26, 22, 24), (32, 22, 18)


def dog(name, build, seed, back, side, belly, bib, face, muzzle, ear, leg, sock, tail, tip, blaze=None, collar=None,
        brow=None, cheek=None, eye=EYE, saddle=None, blots=None, sock_from=0.55, shaggy=0.0):
    """Colours by region. saddle is a dark back that ends halfway down the side, blots = (colour, how many in 100)."""
    s = Sheet(seed, 128, even=True)
    rnd = random.Random(seed)
    spots = {(rnd.randrange(12), rnd.randrange(12)) for _ in range(blots[1])} if blots else set()

    def blotted(colour, x, y):
        near = {(x // 2 % 12, y // 2 % 12), ((x + 1) // 2 % 12, y // 2 % 12)}
        return blots[0] if near & spots else colour

    def trunk(front):
        def paint(f, x, y, fw, fh):
            if f == "down":
                return belly
            if f == "front":
                return bib if y > 1 or 0 < x < fw - 1 else back
            if f == "up" or f == "back" and y < fh * 0.6:
                return blotted(saddle or back, x, y)
            down = y / fh
            if saddle and down < (0.62 if front else 0.45) - 0.12 * (x % 3 == 0):
                return saddle
            if down > 0.8:
                return mix(belly, side, 0.35)
            return blotted(mix(back, side, min(1, down * 1.6)), x + 7 * front, y)
        return paint

    def nape(f, x, y, fw, fh):
        if collar and (y >= fh - 3 + (x % 2) or f == "front"):
            return collar
        if f == "front" or f == "down":
            return bib
        return blotted(saddle or back, x, y)

    def skull(f, x, y, fw, fh):
        if f == "front":
            mid = abs(x - (fw - 1) / 2)
            at_eye = fw / 2 - 1.5 if fw > 4 else 1.5
            row = 2 if fh > 4 else 1
            if y == row and mid == (at_eye if fw % 2 == 0 else fw // 2 - 0):
                return eye
            if brow and y == row - 1 and mid >= fw / 2 - 2 and mid > 0.6:
                return brow
            if blaze and mid <= 0.5:
                return blaze
            if cheek and y > row:
                return cheek
            return face
        if f == "up":
            return blaze if blaze and abs(x - (fw - 1) / 2) < 0.5 and y > fh // 2 else face
        if f == "down":
            return cheek or muzzle
        if f in SIDES:
            near = ahead(f, x, fw)
            if near == 0 and y == (2 if fh > 4 else 1):
                return eye if fw > 4 else face
            if cheek and y >= fh - 2 and near < 3:
                return cheek
        return face

    def snout(f, x, y, fw, fh):
        mid = abs(x - (fw - 1) / 2)
        if f == "front":
            return NOSE if y == 0 and mid < 1 or y == 0 and fw == 4 and mid < 1 else mix(muzzle, NOSE, 0.5) if y == fh - 1 and mid < 1 else muzzle
        if f == "up":
            return NOSE if y == fh - 1 and mid < 1 else blaze or mix(muzzle, face, 0.35)
        if f in SIDES and y == fh - 1:
            return mix(muzzle, NOSE, 0.35)
        return muzzle

    def flap(f, x, y, fw, fh):
        if f == "front" and fw > 1:
            return (206, 158, 146) if y == fh - 1 and x == fw // 2 else ear
        return mix(ear, NOSE, 0.12 * (y % 2))

    def limb(start, whole):
        def paint(f, x, y, fw, fh):
            if f == "down":
                return (62, 50, 48)
            at = (start + (0 if f == "up" else y)) / whole
            return sock if at > sock_from else mix(leg, sock, 0.15 * (y % 2))
        return paint

    def brush(f, x, y, fw, fh):
        along = ahead(f, x, fw) / fw if f in SIDES else 1 - y / fh if f in ("up", "down") else 1 if f == "back" else 0
        return tip if along > 0.72 else belly if f == "down" and fw > 2 else tail

    def tufted(paint):
        """Upright tufts a little lighter or darker than the fur round them, more of them on a shaggy coat."""
        def draw(f, x, y, fw, fh):
            colour = paint(f, x, y, fw, fh)
            tuft = chance(x, (y + int(chance(x, seed) * 3)) // 3, seed, len(f))
            much = 0.07 + shaggy
            return mix(colour, (255, 250, 240), much) if tuft > 0.78 else mix(colour, NOSE, much * 1.6) if tuft < 0.2 else colour
        return draw

    box = lambda u, v, size, paint: s.box(u, v, *size, tufted(paint) if paint in (nape, brush) or v == 0 and u < 70 else paint)
    legs, thick = build["legs"], build["leg"]
    thigh = round(legs * 0.55)
    box(0, 0, build["chest"], trunk(True))
    box(36, 0, build["hips"], trunk(False))
    box(70, 0, build["neck"], nape)
    box(0, 18, build["head"], skull)
    box(28, 18, build["muzzle"], snout)
    box(48, 18, build["ear"], flap)
    box(100, 0, build["tail"], brush)
    box(100, 18, (2, 1, 2), lambda *a: (222, 112, 120))
    box(58, 18, (thick, legs, thick), limb(0, legs))
    box(72, 18, (thick, thigh, thick + 1), limb(0, legs))
    box(88, 18, (thick, legs - thigh + 1, thick), limb(thigh, legs))
    box(58, 32, (thick, 1, 1), lambda f, x, y, w, h: mix(sock, NOSE, 0.3 if x % 2 else 0))
    leather, strap = (132, 88, 50), (84, 54, 32)

    def bag(f, x, y, fw, fh):
        if y == 1 and f != "up" or f == "up":
            return strap
        if f in SIDES and x == fw // 2 and y in (2, 3):
            return (214, 178, 86)
        return mix(leather, strap, 0.5 if x in (0, fw - 1) or y == fh - 1 else 0)

    box(0, 34, (3, 6, 7), bag)
    box(24, 34, (build["chest"][0] + 1, 1, 5), lambda f, x, y, w, h: strap if y % 4 == 0 else leather)
    s.save(name)
    s.save_asleep(name, eye)


def dogs():
    white, black, tan = (240, 236, 228), (36, 34, 38), (186, 112, 58)
    collie = dict(belly=white, bib=white, muzzle=white, sock=white, tip=white, blaze=white, collar=white, shaggy=0.03)
    dog("sheepdog_black", SHEEPDOG, 1, back=black, side=black, face=black, ear=black, leg=black, tail=black, **collie)
    dog("sheepdog_red", SHEEPDOG, 2, back=(134, 68, 38), side=(146, 78, 44), face=(138, 70, 40), ear=(120, 58, 34), leg=(140, 74, 42),
        tail=(134, 68, 38), eye=(120, 84, 34), **collie)
    grey = (142, 148, 162)
    dog("sheepdog_merle", SHEEPDOG, 3, back=grey, side=(156, 162, 174), face=(74, 76, 88), ear=(58, 58, 68), leg=tan, tail=grey,
        blots=((52, 52, 62), 34), eye=(96, 164, 214), cheek=tan, **collie)

    dog("hound_tricolour", HOUND, 4, back=tan, side=(196, 126, 70), belly=white, bib=white, face=(190, 118, 62), muzzle=white,
        ear=(160, 90, 46), leg=white, sock=white, tail=(60, 48, 44), tip=white, blaze=white, saddle=(44, 38, 40))
    dog("hound_liver", HOUND, 5, back=(142, 74, 44), side=(156, 84, 50), belly=(176, 108, 70), bib=(170, 98, 60), face=(150, 80, 48),
        muzzle=(134, 72, 46), ear=(110, 54, 34), leg=(156, 86, 52), sock=(172, 104, 66), tail=(142, 74, 44), tip=(128, 64, 38), eye=(98, 62, 26))
    dog("hound_black_tan", HOUND, 6, back=(40, 36, 38), side=(48, 42, 42), belly=(150, 88, 48), bib=(158, 94, 52), face=(44, 38, 40),
        muzzle=(168, 100, 56), ear=(34, 30, 32), leg=(54, 44, 42), sock=(164, 98, 54), tail=(40, 36, 38), tip=(40, 36, 38), brow=(176, 106, 58),
        sock_from=0.35)

    dog("terrier_patched", TERRIER, 7, back=white, side=white, belly=white, bib=white, face=(176, 106, 54), muzzle=white, ear=(150, 84, 42),
        leg=white, sock=white, tail=white, tip=white, blaze=white, blots=((58, 46, 42), 14))
    wheat = (212, 172, 112)
    dog("terrier_wheaten", TERRIER, 8, back=wheat, side=(222, 184, 126), belly=(234, 206, 158), bib=(232, 200, 150), face=(216, 176, 118),
        muzzle=(236, 210, 166), ear=(178, 132, 78), leg=wheat, sock=(230, 200, 150), tail=wheat, tip=wheat, shaggy=0.05)
    dog("terrier_grizzle", TERRIER, 9, back=(66, 62, 62), side=(84, 74, 68), belly=(176, 116, 66), bib=(180, 118, 66), face=(172, 108, 58),
        muzzle=(188, 128, 76), ear=(74, 58, 52), leg=(178, 114, 62), sock=(186, 124, 72), tail=(66, 60, 60), tip=(66, 60, 60),
        saddle=(58, 54, 56), shaggy=0.06)

    dog("mountain_dog_tricolour", MOUNTAIN_DOG, 10, back=black, side=black, belly=(70, 56, 52), bib=white, face=black, muzzle=white,
        ear=(30, 28, 32), leg=black, sock=(170, 92, 44), tail=black, tip=white, blaze=white, brow=(184, 102, 50), cheek=(176, 96, 46),
        sock_from=0.4, shaggy=0.05)
    cream = (240, 234, 220)
    dog("mountain_dog_white", MOUNTAIN_DOG, 11, back=cream, side=cream, belly=(226, 216, 198), bib=cream, face=(238, 230, 214), muzzle=cream,
        ear=(214, 192, 156), leg=cream, sock=cream, tail=cream, tip=cream, shaggy=0.05)
    dog("mountain_dog_golden", MOUNTAIN_DOG, 12, back=(186, 116, 58), side=(204, 138, 76), belly=(232, 206, 168), bib=white, face=(92, 62, 48),
        muzzle=white, ear=(76, 50, 42), leg=(214, 156, 96), sock=white, tail=(190, 122, 64), tip=white, blaze=white, collar=white, shaggy=0.05)

    spawn_egg("sheepdog", (44, 42, 48), (240, 236, 228), seed=1)
    spawn_egg("hound", (178, 108, 60), (52, 44, 44), seed=2)
    spawn_egg("terrier", (236, 230, 216), (168, 100, 52), seed=3)
    spawn_egg("mountain_dog", (40, 38, 42), (184, 104, 52), seed=4)


def ferret(name, seed, back, side, belly, face, mask, legs, tail, eye=EYE, nose=(196, 128, 124)):
    s = Sheet(seed, 64, even=True)
    # Dark guard hairs over a pale underfur.
    fur = coat(tones(back, mix(back, side, 0.6), side), seed, -0.8, 1.2, tufts=0.8, belly=belly, back=back)

    def trunk(front):
        def paint(f, x, y, fw, fh):
            if f == "front":
                return mix(face, belly, 0.4)
            return mix(side, belly, 0.6) if y == fh - 1 and f not in ("up", "down") else fur(f, x, y, fw, fh)
        return paint

    def head(f, x, y, fw, fh):
        # Pale round the mask, or the eyes are lost in it.
        near = ahead(f, x, fw)
        if y == 1 and (f == "front" and x in (0, fw - 1) or f in SIDES and near == 0):
            return eye
        if f == "front":
            return mask if y == 1 else mix(face, (255, 252, 246), 0.35) if y == 0 else face
        if f in SIDES:
            return mask if y == 1 and near < 3 else mix(face, (255, 252, 246), 0.35) if near < 2 and y == 0 else face if y else side
        return mix(side, face, y / fh) if f == "up" else face

    def snout(f, x, y, fw, fh):
        return nose if f == "front" and y == 0 else mix(face, (255, 250, 244), 0.35)

    s.box(0, 0, 4, 4, 7, trunk(True))
    s.box(22, 0, 4, 4, 6, trunk(False))
    s.box(0, 11, 4, 3, 4, head)
    s.box(16, 11, 2, 2, 2, snout)
    s.box(24, 11, 2, 1, 1, lambda f, x, y, w, h: (222, 178, 164) if f == "front" and x == 1 else face)
    s.box(30, 11, 1, 3, 1, lambda *a: legs)
    s.box(34, 11, 1, 3, 2, lambda *a: legs)
    s.box(0, 18, 2, 2, 7, lambda f, x, y, w, h: mix(tail, side, 0.3) if f == "down" else tail)
    s.save(name)
    s.save_asleep(name, eye)


def hedgehog(name, seed, spine, tip, fur, face, eye=EYE):
    s = Sheet(seed, 64, even=True)
    dark, pale = mix(spine, (30, 24, 22), 0.4), mix(spine, tip, 0.45)

    def quilled(x, y):
        """Quills lie one beside the other, light and dark by turns, and here and there a pale tip shows."""
        return mix(pale, tip, 0.4) if (y + x * 2) % 5 == 0 else mix(spine, tip, 0.15) if x % 2 else mix(spine, dark, 0.7)

    def dome(f, x, y, fw, fh):
        if f == "down" or f in SIDES + ("back",) and y == fh - 1:
            return fur
        if f == "front" and y > 1 and 0 < x < fw - 1:
            return fur
        return quilled(x, fh - 1 - y if f == "up" else y)

    def comb(f, x, y, fw, fh):
        x = min(x, fw - 1 - x)
        return (tip if x % 2 == 0 else None) if y == 0 else pale if x % 2 == 0 else dark

    def side_comb(f, x, y, fw, fh):
        x = ahead(f, x, fw)
        return (tip if x % 2 == 0 else None) if y == 0 else pale if x % 2 == 0 else dark

    def head(f, x, y, fw, fh):
        if f == "up" or f == "front" and y == 0 or f in SIDES and y == 0:
            return quilled(x, y)
        if f == "front" and y == 1 and x in (0, 3) or f in SIDES and ahead(f, x, fw) == 0 and y == 1:
            return eye
        return mix(face, (255, 248, 236), 0.3) if y == 1 else face

    def round_comb(f, x, y, fw, fh):
        dx, dy = abs(x - 4.5), abs(y - 4.5)
        far = (dx * dx + dy * dy) ** 0.5
        if far > 5.2 or far > 4.1 and int(dx + dy) % 2:
            return None
        return tip if far > 4.1 else pale

    s.box(0, 0, 6, 4, 6, dome)
    s.box(36, 10, 4, 4, 1, lambda f, x, y, w, h: quilled(x, y))
    s.box(48, 10, 4, 3, 1, lambda f, x, y, w, h: quilled(x + 1, y))
    s.box(28, 0, 4, 1, 6, lambda f, x, y, w, h: quilled(x + 1, h - 1 - y))
    s.box(0, 13, 6, 2, 0, comb)
    s.box(0, 15, 6, 2, 0, comb)
    s.box(12, 5, 0, 2, 8, side_comb)
    s.box(0, 18, 4, 4, 3, head)
    s.box(14, 18, 2, 2, 2, lambda f, x, y, w, h: mix(face, fur, 0.4 if y else 0))
    s.box(22, 18, 1, 1, 1, lambda *a: NOSE)
    s.box(26, 18, 1, 1, 1, lambda *a: mix(face, spine, 0.5))
    s.box(30, 18, 1, 2, 1, lambda *a: mix(face, spine, 0.35))
    s.box(32, 18, 6, 6, 6, lambda f, x, y, w, h: quilled(x, y))
    s.box(48, 0, 4, 1, 4, lambda f, x, y, w, h: quilled(x + 1, y))
    s.box(48, 5, 4, 1, 4, lambda f, x, y, w, h: mix(quilled(x, y), fur, 0.3))
    s.box(0, 40, 10, 10, 0, round_comb)
    s.save(name)
    s.save_asleep(name, eye)


def small_ones():
    cream = (234, 220, 190)
    ferret("ferret_sable", 1, back=(84, 62, 48), side=(140, 110, 82), belly=(196, 172, 136), face=(226, 212, 186), mask=(104, 76, 60),
           legs=(56, 42, 36), tail=(58, 44, 38))
    ferret("ferret_albino", 2, back=(240, 234, 218), side=(246, 240, 226), belly=(250, 246, 236), face=(250, 246, 238), mask=(246, 238, 224),
           legs=(242, 234, 216), tail=(238, 230, 210), eye=(196, 44, 60), nose=(236, 150, 156))
    ferret("ferret_cinnamon", 3, back=(168, 104, 62), side=(200, 142, 94), belly=(230, 200, 158), face=(238, 222, 196), mask=(170, 112, 74),
           legs=(150, 92, 56), tail=(156, 96, 58))
    ferret("ferret_silver", 4, back=(126, 124, 128), side=(166, 164, 166), belly=(204, 202, 200), face=(228, 226, 222), mask=(96, 92, 98),
           legs=(226, 224, 220), tail=(112, 110, 116))
    hedgehog("hedgehog_brown", 1, spine=(98, 72, 52), tip=(222, 200, 164), fur=(150, 116, 84), face=(186, 148, 110))
    hedgehog("hedgehog_grey", 2, spine=(78, 74, 76), tip=(214, 210, 204), fur=(160, 150, 142), face=(204, 192, 178))
    hedgehog("hedgehog_blonde", 3, spine=(204, 164, 104), tip=(250, 238, 208), fur=(236, 214, 178), face=(242, 222, 190))
    spawn_egg("ferret", (206, 186, 150), (66, 48, 40), seed=5)
    spawn_egg("hedgehog", (104, 78, 58), (226, 204, 168), seed=6)


if __name__ == "__main__":
    bed()
    collar()
    dogs()
    small_ones()

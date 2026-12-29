"""The Tarrier's skin: grey-gold reeds in black bindings, wooden limbs and a bone mask. Box corners match TarrierModel."""
from PIL import Image

from canvas import box, save, vary

REED = [(112, 100, 66), (96, 85, 58), (127, 115, 78), (80, 71, 50)]
ROT = [(54, 56, 42), (45, 46, 36)]
BINDING = (30, 26, 24)
WOOD = [(60, 52, 44), (70, 61, 51), (51, 44, 38)]
MASK = [(164, 155, 130), (154, 144, 120), (174, 166, 142)]
MASK_SIDE = (116, 107, 90)
NOSE = (120, 110, 92)
EYE = (236, 170, 54)
EYE_LOW = (150, 96, 34)
GAP = (18, 15, 16)


def draw(rng):
    img = Image.new("RGBA", (128, 64))
    eyes = Image.new("RGBA", (128, 64))
    lane = [rng.randrange(4) for _ in range(64)]

    def bundle(bindings):
        def shade(face, x, y):
            if face in ("top", "bottom"):
                return vary(rng, rng.choice(ROT + [REED[3]]), 6)
            if y in bindings:
                return vary(rng, BINDING, 3)
            if (x * 5 + len(face) * 3) % 7 == 0:
                return vary(rng, ROT[1], 3)
            if y % 5 or x % 2:
                return vary(rng, REED[lane[(x * 3 + len(face) * 7) % 64]], 4)
            return vary(rng, ROT[0])
        return shade

    def wood(face, x, y):
        return vary(rng, WOOD[(x + y // 4) % 3] if y % 6 else WOOD[2], 3)

    def stilt(face, x, y):
        return wood(face, x, y) if y < 12 else vary(rng, BINDING)

    def neck(face, x, y):
        if y % 4 == 3:
            return vary(rng, BINDING)
        return vary(rng, REED[(x + y // 4) % 4] if (x + y) % 3 else ROT[0], 4)

    def mask(face, x, y):
        if face == "front":
            if (y == 11 and x in (0, 1, 3)) or (y == 10 and x == 4):
                return GAP
            return vary(rng, NOSE) if x == 2 and y == 3 else vary(rng, MASK[(x // 2 + y // 3) % 3], 4)
        if face == "back":
            return vary(rng, ROT[y % 2], 4)
        return vary(rng, BINDING) if face == "top" else vary(rng, MASK_SIDE, 4)

    def knot(face, x, y):
        return vary(rng, BINDING if (x + y) % 2 else WOOD[2])

    def spray(ends, upwards):
        def shade(face, x, y):
            reed = x if face == "front" else len(ends) - 1 - x
            there = y >= ends[reed] if upwards else y < ends[reed]
            return vary(rng, REED[(reed * 3) % 4], 6) if there else None
        return shade

    hang = [8, 6, 8, 5, 7, 8, 4, 8, 6]

    def skirt(face, x, y):
        if face in ("top", "bottom"):
            return vary(rng, ROT[0])
        if y >= hang[(x * 2 + len(face)) % 9]:
            return None
        return vary(rng, REED[lane[(x + len(face) * 5) % 64]] if y < 5 else ROT[x % 2], 4)

    box(img, 0, 0, 7, 5, 6, bundle((2,)))
    box(img, 26, 0, 6, 10, 5, bundle((1, 7)))
    box(img, 48, 0, 8, 9, 6, bundle((3, 4)))
    box(img, 76, 0, 3, 10, 3, neck)
    box(img, 88, 0, 3, 9, 3, neck)
    box(img, 100, 0, 5, 12, 3, mask)
    box(img, 116, 0, 1, 3, 1, lambda *_: vary(rng, BINDING))
    # The front of the mask is x 103-107, y 3-14. Three eyes in a crooked column, each in a dark socket.
    for x, y in ((104, 4), (106, 8), (104, 11)):
        for dx in (-1, 0, 1):
            for dy in (0, 1):
                if 103 <= x + dx <= 107:
                    img.putpixel((x + dx, y + dy), (*GAP, 255))
        for sheet in (img, eyes):
            sheet.putpixel((x, y), (*EYE, 255))
            sheet.putpixel((x, y + 1), (*EYE_LOW, 255))
    box(img, 0, 16, 3, 13, 3, wood)
    box(img, 12, 16, 2, 16, 2, wood)
    box(img, 20, 16, 1, 5, 1, lambda *_: vary(rng, GAP, 6))
    box(img, 24, 16, 2, 7, 2, wood)
    box(img, 32, 16, 2, 6, 2, wood)
    box(img, 40, 16, 2, 10, 2, wood)
    box(img, 48, 16, 2, 15, 2, stilt)
    box(img, 56, 16, 8, 9, 0, spray([5, 1, 3, 0, 2, 4, 0, 6], True))
    box(img, 72, 16, 6, 10, 0, spray([6, 9, 7, 10, 5, 8], False))
    box(img, 84, 16, 3, 3, 3, knot)
    box(img, 96, 16, 9, 8, 7, skirt)
    save(img, "entity/tarrier.png")
    save(eyes, "entity/tarrier_eyes.png")

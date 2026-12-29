"""Draws every Machina texture from scratch. Run from anywhere: python make_textures.py"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/vailor_machina/textures"


def save(image, name):
    path = OUT / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def shade(color, by):
    return tuple(max(0, min(255, c + by)) for c in color[:3]) + (255,)


def plate(base, seed):
    """A riveted plate: noisy metal, light top-left edge, dark bottom-right edge."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade(base, rng.randint(-7, 7)))
    for i in range(16):
        im.putpixel((i, 0), shade(base, 28))
        im.putpixel((0, i), shade(base, 20))
        im.putpixel((i, 15), shade(base, -34))
        im.putpixel((15, i), shade(base, -28))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        im.putpixel((x, y), shade(base, 45))
        im.putpixel((x, y + 1), shade(base, -40))
    return im


RUST = (112, 70, 56)
STEEL = (92, 100, 108)
SOOT = (30, 26, 28, 255)
BRASS = (196, 152, 74, 255)


def wheel(lit, turn):
    im = plate(RUST, 11)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 6.3:
                continue
            angle = (math.atan2(dy, dx) + turn) % (math.pi / 3)
            if r > 5.2:
                color = BRASS if (x + y) % 3 else shade(BRASS, -30)
            elif r < 1.3:
                color = shade(BRASS, 30)
            elif min(angle, math.pi / 3 - angle) * r < 0.55:
                color = shade(BRASS, -45)
            elif lit:
                heat = 1 - r / 6
                color = (255, int(110 + 120 * heat), int(30 + 90 * heat), 255)
            else:
                color = SOOT
            im.putpixel((x, y), color)
    return im


def jaw(gap, dust):
    im = plate(STEEL, 23)
    d = ImageDraw.Draw(im)
    d.rectangle((2, 3, 13, 12), fill=SOOT)
    bone = (206, 204, 190, 255)
    for i, x in enumerate(range(2, 14, 3)):
        top = 3 + (3 - gap) + (i % 2)
        bottom = 12 - (3 - gap) - (i % 2)
        d.rectangle((x, 3, x + 2, top), fill=shade(bone, -30))
        d.line((x + 1, 3, x + 1, top + 1), fill=bone)
        d.rectangle((x, bottom, x + 2, 12), fill=shade(bone, -45))
        d.line((x + 1, bottom - 1, x + 1, 12), fill=shade(bone, -10))
    for x, y in dust:
        im.putpixel((x, y), (232, 150, 72, 255))
    return im


def strip(frames):
    im = Image.new("RGBA", (16, 16 * len(frames)))
    for i, frame in enumerate(frames):
        im.paste(frame, (0, 16 * i))
    return im


def animated(frames, name, frametime):
    save(strip(frames), name)
    (OUT / (name + ".png.mcmeta")).write_text(json.dumps({"animation": {"frametime": frametime}}) + "\n")


def vents(base, seed):
    im = plate(base, seed)
    d = ImageDraw.Draw(im)
    for y in (5, 8, 11):
        d.line((4, y, 11, y), fill=shade(base, -48))
        d.line((4, y + 1, 11, y + 1), fill=shade(base, 22))
    return im


def grate_top():
    im = plate(RUST, 13)
    d = ImageDraw.Draw(im)
    d.ellipse((3, 3, 12, 12), fill=SOOT, outline=shade(BRASS, -20))
    for x in (6, 9):
        d.line((x, 4, x, 11), fill=shade(RUST, -20))
    return im


def hopper_top():
    im = plate(STEEL, 25)
    d = ImageDraw.Draw(im)
    for i, tone in enumerate((-20, -34, -48, -62)):
        d.rectangle((3 + i, 3 + i, 12 - i, 12 - i), fill=shade(STEEL, tone))
    return im


def scree(base, seed):
    """A loose pile of broken stone chips, each lit from the top left."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    chips = [(5, 5), (8, 4), (3, 8), (7, 8), (10, 7), (1, 11), (5, 11), (9, 11), (12, 11)]
    for x, y in chips:
        w, h, tone = rng.randint(3, 4), rng.randint(2, 3), rng.randint(-22, 14)
        x = min(x, 15 - w)
        d.rectangle((x, y, x + w - 1, y + h), fill=shade(base, tone))
        d.line((x, y, x + w - 2, y), fill=shade(base, tone + 45))
        d.line((x, y + h, x + w - 1, y + h), fill=shade(base, tone - 55))
        im.putpixel((x + w - 1, y), (0, 0, 0, 0))
    return im


PANEL = (203, 197, 188)


def slot(d, x, y, big=False):
    grow = 4 if big else 0
    x0, y0, x1, y1 = x - 1 - grow, y - 1 - grow, x + 16 + grow, y + 16 + grow
    d.rectangle((x0, y0, x1, y1), fill=(143, 136, 128))
    d.line((x0, y0, x1, y0), fill=(66, 60, 58))
    d.line((x0, y0, x0, y1), fill=(66, 60, 58))
    d.line((x0, y1, x1, y1), fill=(246, 243, 236))
    d.line((x1, y0, x1, y1), fill=(246, 243, 236))


def panel():
    im = Image.new("RGBA", (256, 256))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, 175, 165), 3, fill=PANEL, outline=(40, 34, 34))
    d.line((3, 1, 172, 1), fill=(246, 243, 236))
    d.line((1, 3, 1, 162), fill=(246, 243, 236))
    d.line((3, 164, 172, 164), fill=(112, 104, 98))
    d.line((174, 3, 174, 162), fill=(112, 104, 98))
    for row in range(3):
        for column in range(9):
            slot(d, 8 + column * 18, 84 + row * 18)
    for column in range(9):
        slot(d, 8 + column * 18, 142)
    # Load gauge: empty on the panel, full in the parts area at u=176.
    d.rectangle((151, 17, 164, 68), fill=(66, 60, 58))
    d.rectangle((152, 18, 163, 67), fill=(38, 34, 40))
    for y in range(50):
        glow = 1 - y / 49
        for x in range(12):
            edge = 0 if 1 < x < 10 else -35
            im.putpixel((176 + x, y), shade((int(168 + 50 * glow), int(112 + 66 * glow), int(48 + 40 * glow)), edge))
        if y % 10 == 9:
            d.line((152, 18 + y, 155, 18 + y), fill=(90, 84, 88))
            d.line((176, y, 179, y), fill=(96, 58, 24))
    return im, d


def flame(im, x0, y0, colors):
    widths = [1, 1, 2, 3, 3, 4, 5, 5, 6, 6, 6, 5, 5, 4]
    lean = [1, 1, 0, 0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0]
    for y, w in enumerate(widths):
        for x in range(7 - w + lean[y], 7 + w + lean[y]):
            inner = y > 5 and abs(x - 6.5) < w - 3
            if 0 <= x < 14:
                im.putpixel((x0 + x, y0 + y), colors[1] if inner else colors[0])


def cinderwheel_screen():
    im, d = panel()
    slot(d, 80, 48)
    flame(im, 81, 31, ((156, 149, 141, 255), (170, 163, 155, 255)))
    flame(im, 188, 0, ((226, 98, 30, 255), (255, 206, 84, 255)))
    return im


def teeth(d, x0, y0, base):
    """Two rows of teeth closing on each other, filled left to right as work goes on."""
    for i in range(0, 26, 4):
        right = min(i + 3, 25)
        d.polygon(((x0 + i, y0), (x0 + right, y0), (x0 + min(i + 2, 25), y0 + 6)), fill=base)
        d.polygon(((x0 + i, y0 + 15), (x0 + right, y0 + 15), (x0 + min(i + 2, 25), y0 + 9)), fill=base)
    d.line((x0, y0 + 7, x0 + 25, y0 + 7), fill=base)
    d.line((x0, y0 + 8, x0 + 25, y0 + 8), fill=base)


def gristjaw_screen():
    im, d = panel()
    slot(d, 56, 35)
    slot(d, 116, 35, big=True)
    teeth(d, 79, 35, (150, 143, 135))
    d.rectangle((188, 0, 213, 15), fill=PANEL)
    teeth(d, 188, 0, (196, 96, 36))
    return im


WOOD = (150, 112, 66)
DARK_WOOD = (104, 74, 44)
STONE = (134, 134, 132)
PLAIN_CANVAS = (222, 214, 194)


def planks(base, seed, boards=4):
    """Wood with the grain running up and down, split into boards."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    width = 16 // boards
    for board in range(boards):
        tone = rng.randint(-8, 8)
        for i in range(width):
            grain = rng.randint(-9, 9)
            for y in range(16):
                if rng.random() < 0.18:
                    grain = rng.randint(-11, 9)
                edge = -30 if i == width - 1 and boards > 1 else 12 if i == 0 and boards > 1 else 0
                im.putpixel((board * width + i, y), shade(base, tone + grain + edge))
        if boards > 1:
            joint = rng.randint(3, 12)
            for i in range(width - 1):
                im.putpixel((board * width + i, joint), shade(base, tone - 28))
    return im


def shaft_side():
    """Four strips, one for each side of the beam, so that its turning shows. Iron bands at both ends."""
    im = planks(WOOD, 41, 1)
    for x in range(16):
        side, across = divmod(x, 4)
        for y in range(16):
            tone = (14, -4, 4, -14)[side] + (10 if across == 0 else -16 if across == 3 else 0)
            banded = y in (1, 2, 13, 14)
            im.putpixel((x, y), shade(STEEL if banded else im.getpixel((x, y)), tone))
    return im


def end_grain():
    im = Image.new("RGBA", (16, 16))
    rng = random.Random(43)
    for y in range(16):
        for x in range(16):
            ring = int(math.hypot(x - 7.5, y - 7.5) * 1.3) % 2
            im.putpixel((x, y), shade(WOOD, (16 if ring else -14) + rng.randint(-5, 5)))
    return im


def iron():
    im = plate(STEEL, 47)
    return im


def rough(base, seed, spread=12):
    rng = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade(base, rng.randint(-spread, spread)))
    for _ in range(9):
        x, y = rng.randrange(15), rng.randrange(15)
        im.putpixel((x, y), shade(base, -36))
        im.putpixel((x + 1, y + 1), shade(base, 22))
    return im


def millstone_face(base, seed):
    """Furrows cut from the eye to the rim, as on a real stone."""
    im = rough(base, seed, 7)
    for arm in range(8):
        turn = arm * math.pi / 4 + 0.2
        for step in range(5, 20):
            r = step / 2
            x, y = int(7.5 + r * math.cos(turn + r / 16) + 0.5), int(7.5 + r * math.sin(turn + r / 16) + 0.5)
            if 0 <= x < 16 and 0 <= y < 16:
                im.putpixel((x, y), shade(base, -38))
    return im


def millstone_side():
    im = rough(STONE, 53, 8)
    for x in range(16):
        im.putpixel((x, 0), shade(STONE, 26))
        im.putpixel((x, 15), shade(STONE, -40))
        im.putpixel((x, 7), shade(STONE, -30))
        im.putpixel((x, 8), shade(STONE, 14))
    for y0, joints in ((1, (4, 12)), (9, (0, 8))):
        for x in joints:
            for y in range(y0, y0 + 6):
                im.putpixel((x, y), shade(STONE, -30))
    return im


def framed(seed, middle):
    """Boards inside a darker frame with iron corners."""
    im = planks(WOOD, seed)
    for i in range(16):
        for depth in range(2):
            tone = 10 if depth == 0 else -10
            for x, y in ((i, depth), (depth, i), (i, 15 - depth), (15 - depth, i)):
                im.putpixel((x, y), shade(DARK_WOOD, tone + (i * 7 % 5) - 2))
    for x in (0, 1, 2, 13, 14, 15):
        for y in (0, 1, 2, 13, 14, 15):
            im.putpixel((x, y), shade(STEEL, 18 if (x + y) % 3 == 0 else -4))
    middle(im)
    return im


def bearing(im):
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 4.6:
                im.putpixel((x, y), shade(STEEL, 20 if r > 3.5 and x + y < 15 else -24 if r > 3.5 else -52))


def lamp(on):
    def draw(im):
        bearing(im)
        d = ImageDraw.Draw(im)
        color = (232, 58, 40, 255) if on else (92, 24, 22, 255)
        d.rectangle((7, 12, 8, 13), fill=color)
        d.rectangle((7, 2, 8, 3), fill=color)
    return draw


DYES = {"white": (236, 238, 236), "orange": (236, 122, 26), "magenta": (190, 72, 180), "light_blue": (76, 170, 214),
        "yellow": (244, 196, 48), "lime": (122, 186, 34), "pink": (232, 144, 172), "gray": (74, 80, 84),
        "light_gray": (150, 150, 142), "cyan": (28, 142, 146), "purple": (124, 46, 172), "blue": (58, 66, 160),
        "brown": (118, 76, 44), "green": (90, 114, 30), "red": (164, 42, 36), "black": (34, 34, 40)}


def rope_item():
    """A coil with one loose end."""
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    light, mid, dark = (196, 160, 104, 255), (164, 128, 80, 255), (108, 80, 46, 255)
    for inset, color in ((0, dark), (1, light), (2, mid), (3, dark)):
        d.ellipse((2 + inset, 2 + inset, 13 - inset, 12 - inset), outline=color)
    for x, y in ((4, 3), (9, 3), (12, 6), (11, 10), (6, 11), (3, 8)):
        im.putpixel((x, y), mid)
    for x, y in ((11, 11), (12, 12), (13, 13), (14, 13)):
        im.putpixel((x, y), light)
        im.putpixel((x, min(15, y + 1)), dark)
    d.line((7, 1, 7, 5), fill=dark)
    d.line((8, 1, 8, 5), fill=light)
    return im


def sail(canvas=None):
    """Canvas behind a lattice of laths, with the beam up the middle."""
    CANVAS = canvas or PLAIN_CANVAS
    rng = random.Random(61)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            fold = 7 * math.sin(x * 1.1 + y * 0.35)
            im.putpixel((x, y), shade(CANVAS, int(fold) + rng.randint(-4, 4)))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y % 4 == 1:
                im.putpixel((x, y), shade(WOOD, 14 if x == 0 or y % 4 == 1 else -14))
            elif y % 4 == 2:
                im.putpixel((x, y), shade(CANVAS, -34))
    return im


def flour():
    """A tied sack, open at the top, with flour showing."""
    im = Image.new("RGBA", (16, 16))
    rng = random.Random(67)
    rows = {3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (5, 10), 7: (4, 11), 8: (3, 12), 9: (2, 13), 10: (2, 13), 11: (2, 13),
            12: (2, 13), 13: (3, 12)}
    sack = (188, 152, 104)
    for y, (left, right) in rows.items():
        for x in range(left, right + 1):
            tone = 18 - (x - left) * 4 + rng.randint(-5, 5)
            color = shade(sack, tone)
            if y <= 4:
                color = shade((244, 240, 228), rng.randint(-10, 6))
            elif y == 6:
                color = shade((120, 84, 48), 0)
            if x in (left, right) or y == 13:
                color = shade(sack, -62)
            im.putpixel((x, y), color)
    for x in range(6, 10):
        im.putpixel((x, 2), shade((250, 247, 238), -14))
    for x, y in ((6, 9), (7, 10), (8, 10), (9, 9), (7, 8), (8, 8)):
        im.putpixel((x, y), shade(sack, -34))
    return im


def saw_front(picture):
    """The bench's front board, with what it is set to cut inlaid in light wood."""
    im = planks(WOOD, 61)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 1), fill=shade(DARK_WOOD, 6))
    d.rectangle((0, 14, 15, 15), fill=shade(DARK_WOOD, -6))
    d.rectangle((3, 3, 12, 12), fill=shade(DARK_WOOD, -16))
    d.line((3, 3, 12, 3), fill=shade(DARK_WOOD, -34))
    for box in picture:
        d.rectangle(box, fill=(206, 172, 112, 255))
        d.line((box[0], box[3], box[2], box[3]), fill=(158, 122, 72, 255))
    return im


SAW_PICTURES = {"planks": [(4, 4, 11, 5), (4, 7, 11, 8), (4, 10, 11, 11)], "slabs": [(4, 8, 11, 11)],
                "stairs": [(8, 4, 11, 7), (4, 8, 11, 11)], "sticks": [(4, 5, 5, 11), (7, 4, 8, 11), (10, 5, 11, 11)]}


def saw_top():
    """Bench boards with three slots for the blades and a little sawdust."""
    im = planks(WOOD, 62)
    d = ImageDraw.Draw(im)
    for x in (4, 7, 11):
        d.rectangle((x, 3, x + (1 if x == 7 else 0), 12), fill=(48, 36, 26, 255))
    rng = random.Random(63)
    for _ in range(16):
        im.putpixel((rng.randrange(2, 14), rng.randrange(2, 14)), (222, 192, 134, 255))
    return im


def saw_blade():
    """Steel with teeth down both edges; the space between the teeth is clear."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(4):
            if x in (0, 3) and y % 2:
                continue
            im.putpixel((x, y), shade((168, 174, 178), 18 if x == 1 else -8 - 10 * (x in (0, 3))))
    return im


def belt_top():
    """Worn leather, stitched down both edges."""
    im = rough((92, 66, 50), 71, 7)
    for y in range(16):
        im.putpixel((2, y), shade((92, 66, 50), 34 if y % 3 else -20))
        im.putpixel((13, y), shade((92, 66, 50), 34 if y % 3 else -20))
    return im


def bellows_leather():
    """Soft folds, darker in the creases."""
    base = (134, 84, 54)
    im = rough(base, 73, 6)
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade(im.getpixel((x, y)), (12, 2, -12, -30)[y % 4]))
    return im


def rope():
    """Strands laid round each other."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade((168, 134, 84), (22, 6, -14, -36)[(x + y) % 4]))
    return im


def parts():
    save(rope(), "block/rope")
    save(bellows_leather(), "block/bellows_leather")
    save(belt_top(), "block/belt_top")
    save(planks(DARK_WOOD, 72, 1), "block/belt_slat")
    for name, picture in SAW_PICTURES.items():
        save(saw_front(picture), "block/sawmill_" + name)
    save(saw_top(), "block/sawmill_top")
    save(saw_blade(), "block/saw_blade")
    save(shaft_side(), "block/shaft")
    save(end_grain(), "block/shaft_end")
    save(planks(WOOD, 42), "block/gear_wood")
    save(planks(DARK_WOOD, 44), "block/dark_wood")
    save(iron(), "block/iron_fitting")
    save(framed(45, bearing), "block/gearbox")
    save(framed(46, lamp(False)), "block/clutch")
    save(framed(46, lamp(True)), "block/clutch_powered")
    save(millstone_side(), "block/millstone_side")
    save(millstone_face(STONE, 54), "block/millstone_bed")
    save(millstone_face((156, 154, 148), 55), "block/runner_stone")
    save(rough((150, 148, 142), 56), "block/runner_stone_side")
    save(sail(), "block/sail")
    for color, dye in DYES.items():
        save(sail(dye), f"block/{color}_sail")
    save(rope_item(), "item/rope")
    save(planks((62, 46, 34), 79, 4), "gui/advancements/backgrounds/machina")
    save(flour(), "item/flour")


def main():
    parts()
    save(wheel(False, 0), "block/cinderwheel_front")
    animated([wheel(True, i * math.pi / 12) for i in range(4)], "block/cinderwheel_front_lit", 3)
    save(vents(RUST, 12), "block/cinderwheel_side")
    save(grate_top(), "block/cinderwheel_top")
    save(jaw(3, ()), "block/gristjaw_front")
    animated([jaw(3, ((5, 8), (9, 7))), jaw(2, ((4, 8), (10, 8))), jaw(1, ((7, 7), (8, 8))), jaw(2, ((6, 7), (11, 8)))],
             "block/gristjaw_front_lit", 3)
    save(vents(STEEL, 24), "block/gristjaw_side")
    save(hopper_top(), "block/gristjaw_top")
    save(scree((196, 160, 134), 3), "item/iron_scree")
    save(scree((206, 108, 72), 4), "item/copper_scree")
    save(scree((226, 178, 58), 5), "item/gold_scree")
    save(cinderwheel_screen(), "gui/container/cinderwheel")
    save(gristjaw_screen(), "gui/container/gristjaw")


main()

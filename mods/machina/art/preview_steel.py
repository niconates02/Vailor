"""Draws the steelworks to preview_steel.png: the tower whole and layer by layer, the converter upright, blown and tipped over,
the machines, and the steels beside iron and diamond on a hotbar and as armor.

Run from anywhere: python preview_steel.py [folder]. Vanilla's own pictures come from .mc-sources and are not copied into the mod.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import preview_mills as blocks
from make_metal import ARMOR, GEAR, NS, TOOLS
from make_metal_textures import OUT
from preview import Scene, move, rot
from preview_metal import BACK, VANILLA, flat, tinted, worn

STEELS = [g["id"] for g in GEAR if g["id"].endswith("steel")]
KINDS = (*TOOLS, *ARMOR)
FONT = None


def tower(height, lit, cut=None):
    """Its front is north. cut: only so many layers, without the mouth."""
    states = {}
    for y in range(cut or height):
        for x in range(3):
            for z in range(3):
                if (x, z) != (1, 1):
                    states[(x, y, z)] = "minecraft:bricks"
    states[(1, 0, 0)] = NS + f"tower_hearth[facing=north,lit={str(lit).lower()},done=false]"
    if not cut:
        states[(1, height - 1, 1)] = NS + f"tower_mouth[fill=2,lit={str(lit).lower()}]"
    return states


def scene(states):
    s = Scene()
    for at, state in states.items():
        hidden = [side for side in blocks.SIDES.values() if tuple(np.add(at, side)) in states and "mouth" not in states[tuple(np.add(at, side))]]
        blocks.add(s, state, move(*at), hidden if "bricks" in state else ())
    return s


def bellows(s, at):
    """Behind the tower or the converter, blowing north."""
    blocks.add(s, NS + "bellows[facing=north]", move(*at))
    s.add("moving/bellows_fold", move(*at) @ move(0, 0.05, 0))
    s.add("moving/bellows_lid", move(*at) @ move(0, 0.12, 0))


def converter(s, at, tilt=0.0, color=None):
    blocks.add(s, NS + "converter[facing=north]", move(*at))
    middle = move(*(np.array(at) + 0.5))
    s.add("moving/shaft", middle @ rot("z", -90) @ move(-0.5, -0.5, -0.5))
    pose = middle @ rot("x", -118 * tilt) @ move(-0.5, -0.5, -0.5)
    s.add("moving/converter_vessel", pose)
    if color:
        im = tinted(color, 0)
        im[..., :3] /= 0.8
        pts = [(pose @ np.array((a, 13 / 16, b, 1)))[:3] for a, b in ((0.31, 0.31), (0.31, 0.69), (0.69, 0.31))]
        s.quads.append((pts, (5, 5, 11, 11), np.minimum(im, 255)))


def vanilla(name):
    return Image.open(VANILLA / f"item/{name}.png").convert("RGBA")


def main(folder):
    sheet = Image.new("RGB", (1300, 1240), BACK)
    d = ImageDraw.Draw(sheet)

    def put(im, x, y, zoom=1):
        im = im.resize((im.width * zoom, im.height * zoom), Image.Resampling.NEAREST).convert("RGBA")
        sheet.paste(im, (x, y), im)

    def draw(s, x, y, size, scale, look, yaw=-215, pitch=24):
        put(s.draw(size, yaw, pitch, scale, look, BACK), x, y)
    s = scene(tower(5, True))
    bellows(s, (1, 0, 3))
    draw(s, 0, 0, (330, 430), 54, (1.5, 2.6, 1.8))
    draw(scene(tower(7, False)), 330, 0, (270, 430), 44, (1.5, 3.5, 1.5), pitch=35)
    for i, cut in enumerate((1, 2, 4)):
        draw(scene(tower(5, False, cut)), 600 + i * 230, 0, (230, 250), 44, (1.5, cut / 2, 1.5), pitch=35)
    for i, (tilt, color) in enumerate(((0, None), (0, (0xE8, 0x64, 0x1A)), (0, (0xFF, 0xF6, 0xC8)), (0.5, (0xFF, 0xF6, 0xC8)), (1, (0xFF, 0xF6, 0xC8)))):
        s = Scene()
        converter(s, (0, 0, 0), tilt, color)
        draw(s, 600 + i * 140, 250, (140, 180), 84, (0.5, 0.6, 0.4), pitch=38)
    more(sheet, draw, put)

    top = 640
    for y, id in enumerate(STEELS):
        for x, kind in enumerate((*KINDS, "ingot", "nugget")):
            put(flat(f"{id}_{kind}"), 6 + x * 56, top + y * 56, 3)
        put(flat(f"{id}_plate"), 230 + y * 56, top + 168, 3)
        put(Image.open(OUT / f"block/{id}_block.png").convert("RGBA"), 6 + 12 * 56, top + y * 56, 3)
        put(worn(id), 760 + y * 180, top - 10, 4)
    for x, name in enumerate(("pig_iron_ingot", "pig_iron_nugget")):
        put(flat(name), 6 + x * 56, top + 168, 3)
    put(Image.open(OUT / "block/pig_iron_block.png").convert("RGBA"), 118, top + 168, 3)
    top += 240
    d.rectangle((0, top, 1300, top + 360), fill=(32, 32, 34))
    order = ["iron", "pig_iron", "steel", "silicon_iron", "silver", "diamond_steel", "emerald_silver", "diamond", "netherite_steel", "netherite", "netherite_silver"]
    for y, kind in enumerate(("ingot", "pickaxe", "sword", "chestplate")):
        x = 0
        for id in order:
            if (OUT / f"item/{id}_{kind}.png").exists():
                im = flat(f"{id}_{kind}")
            elif (VANILLA / f"item/{id}_{kind}.png").exists():
                im = vanilla(f"{id}_{kind}")
            else:
                x += 1
                continue
            for zoom, left in ((1, 8), (2, 270), (3, 740)):
                step = 18 * zoom - (zoom > 2) * 4
                put(im, left + x * step, top + 10 + y * 56, zoom)
            x += 1
    sheet.save(Path(folder) / "preview_steel.png")


def more(sheet, draw, put):
    """The machines that work metal."""
    for i, lift in enumerate((0, 0.5, 1)):
        s = Scene()
        blocks.add(s, NS + "trip_hammer[facing=north]", np.eye(4))
        s.add("moving/hammer_cam", move(0.5, 0.5, 0.5) @ rot("z", -90) @ rot("y", 100 * lift) @ move(-0.5, -0.5, -0.5))
        hinge = np.array((0.5, 12 / 16, 14 / 16))
        s.add("moving/hammer", move(*hinge) @ rot("x", 24 * lift) @ move(*-hinge))
        draw(s, 10 + i * 150, 440, (150, 190), 92, (0.5, 0.5, 0.5), pitch=28)
    s = Scene()
    blocks.add(s, NS + "rolling_mill[facing=north]", np.eye(4))
    for up, turn in ((0, 20), (5 / 16, -20)):
        s.add("moving/roller", move(0.5, 0.5 + up, 0.5) @ rot("z", -90) @ rot("y", turn) @ move(-0.5, -0.5, -0.5))
    draw(s, 470, 440, (150, 190), 92, (0.5, 0.5, 0.5), pitch=28)
    s = Scene()
    blocks.add(s, NS + "wash_trough[facing=north,wet=true]", np.eye(4))
    draw(s, 620, 440, (150, 190), 92, (0.5, 0.4, 0.5), pitch=38)
    for y, form in enumerate(("{}_scree", "washed_{}_scree", "roasted_{}_scree")):
        for x, id in enumerate(("copper", "iron", "gold", "tin", "nickel", "silver")):
            put(flat(form.format(id)), 780 + x * 56, 450 + y * 56, 3)
            put(flat(form.format(id)), 1130 + x * 20, 450 + y * 20)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent)

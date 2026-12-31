"""Draws Metallurgy Expanded on two sheets. preview_metal.png: items flat, blocks and furnaces as they stand.
preview_alloys.png: the ten alloys side by side, on a dark hotbar at real size, as trims and as armor.

Run from anywhere: python preview_metal.py [folder]. Vanilla's stone and campfire come from .mc-sources and are not copied into the mod.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

import preview_mills as blocks
from make_metal import ARMOR, GEAR, METALS, MINED, NS, TOOLS
from make_metal_textures import OUT, shades
from preview import Scene, move

BACK = (139, 139, 139)
ZOOM = 4
CELL = 16 * ZOOM + 8


def flat(name):
    return Image.open(OUT / f"item/{name}.png").convert("RGBA")


def tinted(color, glow):
    """The melt, colored like CrucibleRenderer does it."""
    im = np.asarray(Image.open(OUT / "block/melt.png").convert("RGBA").crop((0, 0, 16, 16)), dtype=float).copy()
    tone = np.array(color) * (1 - glow) + np.array((0xFF, 0x7A, 0x1C)) * glow
    im[..., :3] *= np.minimum(255, tone * (1.08 if glow else 0.8)) / 255
    return im


def melt(scene, at, color, height, glow):
    x, y, z = at
    pts = [np.array((x + a, y + height, z + b)) for a, b in ((0.25, 0.25), (0.25, 0.75), (0.75, 0.25))]
    scene.quads.append((pts, (4, 4, 12, 12), tinted(color, glow)))


def stand(states, look, size, scale, melts=(), yaw=-35, pitch=30):
    s = Scene()
    for at, state in states.items():
        blocks.add(s, state, move(*at))
    # What is laid over a block is drawn after it in the game. Here it has to lie a hair higher.
    for pts, _, tex in s.quads:
        if tex[..., 3].min() < 1:
            out = np.cross(pts[1] - pts[0], pts[2] - pts[0])
            for p in pts:
                p += out * 0.002
    for m in melts:
        melt(s, *m)
    return s.draw(size, yaw, pitch, scale, look, BACK)


def worn(id):
    """A figure in the armor, from the front and from behind."""
    outer = Image.open(OUT / f"entity/equipment/humanoid/{id}.png").convert("RGBA")
    inner = Image.open(OUT / f"entity/equipment/humanoid_leggings/{id}.png").convert("RGBA")
    both = Image.new("RGBA", (40, 34))
    skin = (110, 84, 68, 255)
    for turn, x in ((0, 1), (1, 21)):
        d = ImageDraw.Draw(both)
        d.rectangle((x + 4, 0, x + 11, 7), fill=skin)
        d.rectangle((x, 8, x + 15, 19), fill=skin)
        d.rectangle((x + 4, 20, x + 11, 31), fill=(70, 62, 90, 255))
        for im in (inner, outer):
            def part(u, v, w, h, depth, px, py, mirror=False):
                left = u + depth + (w + depth if turn else 0)
                piece = im.crop((left, v + depth, left + w, v + depth + h))
                both.alpha_composite(piece.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if mirror else piece, (px, py))
            part(0, 16, 4, 12, 4, x + 4, 20)
            part(0, 16, 4, 12, 4, x + 8, 20, True)
            part(16, 16, 8, 12, 4, x + 4, 8)
            if im is outer:
                part(40, 16, 4, 12, 4, x, 8)
                part(40, 16, 4, 12, 4, x + 12, 8, True)
                part(0, 0, 8, 8, 8, x + 4, 0)
                part(32, 0, 8, 8, 8, x + 4, 0)
    return both


VANILLA = Path(__file__).resolve().parents[3] / ".mc-sources/minecraft-client/assets/minecraft/textures"


def trimmed(piece, palette):
    """A vanilla iron piece with a trim, painted the way the game does it."""
    base = [p[:3] for p in Image.open(VANILLA / "palettes/trim_base.png").convert("RGBA").getdata()]
    tones = list(Image.open(palette).convert("RGBA").getdata())
    mask = Image.open(VANILLA / f"trims/items/{piece}_trim.png").convert("RGBA")
    over = Image.new("RGBA", mask.size)
    over.putdata([tones[base.index(p[:3])][:3] + (p[3],) if p[3] and p[:3] in base else (0, 0, 0, 0) for p in mask.getdata()])
    im = Image.open(VANILLA / f"item/iron_{piece}.png").convert("RGBA")
    im.alpha_composite(over)
    return im


def alloys(folder):
    names = [g["id"] for g in GEAR]
    kinds = (*TOOLS, *ARMOR, "ingot", "nugget")
    width = len(kinds) * 56 + 160
    sheet = Image.new("RGB", (width, len(names) * 56 + 660), BACK)

    def put(im, x, y, zoom):
        im = im.resize((im.width * zoom, im.height * zoom), Image.Resampling.NEAREST)
        sheet.paste(im, (x, y), im)
    for y, id in enumerate(names):
        for x, kind in enumerate(kinds):
            put(flat(f"{id}_{kind}"), 6 + x * 56, 6 + y * 56, 3)
        put(Image.open(OUT / f"block/{id}_block.png").convert("RGBA"), 6 + len(kinds) * 56, 6 + y * 56, 3)
    top = len(names) * 56 + 8
    d = ImageDraw.Draw(sheet)
    d.rectangle((0, top, width, top + 330), fill=(32, 32, 34))
    bars = [[f"{id}_{kind}" for id in names] for kind in ("ingot", "pickaxe", "sword", "chestplate")]
    for y, bar in enumerate(bars):
        for x, name in enumerate(bar):
            for zoom, left in ((1, 8), (2, 290)):
                step = 20 * zoom
                d.rectangle((left + x * step, top + 8 + y * 42, left + (x + 1) * step - 2, top + 8 + y * 42 + step - 2), outline=(96, 96, 96))
                put(flat(name), left + x * step + zoom, top + 9 + y * 42, zoom)
    for y, piece in enumerate(("helmet", "chestplate", "leggings", "boots")):
        for x, id in enumerate(names):
            put(trimmed(piece, OUT / f"palettes/trim/{id}.png"), 8 + x * 40, top + 180 + y * 36, 2)
    for i, id in enumerate(names):
        put(worn(id), 6 + i % 5 * 130, top + 340 + i // 5 * 106, 3)
    sheet.save(folder / "preview_alloys.png")


def main():
    folder = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent
    alloys(folder)
    rows = [[f"{g['id']}_{k}" for k in (*TOOLS, *ARMOR)] + [f"{g['id']}_ingot", f"{g['id']}_nugget"] for g in GEAR[:3]]
    rows += [[f"raw_{m}", f"{m}_scree", f"{m}_ingot", f"{m}_nugget"] for m in MINED]
    width = 12 * CELL + 8
    flats = 6 * CELL + 8
    sheet = Image.new("RGB", (width, flats + 150 + 300 + 330 + 26), BACK)
    for y, row in enumerate(rows):
        for x, name in enumerate(row):
            im = flat(name).resize((16 * ZOOM,) * 2, Image.Resampling.NEAREST)
            sheet.paste(im, (8 + x * CELL, 8 + y * CELL), im)
    for x, name in enumerate(("slag", "muddled_metal")):
        im = flat(name).resize((16 * ZOOM,) * 2, Image.Resampling.NEAREST)
        sheet.paste(im, (8 + (5 + x) * CELL, 8 + 3 * CELL), im)
    # The same at the size they have in a chest at GUI scale 2.
    for y, row in enumerate(rows):
        for x, name in enumerate(row):
            im = flat(name).resize((32, 32), Image.Resampling.NEAREST)
            if y > 2:
                sheet.paste(im, (8 + 5 * CELL + 36 * x, 8 + 4 * CELL + 36 * (y - 3)), im)
            else:
                small = flat(name)
                sheet.paste(small, (8 + 8 * CELL + 20 * x, 8 + 4 * CELL + 20 * y), small)
    names = [n for m in MINED for n in (f"{m}_ore", f"deepslate_{m}_ore", f"raw_{m}_block")] + [f"{m}_block" for m in METALS[:len(MINED) + 3]] + ["slag_bricks", "slag_gravel"]
    states = {(i % 9 * 1.25, -(i // 9) * 1.25, 0): NS + n for i, n in enumerate(names)}
    sheet.paste(stand(states, (5.5, -0.1, 0.5), (width, 150), 58, yaw=0, pitch=0), (0, flats))

    metal = {k: v[3] for k, v in shades().items()}
    low, high = NS + "bloomery[half=lower,facing=south,lit={0},done={1}]", NS + "bloomery[half=upper,facing=south,lit={0},done={1},layers={2}]"
    for i, (lit, done, layers) in enumerate((("false", "false", 3), ("false", "false", 8), ("true", "false", 8), ("false", "true", 0))):
        states = {(0, 0, 0): low.format(lit, done), (0, 1, 0): high.format(lit, done, layers)}
        sheet.paste(stand(states, (0.5, 1, 0.5), (150, 300), 88, yaw=-30, pitch=40), (i * 150, flats + 150))
    states = {(0, 0, 0): NS + "slag_brick_stairs[facing=north,half=bottom,shape=straight]", (1, 0, 0): NS + "slag_brick_slab[type=bottom]",
              (2.3, 0, 0): NS + "slag_brick_wall[up=true,north=none,south=none,east=none,west=none]"}
    sheet.paste(stand(states, (1.6, 0.5, 0.5), (width - 600, 300), 70, yaw=-25), (600, flats + 150))
    for i, (id, level, glow) in enumerate((("bronze", 0.6, 0.38), ("rose_gold", 0.7, 0.38), ("sterling_silver", 0.65, 0.36), ("tin", 0.5, 0.1), ("bronze", 0.6, 0))):
        states = {(0, 0, 0): "minecraft:campfire[facing=north,lit=true]", (0, 1, 0): NS + "crucible"}
        sheet.paste(stand(states, (0.5, 0.9, 0.5), (144, 330), 88, [((0, 1, 0), metal[id], level, glow)], yaw=-30, pitch=52), (i * 144, flats + 450))
    for i, row in enumerate(GEAR[:3]):
        im = worn(row["id"]).resize((120, 102), Image.Resampling.NEAREST)
        sheet.paste(im, (width - 130, flats + 455 + i * 106), im)
    sheet.save(folder / "preview_metal.png")


if __name__ == "__main__":
    main()

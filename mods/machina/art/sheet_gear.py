"""Two labelled sheets of the metal gear beside the game's own: docs/screenshots/metal_gear_tools.png and metal_gear_armor_icons.png.

Run from anywhere: python sheet_gear.py. The game's items come from .mc-sources and are only shown for comparison.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from make_metal_textures import OUT
from metal_gear import FAMILY

ROOT = Path(__file__).resolve().parents[3]
VANILLA = ROOT / ".mc-sources/minecraft-client/assets/minecraft/textures/item"
STYLE = {"crested": "crested helmet, muscled plate", "knight": "knight's plate with visor", "brigandine": "kettle hat, brigandine", "mail": "mail with plates over it",
         "ornate": "light ornate plate", "heavy": "heavy plate, like netherite"}
ZOOM, LEFT, STEP = 5, 330, 92


def sheet(kinds, vanilla, name):
    rows = [("Minecraft: " + n, VANILLA, n) for n in vanilla]
    rows += [(id.replace("_", " ").capitalize(), OUT / "item", id) for family in STYLE for id in FAMILY if FAMILY[id] == family]
    im = Image.new("RGB", (LEFT + len(kinds) * STEP, len(rows) * STEP), (139, 139, 139))
    d = ImageDraw.Draw(im)
    big, small = (ImageFont.truetype("arial.ttf", size) for size in (24, 17))
    for y, (label, folder, id) in enumerate(rows):
        if y < 4:
            d.rectangle((0, y * STEP, im.width, (y + 1) * STEP), fill=(118, 118, 118))
        d.text((12, y * STEP + 20), label, font=big, fill=(255, 255, 255))
        if id in FAMILY and "helmet" in kinds:
            d.text((12, y * STEP + 50), STYLE[FAMILY[id]], font=small, fill=(225, 225, 225))
        for x, kind in enumerate(kinds):
            picture = Image.open(folder / f"{id}_{kind}.png").convert("RGBA").resize((16 * ZOOM,) * 2, Image.Resampling.NEAREST)
            im.paste(picture, (LEFT + x * STEP + 6, y * STEP + 6), picture)
    im.save(ROOT / "docs/screenshots" / name)


if __name__ == "__main__":
    sheet(("sword", "spear", "axe", "pickaxe", "shovel", "hoe"), ("iron", "copper", "diamond", "netherite"), "metal_gear_tools.png")
    sheet(("helmet", "chestplate", "leggings", "boots"), ("iron", "copper", "golden", "netherite"), "metal_gear_armor_icons.png")

"""Draws one house, or all, from two sides: python look.py name..."""
import sys
from pathlib import Path
from PIL import Image
import voxel, houses
from builder import Town, settle
HERE = Path(__file__).resolve().parent
voxel.setup(HERE.parents[3] / ".mc-sources/vanilla-assets/assets/minecraft", HERE.parent.parent / "src/main/resources")
def picture(name, size=(620, 560), scale=30):
    t = Town(); h, *_ = getattr(houses, name)(t)
    b = dict(t.blocks)
    xs, zs = [p[0] for p in b], [p[2] for p in b]
    for x in range(min(xs) - 3, max(xs) + 4):
        for z in range(min(zs) - 3, max(zs) + 4):
            b.setdefault((x, -61, z), "minecraft:grass_block[snowy=false]")
    w = settle(b); mid = ((min(xs) + max(xs)) / 2 + .5, -55, (min(zs) + max(zs)) / 2 + .5)
    face = 0 if h.front == "south" else 180
    return [voxel.draw(w, size, face + y, 22, scale, mid) for y in (-32, 148)]
if __name__ == "__main__":
    out = sys.argv[1]; names = sys.argv[2:]
    shots = [picture(n) for n in names]
    im = Image.new("RGB", (620 * 2, 560 * len(names)))
    for i, s in enumerate(shots):
        for j, p in enumerate(s): im.paste(p, (620 * j, 560 * i))
    im.save(out)

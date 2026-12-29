"""Draws every Harvest texture from scratch. Run: python art/make_textures.py [preview.png]"""
import random
import sys
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/vailor_harvest/textures"
PALETTE = {
    ".": (0, 0, 0, 0),
    # wickroot flesh, dark to light
    "a": (92, 74, 88, 255), "b": (146, 122, 132, 255), "c": (196, 174, 170, 255), "d": (228, 212, 198, 255),
    # ember tip
    "e": (168, 70, 24, 255), "f": (232, 132, 36, 255), "g": (255, 206, 96, 255),
    # frond, dark to light
    "h": (24, 52, 54, 255), "i": (38, 82, 78, 255), "j": (62, 120, 104, 255),
    # bowl wood
    "k": (58, 38, 26, 255), "l": (92, 62, 40, 255), "m": (126, 90, 58, 255),
    # raw broth / cooked pottage
    "n": (176, 168, 150, 255), "o": (206, 200, 182, 255),
    "p": (170, 92, 30, 255), "q": (212, 130, 44, 255),
    # seeds and compost
    "r": (44, 32, 40, 255), "s": (74, 54, 62, 255),
    "t": (38, 28, 22, 255), "u": (62, 46, 34, 255), "v": (88, 68, 48, 255),
}
sheets = {}


def save(folder, name, image):
    path = OUT / folder / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    sheets[name] = image


def draw(folder, name, rows):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, key in enumerate(row):
            image.putpixel((x, y), PALETTE[key])
    save(folder, name, image)


def plant(stage):
    """Leaning fronds around wick stalks; the wicks light up as the plant ripens."""
    rng = random.Random(40 + stage)
    image = Image.new("RGBA", (16, 16))
    height = (4, 7, 10, 13)[stage]

    def dot(x, y, key):
        if 0 <= x < 16 and 0 <= y < 16:
            image.putpixel((x, y), PALETTE[key])

    for base in (1, 4, 7, 10, 13):
        lean = rng.choice((-1, 1))
        tall = height - rng.randrange(0, 3)
        for step in range(tall):
            x = base + (lean if step > tall * 0.45 else 0) + (lean if step > tall * 0.8 else 0)
            key = "h" if step < tall * 0.35 else "i" if step < tall * 0.75 else "j"
            dot(x, 15 - step, key)
            if step % 3 == 1 and stage:
                dot(x - lean, 15 - step, "h")
                dot(x + lean, 14 - step, "j")
    if stage >= 2:
        for x in (3, 8, 12):
            tall = height - rng.randrange(0, 3)
            for step in range(tall):
                dot(x, 15 - step, "b" if step < tall // 2 else "c")
            dot(x, 15 - tall, "e" if stage == 2 else "f")
            if stage == 3:
                dot(x, 14 - tall, "g")
                dot(x + 1, 15 - tall, "e")
        if stage == 3:
            for x in (2, 7, 11):
                for dx, key in enumerate("bcdb"):
                    dot(x + dx, 15, key)
                dot(x + 1, 14, "c")
                dot(x + 2, 14, "d")
    save("block", f"wickroot_stage{stage}", image)


for s in range(4):
    plant(s)

draw("item", "wickroot", [
    "...........g....",
    "..........gf....",
    "..........fe....",
    ".....jj..cb.....",
    "......ijcdb.....",
    "....jiihcdb.....",
    "......hcddcb....",
    ".....bcddccb....",
    "....bcdddccba...",
    "....bcddccbba...",
    "....bcdccbba....",
    "....abccbba.....",
    "...abbbbaa......",
    "..aba.aa........",
    ".aa.............",
    "................"])
draw("item", "wickroot_seeds", [
    "................",
    "................",
    "....f...........",
    "...rsr..........",
    "...rsr....f.....",
    "....r....rsr....",
    ".........rsr....",
    "......f...r.....",
    ".....rsr........",
    ".....rsr....f...",
    "..f...r....rsr..",
    ".rsr.......rsr..",
    ".rsr....f...r...",
    "..r....rsr......",
    ".......rsr......",
    "........r......."])
draw("item", "compost", [
    "................",
    "................",
    "................",
    "................",
    ".......uv.......",
    "......uvvu......",
    ".....tuuvju.....",
    "....tuvuuuut....",
    "....uuutvuuu....",
    "...tuijuuvuut...",
    "...uvuuutuuvu...",
    "..tuuutuvucuut..",
    "..uuvuuuuutuvu..",
    ".tuutucuuvuuuut.",
    ".ttutttuuttuttt.",
    "................"])


def bowl(name, dark, light, garnish, steam):
    """D and L are the filling, G its garnish, S the steam."""
    rows = [
        "......S...S.....",
        ".....S...S......",
        "......S...S.....",
        "................",
        "....llllllll....",
        "..llDDDDDDDDll..",
        ".lDLLcGLLLdcLDl.",
        ".lLdcLLLGLLcbLl.",
        ".mlDLLdcLLLGDlm.",
        ".kmmlDDDDDDlmmk.",
        ".kmmmllllllmmmk.",
        "..kmmmmmmmmmmk..",
        "..klmmmmmmmmlk..",
        "...kllmmmmllk...",
        "....kkllllkk....",
        "......kkkk......"]
    fill = str.maketrans({"D": dark, "L": light, "G": garnish, "S": steam})
    draw("item", name, [row.translate(fill) for row in rows])


bowl("raw_wickroot_pottage", "n", "o", "j", ".")
bowl("wickroot_pottage", "p", "q", "g", "o")

if len(sys.argv) > 1:
    preview = Image.new("RGBA", (len(sheets) * 136, 136), (110, 130, 110, 255))
    for n, image in enumerate(sheets.values()):
        big = image.resize((128, 128), Image.NEAREST)
        preview.paste(big, (n * 136 + 4, 4), big)
    preview.save(sys.argv[1])

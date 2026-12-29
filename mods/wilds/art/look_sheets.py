"""Puts the strips of `./gradlew :wilds:previewModels -Plooks=<folder>` together, for looking at them side by side.
python art/look_sheets.py out.png strip.png strip.png ...            one below the other
python art/look_sheets.py --compare out.png beforeFolder afterFolder name name ...   before above after, first row only"""
import sys
from PIL import Image, ImageDraw


def stack(images, out):
    sheet = Image.new("RGB", (max(i.width for i in images), sum(i.height for i in images)))
    y = 0
    for image in images:
        sheet.paste(image, (0, y))
        y += image.height
    sheet.save(out)


def compare(out, before, after, names):
    rows = []
    for name in names:
        for folder, word in ((before, "BEFORE"), (after, "AFTER")):
            strip = Image.open(f"{folder}/{name}.png")
            cell = strip.width // 7
            row = Image.new("RGB", (strip.width, cell + (6 if folder == after else 0)), (40, 40, 40))
            row.paste(strip.crop((0, 0, strip.width, cell)), (0, 0))
            ImageDraw.Draw(row).text((6, cell - 16), f"{word} {name}", fill=(0, 0, 0))
            rows.append(row)
    stack(rows, out)


if __name__ == "__main__":
    if sys.argv[1] == "--compare":
        compare(sys.argv[2], sys.argv[3], sys.argv[4], sys.argv[5:])
    else:
        stack([Image.open(p) for p in sys.argv[2:]], sys.argv[1])

"""Small drawing kit for 16-pixel plants, shared by make_plant_textures.py."""
import random

from PIL import Image


def rgb(text):
    return tuple(int(text[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*texts):
    """Colours from dark to light."""
    return [rgb(t) for t in texts]


GREEN = ramp("2f5a24", "417a2f", "56983d", "79b856")
DEEP = ramp("1f4526", "2c5f33", "3b7a41", "5a9a57")
OLIVE = ramp("4b5a26", "637533", "7f9343", "a3b45c")
GREY = ramp("5d7560", "7a937b", "9bb298", "c0d2ba")
BROWN = ramp("4a3324", "644732", "805d42", "a37d5a")


class Canvas:
    def __init__(self, name, height=16, width=16):
        self.rnd = random.Random(name)
        self.w, self.h = width, height
        self.img = Image.new("RGBA", (width, height))

    def dot(self, x, y, colour):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.img.putpixel((int(x), int(y)), tuple(colour) + (255,))

    def filled(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h and self.img.getpixel((x, y))[3] > 0

    def line(self, points, tones):
        """A stem. Neighbouring pixels alternate between the two middle tones, like vanilla stems."""
        cells = []
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0), 1)
            for i in range(n + 1):
                cell = (round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n))
                if cell not in cells:
                    cells.append(cell)
        for i, (x, y) in enumerate(cells):
            self.dot(x, y, tones[1] if i % 3 else tones[0])
        return cells

    def blade(self, base, tip, width, tones):
        """A leaf that narrows to its tip, dark on the left edge and light on the right."""
        (x0, y0), (x1, y1) = base, tip
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            t = i / n
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            w = max(1, round(width * (1 - t * t)))
            for k in range(w):
                tone = tones[1] if k == 0 and w > 1 else tones[3] if k == w - 1 and w > 2 else tones[2]
                self.dot(round(x - w / 2 + k + 0.01), round(y), tone)

    def stamp(self, art, x, y, tones, flip=False):
        """Digits index the tones; '.' is empty."""
        for dy, row in enumerate(art.split("/")):
            for dx, c in enumerate(reversed(row) if flip else row):
                if c != ".":
                    self.dot(x + dx, y + dy, tones[int(c)])

    def outline_below(self, tones, factor=0.72):
        """Darkens the lowest pixel of each column of the given colours, to give blooms some weight."""
        px = self.img.load()
        lit = {t for t in map(tuple, tones)}
        for x in range(self.w):
            for y in range(self.h):
                c = px[x, y]
                if c[3] and c[:3] in lit and (y + 1 == self.h or px[x, y + 1][:3] not in lit):
                    px[x, y] = tuple(round(v * factor) for v in c[:3]) + (255,)

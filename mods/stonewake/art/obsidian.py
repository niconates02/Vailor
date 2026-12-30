"""The nine horned obsidian golems, three looks for each size: python obsidian.py

One table says where every box is and how it is painted. From it come the textures (entity/obsidian_golem/<look>.png and its glow)
and client/ObsidianGolemShapes.java, so that both always agree. Change them here, never there.
Heights count up from the ground, z runs from the face backwards, x of a pair is the inner edge of the left one.
"""
from PIL import Image

from canvas import ART, box, save
from make_textures import dice, pick

JAVA = ART.parent / "src/client/java/com/vailor/stonewake/client/ObsidianGolemShapes.java"

# From dark to light.
GLASS = [(11, 8, 18), (19, 14, 29), (27, 21, 41), (36, 28, 54), (46, 37, 69), (59, 48, 87), (76, 62, 109), (100, 84, 139), (134, 117, 174)]
HORN = [(52, 43, 71), (72, 61, 94), (94, 81, 119), (119, 104, 146), (147, 131, 174), (178, 163, 201), (208, 196, 226)]
# Crying obsidian: the same glass with light deep inside it.
WEEPING = [(14, 7, 25), (22, 11, 40), (32, 16, 58), (44, 22, 80), (58, 29, 106), (74, 38, 134), (92, 48, 162), (112, 62, 190), (134, 78, 214)]
SOCKET, EYE, TEAR, SEAM, HALO = (8, 5, 13), (214, 186, 252), (156, 90, 228), (106, 52, 170), (54, 32, 88)
SHINES = (EYE, TEAR, SEAM)
INKS = {"o": SOCKET, "E": EYE, "t": TEAR, "s": SEAM, "b": GLASS[7], "l": GLASS[6], "d": GLASS[1], "k": GLASS[0], "w": GLASS[8]}


def where(face, x, y, w, h, d):
    """The pixel's place in the box: across from its right, up from its foot, back from its front."""
    if face == "front":
        return x, h - 1 - y, 0
    if face == "back":
        return w - 1 - x, h - 1 - y, d - 1
    if face == "right":
        return 0, h - 1 - y, d - 1 - x
    if face == "left":
        return w - 1, h - 1 - y, x
    return x, h - 1 if face == "top" else 0, d - 1 - y if face == "top" else y


def rock(middle=3.6, size=3.4, wild=1.5, colours=GLASS):
    """Knapped glass: every flake struck off it left a facet of its own tone, with a bright edge on the side of the light. They run on around the corners."""
    def material(key, w, h, d):
        many = max(3, round((w * h + h * d + w * d) / (size * size * 2.2)))
        seeds = [(dice(key, i, "x") * w, dice(key, i, "y") * h, dice(key, i, "z") * d, (dice(key, i, "tone") - .5) * 2 * wild) for i in range(many)]

        def facet(px, py, pz):
            return min(range(many), key=lambda i: (seeds[i][0] - px) ** 2 + ((seeds[i][1] - py) * .8) ** 2 + (seeds[i][2] - pz) ** 2)

        def shade(face, x, y, wide, tall):
            at = where(face, x, y, w, h, d)
            here = facet(*at)
            tone = middle + seeds[here][3] + {"top": 1.5, "front": .3, "back": -.1, "bottom": -2.2}.get(face, -.5)
            if face not in ("top", "bottom"):
                tone += (at[1] / max(1, h - 1) - .5) * 1.1
                above = facet(*where(face, x, y - 1, w, h, d)) if y else here
                left = facet(*where(face, x - 1, y, w, h, d)) if x else here
                if above != here or left != here:
                    tone += 1.4 if dice(key, face, x // 2, y // 2, "edge") > .3 else -.8
                if y == 0:
                    tone += 1.7 if dice(key, face, x // 2, "rim") > .22 else .2
                elif y == tall - 1 and tall > 2:
                    tone -= 1.8
                elif x in (0, wide - 1) and wide > 3:
                    tone += .7 if dice(key, face, x, y // 2, "side") > .55 else -.5
            elif face == "top" and (x in (0, wide - 1) or y in (0, tall - 1)):
                tone += .8 if dice(key, face, x, y, "rim") > .35 else -.6
            speck = dice(key, face, x, y, "speck")
            tone += 1.6 if speck > .965 else -1.3 if speck < .05 else (speck - .5) * .5
            return pick(tone, colours)
        return shade
    return material


def crying(middle=3):
    """The block that weeps: drops run down it, brightest at their lower end."""
    def material(key, w, h, d):
        under = rock(middle, 2.8, 1.8, WEEPING)(key, w, h, d)

        def shade(face, x, y, wide, tall):
            if face == "bottom":
                return under(face, x, y, wide, tall)
            for start in range(y - 4, y + 1):
                long = 2 + int(dice(key, face, x, start, "long") * 3)
                if start >= 0 and dice(key, face, x, start, "drop") > .94 and y < start + long:
                    left = start + long - 1 - y
                    return EYE if left == 0 and long > 3 else TEAR if left <= 1 else SEAM
            near = any(start >= 0 and dice(key, face, side, start, "drop") > .94 for side in (x - 1, x + 1) for start in (y - 1, y))
            return HALO if near and dice(key, face, x, y, "halo") > .6 else under(face, x, y, wide, tall)
        return shade
    return material


def ember(key, w, h, d):
    """What burns behind the ribs: brightest in the middle, in slow waves."""
    def shade(face, x, y, wide, tall):
        wave = abs((x + 2 * int(dice(key, face, x // 2) * 3) + y * 2) % 9 - 4) / 4
        tone = wave + (1 - abs(x - (wide - 1) / 2) / (wide / 2)) * .7 + dice(key, face, x, y) * .35
        return EYE if tone > 1.75 else TEAR if tone > 1.05 else SEAM if tone > .5 else WEEPING[5]
    return shade


def horn(start, end, way="up"):
    """Ringed, dark where it grows out and pale at its tip. start and end: from where to where along the whole horn, 0 to 1."""
    def material(key, w, h, d):
        def shade(face, x, y, wide, tall):
            px, py, pz = where(face, x, y, w, h, d)
            step, long = {"up": (py, h), "down": (h - 1 - py, h), "out": (w - 1 - px, w), "in": (px, w), "back": (pz, d), "fore": (d - 1 - pz, d)}[way]
            along = start + (end - start) * (step + .5) / long
            tone = 1.2 + along * 4.8 + {"top": .8, "bottom": -1.4, "front": .2}.get(face, -.3)
            if along < .85 and (step + int(start * 24)) % 3 == 2:
                tone -= 1.5
            return pick(tone + (dice(key, face, x, y) - .5) * .9, HORN)
        return shade
    return material


def drawn(under, **faces):
    """Drawings on some faces, a letter for each colour. What glows throws a little light around it."""
    pictures = {face: text.split() for face, text in faces.items()}

    def material(key, w, h, d):
        paint = under(key, w, h, d)

        def shade(face, x, y, wide, tall):
            rows = pictures.get(face, ())
            for row in rows:
                if len(row) != wide or len(rows) != tall:
                    raise SystemExit(f"{key}: the drawing on its {face} should be {wide} x {tall}: {row}")

            def ink(i, j):
                return rows[j][i] if 0 <= j < len(rows) and 0 <= i < wide else "."
            if ink(x, y) != ".":
                return INKS[ink(x, y)]
            if any(ink(x + i, y + j) in "ts" for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                return HALO
            return paint(face, x, y, wide, tall)
        return shade
    return material


def nose(key, w, h, d):
    def shade(face, x, y, wide, tall):
        return GLASS[3] if face in ("left", "right") else GLASS[1] if face == "bottom" or y == tall - 1 else GLASS[8] if y == 0 else GLASS[6] if x < wide - 1 else GLASS[5]
    return shade


def fist(middle=3.4):
    """Dark lines between the fingers, light on the knuckles."""
    def material(key, w, h, d):
        under = rock(middle)(key, w, h, d)

        def shade(face, x, y, wide, tall):
            if face in ("right", "left", "front", "back") and y >= tall // 2:
                if x % 2 == 1 and x < wide - 1:
                    return GLASS[0]
                if y == tall // 2:
                    return GLASS[7]
            return under(face, x, y, wide, tall)
        return shade
    return material


def rows(wide, *lines):
    """A drawing, each line in the middle of its row."""
    return " ".join(line.center(wide, ".") for line in lines)


# Each box: the limb it moves with, x, up, z, width, height, depth, material. "pair" boxes are there twice, mirrored.
def both(limb, *rest):
    return (limb, True, *rest)


def one(limb, *rest):
    return (limb, False, *rest)


def kid():
    """One block. A goat kid: a big flat head, ears that stand off, stubs of horns, a beard of glass."""
    face = rows(10, "", "bbb....bbb", "ooo....ooo", "oEol..loEo", "..dd..dd..", "..........")
    belly = rows(8, "...s....", "...tt...", "....s...", "...st...", "........")
    back = rows(8, "........", ".....s..", "....t...", "...tt...", "...s....")
    return [both("leg", .5, 0, -2, 3, 4, 4, rock(2.8)), one("body", -4, 4, -3, 8, 5, 6, drawn(rock(), front=belly, back=back)),
            one("head", -5, 9, -5, 10, 6, 9, drawn(rock(4), front=face)), one("head", -1, 9, -7, 2, 4, 2, nose), one("head", -1, 7, -5.5, 2, 2, 1, rock(5)),
            both("head", 5, 11, -1, 2, 2, 1, rock(3.2)), both("head", 2, 15, -2, 2, 2, 2, horn(0, .7)), both("head", 2.5, 17, -1.5, 1, 1, 1, horn(.9, 1)),
            both("arm", 4, 4, -2, 3, 5, 4, rock(3)), both("arm", 4, 1.5, -2.5, 3, 3, 5, fist())]


def cube():
    """One block, and it still looks like one: a block with a face, feet and small bull's horns."""
    face = rows(12, "...l........", "............", ".bbbb..bbbb.", ".oooo..oooo.", ".oEEo..oEEo.", "..dd....dd..", "..t.........", "..t..dd.....", "..s.........", "............")
    back = rows(12, "............", ".......s....", "......tt....", "......t.....", "....stt.....", "...st.s.....", "..s.t..s....", ".......s....", "............", "............")
    side = rows(10, "..........", "..........", "......s...", ".....tt...", ".....t....", "....s.....", "...ss.....", "..........", "..........", "..........")
    return [both("leg", 1, 0, -2, 3, 3, 4, rock(2.8)), one("body", -6, 3, -5, 12, 10, 10, drawn(rock(3.8, 3.8), front=face, back=back, right=side)), one("body", -1.5, 5.5, -7, 3, 4, 2, nose),
            one("body", -5, 13, 0, 4, 1, 4, rock(4.4)), one("body", 1, 13, -3, 3, 1, 3, rock(4.6)),
            both("body", 6, 10, -2, 2, 2, 2, horn(0, .35, "out")), both("body", 7, 12, -2, 2, 2, 2, horn(.35, .8)), both("body", 7.5, 14, -1.5, 1, 1, 1, horn(.9, 1)),
            both("arm", 6, 4, -1.5, 2, 4, 3, rock(3)), both("arm", 6, 2, -2, 3, 3, 4, fist())]


def ramling():
    """One block, drawn out thin: long arms, a narrow face and the first curl of a ram's horns."""
    face = rows(8, "........", "bbb..bbb", "oEo..oEo", ".d....d.", ".t......", "...dd...")
    chest = rows(7, ".......", "..s....", "..tt...", "...ts..", "...s...", ".......")
    return [both("leg", .5, 0, -1.5, 3, 5, 3, rock(2.8)), one("body", -3.5, 5, -2.5, 7, 6, 5, drawn(rock(), front=chest)), one("body", -1, 7, 2.5, 2, 3, 1, rock(4.6)),
            one("head", -4, 11, -4, 8, 6, 7, drawn(rock(4), front=face)), one("head", -1, 11, -6, 2, 4, 2, nose),
            both("head", 3, 16, -1, 2, 2, 3, horn(0, .3)), both("head", 4, 13.5, 1, 2, 3, 2, horn(.3, .6, "down")), both("head", 4.2, 12.5, -2, 2, 2, 3, horn(.6, .9, "fore")), both("head", 4.7, 13, -4, 1, 1, 2, horn(.9, 1, "fore")),
            both("arm", 3.5, 4, -1.5, 2, 7, 3, rock(3)), both("arm", 3.5, 1, -2, 3, 3, 4, fist())]


def bull():
    """Two blocks. Stooping, long arms, a crack of light in its chest, and a bull's horns."""
    face = rows(11, "...l.......", "...........", ".bbbb.bbbb.", "wbbbb.bbbbw", "oooooloooo.", "oooEo.oEooo", "...t....d..", "...t.......", "...s...dd..", "...........")
    chest = rows(14, "..............", "..........s...", ".l.......st...", ".........t..l.", "...s...stt....", "..st..tt.ts...", "..sstts...s...", "....s.t....s..", "......tts.....", ".......st.....", "........s.....",
                 "..............", "..............")
    back = rows(14, "..............", "....s.........", "....tt........", ".....ts...s...", ".....t...st...", "....tts.tt....", "...s...tt.....", "...s....s.....", "........s.....", "..............", "..............",
                "..............", "..............")
    return [both("leg", 1, 0, -2, 4, 7, 5, rock(2.6)), one("body", -7, 7, -4, 14, 13, 9, drawn(rock(3.4, 4), front=chest, back=back)), one("body", -4, 20, 3, 8, 3, 3, rock(4.4)),
            one("body", -2, 15, 5, 4, 4, 2, rock(4.4)), one("head", -5.5, 19.5, -7, 11, 10, 10, drawn(rock(3.8, 3.8), front=face)), one("head", -1.5, 18.5, -9, 3, 6, 2, nose),
            both("head", 5.5, 25, -4, 3, 3, 3, horn(0, .3, "out")), both("head", 8.5, 25.5, -4, 3, 4, 3, horn(.3, .55)), both("head", 9, 29.5, -3.5, 2, 3, 2, horn(.55, .85)), both("head", 9, 32.5, -3, 1, 2, 1, horn(.9, 1)),
            both("arm", 7, 8, -3.5, 4, 11, 6, rock(3)), both("arm", 7, 15.5, -4, 5, 4, 7, rock(4)), both("arm", 7, 2, -4, 5, 6, 7, fist())]


def stack():
    """Two blocks, one on the other, as a snowman stands. Gems for buttons, horns swept back."""
    face = rows(11, "...........", ".......l...", ".bbbb.bbbb.", "ooooo.ooooo", "ooEEo.oEEoo", "..d.....d..", "...........", "..d..d..d..", "...ddddd...")
    chest = rows(12, "............", ".....bb.....", ".....Et.....", ".....ts.....", "............", ".....bb.....", ".....Et.....", ".....ts.....")
    skirt = rows(14, "..............", "......bb......", "......Et......", "......ts......", "..s...........", "..tt.......s..", "...ts.....tt..", "...s.....st...", "..............")
    back = rows(14, "..............", "......s.......", ".....tt.......", ".....t..s.....", "....st.tt.....", "...tt..t......", "...s..s.......", "..............", "..............")
    return [both("leg", 1, 0, -3.5, 5, 2, 7, rock(2.4)), one("body", -7, 2, -6, 14, 9, 12, drawn(rock(3, 4), front=skirt, back=back)), one("body", -6, 11, -5, 12, 8, 10, drawn(rock(3.6, 4), front=chest)),
            one("head", -5.5, 19, -5.5, 11, 9, 10, drawn(rock(3.9, 3.8), front=face)), one("head", -1.5, 19, -7.5, 3, 6, 2, nose), one("head", -2, 28, -3, 4, 1, 6, rock(4.8)),
            both("head", 5, 25, -3, 3, 3, 3, horn(0, .25)), both("head", 5.5, 26.5, 0, 3, 3, 4, horn(.25, .55, "back")), both("head", 6, 28.5, 3, 2, 2, 4, horn(.55, .8, "back")), both("head", 6.5, 30, 6, 1, 2, 2, horn(.85, 1)),
            both("arm", 6, 10, -2, 3, 8, 4, rock(3.2)), both("arm", 6, 6, -2.5, 4, 5, 5, fist())]


def ram():
    """Two blocks, most of them in its shoulders. A ram's horns curl round beside its face."""
    face = rows(9, "...l.....", ".........", "bbbb.bbbb", "oooo.oooo", "ooEo.oEoo", ".d.....d.", ".........", "..ddddd..")
    chest = rows(14, "..............", "..l.......l...", "......tt......", ".....tEEt.....", "..s..sttt..s..", "..tts..s.stt..", "....s....s....", "..............", "..............")
    back = rows(14, "..............", "..............", "...s......s...", "...tt....tt...", "....ts..st....", ".....tttt.....", "......ss......", "..............", "..............")
    plate = rows(7, ".......", "..bbb..", ".b...d.", ".b...d.", "..ddd..", ".......", ".......", ".......")
    return [both("leg", .5, 0, -2.5, 4, 8, 5, rock(2.6)), one("body", -5, 8, -3, 10, 4, 6, rock(2.4)), one("body", -7, 12, -4.5, 14, 9, 9, drawn(rock(3.5, 4), front=chest, back=back)),
            one("body", -3, 21, 1, 6, 2, 4, rock(4.4)), one("head", -4.5, 20, -6, 9, 8, 8, drawn(rock(3.9), front=face)), one("head", -1.5, 19.5, -8, 3, 5, 2, nose),
            both("head", 3.5, 26, -4, 3, 3, 4, horn(0, .2)), both("head", 5, 25, 0, 3, 3, 3, horn(.2, .4, "back")), both("head", 5.5, 22, 1, 3, 3, 3, horn(.4, .55, "down")),
            both("head", 6, 20.5, -3, 2, 2, 5, horn(.55, .8, "fore")), both("head", 6, 21, -6, 2, 2, 3, horn(.8, .9, "fore")), both("head", 6.5, 23, -6, 1, 2, 1, horn(.95, 1)),
            both("arm", 7, 13, -3.5, 5, 8, 7, drawn(rock(3.9), right=plate)), both("arm", 7, 7, -2.5, 4, 6, 5, rock(2.8)), both("arm", 7, 2, -3, 5, 5, 6, fist())]


def longhorn():
    """Four blocks, built as an iron golem is. The weeping one lies open in its chest. The widest horns of all."""
    face = rows(10, "..........", "...l......", "..........", "bbbb..bbbb", "oooo..oooo", "ooEo..oEoo", ".dt....d..", "..t.......", "..s....d..", ".....dd...", "..........")
    chest = rows(18, "..................", "..................", "..................", "..................", "..................", "s................s", "ts..............st", ".tt............tt.", "..ts..........st..", "...s..........s...",
                 "..................", "..................")
    # The weeping block, set in a frame between the plates.
    core = rows(8, "bbbbbbbl", "bs..t.sd", "bt.st..d", "bE..tt.d", "b..stE.d", "bs.tt.sd", "btsE.t.d", "lddddddd")
    pec = rows(5, "bbbbb", "b....", "b..st", "bstt.", "ds..d", ".dddd")
    rib = rows(4, "bbbb", "...d", "dddd")
    waist = rows(10, "..bbbbbb..", ".dkkkkkkd.", "..bbbbbb..", ".dkkkkkkd.", "...bbbb...")
    spine = rows(18, "..................", "......bbbbbb......", ".......dddd.......", "..s...bbbbbb...s..", "..tt...dddd...tt..", "...t..bbbbbb..t...", "...sts.dddd.sts...", ".....tbbbbbbt.....", ".......dddd.......", "......bbbbbb......",
                 ".......dddd.......", "..................")
    shin = rows(6, "......", "..bb..", ".b..d.", ".b..d.", "..dd..", *["......"] * 11)
    return [both("leg", 1, 0, -3, 6, 16, 6, drawn(rock(2.8, 4), front=shin)), both("leg", .5, 0, -4, 7, 3, 8, rock(3.2)), one("body", -5, 16, -3, 10, 5, 7, drawn(rock(2.8), front=waist)),
            one("body", -9, 21, -5.5, 18, 12, 11, drawn(rock(3.3, 4.4), front=chest, back=spine)), one("body", -4, 23, -6, 8, 8, 1, drawn(rock(2.6, 2.8, 1.8, WEEPING), front=core)),
            both("body", 4, 26.5, -7, 5, 6, 2, drawn(rock(4.1), front=pec)), both("body", 4, 22, -6.5, 4, 3, 1, drawn(rock(3.4), front=rib)), one("body", -5, 32, 2, 10, 3, 4, rock(4.4)),
            one("head", -5, 33, -7, 10, 11, 9, drawn(rock(3.8, 4), front=face)), one("head", -5.5, 41, -7.5, 11, 2, 3, rock(5)), one("head", -1.5, 33, -9, 3, 6, 2, nose),
            both("head", 4.5, 38.5, -4, 5, 4, 4, horn(0, .25, "out")), both("head", 9.5, 39, -4, 4, 4, 4, horn(.25, .45, "out")), both("head", 12.5, 41, -3.5, 3, 4, 3, horn(.45, .65)), both("head", 13.5, 45, -3, 2, 4, 2, horn(.65, .9)),
            both("head", 13.5, 49, -2.5, 1, 2, 1, horn(.95, 1)),
            both("arm", 9, 12, -3.5, 5, 21, 7, rock(3.1, 4)), both("arm", 9, 27, -4.5, 6, 7, 9, rock(4)), both("arm", 9, 4, -4, 6, 9, 8, fist())]


def yoke():
    """Four blocks, and the T they were set up in is still to be seen: arms like blocks, the weeping one as its belly, a low head between great curls."""
    face = rows(12, "............", "...l........", "bbbbb..bbbbb", "wbbbb..bbbbw", "ooooo..ooooo", "oooEo..oEooo", "...t....d...", "...t........", "..dddddddd..", "............")
    collar = rows(18, "..................", ".bbb..........bbb.", ".b.d..........b.d.", ".ddd..........ddd.", "..................", "..................")
    belt = rows(16, "bbbbbbbbbbbbbbbb", "..k...k..k...k..", "................")
    bone = rows(3, "bbb", "b.d", "btd", "bEd", "btd", "b.d", "bbb", "b.d", ".d.", "ddd")
    vertebrae = rows(4, ".bb.", "bbbb", ".dd.", ".bb.", "bbbb", ".dd.", ".bb.", "bbbb", ".dd.", "kkkk")
    slab = rows(12, "............", ".bbbbbbbbbb.", ".b........d.", ".b...s....d.", ".b..tt....d.", ".b..t..s..d.", ".b.st.tt..d.", ".b..tts...d.", ".b...s....d.", ".b........d.", ".dddddddddd.", "............", "............")
    return [both("leg", 1, 0, -4, 7, 11, 8, rock(2.6, 4)), both("leg", .5, 0, -5, 8, 3, 9, rock(3.2)), one("body", -7, 11, -5, 14, 14, 10, ember), one("body", -9, 24, -6.5, 18, 6, 13, drawn(rock(3.9, 4), front=collar)),
            one("body", -8, 11, -6, 16, 3, 12, drawn(rock(3), front=belt)), one("body", -1.5, 14, -6.5, 3, 10, 2, drawn(rock(4.2), front=bone)), one("body", -2, 14, 4.5, 4, 10, 2, drawn(rock(4), back=vertebrae)),
            *(both("body", 1.5, up, -6, 6, 2, 2, drawn(rock(3.9), front="bbbbbl .ddddk")) for up in (20, 16)), *(both("body", 7, up, -5, 1, 2, 10, rock(3.7)) for up in (20, 16)),
            *(both("body", 2, up, 4, 6, 2, 2, rock(3.5)) for up in (20, 16)),
            one("body", -6, 30, 1, 5, 2, 5, rock(4.6)), one("body", 1, 30, -1, 4, 3, 5, rock(4.8)),
            one("head", -6, 26, -14, 12, 10, 10, drawn(rock(3.8, 4), front=face)), one("head", -1.5, 25, -16, 3, 6, 2, nose),
            both("head", 4, 34, -11, 5, 4, 5, horn(0, .2)), both("head", 6.5, 32, -7, 5, 5, 4, horn(.2, .35, "back")), both("head", 7, 27, -7, 5, 5, 4, horn(.35, .5, "down")), both("head", 7.5, 24, -11, 4, 4, 6, horn(.5, .7, "fore")),
            both("head", 7.5, 24.5, -15, 3, 3, 4, horn(.7, .9, "fore")), both("head", 8, 27.5, -15, 2, 3, 2, horn(.9, 1)),
            both("arm", 9, 17, -6, 11, 13, 12, drawn(rock(3.7, 4.2), right=slab)), both("arm", 10, 9, -4.5, 7, 8, 9, rock(2.8)), both("arm", 9.5, 2, -5, 8, 8, 10, fist())]


def demon():
    """Four blocks. Narrow in the waist, a heart that burns through its chest, spikes on its shoulders, horns that rise high above its head."""
    face = rows(10, "..........", "....tt....", "...ts.....", "bbbb..bbbb", ".bbb..bbb.", "oEEo..oEEo", ".oo....oo.", "..d....d..", "..sttts...", "..d.d.d...")
    heart = rows(18, "..................", "..l.....s......l..", "........t.........", ".s.....tt.......s.", ".tts...tEts...stt.", "...tt.tEEEts.tt...", "....sttEEEttts....", "......stEtts......", "...s...tts.....s..", "...tts..t....stt..", ".....s..s....s....",
                 "..................")
    back = rows(18, "..................", "........s.........", "........tt........", ".......st.........", "...s....tt....s...", "...tts..t...stt...", ".....tt.tt.tt.....", "......s.t..s......", "........ts........", ".........s........",
                "..................", "..................")
    shin = rows(5, ".....", ".bbb.", ".b.d.", "..d..", *["....."] * 11)
    return [both("leg", 1, 0, -3, 5, 15, 6, drawn(rock(2.8, 4), front=shin)), both("leg", .5, 0, -5, 6, 3, 8, rock(3.4)), one("body", -4, 15, -3, 8, 6, 6, crying(2.4)), one("body", -9, 21, -5, 18, 12, 10, drawn(rock(3.4, 4.2), front=heart, back=back)),
            one("body", -1, 28, 5, 2, 4, 3, rock(4.6)), one("body", -1, 23, 5, 2, 3, 2, rock(4.4)),
            one("head", -5, 32, -7, 10, 10, 9, drawn(rock(3.8, 4), front=face)), one("head", -1.5, 33, -9, 3, 5, 2, nose), one("head", -3, 30, -7, 6, 2, 5, rock(3.4)),
            both("head", 2.5, 41, -5, 4, 5, 4, horn(0, .25)), both("head", 5, 45, -4.5, 4, 5, 4, horn(.25, .5)), both("head", 6.5, 49.5, -3.5, 3, 5, 3, horn(.5, .7)), both("head", 6, 54, -2.5, 2, 4, 2, horn(.7, .9)), both("head", 5.5, 57.5, -2, 1, 2, 1, horn(.95, 1)),
            both("arm", 9, 25, -5, 7, 10, 10, rock(3.9, 4)), both("arm", 11, 35, -1, 3, 4, 3, horn(.1, .6)), both("arm", 12, 39, 0, 1, 2, 1, horn(.8, 1)), both("arm", 10, 12, -3, 5, 13, 6, rock(2.9)), both("arm", 9.5, 3, -4, 6, 9, 8, fist())]


# Where its limbs hang: hips and shoulders up from the ground, the neck up and back; how far it raises an arm past its horns;
# where a tear falls from: aside, up, ahead.
LOOKS = {kid: (4, 8, 9, -1, -2.3, (3, 11, 5.4)), cube: (3, 8, 3, 0, -2, (3.5, 5, 5.4)), ramling: (5, 10, 11, -1, -2.7, (2.5, 12.5, 4.4)),
         bull: (7, 18, 20, -1, -2, (2, 22.3, 7.4)), stack: (2, 17, 19, -1, -2.3, (3, 22, 5.9)), ram: (8, 19, 21, -1, -2.7, (3, 22, 6.4)),
         longhorn: (16, 31, 33, -2, -2, (2.5, 35.5, 7.4)), yoke: (11, 27, 30, -5, -1.9, (2.5, 28, 14.4)), demon: (15, 32, 32, -2, -2.7, (3, 34, 7.4))}


def packed(name, parts):
    """A place on the sheet for every box, the tallest first, and how large the sheet must be."""
    order = sorted(range(len(parts)), key=lambda i: (-(parts[i][6] + parts[i][7]), i))
    for wide, tall in ((64, 32), (64, 64), (128, 64), (128, 128)):
        spots, x, y, row = {}, 0, 0, 0
        for i in order:
            w, h, d = parts[i][5:8]
            if x + 2 * (w + d) > wide:
                x, y, row = 0, y + row, 0
            if y + h + d > tall or 2 * (w + d) > wide:
                break
            spots[i] = (x, y)
            x, row = x + 2 * (w + d), max(row, h + d)
        else:
            return [spots[i] for i in range(len(parts))], (wide, tall)
    raise SystemExit(f"{name}: too much for one sheet")


def painted(name, parts):
    return [part[8](f"{name}{i}", *part[5:8]) for i, part in enumerate(parts)]


def number(value):
    return f"{value:g}" if value == int(value) else f"{value:g}F"


def java():
    lines = []
    for look, (*limbs, tear) in LOOKS.items():
        parts = look()
        spots, size = packed(look.__name__, parts)
        lines.append(f"\t\tshapes.put(Look.{look.__name__.upper()}, new Shape({size[0]}, {size[1]}, {', '.join(map(number, limbs))}, new Vector3f({', '.join(map(number, tear))}))")
        for (limb, pair, x, up, z, w, h, d, _), (u, v) in zip(parts, spots):
            lines.append(f"\t\t\t\t.{'pair' if pair and limb in ('head', 'body') else 'box'}(Limb.{limb.upper()}, {u}, {v}, {', '.join(map(number, (x, up, z)))}, {w}, {h}, {d})")
        lines[-1] += ");"
    JAVA.write_text("""package com.vailor.stonewake.client;

import com.vailor.stonewake.client.ObsidianGolemModel.Limb;
import com.vailor.stonewake.client.ObsidianGolemModel.Shape;
import com.vailor.stonewake.domain.obsidian.Look;
import java.util.EnumMap;
import java.util.Map;
import org.joml.Vector3f;

/** Where every box of the nine obsidian golems is. Written by art/obsidian.py together with their textures: change it there. */
final class ObsidianGolemShapes {
	static final Map<Look, Shape> ALL = all();

	private ObsidianGolemShapes() {
	}

	private static Map<Look, Shape> all() {
		Map<Look, Shape> shapes = new EnumMap<>(Look.class);
%s
		return shapes;
	}
}
""" % "\n".join(lines), encoding="utf8", newline="\n")


def textures():
    for look in LOOKS:
        parts = look()
        spots, size = packed(look.__name__, parts)
        img, glow = Image.new("RGBA", size), Image.new("RGBA", size)
        for part, (u, v), paint in zip(parts, spots, painted(look.__name__, parts)):
            box(img, u, v, *part[5:8], paint)
        for y in range(size[1]):
            for x in range(size[0]):
                colour = img.getpixel((x, y))
                if colour[3] and colour[:3] in SHINES:
                    glow.putpixel((x, y), (*colour[:3], 190))
        save(img, f"entity/obsidian_golem/{look.__name__}.png")
        save(glow, f"entity/obsidian_golem/{look.__name__}_glow.png")


if __name__ == "__main__":
    java(), textures()

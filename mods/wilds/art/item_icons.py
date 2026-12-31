"""Icons drawn as letters, in the manner of the game's own: seen at a slant, few details, edges in a dark shade of the
thing's own color. Used by tree_textures.py, river.py and forest.py."""
from PIL import Image


def shade(color, part):
    return tuple(round(c * (1 - part)) for c in color)


def letters(rows, colors, img=None):
    """Draws rows of letters, each a color; a dot leaves the pixel as it is."""
    img = img or Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        assert len(row) <= 16, row
        for x, letter in enumerate(row):
            if letter not in ". ":
                img.putpixel((x, y), tuple(round(c) for c in colors[letter]) + (255,))
    return img


BOAT = [
    "",
    "....oo",
    "...o22oooooo",
    "...o3o233321o",
    ".oo2ooooooo21o",
    "o32oiijjiio20o",
    "o3ojjijjjio21o",
    "o33oijpijio20o",
    "o323oopoijo21o",
    "n1333o2pojo20o",
    ".n1233o2pqo0oo",
    "..n123331opqoo",
    "...n12311nop32o",
    "....n110n.o3223o",
    ".....nnn...o231o",
    "............oooo"]
CHEST = [
    "....KKKKKKKK",
    "....KCCCCCcK",
    "....KCcccccK",
    "....KccLccck",
    "....KkkkLkkK",
    "....KccccckK",
    "....KcccckkK",
    "....KKKKKKKK"]


def wood(tones):
    """tones from dark to light, as tree_textures.INSIDE."""
    return {**{str(i): tone for i, tone in enumerate(tones)}, "o": shade(tones[0], 0.5), "n": shade(tones[0], 0.62),
            "i": shade(tones[0], 0.32), "j": shade(tones[1], 0.25), "p": tones[3], "q": tones[1]}


def boat(tones, chest):
    img = letters(BOAT, wood(tones))
    if chest:
        letters(CHEST, {**wood(tones), "K": (78, 54, 24), "k": (112, 76, 30), "c": (150, 104, 44), "C": (176, 126, 58), "L": (176, 176, 170)}, img)
    return img


WRITING = ["aa.aba.aab.a", "ab.a.aab.aaa"]


def board(img, tones, x0, y0, wide):
    """A board without a frame: light above, two darker rows below, and two lines nobody can read."""
    for y in range(9):
        for x in range(wide):
            color = tones[3] if y == 0 or x == 0 and y < 7 else tones[1] if y == 7 else tones[0] if y == 8 else tones[2]
            if x == wide - 1 and 0 < y < 7:
                color = shade(tones[2], 0.1)
            for row, line in enumerate(WRITING):
                if y in (2 + row * 3, 3 + row * 3) and 0 < x < wide - 1 and x - 1 < len(line) and line[x - 1] != ".":
                    if y == 2 + row * 3 or (x * 5 + row) % 3:
                        color = shade(tones[0], 0.12) if line[x - 1] == "a" else tones[0]
            img.putpixel((x0 + x, y0 + y), color + (255,))


def sign(tones, bark):
    img = Image.new("RGBA", (16, 16))
    board(img, tones, 1, 2, 13)
    for y in range(11, 16):
        for x, color in ((6, bark[2]), (7, bark[1]), (8, shade(bark[0], 0.35))):
            img.putpixel((x, y), (shade(color, 0.25) if y == 11 else color) + (255,))
    return img


def hanging_sign(tones, bark):
    img = Image.new("RGBA", (16, 16))
    for x in range(1, 15):
        img.putpixel((x, 0), bark[3 if x % 5 else 2] + (255,))
        img.putpixel((x, 1), bark[0] + (255,))
    letters(["..gGg.....gGg", "..ggg.....ggg", "...g.......g", "..g.g.....g.g", "..k.k.....k.k"],
            {"G": (110, 110, 114), "g": (74, 74, 80), "k": (46, 46, 52)}, img)
    board(img, tones, 2, 5, 12)
    return img


# Ten wide with its hinges on the left, as the game draws them: only the pattern of the leaf differs.
DOORS = {
    "willow": ["2333333332", "3....33..2", "3....33..2", "2....22..2", "3333333332", "3121212132", "3121212132", "3121212gG2", "3121212132", "3121212132", "3121212132",
               "3121212132", "2222222221", "0000000000"],
    "palm": ["2333333332", "3222222221", "3000000021", "3333333321", "2000000021", "3333333321", "2000000021", "3222222gG1", "3333333321", "2000000021", "3333333321",
             "2000000021", "2222222221", "0000000000"],
    "baobab": ["2333033332", "3222022221", "3220000221", "320....021", "320....021", "3220000221", "1111111111", "3222022gG1", "3222022221", "3222022221", "1111111111",
               "3222022221", "2222022221", "0000000000"],
}


def door(name, tones):
    colors = {**wood(tones), "g": (110, 112, 118), "G": (64, 66, 74)}
    img = letters(["", ""] + ["..." + row for row in DOORS[name]], colors)
    for y in range(2, 16):
        img.putpixel((2, y), ((96, 98, 106) if y in (4, 8, 12) else shade(tones[0], 0.3)) + (255,))
    return img


CATFISH = [
    "",
    "............oo",
    "...........obmo",
    "..........obmmmo",
    "....oo...obbmoo",
    "...obbooobbmo",
    "...obbbbbbmmo",
    "..obbsbbbmmlo",
    "..obbbbsmmlo",
    ".obbbbbmmllo",
    ".obbebmmmlo",
    "obbbbmmmlo",
    "obbbmmmlo",
    ".ommmlloo",
    "w.oooow..w",
    "w....w"]
CRAYFISH = [
    ".......ooo..oo..",
    "......olbboobmo.",
    "......obbo..omo.",
    "....w.obbmoomo..",
    "...woo.obbmmo...",
    "....oklobooo....",
    ".ooo.bllbo.o....",
    "obmmooblbboo....",
    "ommmmmmmmmbo.o..",
    "omonmoomnlbooo..",
    ".o.ono.ommmmbo..",
    ".o.onooooonlboo.",
    "omono....ommmmbo",
    "onno....oooonlbo",
    ".oo........ommmo",
    "............oooo"]
TURKEY = [
    "",
    ".......ooooo",
    ".....oohllbboo",
    "....ohlllbbbbmo",
    "...ohllbbbbbbmo",
    "..ohllbbbbbbbmmo",
    "..olbbbbbbbbmmmo",
    ".olbbbmmbbbmmmo",
    ".obbbmoombbmmno",
    ".obbmobbombmmno",
    "..obmobbbommno",
    "..ommmobbbmno",
    "...onnoobmmo",
    "....oooowoo",
    "........oww",
    ".........ww"]
PIRANHA = [
    "",
    "...........ooo",
    "....ooo....obbo",
    "...obbboooobbo",
    "..obbgbbbbbboo",
    ".obbgbbgbbbboo",
    ".obgbbbbbgbo",
    "obbbbgbbbbro",
    "obebbbbgbrro",
    "obbbbbbbrrro",
    "oobbbbrrrrro",
    "owobbrrrrro",
    ".owrrrrrroro",
    "..orrrrooorro",
    "...oooo..ooo"]
NEST = [
    "", "", "", "",
    ".....tttt",
    "....teeEt.ttt",
    "..ttteeEEteeEt",
    ".teeEteEEteeEEt",
    ".teeEEtEtteeEEt",
    "dsteEEsttsteEtsd",
    "dmstttmsssmttsmd",
    "dsmmssmmmsmmsssd",
    ".dmsmmsmsmmsmmd",
    "..ddsmmddsmmdd",
    "....dddd.ddd"]


def nest(egg, straw, mirrored=False):
    """straw from light to dark."""
    light, middle, dark = straw
    img = letters(NEST, {"t": shade(egg, 0.42), "e": egg, "E": shade(egg, 0.14), "s": light, "m": middle, "d": dark})
    return img.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if mirrored else img


BEAR_ARMOR = [
    "", "",
    ".....w...w...w",
    "..w..le..le..le",
    ".wle.lpe.lpe.lpe",
    ".ellppellppellpe",
    "elpppelpppelpppe",
    "elppdelppdelppde",
    "eppddeppddeppdde",
    "espddeppddeppdse",
    ".sseeseeeeseeses",
    ".ts...s....s.tst",
    ".tt...t....t..tt"]
LIZARD_TAIL = [
    "", "", "",
    ".............oo",
    "............obo",
    "...........obo",
    "..........obso",
    ".........obso",
    "........osbo",
    "......oobbso",
    "....oobsbbo",
    "...obbsbsso",
    "..rbbsbsoo",
    "..Rrbssoo",
    "...Rroo"]

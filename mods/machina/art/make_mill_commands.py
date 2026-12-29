"""Writes example windmills built from ordinary blocks: as photo commands, and two of them for the test that builds them.

Run from anywhere: python make_mill_commands.py. All mills face south. Places are counted from the ground under the hub.
"""
from pathlib import Path

HERE = Path(__file__).resolve().parent
READY = HERE.parent / "src/gametest/resources/ready_made"
AXIS = {True: "y", False: "x"}


def turned(right, up, quarter):
    for _ in range(quarter):
        right, up = up, -right
    return right, up


def wool_mill(lengths=(6, 6, 6, 6), colors=("white",)):
    """Nothing but wool, on a post. Lengths are of the arms up, right, down and left."""
    hub = 7
    lines = [f"fill 0 0 -2 0 {hub} -2 minecraft:oak_log", f"setblock 0 {hub} -1 vailor_machina:shaft[axis=z]"]
    for quarter, length in enumerate(lengths):
        for far in range(1, length + 1):
            x, y = turned(0, far, quarter)
            lines.append(f"setblock {x} {hub + y} 0 minecraft:{colors[(far - 1) % len(colors)]}_wool")
    return hub, lines


def log_mill():
    """Four broad blades on log stocks, in front of a tower."""
    hub = 13
    lines = ["fill -3 0 -9 3 5 -3 minecraft:cobblestone hollow", "fill -2 5 -8 2 15 -4 minecraft:white_terracotta hollow"]
    for x in (-2, 2):
        for z in (-8, -4):
            lines.append(f"fill {x} 6 {z} {x} 15 {z} minecraft:dark_oak_log")
    lines += ["fill -3 5 -9 3 5 -3 minecraft:spruce_planks", "fill -3 16 -9 3 16 -3 minecraft:spruce_planks",
              "fill -2 17 -8 2 17 -4 minecraft:spruce_planks", "fill -1 18 -7 1 18 -5 minecraft:spruce_planks",
              "fill 0 1 -3 0 2 -3 minecraft:air", "setblock 0 9 -4 minecraft:glass", "setblock 0 2 -9 minecraft:glass",
              f"fill 0 {hub} -5 0 {hub} -1 vailor_machina:shaft[axis=z]"]
    for quarter in range(4):
        blade = {}
        for up in range(1, 12):
            blade[0, up] = f"minecraft:spruce_log[axis={AXIS[quarter % 2 == 0]}]"
        for up in range(3, 12):
            for right in (1, 2):
                blade[right, up] = "minecraft:red_wool" if up in (3, 11) else "minecraft:white_wool"
            blade[3, up] = "minecraft:spruce_fence"
        for (right, up), block in blade.items():
            x, y = turned(right, up, quarter)
            lines.append(f"setblock {x} {hub + y} 0 {block}")
        x, y = turned(0, 1, quarter)
        lines.append(f"setblock {x} {hub + y} 1 minecraft:dark_oak_planks")
    lines.append(f"setblock 0 {hub} 1 minecraft:stripped_dark_oak_log[axis=z]")
    return hub, lines


def shift(line, x, y, z, tilde):
    """Moves a command, whose places are the first three or six numbers in it."""
    words = line.split(" ")
    many = 6 if words[0] == "fill" else 3
    for i in range(many):
        at = int(words[1 + i])
        words[1 + i] = ("~" + (str(at) if at else "")) if tilde else str(at + (x, y, z)[i % 3])
    return " ".join(words)


def main():
    photo = ["# Windmills built from ordinary blocks, in the form ScreenshotTour runs them. Written by make_mill_commands.py.",
             "# Flat world, ground level y=-60. The hub starts by itself when placed with start:1b, within two seconds. Wait 60 ticks after each scene.",
             "# To see the same mill at rest, exactly as it was built: the last line of each scene. To start it again: use the hub.", ""]
    near, high = "tp @s {x} -57 20.5 180 -8", "tp @s {x} -40 300.5 180 0"
    rainbow = ("red", "orange", "yellow", "lime", "light_blue", "purple")
    scenes = [("wool_mill", wool_mill(), 3000, "Nothing but wool, four arms", near, high),
              (None, wool_mill((6, 0, 6, 0)), 3120, "Two arms", near, high),
              (None, wool_mill(colors=rainbow), 3180, "Coloured wool", near, high),
              (None, wool_mill((5, 0, 3, 0)), 3240, "Half built: it must stand still, with the block at fault outlined in red", near, high),
              ("log_mill", log_mill(), 3060, "Log stocks, broad blades and a tower", "tp @s {x} -52 44.5 180 -6", "tp @s {x} -30 300.5 180 2")]
    for name, (hub, lines), x, title, camera, far in scenes:
        placed = [*lines, f"setblock 0 {hub} 0 vailor_machina:mill_hub[facing=south]{{start:1b}}"]
        if name:
            (READY / f"{name}.txt").write_text(f"# {title}. Written by art/make_mill_commands.py. Needs open sky.\n"
                                               + "\n".join(shift(line, 0, 0, 0, True) for line in placed) + "\n", encoding="utf-8", newline="\n")
        photo += [f"# -- {title} (camera: {camera.format(x=x + 0.5)}, facing north; from the side: tp @s {x + 24.5} -52 16.5 125 0;",
                  f"# from far away, with a render distance of at least 20: {far.format(x=x + 0.5)})",
                  "gamemode creative @s", "time set 1000", "weather clear", camera.format(x=x + 0.5),
                  *(shift(line, x, -60, 0, False) for line in placed),
                  f"# At rest: data remove block {x} {hub - 60} 0 built_arms", ""]
    (HERE / "photo-commands-mills.txt").write_text("\n".join(photo), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()

"""Finds places to photograph each building from: rays are cast through the block map, as the eye would see it."""
import math

EYE = 1.62
FLAT = ("short_grass", "fern", "poppy", "cornflower", "daisy", "dandelion", "azure", "allium", "carpet", "banner", "pane", "fence", "stake", "charter", "wheat", "torch", ":air", "chain", "lantern")
WAY = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}


def ray(solid, eye, way, far=70):
    """The first block hit and how far away it is."""
    x, y, z = (math.floor(c) for c in eye)
    step, at, each = [], [], []
    for c, d in zip(eye, way):
        step.append(1 if d > 0 else -1)
        each.append(abs(1 / d) if d else 1e9)
        at.append(((math.floor(c) + 1 - c) if d > 0 else (c - math.floor(c))) * each[-1] if d else 1e9)
    cell, t = [x, y, z], 0
    while t < far:
        if tuple(cell) in solid:
            return tuple(cell), t
        i = at.index(min(at))
        t = at[i]
        at[i] += each[i]
        cell[i] += step[i]
    return None, far


def look(eye, to):
    dx, dy, dz = (b - a for a, b in zip(eye, to))
    return math.degrees(math.atan2(-dx, dz)), -math.degrees(math.atan2(dy, math.hypot(dx, dz)))


def ways(yaw, pitch, wide=60, high=36, columns=30, rows=18):
    """Rays over the middle of a picture."""
    for i in range(columns):
        for j in range(rows):
            a, b = math.radians(yaw + (i + 0.5) / columns * wide - wide / 2), math.radians(pitch + (j + 0.5) / rows * high - high / 2)
            yield -math.sin(a) * math.cos(b), -math.sin(b), math.cos(a) * math.cos(b)


def best(solid, mine, name, front):
    spots = [p for p, n in mine.items() if n == name]
    lo, hi = [min(p[i] for p in spots) for i in range(3)], [max(p[i] for p in spots) for i in range(3)]
    middle = [(lo[i] + hi[i] + 1) / 2 for i in range(3)]
    fx, fz = WAY[front]
    face = [middle[0] + fx * (hi[0] - lo[0]) / 2, -57.0 if name != "watchtower" else -53.0, middle[2] + fz * (hi[2] - lo[2]) / 2]
    found = []
    for turn in range(-75, 76, 5):
        for far in (8.5, 10, 11.5, 13):
            for feet in range(-60, -45):
                a = math.radians(turn)
                wx, wz = fx * math.cos(a) - fz * math.sin(a), fz * math.cos(a) + fx * math.sin(a)
                eye = (round(face[0] + wx * far) + 0.5, feet + EYE, round(face[2] + wz * far) + 0.5)
                if any((math.floor(eye[0]) + i, feet + j, math.floor(eye[2]) + k) in solid for i in (-1, 0, 1) for j in (0, 1, 2) for k in (-1, 0, 1)):
                    continue
                yaw, pitch = look(eye, face)
                # The front itself, not only the roof, must be in clear view.
                targets = [(x + 0.5, y + 0.5, (lo[2] if fz < 0 else hi[2]) + (0.5 - fz * 0.0)) for x in range(lo[0] + 1, hi[0], 2) for y in (-60, -59, -58, -56)]
                clear = 0
                for target in targets:
                    d = [b - c for b, c in zip(target, eye)]
                    n = math.sqrt(sum(q * q for q in d))
                    hit, _ = ray(solid, eye, [q / n for q in d], n + 6)
                    clear += hit is None or mine.get(hit) == name
                if clear < len(targets) * 0.45:
                    continue
                found.append((clear / len(targets) - abs(feet + 58) * 0.035 - abs(abs(turn) - 30) * 0.004, eye, feet, yaw, pitch))
    views = []
    for score, eye, feet, yaw, pitch in sorted(found, reverse=True)[:60]:
        hits = [ray(solid, eye, w) for w in ways(yaw, pitch, columns=20, rows=12)]
        near = sum(d < 7 and mine.get(p) != name and p[1] > -61 for p, d in hits if p) / len(hits)
        own = sum(mine.get(p) == name for p, d in hits if p) / len(hits)
        views.append((score + min(own, 0.6) - 2.5 * near, own, near, f"tp @s {eye[0]} {feet} {eye[2]} {yaw:.0f} {pitch:.0f}"))
    return max(views) if views else None


def street(solid, mine):
    """Along the street, where the most houses show and nothing is in the way."""
    found = []
    for x in range(594, 656):
        for z in (594, 595, 596, 597, 598, 599):
            for feet in range(-60, -57):
                eye = (x + 0.5, feet + EYE, z + 0.5)
                if any((x + i, feet + j, z + k) in solid for i in (-1, 0, 1) for j in (0, 1, 2) for k in (-1, 0, 1)):
                    continue
                for yaw in (-90, 90):
                    seen = {}
                    near = 0
                    for w in ways(yaw, 2, columns=20, rows=10):
                        p, d = ray(solid, eye, w)
                        if p in mine:
                            seen[mine[p]] = seen.get(mine[p], 0) + 1
                        near += p is not None and p[1] > -61 and d < 7
                    found.append((sum(math.sqrt(n) for n in seen.values()) - near * 0.4, len(seen), near, f"tp @s {eye[0]} {feet} {eye[2]} {yaw} 2"))
    return [max((f for f in found if f[3].endswith(f" {yaw} 2")), key=lambda f: f[0]) for yaw in (-90, 90)]


NAMES = dict(home="the home", guard_house="the guard house", storehouse="the storehouse", bakery="the bakery", kitchen="the kitchen", smithy="the smithy", shop="the shop", yard="the builders' yard",
             barracks="the barracks", watchtower="the watchtower", lodging="the lodging house")


def lines(everything, mine, fronts):
    solid = {p for p, s in everything.items() if not any(w in s for w in FLAT) or "shutter" in s}
    solid |= {(x, -61, z) for x in range(560, 690) for z in range(550, 670)}
    out = ["# Cameras, each checked against the blocks: the eye in the open, and a clear line to the front. At night: time set 14000.", "#   tp @s 624.5 -44 575 0 32 the whole town"]
    for found, what in zip(street(solid, mine), ("along the street", "the other way")):
        print(what, found)
        out.append(f"#   {found[3]} {what}")
    for name, front in fronts.items():
        found = best(solid, mine, name, front)
        print(name, found)
        out.append(f"#   {found[3]} {NAMES[name]}" if found else f"#   no clear place for {name}")
    out += ["#   tp @s 608.5 -59 594.5 63 -4 the shop's awning, from the street", "#   tp @s 608.5 -59 597 118 -10 the front of the storehouse, from the street"]
    return out

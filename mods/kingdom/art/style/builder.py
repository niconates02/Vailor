"""Builds houses from drawings of their walls and writes them as commands of the game."""

BACK = {"north": "south", "south": "north", "east": "west", "west": "east"}
STEP = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
LATE = ("shutter", "flower_box", "bracket", "lantern", "torch", "ladder", "door", "bed", "sign", "banner", "carpet", "charter", "button", "chain", "candle", "potted", "campfire",
        "leaves", "vine", "short_grass", "fern", "poppy", "cornflower", "daisy", "dandelion", "allium", "azure", "tulip", "peony", "rose_bush", "lilac", "gate", "pane", "bars")
LAST = ("lantern", "torch", "carpet", "charter", "banner", "sign", "vine", "button", "candle", "potted")
OWN = "vailor_kingdom:"
STYLE = ("daub", "thatch", "shingles", "shutter", "bracket", "leaded", "flower_box", "chimney_pot", "charter", "stake", "hearthstone")


def full(name):
    return name if ":" in name else (OWN if any(w in name.split("[")[0] for w in STYLE) else "minecraft:") + name


class Town:
    def __init__(self):
        self.blocks = {}
        self.extra = {}

    def put(self, x, y, z, state):
        if state is None:
            self.blocks.pop((x, y, z), None)
        else:
            self.blocks[(x, y, z)] = full(state)

    def commands(self, spots):
        """As few fills as is easy: big boxes of one block first, then what hangs on others."""
        def turn(state):
            name = state.split("[")[0]
            return 2 if any(w in name for w in LAST) else 1 if any(w in name for w in LATE) else 0
        out = []
        for when in range(3):
            left = {p: s for p, s in spots.items() if turn(s) == when}
            for p in sorted(left, key=lambda q: (q[1], q[2], q[0])):
                if p not in left:
                    continue
                state = left[p]
                x, y, z = p
                far = [x, y, z]
                paired = any(w in state for w in ("half=lower", "half=upper", "part=head", "part=foot", "chest["))
                for axis in () if paired else (0, 2, 1):
                    while True:
                        far[axis] += 1
                        side = [(i, j, k) for i in range(x, far[0] + 1) for j in range(y, far[1] + 1) for k in range(z, far[2] + 1) if (i, j, k)[axis] == far[axis]]
                        if any(left.get(q) != state for q in side):
                            far[axis] -= 1
                            break
                for i in range(x, far[0] + 1):
                    for j in range(y, far[1] + 1):
                        for k in range(z, far[2] + 1):
                            del left[(i, j, k)]
                one = (far[0], far[1], far[2]) == p
                out.append(f"setblock {x} {y} {z} {state}" if one else f"fill {x} {y} {z} {far[0]} {far[1]} {far[2]} {state}")
        return out


class House:
    """u runs along the front from its left end on the map, v from the front to the back, y from the ground."""

    def __init__(self, town, x, z, width, front, ground=-60):
        self.town, self.x, self.z, self.width, self.front, self.ground = town, x, z, width, front, ground
        self.mine = set()
        self.key = {}

    def at(self, u, y, v):
        return (self.x + u, self.ground + y, self.z + v if self.front == "north" else self.z - v)

    def way(self, name):
        """front, back, left (low u) and right (high u) as the compass has them."""
        return {"front": self.front, "back": BACK[self.front], "left": "west", "right": "east"}[name]

    def put(self, u, y, v, state):
        if state is not None:
            for word in ("front", "back", "left", "right"):
                state = state.replace("@" + word, self.way(word))
            state = state.replace("@u", "x").replace("@v", "z")
        spot = self.at(u, y, v)
        self.town.put(*spot, state)
        self.mine.add(spot)

    def box(self, u0, y0, v0, u1, y1, v1, state):
        for u in range(min(u0, u1), max(u0, u1) + 1):
            for y in range(y0, y1 + 1):
                for v in range(min(v0, v1), max(v0, v1) + 1):
                    self.put(u, y, v, state)

    def wall(self, side, line, start, top, rows):
        """rows from the top down, each read along u or, on the sides, from front to back. A slash leans as it would on that reading."""
        for r, row in enumerate(rows):
            for i, c in enumerate(row):
                u, v = (start + i, line) if side in ("front", "back") else (line, start + i)
                if c == " ":
                    continue
                self.put(u, top - r, v, self.picture(c, side))

    def picture(self, c, side):
        flat = side in ("front", "back")
        axis = "z" if flat else "x"
        ahead = flat or self.front == "north"
        k = self.key
        if c in "/\\X|":
            brace = {"X": "cross", "|": "upright"}.get(c) or ("rising" if (c == "/") == ahead else "falling")
            return f"{k['timber']}_braced_{k['daub']}[axis={axis},brace={brace}]"
        along = "@u" if flat else "@v"
        return {"#": f"{k['log']}[axis=y]", "=": f"{k['log']}[axis={along}]", "o": f"{k['log']}[axis={'@v' if flat else '@u'}]", "d": k["daub"], "s": k["stone"],
                "g": k.get("glass", "leaded_glass_pane"), ".": "air", "D": f"{k['door']}[facing=@{BACKWARD[side]},half=upper]", "L": f"{k['door']}[facing=@{BACKWARD[side]},half=lower]",
                **k.get("more", {})}[c]

    def ring(self, u0, v0, u1, v1, y, log=None):
        log = log or self.key["log"]
        for u in range(u0, u1 + 1):
            for v in (v0, v1):
                self.put(u, y, v, f"{log}[axis=@u]")
        for v in range(v0, v1 + 1):
            for u in (u0, u1):
                self.put(u, y, v, f"{log}[axis=@v]")

    # ---- Roofs

    def stair(self, roof, facing, top=False):
        return f"{roof}_stairs[facing=@{facing}{',half=top' if top else ''}]"

    def roof(self, along, low, high, start, end, y, roof, trim=None, over=1, verge=1, low_y=None, eaves=True):
        """Two slopes that meet. along: which way the ridge runs. low..high are the walls under the eaves, y the first course above them.

        low_y sets the low side deeper, so that its slope runs on further down.
        """
        def put(s, h, a, state):
            self.put(*((s, h, a) if along == "v" else (a, h, s)), state)
        up, down = ("right", "left") if along == "v" else ("back", "front")
        left = {s: (low_y if low_y is not None else y) + s - low for s in range(low - over, high + over + 1)}
        right = {s: y + high - s for s in left}
        for a in range(start - verge, end + verge + 1):
            edge = a < start or a > end
            for s in left:
                h = min(left[s], right[s])
                facing = up if left[s] <= right[s] else down
                if left[s] == right[s]:
                    put(s, h, a, f"{roof}_slab")
                else:
                    put(s, h, a, self.stair(roof, facing))
                if edge and trim and low - over < s < high + over:
                    put(s, h - 1, a, self.stair(trim, down if facing == up else up, True))
        return max(min(left[s], right[s]) for s in left)

    def gable(self, along, line, low, high, y, rows):
        side = "front" if along == "v" else "left"
        for r, row in enumerate(rows):
            self.wall(side, line, low + 1 + r, y + r, [row])

    def hip(self, u0, v0, u1, v1, y, roof, courses=99):
        k = 0
        while u0 + k <= u1 - k and v0 + k <= v1 - k and k < courses:
            a, b, c, d = u0 + k, u1 - k, v0 + k, v1 - k
            for u in range(a, b + 1):
                for v in range(c, d + 1):
                    ways = [w for w, on in (("right", u == a), ("left", u == b), ("back", v == c), ("front", v == d)) if on]
                    if not ways:
                        continue
                    if a == b or c == d:
                        self.put(u, y + k, v, f"{roof}_slab")
                    else:
                        self.put(u, y + k, v, self.stair(roof, ways[-1]))
            k += 1
        return y + k

    # ---- Parts

    def window(self, side, u, y, v, wood, tall=1, wide=1, box=None):
        """Shutters, and a flower box, on the outside of panes that are already in the wall."""
        du, dv = {"front": (0, -1), "back": (0, 1), "left": (-1, 0), "right": (1, 0)}[side]
        for w in range(wide):
            for t in range(tall):
                a, b = (u + w, v) if side in ("front", "back") else (u, v + w)
                self.put(a + du, y + t, b + dv, f"{wood}_shutter[facing=@{side},open=true]")
        if box:
            for w in range(wide):
                a, b = (u + w, v) if side in ("front", "back") else (u, v + w)
                self.put(a + du, y - 1, b + dv, f"flower_box[facing=@{side},plants={box}]")

    def furnish(self, things):
        for (u, y, v), state in things.items():
            self.put(u, y, v, state)

    def bed(self, u, y, v, color, head="back"):
        du, dv = {"back": (0, 1), "front": (0, -1), "left": (-1, 0), "right": (1, 0)}[head]
        self.put(u, y, v, f"{color}_bed[facing=@{head},part=foot]")
        self.put(u + du, y, v + dv, f"{color}_bed[facing=@{head},part=head]")

    def chimney(self, u, v, base, top, brick, pots=1):
        self.box(u, base, v, u, top, v, brick)
        self.put(u, top + 1, v, "chimney_pot")


BACKWARD = {"front": "back", "back": "front", "left": "right", "right": "left"}


def settle(blocks):
    """What the game works out for itself from the neighbours: corners of stairs, panes, fences, walls. For the preview only."""
    out = {}
    def parse(s):
        n, _, p = s.partition("[")
        return n, dict(q.split("=") for q in p.rstrip("]").split(",") if q)
    known = {p: parse(s) for p, s in blocks.items()}
    def solid(p):
        return p in known and not any(w in known[p][0] for w in ("stairs", "slab", "pane", "fence", "wall", "door", "lantern", "bed", "glass", "torch", "shutter", "leaves", "box", "bracket", "air", "charter", "stake", "pot", "carpet", "chest", "campfire", "grass", "path", "poppy", "wheat", "sign", "banner", "ladder", "anvil", "grindstone", "chain", "bars", "stonecutter"))
    left = {"north": "west", "west": "south", "south": "east", "east": "north"}
    for (x, y, z), (n, p) in known.items():
        p = dict(p)
        near = lambda d: (x + STEP[d][0], y, z + STEP[d][1])
        if n.endswith("_stairs"):
            p.setdefault("half", "bottom"); f = p["facing"]
            def stair(d):
                q = known.get(near(d))
                return q[1] if q and q[0].endswith("_stairs") and q[1].get("half", "bottom") == p["half"] else None
            def take(d):
                q = stair(d)
                return not q or q["facing"] != f
            shape = "straight"
            q = stair(f)
            if q and q["facing"] not in (f, BACK[f]) and take(BACK[q["facing"]]):
                shape = "outer_left" if q["facing"] == left[f] else "outer_right"
            else:
                q = stair(BACK[f])
                if q and q["facing"] not in (f, BACK[f]) and take(q["facing"]):
                    shape = "inner_left" if q["facing"] == left[f] else "inner_right"
            p["shape"] = shape
        elif n.endswith("_slab"):
            p.setdefault("type", "bottom")
        elif n.endswith(("pane", "_fence", "bars")):
            for d in STEP:
                q = known.get(near(d))
                p[d] = "true" if solid(near(d)) or q and (q[0].endswith(("pane", "bars")) if n.endswith(("pane", "bars")) else q[0].endswith(("_fence", "gate"))) else "false"
        elif n.endswith("_wall"):
            for d in STEP:
                q = known.get(near(d))
                p[d] = "low" if solid(near(d)) or q and q[0].endswith(("_wall", "gate")) else "none"
            p["up"] = "true"
        elif "shutter" in n:
            l = left[BACK[p["facing"]]]
            i = 0
            q = (x, y, z)
            while known.get((q[0] + STEP[l][0], y, q[2] + STEP[l][1]), ("",))[0] == n and i < 9:
                q = (q[0] + STEP[l][0], y, q[2] + STEP[l][1]); i += 1
            r = known.get(near(BACK[l]), ("",))[0] == n
            p["leaves"] = "right" if i % 2 else "left" if r else "single"
        elif n.endswith("_door"):
            p.setdefault("hinge", "left"); p.setdefault("open", "false")
        elif n.endswith("log") or n.endswith("wood"):
            p.setdefault("axis", "y")
        elif "trapdoor" in n:
            p.setdefault("half", "bottom"); p.setdefault("open", "false")
        elif n.endswith("lantern"):
            p.setdefault("hanging", "false")
        elif n.endswith("campfire"):
            p.setdefault("lit", "true"); p.setdefault("facing", "north")
        elif n.endswith(("furnace", "smoker")):
            p.setdefault("lit", "false")
        elif n.endswith("barrel"):
            p.setdefault("facing", "up"); p.setdefault("open", "false")
        elif n.endswith("charter"):
            p.setdefault("sealed", "true")
        out[(x, y, z)] = n + ("[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]" if p else "")
    return {p: s for p, s in out.items() if not s.startswith("minecraft:air")}

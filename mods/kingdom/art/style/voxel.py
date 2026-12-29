"""Draws a town of blocks with the real models and textures of the game and of this mod, without the game."""
import io, json, math, sys, zipfile
from pathlib import Path
import numpy as np
from PIL import Image

JAR = zipfile.ZipFile(Path.home() / ".gradle/caches/fabric-loom/26.4.1/minecraft-client-only.jar")
STATES = None
OWN = None
SOLID_SKIP = ("glass", "leaves", "pane", "stairs", "slab", "fence", "wall", "door", "farmland", "path", "chest", "bed", "lantern", "campfire", "anvil", "grindstone",
              "stonecutter", "lectern", "hopper", "carpet", "bracket", "shutter", "flower_box", "pot", "torch", "bars", "chain", "ladder", "charter", "stake", "hearthstone", "sign", "composter",
              "cauldron", "candle", "banner", "bell", "button", "azalea", "shelf", "rod", "barrier")
DIRS = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
CORNERS = {"north": ((1, 1, 0), (1, 0, 0), (0, 1, 0)), "south": ((0, 1, 1), (0, 0, 1), (1, 1, 1)), "west": ((0, 1, 0), (0, 0, 0), (0, 1, 1)),
           "east": ((1, 1, 1), (1, 0, 1), (1, 1, 0)), "up": ((0, 1, 0), (0, 1, 1), (1, 1, 0)), "down": ((0, 0, 1), (0, 0, 0), (1, 0, 1))}
memo = {}


def setup(states, own):
    global STATES, OWN
    STATES, OWN = Path(states), Path(own)


def read(kind, ref):
    ns, _, name = ref.rpartition(":")
    ns = ns or "minecraft"
    key = (kind, ns, name)
    if key in memo:
        return memo[key]
    path = f"assets/{ns}/{kind}/{name}"
    for ending in (".json", ".png"):
        own = OWN / (path + ending)
        for base in [own] + ([STATES / f"{kind}/{name}{ending}"] if kind == "blockstates" else []):
            if base.exists():
                memo[key] = json.loads(base.read_text(encoding="utf-8")) if ending == ".json" else Image.open(base).convert("RGBA")
                return memo[key]
        if path + ending in JAR.NameToInfo:
            raw = JAR.read(path + ending)
            memo[key] = json.loads(raw) if ending == ".json" else Image.open(io.BytesIO(raw)).convert("RGBA")
            return memo[key]
    memo[key] = None
    return None


def rot(axis, degrees):
    c, s = round(math.cos(math.radians(degrees)), 9), round(math.sin(math.radians(degrees)), 9)
    m = np.eye(3)
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    m[i, i] = m[j, j] = c
    m[i, j], m[j, i] = -s, s
    return m


def texture(ref, tint):
    key = ("array", ref, tint)
    if key not in memo:
        im = read("textures", ref)
        if im is None:
            im = Image.new("RGBA", (16, 16), (255, 0, 255, 255))
        a = np.asarray(im.crop((0, 0, 16, 16)), dtype=float).copy()
        if tint:
            a[..., :3] *= np.array(tint) / 255
        memo[key] = a
    return memo[key]


def model(ref):
    key = ("model", ref)
    if key not in memo:
        m = read("models", ref)
        if m is None:
            memo[key] = ({}, [])
        else:
            tex, elements = model(m["parent"]) if "parent" in m and not m["parent"].startswith("builtin") else ({}, [])
            memo[key] = ({**tex, **m.get("textures", {})}, m.get("elements", elements))
    return memo[key]


def baked(state):
    """Quads of one state: (three corners, uv, uv turn, texture, cull side, shade)."""
    key = ("baked", state)
    if key in memo:
        return memo[key]
    name, _, props = state.partition("[")
    have = dict(p.split("=") for p in props.rstrip("]").split(",") if p)
    spec = read("blockstates", name)
    applied = []
    if spec is None:
        pass
    elif "variants" in spec:
        for when, apply in spec["variants"].items():
            if all(have.get(k, v) == v for k, v in (p.split("=") for p in when.split(",") if p)):
                applied.append(apply)
                break
    else:
        def holds(when):
            if "OR" in when:
                return any(holds(w) for w in when["OR"])
            if "AND" in when:
                return all(holds(w) for w in when["AND"])
            return all(have.get(k, "false") in str(v).split("|") for k, v in when.items())
        applied = [p["apply"] for p in spec["multipart"] if holds(p.get("when", {}))]
    tint = (124, 189, 107) if any(n in name for n in ("grass", "fern")) else (99, 150, 60) if "oak_leaves" in name or "vine" in name else (97, 153, 97) if "spruce_leaves" in name else (63, 118, 228) if name.endswith("water") else None
    quads = []
    for apply in applied:
        apply = apply[0] if isinstance(apply, list) else apply
        tex, elements = model(apply["model"])
        turn = rot("y", -apply.get("y", 0)) @ rot("x", -apply.get("x", 0))
        for e in elements:
            r = e.get("rotation")
            local, origin = np.eye(3), np.zeros(3)
            if r and "axis" in r:
                local, origin = rot(r["axis"], r["angle"]), np.array(r["origin"], float)
                if r.get("rescale"):
                    s = 1 / math.cos(math.radians(r["angle"]))
                    local = local @ np.diag([1 if a == r["axis"] else s for a in "xyz"])
            for face, f in e["faces"].items():
                low, high = np.array(e["from"], float), np.array(e["to"], float)
                pts = [np.array([(high if c[i] else low)[i] for i in range(3)]) for c in CORNERS[face]]
                pts = [turn @ ((local @ (p - origin) + origin) / 16 - 0.5) + 0.5 for p in pts]
                (x0, y0, z0), (x1, y1, z1) = low, high
                uv = f.get("uv") or {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
                                     "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}[face]
                ref = f["texture"]
                while isinstance(ref, str) and ref.startswith("#"):
                    ref = tex.get(ref[1:], "missing")
                ref = ref["sprite"] if isinstance(ref, dict) else ref
                cull = None
                if "cullface" in f:
                    d = turn @ np.array(DIRS[f["cullface"]])
                    cull = tuple(int(round(v)) for v in d)
                quads.append((pts, uv, f.get("rotation", 0), texture(ref, tint if "tintindex" in f else None), cull, e.get("shade", True)))
    memo[key] = quads
    return quads


def solid(state):
    return state is not None and not any(w in state.partition("[")[0] for w in SOLID_SKIP) and "air" != state.split(":")[-1] and len(baked(state)) == 6


def draw(world, size, yaw, pitch, scale, look, back=(150, 186, 226), only=None, up=2):
    """Straight-on projection. yaw 0 looks north from the south; look is the block in the middle."""
    w, h = size[0] * up, size[1] * up
    scale *= up
    image = np.zeros((h, w, 3)) + np.array(back, float)
    depth = np.full((h, w), np.inf)
    view = rot("x", pitch) @ rot("y", yaw)
    look = np.array(look, float)
    clear = []
    full = {p: solid(s) for p, s in world.items()}
    def paint(pts, uv, turn, tex, shaded, blend):
        v = [view @ (p - look) for p in pts]
        if np.cross(v[1] - v[0], v[2] - v[0])[2] <= 1e-9:
            return
        n = np.cross(pts[1] - pts[0], pts[2] - pts[0]); n = n / (np.linalg.norm(n) + 1e-12)
        light = (0.8 * n[2] ** 2 + 0.6 * n[0] ** 2 + (1.0 if n[1] > 0 else 0.5) * n[1] ** 2) if shaded else 1
        s = [np.array((w / 2 + p[0] * scale, h / 2 - p[1] * scale)) for p in v]
        down, right = s[1] - s[0], s[2] - s[0]
        c = np.array([s[0], s[1], s[2], s[1] + right])
        x0, y0 = np.maximum(np.floor(c.min(0)).astype(int), 0)
        x1, y1 = np.minimum(np.ceil(c.max(0)).astype(int) + 1, (w, h))
        det = right[0] * down[1] - right[1] * down[0]
        if x0 >= x1 or y0 >= y1 or abs(det) < 1e-9:
            return
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        dx, dy = gx - s[0][0], gy - s[0][1]
        a = (dx * down[1] - dy * down[0]) / det
        b = (right[0] * dy - right[1] * dx) / det
        z = -(v[0][2] + a * (v[2][2] - v[0][2]) + b * (v[1][2] - v[0][2]))
        ua, ub = {0: (a, b), 90: (b, 1 - a), 180: (1 - a, 1 - b), 270: (1 - b, a)}[turn]
        tu = np.clip((uv[0] + ua * (uv[2] - uv[0])).astype(int), 0, 15)
        tv = np.clip((uv[1] + ub * (uv[3] - uv[1])).astype(int), 0, 15)
        color = tex[tv, tu]
        hit = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z < depth[y0:y1, x0:x1] - 1e-6) & (color[..., 3] > (8 if blend else 127))
        part = image[y0:y1, x0:x1]
        if blend:
            alpha = (color[..., 3:] / 255)[hit]
            part[hit] = color[..., :3][hit] * light * alpha + part[hit] * (1 - alpha)
        else:
            depth[y0:y1, x0:x1][hit] = z[hit]
            part[hit] = color[..., :3][hit] * light
    for pos, state in world.items():
        if only and not only(pos):
            continue
        if full[pos] and all(full.get(tuple(np.add(pos, d))) for d in DIRS.values()):
            continue
        at = np.array(pos, float)
        for pts, uv, turn, tex, cull, shaded in baked(state):
            if cull and (full.get((pos[0] + cull[0], pos[1] + cull[1], pos[2] + cull[2])) and (not only or only((pos[0] + cull[0], pos[1] + cull[1], pos[2] + cull[2])))):
                continue
            pts = [p + at for p in pts]
            if (tex[..., 3] % 255 != 0).any():
                clear.append((pts, uv, turn, tex, shaded))
            else:
                paint(pts, uv, turn, tex, shaded, False)
    clear.sort(key=lambda q: (view @ (sum(q[0]) / 3 - look))[2])
    for q in clear:
        paint(*q, True)
    im = Image.fromarray(np.clip(image, 0, 255).astype("uint8"))
    return im.resize(size, Image.LANCZOS) if up > 1 else im

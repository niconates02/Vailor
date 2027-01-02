"""Looks through every recipe of the pack and of vanilla for a way to get something for nothing.

A set of recipes that together takes nothing away and leaves something over is a linear programme; it finds loops of any
length across all mods. Fuel, time and wear are not counted. Needs scipy. Run from the root: python tools/balance/loops.py
"""
import csv, glob, json, os, sys
import numpy as np
from scipy.optimize import linprog
from scipy.sparse import lil_matrix

VANILLA = '.mc-sources/minecraft/data'
MODS = [m for m in os.listdir('mods') if m not in ('kingdom', 'arcana')]
ROOTS = [VANILLA] + [f'mods/{m}/src/main/resources/data' for m in MODS]
LEFT = {'minecraft:water_bucket': 'minecraft:bucket', 'minecraft:lava_bucket': 'minecraft:bucket', 'minecraft:milk_bucket': 'minecraft:bucket',
        'minecraft:powder_snow_bucket': 'minecraft:bucket', 'minecraft:honey_bottle': 'minecraft:glass_bottle', 'minecraft:dragon_breath': 'minecraft:glass_bottle'}
BROKEN = [('minecraft:clay', 'minecraft:clay_ball', 4), ('minecraft:snow_block', 'minecraft:snowball', 4), ('minecraft:glowstone', 'minecraft:glowstone_dust', 4),
          ('minecraft:melon', 'minecraft:melon_slice', 7), ('minecraft:sea_lantern', 'minecraft:prismarine_crystals', 3), ('minecraft:bookshelf', 'minecraft:book', 3)]
full = lambda i: i if ':' in i else 'minecraft:' + i

tags = {}
for root in ROOTS:
    for f in glob.glob(root + '/*/tags/item/**/*.json', recursive=True):
        f = f.replace('\\', '/'); space, name = f[len(root) + 1:].split('/tags/item/')
        tags.setdefault(f'{space}:{name[:-5]}', []).extend(v if isinstance(v, str) else v['id'] for v in json.load(open(f, encoding='utf8')).get('values', []))
# Fabric's own common tags, as far as recipes here need them.
for m in ('iron', 'gold', 'copper', 'netherite'):
    tags.setdefault(f'c:ingots/{m}', []).append(f'minecraft:{m}_ingot')

recipes = []  # (name, inputs, outputs)
unknown = {}
def add(name, takes, gives): recipes.append((name, takes, gives))
def slot(i):
    if isinstance(i, dict): return slot(i.get('ingredient', i.get('items', i.get('base'))))
    return '|'.join(sorted(map(full, i))) if isinstance(i, list) else (i if i.startswith('#') else full(i))
def count(items):
    out = {}
    for i, n in items: out[i] = out.get(i, 0) + n
    return out
def stack(r): return (full(r), 1) if isinstance(r, str) else (full(r['id']), r.get('count', 1))

for root in ROOTS:
    for f in glob.glob(root + '/*/recipe/**/*.json', recursive=True):
        r = json.load(open(f, encoding='utf8')); kind = r.get('type', '').split(':')[-1]; name = os.path.basename(f)[:-5]
        name = f"{f.replace(chr(92), '/').split('/data/')[-1].split('/')[0]}:{name}({kind})"
        if kind == 'crafting_shaped': takes = [(slot(r['key'][c]), 1) for row in r['pattern'] for c in row if c != ' ']
        elif 'ingredients' in r: takes = [(slot(i), i.get('count', 1) if isinstance(i, dict) else 1) for i in r['ingredients']]
        elif 'ingredient' in r: takes = [(slot(r['ingredient']), 1)]
        elif kind == 'crafting_transmute': takes = [(slot(r['input']), 1), (slot(r['material']), 1)]
        elif kind == 'smithing_transform': takes = [(slot(r[k]), 1) for k in ('base', 'addition', 'template') if k in r]
        else: unknown[kind] = unknown.get(kind, 0) + 1; continue
        if 'results' not in r and not isinstance(r['result'], str) and 'id' not in r['result']: unknown[name] = 1; continue
        gives = [stack(x) for x in r['results']] if 'results' in r else [stack(r['result'])]
        n = r.get('portions', 1)
        if n != 1: gives = [(i, c * n) for i, c in gives]
        if 'serving' in r: takes.append((stack(r['serving'])[0], n))
        gives += [(LEFT[i], c) for i, c in takes if i in LEFT]
        add(name, count(takes), count(gives))
for a, b, n in BROKEN: add(f'break {a}', {a: 1}, {b: n})
table = 'mods/machina/src/main/resources/metallurgy/'
piece = {}
for row in csv.DictReader(open(table + 'substances.tsv', encoding='utf8'), delimiter='\t'): piece[row['id']] = row['home'] + ':' + row['piece']
for row in csv.DictReader(open(table + 'alloys.tsv', encoding='utf8'), delimiter='\t'): piece[row['id']] = f"vailor_machina:{row['id']}_ingot"
for row in csv.DictReader(open(table + 'alloys.tsv', encoding='utf8'), delimiter='\t'):
    parts = {piece[p.split(':')[0]]: int(p.split(':')[1]) for p in row['parts'].split()}
    add(f"alloy {row['id']}", parts, {piece[row['id']]: sum(parts.values())})

if '--prove' in sys.argv:  # Three planted steps that give a stick for nothing: the search must find them.
    add('planted 1', {'vailor_machina:tin_ingot': 2}, {'vailor_wilds:planted': 1}); add('planted 2', {'vailor_wilds:planted': 1}, {'#c:ingots/tin': 2, 'minecraft:stick': 1})
    add('planted 3', {'#c:ingots/tin': 9}, {'vailor_machina:tin_block': 1})

# Choosing an item for a slot that takes several is a free recipe of its own.
seen, todo = set(), [i for _, t, _ in recipes for i in t]
while todo:
    i = todo.pop()
    if i in seen or not (i.startswith('#') or '|' in i): continue
    seen.add(i)
    for v in (i.split('|') if '|' in i else tags.get(i[1:], [])):
        v = v if v.startswith('#') else full(v)
        add(f'{v} as {i[:60]}', {v: 1}, {i: 1}); todo.append(v)

items = sorted({i for _, t, g in recipes for i in (*t, *g)}); at = {i: k for k, i in enumerate(items)}
print(len(recipes), 'steps,', len(items), 'things; not looked at:', unknown)
off, found = set(), 0
while found < 25:
    use = [k for k in range(len(recipes)) if k not in off]
    A = lil_matrix((len(items), len(use)))
    for c, k in enumerate(use):
        for i, n in recipes[k][1].items(): A[at[i], c] -= n
        for i, n in recipes[k][2].items(): A[at[i], c] += n
    A = A.tocsr(); gain = np.asarray(A.sum(axis=0)).ravel()
    real = np.array([0 if i.startswith('#') or '|' in i else 1 for i in items]); gain = np.asarray(real @ A).ravel()
    s = linprog(-gain + 1e-4, A_ub=-A, b_ub=np.zeros(len(items)), bounds=(0, 1), method='highs')
    if s.status != 0: sys.exit('the search itself failed: ' + s.message)
    if -s.fun < 1e-3: break
    # One small loop out of all of them: the shortest that leaves something over.
    left = A @ s.x; best = None
    for i in np.argsort(-left)[:12]:
        if left[i] < 1e-6 or not real[i]: continue
        b = np.zeros(len(items)); b[i] = -1
        t = linprog(np.ones(len(use)), A_ub=-A, b_ub=b, bounds=(0, None), method='highs')
        if t.status == 0 and (best is None or t.fun < best[0]): best = (t.fun, i, t.x)
    if best is None: break
    found += 1; print(f'\nLOOP {found}: 1 {items[best[1]]} out of nothing')
    steps = [(best[2][c], use[c]) for c in np.nonzero(best[2] > 1e-7)[0]]
    for n, k in steps:
        if ' as ' not in recipes[k][0]: print(f'   {n:.3g} x {recipes[k][0]}: {recipes[k][1]} -> {recipes[k][2]}')
    # Leave out the most generous step and look for others.
    off.add(max((x for x in steps if ' as ' not in recipes[x[1]][0]), key=lambda x: sum(recipes[x[1]][2].values()) / max(1, sum(recipes[x[1]][1].values())))[1])
print('\nloops found:', found); sys.exit(found > 0)

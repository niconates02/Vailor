import json, runpy, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2] / 'src/main/resources'
lang = {"item.vailor_guide.guide": "Vailor's Guide"}
exec((Path(__file__).parent/'extra_lang.py').read_text(encoding='utf8')) if (Path(__file__).parent/'extra_lang.py').exists() else None
for f in sorted((Path(__file__).parent/'ch').glob('*.py')):
    pages = []
    cid = f.stem
    def page(id, title, text, **kw):
        steps = kw.pop('steps', None)
        pages.append({"id": id, **kw})
        lang[f"guide.vailor_guide.{cid}.{id}"] = title
        if steps:
            for i, s in enumerate(steps): lang[f"guide.vailor_guide.{cid}.{id}.step{i+1}"] = s
        else:
            lang[f"guide.vailor_guide.{cid}.{id}.text"] = "\n".join(' '.join(p.split()) for p in text.strip().split('\n\n')) if '\n\n' in text else "\n".join(l.strip() for l in text.strip().split('\n'))
    env = {'page': page}
    exec(f.read_text(encoding='utf8'), env)
    c = env['CHAPTER']
    lang[f"guide.vailor_guide.{cid}"] = c.pop('name')
    assert not any(q['id'] == 'about' for q in pages)
    lang[f"guide.vailor_guide.{cid}.about"] = c.pop('about')
    c['pages'] = pages
    out = ROOT/'data/vailor_guide/chapters'/(cid+'.json')
    j = json.dumps({k: v for k, v in c.items() if k != 'pages'}, ensure_ascii=False)[:-1] + ', "pages": [\n\t' + ',\n\t'.join(json.dumps(p, ensure_ascii=False) for p in pages) + '\n]}\n'
    json.loads(j); out.write_text(j, encoding='utf8', newline='\n')
(ROOT/'assets/vailor_guide/lang/en_us.json').write_text(json.dumps(lang, indent='\t', ensure_ascii=False)+'\n', encoding='utf8', newline='\n')
print(len(lang), 'words entries')

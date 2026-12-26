#!/usr/bin/env python3
"""Turns a checkout of karhonglim/scenery-of-japan into the app's offline bundle.

    python3 tools/import_site.py ../scenery-of-japan

Writes app/src/main/assets/data.json and photos/ and thumbs/ beside it. Run it again after the site
gets new photos. It fails loudly when the site's data no longer has the shape it expects.
Needs Pillow; fonts are converted only with --fonts (needs fonttools and brotli).
"""
import json, re, shutil, subprocess, sys
from datetime import datetime, timedelta, timezone
from pathlib import Path
from PIL import Image

SITE = Path(sys.argv[1])
APP = Path(__file__).resolve().parent.parent / 'app/src/main'
OUT = APP / 'assets'
load = lambda f: json.loads((SITE / f).read_text('utf8'))

gallery = load('public/gallery/photos.json')['photos']
places = load('public/places.json')
similar = load('app/data/similar.json')
visit = load('app/data/visit.json')
alts = load('app/data/alts.json')
prefs = load('app/data/prefectures.json')
pins, check = places['_pins'], set(places['_check'])

town = {}
for k, v in prefs.items():
    town[k] = k
    for t in v.get('towns', []): town[t] = k
def prefecture(label):
    hit = [town[p.strip()] for p in label.split(',') if p.strip() in town]
    return hit[-1] if hit else None

# The TypeScript files hold plain object literals: node reads them once the types are cut off.
def ts(file, name):
    src = (SITE / file).read_text('utf8')
    src = re.sub(r'export type \w+ = (\{.*?\}|[^;{]+);\n', '', src, flags=re.S)
    m = re.search(r'export const ' + name + r'(?::[^=]+?)? =\s*(.*?);\n(?=\n|//|export|$)', src, re.S)
    if not m: sys.exit(f'{name} not found in {file}')
    return json.loads(subprocess.check_output(['node', '-e', f'process.stdout.write(JSON.stringify({m[1]}))']))

moments = ts('app/data/moments.ts', 'MOMENTS')
areas = ts('app/data/areas.ts', 'AREAS')
land = ts('app/data/land.ts', 'LAND')
slug = lambda s: re.sub(r'[^a-z0-9]+', '-', s.lower().replace('ō', 'o').replace('ū', 'u')).strip('-')
keep = lambda i: similar.get(i, i)
JST = timezone(timedelta(hours=9))
SEASON_MONTH = {'spring': 4, 'summer': 7, 'autumn': 11, 'winter': 1}

photos, spots = [], {}
for p in gallery:
    if p['id'] in similar: continue
    label = places.get(p['id'])
    if not isinstance(label, str): label = None if p['place'] == 'Unplaced photo' else p['place']
    d = datetime.fromtimestamp(p['time'] / 1000, JST) if p.get('time') else None
    fl = round(p.get('fl35') or p.get('fl') or 0)
    exp = p.get('exp')
    shot = ', '.join(filter(None, [
        p.get('f') and f"f/{p['f']:.1f}".removesuffix('.0'),
        exp and (f'{exp:.1f} s'.replace('.0 s', ' s') if exp >= 1 else f'1/{round(1 / exp)} s'),
        p.get('iso') and f"ISO {p['iso']}", fl and f'{fl} mm']))
    pid = slug(label) if label else None
    photos.append({'id': p['id'], 'place': pid, 'date': d.strftime('%Y-%m-%d') if d else None,
                   'month': d.month if d else SEASON_MONTH[p['season']], 'color': p['sw'], 'cap': p.get('cap') or '',
                   'alt': alts.get(p['id'], ''), 'shot': shot, 'score': round(p['c'] * (1 if .18 < p['l'] < .8 else .3), 4)})
    if not label: continue
    at = [p['lat'], p['lon']] if p.get('lat') else (None if p['id'] in check else pins.get(label))
    s = spots.setdefault(pid, {'id': pid, 'name': label, 'pref': prefecture(label), 'at': None})
    if s['name'] != label: sys.exit(f"two places share the id {pid}: {s['name']} / {label}")
    if at and not s['at']: s['at'] = [round(x, 3) for x in at]
for s in spots.values():
    v = visit.get(s['name'])
    if v and v.get('ok'): s |= {'when': v['when'], 'how': v['how'], 'know': v.get('know', ''), 'src': v['src'], 'checked': v['checked']}

ids = {p['id'] for p in photos}
for m in moments:
    m['ids'] = list(dict.fromkeys(keep(i) for i in m['ids'] if keep(i) in ids))
    m.pop('slides', None)
    if not m['ids']: sys.exit(f"no photos left for {m['key']}")
data = {'photos': photos, 'places': sorted(spots.values(), key=lambda s: s['name']), 'moments': moments,
        'areas': [{k: a[k] for k in ('slug', 'name', 'kanji', 'prefs', 'lead')} for a in areas], 'land': land}
OUT.mkdir(parents=True, exist_ok=True)
(OUT / 'data.json').write_text(json.dumps(data, ensure_ascii=False, separators=(',', ':')), 'utf8')

for d in ('photos', 'thumbs'): shutil.rmtree(OUT / d, ignore_errors=True); (OUT / d).mkdir()
for p in photos:
    im = Image.open(SITE / f"public/gallery/full/{p['id']}.jpg").convert('RGB')
    a = im.copy(); a.thumbnail((1200, 1440), Image.LANCZOS); a.save(OUT / f"photos/{p['id']}.webp", quality=78, method=6)
    a = im.copy(); a.thumbnail((480, 640), Image.LANCZOS); a.save(OUT / f"thumbs/{p['id']}.webp", quality=72, method=6)

if '--fonts' in sys.argv:
    from fontTools.ttLib import TTFont
    (APP / 'res/font').mkdir(parents=True, exist_ok=True)
    for a, b in (('shippori-mincho-b1', 'mincho'), ('mplus2-latin', 'mplus')):
        f = TTFont(SITE / f'app/fonts/{a}.woff2'); f.flavor = None; f.save(APP / f'res/font/{b}.ttf')
        print(b, len(f.getBestCmap()), 'glyphs', [(x.axisTag, x.minValue, x.maxValue) for x in f['fvar'].axes] if 'fvar' in f else 'static')

mb = sum(f.stat().st_size for f in OUT.rglob('*') if f.is_file()) / 1e6
print(f"{len(photos)} photos, {len(spots)} places ({sum(1 for s in spots.values() if s['at'])} on the map, "
      f"{sum(1 for s in spots.values() if 'when' in s)} with visit notes, {sum(1 for s in spots.values() if not s['pref'])} without a prefecture), "
      f"{len(moments)} moments, {mb:.1f} MB")

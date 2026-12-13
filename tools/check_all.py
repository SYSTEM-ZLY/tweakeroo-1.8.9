# -*- coding: utf-8 -*-
"""Repeatable static consistency and layout checks for the 1.8.9 rewrite.

Run after every change: python tools/check_all.py
Exit code 1 if any check fails.
"""
import os
import re
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WS = os.path.dirname(ROOT)
SRC = os.path.join(ROOT, 'src', 'main', 'java')
DIST = os.path.join(ROOT, 'build', 'dist')
FIELDS_CSV = os.path.expanduser('~/.gradle/caches/minecraft/de/oceanlabs/mcp/mcp_stable/20/fields.csv')

failures = []
passes = []


def report(ok, name, detail=''):
    (passes if ok else failures).append(name)
    print(('PASS  ' if ok else 'FAIL  ') + name + (('  | ' + detail) if detail else ''))


def read(path):
    with open(path, 'r', encoding='utf-8') as f:
        return f.read()


def src(rel):
    return read(os.path.join(SRC, rel))


ft = src('fi/dy/masa/tweakeroo/config/FeatureToggle.java')
cf = src('fi/dy/masa/tweakeroo/config/Configs.java')
hk = src('fi/dy/masa/tweakeroo/config/Hotkeys.java')
th = src('fi/dy/masa/tweakeroo/tweaks/TweakHandler.java')
ba = src('fi/dy/masa/tweakeroo/tweaks/BridgeAssist.java')
fs = src('fi/dy/masa/tweakeroo/tweaks/FakeSneaking.java')
fc = src('fi/dy/masa/tweakeroo/tweaks/FreeCamera.java')
ap = src('fi/dy/masa/tweakeroo/tweaks/AccuratePlacement.java')
rt = src('fi/dy/masa/tweakeroo/tweaks/RenderTweaks.java')
mx1 = src('fi/dy/masa/tweakeroo/mixin/MixinEntityRenderer.java')
mx2 = src('fi/dy/masa/tweakeroo/mixin/MixinMinecraft.java')
mx3 = src('fi/dy/masa/tweakeroo/mixin/MixinPlayerControllerMP.java')
mixin_cfg = read(os.path.join(ROOT, 'src', 'main', 'resources', 'mixins.tweakeroo189.json'))
gui = src('fi/dy/masa/malilib/gui/ConfigGui.java')
cm = src('fi/dy/masa/malilib/config/ConfigManager.java')
build = read(os.path.join(ROOT, 'build.gradle'))
split = read(os.path.join(ROOT, 'tools', 'split_jars.py'))
all_tweaks = th + ba + fs + fc + ap + rt + mx1 + mx2 + mx3

# --- 1. id / key uniqueness -------------------------------------------------
toggle_rows = re.findall(r'^\s*TWEAK_(\w+)\s*\(\s*"([^"]+)"\s*,\s*"[^"]+"\s*,\s*"([^"]+)"', ft, re.M)
toggle_names = [r[0] for r in toggle_rows]
toggle_ids = [r[1] for r in toggle_rows]
hotkey_ids = re.findall(r'KeybindManager\.create\(\s*"([^"]+)"', hk)
config_rows = re.findall(r'new ConfigInteger\(\s*"([^"]+)"\s*,\s*"[^"]+"\s*,\s*"([^"]+)"', cf, re.M)
config_keys = [c + '.' + n for n, c in config_rows]

report(len(toggle_ids) == len(set(toggle_ids)), 'FeatureToggle ids unique', '%d toggles' % len(toggle_ids))
shared = set(toggle_ids) & set(hotkey_ids)
report(not shared, 'hotkey ids do not collide with toggle ids', 'collisions=%s' % (sorted(shared) or 'none'))
report(len(hotkey_ids) == len(set(hotkey_ids)), 'global hotkey ids unique', '%d hotkeys' % len(hotkey_ids))
report(len(config_keys) == len(set(config_keys)), 'config keys unique', '%d numeric options' % len(config_keys))
report(len(re.findall(r'ConfigManager\.register\(', cf)) == len(config_rows),
       'every numeric option is registered', '%d registrations' % len(config_rows))

# --- 2. no dead switches / unused hotkeys ----------------------------------
dead = [n for n in toggle_names if ('FeatureToggle.TWEAK_' + n) not in all_tweaks]
report(not dead, 'every toggle is actually used at runtime', 'dead=%s' % (dead or 'none'))
hk_names = re.findall(r'public static final KeyBinding (\w+)', hk)
unused_hk = [n for n in hk_names if ('Hotkeys.' + n) not in all_tweaks]
report(not unused_hk, 'every global hotkey is handled', 'unused=%s' % (unused_hk or 'none'))

# --- 3. version consistency -------------------------------------------------
m = re.search(r'^version\s*=\s*"([^"]+)"', build, re.M)
ver = m.group(1) if m else None
version_constants = re.findall(r'VERSION\s*=\s*"([^"]+)"',
                               src('fi/dy/masa/tweakeroo/Tweakeroo89.java') +
                               src('fi/dy/masa/malilib/MaLiLib189.java'))
report(bool(ver) and all(v == ver for v in version_constants) and len(version_constants) == 2,
       '@Mod versions match build.gradle', 'build=%s mods=%s' % (ver, version_constants))
report(ver is not None and ver in split, 'split_jars.py targets the current version', 'version=%s' % ver)

# --- 4. reflection SRG names ------------------------------------------------
if os.path.isfile(FIELDS_CSV):
    csv = read(FIELDS_CSV)
    expected = {'rightClickDelayTimer': 'field_71467_ac', 'leftClickCounter': 'field_71429_W'}
    ok = True
    detail = []
    for mcp, srg in expected.items():
        row = [l for l in csv.splitlines() if l.endswith(',' + mcp) or (',' + mcp + ',') in l]
        found = row and row[0].split(',')[0] == srg
        hardcoded = ('"%s"' % srg) in th
        ok = ok and found and hardcoded
        detail.append('%s->%s csv=%s code=%s' % (mcp, srg, bool(found), hardcoded))
    report(ok, 'reflection SRG names match MCP mapping', '; '.join(detail))
else:
    print('SKIP  reflection SRG names (fields.csv not found)')

# --- 4b. RenderTweaks reflection names + fail-safe defaults -------------------
rt_fields = {'fxLayers': 'field_78876_b', 'skinMap': 'field_178636_l'}
if os.path.isfile(FIELDS_CSV):
    csv_lines = read(FIELDS_CSV).splitlines()
    rt_ok = True
    detail = []
    for mcp, srg in rt_fields.items():
        present = any(l.split(',')[0] == srg and l.split(',')[1] == mcp for l in csv_lines if ',' in l)
        in_src = ('"%s"' % srg) in rt
        rt_ok = rt_ok and present and in_src
        detail.append('%s->%s csv=%s code=%s' % (mcp, srg, present, in_src))
    report(rt_ok, 'RenderTweaks reflection SRG names', '; '.join(detail))
# Rendering toggles must default OFF so a fresh install never hides things unexpectedly.
render_toggles = [r[0] for r in toggle_rows if r[2] == '渲染']
all_off = all(re.search(r'TWEAK_%s\s*\([^;]*?,\s*false\s*,' % re.escape(n), ft, re.S) for n in render_toggles)
report(len(render_toggles) == 5 and all_off,
       'rendering toggles default off', 'toggles=%s all_off=%s' % (render_toggles, all_off))

# --- 5. adaptive layout simulation -----------------------------------------
def layout_ok(w, h, n_toggles, n_numbers):
    two = w >= 700
    trows = max(1, min(9, (h - 120) // 22))
    nrows = max(1, min(6, (h - 120) // 32))
    tpages = max(1, (n_toggles + trows - 1) // trows)
    npages = max(1, (n_numbers + nrows - 1) // nrows)
    pages = max(tpages, npages) if two else tpages + npages
    left = max(8, w // 2 - 310) if two else max(8, (w - 270) // 2)
    mx = max(8, w - 220)
    right = min(mx, w // 2 + 10) if two else min(mx, left)
    bw = max(40, min(70, (w - 32) // 3 - 6))
    gap = 6
    start = max(4, (w - (bw * 3 + gap * 2)) // 2)
    spans = [(left, left + 190), (left + 194, left + 270),
             (right + 130, right + 150), (right + 190, right + 210),
             (start, start + bw), (start + bw + gap, start + 2 * bw + gap),
             (start + 2 * (bw + gap), start + 3 * bw + 2 * gap)]
    offscreen = [s for s in spans if s[0] < 0 or s[1] > w]
    content_end = 42 + trows * 22
    return not offscreen and content_end <= h - 50 and pages >= 1

sizes = [(854, 480), (800, 600), (640, 360), (427, 240), (320, 200)]
bad_sizes = [s for s in sizes if not layout_ok(s[0], s[1], len(toggle_ids), len(config_keys))]
report(not bad_sizes, 'GUI layout fits at 5 window sizes', 'bad=%s' % (bad_sizes or 'none'))
report('trimStringToWidth' in gui and 'toggleRows()' in gui and 'twoColumns()' in gui,
       'GUI uses adaptive rows and text trimming')

# --- 5b. Mixin configuration ------------------------------------------------
import json as _json
try:
    cfg = _json.loads(mixin_cfg)
    declared = cfg.get('mixins', [])
    mixin_dir = os.path.join(SRC, 'fi', 'dy', 'masa', 'tweakeroo', 'mixin')
    present = set(f[:-5] for f in os.listdir(mixin_dir) if f.endswith('.java'))
    missing = [m for m in declared if m not in present]
    report(not missing, 'mixin config classes exist in source', 'declared=%s missing=%s' % (declared, missing or 'none'))
    report(cfg.get('refmap') == 'mixins.tweakeroo189.refmap.json',
           'mixin refmap name matches build.gradle', 'refmap=%s' % cfg.get('refmap'))
except Exception as e:
    report(False, 'mixin config parses', str(e))

# --- 6. built jars ----------------------------------------------------------
malilib_jar = os.path.join(DIST, 'malilib189-1.8.9-%s.jar' % ver)
tweak_jar = os.path.join(DIST, 'tweakeroo189-1.8.9-%s.jar' % ver)
for path, pkg, label in [(malilib_jar, 'fi/dy/masa/malilib/', 'malilib jar'),
                         (tweak_jar, 'fi/dy/masa/tweakeroo/', 'tweakeroo jar')]:
    if not os.path.isfile(path):
        report(False, label + ' exists', path)
        continue
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        classes = [n for n in names if n.endswith('.class')]
        report(all(n.startswith(pkg) for n in classes), label + ' class package split', '%d classes' % len(classes))
        info = z.read('mcmod.info').decode('utf-8')
        report(('"version": "%s"' % ver) in info, label + ' mcmod.info version')
        if pkg == 'fi/dy/masa/tweakeroo/':
            has_mixin = ('mixins.tweakeroo189.json' in names and 'mixins.tweakeroo189.refmap.json' in names)
            manifest = z.read('META-INF/MANIFEST.MF').decode('utf-8')
            report(has_mixin and 'MixinConfigs: mixins.tweakeroo189.json' in manifest,
                   'tweakeroo jar ships mixin config + refmap + manifest',
                   'config=%s manifest=%s' % (has_mixin, 'MixinConfigs' in manifest))

java_classes = []
for base, dirs, files in os.walk(SRC):
    for f in files:
        if f.endswith('.java'):
            java_classes.append(os.path.relpath(os.path.join(base, f), SRC).replace('.java', ''))
report(len(java_classes) >= 15, 'source file inventory', '%d java files' % len(java_classes))

print('\n%d passed, %d failed' % (len(passes), len(failures)))
if failures:
    print('FAILED: ' + ', '.join(failures))
sys.exit(1 if failures else 0)

"""groups.txt and fonts.txt as Java for the panel, the groups also as a script for the settings page: make.py <Groups.java> <groups.js>"""
import json, os, re, sys, unicodedata

here = os.path.dirname(os.path.abspath(__file__))
# These have a colored picture too; with U+FE0E behind them they stay signs.
BOTH = '00A9 00AE 203C 2049 2122 2139 2194-2199 21A9 21AA 231A 231B 2328 23CF 23E9-23F3 23F8-23FA 24C2 25AA 25AB 25B6 25C0 25FB-25FE 2600-2604 260E 2611 2614 2615 2618 261D 2620 2622 2623 2626 262A 262E 262F 2638-263A 2640 2642 2648-2653 265F 2660 2663 2665 2666 2668 267B 267E 267F 2692-2697 2699 269B 269C 26A0 26A1 26A7 26AA 26AB 26B0 26B1 26BD 26BE 26C4 26C5 26C8 26CE 26CF 26D1 26D3 26D4 26E9 26EA 26F0-26F5 26F7-26FA 26FD 2702 2705 2708-270D 270F 2712 2714 2716 271D 2721 2728 2733 2734 2744 2747 274C 274E 2753-2755 2757 2763 2764 2795-2797 27A1 27B0 27BF 2934 2935 2B05-2B07 2B1B 2B1C 2B50 2B55 3030 303D 3297 3299 1F170 1F171 1F17E 1F17F'
# In Gboard's own emoji already.
EMOJI = '1F004 1F0CF 1F18E 1F191-1F19A 1F1E6-1F1FF 1F201 1F202 1F21A 1F22F 1F232-1F23A 1F250 1F251 1F300-1F321 1F324-1F393 1F396 1F397 1F399-1F39B 1F39E-1F3F0 1F3F3-1F3F5 1F3F7-1F4FD 1F4FF-1F53D 1F549-1F54E 1F550-1F567 1F56F 1F570 1F573-1F57A 1F587 1F58A-1F58D 1F590 1F595 1F596 1F5A4 1F5A5 1F5A8 1F5B1 1F5B2 1F5BC 1F5C2-1F5C4 1F5D1-1F5D3 1F5DC-1F5DE 1F5E1 1F5E3 1F5E8 1F5EF 1F5F3 1F5FA-1F64F 1F680-1F6C5 1F6CB-1F6D2 1F6D5-1F6D7 1F6DC-1F6E5 1F6E9 1F6EB 1F6EC 1F6F0 1F6F3-1F6FC 1F7E0-1F7EB 1F7F0 1F90C-1F93A 1F93C-1F945 1F947-1F9FF 1FA70-1FAF8'
def codes(s): return {c for r in s.split() for a, _, b in [r.partition('-')] for c in range(int(a, 16), int(b or a, 16) + 1)}
both, emoji = codes(BOTH), codes(EMOJI)

groups = []
for line in open(os.path.join(here, 'groups.txt'), encoding='utf-8'):
    line = line.rstrip('\n')
    if not line or line.startswith('# '): continue
    if line.count(' | ') == 3:
        id, tab, en, fa = (x.strip() for x in line.split('|'))
        assert re.fullmatch('[a-z]+', id), line
        groups.append([id, tab, en, fa, []])
        continue
    if line == 'REST':
        had = {s[0] for g in groups for s in g[4] if len(s.rstrip('\ufe0e')) == 1}
        groups[-1][4] = [chr(c) + ('\ufe0e' if c in both else '') for c in range(33, 0x20000) if chr(c) not in had and c not in emoji
            and (unicodedata.category(chr(c))[0] in 'SP' or unicodedata.category(chr(c)) in ('No', 'Nl'))]
        continue
    for w in line.split():
        m = re.fullmatch('U\\+([0-9A-F]+)-([0-9A-F]+)', w)
        new = [chr(c) for c in range(int(m[1], 16), int(m[2], 16) + 1) if unicodedata.category(chr(c)) not in ('Cn', 'Cc', 'Cf', 'Zs', 'Zl', 'Zp', 'Cs', 'Co')] if m else [w]
        for s in new:
            if len(s) == 1 and ord(s) in both: s += '\ufe0e'
            if s not in groups[-1][4]: groups[-1][4].append(s)
assert len({g[0] for g in groups}) == len(groups)

# ---- fonts.txt
BASE = ['ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz', '0123456789']
def letters(base, s):
    if s == '-': return list(base)
    m = re.fullmatch('U\\+([0-9A-F]+)', s)
    if not m:
        assert len(s.split()) == len(base), s
        return s.split()
    all = []
    for i, c in enumerate(base):
        new = chr(int(m[1], 16) + i)
        if unicodedata.category(new) == 'Cn': # Unicode had this one before the others
            size = 'CAPITAL' if c.isupper() else 'SMALL'
            kind = next(k for k in ('SCRIPT', 'FRAKTUR', 'DOUBLE-STRUCK', 'ITALIC') if k in unicodedata.name(all[1 if i == 0 else 0]))
            new = 'ℎ' if kind == 'ITALIC' else unicodedata.lookup(kind.replace('FRAKTUR', 'BLACK-LETTER') + ' ' + size + ' ' + c)
        all.append(new + ('\ufe0e' if ord(new) in both else ''))
    return all
styles = []
for line in open(os.path.join(here, 'fonts.txt'), encoding='utf-8'):
    if not line.strip() or line.startswith('# '): continue
    name, kind, *what = (x.strip() for x in line.split('|'))
    if kind in '=<': what = [' '.join(x for b, s in zip(BASE, what) for x in letters(b, s))]
    else: what = [re.sub('U\\+([0-9A-F]+)', lambda m: chr(int(m[1], 16)), w) for w in what]
    assert len(what) == {'~': 2, '﴿': 2}.get(kind, 1), line
    styles.append([name, kind] + what)

def j(s): return json.dumps(s)  # as good for Java: \uXXXX and the usual escapes
def parts(s): return [s[i:i + 15000] for i in range(0, len(s), 15000)]  # Java's texts end at 65535 bytes
with open(sys.argv[1], 'w') as f:
    f.write('package dev.nextboard;\n\n/** Made by symbols/make.py from symbols/groups.txt. */\nfinal class Groups {\n    static final Object[][] ALL = {\n')
    for id, tab, en, fa, all in groups:
        f.write('        { %s, %s, %s, %s, new String[] { %s } },\n' % (j(id), j(tab), j(en), j(fa), ', '.join(j(p) for p in parts(' '.join(all)))))
    f.write('    };\n    /** From symbols/fonts.txt: name, kind and what. */\n    static final String[][] STYLES = {\n')
    for s in styles: f.write('        { %s },\n' % ', '.join(map(j, s)))
    f.write('    };\n}\n')
if len(sys.argv) > 2:
    with open(sys.argv[2], 'w') as f:
        f.write('// Made by symbols/make.py\nconst GROUPS = [\n')
        for id, tab, en, fa, all in groups:
            f.write('  ' + json.dumps({'id': id, 'en': en, 'fa': fa, 'some': [s for s in all if not unicodedata.combining(s[0])][:9]}, ensure_ascii=False) + ',\n')
        f.write('];\n')
if len(sys.argv) < 3: print({g[0]: len(g[4]) for g in groups})

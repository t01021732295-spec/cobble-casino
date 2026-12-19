#!/usr/bin/env python3
"""코블 카지노 리소스 생성기: 텍스처(PNG) · 모델 · 블록 상태 · 아이템 정의 · 언어 · 루트 테이블 · 레시피 · 태그.
실행: cd tools && python3 gen_assets.py"""
import json, os, math
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
NS = 'cobblecasino'
A = os.path.join(ROOT, 'assets', NS)
D = os.path.join(ROOT, 'data', NS)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write('\n')


def hexc(s, a=255):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def png(name, img, kind='item'):
    p = os.path.join(A, 'textures', kind, name + '.png')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


# ───────── 칩 ─────────
CHIPS = [('white_chip', '흰 칩', 'White Chip', '#f2f2f2', '#c8243a'),
         ('red_chip', '빨간 칩', 'Red Chip', '#c8243a', '#f2f2f2'),
         ('green_chip', '초록 칩', 'Green Chip', '#2e8b45', '#f2f2f2'),
         ('black_chip', '검은 칩', 'Black Chip', '#22262a', '#e9b949'),
         ('purple_chip', '보라 칩', 'Purple Chip', '#6b2fa3', '#f2f2f2'),
         ('gold_chip', '금 칩', 'Gold Chip', '#e9b949', '#fff5cc')]


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(4))


def chip_img(fill, rim, dirty=False):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    f, r = hexc(fill), hexc(rim)
    if dirty:
        f = mix(f, hexc('#5a4636'), 0.55)
        r = hexc('#3e3e3e')
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d > 7.6:
                continue
            ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
            if d > 6.2:
                c = shade(f, 0.62)  # 바깥 테두리
            elif d > 4.6:
                seg = int(ang // 30) % 2 == 0
                if dirty:
                    seg = int(ang // 20) % 3 == 0
                c = r if seg else f
            elif d > 3.9:
                c = shade(f, 0.8)
            else:
                c = f
            if y < 6 and d <= 6.2:
                c = mix(c, (255, 255, 255, 255), 0.12)
            img.putpixel((x, y), c)
    if dirty:  # 얼룩
        for (x, y) in [(5, 6), (9, 9), (7, 10), (10, 5), (6, 11)]:
            img.putpixel((x, y), hexc('#4a3a30'))
    else:
        img.putpixel((6, 5), (255, 255, 255, 200))
    return img


for cid, ko, en, fill, rim in CHIPS:
    png(cid, chip_img(fill, rim))
    png('dirty_' + cid, chip_img(fill, rim, True))

# ───────── 수표 ─────────
img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
dr = ImageDraw.Draw(img)
dr.rectangle([1, 4, 14, 11], fill=hexc('#f3efd9'), outline=hexc('#0f7a42'))
dr.line([3, 6, 9, 6], fill=hexc('#8a9199'))
dr.line([3, 8, 7, 8], fill=hexc('#8a9199'))
dr.line([9, 9, 12, 9], fill=hexc('#0c3a6b'))
img.putpixel((12, 6), hexc('#e9b949'))
img.putpixel((11, 6), hexc('#e9b949'))
png('check', img)

# ───────── 카드 10종 ─────────
CARDS = [('green', '그린 카드', 'Green Card', '#0f7a42', '#ffffff'),
         ('lime', '라임 카드', 'Lime Card', '#8ccf52', '#102a08'),
         ('silver', '실버 카드', 'Silver Card', '#c9ced4', '#1d2125'),
         ('gold', '골드 카드', 'Gold Card', '#e0b54a', '#2a1d03'),
         ('platinum', '플래티넘 카드', 'Platinum Card', '#dce6f2', '#1d2125'),
         ('vip', 'VIP 카드', 'VIP Card', '#b3122e', '#f8dd85'),
         ('vvip', 'VVIP 카드', 'VVIP Card', '#5a2a8a', '#f4ebff'),
         ('diamond', '다이아 VVIP 카드', 'Diamond VVIP Card', '#7cc8ee', '#0b2a40'),
         ('royal', '로열 카드', 'Royal Card', '#1b1b1f', '#e9c46a'),
         ('black', '블랙 다이아몬드 카드', 'Black Diamond Card', '#0a0a0c', '#ffffff')]
for i, (cid, ko, en, bg, fg) in enumerate(CARDS):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img)
    b = hexc(bg)
    dr.rectangle([0, 3, 15, 12], fill=b, outline=shade(b, 0.55))
    for x in range(1, 15):
        img.putpixel((x, 4), mix(b, (255, 255, 255, 255), 0.25))
    if cid == 'lime':
        for x in range(1, 15):
            for y in range(4, 12):
                if (x + y) % 4 == 0:
                    img.putpixel((x, y), hexc('#79bd40'))
    if cid == 'platinum':
        for x in range(1, 15):
            img.putpixel((x, 8), mix(hexc('#f3d9f0'), hexc('#cfe3f5'), x / 15))
    if cid == 'diamond':
        for (x, y) in [(3, 5), (11, 6), (7, 10), (13, 10)]:
            img.putpixel((x, y), (255, 255, 255, 255))
    if cid == 'royal':
        for (x, y) in [(11, 5), (12, 6), (13, 5), (11, 6), (13, 6), (12, 5)]:
            img.putpixel((x, y), hexc('#e9c46a'))
    if cid == 'black':
        for x in range(4, 12):
            img.putpixel((x, x - 1 if x < 12 else 10), hexc('#3a3d44'))
    # 금색 IC 칩
    dr.rectangle([2, 6, 4, 8], fill=hexc('#e9b949'))
    img.putpixel((3, 7), hexc('#b08a2a'))
    # 카드 번호 줄
    for x in range(2, 13, 2):
        img.putpixel((x, 10), hexc(fg))
    if i >= 5:
        dr.rectangle([0, 3, 15, 12], outline=hexc('#e9c46a') if cid != 'black' else hexc('#3a3f45'))
    png(cid + '_card', img)

# ───────── 블록 텍스처 ─────────
def block(name, pixels):
    png(name, pixels, 'block')


def solid(c, size=(16, 16)):
    return Image.new('RGBA', size, hexc(c))


def frame(img, c):
    dr = ImageDraw.Draw(img)
    dr.rectangle([0, 0, img.width - 1, img.height - 1], outline=hexc(c))
    return img


# ATM: 디자인 시안의 16×32 픽셀 그대로
P = {'k': '#2b2f33', 'g': '#8a9199', 'l': '#b7bec6', 'd': '#5f666e', 'E': '#0f7a42', 'e': '#57c785', 'w': '#eef1f4',
     'b': '#0c3a6b', 'B': '#1d5fa8', 'c': '#8fd3ff', 'x': '#121417', 'L': '#46e07a', 'r': '#c63a2b', 'y': '#e0b12e', 'G': '#237a3b'}
front = ['kkkkkkkkkkkkkkkk', 'kEEEEEEEEEEEEEEk', 'kEwwEeeeeeeeEEEk', 'kEwwEEEEEEEEEEEk', 'kEEEEEEEEEEEEEEk', 'kddddddddddddddk',
         'kgkkkkkkkkkkkkgk', 'klkbbbbbbbbbbklk', 'kgkbBccccccBbkgk', 'klkbBBBBBBBBbklk', 'kgkbBccBBccBbkgk', 'klkbBBBBBBBBbklk',
         'kgkbbbbbbbbbbkgk', 'kgkkkkkkkkkkkkgk', 'kggggggggggggggk', 'kgggxxxxxxgLLggk', 'kddddddddddddddk', 'kgllllllllllllgk',
         'kglwlwlwlggrrlgk', 'kgllllllllllllgk', 'kglwlwlwlggyylgk', 'kgllllllllllllgk', 'kglwlwlwlggGGlgk', 'kgllllllllllllgk',
         'kgllllwlllllllgk', 'kggggggggggggggk', 'kgxxxxxxxxxxxxgk', 'kgxddddddddddxgk', 'kgxxxxxxxxxxxxgk', 'kggggggggggggggk',
         'kddddddddddddddk', 'kkkkkkkkkkkkkkkk']
side = ['kkkkkkkkkkkkkkkk'] + ['kEEEEEEEEEEEEEEk'] * 4 + ['kddddddddddddddk'] + ['klggggggggggggdk'] * 9 + ['kddddddddddddddk']
for i in range(16, 31):
    side.append('klgxxxxxxxxxxgdk' if i in (18, 20, 22) else 'klggggggggggggdk')
side.append('kkkkkkkkkkkkkkkk')
top = ['kkkkkkkkkkkkkkkk', 'kEEEEEEEEEEEEEEk'] + ['kdggggggggggggdk'] * 12 + ['kddddddddddddddk', 'kkkkkkkkkkkkkkkk']


def from_rows(rows):
    img = Image.new('RGBA', (16, len(rows)))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            img.putpixel((x, y), hexc(P[ch]))
    return img


fr, sd = from_rows(front), from_rows(side)
block('atm_front_upper', fr.crop((0, 0, 16, 16)))
block('atm_front_lower', fr.crop((0, 16, 16, 32)))
block('atm_side_upper', sd.crop((0, 0, 16, 16)))
block('atm_side_lower', sd.crop((0, 16, 16, 32)))
block('atm_top', from_rows(top))
block('atm_bottom', solid('#2b2f33'))

# 환전소: 나무 카운터 + 금색 띠 + 유리창
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        c = hexc('#8a5a2b') if (x // 3) % 2 == 0 else hexc('#6f4620')
        if y >= 12:
            c = hexc('#e9b949') if y != 12 else hexc('#c99a2e')
        if 2 <= y <= 8 and 2 <= x <= 13:
            c = hexc('#bfe3ef') if (x + y) % 7 else hexc('#eaf7fb')
            if x in (2, 13) or y in (2, 8):
                c = hexc('#e9b949')
        if y == 10 and 5 <= x <= 10:
            c = hexc('#ff4fa3')
        img.putpixel((x, y), c)
block('exchange_counter_front', frame(img, '#3a2410'))
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        img.putpixel((x, y), hexc('#e9b949') if y >= 12 else (hexc('#8a5a2b') if (x // 3) % 2 == 0 else hexc('#6f4620')))
block('exchange_counter_side', frame(img, '#3a2410'))
img = solid('#8c1a2c')
dr = ImageDraw.Draw(img)
dr.rectangle([0, 0, 15, 15], outline=hexc('#e9b949'))
dr.rectangle([5, 5, 10, 10], fill=hexc('#e9b949'))
block('exchange_counter_top', img)

# 은행 창구 (2×1): 초록 간판 + 금 테두리 + 대리석 아래
def bank_half(right):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if y < 6:
                c = hexc('#0f7a42')
                if y == 0 or y == 5:
                    c = hexc('#e9b949')
            elif y < 9:
                c = hexc('#bfe3ef') if x % 5 else hexc('#e9b949')
            else:
                c = hexc('#d9d2c3') if (x * 7 + y * 3) % 11 else hexc('#c7bfae')
                if y == 9:
                    c = hexc('#e9b949')
            img.putpixel((x, y), c)
    # 간판 글자 (코블 은행 → 흰 점 무늬)
    pts = [(3, 2), (4, 2), (3, 3), (6, 2), (6, 3), (7, 3), (9, 2), (10, 2), (10, 3), (12, 2), (12, 3)] if not right else \
        [(2, 2), (3, 2), (2, 3), (3, 3), (5, 2), (6, 3), (8, 2), (9, 2), (8, 3), (11, 2), (12, 2), (11, 3)]
    for p in pts:
        img.putpixel(p, hexc('#ffffff'))
    return img


block('bank_counter_front_left', bank_half(False))
block('bank_counter_front_right', bank_half(True))
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        img.putpixel((x, y), hexc('#0f7a42') if y < 6 else (hexc('#d9d2c3') if (x * 7 + y * 3) % 11 else hexc('#c7bfae')))
block('bank_counter_side', frame(img, '#0a5a30'))
img = solid('#e7e2d6')
ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=hexc('#e9b949'))
block('bank_counter_top', img)

# 칩 금고: 강철 + 둥근 다이얼
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        c = hexc('#4a4f57')
        if x in (0, 15) or y in (0, 15):
            c = hexc('#2b2f33')
        elif x in (1, 14) or y in (1, 14):
            c = hexc('#6f767e')
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 4.2:
            c = hexc('#c9ced6') if d > 3.2 else hexc('#8a9199')
            if abs(x - 7.5) < 0.6 or abs(y - 7.5) < 0.6:
                c = hexc('#2b2f33')
        if x == 12 and 6 <= y <= 9:
            c = hexc('#e9b949')
        img.putpixel((x, y), c)
block('chip_vault_front', img)
img = solid('#4a4f57')
dr = ImageDraw.Draw(img)
dr.rectangle([0, 0, 15, 15], outline=hexc('#2b2f33'))
dr.rectangle([1, 1, 14, 14], outline=hexc('#6f767e'))
for (x, y) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
    img.putpixel((x, y), hexc('#c9ced6'))
block('chip_vault_side', img)

# 세탁소: 어두운 벽돌 + 빨간 네온 테 + 쪽창
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        c = hexc('#3b3f46') if ((y // 4) + (x // 8 if (y // 4) % 2 == 0 else (x + 4) // 8)) % 2 else hexc('#2b2f33')
        if y % 4 == 3:
            c = hexc('#1e2125')
        if 4 <= y <= 9 and 3 <= x <= 12:
            c = hexc('#14161a')
            if y == 6 and 5 <= x <= 10:
                c = hexc('#c8243a')
        if x in (0, 15) or y in (0, 15):
            c = hexc('#c8243a')
        img.putpixel((x, y), c)
block('laundry_counter_front', img)
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        c = hexc('#3b3f46') if ((y // 4) + (x // 8)) % 2 else hexc('#2b2f33')
        if y % 4 == 3:
            c = hexc('#1e2125')
        img.putpixel((x, y), c)
block('laundry_counter_side', img)

# 카지노 인장: 분홍 네온 원 + 금 + 진홍
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        c = hexc('#8a1a2c')
        if d < 7.5:
            c = hexc('#e9b949') if d > 4.4 else (hexc('#ff4fa3') if d > 2.2 else hexc('#ffd1e6'))
            if 5.5 < d < 6.3:
                c = hexc('#fff5cc')
        img.putpixel((x, y), c)
block('casino_seal_top', img)
img = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        c = hexc('#8a1a2c')
        if y in (0, 15):
            c = hexc('#e9b949')
        if 6 <= y <= 9 and (x % 4) in (1, 2):
            c = hexc('#ff4fa3')
        img.putpixel((x, y), c)
block('casino_seal_side', img)

# ───────── 모델 · 블록 상태 ─────────
def orientable(name, front, side, top, bottom=None):
    m = {'parent': 'minecraft:block/orientable', 'textures': {'front': f'{NS}:block/{front}', 'side': f'{NS}:block/{side}',
                                                               'top': f'{NS}:block/{top}', 'particle': f'{NS}:block/{side}'}}
    if bottom:
        m['parent'] = 'minecraft:block/orientable_with_bottom'
        m['textures']['bottom'] = f'{NS}:block/{bottom}'
    w(os.path.join(A, 'models', 'block', name + '.json'), m)


ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def facing_state(name, model):
    v = {}
    for f, r in ROT.items():
        e = {'model': f'{NS}:block/{model}'}
        if r:
            e['y'] = r
        v[f'facing={f}'] = e
    w(os.path.join(A, 'blockstates', name + '.json'), {'variants': v})


def two_part_state(name, main_model, extra_model):
    v = {}
    for f, r in ROT.items():
        for extra, m in (('false', main_model), ('true', extra_model)):
            e = {'model': f'{NS}:block/{m}'}
            if r:
                e['y'] = r
            v[f'extra={extra},facing={f}'] = e
    w(os.path.join(A, 'blockstates', name + '.json'), {'variants': v})


orientable('exchange_counter', 'exchange_counter_front', 'exchange_counter_side', 'exchange_counter_top')
facing_state('exchange_counter', 'exchange_counter')
orientable('chip_vault', 'chip_vault_front', 'chip_vault_side', 'chip_vault_side')
facing_state('chip_vault', 'chip_vault')
orientable('laundry_counter', 'laundry_counter_front', 'laundry_counter_side', 'laundry_counter_side')
facing_state('laundry_counter', 'laundry_counter')
orientable('atm_lower', 'atm_front_lower', 'atm_side_lower', 'atm_side_lower', 'atm_bottom')
orientable('atm_upper', 'atm_front_upper', 'atm_side_upper', 'atm_top', 'atm_bottom')
two_part_state('atm', 'atm_lower', 'atm_upper')
orientable('bank_counter_left', 'bank_counter_front_left', 'bank_counter_side', 'bank_counter_top')
orientable('bank_counter_right', 'bank_counter_front_right', 'bank_counter_side', 'bank_counter_top')
two_part_state('bank_counter', 'bank_counter_left', 'bank_counter_right')
w(os.path.join(A, 'models', 'block', 'casino_seal.json'),
  {'parent': 'minecraft:block/cube_column', 'textures': {'end': f'{NS}:block/casino_seal_top', 'side': f'{NS}:block/casino_seal_side'}})
w(os.path.join(A, 'blockstates', 'casino_seal.json'), {'variants': {'': {'model': f'{NS}:block/casino_seal'}}})

BLOCK_ITEMS = {'exchange_counter': 'exchange_counter', 'bank_counter': 'bank_counter_left', 'atm': 'atm_lower',
               'chip_vault': 'chip_vault', 'laundry_counter': 'laundry_counter', 'casino_seal': 'casino_seal'}
for item, model in BLOCK_ITEMS.items():
    w(os.path.join(A, 'items', item + '.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:block/{model}'}})

SIMPLE_ITEMS = [c[0] for c in CHIPS] + ['dirty_' + c[0] for c in CHIPS] + ['check'] + [c[0] + '_card' for c in CARDS]
for item in SIMPLE_ITEMS:
    w(os.path.join(A, 'models', 'item', item + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{item}'}})
    w(os.path.join(A, 'items', item + '.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{item}'}})

# ───────── 언어 ─────────
ko = {'itemGroup.cobblecasino': '코블 카지노'}
en = {'itemGroup.cobblecasino': 'Cobble Casino'}
for cid, k, e, *_ in CHIPS:
    ko[f'item.{NS}.{cid}'] = k
    en[f'item.{NS}.{cid}'] = e
    ko[f'item.{NS}.dirty_{cid}'] = '더러운 ' + k
    en[f'item.{NS}.dirty_{cid}'] = 'Dirty ' + e
ko[f'item.{NS}.check'] = '수표'
en[f'item.{NS}.check'] = 'Check'
for cid, k, e, *_ in CARDS:
    ko[f'item.{NS}.{cid}_card'] = '코블 은행 ' + k
    en[f'item.{NS}.{cid}_card'] = 'Cobble Bank ' + e
BLOCKS = {'exchange_counter': ('환전소 카운터', 'Exchange Counter'), 'bank_counter': ('은행 창구', 'Bank Counter'),
          'atm': ('코블 은행 ATM', 'Cobble Bank ATM'), 'chip_vault': ('칩 금고', 'Chip Vault'),
          'laundry_counter': ('세탁소 카운터', 'Laundry Counter'), 'casino_seal': ('카지노 인장', 'Casino Seal')}
for b, (k, e) in BLOCKS.items():
    ko[f'block.{NS}.{b}'] = k
    en[f'block.{NS}.{b}'] = e
CONT = {'exchange': ('환전소', 'Exchange'), 'bank': ('코블 은행 창구', 'Cobble Bank'), 'atm': ('코블 은행 ATM', 'Cobble Bank ATM'),
        'vault': ('칩 금고', 'Chip Vault'), 'laundry': ('세탁소', 'Laundry')}
for c, (k, e) in CONT.items():
    ko[f'container.{NS}.{c}'] = k
    en[f'container.{NS}.{c}'] = e
w(os.path.join(A, 'lang', 'ko_kr.json'), ko)
w(os.path.join(A, 'lang', 'en_us.json'), en)

# ───────── 루트 테이블 ─────────
def loot(name, extra_check=False):
    pool = {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}]}
    conds = [{'condition': 'minecraft:survives_explosion'}]
    if extra_check:
        conds.append({'condition': 'minecraft:block_state_property', 'block': f'{NS}:{name}', 'properties': {'extra': 'false'}})
    pool['conditions'] = conds
    w(os.path.join(D, 'loot_table', 'blocks', name + '.json'), {'type': 'minecraft:block', 'pools': [pool], 'random_sequence': f'{NS}:blocks/{name}'})


for b in BLOCKS:
    loot(b, b in ('atm', 'bank_counter'))

# ───────── 레시피 ─────────
def shaped(name, pattern, key, count=1):
    w(os.path.join(D, 'recipe', name + '.json'), {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
                                                  'key': key, 'result': {'id': f'{NS}:{name}', 'count': count}})


shaped('exchange_counter', ['PIP', 'IGI', 'PIP'], {'P': 'minecraft:glass_pane', 'I': 'minecraft:iron_ingot', 'G': 'minecraft:gold_block'})
shaped('bank_counter', ['PEP', 'SSS', 'SSS'], {'P': 'minecraft:glass_pane', 'E': 'minecraft:emerald_block', 'S': 'minecraft:stone_bricks'})
shaped('chip_vault', ['IGI', 'ICI', 'IBI'], {'I': 'minecraft:iron_ingot', 'G': f'{NS}:gold_chip', 'C': 'minecraft:chest', 'B': 'minecraft:iron_block'})
shaped('laundry_counter', ['BBB', 'BCB', 'DDD'], {'B': 'minecraft:iron_bars', 'C': f'{NS}:black_chip', 'D': 'minecraft:deepslate_bricks'})
w(os.path.join(D, 'recipe', 'casino_seal.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                                  'ingredients': ['minecraft:gold_block', 'minecraft:emerald_block', 'minecraft:diamond'],
                                                  'result': {'id': f'{NS}:casino_seal', 'count': 1}})

# ───────── 태그 ─────────
w(os.path.join(ROOT, 'data', 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'),
  {'replace': False, 'values': [f'{NS}:{b}' for b in BLOCKS]})
print('리소스 생성 완료')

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

# ───────── 1단계: 게임 블록 · 경품 ─────────
def canvas(w_, h_, c='#000000', a=0):
    return Image.new('RGBA', (w_, h_), hexc(c, a))


def px(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), hexc(c) if isinstance(c, str) else c)


def rect(img, x0, y0, x1, y1, c):
    ImageDraw.Draw(img).rectangle([x0, y0, x1, y1], fill=hexc(c) if isinstance(c, str) else c)


def mini_symbol(img, x, y, kind):
    """릴 심볼 3×3"""
    if kind == 'dia':
        for (dx, dy) in [(1, 0), (0, 1), (1, 1), (2, 1), (1, 2)]:
            px(img, x + dx, y + dy, '#5fe0d9')
        px(img, x + 1, y, '#b9fbf7')
    elif kind == 'eme':
        rect(img, x, y, x + 2, y + 2, '#2ecc71')
        px(img, x, y, '#8cf2b1')
    elif kind == 'gold':
        rect(img, x, y + 1, x + 2, y + 2, '#f5c842')
        px(img, x + 1, y, '#fff1a8')
    elif kind == 'seven':
        rect(img, x, y, x + 2, y, '#e0213b')
        px(img, x + 2, y + 1, '#e0213b')
        px(img, x + 1, y + 2, '#e0213b')


# 슬롯머신 16×32 앞면: 네온 간판 · 릴 창 · 칩 투입구 · 빨간 몸통 · 받침
slot = canvas(16, 32, '#8a1a2c', 255)
rect(slot, 0, 0, 15, 31, '#8a1a2c')
rect(slot, 0, 0, 15, 0, '#2b2f33')
rect(slot, 1, 1, 14, 5, '#15121a')
for x in range(2, 14):
    px(slot, x, 2 if x % 2 else 4, '#ff4fa3')
px(slot, 1, 3, '#ff4fa3'); px(slot, 14, 3, '#ff4fa3')
rect(slot, 0, 6, 15, 6, '#e9b949')
rect(slot, 1, 8, 14, 14, '#2b2f33')
for i, k in enumerate(['dia', 'seven', 'gold']):
    rect(slot, 2 + i * 4, 9, 4 + i * 4, 13, '#fbf7ef')
    mini_symbol(slot, 2 + i * 4, 10, k)
rect(slot, 1, 11, 1, 11, '#ff2d4a'); rect(slot, 14, 11, 14, 11, '#ff2d4a')
rect(slot, 0, 15, 15, 15, '#e9b949')
for x in range(1, 15):
    px(slot, x, 17, '#ffcf4a' if x % 3 == 0 else '#6b4a1a')
rect(slot, 3, 19, 6, 20, '#0b0a0d')  # 칩 투입구
rect(slot, 10, 19, 12, 21, '#46e07a')  # SPIN 버튼
px(slot, 10, 19, '#8cf0b0')
rect(slot, 1, 23, 14, 23, '#e9b949')
rect(slot, 2, 25, 13, 28, '#4a0d18')
rect(slot, 3, 26, 12, 27, '#0b0a0d')  # 칩 받침
rect(slot, 0, 30, 15, 31, '#2b2f33')
for y in range(32):
    px(slot, 0, y, '#5c0f1c'); px(slot, 15, y, '#5c0f1c')
block('slot_machine_front_upper', slot.crop((0, 0, 16, 16)))
block('slot_machine_front_lower', slot.crop((0, 16, 16, 32)))
side = canvas(16, 32, '#8a1a2c', 255)
rect(side, 0, 0, 15, 31, '#7a1626')
rect(side, 0, 0, 15, 0, '#2b2f33'); rect(side, 0, 6, 15, 6, '#e9b949'); rect(side, 0, 15, 15, 15, '#e9b949'); rect(side, 0, 23, 15, 23, '#e9b949')
rect(side, 0, 30, 15, 31, '#2b2f33')
rect(side, 12, 9, 13, 20, '#c9ced6')  # 레버 막대
rect(side, 11, 7, 14, 9, '#e0213b'); px(side, 12, 7, '#ff8a8a')
block('slot_machine_side_upper', side.crop((0, 0, 16, 16)))
block('slot_machine_side_lower', side.crop((0, 16, 16, 32)))
img = canvas(16, 16, '#15121a', 255)
ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=hexc('#ff4fa3'))
rect(img, 2, 2, 13, 13, '#2b2f33')
block('slot_machine_top', img)
block('slot_machine_bottom', solid('#2b2f33'))
orientable('slot_machine_lower', 'slot_machine_front_lower', 'slot_machine_side_lower', 'slot_machine_side_lower', 'slot_machine_bottom')
orientable('slot_machine_upper', 'slot_machine_front_upper', 'slot_machine_side_upper', 'slot_machine_top', 'slot_machine_bottom')
two_part_state('slot_machine', 'slot_machine_lower', 'slot_machine_upper')

# 미니 슬롯머신 장식 (1칸에 다 들어가게 줄인 앞면)
mini = canvas(16, 16, '#8a1a2c', 255)
rect(mini, 1, 1, 14, 3, '#15121a')
for x in range(2, 14, 2):
    px(mini, x, 2, '#ff4fa3')
rect(mini, 0, 4, 15, 4, '#e9b949')
rect(mini, 1, 5, 14, 10, '#2b2f33')
for i, k in enumerate(['seven', 'seven', 'seven']):
    rect(mini, 2 + i * 4, 6, 4 + i * 4, 9, '#fbf7ef')
    mini_symbol(mini, 2 + i * 4, 6, k)
rect(mini, 0, 11, 15, 11, '#e9b949')
rect(mini, 3, 13, 12, 14, '#0b0a0d')
rect(mini, 0, 15, 15, 15, '#2b2f33')
block('mini_slot_front', mini)
block('mini_slot_side', frame(solid('#7a1626'), '#e9b949'))
orientable('mini_slot', 'mini_slot_front', 'mini_slot_side', 'mini_slot_side')
facing_state('mini_slot', 'mini_slot')

# 룰렛 테이블 (2×2): 위에서 본 32×32 = 왼쪽 휠 + 오른쪽 배팅판
top = canvas(32, 32, '#0f5a32', 255)
for y in range(32):
    for x in range(32):
        c = hexc('#0f5a32') if (x + y) % 5 else hexc('#0d5230')
        if x in (0, 31) or y in (0, 31):
            c = hexc('#6b3f1d')
        elif x in (1, 30) or y in (1, 30):
            c = hexc('#e9b949')
        top.putpixel((x, y), c)
pockets = [0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26]
REDS = {1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36}
cx, cy = 9.5, 15.5
for y in range(32):
    for x in range(20):
        d = math.hypot(x - cx, y - cy)
        if d > 7.6:
            continue
        if d > 6.6:
            c = hexc('#6b3f1d')
        elif d > 4.4:
            ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
            n = pockets[int(ang / (360 / 37)) % 37]
            c = hexc('#1f8a4c') if n == 0 else (hexc('#c8243a') if n in REDS else hexc('#1b1b1f'))
        elif d > 2.4:
            c = hexc('#8a5a2b')
        else:
            c = hexc('#e9b949')
        top.putpixel((x, y), c)
top.putpixel((int(cx), int(cy) - 5), hexc('#ffffff'))
# 배팅판: 0 + 3줄 × 숫자
rect(top, 19, 5, 20, 26, '#1f8a4c')
for row in range(3):
    for col in range(6):
        n = col * 3 + (3 - row)
        c = '#c8243a' if n in REDS else '#1b1b1f'
        x0, y0 = 21 + row * 3, 5 + col * 3 + (1 if col >= 3 else 0)
        rect(top, x0, y0, x0 + 1, y0 + 1, c)
for i, c in enumerate(['#c8243a', '#1b1b1f']):
    rect(top, 21 + i * 4, 26, 23 + i * 4, 27, c)
for q, (ox, oy) in enumerate([(16, 0), (0, 0), (16, 16), (0, 16)]):
    block(f'roulette_table_top_{q}', top.crop((ox, oy, ox + 16, oy + 16)))
img = canvas(16, 16, '#5a3418', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#5a3418') if (x // 4 + y // 8) % 2 else hexc('#4e2c14')
        if y == 2:
            c = hexc('#e9b949')
        if y < 2:
            c = hexc('#6b3f1d')
        if y >= 14:
            c = hexc('#3a2410')
        img.putpixel((x, y), c)
block('roulette_table_side', img)
block('roulette_table_bottom', solid('#3a2410'))
for q in range(4):
    w(os.path.join(A, 'models', 'block', f'roulette_table_{q}.json'), {
        'parent': 'minecraft:block/block',
        'textures': {'top': f'{NS}:block/roulette_table_top_{q}', 'side': f'{NS}:block/roulette_table_side',
                     'bottom': f'{NS}:block/roulette_table_bottom', 'particle': f'{NS}:block/roulette_table_side'},
        'elements': [{'from': [0, 0, 0], 'to': [16, 14, 16], 'faces': {
            'up': {'uv': [0, 0, 16, 16], 'texture': '#top'}, 'down': {'uv': [0, 0, 16, 16], 'texture': '#bottom', 'cullface': 'down'},
            'north': {'uv': [0, 2, 16, 16], 'texture': '#side'}, 'south': {'uv': [0, 2, 16, 16], 'texture': '#side'},
            'west': {'uv': [0, 2, 16, 16], 'texture': '#side'}, 'east': {'uv': [0, 2, 16, 16], 'texture': '#side'}}}]})
v = {}
for f, r in ROT.items():
    for q in range(4):
        e = {'model': f'{NS}:block/roulette_table_{q}'}
        if r:
            e['y'] = r
        v[f'facing={f},part={q}'] = e
w(os.path.join(A, 'blockstates', 'roulette_table.json'), {'variants': v})

# 경품 진열대 (2×1): 유리 진열장 + 나무 받침
shelf = canvas(32, 16, '#2a2330', 255)
for y in range(16):
    for x in range(32):
        if y < 10:
            c = hexc('#bfe3ef') if (x + y) % 9 else hexc('#eaf7fb')
            c = mix(hexc('#2a2330'), c, 0.35)
        else:
            c = hexc('#6b3f1d') if (x // 4) % 2 else hexc('#5a3418')
        if y in (0, 10) or x in (0, 31):
            c = hexc('#e9b949')
        shelf.putpixel((x, y), c)
goods = [(3, '#ff4fa3'), (8, '#e9b949'), (13, '#5fe0d9'), (18, '#f3efd9'), (23, '#c8243a'), (27, '#8cf2b1')]
for gx, gc in goods:
    rect(shelf, gx, 5, gx + 2, 8, gc)
    px(shelf, gx, 5, '#ffffff')
rect(shelf, 12, 12, 19, 13, '#e9b949')
block('prize_shelf_front_left', shelf.crop((0, 0, 16, 16)))
block('prize_shelf_front_right', shelf.crop((16, 0, 32, 16)))
img = canvas(16, 16, '#5a3418', 255)
for y in range(16):
    for x in range(16):
        img.putpixel((x, y), mix(hexc('#2a2330'), hexc('#bfe3ef'), 0.3) if y < 10 else (hexc('#6b3f1d') if (x // 4) % 2 else hexc('#5a3418')))
block('prize_shelf_side', frame(img, '#e9b949'))
img = solid('#5a3418')
ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=hexc('#e9b949'))
block('prize_shelf_top', img)
orientable('prize_shelf_left', 'prize_shelf_front_left', 'prize_shelf_side', 'prize_shelf_top')
orientable('prize_shelf_right', 'prize_shelf_front_right', 'prize_shelf_side', 'prize_shelf_top')
two_part_state('prize_shelf', 'prize_shelf_left', 'prize_shelf_right')

# 네온 간판: 검은 판 + 분홍 네온 하트
img = canvas(16, 16, '#15121a', 255)
ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=hexc('#ff4fa3'))
ImageDraw.Draw(img).rectangle([1, 1, 14, 14], outline=hexc('#7a2457'))
heart = ['..XX..XX..', '.XXXXXXXX.', '.XXXXXXXX.', '..XXXXXX..', '...XXXX...', '....XX....']
for y, row in enumerate(heart):
    for x, ch in enumerate(row):
        if ch == 'X':
            px(img, 3 + x, 5 + y, '#ff4fa3' if (x + y) % 4 else '#ffd1e6')
block('neon_sign_front', img)
img = canvas(16, 16, '#15121a', 255)
ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=hexc('#ff4fa3'))
block('neon_sign_side', img)
orientable('neon_sign', 'neon_sign_front', 'neon_sign_side', 'neon_sign_side')
facing_state('neon_sign', 'neon_sign')

# 칩 무늬 타일: 빨강·흰 칩
tile = chip_img('#c8243a', '#f2f2f2')
bg = solid('#f3efd9')
for y in range(16):
    for x in range(16):
        if (x + y) % 8 == 0:
            bg.putpixel((x, y), hexc('#e6dcc4'))
bg.alpha_composite(tile)
ImageDraw.Draw(bg).rectangle([0, 0, 15, 15], outline=hexc('#e9b949'))
block('chip_tile', bg)
w(os.path.join(A, 'models', 'block', 'chip_tile.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/chip_tile'}})
w(os.path.join(A, 'blockstates', 'chip_tile.json'), {'variants': {'': {'model': f'{NS}:block/chip_tile'}}})


# 요소(상자) 모델 도우미
def box(fr, to, tex, uv=None):
    faces = {}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        faces[f] = {'texture': tex}
        if uv:
            faces[f]['uv'] = uv
    return {'from': fr, 'to': to, 'faces': faces}


def element_model(name, textures, elements):
    t = dict(textures)
    t.setdefault('particle', list(textures.values())[0])
    w(os.path.join(A, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/block', 'textures': t, 'elements': elements})


block('gold_metal', frame(solid('#e9b949'), '#c99a2e'))
img = solid('#c8243a')
for y in range(16):
    for x in range(16):
        if (x + y) % 6 == 0:
            img.putpixel((x, y), hexc('#a81d31'))
block('red_cushion', img)
element_model('gold_stool', {'gold': f'{NS}:block/gold_metal', 'seat': f'{NS}:block/red_cushion'}, [
    box([4, 0, 4], [12, 1, 12], '#gold'), box([7, 1, 7], [9, 8, 9], '#gold'), box([3, 8, 3], [13, 9, 13], '#gold'), box([3, 9, 3], [13, 11, 13], '#seat')])
facing_state('gold_stool', 'gold_stool')

img = solid('#fff1a8')
for y in range(16):
    for x in range(16):
        if (x * 3 + y) % 7 == 0:
            img.putpixel((x, y), hexc('#ffffff'))
block('candle_light', img)
element_model('chandelier', {'gold': f'{NS}:block/gold_metal', 'light': f'{NS}:block/candle_light'}, [
    box([7.5, 10, 7.5], [8.5, 16, 8.5], '#gold'), box([2, 7, 2], [14, 8, 14], '#gold'), box([6, 6, 6], [10, 10, 10], '#gold'),
    box([2, 8, 2], [4, 11, 4], '#light'), box([12, 8, 2], [14, 11, 4], '#light'), box([2, 8, 12], [4, 11, 14], '#light'),
    box([12, 8, 12], [14, 11, 14], '#light'), box([7, 4, 7], [9, 6, 9], '#light')])
facing_state('chandelier', 'chandelier')

img = solid('#f3efd9')
for y in range(16):
    for x in range(16):
        if (x * 5 + y * 3) % 11 == 0:
            img.putpixel((x, y), hexc('#e2dcc4'))
block('statue_white', img)
element_model('rabbit_statue', {'stone': f'{NS}:block/statue_white', 'gold': f'{NS}:block/gold_metal'}, [
    box([3, 0, 3], [13, 3, 13], '#gold'), box([5, 3, 5], [11, 9, 12], '#stone'), box([6, 9, 4], [10, 13, 8], '#stone'),
    box([6, 13, 5], [7, 16, 6], '#stone'), box([9, 13, 5], [10, 16, 6], '#stone'), box([7, 5, 12], [9, 7, 13], '#stone')])
facing_state('rabbit_statue', 'rabbit_statue')

# 경품 아이템 그림
img = canvas(16, 16)
rect(img, 2, 2, 13, 13, '#f3efd9')
ImageDraw.Draw(img).rectangle([2, 2, 13, 13], outline=hexc('#8a5a2b'))
for (x, y) in [(4, 5), (5, 6), (6, 6), (7, 7), (8, 8), (9, 8), (10, 9)]:
    px(img, x, y, '#c8243a')
rect(img, 10, 9, 11, 10, '#e9b949')
px(img, 5, 10, '#2e8b45'); px(img, 6, 11, '#2e8b45')
png('casino_map', img)
img = canvas(16, 16)
for (x, y) in [(7, 2), (8, 2), (6, 3), (7, 3), (8, 3), (9, 3), (6, 4), (7, 4), (8, 4), (9, 4), (7, 5), (8, 5)]:
    px(img, x, y, '#f3efd9')
rect(img, 7, 6, 8, 11, '#d9c9a8')
rect(img, 6, 11, 9, 12, '#e9b949')
px(img, 7, 13, '#c99a2e'); px(img, 8, 13, '#c99a2e')
png('lucky_rabbit_foot', img)
img = canvas(16, 16)
for y in range(3, 14):
    for x in range(3, 13):
        t = (y - 3) / 10
        c = mix(hexc('#ff4fa3'), hexc('#6b2fa3'), t)
        if (x in (3, 12)) or y == 13:
            c = shade(c, 0.7)
        if 6 <= x <= 9 and y <= 5:
            continue
        px(img, x, y, c)
for y in range(4, 13, 3):
    px(img, 4, y, '#ffd1e6'); px(img, 11, y, '#ffd1e6')
png('neon_jacket', img)
img = canvas(16, 16)
for y in range(2, 13):
    half = int((y - 2) * 0.55)
    for x in range(8 - half, 8 + half + 1):
        px(img, x, y, '#e9b949' if (x + y) % 4 else '#fff1a8')
rect(img, 2, 12, 13, 13, '#c99a2e')
px(img, 8, 1, '#ff4fa3'); px(img, 7, 1, '#ff4fa3')
png('gold_party_hat', img)

# 꾸미기 장비 (네온 재킷 · 금빛 파티 모자): 64×32 사람 갑옷 그림 하나에 머리(모자)와 몸(재킷)을 같이 그림
arm = canvas(64, 32)
for y in range(0, 8):  # 머리 위(8..16) · 옆면 위쪽 줄 = 금빛 모자 띠
    pass
rect(arm, 8, 0, 15, 7, '#e9b949')
for x in range(8, 16):
    for y in range(0, 8):
        if (x + y) % 3 == 0:
            px(arm, x, y, '#fff1a8')
for x in range(0, 32):
    for y in range(8, 11):
        px(arm, x, y, '#e9b949' if (x + y) % 2 else '#c99a2e')
    px(arm, x, 11, '#ff4fa3' if x % 3 == 0 else '#e9b949')
for (rx0, ry0, rx1, ry1) in [(16, 16, 39, 31), (40, 16, 55, 31)]:
    for y in range(ry0, ry1 + 1):
        for x in range(rx0, rx1 + 1):
            if y < 20 and not (20 <= x < 28 or 44 <= x < 48 or 48 <= x < 52):
                continue
            t = max(0, y - 20) / 12
            c = mix(hexc('#ff4fa3'), hexc('#6b2fa3'), t)
            if (x - rx0) % 4 == 0:
                c = mix(c, hexc('#ffd1e6'), 0.5)
            px(arm, x, y, c)
os.makedirs(os.path.join(A, 'textures', 'entity', 'equipment', 'humanoid'), exist_ok=True)
arm.save(os.path.join(A, 'textures', 'entity', 'equipment', 'humanoid', 'casino.png'))
w(os.path.join(A, 'equipment', 'casino.json'), {'layers': {'humanoid': [{'texture': f'{NS}:casino'}]}})

exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase2_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase3_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase4_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase5_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase8_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase11_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase12_assets.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'phase13_assets.py'), encoding='utf-8').read())

BLOCK_ITEMS = {'exchange_counter': 'exchange_counter', 'bank_counter': 'bank_counter_left', 'atm': 'atm_lower',
               'chip_vault': 'chip_vault', 'laundry_counter': 'laundry_counter', 'casino_seal': 'casino_seal',
               'slot_machine': 'slot_machine_lower', 'roulette_table': 'roulette_table_0', 'prize_shelf': 'prize_shelf_left',
               'neon_sign': 'neon_sign', 'chip_tile': 'chip_tile', 'mini_slot': 'mini_slot', 'gold_stool': 'gold_stool',
               'chandelier': 'chandelier', 'rabbit_statue': 'rabbit_statue',
               'card_table': 'card_table_0', 'dice_table': 'dice_table_0', 'coin_duel': 'coin_duel', 'vault_door': 'vault_door_4',
               'loan_shark_desk': 'loan_shark_desk', 'jackpot_board': 'jackpot_board', 'black_market': 'black_market', 'vip_curtain': 'vip_curtain', 'vvip_curtain': 'vvip_curtain',
               'crash_launcher': 'crash_launcher', 'race_gate': 'race_gate', 'arena_cage': 'arena_cage', 'lotto_machine': 'lotto_machine',
               'gacha_machine': 'gacha_machine', 'ore_crate': 'ore_crate', 'mystery_ore': 'mystery_ore'}
BLOCK_ITEMS.update(NEW_ITEMS)
for item, model in BLOCK_ITEMS.items():
    w(os.path.join(A, 'items', item + '.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:block/{model}'}})

SIMPLE_ITEMS = [c[0] for c in CHIPS] + ['dirty_' + c[0] for c in CHIPS] + ['check'] + [c[0] + '_card' for c in CARDS] + \
    ['casino_map', 'lucky_rabbit_foot', 'neon_jacket', 'gold_party_hat', 'challenge_sheet'] + list(DRINK_NAMES) + ROSE_ITEMS
for item in SIMPLE_ITEMS:
    w(os.path.join(A, 'models', 'item', item + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{item}'}})
    w(os.path.join(A, 'items', item + '.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{item}'}})
for item in ['bat', 'nailed_bat', 'war_axe', 'pistol']:
    m = {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{NS}:item/{item}'}}
    if item == 'pistol':
        # 권총은 총구(그림 오른쪽)가 앞을 보게: 칼 각도 그대로 쓰면 총구가 나를 본다
        m['display'] = {
            'firstperson_righthand': {'rotation': [0, 90, 0], 'translation': [1.13, -0.22, -2.44], 'scale': [0.55, 0.55, 0.55]},
            'firstperson_lefthand': {'rotation': [0, 90, 0], 'translation': [1.13, -0.22, -2.44], 'scale': [0.55, 0.55, 0.55]},
            'thirdperson_righthand': {'rotation': [90, 0, 0], 'translation': [2.45, -1.92, 2.94], 'scale': [0.7, 0.7, 0.7]},
            'thirdperson_lefthand': {'rotation': [90, 0, 0], 'translation': [2.45, -1.92, 2.94], 'scale': [0.7, 0.7, 0.7]}}
    w(os.path.join(A, 'models', 'item', item + '.json'), m)
    w(os.path.join(A, 'items', item + '.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{item}'}})
w(os.path.join(A, 'models', 'item', 'bullet.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/bullet'}})
w(os.path.join(A, 'items', 'bullet.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/bullet'}})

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
          'laundry_counter': ('세탁소 카운터', 'Laundry Counter'), 'casino_seal': ('카지노 인장', 'Casino Seal'),
          'slot_machine': ('슬롯머신', 'Slot Machine'), 'roulette_table': ('룰렛 테이블', 'Roulette Table'),
          'prize_shelf': ('경품 진열대', 'Prize Shelf'), 'neon_sign': ('네온 간판 블록', 'Neon Sign'), 'chip_tile': ('칩 무늬 타일', 'Chip Tile'),
          'mini_slot': ('미니 슬롯머신 장식', 'Mini Slot Decoration'), 'gold_stool': ('골드 바 의자', 'Gold Bar Stool'),
          'chandelier': ('샹들리에', 'Chandelier'), 'rabbit_statue': ('행운의 토끼 조각상', 'Lucky Rabbit Statue'),
          'card_table': ('카드 테이블', 'Card Table'), 'dice_table': ('대소 주사위 테이블', 'Sic Bo Table'),
          'coin_duel': ('동전 결투대', 'Coin Duel Stand'), 'jackpot_board': ('잭팟 전광판', 'Jackpot Board'), 'vault_door': ('잃은 칩 금고 문', 'Lost Chip Vault Door'),
          'loan_shark_desk': ('사채업자 책상', 'Loan Shark Desk'), 'black_market': ('암시장 무기상', 'Black Market'),
          'vip_curtain': ('VIP 라운지 커튼', 'VIP Lounge Curtain'), 'vvip_curtain': ('VVIP 라운지 커튼', 'VVIP Lounge Curtain'),
          'crash_launcher': ('크래시 발사대', 'Crash Launcher'), 'race_gate': ('레이스 출발대', 'Race Starting Gate'),
          'arena_cage': ('투기장 우리', 'Arena Cage'), 'lotto_machine': ('복권 판매기', 'Lottery Machine'),
          'gacha_machine': ('뽑기 머신', 'Capsule Machine'), 'ore_crate': ('광석 상자', 'Ore Crate'), 'mystery_ore': ('미확인 광석', 'Mystery Ore')}
BLOCKS.update(NEW_BLOCKS)
PRIZE_ITEMS = {'casino_map': ('카지노 지도', 'Casino Map'), 'lucky_rabbit_foot': ('행운의 토끼발', 'Lucky Rabbit Foot'),
               'neon_jacket': ('네온 재킷', 'Neon Jacket'), 'gold_party_hat': ('금빛 파티 모자', 'Golden Party Hat'),
               'bat': ('빠따', 'Baseball Bat'), 'nailed_bat': ('못 박은 빠따', 'Nailed Bat'), 'war_axe': ('무기용 도끼', 'War Axe'),
               'pistol': ('권총', 'Pistol'), 'bullet': ('탄환', 'Bullet'), 'challenge_sheet': ('챌린지 기록지', 'Challenge Record Sheet')}
PRIZE_ITEMS.update(DRINK_NAMES)
for r_, (k_, e_) in zip(ROSE_ITEMS, [('기본', 'Calm'), ('기쁨', 'Happy'), ('자신만만', 'Confident'), ('비웃음', 'Smug'), ('실망', 'Disappointed'),
                                       ('깜짝 놀람', 'Surprised')]):
    PRIZE_ITEMS[r_] = ('딜러 로제 초상 (' + k_ + ')', 'Dealer Rose Portrait (' + e_ + ')')
for i, (k, e) in PRIZE_ITEMS.items():
    ko[f'item.{NS}.{i}'] = k
    en[f'item.{NS}.{i}'] = e
for b, (k, e) in BLOCKS.items():
    ko[f'block.{NS}.{b}'] = k
    en[f'block.{NS}.{b}'] = e
CONT = {'exchange': ('환전소', 'Exchange'), 'bank': ('코블 은행 창구', 'Cobble Bank'), 'atm': ('코블 은행 ATM', 'Cobble Bank ATM'),
        'vault': ('칩 금고', 'Chip Vault'), 'laundry': ('세탁소', 'Laundry'), 'slot': ('슬롯머신', 'Slot Machine'),
        'roulette': ('룰렛', 'Roulette'), 'prize': ('경품 상점', 'Prize Shop'), 'house': ('플레이어 하우스', 'Player House'),
        'dice': ('대소 주사위', 'Sic Bo'), 'blackjack': ('블랙잭', 'Blackjack'), 'poker': ('텍사스 홀덤', "Texas Hold'em"),
        'coin_duel': ('동전 결투', 'Coin Duel'), 'vault_door': ('금고 털기', 'Vault Heist'), 'loan_shark': ('사채업자', 'Loan Shark'),
        'arms': ('암시장', 'Black Market'), 'crash': ('엘리트라 크래시', 'Elytra Crash'), 'race': ('동물 레이스', 'Animal Race'),
        'arena': ('몹 투기장', 'Mob Arena'), 'lotto': ('복권 판매기', 'Lottery'), 'gacha': ('경품 뽑기', 'Capsule Machine'),
        'ore_shop': ('광석 상자', 'Ore Crate'), 'table_game': ('딜러 로제의 테이블', "Dealer Rose's Table"), 'drink': ('음료', 'Drinks'),
        'passport': ('카지노 여권', 'Casino Passport'), 'office': ('카지노 사장실', 'Casino Office'),
        'streak': ('연승 게임', 'Streak Game'), 'endless': ('무한의 탑', 'Infinite Tower'), 'challenge': ('챌린지 기록지', 'Challenge Record Sheet')}
for c, (k, e) in CONT.items():
    ko[f'container.{NS}.{c}'] = k
    en[f'container.{NS}.{c}'] = e
ko[f'entity.{NS}.dealer'] = '딜러'
en[f'entity.{NS}.dealer'] = 'Dealer'
ko[f'entity.{NS}.collector'] = '수금꾼'
en[f'entity.{NS}.collector'] = 'Debt Collector'
ko[f'entity.{NS}.banker'] = '은행원'
en[f'entity.{NS}.banker'] = 'Banker'
ko[f'entity.{NS}.exchanger'] = '환전원'
en[f'entity.{NS}.exchanger'] = 'Exchange Clerk'
for e_, (k_, n_) in {'rose': ('딜러 로제', 'Dealer Rose'), 'guest': ('카지노 손님', 'Casino Guest'), 'robber': ('카지노 강도', 'Casino Robber'),
                     'runner': ('도망친 채무자', 'Runaway Debtor'), 'pierrette': ('딜러 피에레트', 'Dealer Pierrette'),
                     'gambler': ('도박하는 손님', 'Gambling Guest'),
                     'arena_chip_slime': ('칩 슬라임', 'Chip Slime'), 'arena_dice_golem': ('주사위 골렘', 'Dice Golem'),
                     'arena_card_soldier': ('카드 병정', 'Card Soldier'), 'arena_slot_mimic': ('슬롯 미믹', 'Slot Mimic'),
                     'arena_roulette_spider': ('룰렛 거미', 'Roulette Spider'), 'arena_neon_bat': ('네온 박쥐', 'Neon Bat'),
                     'arena_vault_turtle': ('금고 거북', 'Vault Turtle'), 'arena_jackpot_goblin': ('잭팟 고블린', 'Jackpot Goblin'),
                     'arena_coin_serpent': ('동전 뱀', 'Coin Serpent'), 'arena_bankrupt_ghost': ('파산 유령', 'Bankrupt Ghost')}.items():
    ko[f'entity.{NS}.{e_}'] = k_
    en[f'entity.{NS}.{e_}'] = n_
w(os.path.join(A, 'lang', 'ko_kr.json'), ko)
w(os.path.join(A, 'lang', 'en_us.json'), en)

# ───────── 루트 테이블 ─────────
def loot(name, extra_check=False, part_check=False):
    pool = {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}]}
    conds = [{'condition': 'minecraft:survives_explosion'}]
    if extra_check:
        conds.append({'condition': 'minecraft:block_state_property', 'block': f'{NS}:{name}', 'properties': {'extra': 'false'}})
    if part_check:
        conds.append({'condition': 'minecraft:block_state_property', 'block': f'{NS}:{name}', 'properties': {'part': '0'}})
    pool['conditions'] = conds
    w(os.path.join(D, 'loot_table', 'blocks', name + '.json'), {'type': 'minecraft:block', 'pools': [pool], 'random_sequence': f'{NS}:blocks/{name}'})


for b in BLOCKS:
    if b == 'mystery_ore':
        # 캐면 event.Phase4Events 가 광물을 뿌린다 (블록 자체는 안 나옴)
        w(os.path.join(D, 'loot_table', 'blocks', b + '.json'), {'type': 'minecraft:block', 'pools': [], 'random_sequence': f'{NS}:blocks/{b}'})
        continue
    loot(b, b in ('atm', 'bank_counter', 'slot_machine', 'prize_shelf', 'card_table', 'dice_table', 'baccarat_table', 'dragon_tiger_table',
                  'big_wheel', 'drink_machine', 'endless_tower'), b in ('roulette_table', 'vault_door'))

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

shaped('slot_machine', ['GPG', 'RLR', 'IBI'], {'G': 'minecraft:gold_ingot', 'P': 'minecraft:glass_pane', 'R': 'minecraft:redstone',
                                               'L': 'minecraft:lever', 'I': 'minecraft:iron_ingot', 'B': 'minecraft:iron_block'})
shaped('roulette_table', ['RCK', 'WWW', 'PGP'], {'R': 'minecraft:red_wool', 'C': 'minecraft:clock', 'K': 'minecraft:black_wool',
                                                 'W': 'minecraft:green_wool', 'P': 'minecraft:dark_oak_planks', 'G': 'minecraft:gold_block'})
shaped('prize_shelf', ['GGG', 'ICI', 'PPP'], {'G': 'minecraft:glass', 'I': 'minecraft:gold_ingot', 'C': 'minecraft:chest',
                                              'P': 'minecraft:dark_oak_planks'})

shaped('card_table', ['WWW', 'PGP', 'P P'], {'W': 'minecraft:green_wool', 'P': 'minecraft:dark_oak_planks', 'G': 'minecraft:gold_ingot'})
shaped('dice_table', ['RRR', 'PBP', 'P P'], {'R': 'minecraft:red_wool', 'P': 'minecraft:dark_oak_planks', 'B': 'minecraft:bone_block'})
shaped('coin_duel', [' G ', 'GWG', 'PPP'], {'G': 'minecraft:gold_ingot', 'W': 'minecraft:green_wool', 'P': 'minecraft:dark_oak_planks'})
shaped('vault_door', ['III', 'IGI', 'III'], {'I': 'minecraft:iron_block', 'G': 'minecraft:gold_block'})
shaped('loan_shark_desk', ['LPC', 'DDD', 'D D'], {'L': 'minecraft:lantern', 'P': 'minecraft:paper', 'C': f'{NS}:black_chip',
                                                  'D': 'minecraft:dark_oak_planks'})
shaped('black_market', ['IBI', 'ICI', 'DDD'], {'I': 'minecraft:iron_bars', 'B': 'minecraft:iron_ingot', 'C': 'minecraft:chest',
                                               'D': 'minecraft:deepslate_bricks'})
shaped('vip_curtain', ['GRG', 'RRR', 'RRR'], {'G': 'minecraft:gold_nugget', 'R': 'minecraft:red_wool'}, 6)
shaped('vvip_curtain', ['GPG', 'PPP', 'PPP'], {'G': 'minecraft:gold_ingot', 'P': 'minecraft:purple_wool'}, 6)
shaped('jackpot_board', ['GGG', 'GRG', 'III'], {'G': 'minecraft:glowstone', 'R': 'minecraft:redstone_lamp', 'I': 'minecraft:iron_ingot'})
shaped('crash_launcher', ['FFF', 'GEG', 'III'], {'F': 'minecraft:firework_rocket', 'G': 'minecraft:gold_ingot', 'E': 'minecraft:phantom_membrane',
                                                 'I': 'minecraft:iron_block'})
shaped('race_gate', ['FFF', 'PGP', 'PHP'], {'F': '#minecraft:wooden_fences', 'P': 'minecraft:dark_oak_planks', 'G': 'minecraft:gold_ingot',
                                            'H': 'minecraft:hay_block'})
shaped('arena_cage', ['BBB', 'BSB', 'III'], {'B': 'minecraft:iron_bars', 'S': 'minecraft:sand', 'I': 'minecraft:iron_ingot'})
shaped('lotto_machine', ['GPG', 'RCR', 'IRI'], {'G': 'minecraft:gold_ingot', 'P': 'minecraft:glass_pane', 'R': 'minecraft:red_concrete',
                                                'C': f'{NS}:white_chip', 'I': 'minecraft:iron_ingot'})
shaped('gacha_machine', ['GGG', 'GCG', 'RIR'], {'G': 'minecraft:glass', 'C': 'minecraft:chest', 'R': 'minecraft:red_concrete', 'I': 'minecraft:iron_ingot'})
shaped('ore_crate', ['PSP', 'PCP', 'PPP'], {'P': 'minecraft:dark_oak_planks', 'S': 'minecraft:stone', 'C': 'minecraft:chest'})
shaped('bat', ['  L', ' L ', 'S  '], {'L': '#minecraft:logs', 'S': 'minecraft:string'})
# 0.9.0
shaped('baccarat_table', ['WWW', 'PGP', 'P P'], {'W': 'minecraft:blue_wool', 'P': 'minecraft:dark_oak_planks', 'G': 'minecraft:gold_ingot'})
shaped('dragon_tiger_table', ['WWW', 'PGP', 'P P'], {'W': 'minecraft:red_wool', 'P': 'minecraft:dark_oak_planks', 'G': 'minecraft:gold_ingot'})
shaped('big_wheel', ['GCG', 'CWC', 'PPP'], {'G': 'minecraft:gold_ingot', 'C': 'minecraft:clock', 'W': 'minecraft:white_wool', 'P': 'minecraft:dark_oak_planks'})
shaped('drink_machine', ['IGI', 'IBI', 'IRI'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glass_pane', 'B': 'minecraft:glass_bottle', 'R': 'minecraft:redstone'})
shaped('coffee_machine', ['III', 'BCB', 'PPP'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:bucket', 'C': 'minecraft:cocoa_beans', 'P': 'minecraft:dark_oak_planks'})
shaped('bar_counter', ['QQQ', 'PBP', 'PPP'], {'Q': 'minecraft:quartz_slab', 'B': 'minecraft:glass_bottle', 'P': 'minecraft:dark_oak_planks'}, 3)
shaped('hall_of_fame', ['GGG', 'GTG', 'GGG'], {'G': 'minecraft:gold_ingot', 'T': 'minecraft:item_frame'})
shaped('casino_office', ['BIG', 'PPP', 'P P'], {'B': 'minecraft:book', 'I': 'minecraft:ink_sac', 'G': 'minecraft:gold_ingot', 'P': 'minecraft:dark_oak_planks'})
shaped('highroller_curtain', ['GKG', 'KKK', 'KKK'], {'G': 'minecraft:gold_block', 'K': 'minecraft:black_wool'}, 6)
shaped('velvet_rope', [' G ', ' G ', 'GRG'], {'G': 'minecraft:gold_ingot', 'R': 'minecraft:red_wool'}, 2)
shaped('potted_palm', ['LLL', ' S ', ' F '], {'L': 'minecraft:jungle_leaves', 'S': 'minecraft:jungle_log', 'F': 'minecraft:flower_pot'})
shaped('security_camera', ['III', 'IGR', ' I '], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glass_pane', 'R': 'minecraft:redstone'})
shaped('chip_stack', ['CC', 'CC'], {'C': f'{NS}:white_chip'})
shaped('cocktail_table', ['QQQ', ' G ', ' G '], {'Q': 'minecraft:quartz_slab', 'G': 'minecraft:gold_ingot'})
shaped('grand_piano', ['BBB', 'BNB', 'B B'], {'B': 'minecraft:black_concrete', 'N': 'minecraft:note_block'})
shaped('stage_light', ['IGI', ' I ', ' I '], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glowstone'})
shaped('champagne_tower', [' G ', 'GGG', 'GGG'], {'G': 'minecraft:glass_bottle'})
shaped('endless_tower', ['GSG', 'PLP', 'PRP'], {'G': 'minecraft:gold_ingot', 'S': 'minecraft:ender_eye', 'P': 'minecraft:purple_concrete',
                                               'L': 'minecraft:glass_pane', 'R': 'minecraft:redstone_block'})
w(os.path.join(D, 'recipe', 'challenge_sheet.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                                      'ingredients': ['minecraft:paper', 'minecraft:ink_sac', 'minecraft:gold_nugget'],
                                                      'result': {'id': f'{NS}:challenge_sheet', 'count': 1}})
w(os.path.join(D, 'recipe', 'bullet.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                             'ingredients': ['minecraft:iron_ingot', 'minecraft:gunpowder'],
                                             'result': {'id': f'{NS}:bullet', 'count': 6}})

# ───────── 태그 ─────────
w(os.path.join(ROOT, 'data', 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'),
  {'replace': False, 'values': [f'{NS}:{b}' for b in BLOCKS]})
print('리소스 생성 완료')

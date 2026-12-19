"""2단계 리소스: 카드 테이블 · 주사위 테이블 · 동전 결투대 · 금고 문(3×3) · 사채 책상 · 암시장 · VIP 커튼 · 무기 · 딜러/수금꾼 스킨.
gen_assets.py 안에서 exec 로 불린다 (같은 도우미 함수를 쓴다)."""

# ── 테이블 (2×1, 위에서 본 32×16) ──
def table_models(name, top_img, side_img):
    block(f'{name}_top_0', top_img.crop((16, 0, 32, 16)))
    block(f'{name}_top_1', top_img.crop((0, 0, 16, 16)))
    block(f'{name}_side', side_img)
    for q in range(2):
        w(os.path.join(A, 'models', 'block', f'{name}_{q}.json'), {
            'parent': 'minecraft:block/block',
            'textures': {'top': f'{NS}:block/{name}_top_{q}', 'side': f'{NS}:block/{name}_side',
                         'bottom': f'{NS}:block/roulette_table_bottom', 'particle': f'{NS}:block/{name}_side'},
            'elements': [{'from': [0, 0, 0], 'to': [16, 14, 16], 'faces': {
                'up': {'uv': [0, 0, 16, 16], 'texture': '#top'}, 'down': {'uv': [0, 0, 16, 16], 'texture': '#bottom', 'cullface': 'down'},
                'north': {'uv': [0, 2, 16, 16], 'texture': '#side'}, 'south': {'uv': [0, 2, 16, 16], 'texture': '#side'},
                'west': {'uv': [0, 2, 16, 16], 'texture': '#side'}, 'east': {'uv': [0, 2, 16, 16], 'texture': '#side'}}}]})
    two_part_state(name, f'{name}_0', f'{name}_1')


def felt_oval(base, alt, rim='#6b3f1d', gold='#e9b949'):
    img = canvas(32, 16, '#3a2410', 255)
    for y in range(16):
        for x in range(32):
            dx, dy = (x - 15.5) / 15.5, (y - 7.5) / 7.5
            d = dx * dx + dy * dy
            if d > 1.08:
                c = hexc('#3a2410')
            elif d > 0.86:
                c = hexc(rim) if (x + y) % 3 else shade(hexc(rim), 0.8)
            elif d > 0.78:
                c = hexc(gold)
            else:
                c = hexc(base) if (x + y) % 5 else hexc(alt)
            img.putpixel((x, y), c)
    return img


card = felt_oval('#0f5a32', '#0d5230')
for i, (cx_, col) in enumerate([(9, '#fbf7ef'), (13, '#fbf7ef'), (17, '#fbf7ef'), (21, '#fbf7ef')]):
    rect(card, cx_, 6, cx_ + 2, 9, col)
    px(card, cx_ + 1, 7, '#c8243a' if i % 2 == 0 else '#1b1b1f')
for cx_ in (5, 26):
    rect(card, cx_, 10, cx_ + 1, 11, '#c8243a')
    px(card, cx_, 10, '#ffffff')
rect(card, 14, 3, 17, 3, '#e9b949')
tside = canvas(16, 16, '#5a3418', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#5a3418') if (x // 4 + y // 8) % 2 else hexc('#4e2c14')
        if y == 2:
            c = hexc('#e9b949')
        if y < 2:
            c = hexc('#6b3f1d')
        if y >= 14:
            c = hexc('#3a2410')
        tside.putpixel((x, y), c)
table_models('card_table', card, tside)

dice = felt_oval('#8a1a2c', '#7a1626')
rect(dice, 5, 4, 14, 11, '#a81d31')
rect(dice, 17, 4, 26, 11, '#a81d31')
ImageDraw.Draw(dice).rectangle([5, 4, 14, 11], outline=hexc('#e9b949'))
ImageDraw.Draw(dice).rectangle([17, 4, 26, 11], outline=hexc('#e9b949'))
for (dx_, dy_) in [(8, 6), (11, 8), (20, 6)]:
    rect(dice, dx_, dy_, dx_ + 2, dy_ + 2, '#fbf7ef')
    px(dice, dx_ + 1, dy_ + 1, '#c8243a')
rect(dice, 23, 8, 25, 10, '#fbf7ef')
px(dice, 23, 8, '#1b1b1f'); px(dice, 25, 10, '#1b1b1f')
table_models('dice_table', dice, tside)

# ── 동전 결투대 (1칸): 받침 위 큰 금화 ──
coin = canvas(16, 16, '#2a2330', 255)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.0)
        if y >= 13:
            c = hexc('#5a3418')
        elif d < 5.6:
            c = hexc('#fff1a8') if d < 3.2 and (x + y) % 3 == 0 else hexc('#e9b949')
            if 4.6 < d:
                c = hexc('#c99a2e')
        else:
            c = hexc('#2a2330') if (x + y) % 6 else hexc('#3a2a40')
        coin.putpixel((x, y), c)
for (x, y) in [(7, 5), (8, 5), (6, 6), (7, 7), (8, 8), (9, 9), (7, 9), (8, 9)]:
    px(coin, x, y, '#8a6a1e')
block('coin_duel_front', frame(coin, '#e9b949'))
cs = canvas(16, 16, '#2a2330', 255)
for y in range(16):
    for x in range(16):
        cs.putpixel((x, y), hexc('#5a3418') if y >= 13 else (hexc('#2a2330') if (x + y) % 6 else hexc('#3a2a40')))
block('coin_duel_side', frame(cs, '#e9b949'))
ct = canvas(16, 16, '#0f5a32', 255)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        ct.putpixel((x, y), hexc('#e9b949') if d < 3 else (hexc('#0f5a32') if (x + y) % 5 else hexc('#0d5230')))
block('coin_duel_top', frame(ct, '#e9b949'))
orientable('coin_duel', 'coin_duel_front', 'coin_duel_side', 'coin_duel_top')
facing_state('coin_duel', 'coin_duel')

# ── 금고 문 (3×3 = 48×48 앞면) ──
door = canvas(48, 48, '#5f666e', 255)
for y in range(48):
    for x in range(48):
        d = math.hypot(x - 23.5, y - 23.5)
        c = hexc('#5f666e') if (x // 6 + y // 6) % 2 else hexc('#575e66')
        if x in (0, 47) or y in (0, 47):
            c = hexc('#2b2f33')
        if d < 21.5:
            c = hexc('#8a9199') if (x + y) % 7 else hexc('#7b838b')
        if 19.5 < d < 21.5:
            c = hexc('#e9b949')
        if 15 < d < 16.2:
            c = hexc('#4a5056')
        if d < 6:
            c = hexc('#c9ced6')
        if d < 3.2:
            c = hexc('#e9b949')
        door.putpixel((x, y), c)
for k in range(6):  # 핸들 바퀴살
    a = math.radians(k * 60 + 15)
    for r in range(4, 15):
        px(door, int(round(23.5 + math.cos(a) * r)), int(round(23.5 + math.sin(a) * r)), '#2b2f33')
    px(door, int(round(23.5 + math.cos(a) * 15)), int(round(23.5 + math.sin(a) * 15)), '#c8243a')
for y in (8, 39):  # 경첩
    rect(door, 1, y, 3, y + 4, '#2b2f33')
for i in range(10):
    px(door, 22 + i % 3, 2 + i // 3 * 0, '#e9b949')
vside = frame(solid('#5f666e'), '#2b2f33')
for y in range(16):
    for x in range(16):
        if (x + y * 3) % 13 == 0:
            vside.putpixel((x, y), hexc('#6b7279'))
block('vault_door_side', vside)
v = {}
for p in range(9):
    col, row = p % 3, p // 3
    block(f'vault_door_front_{p}', door.crop((col * 16, (2 - row) * 16, col * 16 + 16, (2 - row) * 16 + 16)))
    orientable(f'vault_door_{p}', f'vault_door_front_{p}', 'vault_door_side', 'vault_door_side')
    for f, r in ROT.items():
        e = {'model': f'{NS}:block/vault_door_{p}'}
        if r:
            e['y'] = r
        v[f'facing={f},part={p}'] = e
w(os.path.join(A, 'blockstates', 'vault_door.json'), {'variants': v})

# ── 사채 책상: 짙은 나무 + 초록 갓 램프 + 서류 ──
desk = canvas(16, 16, '#3a2410', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#3a2410') if (x // 4 + y) % 5 else hexc('#2e1c0c')
        if y in (6, 7):
            c = hexc('#5a3418')
        desk.putpixel((x, y), c)
rect(desk, 2, 1, 6, 2, '#1e8a4c'); rect(desk, 3, 3, 5, 3, '#fff1a8'); rect(desk, 4, 4, 4, 5, '#c99a2e')
rect(desk, 9, 3, 13, 5, '#f3efd9'); px(desk, 10, 4, '#c8243a'); px(desk, 12, 4, '#1b1b1f')
rect(desk, 6, 10, 9, 12, '#c99a2e'); px(desk, 7, 11, '#2e1c0c')
block('loan_shark_desk_front', frame(desk, '#1b120a'))
ds = frame(solid('#3a2410'), '#1b120a')
block('loan_shark_desk_side', ds)
dt = canvas(16, 16, '#5a3418', 255)
for y in range(16):
    for x in range(16):
        dt.putpixel((x, y), hexc('#5a3418') if (x + y) % 7 else hexc('#4e2c14'))
rect(dt, 3, 3, 8, 9, '#f3efd9'); rect(dt, 10, 8, 13, 12, '#c8243a')
block('loan_shark_desk_top', frame(dt, '#1b120a'))
orientable('loan_shark_desk', 'loan_shark_desk_front', 'loan_shark_desk_side', 'loan_shark_desk_top')
facing_state('loan_shark_desk', 'loan_shark_desk')

# ── 암시장: 철판 상자 + 걸려 있는 빠따·권총 그림자 ──
bm = canvas(16, 16, '#22262a', 255)
for y in range(16):
    for x in range(16):
        bm.putpixel((x, y), hexc('#22262a') if (x + y) % 5 else hexc('#1b1e21'))
for i in range(9):
    px(bm, 3 + i // 2, 3 + i, '#8a5a2b')
rect(bm, 9, 5, 13, 6, '#4a5056'); rect(bm, 9, 7, 10, 9, '#4a5056')
rect(bm, 0, 12, 15, 12, '#c8243a')
for x in range(1, 15, 3):
    px(bm, x, 14, '#e9b949')
block('black_market_front', frame(bm, '#0b0d0f'))
block('black_market_side', frame(solid('#22262a'), '#0b0d0f'))
orientable('black_market', 'black_market_front', 'black_market_side', 'black_market_side')
facing_state('black_market', 'black_market')

# ── VIP 커튼: 벨벳 주름 + 금 줄 ──
def curtain(name, base, dark, rope):
    img = canvas(16, 16, base, 255)
    for y in range(16):
        for x in range(16):
            c = hexc(base) if (x % 4) in (1, 2) else hexc(dark)
            if (x % 4) == 1:
                c = shade(hexc(base), 1.15)
            if y == 6:
                c = hexc(rope)
            img.putpixel((x, y), c)
    px(img, 0, 7, rope); px(img, 15, 7, rope)
    block(name, img)
    w(os.path.join(A, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{name}'}})
    w(os.path.join(A, 'blockstates', name + '.json'), {'variants': {'': {'model': f'{NS}:block/{name}'}}})


curtain('vip_curtain', '#a81d31', '#6e1220', '#e9b949')
curtain('vvip_curtain', '#4a1a6b', '#2a0f3e', '#fff1a8')

# ── 무기 아이템 ──
img = canvas(16, 16)
for i in range(12):
    x, y = 2 + i, 13 - i
    px(img, x, y, '#8a5a2b')
    if i > 4:
        px(img, x + 1, y, '#a8723a'); px(img, x, y - 1, '#6b4320')
    if i > 8:
        px(img, x + 1, y - 1, '#a8723a')
px(img, 2, 13, '#1b1b1f'); px(img, 3, 12, '#1b1b1f')
png('bat', img)
nb = img.copy()
for (x, y) in [(10, 4), (12, 3), (11, 6), (13, 5), (9, 6)]:
    px(nb, x, y, '#c9ced6')
png('nailed_bat', nb)
img = canvas(16, 16)
for i in range(11):
    px(img, 3 + i, 14 - i, '#6b4320')
rect(img, 9, 1, 13, 6, '#9aa3ad')
for y in range(1, 7):
    px(img, 14, y, '#d8dde3') if 2 <= y <= 5 else None
px(img, 9, 1, '#c8243a'); px(img, 10, 1, '#c8243a')
png('war_axe', img)
img = canvas(16, 16)
rect(img, 3, 5, 13, 7, '#2b2f33')
rect(img, 12, 5, 13, 5, '#4a5056')
rect(img, 3, 8, 6, 12, '#3a2410')
rect(img, 7, 8, 8, 9, '#2b2f33')
px(img, 4, 6, '#e9b949')
png('pistol', img)
img = canvas(16, 16)
for k, (x0, y0) in enumerate([(4, 6), (8, 4), (11, 8)]):
    rect(img, x0, y0 + 2, x0 + 1, y0 + 5, '#c99a2e')
    rect(img, x0, y0, x0 + 1, y0 + 1, '#9aa3ad')
png('bullet', img)

# ── 딜러 · 수금꾼 스킨 (64×64 플레이어 배치) ──
def skin(paint):
    im = canvas(64, 64)

    def boxp(part, u, v, bw, bh, bd):
        faces = {'top': (u + bd, v, bw, bd), 'bottom': (u + bd + bw, v, bw, bd), 'right': (u, v + bd, bd, bh),
                 'front': (u + bd, v + bd, bw, bh), 'left': (u + bd + bw, v + bd, bd, bh), 'back': (u + 2 * bd + bw, v + bd, bw, bh)}
        for face, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = paint(part, face, xx, yy, fw, fh)
                    if c:
                        im.putpixel((x0 + xx, y0 + yy), hexc(c))

    boxp('head', 0, 0, 8, 8, 8)
    boxp('body', 16, 16, 8, 12, 4)
    boxp('rarm', 40, 16, 4, 12, 4)
    boxp('larm', 32, 48, 4, 12, 4)
    boxp('rleg', 0, 16, 4, 12, 4)
    boxp('lleg', 16, 48, 4, 12, 4)
    return im


SKIN, SKIN_D = '#c99a76', '#b0835f'


def dealer_paint(part, face, x, y, fw, fh):
    if part == 'head':
        if face == 'top':
            return '#1b1410'
        if face == 'bottom':
            return SKIN_D
        if y < 2 or (face == 'back' and y < 6) or (face in ('left', 'right') and y < 3):
            return '#1b1410'
        if face == 'front':
            if y == 3 and x in (2, 5):
                return '#2a1d12'
            if y == 6 and 3 <= x <= 4:
                return '#8a4a3a'
        return SKIN
    if part == 'body':
        if face == 'front':
            if 3 <= x <= 4 and y == 0:
                return '#1b1b1f'
            if 2 <= x <= 5 and y == 1 and x not in (3, 4):
                return '#1b1b1f'
            if 3 <= x <= 4 and y == 1:
                return '#2b2b30'
            if 2 <= x <= 5:
                return '#fbf7ef' if not (x in (3, 4) and y in (4, 7)) else '#e9b949'
            return '#a81d31' if y < 11 else '#1b1b1f'
        if face == 'back':
            return '#a81d31' if y < 11 else '#1b1b1f'
        return '#a81d31' if face not in ('top', 'bottom') else '#fbf7ef'
    if part in ('rarm', 'larm'):
        if y >= fh - 3 and face not in ('top',):
            return SKIN
        if y == fh - 4:
            return '#e9b949'
        return '#fbf7ef' if face != 'bottom' else SKIN
    if part in ('rleg', 'lleg'):
        if y >= fh - 2:
            return '#0b0b0d'
        return '#1b1b1f' if (x + y) % 7 else '#26262b'
    return None


def collector_paint(part, face, x, y, fw, fh):
    if part == 'head':
        if face == 'top':
            return '#2a2420' if (x + y) % 2 else '#3a322c'
        if face == 'bottom':
            return SKIN_D
        if y < 1:
            return '#2a2420'
        if face == 'front':
            if y == 3 and 1 <= x <= 6:
                return '#0b0b0d' if x not in (1, 6) else '#1b1b1f'
            if y == 4 and x in (1, 2, 5, 6):
                return '#0b0b0d'
            if y == 3 and x in (3, 4):
                return '#4a5056'
            if y == 6 and 2 <= x <= 5:
                return '#6b3a2a'
            if x == 6 and y in (5, 6):
                return '#9a5a4a'
        return SKIN_D if face == 'back' and y > 5 else SKIN
    if part == 'body':
        if face == 'front':
            if 3 <= x <= 4 and y < 9:
                return '#c8243a' if y > 0 else '#a81d31'
            if 2 <= x <= 5 and y < 6:
                return '#f3efd9'
            return '#1b1b1f' if y < 11 else '#0b0b0d'
        return '#1b1b1f' if (x + y) % 9 else '#26262b'
    if part in ('rarm', 'larm'):
        if y >= fh - 3 and face != 'top':
            return SKIN_D
        if y == fh - 4:
            return '#f3efd9'
        return '#1b1b1f'
    if part in ('rleg', 'lleg'):
        if y >= fh - 2:
            return '#3a2410'
        return '#1b1b1f' if (x + y) % 7 else '#26262b'
    return None


os.makedirs(os.path.join(A, 'textures', 'entity'), exist_ok=True)
skin(dealer_paint).save(os.path.join(A, 'textures', 'entity', 'dealer.png'))
skin(collector_paint).save(os.path.join(A, 'textures', 'entity', 'collector.png'))

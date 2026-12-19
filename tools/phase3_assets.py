"""0.4.0 리소스: 움직이는 블록 텍스처(슬롯 릴 · 룰렛 휠 · 잭팟 전광판 불빛), 은행원 · 환전원 스킨. gen_assets.py 안에서 exec."""


def anim(name, frames, frametime):
    strip = Image.new('RGBA', (16, 16 * len(frames)))
    for i, f in enumerate(frames):
        strip.paste(f, (0, 16 * i))
    p = os.path.join(A, 'textures', 'block', name + '.png')
    strip.save(p)
    with open(p + '.mcmeta', 'w', encoding='utf-8') as fh:
        json.dump({'animation': {'frametime': frametime, 'interpolate': False}}, fh)


# ── 슬롯머신 앞면 위칸: 릴 3개가 위에서 아래로 계속 굴러간다 ──
SYM = ['dia', 'seven', 'gold', 'eme', 'seven', 'dia', 'gold', 'eme']
frames = []
for f in range(8):
    img = slot.crop((0, 0, 16, 16)).copy()
    for r in range(3):
        x0 = 2 + r * 4
        rect(img, x0, 9, x0 + 2, 13, '#fbf7ef')
        tall = canvas(3, 48, '#fbf7ef', 255)
        for k in range(8):
            mini_symbol(tall, 0, k * 5 + 1, SYM[(k + r * 3) % 8])
        off = (f * 2 + r * 3) % 40
        win = tall.crop((0, off, 3, off + 5))
        img.paste(win, (x0, 9))
        px(img, x0, 9, '#d8d1c3'); px(img, x0 + 2, 9, '#d8d1c3')
    if f % 2 == 0:
        for x in range(2, 14, 2):
            px(img, x, 2 if x % 4 else 4, '#ffd1e6')
    frames.append(img)
anim('slot_machine_front_upper', frames, 2)

# ── 룰렛 테이블 위: 휠이 천천히 돈다 (2×2 네 칸이 같은 박자로) ──
def roulette_top(rot):
    t = canvas(32, 32, '#0f5a32', 255)
    for y in range(32):
        for x in range(32):
            c = hexc('#0f5a32') if (x + y) % 5 else hexc('#0d5230')
            if x in (0, 31) or y in (0, 31):
                c = hexc('#6b3f1d')
            elif x in (1, 30) or y in (1, 30):
                c = hexc('#e9b949')
            t.putpixel((x, y), c)
    cx, cy = 9.5, 15.5
    for y in range(32):
        for x in range(20):
            d = math.hypot(x - cx, y - cy)
            if d > 7.6:
                continue
            if d > 6.6:
                c = hexc('#6b3f1d')
            elif d > 4.4:
                ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360 - rot) % 360
                n = pockets[int(ang / (360 / 37)) % 37]
                c = hexc('#1f8a4c') if n == 0 else (hexc('#c8243a') if n in REDS else hexc('#1b1b1f'))
            elif d > 2.4:
                c = hexc('#8a5a2b')
                a2 = (math.degrees(math.atan2(y - cy, x - cx)) + 360 - rot * 2) % 90
                if a2 < 12:
                    c = hexc('#e9b949')
            else:
                c = hexc('#e9b949')
            t.putpixel((x, y), c)
    ba = math.radians(-rot * 1.7 - 90)
    bx, by = int(round(cx + math.cos(ba) * 5.4)), int(round(cy + math.sin(ba) * 5.4))
    t.putpixel((bx, by), hexc('#ffffff'))
    rect(t, 19, 5, 20, 26, '#1f8a4c')
    for row in range(3):
        for col in range(6):
            n = col * 3 + (3 - row)
            c = '#c8243a' if n in REDS else '#1b1b1f'
            x0, y0 = 21 + row * 3, 5 + col * 3 + (1 if col >= 3 else 0)
            rect(t, x0, y0, x0 + 1, y0 + 1, c)
    for i, c in enumerate(['#c8243a', '#1b1b1f']):
        rect(t, 21 + i * 4, 26, 23 + i * 4, 27, c)
    return t


tops = [roulette_top(k * 360 / 24) for k in range(24)]
for q, (ox, oy) in enumerate([(16, 0), (0, 0), (16, 16), (0, 16)]):
    anim(f'roulette_table_top_{q}', [t.crop((ox, oy, ox + 16, oy + 16)) for t in tops], 2)

# ── 잭팟 전광판: 검은 판 + 금 테두리 전구가 돌고 가운데 숫자가 반짝 ──
frames = []
DIG = {'7': ['XXX', '..X', '.X.', '.X.', '.X.']}
for f in range(8):
    img = canvas(16, 16, '#15121a', 255)
    ring = [(x, 0) for x in range(16)] + [(15, y) for y in range(1, 16)] + [(x, 15) for x in range(14, -1, -1)] + [(0, y) for y in range(14, 0, -1)]
    for i, (x, y) in enumerate(ring):
        px(img, x, y, '#fff1a8' if (i + f) % 4 == 0 else '#8a6a1e')
    rect(img, 2, 3, 13, 4, '#ff2d4a' if f % 2 else '#ff8a9b')
    for k in range(3):
        for yy, row in enumerate(DIG['7']):
            for xx, ch in enumerate(row):
                if ch == 'X':
                    px(img, 2 + k * 4 + xx, 7 + yy, '#ffcf4a' if (f + k) % 3 else '#fff1a8')
    frames.append(img)
anim('jackpot_board_front', frames, 3)
block('jackpot_board_side', frame(solid('#15121a'), '#e9b949'))
orientable('jackpot_board', 'jackpot_board_front', 'jackpot_board_side', 'jackpot_board_side')
facing_state('jackpot_board', 'jackpot_board')


# ── 은행원 · 환전원 스킨 ──
def banker_paint(part, face, x, y, fw, fh):
    if part == 'body':
        if face == 'front':
            if 3 <= x <= 4 and y < 8:
                return '#1e8a4c' if y > 0 else '#0f5a32'
            if 2 <= x <= 5 and y < 6:
                return '#fbf7ef'
            if x == 1 and y == 3:
                return '#e9b949'
            return '#0f5a32' if y < 11 else '#1b1b1f'
        return '#0f5a32' if face not in ('top', 'bottom') else '#fbf7ef'
    if part in ('rarm', 'larm'):
        if y >= fh - 3 and face != 'top':
            return SKIN
        return '#0f5a32' if y < fh - 4 else '#fbf7ef'
    c = dealer_paint(part, face, x, y, fw, fh)
    if part == 'head' and c == '#1b1410':
        return '#5a3a22'
    return c


def exchanger_paint(part, face, x, y, fw, fh):
    if part == 'head' and face == 'front' and y == 1:
        return '#1e8a4c'
    if part == 'head' and face in ('left', 'right', 'back') and y == 1:
        return '#1e8a4c'
    if part == 'body':
        if face == 'front':
            if 2 <= x <= 5 and y < 9:
                return '#fbf7ef' if not (x in (3, 4) and y in (2, 5)) else '#c99a2e'
            return '#e9b949' if y < 11 else '#3a2410'
        return '#c99a2e' if face not in ('top', 'bottom') else '#fbf7ef'
    if part in ('rarm', 'larm'):
        if y >= fh - 3 and face != 'top':
            return SKIN
        if y in (3, 4):
            return '#1b1b1f'
        return '#fbf7ef'
    return dealer_paint(part, face, x, y, fw, fh)


skin(banker_paint).save(os.path.join(A, 'textures', 'entity', 'banker.png'))
skin(exchanger_paint).save(os.path.join(A, 'textures', 'entity', 'exchanger.png'))

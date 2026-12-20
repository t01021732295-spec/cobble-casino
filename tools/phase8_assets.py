"""0.9.0 리소스: 바카라 · 드래곤 타이거 · 빅 휠, 음료 기계 · 커피 머신 · 바 카운터, 명예의 전당 · 사장실 책상, 하이롤러 커튼,
장식(벨벳 로프 · 야자수 화분 · 보안 카메라 · 칩 더미 · 칵테일 테이블 · 그랜드 피아노 · 무대 조명 · 샴페인 타워 · 블랙 다이아 트로피),
음료 13종, 딜러 로제 초상(아이템 모델만, 그림은 사진에서 따로 만든 것), 로제 · 손님 · 강도 · 채무자 스킨,
그리고 슬롯 · 룰렛 · 빅 휠을 '누가 돌릴 때만' 움직이게 하는 SPIN 블록 상태.
gen_assets.py 안에서 phase5_assets.py 다음에 exec 로 불린다 (el · model · SHAPES · anim · skin 등을 그대로 쓴다)."""

NEW_BLOCKS = {}   # 이름 → (한국어, 영어)
NEW_ITEMS = {}    # 블록 아이템 모델
WOOD, WOOD_D, WOOD_L = '#5a3418', '#3a2410', '#7a4a24'


def stripes_side(base, dark, gold_row=2):
    img = canvas(16, 16, base, 255)
    for y in range(16):
        for x in range(16):
            c = hexc(base) if (x // 4 + y // 8) % 2 else hexc(dark)
            if y == gold_row:
                c = hexc('#e9b949')
            if y < gold_row:
                c = shade(hexc(base), 1.15)
            if y >= 14:
                c = hexc(WOOD_D)
            img.putpixel((x, y), c)
    return img


def text5(img, x, y, word, c):
    """아주 작은 3×5 글자 (영문 대문자 · 숫자 몇 개)"""
    F = {'P': ['111', '101', '111', '100', '100'], 'B': ['110', '101', '110', '101', '110'], 'T': ['111', '010', '010', '010', '010'],
         'I': ['111', '010', '010', '010', '111'], 'E': ['111', '100', '110', '100', '111'], 'D': ['110', '101', '101', '101', '110'],
         'G': ['111', '100', '101', '101', '111'], 'R': ['110', '101', '110', '101', '101'], 'A': ['010', '101', '111', '101', '101'],
         '7': ['111', '001', '010', '010', '010'], 'K': ['101', '110', '100', '110', '101'], 'O': ['111', '101', '101', '101', '111'],
         'N': ['101', '111', '111', '111', '101'], 'C': ['111', '100', '100', '100', '111'], 'S': ['111', '100', '111', '001', '111'],
         'H': ['101', '101', '111', '101', '101'], 'L': ['100', '100', '100', '100', '111'], 'V': ['101', '101', '101', '101', '010'],
         'F': ['111', '100', '110', '100', '100'], 'M': ['101', '111', '111', '101', '101'], 'W': ['101', '101', '111', '111', '101'],
         'Y': ['101', '101', '010', '010', '010'], 'U': ['101', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
         '2': ['110', '001', '010', '100', '111'], '0': ['111', '101', '101', '101', '111'], '5': ['111', '100', '110', '001', '110']}
    for i, ch in enumerate(word):
        g = F.get(ch)
        if not g:
            continue
        for yy in range(5):
            for xx in range(3):
                if g[yy][xx] == '1':
                    px(img, x + i * 4 + xx, y + yy, c)


# ───────── 바카라 · 드래곤 타이거 테이블 (2×1, 위에서 본 32×16) ─────────
def bacc_top():
    t = felt_oval('#123a6b', '#10345f')
    # 반원 베팅 칸: PLAYER(파랑) · TIE(초록) · BANKER(빨강)
    for y in range(16):
        for x in range(32):
            dx, dy = (x - 15.5) / 15.5, (y - 1.0) / 13.0
            d = dx * dx + dy * dy
            if 0.80 < d < 0.86 or 0.40 < d < 0.45:
                if t.getpixel((x, y))[:3] != hexc('#3a2410')[:3]:
                    px(t, x, y, '#e9b949')
    rect(t, 5, 9, 9, 11, '#1d5fa8'); rect(t, 14, 11, 17, 12, '#1f8a4c'); rect(t, 22, 9, 26, 11, '#c8243a')
    text5(t, 6, 3, 'P', '#8fd3ff'); text5(t, 14, 4, 'T', '#7be3a1'); text5(t, 23, 3, 'B', '#ffb3bd')
    # 카드 슈
    rect(t, 14, 1, 17, 2, '#fbf7ef')
    return t


def dt_top():
    t = felt_oval('#7a1626', '#6e1220')
    rect(t, 4, 4, 11, 11, '#2a0f12'); rect(t, 20, 4, 27, 11, '#2a0f12')
    ImageDraw.Draw(t).rectangle([4, 4, 11, 11], outline=hexc('#e9b949'))
    ImageDraw.Draw(t).rectangle([20, 4, 27, 11], outline=hexc('#e9b949'))
    # 용(초록 꼬리) · 호랑이(주황 줄무늬)
    for (x, y) in [(6, 9), (7, 8), (8, 7), (9, 6), (8, 5), (7, 6), (6, 7)]:
        px(t, x, y, '#4fd08a')
    for x in range(22, 26):
        for y in range(6, 10):
            px(t, x, y, '#f08a24' if (x + y) % 3 else '#1b1b1f')
    rect(t, 14, 6, 17, 9, '#1f8a4c')
    text5(t, 14, 6, 'T', '#fff1a8')
    rect(t, 14, 1, 17, 2, '#fbf7ef')
    return t


tside_b = stripes_side('#2a3446', '#222b3a')
tside_d = stripes_side('#5a1a22', '#4a141b')
for name, top_img, side_img in (('baccarat_table', bacc_top(), tside_b), ('dragon_tiger_table', dt_top(), tside_d)):
    block(f'{name}_top_0', top_img.crop((16, 0, 32, 16)))
    block(f'{name}_top_1', top_img.crop((0, 0, 16, 16)))
    block(f'{name}_side', side_img)
    for q, lx in ((0, [12.5, 15]), (1, [1, 3.5])):
        tx = {'top': T(f'{name}_top_{q}'), 'side': T(f'{name}_side'), 'bottom': T('roulette_table_bottom'), 'gold': GOLD}
        model(f'{name}_{q}', tx, [
            el([0, 10, 0], [16, 14, 16], 'side', up='top', down='bottom', full=('up',)),
            el([0, 14, 15], [16, 14.5, 16], 'gold', shape=False),
            el([lx[0], 0, 1.5], [lx[1], 10, 4], 'side'), el([lx[0], 0, 12], [lx[1], 10, 14.5], 'side')], q, name)
    two_part_state(name, f'{name}_0', f'{name}_1')
    NEW_ITEMS[name] = f'{name}_0'
NEW_BLOCKS['baccarat_table'] = ('바카라 테이블', 'Baccarat Table')
NEW_BLOCKS['dragon_tiger_table'] = ('드래곤 타이거 테이블', 'Dragon Tiger Table')

# ───────── 빅 휠 (1×2 세로): 아래 받침 · 위 큰 바퀴 (돌 때만 돈다) ─────────
WHEEL_COL = {1: '#e9e2d0', 2: '#3a8fd8', 5: '#a347c8', 10: '#2fae5c', 20: '#e9b949', 0: '#c8243a', -1: '#1b1b1f'}
WHEEL = [1, 2, 1, 5, 2, 1, 10, 1, 2, 1, 5, 1, 2, 20, 1, 2, 1, 1, 5, 10, 2, 1, 2, 1, 1, 2, -1, 0, 5, 1, 1, 2, 1, 2, 10, 5, 1, 1, 2, 1, 2, 20, 1, 5,
         1, 2, 1, 10, 1, 2, 5, 1, 2, 1]


def wheel_face(rot):
    img = canvas(16, 16, '#1b1410', 255)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d > 7.9:
                c = hexc('#1b1410')
            elif d > 7.0:
                c = hexc('#e9b949') if (x + y) % 2 else hexc('#fff1a8')
            elif d > 2.2:
                ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360 - rot) % 360
                v = WHEEL[int(ang / (360 / 54)) % 54]
                c = hexc(WHEEL_COL[v])
                if d > 6.0:
                    c = shade(c, 0.8)
            elif d > 1.2:
                c = hexc('#e9b949')
            else:
                c = hexc('#c8243a')
            img.putpixel((x, y), c)
    # 바늘
    px(img, 7, 0, '#ffffff'); px(img, 8, 0, '#ffffff'); px(img, 7, 1, '#c8243a'); px(img, 8, 1, '#c8243a')
    return img


anim('big_wheel_front_upper', [wheel_face(i * 360 / 12) for i in range(12)], 2)
img = canvas(16, 16, WOOD, 255)
for y in range(16):
    for x in range(16):
        c = hexc(WOOD) if (x // 4 + y // 4) % 2 else hexc(WOOD_D)
        if 6 <= x <= 9:
            c = hexc('#e9b949') if y % 4 else hexc('#c99a2e')
        if y >= 12:
            c = hexc('#2a1d12')
        if y == 11:
            c = hexc('#e9b949')
        img.putpixel((x, y), c)
for i, v in enumerate([1, 2, 5, 10, 20, 0]):
    rect(img, 1 + (i % 3) * 5 if i < 3 else 1 + (i % 3) * 5, 13 if i < 3 else 14, 2 + (i % 3) * 5, 13 if i < 3 else 14, WHEEL_COL[v])
block('big_wheel_front_lower', img)
block('big_wheel_side', stripes_side(WOOD, WOOD_D, 1))
txl = {'front': T('big_wheel_front_lower'), 'side': T('big_wheel_side'), 'gold': GOLD}
model('big_wheel_lower', txl, [
    el([1, 0, 3], [15, 3, 13], 'side', front='front', full=FT),
    el([6, 3, 7], [10, 16, 10], 'side', front='front', full=FT),
    el([3, 3, 9], [13, 12, 11], 'side', front='front', full=FT)], 0, 'big_wheel')
txu = {'front': T('big_wheel_front_upper'), 'side': T('big_wheel_side'), 'gold': GOLD}
model('big_wheel_upper', txu, [
    el([0, 0, 7], [16, 16, 9], 'gold', front='front', full=FT),
    el([6, 0, 9], [10, 8, 10], 'side'),
    el([7, 15, 6], [9, 17, 7], 'gold', shape=False)], 1, 'big_wheel')
two_part_state('big_wheel', 'big_wheel_lower', 'big_wheel_upper')
NEW_ITEMS['big_wheel'] = 'big_wheel_lower'
NEW_BLOCKS['big_wheel'] = ('빅 휠', 'Big Wheel')

# ───────── 음료 자판기 (1×2 세로) ─────────
CAN = ['#c8243a', '#2fae5c', '#f08a24', '#8fd3ff', '#1b1b1f', '#e9b949']
up = canvas(16, 16, '#b3122e', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#b3122e')
        if x in (0, 15) or y == 0:
            c = hexc('#6e1220')
        up.putpixel((x, y), c)
rect(up, 2, 2, 10, 15, '#dff3ff')
for r in range(3):
    for k in range(3):
        x0, y0 = 3 + k * 3, 3 + r * 4
        rect(up, x0, y0, x0 + 1, y0 + 2, CAN[(r * 3 + k) % len(CAN)])
        px(up, x0, y0, '#ffffff')
rect(up, 12, 2, 13, 3, '#fff1a8')
text5(up, 11, 5, 'C', '#ffffff')
for y in range(9, 15, 2):
    rect(up, 12, y, 13, y, '#1b1b1f')
lo = canvas(16, 16, '#b3122e', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#b3122e')
        if x in (0, 15) or y == 15:
            c = hexc('#6e1220')
        lo.putpixel((x, y), c)
rect(lo, 2, 0, 10, 6, '#dff3ff')
for k in range(3):
    rect(lo, 3 + k * 3, 1, 4 + k * 3, 3, CAN[(k + 4) % len(CAN)])
rect(lo, 12, 1, 13, 4, '#2b2f33'); px(lo, 12, 2, '#46e07a')
rect(lo, 2, 9, 13, 12, '#1b1b1f'); rect(lo, 3, 10, 12, 11, '#2b2f33')
text5(lo, 2, 0, '', '#ffffff')
block('drink_machine_front_upper', up)
block('drink_machine_front_lower', lo)
sd = canvas(16, 16, '#a81d31', 255)
for y in range(16):
    for x in range(16):
        sd.putpixel((x, y), hexc('#a81d31') if (x + y // 3) % 7 else hexc('#8a1626'))
rect(sd, 0, 0, 15, 0, '#6e1220')
block('drink_machine_side', sd)
model('drink_machine_lower', {'front': T('drink_machine_front_lower'), 'side': T('drink_machine_side')},
      [el([1, 0, 2], [15, 16, 16], 'side', front='front', full=FT)], 0, 'drink_machine')
model('drink_machine_upper', {'front': T('drink_machine_front_upper'), 'side': T('drink_machine_side')},
      [el([1, 0, 2], [15, 15, 16], 'side', front='front', full=FT), el([0.5, 15, 1.5], [15.5, 16, 16], 'side')], 1, 'drink_machine')
two_part_state('drink_machine', 'drink_machine_lower', 'drink_machine_upper')
NEW_ITEMS['drink_machine'] = 'drink_machine_lower'
NEW_BLOCKS['drink_machine'] = ('음료 자판기', 'Drink Vending Machine')

# ───────── 커피 머신 (카운터 위 에스프레소 기계) ─────────
cf = canvas(16, 16, '#c9ced4', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#c9ced4') if (x + y) % 5 else hexc('#b7bec6')
        if y < 2:
            c = hexc('#8a9199')
        cf.putpixel((x, y), c)
rect(cf, 3, 3, 12, 6, '#2b2f33'); rect(cf, 4, 4, 6, 5, '#46e07a'); rect(cf, 8, 4, 11, 5, '#8fd3ff')
rect(cf, 4, 8, 11, 8, '#1b1b1f'); rect(cf, 6, 9, 9, 10, '#1b1b1f')
rect(cf, 5, 12, 10, 15, '#fbf7ef'); rect(cf, 6, 12, 9, 12, '#5a3418')
block('coffee_machine_front', cf)
cs = canvas(16, 16, '#b7bec6', 255)
for y in range(16):
    for x in range(16):
        cs.putpixel((x, y), hexc('#b7bec6') if y % 4 else hexc('#a4abb3'))
block('coffee_machine_side', cs)
cab = stripes_side(WOOD, WOOD_D, 1)
block('coffee_cabinet', cab)
model('coffee_machine', {'front': T('coffee_machine_front'), 'side': T('coffee_machine_side'), 'cab': T('coffee_cabinet'), 'gold': GOLD}, [
    el([0, 0, 1], [16, 8, 16], 'cab'), el([0, 8, 0], [16, 9, 16], 'gold'),
    el([2, 9, 4], [14, 16, 14], 'side', front='front', full=FT),
    el([3, 16, 5], [6, 17, 8], 'side', shape=False), el([10, 16, 5], [13, 17, 8], 'side', shape=False)])
facing_state('coffee_machine', 'coffee_machine')
NEW_ITEMS['coffee_machine'] = 'coffee_machine'
NEW_BLOCKS['coffee_machine'] = ('커피 머신', 'Espresso Machine')

# ───────── 바 카운터: 나무 앞판 + 대리석 상판 + 뒤쪽 술병 ─────────
bf = canvas(16, 16, WOOD, 255)
for y in range(16):
    for x in range(16):
        c = hexc(WOOD) if (x % 5) else hexc(WOOD_D)
        if y in (2, 13):
            c = hexc('#e9b949')
        if y < 2:
            c = hexc(WOOD_L)
        if y > 13:
            c = hexc('#2a1d12')
        bf.putpixel((x, y), c)
block('bar_counter_front', bf)
mb = canvas(16, 16, '#f2efe8', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#f2efe8')
        if (x * 2 + y * 3) % 11 == 0 or (x - y) % 13 == 0:
            c = hexc('#d8d1c3')
        mb.putpixel((x, y), c)
block('marble', mb)
bt = canvas(16, 16, '#2fae5c', 255)
for y in range(16):
    for x in range(16):
        c = [hexc('#2f7a3b'), hexc('#8a4a1a'), hexc('#3a8fd8'), hexc('#a81d31')][x // 4]
        if y < 4:
            c = hexc('#e9b949') if x % 4 in (1, 2) else hexc('#1b1b1f')
        if y > 9 and x % 4 in (1, 2):
            c = hexc('#fbf7ef')
        bt.putpixel((x, y), c)
block('bottles', bt)
model('bar_counter', {'front': T('bar_counter_front'), 'side': T('bar_counter_front'), 'top': T('marble'), 'gold': GOLD, 'bottle': T('bottles')}, [
    el([0, 0, 2], [16, 13, 16], 'side', front='front', full=FT),
    el([0, 13, 0], [16, 14.5, 16], 'top'),
    el([2, 14.5, 12], [3.5, 19, 13.5], 'bottle', shape=False), el([5, 14.5, 12], [6.5, 18, 13.5], 'bottle', shape=False),
    el([12, 14.5, 11.5], [13.5, 18.5, 13], 'bottle', shape=False), el([8, 14.5, 4], [9.5, 16, 5.5], 'gold', shape=False)])
facing_state('bar_counter', 'bar_counter')
NEW_ITEMS['bar_counter'] = 'bar_counter'
NEW_BLOCKS['bar_counter'] = ('바 카운터', 'Bar Counter')

# ───────── 명예의 전당 (벽 게시판) ─────────
hf = canvas(16, 16, '#1b1410', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#2a1d12')
        if x in (0, 15) or y in (0, 15):
            c = hexc('#e9b949')
        elif x in (1, 14) or y in (1, 14):
            c = hexc('#c99a2e')
        hf.putpixel((x, y), c)
# 트로피
rect(hf, 6, 3, 9, 5, '#e9b949'); px(hf, 5, 3, '#e9b949'); px(hf, 10, 3, '#e9b949'); rect(hf, 7, 6, 8, 6, '#c99a2e'); rect(hf, 6, 7, 9, 7, '#e9b949')
for i, c in enumerate(['#fff1a8', '#d8d1c3', '#c97a3a']):
    rect(hf, 3, 9 + i * 2, 3, 9 + i * 2, c)
    rect(hf, 5, 9 + i * 2, 12 - i * 2, 9 + i * 2, '#fbf7ef')
block('hall_of_fame_front', hf)
model('hall_of_fame', {'front': T('hall_of_fame_front'), 'side': GOLD}, [el([0, 0, 13], [16, 16, 16], 'side', front='front', full=FT)])
facing_state('hall_of_fame', 'hall_of_fame')
NEW_ITEMS['hall_of_fame'] = 'hall_of_fame'
NEW_BLOCKS['hall_of_fame'] = ('명예의 전당', 'Hall of Fame')

# ───────── 사장실 책상 (내 카지노 경영) ─────────
of = canvas(16, 16, '#3a2410', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#4e2c14') if (x // 2 + y // 5) % 2 else hexc('#5a3418')
        if y in (1, 14):
            c = hexc('#e9b949')
        of.putpixel((x, y), c)
rect(of, 5, 5, 10, 8, '#e9b949'); rect(of, 6, 6, 9, 7, '#1b1b1f')
block('casino_office_front', of)
ot = canvas(16, 16, '#2a1d12', 255)
for y in range(16):
    for x in range(16):
        ot.putpixel((x, y), hexc('#2a1d12') if (x + y) % 6 else hexc('#3a2410'))
rect(ot, 2, 3, 8, 11, '#fbf7ef'); rect(ot, 3, 4, 7, 4, '#1b1b1f'); rect(ot, 3, 6, 6, 6, '#8a9199'); rect(ot, 3, 8, 7, 8, '#8a9199')
rect(ot, 10, 4, 13, 7, '#2f7a3b'); rect(ot, 11, 5, 12, 6, '#57c785')
block('casino_office_top', ot)
model('casino_office', {'front': T('casino_office_front'), 'side': T('casino_office_front'), 'top': T('casino_office_top'), 'gold': GOLD}, [
    el([0, 11, 1], [16, 13, 15], 'side', up='top', full=('up',)),
    el([0, 0, 2], [16, 11, 4], 'side', front='front', full=FT),
    el([0, 0, 11], [2, 11, 14], 'side'), el([14, 0, 11], [16, 11, 14], 'side'),
    el([11, 13, 9], [15, 14, 10], 'gold', shape=False), el([12, 14, 9.2], [14, 17, 9.8], 'gold', shape=False),
    el([2, 13, 10], [6, 17, 11], 'gold', shape=False)])
facing_state('casino_office', 'casino_office')
NEW_ITEMS['casino_office'] = 'casino_office'
NEW_BLOCKS['casino_office'] = ('카지노 사장실 책상', 'Casino Office Desk')

# ───────── 하이롤러 커튼 (블랙 다이아몬드 카드만) ─────────
curtain('highroller_curtain', '#18121f', '#0b080f', '#e9b949')
NEW_ITEMS['highroller_curtain'] = 'highroller_curtain'
NEW_BLOCKS['highroller_curtain'] = ('하이롤러 룸 커튼', 'High Roller Curtain')

# ───────── 장식 ─────────
block('velvet_red', solid('#a81d31'))
ROPE_TEX = {'gold': GOLD, 'rope': T('velvet_red')}
POST_EL = lambda: [el([6.5, 0, 6.5], [9.5, 1, 9.5], 'gold'), el([7.25, 1, 7.25], [8.75, 12, 8.75], 'gold'),
                   el([6.75, 12, 6.75], [9.25, 14, 9.25], 'gold')]
# 기둥에서 북쪽 끝까지 (고리 높이 11 → 끝 9): 옆 칸 로프와 이어진다
HOOK_EL = lambda: [el([7.5, 10.5, 5], [8.5, 11.5, 7], 'rope', shape=False), el([7.5, 10, 3], [8.5, 11, 5], 'rope', shape=False),
                   el([7.5, 9.5, 1.5], [8.5, 10.5, 3], 'rope', shape=False), el([7.5, 9, 0], [8.5, 10, 1.5], 'rope', shape=False)]
# 기둥 없는 칸: 끝(9) → 가운데로 처진다(7.5)
SAG_EL = lambda: [el([7.5, 9, 0], [8.5, 10, 2], 'rope', shape=False), el([7.5, 8.5, 2], [8.5, 9.5, 4], 'rope', shape=False),
                  el([7.5, 8, 4], [8.5, 9, 6], 'rope', shape=False), el([7.5, 7.5, 6], [8.5, 8.5, 8.01], 'rope', shape=False)]
model('velvet_rope_post', ROPE_TEX, POST_EL(), shape_key='_rope_tmp')
model('velvet_rope_hook', ROPE_TEX, HOOK_EL(), shape_key='_rope_tmp')
model('velvet_rope_sag', ROPE_TEX, SAG_EL(), shape_key='_rope_tmp')
SHAPES.pop('_rope_tmp', None)
# 아이템 · 파티클용 (기둥 + 양쪽 고리)
_hooks_ew = []
for e in HOOK_EL():
    f, t = e['from'], e['to']
    _hooks_ew.append(dict(e, **{'from': [f[2], f[1], f[0]], 'to': [t[2], t[1], t[0]]}))
    _hooks_ew.append(dict(e, **{'from': [16 - t[2], f[1], f[0]], 'to': [16 - f[2], t[1], t[0]]}))
model('velvet_rope', ROPE_TEX, POST_EL() + _hooks_ew)
_mp = [{'when': {'post': 'true'}, 'apply': {'model': f'{NS}:block/velvet_rope_post'}},
       {'when': {'post': 'false', 'north': 'false', 'east': 'false', 'south': 'false', 'west': 'false'},
        'apply': {'model': f'{NS}:block/velvet_rope_post'}}]
for side, r in ROT.items():
    for post, mdl in (('true', 'velvet_rope_hook'), ('false', 'velvet_rope_sag')):
        ap = {'model': f'{NS}:block/{mdl}'}
        if r:
            ap['y'] = r
        _mp.append({'when': {side: 'true', 'post': post}, 'apply': ap})
w(os.path.join(A, 'blockstates', 'velvet_rope.json'), {'multipart': _mp})
NEW_BLOCKS['velvet_rope'] = ('벨벳 로프', 'Velvet Rope')

pot = canvas(16, 16, '#c99a2e', 255)
for y in range(16):
    for x in range(16):
        pot.putpixel((x, y), hexc('#e9b949') if (y % 5) else hexc('#c99a2e'))
block('palm_pot', pot)
trunk = canvas(16, 16, '#8a5a2b', 255)
for y in range(16):
    for x in range(16):
        trunk.putpixel((x, y), hexc('#8a5a2b') if (y + x // 2) % 3 else hexc('#6b4320'))
block('palm_trunk', trunk)
leaf = canvas(16, 16, '#2f7a3b', 255)
for y in range(16):
    for x in range(16):
        leaf.putpixel((x, y), hexc('#3a9a48') if (x * 3 + y) % 5 else hexc('#2a6e34'))
block('palm_leaf', leaf)
model('potted_palm', {'pot': T('palm_pot'), 'trunk': T('palm_trunk'), 'leaf': T('palm_leaf')}, [
    el([4, 0, 4], [12, 6, 12], 'pot'), el([7, 6, 7], [9, 14, 9], 'trunk'),
    el([5, 13, 5], [11, 16, 11], 'leaf'),
    el([0, 13, 7], [16, 14, 9], 'leaf', shape=False), el([7, 13, 0], [9, 14, 16], 'leaf', shape=False),
    el([1, 12, 7], [3, 13, 9], 'leaf', shape=False), el([13, 12, 7], [15, 13, 9], 'leaf', shape=False),
    el([7, 12, 1], [9, 13, 3], 'leaf', shape=False), el([7, 12, 13], [9, 13, 15], 'leaf', shape=False)])
facing_state('potted_palm', 'potted_palm')
NEW_BLOCKS['potted_palm'] = ('야자수 화분', 'Potted Palm')

cam = canvas(16, 16, '#e8ebee', 255)
rect(cam, 5, 5, 10, 10, '#1b1b1f'); rect(cam, 6, 6, 9, 9, '#2b2f33'); px(cam, 7, 7, '#8fd3ff'); px(cam, 12, 4, '#ff3b3b')
block('camera_front', cam)
block('camera_body', solid('#e8ebee'))
model('security_camera', {'front': T('camera_front'), 'side': T('camera_body'), 'arm': T('slot_machine_bottom')}, [
    el([6, 15, 6], [10, 16, 10], 'arm'), el([7.5, 12, 7.5], [8.5, 15, 8.5], 'arm'),
    el([5, 9, 4], [11, 12, 12], 'side', front='front', full=FT)])
facing_state('security_camera', 'security_camera')
NEW_BLOCKS['security_camera'] = ('보안 카메라', 'Security Camera')

for nm, base, rim in (('stack_red', '#c8243a', '#f2f2f2'), ('stack_black', '#22262a', '#e9b949'), ('stack_green', '#2e8b45', '#f2f2f2'),
                      ('stack_gold', '#e9b949', '#fff5cc')):
    im = canvas(16, 16, base, 255)
    for y in range(16):
        for x in range(16):
            c = hexc(base)
            if y % 2 == 0 and x % 4 in (1, 2):
                c = hexc(rim)
            if y % 2 == 1 and x % 4 == 0:
                c = shade(hexc(base), 0.8)
            im.putpixel((x, y), c)
    block(nm, im)
model('chip_stack', {'r': T('stack_red'), 'k': T('stack_black'), 'g': T('stack_green'), 'y': T('stack_gold')}, [
    el([2, 0, 2], [6, 6, 6], 'r'), el([7, 0, 3], [11, 9, 7], 'k'), el([3, 0, 9], [7, 4, 13], 'g'), el([10, 0, 9], [14, 7, 13], 'y'),
    el([8, 0, 10], [9.5, 2, 11.5], 'r', shape=False)])
facing_state('chip_stack', 'chip_stack')
NEW_BLOCKS['chip_stack'] = ('칩 더미', 'Chip Stack')

glass = canvas(16, 16, '#dff3ff', 255)
for y in range(16):
    for x in range(16):
        glass.putpixel((x, y), hexc('#dff3ff') if (x + y) % 4 else hexc('#ffffff'))
block('glass_light', glass)
model('cocktail_table', {'gold': GOLD, 'top': T('marble'), 'glass': T('glass_light'), 'drink': T('velvet_red')}, [
    el([4, 0, 4], [12, 1, 12], 'gold'), el([7, 1, 7], [9, 14, 9], 'gold'), el([1, 14, 1], [15, 15, 15], 'top'),
    el([9, 15, 5], [11, 18, 7], 'glass', shape=False), el([9.3, 15.5, 5.3], [10.7, 17, 6.7], 'drink', shape=False)])
facing_state('cocktail_table', 'cocktail_table')
NEW_BLOCKS['cocktail_table'] = ('칵테일 테이블', 'Cocktail Table')

pk = canvas(16, 16, '#141414', 255)
for y in range(16):
    for x in range(16):
        pk.putpixel((x, y), hexc('#141414') if (x + y * 2) % 9 else hexc('#262626'))
block('piano_black', pk)
keys = canvas(16, 16, '#fbf7ef', 255)
for x in range(16):
    px(keys, x, 15, '#8a9199')
    if x % 2 == 1:
        rect(keys, x, 0, x, 9, '#1b1b1f')
    if x % 7 == 3:
        rect(keys, x, 0, x, 15, '#8a9199')
block('piano_keys', keys)
model('grand_piano', {'b': T('piano_black'), 'k': T('piano_keys'), 'gold': GOLD}, [
    el([1, 0, 3], [3, 7, 5], 'b'), el([13, 0, 3], [15, 7, 5], 'b'), el([7, 0, 13], [9, 7, 15], 'b'),
    el([0, 7, 2], [16, 11, 16], 'b'),
    el([1, 9, 0], [15, 10, 2], 'b', up='k', full=('up',)),
    el([0, 11, 3], [16, 12, 16], 'b'), el([3, 12, 13], [13, 16, 14], 'b', shape=False),
    el([6, 10, 2], [10, 12, 2.5], 'gold', shape=False)])
facing_state('grand_piano', 'grand_piano')
NEW_BLOCKS['grand_piano'] = ('그랜드 피아노', 'Grand Piano')

sl = canvas(16, 16, '#fff7c2', 255)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        sl.putpixel((x, y), hexc('#ffffff') if d < 3 else (hexc('#fff1a8') if d < 6 else hexc('#2b2f33')))
block('stage_light_lens', sl)
model('stage_light', {'lens': T('stage_light_lens'), 'body': T('slot_machine_bottom'), 'gold': GOLD}, [
    el([5, 0, 5], [11, 1, 11], 'body'), el([7.5, 1, 7.5], [8.5, 8, 8.5], 'body'),
    el([4, 8, 3], [12, 14, 12], 'body', front='lens', full=FT), el([3.5, 8, 2.5], [12.5, 8.5, 3], 'gold', shape=False)])
facing_state('stage_light', 'stage_light')
NEW_BLOCKS['stage_light'] = ('무대 조명', 'Stage Light')

ch = canvas(16, 16, '#f6e7a8', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#f6e7a8') if (x + y) % 3 else hexc('#fff8d8')
        if y % 4 == 0:
            c = hexc('#e9d07a')
        ch.putpixel((x, y), c)
block('champagne_glass', ch)
model('champagne_tower', {'g': T('champagne_glass'), 'gold': GOLD}, [
    el([1, 0, 1], [15, 1, 15], 'gold'),
    el([2, 1, 2], [14, 5, 14], 'g'), el([4, 5, 4], [12, 9, 12], 'g'), el([6, 9, 6], [10, 13, 10], 'g'), el([7, 13, 7], [9, 16, 9], 'g')])
facing_state('champagne_tower', 'champagne_tower')
NEW_BLOCKS['champagne_tower'] = ('샴페인 타워', 'Champagne Tower')

bd = canvas(16, 16, '#1b1b22', 255)
for y in range(16):
    for x in range(16):
        c = hexc('#1b1b22') if (x + y) % 4 else hexc('#3a3a4a')
        if (x - y) % 7 == 0:
            c = hexc('#b9c6ff')
        bd.putpixel((x, y), c)
block('black_diamond', bd)
model('black_diamond_trophy', {'gold': GOLD, 'd': T('black_diamond'), 'base': T('piano_black')}, [
    el([3, 0, 3], [13, 3, 13], 'base'), el([5, 3, 5], [11, 4, 11], 'gold'), el([7, 4, 7], [9, 8, 9], 'gold'),
    el([5, 8, 5], [11, 10, 11], 'gold'), el([5.5, 10, 5.5], [10.5, 14, 10.5], 'd'), el([6.5, 14, 6.5], [9.5, 16, 9.5], 'd')])
facing_state('black_diamond_trophy', 'black_diamond_trophy')
NEW_BLOCKS['black_diamond_trophy'] = ('블랙 다이아몬드 트로피', 'Black Diamond Trophy')

for b in ('velvet_rope', 'potted_palm', 'security_camera', 'chip_stack', 'cocktail_table', 'grand_piano', 'stage_light', 'champagne_tower',
          'black_diamond_trophy'):
    NEW_ITEMS[b] = b

# ───────── 음료 아이템 (16×16) ─────────
def can_item(body, band, top='#c9ced4'):
    im = canvas(16, 16)
    rect(im, 5, 3, 10, 13, body)
    rect(im, 5, 2, 10, 2, top); rect(im, 6, 1, 9, 1, top); rect(im, 5, 14, 10, 14, top)
    rect(im, 5, 7, 10, 9, band)
    rect(im, 6, 4, 6, 12, '#ffffff' if body != '#ffffff' else '#dff3ff')
    return im


def glass_item(liquid, kind='tumbler', garnish=None, foam=None):
    im = canvas(16, 16)
    if kind == 'tumbler':
        rect(im, 4, 5, 11, 14, '#dff3ff'); rect(im, 5, 7, 10, 13, liquid)
        rect(im, 4, 14, 11, 14, '#c9ced4')
    elif kind == 'martini':
        for i in range(5):
            rect(im, 3 + i, 3 + i, 12 - i, 3 + i, '#dff3ff')
        for i in range(4):
            rect(im, 4 + i, 3 + i, 11 - i, 3 + i, liquid)
        rect(im, 7, 8, 8, 12, '#dff3ff'); rect(im, 5, 13, 10, 13, '#c9ced4')
    elif kind == 'flute':
        rect(im, 6, 1, 9, 9, '#dff3ff'); rect(im, 7, 2, 8, 8, liquid)
        rect(im, 7, 10, 8, 12, '#dff3ff'); rect(im, 5, 13, 10, 13, '#c9ced4')
        for (x, y) in ((7, 3), (8, 5), (7, 7)):
            px(im, x, y, '#ffffff')
    elif kind == 'highball':
        rect(im, 5, 2, 10, 14, '#dff3ff'); rect(im, 6, 4, 9, 13, liquid)
    elif kind == 'cup':
        rect(im, 3, 7, 11, 13, '#fbf7ef'); rect(im, 4, 7, 10, 8, liquid)
        rect(im, 12, 8, 13, 11, '#fbf7ef'); rect(im, 2, 14, 13, 14, '#d8d1c3')
        if foam:
            rect(im, 5, 7, 9, 7, foam)
        for (x, y) in ((6, 4), (7, 3), (8, 5)):
            px(im, x, y, '#e8ebee')
    if garnish == 'mint':
        px(im, 9, 3, '#4fd08a'); px(im, 10, 2, '#4fd08a'); px(im, 10, 4, '#2f7a3b')
    elif garnish == 'orange':
        rect(im, 10, 2, 12, 4, '#f08a24'); px(im, 11, 3, '#ffd1a0')
    elif garnish == 'cherry':
        px(im, 10, 2, '#c8243a'); px(im, 11, 1, '#2f7a3b')
    elif garnish == 'ice':
        rect(im, 6, 8, 7, 9, '#ffffff'); rect(im, 8, 10, 9, 11, '#ffffff')
    elif garnish == 'diamond':
        for (x, y) in ((7, 0), (6, 1), (7, 1), (8, 1), (7, 2)):
            px(im, x, y, '#b9c6ff')
        px(im, 7, 1, '#ffffff')
    return im


def bottle_item(liquid, cap):
    im = canvas(16, 16)
    rect(im, 6, 1, 9, 2, cap); rect(im, 7, 3, 8, 4, '#dff3ff'); rect(im, 5, 5, 10, 14, '#dff3ff'); rect(im, 6, 6, 9, 13, liquid)
    rect(im, 5, 9, 10, 10, '#3a8fd8')
    return im


DRINK_IMG = {
    'cobble_cola': can_item('#c8243a', '#fbf7ef'),
    'energy_drink': can_item('#1b1b1f', '#46e07a'),
    'orange_juice': glass_item('#f08a24', 'highball', 'orange'),
    'bottled_water': bottle_item('#bfe8ff', '#3a8fd8'),
    'americano': glass_item('#3a2410', 'cup'),
    'cafe_latte': glass_item('#b07a4a', 'cup', foam='#fbf7ef'),
    'lucky_seven': glass_item('#e0405a', 'martini', 'cherry'),
    'mojito': glass_item('#bff0c8', 'highball', 'mint'),
    'blue_lagoon': glass_item('#2f8fe8', 'martini', 'orange'),
    'tequila_sunrise': glass_item('#f0a02a', 'highball', 'orange'),
    'whisky': glass_item('#c9781e', 'tumbler', 'ice'),
    'champagne': glass_item('#f2d36b', 'flute'),
    'black_diamond_cocktail': glass_item('#1b1b22', 'martini', 'diamond'),
}
lv = DRINK_IMG['lucky_seven']
px(lv, 7, 4, '#fff1a8'); px(lv, 8, 4, '#fff1a8'); px(lv, 8, 5, '#fff1a8')
ts = DRINK_IMG['tequila_sunrise']
rect(ts, 6, 10, 9, 13, '#d8402a')
for i, (nm, im) in enumerate(DRINK_IMG.items()):
    png(nm, im)

DRINK_NAMES = {'cobble_cola': ('코블 콜라', 'Cobble Cola'), 'energy_drink': ('에너지 드링크', 'Energy Drink'),
               'orange_juice': ('오렌지 주스', 'Orange Juice'), 'bottled_water': ('생수', 'Bottled Water'),
               'americano': ('아메리카노', 'Americano'), 'cafe_latte': ('카페 라테', 'Caffe Latte'),
               'lucky_seven': ('럭키 세븐 칵테일', 'Lucky Seven Cocktail'), 'mojito': ('모히토', 'Mojito'),
               'blue_lagoon': ('블루 라군', 'Blue Lagoon'), 'tequila_sunrise': ('데킬라 선라이즈', 'Tequila Sunrise'),
               'whisky': ('위스키 온더록', 'Whisky on the Rocks'), 'champagne': ('샴페인', 'Champagne'),
               'black_diamond_cocktail': ('블랙 다이아 칵테일', 'Black Diamond Cocktail')}
ROSE_ITEMS = ['rose_idle', 'rose_happy', 'rose_deal', 'rose_smug', 'rose_sulk', 'rose_shock']

# ───────── 사람 스킨 (모자 겹 포함) ─────────
def skin2(paint):
    im = skin(paint)

    def boxp(part, u, v, bw, bh, bd):
        faces = {'top': (u + bd, v, bw, bd), 'bottom': (u + bd + bw, v, bw, bd), 'right': (u, v + bd, bd, bh),
                 'front': (u + bd, v + bd, bw, bh), 'left': (u + bd + bw, v + bd, bd, bh), 'back': (u + 2 * bd + bw, v + bd, bw, bh)}
        for face, (x0, y0, fw, fh) in faces.items():
            for yy in range(fh):
                for xx in range(fw):
                    c = paint(part, face, xx, yy, fw, fh)
                    if c:
                        im.putpixel((x0 + xx, y0 + yy), hexc(c))

    boxp('hat', 32, 0, 8, 8, 8)
    return im


ROSE_SKIN, ROSE_SKIN_D = '#f3dccb', '#e2c4ae'
HAIR, HAIR_D, HAIR_L = '#7a1a2e', '#5a1020', '#9a2a40'


def rose_paint(part, face, x, y, fw, fh):
    if part == 'head':
        if face == 'top':
            return HAIR if (x + y) % 3 else HAIR_D
        if face == 'bottom':
            return ROSE_SKIN_D
        if face == 'back':
            return HAIR if (x + y) % 4 else HAIR_D
        if face in ('left', 'right'):
            return HAIR if y < 6 or x > (2 if face == 'right' else 0) else ROSE_SKIN
        if face == 'front':
            if y < 2:
                return HAIR if (x + y) % 3 else HAIR_L
            if y == 2 and (x < 3 or x > 5):
                return HAIR
            if x == 0 or (x == 7 and y < 7):
                return HAIR
            if y == 3 and x in (1, 2, 5, 6):
                return '#2a1820'
            if y == 4 and x in (2, 5):
                return '#0b0b10'
            if y == 4 and x in (1, 6):
                return '#ffffff'
            if y == 6 and x in (3, 4):
                return '#b3122e'
            return ROSE_SKIN
    if part == 'hat':
        # 머리를 크게 감싸는 와인빛 긴 웨이브 머리 + 카드 머리 장식 (얼굴 앞은 비운다)
        if face == 'front':
            if y < 2:
                return HAIR if (x + y) % 2 else HAIR_L
            if x == 7 and y < 8:
                return HAIR_D if y % 2 else HAIR
            if x == 0 and y < 8:
                return HAIR
            if y == 1 and x in (5, 6):
                return '#fbf7ef'
            if y == 0 and x == 6:
                return '#c8243a'
            return None
        if face == 'top':
            return HAIR if (x * 3 + y) % 4 else HAIR_L
        if face == 'bottom':
            return None
        if face == 'right':
            return HAIR if (x + y) % 3 else HAIR_D
        if face == 'left':
            return HAIR if (x + y) % 3 else HAIR_D
        if face == 'back':
            return HAIR if (x + y * 2) % 5 else HAIR_D
    if part == 'body':
        if face in ('front', 'back'):
            if y < 2:
                if face == 'front':
                    return ROSE_SKIN if 2 <= x <= 5 else '#141016'
                return HAIR if 1 <= x <= 6 else ROSE_SKIN
            if face == 'front' and y == 2 and 2 <= x <= 5:
                return '#e9b949'
            if face == 'back' and y < 6 and 1 <= x <= 6:
                return HAIR if (x + y) % 3 else HAIR_D
            if y == 7:
                return '#e9b949' if face == 'front' and x in (3, 4) else '#2a2030'
            return '#141016' if (x + y) % 5 else '#221a28'
        if face == 'top':
            return '#141016'
        return '#141016'
    if part in ('rarm', 'larm'):
        if y < 1:
            return ROSE_SKIN
        if y == 7 and face != 'top':
            return '#e9b949'
        if y >= fh - 3:
            return ROSE_SKIN
        return ROSE_SKIN if face != 'bottom' else ROSE_SKIN_D
    if part in ('rleg', 'lleg'):
        if y >= fh - 2:
            return '#0b0b10'
        if face == 'front' and part == 'rleg' and y > 5 and x == 3:
            return '#2a2030'
        if y < 5:
            return '#141016'
        return '#1b1620' if (x + y) % 2 else '#2a2030'
    return None


png('rose', skin2(rose_paint), 'entity')


def person(top, bottom, shirt_front=None, hair='#3a2a20', skin_c='#c99a76', mask=None, hat=None):
    def paint(part, face, x, y, fw, fh):
        if part == 'head':
            if face == 'top':
                return hat or hair
            if face == 'bottom':
                return shade(hexc(skin_c), 0.9)[:3] and '#b0835f'
            if hat and y < 2:
                return hat
            if y < 2 or (face == 'back' and y < 6):
                return hair
            if face == 'front':
                if mask and 2 <= y <= 4:
                    return mask if not (y == 3 and x in (2, 5)) else '#ffffff'
                if y == 3 and x in (2, 5):
                    return '#1b1410'
                if y == 6 and 3 <= x <= 4:
                    return '#8a4a3a'
            return skin_c
        if part == 'body':
            if face == 'front' and shirt_front and 3 <= x <= 4 and y < 9:
                return shirt_front
            return top if (x + y) % 6 else shade(hexc(top), 0.85)[:3] and top
        if part in ('rarm', 'larm'):
            if y >= fh - 3:
                return skin_c
            return top
        if part in ('rleg', 'lleg'):
            if y >= fh - 2:
                return '#1b1b1f'
            return bottom
        return None
    return skin(paint)


png('guest', person('#2a4a8a', '#2b2f33', '#fbf7ef', '#4a2a18'), 'entity')
png('robber', person('#1b1b1f', '#2b2f33', None, '#1b1b1f', mask='#111114'), 'entity')
png('runner', person('#c9a24a', '#5a4a3a', '#8a2a2a', '#6b4320', hat='#3a3a3a'), 'entity')

# ───────── 슬롯 · 룰렛 · 빅 휠: 평소엔 멈춘 그림, 돌 때만 움직이는 그림 ─────────
def still_texture(tex_name):
    """움직이는 띠 텍스처의 첫 장면만 잘라 _still 텍스처를 만든다"""
    p = os.path.join(A, 'textures', 'block', tex_name + '.png')
    im = Image.open(p)
    block(tex_name + '_still', im.crop((0, 0, 16, 16)))


def still_model(model_name):
    """모델 사본: 움직이는 텍스처를 _still 로 바꿔서"""
    p = os.path.join(A, 'models', 'block', model_name + '.json')
    with open(p, encoding='utf-8') as fh:
        m = json.load(fh)
    changed = False
    for k, v in list(m.get('textures', {}).items()):
        tn = v.split(':block/')[-1]
        if os.path.exists(os.path.join(A, 'textures', 'block', tn + '.png.mcmeta')):
            still_texture(tn)
            m['textures'][k] = f'{NS}:block/{tn}_still'
            changed = True
    w(os.path.join(A, 'models', 'block', model_name + '_still.json'), m)
    return changed


def add_spin(name):
    p = os.path.join(A, 'blockstates', name + '.json')
    with open(p, encoding='utf-8') as fh:
        st = json.load(fh)
    out = {}
    for key, var in st['variants'].items():
        mname = var['model'].split(':block/')[-1]
        if mname.endswith('_still'):
            mname = mname[:-6]
        on = dict(var)
        on['model'] = f'{NS}:block/{mname}'
        off = dict(var)
        if still_model(mname):
            off['model'] = f'{NS}:block/{mname}_still'
        else:
            os.remove(os.path.join(A, 'models', 'block', mname + '_still.json'))
            off['model'] = f'{NS}:block/{mname}'
        out[key + ',spin=true'] = on
        out[key + ',spin=false'] = off
    w(p, {'variants': out})


for n in ('slot_machine', 'roulette_table', 'big_wheel'):
    add_spin(n)

write_shapes()

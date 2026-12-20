"""0.7.0 리소스: 게임 · 장식 블록을 한 칸 정육면체 대신 실제 모양(요소 모델)으로.
모델의 앞면은 북쪽(z=0) — 블록 상태가 방향대로 돌린다. 같은 상자 목록으로 고르기/충돌 모양 표(block/ShapeData.java)도 만든다.
gen_assets.py 안에서 exec 로 불린다."""

SHAPES = {}
GOLD = f'{NS}:block/gold_metal'


def T(name):
    return f'{NS}:block/{name}'


def el(fr, to, tex, front=None, up=None, down=None, full=(), shape=True):
    """상자 하나. tex = 옆면 텍스처 키, front/up/down = 앞(북)·위·아래 키. full 에 든 면은 텍스처 전체를 늘여 붙인다."""
    faces = {}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        k = tex
        if f == 'north' and front:
            k = front
        if f == 'up' and up:
            k = up
        if f == 'down' and down:
            k = down
        face = {'texture': '#' + k}
        if f in full:
            face['uv'] = [0, 0, 16, 16]
        faces[f] = face
    e = {'from': list(fr), 'to': list(to), 'faces': faces}
    e['_shape'] = shape
    return e


def model(name, textures, elements, part=0, shape_key=None):
    t = dict(textures)
    t.setdefault('particle', list(textures.values())[0])
    out = []
    boxes = []
    for e in elements:
        s = e.pop('_shape')
        out.append(e)
        if s:
            boxes.append([max(0, min(16, v)) for v in e['from'] + e['to']])
    w(os.path.join(A, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/block', 'textures': t, 'elements': out})
    SHAPES.setdefault(shape_key or name, {})[part] = boxes


FT = ('north',)
# ── 환전소: 카운터 + 금빛 창구 틀 ──
tx = {'front': T('exchange_counter_front'), 'side': T('exchange_counter_side'), 'top': T('exchange_counter_top'), 'gold': GOLD}
model('exchange_counter', tx, [
    el([0, 0, 2], [16, 11, 16], 'side', front='front', up='top', full=FT),
    el([0, 11, 0], [16, 12, 16], 'top'),
    el([0, 12, 8], [1.5, 16, 9.5], 'gold'), el([14.5, 12, 8], [16, 16, 9.5], 'gold'), el([0, 15, 8], [16, 16, 9.5], 'gold', shape=False)])

# ── 은행 창구 (2×1): 본체(left)의 짝은 서쪽(x=0) → 바깥 기둥은 동쪽 ──
for nm, part, post in (('bank_counter_left', 0, [14.5, 16]), ('bank_counter_right', 1, [0, 1.5])):
    tx = {'front': T('bank_counter_front_left' if part == 0 else 'bank_counter_front_right'), 'side': T('bank_counter_side'), 'top': T('bank_counter_top'), 'gold': GOLD}
    model(nm, tx, [
        el([0, 0, 2], [16, 11, 16], 'side', front='front', up='top', full=FT),
        el([0, 11, 0], [16, 12, 16], 'top'),
        el([post[0], 12, 8], [post[1], 16, 9.5], 'gold'), el([0, 15, 8], [16, 16, 9.5], 'gold', shape=False)], part, 'bank_counter')

# ── 세탁소: 카운터 + 위에 돈 자루 ──
tx = {'front': T('laundry_counter_front'), 'side': T('laundry_counter_side'), 'gold': GOLD}
model('laundry_counter', tx, [
    el([0, 0, 3], [16, 12, 16], 'side', front='front', full=FT),
    el([0, 12, 2], [16, 13, 16], 'side'),
    el([10, 13, 7], [14, 16, 11], 'gold'), el([11, 16, 8], [13, 16.5, 10], 'gold', shape=False)])

# ── 사채 책상: 책상판 + 앞판 + 다리 + 돈다발 + 스탠드 ──
tx = {'front': T('loan_shark_desk_front'), 'side': T('loan_shark_desk_side'), 'top': T('loan_shark_desk_top'), 'gold': GOLD}
model('loan_shark_desk', tx, [
    el([0, 11, 1], [16, 13, 15], 'side', up='top', full=('up',)),
    el([1, 0, 2], [15, 11, 3], 'side', front='front', full=FT),
    el([1, 0, 12], [3, 11, 14], 'side'), el([13, 0, 12], [15, 11, 14], 'side'),
    el([3, 13, 5], [7, 14.5, 8], 'top'), el([3.5, 14.5, 5.5], [6.5, 15.5, 7.5], 'top', shape=False),
    el([12, 13, 10], [13, 15, 11], 'gold', shape=False), el([10.5, 15, 8.5], [14.5, 16, 12.5], 'gold', shape=False)])

# ── 암시장: 무기 상자 + 기둥 4개 + 차양 ──
tx = {'front': T('black_market_front'), 'side': T('black_market_side')}
model('black_market', tx, [
    el([1, 0, 2], [15, 10, 15], 'side', front='front', full=FT),
    el([0, 10, 0], [1.5, 15, 1.5], 'side'), el([14.5, 10, 0], [16, 15, 1.5], 'side'),
    el([0, 10, 14.5], [1.5, 15, 16], 'side'), el([14.5, 10, 14.5], [16, 15, 16], 'side'),
    el([-0.5, 15, -0.5], [16.5, 16, 16.5], 'side')])

# ── 슬롯머신 (1×2 세로): 받침 + 몸통 / 위 화면 + 간판 + 옆 레버 ──
txl = {'front': T('slot_machine_front_lower'), 'side': T('slot_machine_side_lower'), 'bottom': T('slot_machine_bottom'), 'gold': GOLD}
model('slot_machine_lower', txl, [
    el([0, 0, 1], [16, 2, 16], 'bottom'),
    el([1, 2, 2], [15, 16, 16], 'side', front='front', full=FT),
    el([0.5, 9, 0.5], [15.5, 10, 2], 'gold')], 0, 'slot_machine')
txu = {'front': T('slot_machine_front_upper'), 'side': T('slot_machine_side_upper'), 'top': T('slot_machine_top'), 'gold': GOLD}
model('slot_machine_upper', txu, [
    el([1, 0, 3], [15, 13, 16], 'side', front='front', full=FT),
    el([0.5, 13, 1], [15.5, 16, 16], 'side', up='top'),
    el([15, 2, 8], [16, 10, 9], 'gold', shape=False), el([15, 10, 7.5], [16.5, 12, 9.5], 'gold', shape=False)], 1, 'slot_machine')

# ── 작은 슬롯머신 장식 ──
tx = {'front': T('mini_slot_front'), 'side': T('mini_slot_side'), 'gold': GOLD}
model('mini_slot', tx, [
    el([4, 0, 6], [12, 10, 13], 'side', front='front', full=FT),
    el([3.5, 10, 5.5], [12.5, 11, 13.5], 'gold'), el([12, 4, 9], [13, 8, 10], 'gold', shape=False)])

# ── ATM (1×2 세로): 몸통 / 화면 + 위 차양 ──
txl = {'front': T('atm_front_lower'), 'side': T('atm_side_lower'), 'bottom': T('atm_bottom')}
model('atm_lower', txl, [el([1, 0, 3], [15, 16, 16], 'side', front='front', down='bottom', full=FT)], 0, 'atm')
txu = {'front': T('atm_front_upper'), 'side': T('atm_side_upper'), 'top': T('atm_top')}
model('atm_upper', txu, [
    el([1, 0, 3], [15, 13, 16], 'side', front='front', full=FT),
    el([1, 13, 1], [15, 15, 16], 'side', up='top')], 1, 'atm')

# ── 경품 진열대 (2×1): 진열장 + 위판 + 받침 ──
for nm, part in (('prize_shelf_left', 0), ('prize_shelf_right', 1)):
    tx = {'front': T('prize_shelf_front_left' if part == 0 else 'prize_shelf_front_right'), 'side': T('prize_shelf_side'), 'top': T('prize_shelf_top')}
    model(nm, tx, [
        el([0, 0, 3], [16, 2, 16], 'side'),
        el([0, 2, 5], [16, 14, 16], 'side', front='front', full=FT),
        el([0, 14, 4], [16, 15, 16], 'top')], part, 'prize_shelf')

# ── 테이블 (카드 · 주사위, 2×1): 상판 + 바깥 다리 2개 ──
for name in ('card_table', 'dice_table'):
    for q, lx in ((0, [12.5, 15]), (1, [1, 3.5])):
        tx = {'top': T(f'{name}_top_{q}'), 'side': T(f'{name}_side'), 'bottom': T('roulette_table_bottom')}
        model(f'{name}_{q}', tx, [
            el([0, 10, 0], [16, 14, 16], 'side', up='top', down='bottom', full=('up',)),
            el([lx[0], 0, 1.5], [lx[1], 10, 4], 'side'), el([lx[0], 0, 12], [lx[1], 10, 14.5], 'side')], q, name)

# ── 룰렛 (2×2): 상판 + 바깥 모서리 다리. 0: 동·북, 1: 서·북, 2: 동·남, 3: 서·남 ──
LEG = {0: ([12, 0, 1], [15, 10, 4]), 1: ([1, 0, 1], [4, 10, 4]), 2: ([12, 0, 12], [15, 10, 15]), 3: ([1, 0, 12], [4, 10, 15])}
for q in range(4):
    tx = {'top': T(f'roulette_table_top_{q}'), 'side': T('roulette_table_side'), 'bottom': T('roulette_table_bottom')}
    model(f'roulette_table_{q}', tx, [
        el([0, 10, 0], [16, 14, 16], 'side', up='top', down='bottom', full=('up',)),
        el(LEG[q][0], LEG[q][1], 'side')], q, 'roulette_table')

# ── 동전 결투대: 받침 + 기둥 + 판 + 세워 둔 금화 ──
tx = {'front': T('coin_duel_front'), 'side': T('coin_duel_side'), 'top': T('coin_duel_top'), 'gold': GOLD}
model('coin_duel', tx, [
    el([3, 0, 3], [13, 2, 13], 'side'),
    el([5, 2, 5], [11, 10, 11], 'side', front='front', full=FT),
    el([2, 10, 2], [14, 12, 14], 'side', up='top', full=('up',)),
    el([6, 12, 7.5], [10, 16, 8.5], 'gold', shape=False)])

# ── 크래시 발사대: 넓은 받침 + 발사 탑 + 발사판(불꽃 애니메이션) ──
tx = {'front': T('crash_launcher_front'), 'side': T('crash_launcher_side'), 'top': T('crash_launcher_top'), 'gold': GOLD}
model('crash_launcher', tx, [
    el([0, 0, 0], [16, 3, 16], 'side', up='side'),
    el([3, 3, 3], [13, 10, 13], 'side', front='front', full=FT),
    el([1, 10, 1], [15, 11, 15], 'side', up='top', full=('up',)),
    el([1, 3, 1], [2, 10, 2], 'gold', shape=False), el([14, 3, 1], [15, 10, 2], 'gold', shape=False),
    el([1, 3, 14], [2, 10, 15], 'gold', shape=False), el([14, 3, 14], [15, 10, 15], 'gold', shape=False)])

# ── 레이스 출발대: 받침 + 기둥 2개 + 위 간판 + 문 ──
tx = {'front': T('race_gate_front'), 'side': T('race_gate_side'), 'top': T('race_gate_top')}
model('race_gate', tx, [
    el([0, 0, 4], [16, 2, 12], 'side', up='top'),
    el([0, 2, 6], [2, 12, 10], 'side'), el([14, 2, 6], [16, 12, 10], 'side'),
    el([0, 12, 6], [16, 16, 10], 'side', front='front', full=FT),
    el([2, 2, 7.5], [14, 9, 8.5], 'top', shape=False)])

# ── 투기장 매표소: 부스 + 지붕 ──
tx = {'front': T('arena_cage_front'), 'side': T('arena_cage_side'), 'top': T('arena_cage_top')}
model('arena_cage', tx, [
    el([1, 0, 3], [15, 12, 16], 'side', front='front', full=FT),
    el([0, 12, 1], [16, 14, 16], 'side', up='top', full=('up',)),
    el([5, 14, 6], [11, 16, 12], 'top')])

# ── 복권 판매기: 키오스크 + 머리 ──
tx = {'front': T('lotto_machine_front'), 'side': T('lotto_machine_side'), 'top': T('lotto_machine_top')}
model('lotto_machine', tx, [
    el([2, 0, 4], [14, 2, 15], 'side'),
    el([3, 2, 5], [13, 14, 15], 'side', front='front', full=FT),
    el([2, 14, 4], [14, 16, 15], 'side', up='top')])

# ── 뽑기 머신: 받침(앞면 아래쪽) + 유리 구슬(앞면 위쪽) + 뚜껑 ──
gx = {'front': T('gacha_machine_front'), 'side': T('gacha_machine_side'), 'top': T('gacha_machine_top'), 'gold': GOLD}
lower = el([3, 0, 3], [13, 7, 13], 'side', front='front')
lower['faces']['north']['uv'] = [0, 9, 16, 16]
globe = el([3.5, 7, 3.5], [12.5, 15, 12.5], 'front', up='top')
for f in ('north', 'south', 'east', 'west'):
    globe['faces'][f]['uv'] = [0, 0, 16, 9]
model('gacha_machine', gx, [lower, globe, el([6, 15, 6], [10, 16, 10], 'gold')])

# ── 네온 간판 · 잭팟 전광판: 벽에 거는 얇은 판 (뒤 z=16 이 벽) ──
tx = {'front': T('neon_sign_front'), 'side': T('neon_sign_side')}
model('neon_sign', tx, [el([0, 2, 13], [16, 14, 16], 'side', front='front', full=FT)])
tx = {'front': T('jackpot_board_front'), 'side': T('jackpot_board_side')}
model('jackpot_board', tx, [el([0, 1, 12], [16, 15, 16], 'side', front='front', full=FT)])

# ── 기존 요소 모델 (그대로) 의 모양도 표에 넣는다 ──
SHAPES['gold_stool'] = {0: [[3, 0, 3, 13, 11, 13]]}
SHAPES['chandelier'] = {0: [[2, 4, 2, 14, 16, 14]]}
SHAPES['rabbit_statue'] = {0: [[3, 0, 3, 13, 16, 13]]}


def write_shapes():
    lines = []
    for key in sorted(SHAPES):
        parts = SHAPES[key]
        arr = ', '.join('{' + ', '.join('{' + ', '.join('%gD' % v for v in b) + '}' for b in parts.get(p, [])) + '}' for p in range(max(parts) + 1))
        lines.append(f'        m.put("{key}", new double[][][]{{{arr}}});')
    JAVA = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'java', 'com', 'snolred', 'cobblecasino', 'block', 'ShapeData.java')
    with open(JAVA, 'w', encoding='utf-8') as fh:
        fh.write('''package com.snolred.cobblecasino.block;

    import java.util.HashMap;
    import java.util.Map;

    /** tools/phase5_assets.py 가 만든 표: 블록 이름 → 부분 → 상자들 (북쪽을 보는 모델 좌표, 픽셀). 직접 고치지 말 것. */
    final class ShapeData {
        private ShapeData() {}

        static final Map<String, double[][][]> BOXES = build();

        private static Map<String, double[][][]> build() {
            Map<String, double[][][]> m = new HashMap<>();
    ''' + '\n'.join(lines) + '''
            return m;
        }
    }
    ''')


write_shapes()

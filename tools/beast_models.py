"""몹 투기장 전용 몹 10종: 상자 모델 + 64x64 픽셀 텍스처.
돌리면 textures/entity/beast/<id>.png 와 client/BeastModels.java 가 새로 만들어진다.
  python3 tools/beast_models.py
모델 좌표: 마크 엔티티 모델 공간 (y 아래, 땅 = 24, 얼굴은 -z 쪽).
부위 이름으로 움직임이 정해진다 (client/BeastModel.java): body 숨쉬기, head 두리번, leg* 걸음,
wing* 날갯짓, tail* 흔들기, spin* 돌기, jaw 입 벌리기, arm* 흔들기, float 떠다니기.
"""
import math, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEXDIR = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'cobblecasino', 'textures', 'entity', 'beast')
JAVA = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'snolred', 'cobblecasino', 'client', 'BeastModels.java')
T = 64


def hexc(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


def sh(c, k):
    return tuple(max(0, min(255, int(c[i] * k))) for i in range(3)) + (255,)


# ── 칠하기 도우미: 면 이름(f) · 면 안 좌표(x, y) · 면 크기(w, h) → 색
def solid(c, top=1.12, bottom=0.78, side=0.92):
    c = hexc(c) if isinstance(c, str) else c
    def p(f, x, y, w, h):
        k = {'top': top, 'bottom': bottom, 'front': 1.0, 'back': 0.9}.get(f, side)
        n = ((x * 7 + y * 13) % 5 - 2) * 0.015
        return sh(c, k + n)
    return p


def faced(base, front_fn):
    """앞면만 그림, 나머지는 base"""
    def p(f, x, y, w, h):
        if f == 'front':
            r = front_fn(x, y, w, h)
            if r is not None:
                return r
        return base(f, x, y, w, h)
    return p


def eyes_fn(eye='#111111', glint='#ffffff', row=1, gap=None, size=2, mouth=None):
    E, G = hexc(eye), hexc(glint)
    def fn(x, y, w, h):
        g = gap if gap is not None else max(1, w // 4)
        lx, rx = g - 1 if g > 0 else 0, w - g - size + 1
        for ex in (lx, rx):
            if ex <= x < ex + size and row <= y < row + size:
                return G if (x == ex and y == row and size > 1) else E
        if mouth and y == mouth[0] and mouth[1] <= x < w - mouth[1]:
            return hexc(mouth[2])
        return None
    return fn


class Part:
    def __init__(self, name, pivot, rot=(0, 0, 0)):
        self.name, self.pivot, self.rot = name, pivot, rot
        self.boxes = []   # (x, y, z, w, h, d, paint, grow) — 부위 기준 좌표

    def box(self, x, y, z, w, h, d, paint, grow=0.0):
        self.boxes.append([x, y, z, w, h, d, paint, grow, 0, 0])
        return self


class Beast:
    def __init__(self, bid, ko, power, size):
        self.id, self.ko, self.power, self.size = bid, ko, power, size
        self.parts = []

    def part(self, *a, **k):
        p = Part(*a, **k)
        self.parts.append(p)
        return p

    def build(self):
        boxes = [b for p in self.parts for b in p.boxes]
        x = y = row = 0
        for b in sorted(boxes, key=lambda b: -(b[5] + b[4])):
            w, h = 2 * (b[5] + b[3]), b[5] + b[4]
            if x + w > T:
                x, y, row = 0, y + row, 0
            b[8], b[9] = x, y
            x += w
            row = max(row, h)
        assert y + row <= T, f'{self.id}: 텍스처 자리가 모자라요 ({y + row})'
        img = Image.new('RGBA', (T, T), (0, 0, 0, 0))
        for b in boxes:
            bx, by, bz, w, h, d, paint, grow, u, v = b
            rects = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
                     'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
            for f, (x0, y0, fw, fh) in rects.items():
                for yy in range(fh):
                    for xx in range(fw):
                        c = paint(f, xx, yy, fw, fh)
                        if c is not None:
                            img.putpixel((x0 + xx, y0 + yy), c)
        os.makedirs(TEXDIR, exist_ok=True)
        img.save(os.path.join(TEXDIR, self.id + '.png'))
        out = [f'    public static LayerDefinition {self.id}() {{',
               '        MeshDefinition mesh = new MeshDefinition();',
               '        PartDefinition root = mesh.getRoot();']
        for p in self.parts:
            cl = 'CubeListBuilder.create()'
            for b in p.boxes:
                bx, by, bz, w, h, d, paint, grow, u, v = b
                dx = f', new CubeDeformation({grow}F)' if grow else ''
                cl += f'.texOffs({u}, {v}).addBox({bx}F, {by}F, {bz}F, {w}F, {h}F, {d}F{dx})'
            px, py, pz = p.pivot
            rx, ry, rz = p.rot
            out.append(f'        root.addOrReplaceChild("{p.name}", {cl}, PartPose.offsetAndRotation({px}F, {py}F, {pz}F, {rx}F, {ry}F, {rz}F));')
        out.append(f'        return LayerDefinition.create(mesh, {T}, {T});')
        out.append('    }')
        return '\n'.join(out)


BEASTS = []


def beast(*a):
    b = Beast(*a)
    BEASTS.append(b)
    return b


# 1. 칩 슬라임: 칩을 쌓아 만든 젤리, 위 칩 하나가 빙글빙글
def chip_side(f, x, y, w, h):
    if f == 'top':
        r = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
        return hexc('#f4f1ea') if 2.4 < r < 3.4 else hexc('#d23a44')
    if f == 'bottom':
        return hexc('#8d1f27')
    stripe = (x // 2) % 2 == 0 and y % 3 != 2
    c = hexc('#f4f1ea') if stripe else hexc('#d23a44')
    return sh(c, 0.88 if y % 3 == 2 else 1.0)


b = beast('chip_slime', '칩 슬라임', 0.94, (0.8, 0.7))
b.part('body', (0, 24, 0)).box(-5, -8, -5, 10, 8, 10, faced(chip_side, eyes_fn(row=2, gap=2, size=2, mouth=(5, 4, '#5a0f16'))))
b.part('spin_top', (0, 14.5, 0)).box(-4, -1, -4, 8, 2, 8, chip_side)


# 2. 주사위 골렘: 하얀 주사위 몸통, 빨간 눈, 굵은 팔다리
PIP = {1: [(2, 2)], 2: [(0, 0), (4, 4)], 3: [(0, 0), (2, 2), (4, 4)], 4: [(0, 0), (4, 0), (0, 4), (4, 4)],
       5: [(0, 0), (4, 0), (2, 2), (0, 4), (4, 4)], 6: [(0, 0), (4, 0), (0, 2), (4, 2), (0, 4), (4, 4)]}


def die(f, x, y, w, h):
    n = {'front': 5, 'back': 2, 'left': 3, 'right': 4, 'top': 1, 'bottom': 6}[f]
    ox, oy = (w - 5) // 2, (h - 5) // 2
    for px, py in PIP[n]:
        if (ox + px, oy + py) == (x, y) or (ox + px + 1, oy + py) == (x, y) and w >= 10:
            return hexc('#c8243a') if n in (1, 5) and f == 'front' else hexc('#1d1d24')
    edge = x in (0, w - 1) or y in (0, h - 1)
    return hexc('#d9d6cf') if edge else solid('#f6f4ee')(f, x, y, w, h)


b = beast('dice_golem', '주사위 골렘', 1.12, (1.0, 1.4))
b.part('body', (0, 18, 0)).box(-5, -10, -5, 10, 10, 10, die)
b.part('arm_r', (-6, 10, 0)).box(-2, 0, -1.5, 2, 9, 3, solid('#e9e6df'))
b.part('arm_l', (6, 10, 0)).box(0, 0, -1.5, 2, 9, 3, solid('#e9e6df'))
b.part('leg0', (-2.5, 18, 0)).box(-1.5, 0, -1.5, 3, 6, 3, solid('#2a2a33'))
b.part('leg1', (2.5, 18, 0)).box(-1.5, 0, -1.5, 3, 6, 3, solid('#2a2a33'))


# 3. 카드 병정: 납작한 트럼프 몸통 + 창
def card_face(f, x, y, w, h):
    if f in ('front', 'back'):
        heart = {(3, 4), (4, 4), (2, 5), (3, 5), (4, 5), (5, 5), (3, 6), (4, 6), (3, 3) if False else (0, 0)}
        if (x, y) in {(2, 4), (3, 4), (4, 4), (5, 4), (2, 5), (3, 5), (4, 5), (5, 5), (3, 6), (4, 6), (2, 3), (5, 3)}:
            return hexc('#d23a44') if f == 'front' else hexc('#1d2a6b')
        if f == 'back':
            return hexc('#2a3a8c') if (x + y) % 2 else hexc('#3d52b8')
        if (x, y) in ((0, 0), (1, 0), (0, 1), (w - 1, h - 1), (w - 2, h - 1), (w - 1, h - 2)):
            return hexc('#d23a44')
        return hexc('#fbfaf6')
    return hexc('#e6e2d8')


b = beast('card_soldier', '카드 병정', 0.97, (0.7, 1.6))
b.part('head', (0, 6, 0)).box(-2.5, -5, -2.5, 5, 5, 5, faced(solid('#f4d6c2'), eyes_fn(row=2, gap=1, size=1, mouth=(4, 2, '#a04a4a')))) \
    .box(-3, -6, -3, 6, 2, 6, solid('#e3b448'))
b.part('body', (0, 6, 0)).box(-4, 0, -0.5, 8, 12, 1, card_face)
b.part('arm_r', (-4.5, 7, 0)).box(-1, 0, -0.5, 1, 8, 1, solid('#1d1d24')).box(-1, 6, -7, 1, 1, 14, solid('#c99a2e')) \
    .box(-1.5, 5.5, -9, 2, 2, 2, solid('#d8dde3'))
b.part('arm_l', (4.5, 7, 0)).box(0, 0, -0.5, 1, 8, 1, solid('#1d1d24'))
b.part('leg0', (-2, 18, 0)).box(-0.5, 0, -0.5, 1, 6, 1, solid('#1d1d24'))
b.part('leg1', (2, 18, 0)).box(-0.5, 0, -0.5, 1, 6, 1, solid('#1d1d24'))


# 4. 슬롯 미믹: 뚜껑이 입처럼 열리는 슬롯머신
def slot_body(f, x, y, w, h):
    if f == 'front':
        if 1 <= y <= 3 and 1 <= x <= w - 2:
            col = (x - 1) % 3
            return hexc('#f6f3ef') if col != 2 else hexc('#2b2f33')
        if y == 0 or y == h - 1:
            return hexc('#e3b448')
        if y == 2 and x % 3 == 2 and 1 <= x <= w - 2:
            return hexc('#d23a44')
    return solid('#b8212f')(f, x, y, w, h)


def slot_lid(f, x, y, w, h):
    if f == 'front':
        if y == h - 1 and x % 2 == 0:
            return hexc('#f6f3ef')   # 이빨
        if 2 <= y <= 4 and 2 <= x <= w - 3:
            # 7 7 7
            return hexc('#e3b448') if (x - 2) % 3 != 2 else hexc('#1d1d24')
    if f == 'bottom':
        return hexc('#5a0f16')
    return solid('#c42736')(f, x, y, w, h)


b = beast('slot_mimic', '슬롯 미믹', 1.06, (0.9, 1.1))
b.part('body', (0, 24, 0)).box(-5, -8, -4, 10, 8, 8, slot_body).box(-4, -7.9, -4.2, 8, 1, 1, solid('#f6f3ef'))
b.part('jaw', (0, 16, 4)).box(-5, -7, -8, 10, 7, 8, slot_lid)
b.part('arm_r', (-5, 12, 0)).box(-1, -6, -0.5, 1, 6, 1, solid('#c8cdd3')).box(-1.5, -8, -1, 2, 2, 2, solid('#d23a44'))
for i, (lx, lz) in enumerate([(-3.5, -2.5), (3.5, -2.5), (-3.5, 2.5), (3.5, 2.5)]):
    b.part(f'leg{i}', (lx, 23, lz)).box(-1, 0, -1, 2, 1, 2, solid('#3a2410'))


# 5. 룰렛 거미: 몸통이 도는 룰렛 판, 다리 8개
def wheel(f, x, y, w, h):
    if f == 'top':
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = math.hypot(x - cx, y - cy)
        if r < 1.6:
            return hexc('#e3b448')
        if r > 5.6:
            return hexc('#5a3418')
        a = math.atan2(y - cy, x - cx)
        k = int((a + math.pi) / (2 * math.pi) * 12)
        if k == 0:
            return hexc('#1e8a4c')
        return hexc('#c8243a') if k % 2 else hexc('#1d1d24')
    return solid('#6a3d1c')(f, x, y, w, h)


b = beast('roulette_spider', '룰렛 거미', 1.08, (1.3, 0.8))
b.part('spin_wheel', (0, 15, 0)).box(-6, -2, -6, 12, 2, 12, wheel).box(-1, -3.5, -1, 2, 2, 2, solid('#e3b448'))
b.part('body', (0, 17, 0)).box(-4, -2, -4, 8, 3, 8, solid('#2b1a12'))
b.part('head', (0, 17, -4)).box(-2.5, -2, -3, 5, 3, 3, faced(solid('#1d1d24'), eyes_fn('#ff3b3b', '#ffb3b3', row=0, gap=1, size=1)))
for i in range(8):
    s = -1 if i < 4 else 1
    zz = -3 + (i % 4) * 2
    b.part(f'leg{i}', (s * 4, 17, zz), rot=(0, s * (0.5 - (i % 4) * 0.33), s * -0.6)) \
        .box(0 if s > 0 else -9, -0.5, -0.5, 9, 1, 1, solid('#2b1a12'))


# 6. 네온 박쥐: 형광 날개, 둥실둥실
def neon_wing(f, x, y, w, h):
    if f in ('top', 'bottom'):
        edge = y in (0, h - 1) or x in (0, w - 1)
        return hexc('#ff4fd8') if edge else hexc('#3a1257')
    return hexc('#ff4fd8')


b = beast('neon_bat', '네온 박쥐', 0.90, (0.6, 0.9))
b.part('float_body', (0, 12, 0)).box(-2.5, -3, -2, 5, 6, 4, solid('#2b1240'))
b.part('head', (0, 9, 0)).box(-2, -4, -2, 4, 4, 4, faced(solid('#3a1a52'), eyes_fn('#3ef2ff', '#d8ffff', row=1, gap=1, size=1, mouth=(3, 1, '#ff4fd8')))) \
    .box(-2, -6, -0.5, 1, 2, 1, solid('#3ef2ff')).box(1, -6, -0.5, 1, 2, 1, solid('#3ef2ff'))
b.part('wing_r', (-2.5, 10, 0)).box(-9, 0, -3, 9, 1, 6, neon_wing)
b.part('wing_l', (2.5, 10, 0)).box(0, 0, -3, 9, 1, 6, neon_wing)


# 7. 금고 거북: 등딱지가 강철 금고, 다이얼 달림
def vault(f, x, y, w, h):
    if f == 'top':
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = math.hypot(x - cx, y - cy)
        if r < 2.2:
            return hexc('#e3b448') if r < 1 else hexc('#2b2f33')
        if x in (0, w - 1) or y in (0, h - 1):
            return hexc('#4a5056')
        return hexc('#7d858e') if (x + y) % 6 else hexc('#5a6068')
    if f != 'bottom' and (y == 1 and x % 3 == 1):
        return hexc('#c9cfd6')   # 리벳
    return solid('#6b737c')(f, x, y, w, h)


b = beast('vault_turtle', '금고 거북', 1.15, (1.2, 0.9))
b.part('body', (0, 20, 0)).box(-6, -7, -7, 12, 7, 14, vault)
b.part('head', (0, 18, -7)).box(-2, -2, -4, 4, 4, 4, faced(solid('#4f8a3a'), eyes_fn(row=1, gap=0, size=1, mouth=(3, 1, '#23401a'))))
for i, (lx, lz) in enumerate([(-5, -5), (5, -5), (-5, 5), (5, 5)]):
    b.part(f'leg{i}', (lx, 20, lz)).box(-1.5, 0, -1.5, 3, 4, 3, solid('#4f8a3a'))
b.part('tail0', (0, 18, 7)).box(-1, -1, 0, 2, 2, 3, solid('#4f8a3a'))


# 8. 잭팟 고블린: 금 이빨, 등에 금화 자루
def goblin_face(x, y, w, h):
    if y == 2 and x in (1, 4):
        return hexc('#ffe14a')
    if y == 4 and 1 <= x <= 4:
        return hexc('#e3b448') if x == 3 else hexc('#2a1a10')
    return None


def sack(f, x, y, w, h):
    if f == 'back' and (x, y) in ((1, 1), (2, 1), (1, 2), (2, 3), (3, 3), (2, 4), (1, 5), (2, 5)):
        return hexc('#e3b448')
    return solid('#8a6a3a')(f, x, y, w, h)


b = beast('jackpot_goblin', '잭팟 고블린', 1.00, (0.6, 1.2))
b.part('head', (0, 10, 0)).box(-3, -6, -3, 6, 6, 6, faced(solid('#6aa84f'), goblin_face)) \
    .box(-5, -5, -0.5, 2, 2, 1, solid('#6aa84f')).box(3, -5, -0.5, 2, 2, 1, solid('#6aa84f')) \
    .box(-3.5, -7, -3.5, 7, 2, 7, solid('#c8243a'))
b.part('body', (0, 10, 0)).box(-3, 0, -1.5, 6, 7, 3, solid('#b8212f')).box(-3, 0, 1.5, 5, 6, 4, sack)
b.part('arm_r', (-4, 11, 0)).box(-1, 0, -1, 2, 6, 2, solid('#6aa84f'))
b.part('arm_l', (4, 11, 0)).box(-1, 0, -1, 2, 6, 2, solid('#6aa84f')).box(-1.5, 5, -1.5, 3, 1, 3, solid('#e3b448'))
b.part('leg0', (-1.5, 17, 0)).box(-1, 0, -1, 2, 7, 2, solid('#3a2a1a'))
b.part('leg1', (1.5, 17, 0)).box(-1, 0, -1, 2, 7, 2, solid('#3a2a1a'))


# 9. 동전 뱀: 금화를 줄줄이 이은 뱀
def coin(f, x, y, w, h):
    if f in ('front', 'back'):
        r = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
        return hexc('#fff0a0') if r < 1 else (hexc('#c99a2e') if r > (w / 2 - 1) else hexc('#e9b949'))
    return hexc('#b8862a')


b = beast('coin_serpent', '동전 뱀', 1.03, (0.8, 0.8))
b.part('head', (0, 18, -6)).box(-3.5, -3.5, -2, 7, 7, 3, faced(coin, eyes_fn('#c8243a', '#ffffff', row=2, gap=1, size=1, mouth=(5, 2, '#3a2a10')))) \
    .box(-1, 2.5, -3, 1, 2, 1, solid('#ffffff')).box(0, 2.5, -3, 1, 2, 1, solid('#ffffff'))
for i, s in enumerate((6, 6, 5, 4, 4)):
    b.part(f'tail{i}', (0, 24 - s / 2 - 0.5, -3 + i * 3)).box(-s / 2, -s / 2, -1, s, s, 2, coin)


# 10. 파산 유령: 넥타이 맨 창백한 유령, 빈 주머니
def ghost_body(f, x, y, w, h):
    if f == 'front':
        if x in (w // 2 - 1, w // 2) and y < 6:
            return hexc('#c8243a')   # 넥타이
        if y in (6, 7) and x in (1, 2, w - 3, w - 2):
            return hexc('#e9e3f2')   # 뒤집힌 빈 주머니
    if y >= h - 2 and (x + (0 if f in ('front', 'back') else 1)) % 2:
        return None   # 찢어진 끝자락
    return sh(hexc('#cfd8ea'), 1.0 - y * 0.02)


def ghost_face(x, y, w, h):
    if y in (2, 3) and x in (1, 2, 4, 5):
        return hexc('#1d2233')
    if y == 3 and x in (1, 5):
        return hexc('#7fb2ff')   # 눈물
    if y == 5 and 2 <= x <= 4:
        return hexc('#1d2233')
    return None


b = beast('bankrupt_ghost', '파산 유령', 0.95, (0.7, 1.6))
b.part('float_body', (0, 10, 0)).box(-4, 0, -3, 8, 11, 6, ghost_body)
b.part('head', (0, 10, 0)).box(-3.5, -7, -3.5, 7, 7, 7, faced(solid('#dfe6f2'), ghost_face))
b.part('arm_r', (-4.5, 11, 0)).box(-2, 0, -1, 2, 7, 2, solid('#cfd8ea'))
b.part('arm_l', (4.5, 11, 0)).box(0, 0, -1, 2, 7, 2, solid('#cfd8ea'))


def main():
    parts = [b.build() for b in BEASTS]
    names = ',\n'.join(f'            new Info("{b.id}", "{b.ko}", {b.power}, {b.size[0]}F, {b.size[1]}F, new String[]{{'
                       + ', '.join(f'"{p.name}"' for p in b.parts) + '})' for b in BEASTS)
    calls = '\n'.join(f'            case "{b.id}" -> {b.id}();' for b in BEASTS)
    pcalls = '\n'.join(f'            case "{b.id}" -> new String[]{{' + ', '.join(f'"{p.name}"' for p in b.parts) + '};' for b in BEASTS)
    with open(JAVA, 'w', encoding='utf-8') as fh:
        fh.write('''package com.snolred.cobblecasino.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** tools/beast_models.py 가 만든 몹 투기장 전용 몹 모델. 직접 고치지 말 것. */
public final class BeastModels {
    private BeastModels() {}

    public static LayerDefinition of(String id) {
        return switch (id) {
''' + calls + '''
            default -> throw new IllegalArgumentException(id);
        };
    }

    /** 부위 이름 (움직임용) */
    public static String[] parts(String id) {
        return switch (id) {
''' + pcalls + '''
            default -> new String[0];
        };
    }

''' + '\n\n'.join(parts) + '\n}\n')
    # 게임 쪽 목록 (이름 · 힘 · 크기) 은 따로 손으로 쓴 game/Beasts.java 에 있다 — 여기서 표만 출력
    print(names)
    print('투기장 몹 모델 생성 완료:', len(BEASTS))


if __name__ == '__main__':
    main()

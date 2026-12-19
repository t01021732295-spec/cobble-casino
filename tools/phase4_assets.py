"""0.6.0 리소스: 크래시 발사대 · 레이스 출발대 · 투기장 우리 · 복권 판매기 · 뽑기 머신 · 광석 상자 · 미확인 광석.
gen_assets.py 안에서 exec (phase3 의 anim 도 씀)."""


def noise_fill(img, a, b, k=5):
    for y in range(img.height):
        for x in range(img.width):
            img.putpixel((x, y), hexc(a) if (x * 3 + y * 7) % k else hexc(b))
    return img


# ── 크래시 발사대: 앞면 네온 화살표 · 위 발사판(불꽃이 튐) ──
cf = noise_fill(canvas(16, 16, '#1a1030', 255), '#1a1030', '#22163c')
for i in range(3):
    y0 = 10 - i * 4
    for d in range(4):
        px(cf, 7 - d, y0 + d, '#ff4fa3' if i != 1 else '#5fe0d9')
        px(cf, 8 + d, y0 + d, '#ff4fa3' if i != 1 else '#5fe0d9')
rect(cf, 0, 14, 15, 15, '#e9b949')
block('crash_launcher_front', frame(cf, '#0b0a0d'))
block('crash_launcher_side', frame(noise_fill(canvas(16, 16, '#3a3f45', 255), '#3a3f45', '#2f3439'), '#0b0a0d'))
frames = []
for f in range(6):
    t = noise_fill(canvas(16, 16, '#2b2f33', 255), '#2b2f33', '#22262a')
    for r, c in [(7, '#e9b949'), (5, '#c8243a'), (3, '#e9b949')]:
        for a in range(0, 360, 12):
            px(t, int(round(7.5 + math.cos(math.radians(a)) * r)), int(round(7.5 + math.sin(math.radians(a)) * r)), c)
    rect(t, 7, 7, 8, 8, '#fff1a8')
    for k in range(5):
        ang = (f * 37 + k * 72) % 360
        rr = 1 + (f + k) % 5
        px(t, int(round(7.5 + math.cos(math.radians(ang)) * rr)), int(round(7.5 + math.sin(math.radians(ang)) * rr)), '#ff4fa3' if k % 2 else '#5fe0d9')
    frames.append(t)
anim('crash_launcher_top', frames, 2)
orientable('crash_launcher', 'crash_launcher_front', 'crash_launcher_side', 'crash_launcher_top')
facing_state('crash_launcher', 'crash_launcher')

# ── 레이스 출발대: 초록 출발 칸 5개 + 번호, 위는 흙 트랙 줄무늬 ──
rg = canvas(16, 16, '#1e6b3a', 255)
for i in range(5):
    x0 = 1 + i * 3
    rect(rg, x0, 3, x0 + 1, 12, '#2e8b45')
    px(rg, x0, 5, '#fbf7ef')
    for k in range(i + 1):
        px(rg, x0 + (k % 2), 7 + k // 2 + (k % 2), '#fbf7ef')
rect(rg, 0, 0, 15, 1, '#e9b949')
rect(rg, 0, 14, 15, 15, '#c8243a')
block('race_gate_front', frame(rg, '#0b2a16'))
block('race_gate_side', frame(noise_fill(canvas(16, 16, '#5a3418', 255), '#5a3418', '#4e2c14'), '#2a1d10'))
rt = canvas(16, 16, '#6b4a2a', 255)
for y in range(16):
    for x in range(16):
        rt.putpixel((x, y), hexc('#6b4a2a') if (y // 3) % 2 else hexc('#5c3f23'))
for y in range(16):
    px(rt, 13, y, '#ffffff' if y % 2 else '#111111')
block('race_gate_top', rt)
orientable('race_gate', 'race_gate_front', 'race_gate_side', 'race_gate_top')
facing_state('race_gate', 'race_gate')

# ── 투기장 우리: 철창 + 가운데 빨간 VS ──
ac = noise_fill(canvas(16, 16, '#2b2420', 255), '#2b2420', '#231d1a')
for x in (2, 6, 9, 13):
    rect(ac, x, 0, x, 15, '#8e959d')
rect(ac, 0, 1, 15, 1, '#8e959d')
rect(ac, 0, 14, 15, 14, '#8e959d')
V = ['X...X.XXX', 'X...X.X..', '.X.X..XXX', '.X.X....X', '..X...XXX']
for yy, row in enumerate(V):
    for xx, ch in enumerate(row):
        if ch == 'X':
            px(ac, 3 + xx, 5 + yy, '#ff2d4a')
block('arena_cage_front', ac)
asd = noise_fill(canvas(16, 16, '#2b2420', 255), '#2b2420', '#231d1a')
for x in (1, 5, 10, 14):
    rect(asd, x, 0, x, 15, '#8e959d')
block('arena_cage_side', asd)
at = noise_fill(canvas(16, 16, '#8a7454', 255), '#8a7454', '#6e5c40')
for x in (0, 5, 10, 15):
    rect(at, x, 0, x, 15, '#8e959d')
block('arena_cage_top', at)
orientable('arena_cage', 'arena_cage_front', 'arena_cage_side', 'arena_cage_top')
facing_state('arena_cage', 'arena_cage')

# ── 복권 판매기: 유리창 안에서 공이 튄다 (8프레임) ──
frames = []
BALLS = ['#c8243a', '#e9b949', '#2e8b45', '#4c8df6', '#ff4fa3']
for f in range(8):
    img = canvas(16, 16, '#c99a2e', 255)
    rect(img, 0, 0, 15, 2, '#c8243a')
    rect(img, 2, 4, 13, 11, '#2a1d30')
    for k, c in enumerate(BALLS):
        bx = 3 + (k * 5 + f * (k + 1)) % 9
        by = 5 + int(abs(math.sin((f + k * 1.7) * 0.8)) * 5)
        rect(img, bx, by, bx + 1, by + 1, c)
    rect(img, 6, 13, 9, 14, '#2a1d03')
    px(img, 7, 13, '#fff1a8')
    frames.append(frame(img, '#6b4a0a'))
anim('lotto_machine_front', frames, 3)
block('lotto_machine_side', frame(noise_fill(canvas(16, 16, '#c8243a', 255), '#c8243a', '#b01f33'), '#6b1020'))
block('lotto_machine_top', frame(noise_fill(canvas(16, 16, '#e9b949', 255), '#e9b949', '#d9a22e'), '#6b4a0a'))
orientable('lotto_machine', 'lotto_machine_front', 'lotto_machine_side', 'lotto_machine_top')
facing_state('lotto_machine', 'lotto_machine')

# ── 뽑기 머신: 유리 돔 속 캡슐이 흔들림 (4프레임) ──
frames = []
CAPS = ['#ff4fa3', '#5fe0d9', '#e9b949', '#2ecc71', '#8e7cc3']
for f in range(4):
    img = canvas(16, 16, '#c8243a', 255)
    for y in range(9):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 8)
            if d < 7.5:
                img.putpixel((x, y), hexc('#3a2440') if d < 6.6 else hexc('#e9d9a6'))
    for k, c in enumerate(CAPS):
        cx = 3 + (k * 3 + (f if k % 2 else -f)) % 9
        cy = 3 + (k * 2 + f) % 4
        rect(img, cx, cy, cx + 1, cy + 1, c)
        px(img, cx, cy + 1, '#f4efe6')
    rect(img, 1, 10, 14, 15, '#c8243a')
    rect(img, 9, 11, 12, 14, '#0b0a0d')
    rect(img, 3, 12, 5, 14, '#e9b949')
    frames.append(img)
anim('gacha_machine_front', frames, 5)
block('gacha_machine_side', frame(noise_fill(canvas(16, 16, '#c8243a', 255), '#c8243a', '#b01f33'), '#6b1020'))
gt = canvas(16, 16, '#3a2440', 255)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        gt.putpixel((x, y), hexc('#e9d9a6') if 6.8 < d < 8 else hexc('#3a2440') if d <= 6.8 else hexc('#c8243a'))
block('gacha_machine_top', gt)
orientable('gacha_machine', 'gacha_machine_front', 'gacha_machine_side', 'gacha_machine_top')
facing_state('gacha_machine', 'gacha_machine')

# ── 광석 상자: 나무 상자 + 위에 미확인 광석 ──
oc = canvas(16, 16, '#6b4a2a', 255)
for y in range(16):
    for x in range(16):
        c = '#6b4a2a' if (y // 4) % 2 else '#5c3f23'
        if x in (0, 15) or y in (0, 15):
            c = '#3a2410'
        oc.putpixel((x, y), hexc(c))
for i in range(16):
    px(oc, i, i, '#3a2410')
rect(oc, 5, 6, 10, 9, '#fbf7ef')
for xx, ch in enumerate('?'):
    pass
px(oc, 7, 7, '#c8243a'); px(oc, 8, 7, '#c8243a'); px(oc, 8, 8, '#c8243a')
block('ore_crate_front', oc)
block('ore_crate_side', frame(noise_fill(canvas(16, 16, '#6b4a2a', 255), '#6b4a2a', '#5c3f23'), '#3a2410'))
ot = canvas(16, 16, '#3a2410', 255)
rect(ot, 2, 2, 13, 13, '#7e7e7e')
for (x, y, c) in [(4, 4, '#5fe0d9'), (10, 5, '#e9b949'), (6, 10, '#2ecc71'), (11, 11, '#ff4fa3')]:
    rect(ot, x, y, x + 1, y + 1, c)
block('ore_crate_top', ot)
orientable('ore_crate', 'ore_crate_front', 'ore_crate_side', 'ore_crate_top')
facing_state('ore_crate', 'ore_crate')

# ── 미확인 광석: 돌 + 반짝이는 색 점 (8프레임) ──
frames = []
SPOTS = [(2, 3, '#5fe0d9'), (11, 2, '#e9b949'), (7, 7, '#ffffff'), (3, 11, '#2ecc71'), (12, 12, '#ff4fa3'), (9, 10, '#5fe0d9'), (5, 6, '#e9b949')]
for f in range(8):
    img = noise_fill(canvas(16, 16, '#7e7e7e', 255), '#7e7e7e', '#6a6a6a', 4)
    for k, (x, y, c) in enumerate(SPOTS):
        on = (f + k * 3) % 8 < 3
        col = c if on else '#9a9a9a'
        rect(img, x, y, x + 1, y + 1, col)
        if on and (f + k) % 2 == 0:
            for dx, dy in [(-1, 0), (2, 0), (0, -1), (0, 2)]:
                px(img, x + dx, y + dy, '#e6e6e6')
    frames.append(img)
anim('mystery_ore', frames, 3)
w(os.path.join(A, 'models', 'block', 'mystery_ore.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/mystery_ore'}})
w(os.path.join(A, 'blockstates', 'mystery_ore.json'), {'variants': {'': {'model': f'{NS}:block/mystery_ore'}}})

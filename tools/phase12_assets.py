"""0.12.0 리소스: 엔드리스 챌린지 기계 (세로 2칸, 위칸 화면에 끝없는 탑 · 누가 도전 중이면 불빛이 탑을 타고 올라간다).
gen_assets.py 안에서 phase11_assets.py 다음에 exec 로 불린다 (el · model · two_part_state · anim · add_spin · write_shapes 등을 그대로 쓴다)."""

# 옆면: 짙은 보라 + 양쪽 금 테두리 + 가운데 네온 줄
es = canvas(16, 16, '#1f1230', 255)
for y in range(16):
    px(es, 0, y, '#d9a22e'); px(es, 15, y, '#d9a22e')
    px(es, 7, y, '#ff4fa3' if y % 4 < 2 else '#7a2fb0'); px(es, 8, y, '#ff4fa3' if y % 4 >= 2 else '#7a2fb0')
block('endless_side', es)

# 아래칸 앞면: 조작판 (버튼 3개 · 동전 구멍 · 'GO')
lo = canvas(16, 16, '#1f1230', 255)
rect(lo, 0, 0, 15, 0, '#d9a22e'); rect(lo, 0, 15, 15, 15, '#d9a22e')
rect(lo, 2, 2, 13, 6, '#0d0814')
for i, c in enumerate(('#34c075', '#f0595e', '#ffde85')):
    rect(lo, 3 + i * 4, 3, 4 + i * 4, 5, c)
rect(lo, 7, 9, 8, 12, '#0d0814'); px(lo, 7, 9, '#d9a22e'); px(lo, 8, 9, '#d9a22e')
text5(lo, 4, 9, 'G', '#ffde85'); text5(lo, 10, 9, 'O', '#ffde85')
block('endless_front_lower', lo)


def tower_frame(lit):
    """위칸 화면: 층 9칸짜리 탑. lit 번째 층(아래부터)에 불이 들어오고, 그 아래는 금빛으로 깬 층"""
    img = canvas(16, 16, '#0d0814', 255)
    rect(img, 0, 0, 15, 0, '#d9a22e'); rect(img, 0, 15, 15, 15, '#d9a22e')
    px(img, 0, 0, '#d9a22e')
    for k in range(7):          # 아래 → 위: 층마다 폭이 조금씩 좁아진다
        y1 = 13 - k * 2
        x0, x1 = 3 + k // 2, 12 - k // 2
        if k < lit:
            c = '#e9b949'
        elif k == lit:
            c = '#ff4fa3'
        else:
            c = '#3a2258'
        rect(img, x0, y1, x1, y1, c)
        if k == 3 or k == 6:     # 보스 층 표시 (빨간 점)
            px(img, x1 + 1, y1, '#f0595e')
    px(img, 7, 1, '#fff1a8'); px(img, 8, 1, '#fff1a8')   # 꼭대기 별
    return img


anim('endless_screen', [tower_frame(i) for i in range(8)], 4)

# 지붕 간판 앞면: ∞
mq = canvas(16, 16, '#7a1fa2', 255)
rect(mq, 0, 0, 15, 0, '#d9a22e'); rect(mq, 0, 15, 15, 15, '#d9a22e')
for (cx, cy) in ((5, 8), (10, 8)):
    for a in range(0, 360, 20):
        x = int(round(cx + 2.6 * math.cos(math.radians(a))))
        y = int(round(cy + 2.6 * math.sin(math.radians(a))))
        px(mq, x, y, '#fff1a8')
block('endless_marquee', mq)
top = canvas(16, 16, '#d9a22e', 255)
rect(top, 6, 6, 9, 9, '#fff1a8')
block('endless_top', top)

FT2 = ('north',)
model('endless_tower_lower', {'front': T('endless_front_lower'), 'side': T('endless_side'), 'gold': GOLD}, [
    el([1, 0, 2], [15, 16, 16], 'side', front='front', full=FT2),
    el([0.5, 0, 1.5], [15.5, 1.5, 16.5], 'gold'),
    el([1.5, 7, 0.5], [14.5, 8, 2], 'gold', shape=False)], 0, 'endless_tower')
model('endless_tower_upper', {'front': T('endless_screen'), 'side': T('endless_side'), 'mq': T('endless_marquee'), 'top': T('endless_top'), 'gold': GOLD}, [
    el([1, 0, 2], [15, 11, 16], 'side', front='front', full=FT2),
    el([0.5, 11, 1], [15.5, 15.5, 16], 'gold', front='mq', up='top', full=FT2),
    el([7, 15.5, 7], [9, 17.5, 9], 'gold', shape=False)], 1, 'endless_tower')
two_part_state('endless_tower', 'endless_tower_lower', 'endless_tower_upper')
add_spin('endless_tower')
NEW_ITEMS['endless_tower'] = 'endless_tower_lower'
NEW_BLOCKS['endless_tower'] = ('엔드리스 챌린지 기계', 'Endless Challenge Machine')

write_shapes()

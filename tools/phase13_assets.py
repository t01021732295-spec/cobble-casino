"""0.13.0 리소스: 챌린지 기록지 아이템 그림 (클립보드에 끼운 줄 종이 + 빨간 통과 도장).
gen_assets.py 안에서 phase12_assets.py 다음에 exec 로 불린다."""

sheet = canvas(16, 16)
rect(sheet, 2, 1, 13, 15, '#8a5a2e')            # 클립보드 판
rect(sheet, 3, 3, 12, 14, '#f6efdc')            # 종이
for yy in (6, 8, 10, 12):
    rect(sheet, 4, yy, 11, yy, '#9ab0d8')       # 줄
rect(sheet, 5, 0, 10, 2, '#c9ced6')             # 집게
rect(sheet, 6, 1, 9, 1, '#8a93a0')
rect(sheet, 8, 9, 11, 12, '#b8322e')            # 빨간 도장
rect(sheet, 9, 10, 10, 11, '#f6efdc')
rect(sheet, 4, 4, 7, 4, '#2b2a3a')              # 제목 줄
png('challenge_sheet', sheet, 'item')

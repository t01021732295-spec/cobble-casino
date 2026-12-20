"""0.11.0 리소스: 큰 룰렛 기둥 · 의자, 하이로우 테이블(피에레트), 더블 오어 낫싱 테이블(비밀 방), 비밀 책장.
gen_assets.py 안에서 phase8_assets.py 다음에 exec 로 불린다 (el · model · facing_state · block · canvas 등을 그대로 쓴다)."""

# 큰 룰렛 기둥: 금 받침 + 기둥 + 빨강/검정 왕관
crown = canvas(16, 16, '#1d1d24', 255)
for y in range(16):
    for x in range(16):
        crown.putpixel((x, y), hexc('#c8243a') if (x // 2) % 2 == 0 else hexc('#1d1d24'))
block('giant_crown', crown)
model('giant_roulette_hub', {'gold': GOLD, 'crown': T('giant_crown')}, [
    el([1, 0, 1], [15, 2, 15], 'gold'), el([5, 2, 5], [11, 20, 11], 'gold'),
    el([2, 20, 2], [14, 23, 14], 'crown', shape=False), el([6, 23, 6], [10, 27, 10], 'gold', shape=False)])
facing_state('giant_roulette_hub', 'giant_roulette_hub')
NEW_BLOCKS['giant_roulette_hub'] = ('큰 룰렛 가운데 기둥', 'Giant Roulette Hub')
NEW_ITEMS['giant_roulette_hub'] = 'giant_roulette_hub'

# 큰 룰렛 의자: 금빛 의자 + 앞에 작은 베팅판
felt = canvas(16, 16, '#1e7a46', 255)
for y in range(16):
    for x in range(16):
        if x % 5 == 0 or y % 5 == 0:
            felt.putpixel((x, y), hexc('#f4f1ea'))
block('giant_felt', felt)
model('giant_roulette_seat', {'gold': GOLD, 'seat': T('velvet_red'), 'felt': T('giant_felt')}, [
    el([3, 0, 3], [13, 1, 13], 'gold'), el([7, 1, 7], [9, 8, 9], 'gold'), el([3, 8, 3], [13, 10, 13], 'seat'),
    el([1, 11, 0], [15, 12, 4], 'felt', up='felt'), el([7, 0, 1], [9, 11, 3], 'gold', shape=False)])
facing_state('giant_roulette_seat', 'giant_roulette_seat')
NEW_BLOCKS['giant_roulette_seat'] = ('큰 룰렛 베팅석', 'Giant Roulette Seat')
NEW_ITEMS['giant_roulette_seat'] = 'giant_roulette_seat'

# 하이로우 테이블: 보라 서커스 천 + 카드 한 장 세움
pfelt = canvas(16, 16, '#3a1f5a', 255)
for y in range(16):
    for x in range(16):
        if (x + y) % 8 == 0 or (x - y) % 8 == 0:
            pfelt.putpixel((x, y), hexc('#cf2035'))
block('hilo_felt', pfelt)
card = canvas(16, 16, '#fbfaf6', 255)
rect(card, 6, 5, 9, 10, '#c8243a')
block('hilo_card', card)
model('hilo_table', {'wood': T('velvet_red'), 'top': T('hilo_felt'), 'gold': GOLD, 'card': T('hilo_card')}, [
    el([2, 0, 2], [14, 1, 14], 'gold'), el([6, 1, 6], [10, 12, 10], 'wood'), el([0, 12, 0], [16, 14, 16], 'top', up='top'),
    el([6, 14, 7], [10, 19, 8], 'card', full=('north', 'south'), shape=False)])
facing_state('hilo_table', 'hilo_table')
NEW_BLOCKS['hilo_table'] = ('하이로우 테이블', 'Hi-Lo Table')
NEW_ITEMS['hilo_table'] = 'hilo_table'

# 더블 오어 낫싱 테이블: 검정 대리석 + 금 동전
blk = canvas(16, 16, '#111114', 255)
for y in range(16):
    for x in range(16):
        if (x * 3 + y * 5) % 17 == 0:
            blk.putpixel((x, y), hexc('#2a2a33'))
        if x in (0, 15) or y in (0, 15):
            blk.putpixel((x, y), hexc('#d9a22e'))
block('double_top', blk)
coin = canvas(16, 16, '#e9b949', 255)
rect(coin, 0, 0, 15, 1, '#c99a2e'); rect(coin, 0, 14, 15, 15, '#c99a2e')
block('double_coin', coin)
model('double_table', {'top': T('double_top'), 'gold': GOLD, 'coin': T('double_coin')}, [
    el([3, 0, 3], [13, 1, 13], 'gold'), el([6, 1, 6], [10, 12, 10], 'top'), el([0, 12, 0], [16, 14, 16], 'top', up='top'),
    el([5, 14, 5], [11, 15, 11], 'coin', shape=False), el([6, 15, 6], [10, 16, 10], 'coin', shape=False)])
facing_state('double_table', 'double_table')
NEW_BLOCKS['double_table'] = ('더블 오어 낫싱 테이블', 'Double or Nothing Table')
NEW_ITEMS['double_table'] = 'double_table'

# 비밀 책장 (겉모양은 바닐라 책장 그대로)
w(os.path.join(A, 'models', 'block', 'secret_shelf.json'), {'parent': 'minecraft:block/cube_column',
                                                           'textures': {'side': 'minecraft:block/bookshelf', 'end': 'minecraft:block/oak_planks'}})
w(os.path.join(A, 'blockstates', 'secret_shelf.json'), {'variants': {'': {'model': f'{NS}:block/secret_shelf'}}})
NEW_BLOCKS['secret_shelf'] = ('오래된 책장', 'Old Bookshelf')
NEW_ITEMS['secret_shelf'] = 'secret_shelf'

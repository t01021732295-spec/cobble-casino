"""딜러 NPC 전용 모델 (단순한 상자 모델 + 픽셀 텍스처).
- 사람 모델 뼈대(head · hat · body · 팔 · 다리)는 그대로 두고, 머리카락 · 옷 상자를 덧붙인다.
- 텍스처는 128x128, 마크 상자 UV 배치. 이 파일을 돌리면 PNG 와 client/NpcModels.java 가 새로 만들어진다.
  python3 tools/npc_models.py
"""
import os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEXDIR = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'cobblecasino', 'textures', 'entity')
JAVA = os.path.join(ROOT, 'src', 'main', 'java', 'com', 'snolred', 'cobblecasino', 'client', 'NpcModels.java')
T = 128


def hexc(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


class Box:
    def __init__(self, part, name, x, y, z, w, h, d, paint, grow=0.0, pivot=None, rot=(0, 0, 0)):
        self.part, self.name = part, name
        self.x, self.y, self.z, self.w, self.h, self.d = x, y, z, w, h, d
        self.paint, self.grow, self.pivot, self.rot = paint, grow, pivot, rot
        self.u = self.v = 0


# 뼈대: (부모, 피벗)
BONES = {'head': ('root', (0, 0, 0)), 'hat': ('head', (0, 0, 0)), 'body': ('root', (0, 0, 0)),
         'right_arm': ('root', (-5, 2, 0)), 'left_arm': ('root', (5, 2, 0)),
         'right_leg': ('root', (-1.9, 12, 0)), 'left_leg': ('root', (1.9, 12, 0))}


class Npc:
    def __init__(self, name):
        self.name = name
        self.boxes = []

    def add(self, *a, **k):
        b = Box(*a, **k)
        self.boxes.append(b)
        return b

    def pack(self):
        x = y = row = 0
        for b in sorted(self.boxes, key=lambda b: -(b.d + b.h)):
            w, h = 2 * (b.d + b.w), b.d + b.h
            if x + w > T:
                x, y, row = 0, y + row, 0
            b.u, b.v = x, y
            x += w
            row = max(row, h)
        assert y + row <= T, f'{self.name}: 텍스처 자리가 모자라요'

    def texture(self):
        img = Image.new('RGBA', (T, T), (0, 0, 0, 0))
        for b in self.boxes:
            u, v, w, h, d = b.u, b.v, b.w, b.h, b.d
            rects = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
                     'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
            for f, (x0, y0, fw, fh) in rects.items():
                for yy in range(fh):
                    for xx in range(fw):
                        c = b.paint(f, xx, yy, fw, fh)
                        if c is not None:
                            img.putpixel((x0 + xx, y0 + yy), c)
        img.save(os.path.join(TEXDIR, self.name + '_model.png'))

    def java(self):
        out = [f'    public static LayerDefinition {self.name}() {{',
               '        MeshDefinition mesh = new MeshDefinition();',
               '        PartDefinition root = mesh.getRoot();']
        made = {'root'}
        # 뼈대 먼저 (빈 상자로), 상자는 그 아래 자식으로
        for bone, (parent, pv) in BONES.items():
            out.append(f'        PartDefinition {bone} = {parent}.addOrReplaceChild("{bone}", CubeListBuilder.create(), '
                       f'PartPose.offset({pv[0]}F, {pv[1]}F, {pv[2]}F));')
        for i, b in enumerate(self.boxes):
            # 상자 좌표는 뼈대 기준 (head 는 목, 팔은 어깨, 다리는 엉덩이)
            dx = f'new CubeDeformation({b.grow}F)' if b.grow else 'CubeDeformation.NONE'
            if b.pivot:
                px, py, pz = b.pivot
                out.append(f'        {b.part}.addOrReplaceChild("{b.name}", CubeListBuilder.create().texOffs({b.u}, {b.v})'
                           f'.addBox({round(b.x - px, 4)}F, {round(b.y - py, 4)}F, {round(b.z - pz, 4)}F, {b.w}F, {b.h}F, {b.d}F, {dx}), '
                           f'PartPose.offsetAndRotation({px}F, {py}F, {pz}F, {b.rot[0]}F, {b.rot[1]}F, {b.rot[2]}F));')
            else:
                out.append(f'        {b.part}.addOrReplaceChild("{b.name}", CubeListBuilder.create().texOffs({b.u}, {b.v})'
                           f'.addBox({b.x}F, {b.y}F, {b.z}F, {b.w}F, {b.h}F, {b.d}F, {dx}), PartPose.ZERO);')
        out.append(f'        return LayerDefinition.create(mesh, {T}, {T});')
        out.append('    }')
        return '\n'.join(out)


# ───────────────────────── 로제 ─────────────────────────
SKIN, SKIN_D, BLUSH = hexc('#f7dfd0'), hexc('#e6bfae'), hexc('#f1a3a4')
HAIR, HAIR_D, HAIR_DD, HAIR_HI = hexc('#c42744'), hexc('#8e1c36'), hexc('#5e1024'), hexc('#e8566e')
BLK, BLK_HI, GOLD, WHITE = hexc('#1f2329'), hexc('#343b44'), hexc('#e3b448'), hexc('#f6f3f2')


def hair_px(x, y, w, h, ring=True):
    t = (0.15, 0.0, 0.3, 0.1, 0.45)[(x * 3 + 1) % 5]
    c = mix(HAIR, HAIR_D, t)
    if ring and y == 1 and x % 3 != 2:
        c = mix(c, HAIR_HI, 0.5)
    if y >= h - 2:
        c = mix(c, HAIR_DD, 0.35)
    return c


def rose_head(f, x, y, w, h):
    if f != 'front':
        return SKIN_D if f == 'bottom' else SKIN
    eye_l = {3: {1: 'K', 2: 'K'}, 4: {1: 'W', 2: 'I'}, 5: {1: 'D', 2: 'I'}}
    eye_r = {3: {5: 'K', 6: 'K'}, 4: {5: 'I', 6: 'W'}, 5: {5: 'I', 6: 'D'}}
    for e in (eye_l, eye_r):
        k = e.get(y, {}).get(x)
        if k:
            return {'K': hexc('#2a1a1e'), 'W': WHITE, 'I': hexc('#8a7a84'), 'D': hexc('#4a3a42')}[k]
    if y == 6 and x in (1, 6):
        return BLUSH
    if y == 7 and x in (3, 4):
        return hexc('#cf7a82')
    if y == 2:
        return mix(SKIN, SKIN_D, 0.5)   # 앞머리 그늘
    return SKIN


def rose_hat(f, x, y, w, h):
    if f == 'front':
        bang = (2, 3, 2, 2, 3, 2, 3, 2)
        return hair_px(x, y, w, h) if y < bang[x] else None
    if f in ('right', 'left'):
        # 옆머리는 귀 앞을 덮고, 앞쪽 끝은 아래로 길게
        return hair_px(x, y, w, h)
    if f == 'bottom':
        return None
    return hair_px(x, y, w, h)


def rose_long(f, x, y, w, h):
    c = hair_px(x, y, w, h, ring=False)
    if y >= h - 3:
        c = mix(c, hexc('#e25c84'), (y - (h - 4)) * 0.2)   # 끝은 분홍빛
    if f == 'bottom' and x % 2:
        return None
    return c


def rose_lock(f, x, y, w, h):
    c = hair_px(x + y, y, w, h, ring=False)
    if y >= h - 3:
        c = mix(c, hexc('#e25c84'), 0.35)
    return c


def rose_card(f, x, y, w, h):
    if f == 'front' and (x, y) in ((0, 1), (1, 1), (0, 2), (1, 2)):
        return hexc('#d23b4a')
    return WHITE


def rose_torso(f, x, y, w, h):
    if f == 'front':
        if y == 0:
            return BLK if 2 <= x <= 5 else SKIN
        if y == 1 and x in (3, 4):
            return GOLD
        if y <= 3:
            if x in (0, 7):
                return SKIN
            if y <= 2 and x in (3, 4):
                return SKIN
            return BLK_HI if x in (2, 5) else BLK
        if y == 8:
            return GOLD
        return BLK_HI if (x + y) % 5 == 0 else BLK
    if f == 'back':
        if y == 0:
            return BLK if 2 <= x <= 5 else SKIN
        return SKIN if y <= 6 else (GOLD if y == 8 else BLK)
    if f in ('right', 'left'):
        return SKIN if y <= 3 else (GOLD if y == 8 else BLK)
    return BLK if f == 'bottom' else SKIN


def rose_bust(f, x, y, w, h):
    if f == 'front' and x == 3:
        return SKIN if y < 2 else BLK
    if f == 'top':
        return SKIN if x == 3 else BLK
    return BLK_HI if (f == 'front' and y == 0) else BLK


def rose_skirt(f, x, y, w, h):
    if f == 'top':
        return None
    if y == h - 1:
        return GOLD
    c = BLK_HI if (x % 3 == 0) else BLK
    # 오른쪽 옆트임
    if f == 'left' and x == 1 and y >= 1:
        return SKIN
    return c


def rose_arm(f, x, y, w, h):
    if y == 9:
        return GOLD
    if f == 'bottom':
        return SKIN_D
    return SKIN


def rose_leg(f, x, y, w, h):
    if y >= 10:
        return BLK   # 구두
    if f == 'bottom':
        return BLK
    return SKIN if y >= 6 else BLK


def rose():
    m = Npc('rose')
    m.add('head', 'face', -4, -8, -4, 8, 8, 8, rose_head)
    m.add('hat', 'hair', -4, -8, -4, 8, 8, 8, rose_hat, grow=0.5)
    m.add('head', 'hair_long', -4.5, -6, 4.2, 9, 16, 1, rose_long)
    m.add('head', 'lock_r', -5.2, -5, -3.2, 1, 12, 2, rose_lock)
    m.add('head', 'lock_l', 4.2, -5, -3.2, 1, 12, 2, rose_lock)
    m.add('head', 'card', 2.6, -8.2, -4.9, 2, 3, 1, rose_card, pivot=(3.6, -6.7, -4.4), rot=(0, 0, 0.3))
    m.add('body', 'torso', -4, 0, -2, 8, 12, 4, rose_torso)
    m.add('body', 'bust', -3.5, 2.5, -3.2, 7, 3, 2, rose_bust)
    m.add('body', 'skirt', -4.5, 10, -2.5, 9, 9, 5, rose_skirt)
    m.add('right_arm', 'arm', -2, -2, -2, 3, 12, 4, rose_arm)
    m.add('left_arm', 'arm', -1, -2, -2, 3, 12, 4, rose_arm)
    m.add('right_leg', 'leg', -2, 0, -2, 4, 12, 4, rose_leg)
    m.add('left_leg', 'leg', -2, 0, -2, 4, 12, 4, rose_leg)
    return m


# ───────────────────────── 피에레트 (0.11.0) ─────────────────────────
P_W, P_W2, P_B, P_B2 = hexc('#f2efea'), hexc('#c9c3bc'), hexc('#26242d'), hexc('#111016')
P_RED, P_RED2 = hexc('#cf2035'), hexc('#8f1424')


def p_hair_px(x, y, w, h, left_white):
    a, b = (P_W, P_W2) if left_white else (P_B, P_B2)
    return mix(a, b, (0.0, 0.25, 0.1, 0.4)[(x * 3 + y) % 4])


def pier_head(f, x, y, w, h):
    if f != 'front':
        return SKIN_D if f == 'bottom' else SKIN
    eye_l = {3: {1: 'K', 2: 'K'}, 4: {1: 'W', 2: 'I'}, 5: {1: 'D', 2: 'I'}}
    eye_r = {3: {5: 'K', 6: 'K'}, 4: {5: 'I', 6: 'W'}, 5: {5: 'I', 6: 'D'}}
    for e in (eye_l, eye_r):
        k = e.get(y, {}).get(x)
        if k:
            return {'K': hexc('#1b1a21'), 'W': WHITE, 'I': hexc('#d8283c'), 'D': hexc('#6a0d18')}[k]
    if (x, y) in ((5, 6), (5, 7)):
        return hexc('#1b1a21')   # 눈 밑 다이아 무늬
    if y == 7 and x in (2, 3, 4):
        return hexc('#c4374a') if x != 3 else hexc('#ffffff')   # 웃는 입
    if y == 2:
        return mix(SKIN, SKIN_D, 0.5)
    return SKIN


def pier_hat(f, x, y, w, h):
    # 보는 사람 왼쪽 = 엔티티 오른쪽(-x) 흰색, 오른쪽 검정
    if f == 'front':
        return p_hair_px(x, y, w, h, x < 4) if y < 2 or (y < 3 and x % 3 == 1) else None
    if f == 'right':
        return p_hair_px(x, y, w, h, True)
    if f == 'left':
        return p_hair_px(x, y, w, h, False)
    if f == 'back':
        return p_hair_px(x, y, w, h, x >= 4)
    if f == 'top':
        return p_hair_px(x, y, w, h, x < 4)
    return None


def pier_bob(left_white):
    def p(f, x, y, w, h):
        return p_hair_px(x, y, w, h, left_white)
    return p


def pier_tophat(f, x, y, w, h):
    if f in ('front', 'back', 'left', 'right') and y == h - 2:
        return P_RED
    return hexc('#1c1b22')


def harlequin(f, x, y, w, h):
    u, v = (x + y) // 2, (x - y + 40) // 2
    return P_RED if (u + v) % 2 == 0 else P_B


def pier_torso(f, x, y, w, h):
    if y <= 1:
        return WHITE if (x + y) % 2 == 0 else hexc('#ddd6cf')   # 주름 깃
    if f == 'front' and y <= 4 and x in (3, 4):
        return SKIN
    if y == 11:
        return GOLD
    return harlequin(f, x, y, w, h)


def pier_ruff(f, x, y, w, h):
    if f == 'top':
        return None
    return WHITE if (x % 2 == 0) else hexc('#ddd6cf')


def pier_arm(f, x, y, w, h):
    if y <= 3:
        return harlequin(f, x, y, w, h)   # 퍼프 소매
    if y >= 10:
        return WHITE   # 흰 장갑
    return SKIN


def pier_leg(f, x, y, w, h):
    if y >= 10:
        return hexc('#1c1b22') if y == 11 else P_RED   # 광대 신발
    return P_RED if (y // 2) % 2 == 0 else WHITE        # 줄무늬 스타킹


def pierrette():
    m = Npc('pierrette')
    m.add('head', 'face', -4, -8, -4, 8, 8, 8, pier_head)
    m.add('hat', 'hair', -4, -8, -4, 8, 8, 8, pier_hat, grow=0.5)
    m.add('head', 'bob_r', -5.0, -5, -3.5, 1, 6, 7, pier_bob(True))
    m.add('head', 'bob_l', 4.0, -5, -3.5, 1, 6, 7, pier_bob(False))
    m.add('head', 'tophat_brim', 0.5, -9.0, -2.5, 5, 1, 5, pier_tophat, pivot=(3, -8.5, 0), rot=(0, 0, 0.25))
    m.add('head', 'tophat', 1.5, -13.0, -1.5, 3, 4, 3, pier_tophat, pivot=(3, -8.5, 0), rot=(0, 0, 0.25))
    m.add('body', 'torso', -4, 0, -2, 8, 12, 4, pier_torso)
    m.add('body', 'ruff', -5, -0.5, -3, 10, 2, 6, pier_ruff)
    m.add('right_arm', 'arm', -2, -2, -2, 3, 12, 4, pier_arm)
    m.add('left_arm', 'arm', -1, -2, -2, 3, 12, 4, pier_arm)
    m.add('right_leg', 'leg', -2, 0, -2, 4, 12, 4, pier_leg)
    m.add('left_leg', 'leg', -2, 0, -2, 4, 12, 4, pier_leg)
    return m


def main():
    models = [rose(), pierrette()]
    parts = []
    for m in models:
        m.pack()
        m.texture()
        parts.append(m.java())
    with open(JAVA, 'w', encoding='utf-8') as fh:
        fh.write('''package com.snolred.cobblecasino.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** tools/npc_models.py 가 만든 딜러 NPC 모델. 직접 고치지 말 것. */
public final class NpcModels {
    private NpcModels() {}

''' + '\n\n'.join(parts) + '\n}\n')
    print('NPC 모델 생성 완료')


if __name__ == '__main__':
    main()

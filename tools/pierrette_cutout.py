"""0.11.1 피에레트 초상 (PRT_1, 2, 5, 10, 14, 22): 흰 배경만 지우고 안쪽은 하나도 투명하게 만들지 않는다.
- 로제 0.9.1 과 같은 방법: 테두리에서 이어진 거의 흰색(채도 낮음)만 배경. 선화 틈으로 새지 않게 2px 깎은 뒤 이어진 것만 고르고 되살린다.
- 피에레트는 은발 · 흰 주름 깃 · 밝은 피부가 많아서, 로제 때 쓴 '머리카락 사이 흰 틈' 지우기는 하지 않는다 (안쪽 흰색은 전부 그대로).
- 쓰는 법: python3 tools/pierrette_cutout.py 원본.png 결과.png 얼굴가운데x 160
  표정: idle=PRT_10, happy=PRT_2, deal=PRT_1, smug=PRT_14, sulk=PRT_5, shock=PRT_22 (textures/gui/pierrette/*.png)"""
import sys, numpy as np
from PIL import Image
from scipy import ndimage

src, dst, cx, out = sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4])
im = np.asarray(Image.open(src).convert('RGB')).astype(np.float32)
h, w, _ = im.shape
mn = im.min(2); mx = im.max(2); sat = mx - mn
white = (mn >= 236) & (sat <= 14)
core = ndimage.binary_erosion(white, iterations=2, border_value=1)
lab, n = ndimage.label(core)
border = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
seed = np.isin(lab, list(border))
# 깎은 씨앗에서 흰 영역 안으로만 다시 퍼진다 (선화 틈 2px 이하는 못 넘음)
bg = seed.copy()
for _ in range(6):
    nb = ndimage.binary_dilation(bg) & white
    if (nb == bg).all():
        break
    bg = nb
# 머리카락 사이에 갇힌 흰 틈: 가는 머리카락을 걷어 낸 몸 윤곽(얼굴 · 머리 덩어리 · 어깨 · 손) 밖에 있으면 배경
solid = ndimage.binary_opening(~white, structure=np.ones((3, 3)), iterations=4)
lab3, n3 = ndimage.label(solid)
if n3:
    sizes3 = ndimage.sum(np.ones_like(lab3), lab3, range(n3 + 1))
    solid = (lab3 > 0) & (sizes3[lab3] > 4000)
solid = ndimage.binary_fill_holes(solid)
fg = ~bg
# 가장자리: 배경 쪽 2px 띠만 반투명
d = ndimage.distance_transform_edt(bg)
band = bg & (d <= 2.0)
a = np.where(fg, 1.0, 0.0)
a_band = np.clip((250 - mn) / 45.0, 0, 1) * np.clip(2.6 - d, 0, 1)
a = np.where(band, np.maximum(a, a_band), a)
_, idx = ndimage.distance_transform_edt(bg, return_indices=True)
near = im[idx[0], idx[1]]
rgb = np.where(band[..., None], near, im)
rgba = np.dstack([rgb, a * 255]).astype(np.uint8)
img = Image.fromarray(rgba, 'RGBA')
S = 680
x0 = max(0, min(w - S, cx - S // 2))
img = img.crop((x0, 0, x0 + S, S))
# 알파를 곱한 뒤 줄여서 가장자리에 검은 · 흰 테가 안 생기게
arr = np.asarray(img).astype(np.float32) / 255
pm = arr.copy(); pm[..., :3] *= pm[..., 3:4]
small = np.stack([np.asarray(Image.fromarray((pm[..., c] * 255).astype(np.uint8)).resize((out, out), Image.LANCZOS)).astype(np.float32) / 255 for c in range(4)], -1)
al = small[..., 3:4]
col = np.where(al > 1e-3, small[..., :3] / np.maximum(al, 1e-3), 0)
res = np.concatenate([np.clip(col, 0, 1), np.clip(al, 0, 1)], -1)
Image.fromarray((res * 255 + 0.5).astype(np.uint8), 'RGBA').save(dst, optimize=True)
print(dst, 'bg', bg.mean().round(3))

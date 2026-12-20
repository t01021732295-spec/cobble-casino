"""흰 배경만 지우고 피부 · 손의 밝은 부분은 그대로 둔다.
- 배경 = 테두리에서 이어진 거의 흰색(채도 낮음)만. 선화 틈으로 새지 않게 2px 깎은 뒤 이어진 것만 고르고 되살린다.
- 머리카락 사이에 갇힌 흰 틈은 둘레가 거의 다 진한 빨간 머리일 때만 배경으로 본다.
- 안쪽 픽셀은 알파 1 그대로 (색을 건드리지 않음). 바깥 1~2px 만 흰색 정도로 알파를 주고 색은 가장 가까운 안쪽 색으로."""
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
lab2, n2 = ndimage.label(white & ~bg)
objs = ndimage.find_objects(lab2)
R, G, B = im[..., 0], im[..., 1], im[..., 2]
for i in range(1, n2 + 1):
    sl = objs[i - 1]
    y0, y1 = max(0, sl[0].start - 3), min(h, sl[0].stop + 3)
    x0, x1 = max(0, sl[1].start - 3), min(w, sl[1].stop + 3)
    comp = lab2[y0:y1, x0:x1] == i
    ring = ndimage.binary_dilation(comp, iterations=3) & ~comp & ~white[y0:y1, x0:x1]
    if ring.sum() < 4:
        continue
    rr, gg, bb = R[y0:y1, x0:x1][ring], G[y0:y1, x0:x1][ring], B[y0:y1, x0:x1][ring]
    darkf = (np.maximum(np.maximum(rr, gg), bb) < 110).mean()
    pinkf = ((bb >= gg) & (rr > gg + 10)).mean()   # 머리카락: 분홍 · 진홍 (파랑 >= 초록)
    peachf = ((gg > bb + 3) & (rr > gg)).mean()     # 피부: 살구색 (초록 > 파랑)
    if darkf < 0.55 and pinkf > 0.5 and peachf < 0.12:
        bg[y0:y1, x0:x1] |= comp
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

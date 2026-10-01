#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
墨云天气 —— 程序化天空纹理生成器 (v1.9.12)
================================================
用 FBM/Perlin 噪声程序化生成"真实天空渲染引擎"所需的全部纹理，
替代 ColorOS 天气引擎的专有美术资源，避免版权风险。

输出 (app/src/main/assets/sky/)：
  cloud_puff.png   体积积云 sprite   (RGBA, 内部明暗 + 蓬松 alpha)
  cloud_layer.png  厚重层云/雨云 sprite
  noise.png        可平铺 FBM 噪声   (GL 端 UV 位移用)
  rain_streak.png  真实雨条纹理      (竖直拉长)
  snowflake.png    雪花晶体
  hail.png         冰晶圆球
  dither.png       有序抖动噪声       (渐变色带去带)
  glow.png         径向柔光           (日月/闪电/雾)
  star.png         星点

依赖: pillow, numpy
"""
import os
import math
import numpy as np
from PIL import Image, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "sky")
os.makedirs(OUT, exist_ok=True)


# ----------------------------------------------------------------------
# 噪声工具
# ----------------------------------------------------------------------
def _lerp(a, b, t):
    return a + (b - a) * t


def _smooth(t):
    return t * t * (3.0 - 2.0 * t)


def value_noise(width, height, cells, seed=0, tileable=True):
    """可平铺的 value noise。cells 为网格单元数。"""
    rng = np.random.RandomState(seed)
    gw, gh = cells, cells
    grid = rng.rand(gh + 1, gw + 1).astype(np.float32)
    if tileable:
        grid[-1, :] = grid[0, :]
        grid[:, -1] = grid[:, 0]

    xs = np.linspace(0, gw, width, endpoint=False, dtype=np.float32)
    ys = np.linspace(0, gh, height, endpoint=False, dtype=np.float32)
    x0 = np.floor(xs).astype(np.int32)
    y0 = np.floor(ys).astype(np.int32)
    tx = _smooth(xs - x0)
    ty = _smooth(ys - y0)

    x1 = (x0 + 1)
    y1 = (y0 + 1)
    g00 = grid[np.ix_(y0, x0)]
    g10 = grid[np.ix_(y0, x1)]
    g01 = grid[np.ix_(y1, x0)]
    g11 = grid[np.ix_(y1, x1)]
    a = _lerp(g00, g10, tx[None, :])
    b = _lerp(g01, g11, tx[None, :])
    return _lerp(a, b, ty[:, None])


def fbm(width, height, octaves=6, base_cells=4, seed=0, tileable=True, gain=0.5, lac=2.0):
    total = np.zeros((height, width), np.float32)
    amp = 1.0
    norm = 0.0
    cells = base_cells
    for o in range(octaves):
        total += amp * value_noise(width, height, max(1, int(cells)), seed + o * 131, tileable)
        norm += amp
        amp *= gain
        cells *= lac
    return total / max(norm, 1e-6)


def to_img(arr01, mode="L"):
    a = np.clip(arr01, 0.0, 1.0)
    if mode == "RGBA":
        return Image.fromarray((a * 255).astype(np.uint8), "RGBA")
    return Image.fromarray((a * 255).astype(np.uint8), "L")


# ----------------------------------------------------------------------
# 1. 体积云 sprite
# ----------------------------------------------------------------------
def make_cloud_puff(size=256, seed=7, puffy=1.0, dark_bottom=0.55):
    """生成蓬松体积云：多个 FBM 叠加，顶部亮、底部带灰影，alpha 由密度决定。"""
    n1 = fbm(size, size, octaves=5, base_cells=3, seed=seed)
    n2 = fbm(size, size, octaves=6, base_cells=6, seed=seed + 999)
    density = 0.62 * n1 + 0.38 * n2

    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    cx, cy = (size - 1) / 2.0, (size - 0.5) / 2.0
    r = np.sqrt(((xx - cx) / cx) ** 2 + ((yy - cy) / cy) ** 2) / 1.4142

    # 圆形羽化 + 蓬松度
    body = np.clip(1.0 - (r ** (2.0 / max(puffy, 0.35))) * 1.15, 0.0, 1.0)
    density = density * body
    alpha = np.clip((density - 0.16) * 2.1, 0.0, 1.0) ** 0.85
    alpha = np.array(Image.fromarray((alpha * 255).astype(np.uint8), "L")
                     .filter(ImageFilter.GaussianBlur(size * 0.012))) / 255.0

    # 内部明暗：上方受光更亮，下方带灰
    height_norm = (1.0 - yy / size)  # 1 顶 0 底
    top_light = 0.74 + 0.30 * height_norm
    shade = np.clip(0.88 + 0.24 * n2, 0.0, 1.30)
    lum = np.clip(top_light * shade, 0.0, 1.0)
    # 底部压暗（保留一定体积极灰，但不至于发黑）
    lum *= np.clip(1.0 - dark_bottom * 0.55 * (1.0 - height_norm) ** 1.5, 0.62, 1.0)
    # 顶部受光高点提亮
    lum = np.clip(lum + 0.12 * np.clip(height_norm - 0.4, 0, 1), 0.0, 1.0)

    rgb = np.stack([lum * 1.0, lum * 1.0, np.clip(lum * 1.03, 0, 1)], axis=-1)  # 微冷白
    out = np.concatenate([rgb, alpha[..., None]], axis=-1)
    return Image.fromarray(np.clip(out * 255, 0, 255).astype(np.uint8), "RGBA")


def make_cloud_layer(size=256, seed=21):
    """厚重层云/雨云：更满、更灰、边缘更碎。"""
    base = make_cloud_puff(size=size, seed=seed, puffy=1.35, dark_bottom=0.7)
    arr = np.asarray(base).astype(np.float32) / 255.0
    # 整体降低亮度并偏冷灰
    arr[..., 0] *= 0.74
    arr[..., 1] *= 0.77
    arr[..., 2] *= 0.82
    # alpha 更实
    arr[..., 3] = np.clip(arr[..., 3] * 1.25, 0.0, 1.0)
    return Image.fromarray(np.clip(arr * 255, 0, 255).astype(np.uint8), "RGBA")


# ----------------------------------------------------------------------
# 2. 可平铺噪声 (GL 端 UV 位移)
# ----------------------------------------------------------------------
def make_noise(size=256, seed=3):
    n = fbm(size, size, octaves=5, base_cells=4, seed=seed)
    n = np.clip((n - n.min()) / (n.max() - n.min() + 1e-6), 0, 1)
    return to_img(n, "L")


# ----------------------------------------------------------------------
# 3. 雨条
# ----------------------------------------------------------------------
def make_rain_streak(w=64, h=256, seed=5):
    """竖直拉长、上淡下实的雨条，带轻微高光。"""
    arr = np.zeros((h, w, 4), np.float32)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    cx = w / 2.0
    # 水平高斯（中间亮）
    hprofile = np.exp(-((xx - cx) ** 2) / (2 * (w * 0.13) ** 2))
    # 垂直：顶部淡出、底部实、末端小圆头
    t = yy / (h - 1)
    vprofile = np.clip((t ** 0.6), 0, 1)
    vprofile *= (1.0 - np.exp(-t * 12))  # 顶部淡入
    vprofile = np.clip(vprofile, 0, 1)
    head = np.exp(-(((xx - cx) / (w * 0.16)) ** 2 + ((yy - (h * 0.96)) / (w * 0.16)) ** 2))
    alpha = np.clip(hprofile * vprofile + head * 0.9, 0, 1)
    # 核心更实
    core = np.exp(-((xx - cx) ** 2) / (2 * (w * 0.05) ** 2))
    alpha = np.clip(alpha * (0.55 + 0.45 * core), 0, 1)
    arr[..., 0] = 0.90
    arr[..., 1] = 0.94
    arr[..., 2] = 1.00
    arr[..., 3] = alpha
    return Image.fromarray(np.clip(arr * 255, 0, 255).astype(np.uint8), "RGBA")


# ----------------------------------------------------------------------
# 4. 雪花
# ----------------------------------------------------------------------
def make_snowflake(size=128, seed=9):
    """六芒雪晶 + 柔和外晕。"""
    img = np.zeros((size, size, 4), np.float32)
    cx = cy = (size - 1) / 2.0
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    # 径向柔晕
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (size / 2.0)
    halo = np.clip(1.0 - r, 0, 1) ** 2
    # 六条主枝
    ang = np.arctan2(yy - cy, xx - cx)
    radius = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
    spokes = np.zeros_like(halo)
    for k in range(6):
        a0 = k * math.pi / 3.0
        # 与主枝方向的角差（取最近）
        d = np.abs(((ang - a0 + math.pi / 2) % math.pi) - math.pi / 2)
        line = np.exp(-(d ** 2) / (2 * 0.045 ** 2))
        # 只在中段亮
        seg = np.clip(1.0 - np.abs(radius - size * 0.30) / (size * 0.26), 0, 1)
        spokes = np.maximum(spokes, line * seg)
        # 分叉小枝
        for frac in (0.45, 0.68):
            by = size * 0.22 * frac
            for s in (-1, 1):
                ba = a0 + s * 0.9
                bx = cx + math.cos(a0) * by
                byy = cy + math.sin(a0) * by
                ex = bx + math.cos(ba) * size * 0.10
                ey = byy + math.sin(ba) * size * 0.10
                # 点到线段距离
                vx, vy = ex - bx, ey - byy
                wx, wy = xx - bx, yy - byy
                tt = np.clip((wx * vx + wy * vy) / (vx * vx + vy * vy + 1e-6), 0, 1)
                px, py = bx + tt * vx, byy + tt * vy
                dist = np.sqrt((xx - px) ** 2 + (yy - py) ** 2)
                branch = np.exp(-(dist ** 2) / (2 * (size * 0.012) ** 2))
                spokes = np.maximum(spokes, branch * 0.85)
    alpha = np.clip(spokes * 0.95 + halo * 0.35, 0, 1)
    arr = np.ones((size, size, 4), np.float32)
    arr[..., 3] = alpha
    return Image.fromarray(np.clip(arr * 255, 0, 255).astype(np.uint8), "RGBA")


# ----------------------------------------------------------------------
# 5. 冰晶 (冰雹)
# ----------------------------------------------------------------------
def make_hail(size=96, seed=11):
    """半透明冰核 + 亮边球。"""
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    cx = cy = (size - 1) / 2.0
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (size / 2.0)
    core = np.clip(1.0 - (r / 0.72) ** 2, 0, 1) ** 0.7
    rim = np.exp(-((r - 0.82) ** 2) / (2 * 0.09 ** 2))
    # 高光
    hl = np.exp(-(((xx - cx + size * 0.16) ** 2 + (yy - cy + size * 0.18) ** 2)) / (2 * (size * 0.11) ** 2))
    alpha = np.clip(core * 0.72 + rim * 0.85, 0, 1)
    lum = np.clip(0.72 + 0.35 * core + 0.5 * hl, 0, 1)
    arr = np.stack([lum * 0.88, lum * 0.94, np.clip(lum * 1.0, 0, 1)], axis=-1)
    arr = np.concatenate([arr, alpha[..., None]], axis=-1)
    return Image.fromarray(np.clip(arr * 255, 0, 255).astype(np.uint8), "RGBA")


# ----------------------------------------------------------------------
# 6. dither / 去色带噪声
# ----------------------------------------------------------------------
def make_dither(size=128, seed=17):
    """47x47 Bayer 有序抖动 + 高频白噪声混合，用于打散渐变色带。"""
    bayer8 = np.array([
        [0, 32, 8, 40, 2, 34, 10, 42],
        [48, 16, 56, 24, 50, 18, 58, 26],
        [12, 44, 4, 36, 14, 46, 6, 38],
        [60, 28, 52, 20, 62, 30, 54, 22],
        [3, 35, 11, 43, 1, 33, 9, 41],
        [51, 19, 59, 27, 49, 17, 57, 25],
        [15, 47, 7, 39, 13, 45, 5, 37],
        [63, 31, 55, 23, 61, 29, 53, 21],
    ], np.float32) / 64.0
    tile = np.tile(bayer8, (size // 8 + 1, size // 8 + 1))[:size, :size]
    rng = np.random.RandomState(seed)
    white = rng.rand(size, size).astype(np.float32)
    n = np.clip(0.6 * tile + 0.4 * white, 0, 1)
    return to_img(n, "L")


# ----------------------------------------------------------------------
# 7. 柔光
# ----------------------------------------------------------------------
def make_glow(size=256, power=2.4):
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    cx = cy = (size - 1) / 2.0
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (size / 2.0)
    a = np.clip(1.0 - r, 0, 1) ** power
    arr = np.ones((size, size, 4), np.float32)
    arr[..., 3] = a
    return Image.fromarray(np.clip(arr * 255, 0, 255).astype(np.uint8), "RGBA")


# ----------------------------------------------------------------------
# 8. 星点
# ----------------------------------------------------------------------
def make_star(size=64):
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    cx = cy = (size - 1) / 2.0
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (size / 2.0)
    core = np.clip(1.0 - (r / 0.18) ** 2, 0, 1)
    halo = np.clip(1.0 - r, 0, 1) ** 3
    a = np.clip(core + halo * 0.6, 0, 1)
    arr = np.ones((size, size, 4), np.float32)
    arr[..., 3] = a
    return Image.fromarray(np.clip(arr * 255, 0, 255).astype(np.uint8), "RGBA")


def main():
    items = {
        "cloud_puff.png": lambda: make_cloud_puff(256, seed=7, puffy=1.0, dark_bottom=0.45),
        "cloud_puff2.png": lambda: make_cloud_puff(256, seed=53, puffy=1.2, dark_bottom=0.55),
        "cloud_layer.png": lambda: make_cloud_layer(256, seed=21),
        "noise.png": lambda: make_noise(256, seed=3),
        "rain_streak.png": lambda: make_rain_streak(64, 256, seed=5),
        "snowflake.png": lambda: make_snowflake(128, seed=9),
        "hail.png": lambda: make_hail(96, seed=11),
        "dither.png": lambda: make_dither(128, seed=17),
        "glow.png": lambda: make_glow(256, power=2.4),
        "star.png": lambda: make_star(64),
    }
    for name, fn in items.items():
        img = fn()
        p = os.path.join(OUT, name)
        img.save(p)
        print("saved", name, img.size, img.mode)


if __name__ == "__main__":
    main()

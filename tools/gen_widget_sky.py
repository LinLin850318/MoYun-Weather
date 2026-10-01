#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
墨云天气 —— 小组件真实天空背景预渲染器 (v1.9.12)
====================================================
为每个天气类型/时段渲染一张"照片级"天空位图，作为桌面小组件的静态底图。
这样**桌面渲染的第一帧即完整天空**，不再出现「透明粒子层导致空白/报废」的问题；
animation-list 动效退化为可选增强。

输出到 app/src/main/res/drawable-nodpi/widget_sky_<name>.png
（预渲染尺寸 720x400，带圆角由 layout 的 ForegroundCompat/corners 处理，
  这里直接把圆角烘焙进位图，避免个别桌面不裁剪圆角）

依赖: pillow, numpy
"""
import os
import math
import numpy as np
from PIL import Image, ImageFilter, ImageDraw

HERE = os.path.dirname(__file__)
SKY = os.path.join(HERE, "..", "app", "src", "main", "assets", "sky")
OUT = os.path.join(HERE, "..", "app", "src", "main", "res", "drawable-nodpi")
os.makedirs(OUT, exist_ok=True)

W, H = 720, 400
RADIUS = 44  # 圆角半径(px @720宽)


def _load(name):
    return Image.open(os.path.join(SKY, name)).convert("RGBA")


def _radial_light(size, cx, cy, radius, strength):
    """生成一张径向光晕 mask。size=(W,H)"""
    w, h = size
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / max(radius, 1e-3)
    m = np.clip(1.0 - r, 0, 1) ** 2 * strength
    return m


def render_sky(stops, clouds, night=False, sun=None, moon=None, rain=False,
               snow=False, fog=False, star=False, dither=1.2, cloud_tint=None,
               cloud_shadow=0.0):
    """
    stops: [(pos0..1, (r,g,b)), ...] 从顶到底
    clouds: [(cx,cy,size,alpha,texname,rot), ...] 归一化坐标
    """
    # 1) 竖直多档渐变
    ys = np.linspace(0, 1, H, dtype=np.float32)
    colrow = np.zeros((H, 3), np.float32)
    for i in range(len(stops) - 1):
        p0, c0 = stops[i]
        p1, c1 = stops[i + 1]
        mask = (ys >= p0) & (ys <= p1)
        t = np.clip((ys - p0) / max(p1 - p0, 1e-6), 0, 1)[:, None]
        colrow[mask] = (np.array(c0, np.float32)[None, :] * (1 - t)
                        + np.array(c1, np.float32)[None, :] * t)[mask]
    img = np.repeat(colrow[:, None, :], W, axis=1)

    # 2) 轻噪声去色带
    rng = np.random.RandomState(7)
    img += (rng.rand(H, W, 1).astype(np.float32) - 0.5) * (dither / 255.0)

    base = Image.fromarray(np.clip(img * 255, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    # 3) 太阳/月亮光晕
    if sun is not None:
        lx = _radial_light((W, H), sun[0] * W, sun[1] * H, W * 0.55, 0.9)
        glow = np.zeros((H, W, 4), np.float32)
        glow[..., 0] = 1.0; glow[..., 1] = 0.92; glow[..., 2] = 0.72
        glow[..., 3] = np.clip(lx * 0.55, 0, 1)
        base.alpha_composite(Image.fromarray(np.clip(glow * 255, 0, 255).astype(np.uint8), "RGBA"))
    if moon is not None:
        lx = _radial_light((W, H), moon[0] * W, moon[1] * H, W * 0.30, 0.8)
        glow = np.zeros((H, W, 4), np.float32)
        glow[..., 0] = 0.92; glow[..., 1] = 0.95; glow[..., 2] = 1.0
        glow[..., 3] = np.clip(lx * 0.5, 0, 1)
        base.alpha_composite(Image.fromarray(np.clip(glow * 255, 0, 255).astype(np.uint8), "RGBA"))

    # 4) 星星
    if star:
        for _ in range(90):
            sx = rng.randint(0, W); sy = rng.randint(0, int(H * 0.6))
            b = rng.uniform(0.4, 1.0)
            d = ImageDraw.Draw(base)
            d.ellipse([sx, sy, sx + 1, sy + 1], fill=(int(255 * b), int(255 * b), int(255 * b), int(200 * b)))

    # 5) 体积云（多层）— 用"云团簇"参数展开为多片重叠云，避免离散圆块感
    rng2 = np.random.RandomState(1234)
    for (cx, cy, size, alpha, tex, rot) in clouds:
        cluster = max(3, int(size / 60))
        for k in range(cluster):
            jitter_x = rng2.uniform(-0.5, 0.5) * size / W
            jitter_y = rng2.uniform(-0.4, 0.4) * size / H
            sub_size = size * rng2.uniform(0.55, 1.05)
            sub_alpha = alpha * rng2.uniform(0.6, 1.0)
            sub_rot = rot + rng2.uniform(-0.3, 0.3)
            puff = _load(tex)
            s = int(sub_size)
            puff = puff.resize((s, s), Image.LANCZOS)
            if abs(sub_rot) > 0.01:
                puff = puff.rotate(math.degrees(sub_rot), resample=Image.BICUBIC, expand=True)
            a = np.asarray(puff).astype(np.float32).copy()
            a[..., 3] *= sub_alpha
            # 云底阴影：越靠下越暗（增强体积感）
            if cloud_shadow > 0:
                hgt = np.linspace(1.0, 0.55, puff.height, dtype=np.float32)[:, None]
                factor = 1.0 - (1.0 - hgt) * cloud_shadow
                a[..., 0] *= factor; a[..., 1] *= factor; a[..., 2] *= factor
            # 云整体着色（夜间压暗偏蓝）
            if cloud_tint is not None:
                tr, tg, tb = cloud_tint
                a[..., 0] *= tr; a[..., 1] *= tg; a[..., 2] *= tb
            puff = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")
            px = int((cx + jitter_x) * W - puff.width / 2)
            py = int((cy + jitter_y) * H - puff.height / 2)
            base.alpha_composite(puff, (px, py))

    # 6) 雨/雪
    if rain:
        arr = np.asarray(base).astype(np.float32)
        for _ in range(260):
            x = rng.randint(0, W); y = rng.randint(0, H)
            L = rng.randint(14, 34)
            slant = rng.randint(-4, 2)
            a = rng.uniform(0.18, 0.5)
            for t in range(L):
                px = x + int(slant * t / L); py = y + t
                if 0 <= px < W and 0 <= py < H:
                    arr[py, px, :3] = arr[py, px, :3] * (1 - a) + np.array([210, 224, 240]) * a
        base = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    if snow:
        d = ImageDraw.Draw(base)
        for _ in range(160):
            x = rng.randint(0, W); y = rng.randint(0, H)
            r = rng.uniform(1.2, 3.2)
            a = int(rng.uniform(120, 230))
            d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, a))
    if fog:
        fogm = np.zeros((H, W, 4), np.float32)
        fogm[..., :3] = 0.86
        fogm[..., 3] = np.linspace(0.05, 0.42, H)[:, None]
        base.alpha_composite(Image.fromarray(np.clip(fogm * 255, 0, 255).astype(np.uint8), "RGBA"))

    # 7) 圆角
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], radius=RADIUS, fill=255)
    base.putalpha(mask)
    return base


def C(hexstr):
    h = hexstr.lstrip("#")
    return (int(h[0:2], 16) / 255.0, int(h[2:4], 16) / 255.0, int(h[4:6], 16) / 255.0)


# ---- 各天气的天空定义（取色参考三张参考图）----
def sky_sunny():
    stops = [(0.0, C("2E7BD6")), (0.35, C("5FA3E8")), (0.68, C("A6CBEF")), (1.0, C("DCEBF8"))]
    clouds = [
        (0.16, 0.28, 300, 0.95, "cloud_puff.png", 0.05),
        (0.55, 0.20, 340, 0.9, "cloud_puff2.png", -0.06),
        (0.88, 0.38, 260, 0.85, "cloud_puff.png", 0.1),
        (0.38, 0.60, 380, 0.7, "cloud_puff2.png", 0.02),
    ]
    return render_sky(stops, clouds, sun=(0.82, 0.14), cloud_shadow=0.35)


def sky_cloudy():
    stops = [(0.0, C("3E7FD6")), (0.34, C("6FA6E6")), (0.66, C("A9CBEF")), (1.0, C("D6E6F5"))]
    clouds = [
        (0.16, 0.30, 360, 0.98, "cloud_puff.png", 0.04),
        (0.50, 0.22, 340, 0.95, "cloud_puff2.png", -0.05),
        (0.82, 0.42, 340, 0.95, "cloud_puff.png", 0.08),
        (0.30, 0.66, 420, 0.9, "cloud_puff2.png", 0.0),
        (0.72, 0.74, 360, 0.85, "cloud_puff.png", 0.0),
        (1.0, 0.60, 300, 0.8, "cloud_puff2.png", 0.0),
    ]
    return render_sky(stops, clouds, sun=(0.78, 0.12), cloud_shadow=0.4)


def sky_overcast():
    stops = [(0.0, C("5C6672")), (0.4, C("78828E")), (0.7, C("9AA3AD")), (1.0, C("B4BBC3"))]
    clouds = [
        (0.30, 0.22, 420, 0.9, "cloud_layer.png", 0.0),
        (0.75, 0.36, 400, 0.85, "cloud_layer.png", 0.06),
        (0.45, 0.62, 460, 0.8, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds)


def sky_rain():
    stops = [(0.0, C("414D5C")), (0.38, C("566577")), (0.68, C("71818F")), (1.0, C("8B99A4"))]
    clouds = [
        (0.28, 0.20, 460, 0.95, "cloud_layer.png", 0.0),
        (0.70, 0.30, 440, 0.9, "cloud_layer.png", 0.04),
        (0.48, 0.58, 480, 0.85, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, rain=True)


def sky_thunder():
    stops = [(0.0, C("2C3340")), (0.4, C("3E4757")), (0.7, C("5A6470")), (1.0, C("76808C"))]
    clouds = [
        (0.30, 0.18, 480, 0.96, "cloud_layer.png", 0.0),
        (0.72, 0.30, 450, 0.92, "cloud_layer.png", 0.05),
        (0.45, 0.60, 500, 0.88, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, rain=True)


def sky_snow():
    stops = [(0.0, C("7E8EA0")), (0.4, C("95A3B3")), (0.7, C("B0BCC8")), (1.0, C("CED7DF"))]
    clouds = [
        (0.28, 0.26, 400, 0.85, "cloud_layer.png", 0.0),
        (0.70, 0.40, 380, 0.8, "cloud_layer.png", 0.05),
        (0.45, 0.66, 420, 0.75, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, snow=True)


def sky_fog():
    stops = [(0.0, C("8A9099")), (0.4, C("9AA0A8")), (0.72, C("AEB3BA")), (1.0, C("C3C7CC"))]
    clouds = [(0.5, 0.5, 520, 0.6, "cloud_layer.png", 0.0)]
    return render_sky(stops, clouds, fog=True)


def sky_night():
    stops = [(0.0, C("141235")), (0.38, C("232052")), (0.7, C("37336C")), (1.0, C("5F5788"))]
    clouds = [
        (0.28, 0.28, 340, 0.30, "cloud_puff.png", 0.04),
        (0.70, 0.40, 320, 0.26, "cloud_puff2.png", -0.05),
        (0.95, 0.60, 300, 0.22, "cloud_puff.png", 0.06),
    ]
    return render_sky(stops, clouds, moon=(0.76, 0.18), star=True,
                      cloud_tint=(0.42, 0.46, 0.62), cloud_shadow=0.3)


def sky_clear():
    stops = [(0.0, C("2A78D8")), (0.4, C("56A0E8")), (0.72, C("9CC6EF")), (1.0, C("D6E8F8"))]
    clouds = [
        (0.22, 0.34, 280, 0.85, "cloud_puff.png", 0.05),
        (0.78, 0.44, 290, 0.8, "cloud_puff2.png", -0.04),
    ]
    return render_sky(stops, clouds, sun=(0.84, 0.13), cloud_shadow=0.35)


FACTORY = {
    "sunny": sky_sunny,
    "clear": sky_clear,
    "cloudy": sky_cloudy,
    "overcast": sky_overcast,
    "rain": sky_rain,
    "thunder": sky_thunder,
    "snow": sky_snow,
    "fog": sky_fog,
    "night": sky_night,
}


def main():
    for name, fn in FACTORY.items():
        img = fn()
        p = os.path.join(OUT, f"widget_sky_{name}.png")
        img.save(p)
        print("saved", os.path.basename(p), img.size)


if __name__ == "__main__":
    main()

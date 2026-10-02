#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
墨云天气 —— 小组件真实天空背景预渲染器 (v1.9.13)
====================================================
为每个天气类型渲染一张"照片级"天空位图，作为桌面小组件的静态底图。
桌面渲染的**第一帧即完整天气**（云层/雨雪/雾/闪电/流星期均烘焙进位图）。

v1.9.13 变更：
 1. **文字可读性 scrim**：每张位图烘焙「顶部暗化带 + 中心柔光暗化 + 底部轻暗化」，
    保证白色文字（城市/温度/天气词/逐小时行）在任何亮云背景上都能看清。
 2. **云层布局优化**：大团云只允许出现在上部与两侧，中央温度区不再被巨型云团覆盖。
 3. **新增天气天空**：sunset(夕阳) hail(冰雹) sandstorm(沙尘暴) frost(霜)
    thunderstorm(雷阵雨+闪电辉光) rain_light/rain_heavy(雨分级) haze(雾霾)
    meteor(流星雨) —— 覆盖用户要求的全部天气状态。

输出到 app/src/main/res/drawable-nodpi/widget_sky_<name>.png
依赖: pillow, numpy

v1.9.15 变更（组件背景随「时间」变化）：
  - 新增 `--phase {dawn,day,dusk,night}` / `--all-phases` 参数：
    为每个天气生成 4 个时段变体 widget_sky_<weather>_<phase>.png。
    时段天色调：dawn 粉橙 / day 对应天气色(即原图) / dusk 紫红橙 / night 深蓝黑。
  - **向后兼容**：不带任何参数时行为与旧版完全一致，仍生成无后缀的
    widget_sky_<name>.png 作为兜底文件（Kotlin 端 getIdentifier 找不到时段图时回退到此）。
  - 尺寸与现有一致（720x400 / 圆角 44）。
"""
import os
import argparse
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
    """径向光晕 mask。size=(W,H)，cx/cy 像素坐标。"""
    w, h = size
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / max(radius, 1e-3)
    m = np.clip(1.0 - r, 0, 1) ** 2 * strength
    return m


def _band_cloud(rng, cx, cy, size, alpha, tex, rot, cloud_tint, cloud_shadow,
                 y_lo, y_hi):
    """在 [y_lo,y_hi] 归一化范围内生成一团簇云，返回 (cx,cy,...) 展开后的 puff 列表。"""
    out = []
    cluster = max(3, int(size / 60))
    for _ in range(cluster):
        jx = rng.uniform(-0.5, 0.5) * size / W
        jy = rng.uniform(-0.35, 0.35) * size / H
        cy2 = min(max(cy + jy, y_lo), y_hi)   # 钳制在允许的纵向带内
        sub_size = size * rng.uniform(0.55, 1.0)
        sub_alpha = alpha * rng.uniform(0.6, 1.0)
        out.append((cx + jx, cy2, sub_size, sub_alpha, tex, rot + rng.uniform(-0.3, 0.3)))
    return out


def _stamp_cloud(base, rng, cx, cy, size, alpha, tex, rot, cloud_tint, cloud_shadow):
    """把单个云 puff 合成到 base。cx/cy 归一化。"""
    s = max(8, int(size))
    puff = _load(tex).resize((s, s), Image.LANCZOS)
    if abs(rot) > 0.01:
        puff = puff.rotate(math.degrees(rot), resample=Image.BICUBIC, expand=True)
    a = np.asarray(puff).astype(np.float32).copy()
    a[..., 3] *= alpha
    if cloud_shadow > 0:  # 云底阴影：越靠下越暗（体积感）
        hgt = np.linspace(1.0, 0.55, puff.height, dtype=np.float32)[:, None]
        factor = 1.0 - (1.0 - hgt) * cloud_shadow
        a[..., 0] *= factor; a[..., 1] *= factor; a[..., 2] *= factor
    if cloud_tint is not None:
        tr, tg, tb = cloud_tint
        a[..., 0] *= tr; a[..., 1] *= tg; a[..., 2] *= tb
    puff = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")
    px = int(cx * W - puff.width / 2)
    py = int(cy * H - puff.height / 2)
    base.alpha_composite(puff, (px, py))


def apply_scrim(img, top=0.50, center=0.16, bottom=0.26):
    """文字可读性 scrim：
    - 顶部 0→0.5H 线性暗化（城市/天气词区）
    - 中心(0.5,0.55) 柔性径向暗化（大号温度区）
    - 底部 1→0.78H 线性暗化（逐小时行区）
    """
    arr = np.asarray(img).astype(np.float32)
    ys = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]

    top_a = np.clip(1.0 - ys / 0.48, 0, 1) ** 1.4 * top
    bot_a = np.clip((ys - 0.76) / 0.24, 0, 1) ** 1.3 * bottom
    lin_a = np.maximum(top_a, bot_a)

    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    r = np.sqrt((xx - W * 0.5) ** 2 + (yy - H * 0.55) ** 2) / (W * 0.62)
    rad_a = (np.clip(1.0 - r, 0, 1) ** 2 * center)[..., None]

    dark = np.array([0.05, 0.08, 0.15], np.float32)
    a = np.clip(lin_a + rad_a, 0, 0.72)
    arr[..., :3] = arr[..., :3] * (1 - a) + dark * 255.0 * a
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")


def render_sky(stops, clouds, night=False, sun=None, moon=None, rain=False,
               snow=False, fog=False, star=False, dither=1.2, cloud_tint=None,
               cloud_shadow=0.0, scrim=True, dust=False, flash=None,
               meteors=False, hail=False, frost=False, cloud_band=(0.06, 0.85)):
    """
    stops: [(pos0..1, (r,g,b)), ...] 从顶到底
    clouds: [(cx,cy,size,alpha,texname,rot), ...] 归一化坐标；y 会钳制到 cloud_band
    flash: (cx,cy,radius,strength) 云后闪电辉光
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

    rng = np.random.RandomState(7)
    img += (rng.rand(H, W, 1).astype(np.float32) - 0.5) * (dither / 255.0)

    if dust:  # 沙尘横向条纹
        for _ in range(26):
            y0 = rng.randint(0, H - 4)
            band_h = rng.randint(2, 5)
            a = rng.uniform(0.04, 0.11)
            img[y0:y0 + band_h, :, :] = img[y0:y0 + band_h, :, :] * (1 - a) + \
                np.array([0.85, 0.72, 0.5], np.float32) * a

    base = Image.fromarray(np.clip(img * 255, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    # 2) 太阳/月亮光晕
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

    # 2b) 云后闪电辉光（雷阵雨）
    if flash is not None:
        fx, fy, fr, fs = flash
        lx = _radial_light((W, H), fx * W, fy * H, fr, fs)
        glow = np.zeros((H, W, 4), np.float32)
        glow[..., 0] = 0.96; glow[..., 1] = 0.97; glow[..., 2] = 1.0
        glow[..., 3] = np.clip(lx, 0, 1)
        base.alpha_composite(Image.fromarray(np.clip(glow * 255, 0, 255).astype(np.uint8), "RGBA"))

    # 3) 星星
    if star:
        for _ in range(110):
            sx = rng.randint(0, W); sy = rng.randint(0, int(H * 0.62))
            b = rng.uniform(0.4, 1.0)
            d = ImageDraw.Draw(base)
            d.ellipse([sx, sy, sx + 1, sy + 1], fill=(int(255 * b), int(255 * b), int(255 * b), int(210 * b)))

    # 3b) 流星（2~4 条，对角拖尾）
    if meteors:
        n = rng.randint(2, 5)
        for _ in range(n):
            sx = rng.uniform(0.25, 0.95) * W
            sy = rng.uniform(0.05, 0.35) * H
            ln = rng.uniform(90, 190)
            ang = math.radians(rng.uniform(215, 245))  # 指向左下
            ex = sx + math.cos(ang) * ln
            ey = sy - math.sin(ang) * ln * -1  # 向下
            ey = sy + abs(math.sin(ang)) * ln
            head_a = rng.uniform(0.75, 0.95)
            steps = 22
            for k in range(steps):
                f = k / steps
                px = sx + (ex - sx) * f
                py = sy + (ey - sy) * f
                a = int(255 * head_a * (1 - f))
                r_sz = 2.2 * (1 - f) + 0.6
                d = ImageDraw.Draw(base)
                d.ellipse([px - r_sz, py - r_sz, px + r_sz, py + r_sz],
                          fill=(215, 228, 255, a))

    # 4) 体积云（云团簇，纵向钳制在 cloud_band，避免盖住中央温度区/底部信息区）
    rng2 = np.random.RandomState(1234)
    for (cx, cy, size, alpha, tex, rot) in clouds:
        for (ccx, ccy, csize, calpha, ctex, crot) in _band_cloud(
                rng2, cx, cy, size, alpha, tex, rot, cloud_tint, cloud_shadow,
                cloud_band[0], cloud_band[1]):
            _stamp_cloud(base, rng2, ccx, ccy, csize, calpha, ctex, crot,
                         cloud_tint, cloud_shadow)

    # 5) 雨（分级：light/normal/heavy）
    if rain:
        heavy = rain == "heavy"
        light = rain == "light"
        n = 90 if light else (430 if heavy else 240)
        lmin, lmax = (8, 18) if light else ((20, 52) if heavy else (14, 34))
        amax = 0.30 if light else (0.62 if heavy else 0.5)
        arr = np.asarray(base).astype(np.float32)
        for _ in range(n):
            x = rng.randint(0, W); y = rng.randint(0, H)
            L = rng.randint(lmin, lmax)
            slant = rng.randint(-6 if heavy else -4, 2)
            a = rng.uniform(0.15, amax)
            col = np.array([208, 222, 240])
            for t in range(L):
                px = x + int(slant * t / L); py = y + t
                if 0 <= px < W and 0 <= py < H:
                    arr[py, px, :3] = arr[py, px, :3] * (1 - a) + col * a
        base = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")

    # 5b) 冰雹（带冰缘的亮球 + 少量雨丝）
    if hail:
        arr = np.asarray(base).astype(np.float32)
        for _ in range(70):
            x = rng.randint(6, W - 6); y = rng.randint(6, H - 6)
            r = rng.uniform(2.5, 5.5)
            a = rng.uniform(0.55, 0.9)
            yy2, xx2 = np.mgrid[-8:9, -8:9].astype(np.float32)
            rr = np.sqrt(xx2 ** 2 + yy2 ** 2) / r
            m = np.clip(1 - rr, 0, 1) ** 1.2 * a
            sl = (slice(max(0, y - 8), min(H, y + 9)), slice(max(0, x - 8), min(W, x + 9)))
            hh, ww = arr[sl[0], sl[1], 0].shape
            mm = m[:hh, :ww][..., None]
            ice = np.array([0.88, 0.95, 1.0], np.float32)
            arr[sl[0], sl[1], :3] = arr[sl[0], sl[1], :3] * (1 - mm) + ice * 255 * mm
        base = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")

    # 5c) 雪 + 霜晶
    if snow:
        d = ImageDraw.Draw(base)
        for _ in range(170):
            x = rng.randint(0, W); y = rng.randint(0, H)
            r = rng.uniform(1.2, 3.2)
            a = int(rng.uniform(120, 230))
            d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, a))
    if frost:
        d = ImageDraw.Draw(base)
        for _ in range(46):  # 角落霜晶（六向冰针）
            x = rng.choice([rng.randint(0, int(W * 0.22)), rng.randint(int(W * 0.78), W)])
            y = rng.choice([rng.randint(0, int(H * 0.3)), rng.randint(int(H * 0.7), H)])
            ln = rng.uniform(8, 20)
            a = int(rng.uniform(70, 150))
            base_ang = rng.uniform(0, math.pi)
            for k in range(3):
                ang = base_ang + k * math.pi / 3
                dx, dy = math.cos(ang) * ln, math.sin(ang) * ln
                d.line([x - dx, y - dy, x + dx, y + dy], fill=(235, 245, 255, a), width=1)

    # 6) 雾/霾/沙尘幕
    if fog:
        fogm = np.zeros((H, W, 4), np.float32)
        fogm[..., :3] = 0.86
        fogm[..., 3] = np.linspace(0.05, 0.42, H)[:, None]
        base.alpha_composite(Image.fromarray(np.clip(fogm * 255, 0, 255).astype(np.uint8), "RGBA"))
    if dust:
        dustr = np.zeros((H, W, 4), np.float32)
        dustr[..., 0] = 0.82; dustr[..., 1] = 0.68; dustr[..., 2] = 0.45
        dustr[..., 3] = np.linspace(0.16, 0.40, H)[:, None]
        base.alpha_composite(Image.fromarray(np.clip(dustr * 255, 0, 255).astype(np.uint8), "RGBA"))

    # 7) 文字可读性 scrim（圆角前）
    if scrim:
        base = apply_scrim(base)

    # 8) 圆角
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, W - 1, H - 1], radius=RADIUS, fill=255)
    base.putalpha(mask)
    return base


def C(hexstr):
    h = hexstr.lstrip("#")
    return (int(h[0:2], 16) / 255.0, int(h[2:4], 16) / 255.0, int(h[4:6], 16) / 255.0)


# ---- 各天气的天空定义 ----
# 云纵向带：上部 0.06~0.62，避免巨型云盖住中央温度与底部逐小时行
BAND = (0.05, 0.62)


def sky_sunny():
    stops = [(0.0, C("2E7BD6")), (0.35, C("5FA3E8")), (0.68, C("A6CBEF")), (1.0, C("DCEBF8"))]
    clouds = [
        (0.14, 0.24, 250, 0.85, "cloud_puff.png", 0.05),
        (0.60, 0.18, 280, 0.8, "cloud_puff2.png", -0.06),
        (0.90, 0.30, 220, 0.75, "cloud_puff.png", 0.1),
    ]
    return render_sky(stops, clouds, sun=(0.84, 0.12), cloud_shadow=0.35, cloud_band=BAND)


def sky_clear():
    stops = [(0.0, C("2A78D8")), (0.4, C("56A0E8")), (0.72, C("9CC6EF")), (1.0, C("D6E8F8"))]
    clouds = [
        (0.18, 0.30, 220, 0.75, "cloud_puff.png", 0.05),
        (0.82, 0.38, 230, 0.7, "cloud_puff2.png", -0.04),
    ]
    return render_sky(stops, clouds, sun=(0.85, 0.12), cloud_shadow=0.32, cloud_band=BAND)


def sky_cloudy():
    stops = [(0.0, C("3E7FD6")), (0.34, C("6FA6E6")), (0.66, C("A9CBEF")), (1.0, C("D6E6F5"))]
    clouds = [
        (0.15, 0.26, 300, 0.92, "cloud_puff.png", 0.04),
        (0.50, 0.18, 300, 0.9, "cloud_puff2.png", -0.05),
        (0.85, 0.34, 290, 0.9, "cloud_puff.png", 0.08),
        (0.32, 0.50, 330, 0.85, "cloud_puff2.png", 0.0),
        (0.74, 0.56, 300, 0.8, "cloud_puff.png", 0.0),
    ]
    return render_sky(stops, clouds, sun=(0.80, 0.10), cloud_shadow=0.4, cloud_band=BAND)


def sky_overcast():
    stops = [(0.0, C("5C6672")), (0.4, C("78828E")), (0.7, C("9AA3AD")), (1.0, C("B4BBC3"))]
    clouds = [
        (0.28, 0.18, 400, 0.9, "cloud_layer.png", 0.0),
        (0.75, 0.30, 380, 0.85, "cloud_layer.png", 0.06),
        (0.45, 0.50, 420, 0.8, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, cloud_band=BAND)


def sky_rain(rain="normal"):
    stops = [(0.0, C("414D5C")), (0.38, C("566577")), (0.68, C("71818F")), (1.0, C("8B99A4"))]
    clouds = [
        (0.28, 0.16, 420, 0.92, "cloud_layer.png", 0.0),
        (0.70, 0.28, 400, 0.88, "cloud_layer.png", 0.04),
        (0.48, 0.46, 440, 0.82, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, rain=rain, cloud_band=BAND)


def sky_rain_light():
    stops = [(0.0, C("4E5C6E")), (0.38, C("63738A")), (0.68, C("8091A2")), (1.0, C("98A6B0"))]
    clouds = [
        (0.30, 0.20, 380, 0.85, "cloud_layer.png", 0.0),
        (0.72, 0.32, 360, 0.8, "cloud_layer.png", 0.04),
    ]
    return render_sky(stops, clouds, rain="light", cloud_band=BAND)


def sky_rain_heavy():
    stops = [(0.0, C("333D4A")), (0.38, C("46525F")), (0.68, C("5F6E7A")), (1.0, C("78868F"))]
    clouds = [
        (0.28, 0.14, 460, 0.95, "cloud_layer.png", 0.0),
        (0.70, 0.26, 440, 0.92, "cloud_layer.png", 0.04),
        (0.48, 0.44, 480, 0.88, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, rain="heavy", cloud_band=BAND)


def sky_thunder():
    stops = [(0.0, C("2C3340")), (0.4, C("3E4757")), (0.7, C("5A6470")), (1.0, C("76808C"))]
    clouds = [
        (0.30, 0.16, 440, 0.95, "cloud_layer.png", 0.0),
        (0.72, 0.28, 420, 0.9, "cloud_layer.png", 0.05),
        (0.45, 0.46, 460, 0.86, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, rain="normal", cloud_band=BAND)


def sky_thunderstorm():
    """雷阵雨：更暗 + 云后闪电辉光 + 大雨。"""
    stops = [(0.0, C("222833")), (0.4, C("333D4C")), (0.7, C("4C5764")), (1.0, C("68737E"))]
    clouds = [
        (0.30, 0.14, 460, 0.96, "cloud_layer.png", 0.0),
        (0.72, 0.26, 440, 0.93, "cloud_layer.png", 0.05),
        (0.45, 0.44, 480, 0.9, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, rain="heavy", flash=(0.68, 0.30, W * 0.42, 0.34),
                      cloud_band=BAND)


def sky_snow():
    stops = [(0.0, C("7E8EA0")), (0.4, C("95A3B3")), (0.7, C("B0BCC8")), (1.0, C("CED7DF"))]
    clouds = [
        (0.28, 0.20, 380, 0.85, "cloud_layer.png", 0.0),
        (0.70, 0.34, 360, 0.8, "cloud_layer.png", 0.05),
        (0.45, 0.52, 400, 0.75, "cloud_layer.png", 0.0),
    ]
    return render_sky(stops, clouds, snow=True, cloud_band=BAND)


def sky_hail():
    stops = [(0.0, C("46525F")), (0.4, C("5A6875")), (0.7, C("76838E")), (1.0, C("8E9AA4"))]
    clouds = [
        (0.30, 0.18, 400, 0.9, "cloud_layer.png", 0.0),
        (0.72, 0.30, 380, 0.85, "cloud_layer.png", 0.05),
    ]
    return render_sky(stops, clouds, hail=True, rain="light", cloud_band=BAND)


def sky_fog():
    stops = [(0.0, C("8A9099")), (0.4, C("9AA0A8")), (0.72, C("AEB3BA")), (1.0, C("C3C7CC"))]
    clouds = [(0.5, 0.34, 480, 0.55, "cloud_layer.png", 0.0)]
    return render_sky(stops, clouds, fog=True, cloud_band=(0.1, 0.7))


def sky_haze():
    """雾霾：棕灰低对比。"""
    stops = [(0.0, C("8A8578")), (0.4, C("9C968A")), (0.72, C("B0AA9C")), (1.0, C("C4BEB0"))]
    clouds = [(0.5, 0.30, 460, 0.45, "cloud_layer.png", 0.0)]
    return render_sky(stops, clouds, fog=True, cloud_band=(0.1, 0.68))


def sky_sandstorm():
    """沙尘暴：橙棕 + 沙尘幕 + 横向沙纹。"""
    stops = [(0.0, C("B98A4A")), (0.4, C("C89A5E")), (0.7, C("D8AC72")), (1.0, C("E4C08A"))]
    clouds = [
        (0.30, 0.20, 400, 0.55, "cloud_layer.png", 0.0),
        (0.74, 0.32, 380, 0.5, "cloud_layer.png", 0.05),
    ]
    return render_sky(stops, clouds, dust=True, cloud_band=(0.1, 0.6))


def sky_frost():
    """霜：冷白冰蓝 + 角落霜晶。"""
    stops = [(0.0, C("9FB4C8")), (0.4, C("B8C9D8")), (0.7, C("D3DEE7")), (1.0, C("EAF0F4"))]
    clouds = [
        (0.28, 0.22, 340, 0.7, "cloud_puff.png", 0.03),
        (0.72, 0.34, 320, 0.65, "cloud_puff2.png", -0.04),
    ]
    return render_sky(stops, clouds, snow=True, frost=True,
                      cloud_tint=(0.92, 0.96, 1.0), cloud_shadow=0.22, cloud_band=BAND)


def sky_sunset():
    """夕阳/日落：金橙→紫的地平线暖光。"""
    stops = [(0.0, C("2B3A67")), (0.34, C("6E4E86")), (0.62, C("C86A54")), (0.85, C("EFA060")), (1.0, C("FFCE8F"))]
    clouds = [
        (0.20, 0.22, 280, 0.7, "cloud_puff.png", 0.04),
        (0.58, 0.16, 300, 0.66, "cloud_puff2.png", -0.05),
        (0.86, 0.30, 240, 0.6, "cloud_puff.png", 0.08),
    ]
    return render_sky(stops, clouds, sun=(0.34, 0.80), star=False,
                      cloud_tint=(1.02, 0.88, 0.78), cloud_shadow=0.3, cloud_band=BAND)


def sky_night():
    stops = [(0.0, C("141235")), (0.38, C("232052")), (0.7, C("37336C")), (1.0, C("5F5788"))]
    clouds = [
        (0.26, 0.24, 300, 0.30, "cloud_puff.png", 0.04),
        (0.70, 0.34, 280, 0.26, "cloud_puff2.png", -0.05),
        (0.94, 0.44, 260, 0.22, "cloud_puff.png", 0.06),
    ]
    return render_sky(stops, clouds, moon=(0.78, 0.16), star=True,
                      cloud_tint=(0.42, 0.46, 0.62), cloud_shadow=0.3, cloud_band=BAND)


def sky_meteor():
    """流星雨：深夜 + 密集星点 + 流星拖尾。"""
    stops = [(0.0, C("0C0E2A")), (0.38, C("181640")), (0.7, C("2A2658")), (1.0, C("4A4376"))]
    clouds = [
        (0.28, 0.26, 260, 0.22, "cloud_puff.png", 0.04),
        (0.74, 0.36, 240, 0.18, "cloud_puff2.png", -0.05),
    ]
    return render_sky(stops, clouds, star=True, meteors=True,
                      cloud_tint=(0.38, 0.42, 0.58), cloud_shadow=0.28, cloud_band=BAND)


FACTORY = {
    "sunny": sky_sunny,
    "clear": sky_clear,
    "cloudy": sky_cloudy,
    "overcast": sky_overcast,
    "rain": lambda: sky_rain("normal"),
    "rain_light": sky_rain_light,
    "rain_heavy": sky_rain_heavy,
    "thunder": sky_thunder,
    "thunderstorm": sky_thunderstorm,
    "snow": sky_snow,
    "hail": sky_hail,
    "frost": sky_frost,
    "fog": sky_fog,
    "haze": sky_haze,
    "sandstorm": sky_sandstorm,
    "sunset": sky_sunset,
    "night": sky_night,
    "meteor": sky_meteor,
}


def phase_overlay(phase):
    """返回 (top_rgb, bottom_rgb, top_alpha, bottom_alpha) 用于叠加时段色调。

    - dawn  粉橙渐变（清晨）
    - dusk  紫红橙渐变（暮色）
    - night 深蓝黑渐变（夜晚，且额外撒星点）
    - 其它（如 day）返回 None：不加 overlay，保持各天气原本的昼间色。
    """
    if phase == "dawn":
        return (0.97, 0.72, 0.55), (0.98, 0.85, 0.72), 0.30, 0.05
    if phase == "dusk":
        return (0.55, 0.25, 0.45), (0.97, 0.63, 0.38), 0.34, 0.12
    if phase == "night":
        return (0.04, 0.05, 0.16), (0.10, 0.14, 0.34), 0.62, 0.30
    return None


def _add_stars(img):
    rng = np.random.RandomState(2026)
    d = ImageDraw.Draw(img)
    for _ in range(90):
        sx = rng.randint(0, W)
        sy = rng.randint(0, int(H * 0.6))
        b = rng.uniform(0.4, 1.0)
        d.ellipse([sx, sy, sx + 1, sy + 1],
                  fill=(int(255 * b), int(255 * b), int(255 * b), int(210 * b)))
    return img


def apply_phase(img, phase):
    """把时段天色调叠加到已渲染的天空位图上（保留云/雨雪等天气细节）。"""
    ov = phase_overlay(phase)
    if ov is None:
        return img
    topc, botc, ta, ba = ov
    arr = np.asarray(img).astype(np.float32) / 255.0          # (H,W,4)
    ys = np.linspace(0, 1, H, dtype=np.float32)[:, None]       # (H,1)
    amt = np.clip((ta * (1 - ys) + ba * ys)[..., None], 0, 1)  # (H,1,1)
    tint = np.zeros((H, W, 3), np.float32)
    for i in range(3):
        tint[..., i] = topc[i] * (1 - ys) + botc[i] * ys
    out_rgb = arr[..., :3] * (1 - amt) + tint * amt
    out = np.concatenate([out_rgb, arr[..., 3:4]], axis=2)
    res = np.clip(out * 255.0, 0, 255).astype(np.uint8)
    out_img = Image.fromarray(res, "RGBA")
    if phase == "night":
        out_img = _add_stars(out_img)
    return out_img


def main():
    ap = argparse.ArgumentParser(
        description="生成小组件真实天空背景（可指定时段变体）")
    ap.add_argument("--phase", choices=["dawn", "day", "dusk", "night"], default=None,
                    help="为每种天气生成 widget_sky_<weather>_<phase>.png")
    ap.add_argument("--all-phases", action="store_true",
                    help="为每种天气生成全部 4 个时段变体 (dawn/day/dusk/night)")
    args = ap.parse_args()

    phases = None
    if args.all_phases:
        phases = ["dawn", "day", "dusk", "night"]
    elif args.phase:
        phases = [args.phase]

    # 旧行为（无 --phase / --all-phases）：生成无后缀兜底文件，向后兼容
    if not phases:
        for name, fn in FACTORY.items():
            img = fn()
            p = os.path.join(OUT, f"widget_sky_{name}.png")
            img.save(p)
            print("saved", os.path.basename(p), img.size)
        return

    for phase in phases:
        for name, fn in FACTORY.items():
            img = apply_phase(fn(), phase)
            p = os.path.join(OUT, f"widget_sky_{name}_{phase}.png")
            img.save(p)
            print("saved", os.path.basename(p), img.size)


if __name__ == "__main__":
    main()

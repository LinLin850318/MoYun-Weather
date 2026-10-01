#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
小组件 previewImage 重新生成 (v1.9.12)
========================================
用新的真实天空位图作为底座，叠加与各组件一致的 文字/温度/图标 版式，
让「组件选择器」里的预览图与实际渲染一致。

输出 app/src/main/res/drawable-nodpi/widget_preview_*.png
依赖: pillow
"""
import os
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(__file__)
NODPI = os.path.join(HERE, "..", "app", "src", "main", "res", "drawable-nodpi")
SKYDIR = NODPI


def font(sz):
    for p in [
        "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc",
        "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    ]:
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, sz)
            except Exception:
                pass
    return ImageFont.load_default()


def sky(name, size):
    im = Image.open(os.path.join(SKYDIR, f"widget_sky_{name}.png")).convert("RGBA")
    return im.resize(size, Image.LANCZOS)


def rounded(im, radius):
    m = Image.new("L", im.size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, im.width - 1, im.height - 1], radius=radius, fill=255)
    out = im.copy()
    out.putalpha(m)
    return out


def white_text(d, xy, text, sz, a=255, anchor="la"):
    d.text(xy, text, font=font(sz), fill=(255, 255, 255, a), anchor=anchor)


def make_weather(sky_name="sunny", size=(500, 220), city="我的位置", temp="24°", text="晴", rng="15°/25°", radius=40):
    base = rounded(sky(sky_name, size), radius)
    d = ImageDraw.Draw(base)
    pad = int(size[1] * 0.16)
    white_text(d, (pad, pad), city, int(size[1] * 0.11), 210)
    white_text(d, (pad, int(size[1] * 0.30)), temp, int(size[1] * 0.34), 255)
    white_text(d, (pad + int(size[1] * 0.62), int(size[1] * 0.34)), text, int(size[1] * 0.13), 230)
    white_text(d, (pad + int(size[1] * 0.62), int(size[1] * 0.55)), rng, int(size[1] * 0.11), 180)
    return base


def make_compare(size=(500, 360), radius=40):
    base = rounded(sky("cloudy", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    # 两列分隔
    d.line([(w // 2, int(h * 0.2)), (w // 2, int(h * 0.86))], fill=(255, 255, 255, 70), width=2)
    for i, (city, temp, txt) in enumerate([("广州", "34°", "中到大雨"), ("北京", "26°", "多云")]):
        cx = int(w * (0.25 + 0.5 * i))
        white_text(d, (cx, int(h * 0.16)), city, int(h * 0.09), 220, anchor="mm")
        white_text(d, (cx, int(h * 0.42)), temp, int(h * 0.20), 255, anchor="mm")
        white_text(d, (cx, int(h * 0.62)), txt, int(h * 0.08), 220, anchor="mm")
    return base


def make_daily(size=(500, 220), radius=40):
    base = rounded(sky("sunny", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    white_text(d, (int(w * 0.06), int(h * 0.12)), "多日天气预报", int(h * 0.10), 220)
    cols = ["昨天", "今天", "明天", "周六", "周日"]
    temps = ["32°", "34°", "31°", "31°", "30°"]
    for i in range(5):
        cx = int(w * (0.10 + 0.20 * i))
        white_text(d, (cx, int(h * 0.42)), cols[i], int(h * 0.09), 200, anchor="mm")
        white_text(d, (cx, int(h * 0.66)), temps[i], int(h * 0.12), 240, anchor="mm")
    return base


def make_sunrise(size=(500, 220), radius=40):
    base = rounded(sky("clear", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    white_text(d, (int(w * 0.06), int(h * 0.14)), "日出日落", int(h * 0.11), 220)
    white_text(d, (int(w * 0.06), int(h * 0.40)), "05:42", int(h * 0.22), 255)
    white_text(d, (int(w * 0.06), int(h * 0.72)), "日落 18:57", int(h * 0.10), 200)
    return base


def make_uv(size=(360, 220), radius=40):
    base = rounded(sky("clear", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    white_text(d, (int(w * 0.08), int(h * 0.14)), "紫外线", int(h * 0.11), 220)
    white_text(d, (int(w * 0.08), int(h * 0.36)), "6", int(h * 0.34), 255)
    white_text(d, (int(w * 0.08), int(h * 0.78)), "较强 · 注意防晒", int(h * 0.09), 210)
    return base


def make_alert(size=(500, 220), radius=40):
    base = rounded(sky("thunder", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    white_text(d, (int(w * 0.06), int(h * 0.14)), "⚠ 大风蓝色预警", int(h * 0.12), 235)
    white_text(d, (int(w * 0.06), int(h * 0.44)), "预计未来 6 小时", int(h * 0.10), 210)
    white_text(d, (int(w * 0.06), int(h * 0.66)), "阵风 7~8 级", int(h * 0.10), 210)
    return base


def make_typhoon(size=(500, 360), radius=40):
    base = rounded(sky("overcast", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    white_text(d, (int(w * 0.06), int(h * 0.10)), "台风路径", int(h * 0.09), 220)
    white_text(d, (int(w * 0.06), int(h * 0.26)), "杜苏芮", int(h * 0.13), 250)
    white_text(d, (int(w * 0.06), int(h * 0.46)), "中心风力 14 级", int(h * 0.08), 210)
    white_text(d, (int(w * 0.06), int(h * 0.60)), "距您 420 km", int(h * 0.08), 210)
    white_text(d, (int(w * 0.06), int(h * 0.80)), "向西北移动 · 25km/h", int(h * 0.08), 200)
    return base


def make_capsule(size=(220, 120), radius=28):
    base = rounded(sky("cloudy", size), radius)
    d = ImageDraw.Draw(base)
    w, h = size
    white_text(d, (int(w * 0.10), int(h * 0.5)), "24°", int(h * 0.34), 255, anchor="lm")
    white_text(d, (int(w * 0.62), int(h * 0.5)), "多云", int(h * 0.22), 230, anchor="lm")
    return base


def main():
    jobs = {
        "widget_preview_weather.png": make_weather("sunny"),
        "widget_preview_realtime_small.png": make_weather("sunny", (360, 220)),
        "widget_preview_realtime_medium.png": make_weather("sunny", (360, 220)),
        "widget_preview_realtime_large.png": make_weather("sunny", (500, 360), radius=44),
        "widget_preview_compare.png": make_compare(),
        "widget_preview_daily.png": make_daily(),
        "widget_preview_sunrise_small.png": make_sunrise((360, 220)),
        "widget_preview_sunrise_medium.png": make_sunrise((500, 220)),
        "widget_preview_uv.png": make_uv(),
        "widget_preview_alert.png": make_alert(),
        "widget_preview_typhoon.png": make_typhoon(),
        "widget_preview_capsule.png": make_capsule(),
    }
    for name, img in jobs.items():
        img.save(os.path.join(NODPI, name))
        print("saved", name, img.size)


if __name__ == "__main__":
    main()

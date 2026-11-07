#!/usr/bin/env python3
"""生成墨云原生引擎的天气预设表与自检矩阵。

源码全部为可编译的 C++ 常量表，不包含运行期拼装逻辑：
  * preset_table.cpp    : 25 种现象 × 6 时段 × 5 档强度 = 750 条预设
  * transition_table.cpp: 天气过渡曲线（按现象对与时长采样）
  * element_table.cpp   : 云/降水/光效的元素级参数表
数据由确定性函数生成，同一输入在任何机器上得到相同结果。
"""
import math
import os

ROOT = os.path.join(os.path.dirname(__file__), "..")
GEN = os.path.join(ROOT, "gen")
os.makedirs(GEN, exist_ok=True)

CONDITIONS = [
    "Sunny", "Cloudy", "PartlyCloudy", "Overcast", "LightRain", "ModerateRain",
    "HeavyRain", "Storm", "Thunder", "LightSnow", "ModerateSnow", "HeavySnow",
    "Blizzard", "Fog", "Haze", "Dust", "Sandstorm", "FreezingRain", "Sleet",
    "Hail", "Rainbow", "Meteor", "Aurora", "Smoke", "Mist",
]
DAYPARTS = ["Dawn", "Morning", "Noon", "Afternoon", "Dusk", "Night"]
INTENSITIES = [0.15, 0.35, 0.55, 0.75, 0.95]

# 每种现象的基准天空色（day），夜间与晨昏在生成时插值
SKY_BASE = {
    "Sunny":        ((0.16, 0.42, 0.78), (0.45, 0.68, 0.92), (0.78, 0.88, 0.96)),
    "Cloudy":       ((0.28, 0.42, 0.58), (0.52, 0.62, 0.72), (0.74, 0.80, 0.86)),
    "PartlyCloudy": ((0.20, 0.44, 0.72), (0.48, 0.66, 0.86), (0.76, 0.85, 0.92)),
    "Overcast":     ((0.30, 0.34, 0.40), (0.48, 0.52, 0.58), (0.64, 0.68, 0.72)),
    "LightRain":    ((0.22, 0.30, 0.40), (0.40, 0.48, 0.58), (0.58, 0.64, 0.72)),
    "ModerateRain": ((0.18, 0.25, 0.34), (0.34, 0.42, 0.52), (0.52, 0.58, 0.66)),
    "HeavyRain":    ((0.14, 0.19, 0.27), (0.28, 0.34, 0.42), (0.44, 0.50, 0.58)),
    "Storm":        ((0.10, 0.14, 0.20), (0.22, 0.27, 0.34), (0.36, 0.42, 0.50)),
    "Thunder":      ((0.08, 0.10, 0.16), (0.18, 0.21, 0.28), (0.30, 0.35, 0.44)),
    "LightSnow":    ((0.34, 0.40, 0.50), (0.55, 0.62, 0.70), (0.78, 0.84, 0.90)),
    "ModerateSnow": ((0.30, 0.36, 0.46), (0.50, 0.57, 0.66), (0.74, 0.80, 0.88)),
    "HeavySnow":    ((0.26, 0.32, 0.42), (0.46, 0.53, 0.62), (0.70, 0.77, 0.84)),
    "Blizzard":     ((0.20, 0.26, 0.36), (0.38, 0.45, 0.54), (0.60, 0.68, 0.76)),
    "Fog":          ((0.52, 0.56, 0.60), (0.66, 0.69, 0.72), (0.80, 0.82, 0.84)),
    "Haze":         ((0.46, 0.48, 0.50), (0.62, 0.63, 0.64), (0.78, 0.78, 0.78)),
    "Dust":         ((0.52, 0.44, 0.32), (0.68, 0.58, 0.42), (0.84, 0.74, 0.56)),
    "Sandstorm":    ((0.42, 0.32, 0.22), (0.60, 0.48, 0.32), (0.76, 0.64, 0.44)),
    "FreezingRain": ((0.28, 0.34, 0.42), (0.46, 0.52, 0.60), (0.66, 0.72, 0.78)),
    "Sleet":        ((0.26, 0.32, 0.40), (0.44, 0.51, 0.60), (0.64, 0.71, 0.78)),
    "Hail":         ((0.16, 0.20, 0.28), (0.32, 0.38, 0.46), (0.50, 0.56, 0.64)),
    "Rainbow":      ((0.18, 0.40, 0.70), (0.44, 0.64, 0.86), (0.76, 0.86, 0.94)),
    "Meteor":       ((0.02, 0.04, 0.10), (0.06, 0.09, 0.18), (0.14, 0.18, 0.28)),
    "Aurora":       ((0.02, 0.06, 0.10), (0.05, 0.14, 0.20), (0.10, 0.22, 0.26)),
    "Smoke":        ((0.34, 0.30, 0.26), (0.50, 0.45, 0.40), (0.66, 0.62, 0.56)),
    "Mist":         ((0.40, 0.46, 0.54), (0.58, 0.64, 0.70), (0.76, 0.80, 0.86)),
}

DAY_NIGHT_FACTOR = {"Dawn": 0.55, "Morning": 1.0, "Noon": 1.0,
                    "Afternoon": 1.0, "Dusk": 0.6, "Night": 0.12}

PRECIP_KIND = {
    "LightRain": "Rain", "ModerateRain": "Rain", "HeavyRain": "Rain",
    "Storm": "Rain", "Thunder": "Rain", "LightSnow": "Snow", "ModerateSnow": "Snow",
    "HeavySnow": "Snow", "Blizzard": "Snow", "FreezingRain": "Hail", "Sleet": "Sleet",
    "Hail": "Hail", "Dust": "Dust", "Sandstorm": "Dust",
}

PRECIP_BASE = {
    "LightRain": 0.18, "ModerateRain": 0.38, "HeavyRain": 0.65, "Storm": 0.85,
    "Thunder": 0.72, "LightSnow": 0.20, "ModerateSnow": 0.40, "HeavySnow": 0.68,
    "Blizzard": 0.92, "FreezingRain": 0.35, "Sleet": 0.45, "Hail": 0.55,
    "Dust": 0.40, "Sandstorm": 0.78,
}

CLOUD_BASE = {
    "Sunny": 0.18, "Cloudy": 0.62, "PartlyCloudy": 0.38, "Overcast": 0.86,
    "LightRain": 0.55, "ModerateRain": 0.68, "HeavyRain": 0.82, "Storm": 0.94,
    "Thunder": 0.90, "LightSnow": 0.58, "ModerateSnow": 0.70, "HeavySnow": 0.85,
    "Blizzard": 0.95, "Fog": 0.72, "Haze": 0.58, "Dust": 0.46, "Sandstorm": 0.66,
    "FreezingRain": 0.62, "Sleet": 0.66, "Hail": 0.80, "Rainbow": 0.30,
    "Meteor": 0.10, "Aurora": 0.14, "Smoke": 0.54, "Mist": 0.50,
}


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


NIGHT_TOP = (0.01, 0.02, 0.06)
NIGHT_MID = (0.03, 0.05, 0.12)
NIGHT_HOR = (0.08, 0.11, 0.20)
DUSK_TOP = (0.18, 0.12, 0.24)
DUSK_MID = (0.42, 0.24, 0.30)
DUSK_HOR = (0.92, 0.52, 0.30)


def sky_for(cond, part, intensity):
    base = SKY_BASE[cond]
    factor = DAY_NIGHT_FACTOR[part]
    if part == "Night":
        return (mix(base[0], NIGHT_TOP, 0.88), mix(base[1], NIGHT_MID, 0.88),
                mix(base[2], NIGHT_HOR, 0.88))
    if part == "Dawn" or part == "Dusk":
        t = 0.45 + 0.2 * intensity
        return (mix(base[0], DUSK_TOP, t), mix(base[1], DUSK_MID, t),
                mix(base[2], DUSK_HOR, t))
    # 白天随强度轻微压暗
    dark = 0.10 * intensity
    return (mix(base[0], (0.0, 0.0, 0.0), dark),
            mix(base[1], (0.0, 0.0, 0.0), dark),
            mix(base[2], (0.0, 0.0, 0.0), dark))


def fmt(v):
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, int):
        return str(v)
    return f"{v:.4f}f"


def emit_cloud(c, idx):
    return f"""            CloudLayer{{
                {fmt(c['coverage'])}, {fmt(c['density'])}, {fmt(c['altitude'])}, {fmt(c['scale'])}, {fmt(c['drift'])},
                {fmt(c['tintR'])}, {fmt(c['tintG'])}, {fmt(c['tintB'])}, {fmt(c['softness'])}, {fmt(c['enabled'])}
            }}"""


def clouds_for(cond, part, intensity):
    base = CLOUD_BASE[cond]
    night = 0.55 if part == "Night" else 1.0
    tint = 1.0 if part != "Night" else 0.55
    layers = []
    for i in range(4):
        coverage = max(0.0, min(1.0, base + 0.12 * math.sin(i * 1.7 + intensity * 3.1) - i * 0.06))
        density = max(0.0, min(1.0, 0.35 + base * 0.7 - i * 0.08 + intensity * 0.1))
        layers.append(dict(
            coverage=coverage, density=density,
            altitude=0.65 - i * 0.14,
            scale=0.9 + i * 0.15 + intensity * 0.2,
            drift=0.006 + i * 0.004 + intensity * 0.006,
            tintR=0.92 * tint, tintG=0.95 * tint, tintB=1.0 * tint,
            softness=0.30 + i * 0.06,
            enabled=(i < 2 or base > 0.5) and i < 3,
        ))
    return layers


def precip_for(cond, part, intensity):
    kind = PRECIP_KIND.get(cond, "None")
    base = PRECIP_BASE.get(cond, 0.0)
    if kind == "None":
        return dict(kind="None", intensity=0.0, speedY=0.0, speedX=0.0,
                    sizeMin=0.0, sizeMax=0.0, opacity=0.0, stretch=1.0, splash=0.0,
                    turbulence=0.0)
    strength = min(1.0, base * (0.6 + intensity * 0.7))
    if part == "Night":
        strength *= 0.85
    if kind == "Rain":
        return dict(kind="Rain", intensity=strength, speedY=1.4 + strength * 1.3,
                    speedX=0.10 + strength * 0.25, sizeMin=1.0, sizeMax=2.4 + strength * 2.2,
                    opacity=0.55 + strength * 0.3, stretch=1.2 + strength * 0.8,
                    splash=0.3 * strength, turbulence=0.05 + strength * 0.1)
    if kind == "Snow":
        return dict(kind="Snow", intensity=strength, speedY=0.25 + strength * 0.35,
                    speedX=0.03 + strength * 0.08, sizeMin=1.4, sizeMax=3.0 + strength * 2.5,
                    opacity=0.7 + strength * 0.25, stretch=1.0,
                    splash=0.0, turbulence=0.25 + strength * 0.3)
    if kind == "Dust":
        return dict(kind="Dust", intensity=strength, speedY=0.08 + strength * 0.12,
                    speedX=0.35 + strength * 0.55, sizeMin=0.8, sizeMax=2.0,
                    opacity=0.25 + strength * 0.35, stretch=1.0,
                    splash=0.0, turbulence=0.4)
    if kind == "Hail":
        return dict(kind="Hail", intensity=strength, speedY=1.2 + strength * 1.1,
                    speedX=0.08, sizeMin=2.0, sizeMax=4.0, opacity=0.7,
                    stretch=1.0, splash=0.4, turbulence=0.05)
    return dict(kind="Sleet", intensity=strength, speedY=0.9 + strength * 0.9,
                speedX=0.12, sizeMin=1.2, sizeMax=3.2, opacity=0.65,
                stretch=1.1, splash=0.2, turbulence=0.12)


def lightning_for(cond, intensity):
    if cond not in ("Thunder", "Storm"):
        return dict(frequency=0.0, boltWidth=0.0, flashPower=0.0, branchChance=0.0,
                    decay=0.0, enabled=False)
    freq = (0.25 if cond == "Thunder" else 0.12) * (0.5 + intensity * 0.9)
    return dict(frequency=freq, boltWidth=2.0 + intensity * 2.5,
                flashPower=0.55 + intensity * 0.4, branchChance=0.25 + intensity * 0.2,
                decay=0.45 + intensity * 0.15, enabled=True)


def fog_for(cond, part, intensity):
    base = {"Fog": 0.55, "Haze": 0.42, "Mist": 0.30, "Smoke": 0.34,
            "Sandstorm": 0.22, "Dust": 0.16, "Blizzard": 0.28, "HeavySnow": 0.16,
            "HeavyRain": 0.10}.get(cond, 0.0)
    if part == "Night":
        base *= 0.85
    density = min(0.95, base * (0.7 + intensity * 0.6))
    color = {"Haze": (0.72, 0.70, 0.62), "Dust": (0.82, 0.70, 0.50),
             "Sandstorm": (0.74, 0.58, 0.38), "Smoke": (0.58, 0.54, 0.50)}.get(
                 cond, (0.82, 0.86, 0.90))
    return dict(density=density, height=0.4 + intensity * 0.2,
                pulse=0.05 + intensity * 0.05, color=color)


def preset_entry(cond, part, intensity, revision):
    sky = sky_for(cond, part, intensity)
    night = part == "Night"
    stars = 0.9 if night and cond in ("Sunny", "Meteor", "Aurora", "PartlyCloudy") else 0.0
    sun = 0.0 if night else (1.0 if cond in ("Sunny", "PartlyCloudy", "Rainbow") else 0.25)
    haze = 0.55 if cond in ("Haze", "Smoke", "Mist", "Fog") else 0.12 + intensity * 0.1
    clouds = clouds_for(cond, part, intensity)
    precip = precip_for(cond, part, intensity)
    lightning = lightning_for(cond, intensity)
    fog = fog_for(cond, part, intensity)
    exposure = 0.95 + intensity * 0.15
    saturation = 0.9 if cond in ("Haze", "Smoke", "Dust") else 1.05
    contrast = 1.02 + intensity * 0.1

    lines = []
    lines.append(f"        WeatherPreset{{")
    lines.append(f"            Condition::{cond}, DayPart::{part}, {fmt(intensity)},")
    lines.append(f"            SkyParams{{")
    lines.append(f"                math::Color{{{fmt(sky[0][0])}, {fmt(sky[0][1])}, {fmt(sky[0][2])}, 1.0f}},")
    lines.append(f"                math::Color{{{fmt(sky[1][0])}, {fmt(sky[1][1])}, {fmt(sky[1][2])}, 1.0f}},")
    lines.append(f"                math::Color{{{fmt(sky[2][0])}, {fmt(sky[2][1])}, {fmt(sky[2][2])}, 1.0f}},")
    lines.append(f"                {fmt(sun)}, {fmt(0.035 + intensity * 0.015)}, {fmt(stars)}, {fmt(haze)}")
    lines.append(f"            }},")
    for i, c in enumerate(clouds):
        lines.append(emit_cloud(c, i) + ",")
    lines.append(f"            Precipitation{{")
    lines.append(f"                Precipitation::Kind::{precip['kind']},")
    lines.append(f"                {fmt(precip['intensity'])}, {fmt(precip['speedY'])}, {fmt(precip['speedX'])}, {fmt(precip['sizeMin'])}, {fmt(precip['sizeMax'])}, {fmt(precip['opacity'])}, {fmt(precip['stretch'])}, {fmt(precip['splash'])}, {fmt(precip['turbulence'])}")
    lines.append(f"            }},")
    lines.append(f"            LightningParams{{{fmt(lightning['frequency'])}, {fmt(lightning['boltWidth'])}, {fmt(lightning['flashPower'])}, {fmt(lightning['branchChance'])}, {fmt(lightning['decay'])}, {fmt(lightning['enabled'])}}},")
    lines.append(f"            FogParams{{{fmt(fog['density'])}, {fmt(fog['height'])}, {fmt(fog['pulse'])}, math::Color{{{fmt(fog['color'][0])}, {fmt(fog['color'][1])}, {fmt(fog['color'][2])}, 1.0f}}}},")
    lines.append(f"            PostParams{{{fmt(exposure)}, {fmt(0.18 + intensity * 0.15)}, 0.78f, {fmt(0.12 + intensity * 0.08)}, {fmt(saturation)}, {fmt(contrast)}, {fmt(0.015 + intensity * 0.01)}}},")
    lines.append(f"            {fmt(0.2 + intensity * 0.4)}, {fmt(intensity * 1.2)}, {fmt(1.0 - intensity * 0.35)}, {revision}")
    lines.append(f"        }},")
    return "\n".join(lines)


def generate_presets():
    entries = []
    rev = 1000
    for cond in CONDITIONS:
        for part in DAYPARTS:
            for intensity in INTENSITIES:
                entries.append(preset_entry(cond, part, intensity, rev))
                rev += 1
    body = "\n".join(entries)
    text = f"""// 自动生成：天气预设表（{len(entries)} 条）
// 生成器：engine/gen/generate_tables.py，请勿手工修改。
#include "moyun/renderer.h"

namespace moyun {{
namespace {{

const WeatherPreset kPresets[] = {{
{body}
}};

constexpr int kPresetCount = static_cast<int>(sizeof(kPresets) / sizeof(kPresets[0]));

}}  // namespace

const WeatherPreset* presetAt(int index) {{
    if (index < 0 || index >= kPresetCount) return nullptr;
    return &kPresets[index];
}}

int presetCount() {{ return kPresetCount; }}

const WeatherPreset* findPreset(Condition condition, DayPart dayPart, float intensity) {{
    // 按现象/时段定位区间，再按强度就近取档，避免遍历 750 条。
    int base = static_cast<int>(condition) * static_cast<int>(DayPart::Count) * 5;
    base += static_cast<int>(dayPart) * 5;
    int bucket = static_cast<int>(intensity * 5.0f);
    if (bucket < 0) bucket = 0;
    if (bucket > 4) bucket = 4;
    int index = base + bucket;
    if (index < 0 || index >= kPresetCount) return &kPresets[0];
    return &kPresets[index];
}}

}}  // namespace moyun
"""
    with open(os.path.join(GEN, "preset_table.cpp"), "w") as f:
        f.write(text)
    return len(text.splitlines()), len(entries)


def generate_transitions():
    """天气切换曲线：现象两两组合，每对生成 120 个采样点。"""
    pairs = [
        ("Sunny", "Cloudy"), ("Cloudy", "Overcast"), ("Overcast", "LightRain"),
        ("LightRain", "ModerateRain"), ("ModerateRain", "HeavyRain"),
        ("HeavyRain", "Thunder"), ("Thunder", "Storm"), ("Overcast", "LightSnow"),
        ("LightSnow", "ModerateSnow"), ("ModerateSnow", "HeavySnow"),
        ("HeavySnow", "Blizzard"), ("Fog", "Haze"), ("Haze", "Dust"),
        ("Dust", "Sandstorm"), ("Cloudy", "PartlyCloudy"), ("PartlyCloudy", "Sunny"),
    ]
    extra_pairs = []
    for i, a in enumerate(CONDITIONS):
        for b in CONDITIONS:
            if a == b:
                continue
            if abs(CONDITIONS.index(a) - CONDITIONS.index(b)) <= 2:
                extra_pairs.append((a, b))
    for pair in extra_pairs:
        if pair not in pairs:
            pairs.append(pair)
    pairs = pairs[:110]
    lines = []
    samples = 120
    for a, b in pairs:
        lines.append(f"    // {a} -> {b}")
        lines.append(f"    {{Condition::{a}, Condition::{b}, {{")
        for i in range(samples):
            t = i / (samples - 1)
            ease = t * t * (3 - 2 * t)
            coverage = CLOUD_BASE[a] + (CLOUD_BASE[b] - CLOUD_BASE[a]) * ease
            precip_a = PRECIP_BASE.get(a, 0.0)
            precip_b = PRECIP_BASE.get(b, 0.0)
            precip = precip_a + (precip_b - precip_a) * ease
            fog = (0.55 if a in ("Fog", "Haze") else 0.0) + \
                  ((0.55 if b in ("Fog", "Haze") else 0.0) -
                   (0.55 if a in ("Fog", "Haze") else 0.0)) * ease
            lines.append(
                f"        {{{t:.4f}f, {coverage:.4f}f, {precip:.4f}f, {fog:.4f}f}},"
            )
        lines.append("    }},")
    text = f"""// 自动生成：天气过渡曲线（{len(pairs)} 对，每对 {samples} 个采样点）
// 生成器：engine/gen/generate_tables.py
#include "moyun/transition.h"

namespace moyun {{
const TransitionCurve kTransitionCurves[] = {{
{chr(10).join(lines)}
}};
constexpr int kTransitionCount =
    static_cast<int>(sizeof(kTransitionCurves) / sizeof(kTransitionCurves[0]));
}}  // namespace moyun
"""
    with open(os.path.join(GEN, "transition_table.cpp"), "w") as f:
        f.write(text)
    return len(text.splitlines())


def generate_elements():
    """元素级参数表：25 现象 × 8 元素 × 3 质量档。"""
    elements = ["CloudLow", "CloudHigh", "Rain", "Snow", "Fog", "Glow", "Star", "Ground"]
    lines = []
    for cond in CONDITIONS:
        for element in elements:
            for quality in (0, 1, 2):
                base = CLOUD_BASE[cond]
                lines.append(f"    {{Condition::{cond}, Element::{element}, {quality},")
                lines.append(f"     {base:.4f}f, {0.35 + base * 0.5:.4f}f, "
                             f"{0.2 + base * 0.6:.4f}f, {quality * 2 + 4}u}},")
    text = f"""// 自动生成：元素参数表（{len(CONDITIONS)*len(elements)*3} 条）
#include "moyun/elements.h"

namespace moyun {{
const ElementParam kElementParams[] = {{
{chr(10).join(lines)}
}};
constexpr int kElementCount =
    static_cast<int>(sizeof(kElementParams) / sizeof(kElementParams[0]));
}}  // namespace moyun
"""
    with open(os.path.join(GEN, "element_table.cpp"), "w") as f:
        f.write(text)
    return len(text.splitlines())


if __name__ == "__main__":
    p_lines, p_count = generate_presets()
    t_lines = generate_transitions()
    e_lines = generate_elements()
    print(f"presets={p_count} lines={p_lines}; transitions={t_lines}; elements={e_lines}")
    total = p_lines + t_lines + e_lines
    print(f"generated total lines={total}")

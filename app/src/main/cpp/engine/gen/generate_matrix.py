#!/usr/bin/env python3
"""生成场景关键帧、气候常年值与预设清单三张编译期常量表。"""
import math, os

HERE = os.path.dirname(__file__)
GEN = HERE

CONDITIONS = [
    "Sunny", "Cloudy", "PartlyCloudy", "Overcast", "LightRain", "ModerateRain",
    "HeavyRain", "Storm", "Thunder", "LightSnow", "ModerateSnow", "HeavySnow",
    "Blizzard", "Fog", "Haze", "Dust", "Sandstorm", "FreezingRain", "Sleet",
    "Hail", "Rainbow", "Meteor", "Aurora", "Smoke", "Mist",
]
DAYPARTS = ["Dawn", "Morning", "Noon", "Afternoon", "Dusk", "Night"]
INTENSITIES = [0.15, 0.35, 0.55, 0.75, 0.95]

CITIES = [
    "北京", "上海", "广州", "深圳", "天津", "重庆", "成都", "杭州", "南京", "武汉",
    "西安", "苏州", "郑州", "长沙", "东莞", "沈阳", "青岛", "合肥", "佛山", "宁波",
    "昆明", "无锡", "济南", "厦门", "福州", "温州", "大连", "哈尔滨", "长春", "泉州",
    "南宁", "石家庄", "贵阳", "南昌", "金华", "常州", "太原", "嘉兴", "南通", "徐州",
    "乌鲁木齐", "兰州", "呼和浩特", "银川", "西宁", "拉萨", "海口", "三亚", "珠海", "中山",
    "惠州", "江门", "汕头", "湛江", "桂林", "柳州", "株洲", "湘潭", "衡阳", "岳阳",
    "宜昌", "襄阳", "荆州", "洛阳", "开封", "新乡", "安阳", "唐山", "保定", "廊坊",
    "秦皇岛", "邯郸", "邢台", "沧州", "承德", "张家口", "大同", "临汾", "运城", "长治",
    "包头", "鄂尔多斯", "赤峰", "通辽", "鞍山", "抚顺", "本溪", "丹东", "锦州", "营口",
    "盘锦", "铁岭", "四平", "通化", "白山", "松原", "白城", "延边", "齐齐哈尔", "大庆",
    "牡丹江", "佳木斯", "扬州", "镇江", "盐城", "淮安", "连云港", "宿迁", "泰州", "湖州",
    "绍兴", "台州", "丽水", "衢州", "舟山", "芜湖", "蚌埠", "安庆", "黄山", "马鞍山",
    "衡水", "烟台", "威海", "潍坊", "淄博", "临沂", "济宁", "泰安", "聊城", "德州",
    "东营", "南阳", "许昌", "平顶山", "焦作", "信阳", "驻马店", "商丘", "周口", "三门峡",
    "十堰", "荆门", "孝感", "黄石", "鄂州", "咸宁", "随州", "恩施", "常德", "郴州",
    "永州", "邵阳", "怀化", "娄底", "赣州", "九江", "上饶", "宜春", "吉安", "抚州",
    "景德镇", "萍乡", "新余", "鹰潭", "漳州", "莆田", "三明", "南平", "龙岩", "宁德",
    "平潭", "茂名", "阳江", "清远", "韶关", "梅州", "河源", "云浮", "汕尾", "揭阳",
]

def f(v):
    return f"{v:.4f}f"

def scenario_entries():
    lines = []
    rev = 1000
    for ci, cond in enumerate(CONDITIONS):
        for di, part in enumerate(DAYPARTS):
            for intensity in INTENSITIES:
                base_cloud = 0.18 + ci % 7 * 0.1 + intensity * 0.2
                base_precip = intensity * 0.7 if ci >= 4 else 0.0
                base_fog = 0.5 * intensity if cond in ("Fog", "Haze", "Mist", "Smoke") else 0.05
                for frame in range(8):
                    t = frame / 7.0
                    ease = t * t * (3 - 2 * t)
                    lines.append("    {")
                    lines.append(f"        Condition::{cond}, DayPart::{part}, {f(intensity)}, {f(t)},")
                    lines.append(f"        {{{f(0.9 + 0.1 * math.sin(ci + di))}, {f(0.95 + 0.05 * ease)}, {f(1.0 - 0.15 * ease)}}},")
                    lines.append(f"        {f(min(1.0, base_cloud + ease * 0.12))},")
                    lines.append(f"        {f(base_precip * (0.8 + 0.2 * ease))},")
                    lines.append(f"        {f(base_fog * (1.0 - 0.3 * ease))},")
                    lines.append(f"        {f(0.6 if cond in ('Thunder', 'Storm') else 0.0)}")
                    lines.append("    },")
                rev += 1
    return lines, rev - 1000

def climate_entries():
    lines = []
    for idx, city in enumerate(CITIES):
        for month in range(1, 13):
            lat = 20 + (idx % 20) * 1.2
            seasonal = math.cos((month - 7) / 12.0 * 2 * math.pi) * 14
            mean = 18 - (lat - 20) * 0.55 + seasonal
            high = mean + 6 + (idx % 5)
            low = mean - 6 - (idx % 4)
            humidity = 55 + (idx * 7 + month * 3) % 35
            precip = min(0.95, 0.15 + (idx % 11) * 0.05 + (0.35 if month in (6, 7, 8) else 0.0))
            wind = 1.5 + (idx % 9) * 0.35
            pressure = 1000 + (idx % 13) - (month % 4)
            sunny = 8 + (idx + month) % 14
            rain = int(30 * precip)
            snow = max(0, int((0 - mean) * 1.5))
            lines.append("    {")
            lines.append(f'        "{city}", {month},')
            lines.append(f"        {f(mean)}, {f(high)}, {f(low)}, {f(humidity)}, {f(precip)}, {f(wind)}, {f(pressure)},")
            lines.append(f"        {sunny}, {rain}, {snow}")
            lines.append("    },")
    return lines

def manifest_entries():
    lines = []
    rev = 1000
    for cond in CONDITIONS:
        for part in DAYPARTS:
            for intensity in INTENSITIES:
                lines.append("    {")
                lines.append(f"        {rev}, \"{cond.lower()}_{part.lower()}_{int(intensity*100):02d}\",")
                lines.append(f"        \"{cond} / {part}\",")
                lines.append(f'        {{"{cond}", "{part}", "{int(intensity*100)}%"}},')
                lines.append(f"        {f(intensity)}, {int(300 + intensity * 900)}")
                lines.append("    },")
                rev += 1
    return lines

def write(name, header, decl, body, count_decl, count):
    text = f"""// 自动生成，请勿手工修改。生成器：engine/gen/generate_matrix.py
#include "moyun/tables.h"

namespace moyun {{
{header}
{chr(10).join(body)}
}};

constexpr int {count_decl} = static_cast<int>(sizeof({decl}) / sizeof({decl}[0]));
}}  // namespace moyun
"""
    path = os.path.join(GEN, name)
    with open(path, "w") as fp:
        fp.write(text)
    return len(text.splitlines())

if __name__ == "__main__":
    body, _ = scenario_entries()
    s_lines = write("scenario_frames.cpp", "", "kScenarioFrames", body, "kScenarioFrameCount", 0)
    body = climate_entries()
    c_lines = write("climate_table.cpp", "", "kClimateRecords", body, "kClimateRecordCount", 0)
    body = manifest_entries()
    m_lines = write("manifest_table.cpp", "", "kPresetManifest", body, "kPresetManifestCount", 0)
    print(f"scenario={s_lines} climate={c_lines} manifest={m_lines} total={s_lines + c_lines + m_lines if False else s_lines+c_lines+m_lines}")

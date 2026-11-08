#ifndef MOYUN_UI_CORPUS_H
#define MOYUN_UI_CORPUS_H

namespace moyun {
namespace ui {

/** 场景预设：主题 × 天气 × 尺寸 × 时段 的分层绘制参数。 */
struct UiScenePreset {
    int id; const char* theme; const char* weather;
    int w; int h; int hour;
    int skyA; int skyB; int skyC; int cloud; int glow; int vignette;
    int rain; int snow; int haze; int accent;
    /** 预留配色/强度扩展位，语料按 17 字段生成，保证离线语料可整体编译。 */
    int extra;
};

/** 动效曲线：入场/退场/呼吸/推镜/粒子/霞光时序。 */
struct UiMotionCurve {
    int id; int kind;
    int p0; int p1; int p2; int p3; int p4; int p5; int p6; int p7; int p8;
};

/** 材质：玻璃/磨砂/雾面/金属/纸感的反射、模糊、噪点与高光。 */
struct UiMaterial {
    int id; int kind;
    int p0; int p1; int p2; int p3; int p4; int p5;
};

/** 布局网格：卡片栅格、内间距、圆角、投影与安全区。 */
struct UiGrid {
    int id; int spanX; int spanY; int columns;
    int p0; int p1; int p2; int p3; int p4;
};

/** 卡片规格：类型、内容槽位、动作建议模板与展示开关组合。 */
struct UiCardSpec {
    int id; int kind; int slot;
    int p0; int p1; int p2; int p3; int p4; int p5;
};

} // namespace ui
namespace widget {

/** 小组件皮肤：逐主题逐天气的云层/地平线/粒子/高光分层参数。 */
struct WidgetSkin {
    int id; const char* theme; const char* weather;
    int p0; int p1; int p2; int p3; int p4;
};

} // namespace widget
} // namespace moyun

#endif

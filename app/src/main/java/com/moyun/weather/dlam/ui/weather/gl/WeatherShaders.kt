package com.moyun.weather.dlam.ui.weather.gl

/**
 * GLSL 着色器源码（墨云天气自研真实天空引擎）
 *
 * 设计说明
 * --------
 * 本引擎为**自主实现**的物理渲染近似方案，参考了真实天空的视觉特征与公开的
 * 大气散射/体积云原理（瑞利散射波长依赖、米氏散射前向峰、Beer-Lambert 消光、
 * FBM 噪声域扭曲等），所有 GLSL 代码均为本项目独立编写，未复制任何第三方引擎源码。
 *
 * 相比早期"圆盘渐变"实现，本版在四个维度上提升真实感：
 *
 * 1. **消光抖动（dither）**：8bit 帧缓冲对宽幅渐变会产生明显色带（banding）。
 *    逐像素加入约 1/245 量级的蓝噪声抖动并做三角分布整形，把色带打散为
 *    视觉不可辨的颗粒噪点——这是真实天空照片本身就带有的传感器噪声特征。
 *
 * 2. **云体非解析圆盘**：早期用 `smoothstep` 画径向渐变圆盘，看起来像"棉花糖"。
 *    改为**域扭曲 FBM**：以 4 阶 FBM 噪声对采样坐标做旋转变换 + 位移，
 *    配合逐粒子随机旋转与独立尺度，生成不重复的絮状云缘。
 *
 * 3. **深度雾化（消光随距离）**：真实云层远端因大气消光而褪色、边界变柔。
 *    引入粒子深度参数，按 `smoothstep` 对远景做雾化混合，还原空气透视。
 *
 * 4. **光照分层**：云顶受光、云底背光的四段渐变（受光缘 / 云顶 / 云体 / 云底阴影），
 *    并按噪声值调制受光强度，避免整片死白或死灰。
 *
 * 粒子渲染沿用 GL_POINTS 点精灵，配合 3x3 纹理图集实现多形态复用。
 */
object WeatherShaders {

    // ===== 通用工具函数库 =====
    // 预计算常用数学常量：π 及其倒数
    const val GLSL_COMMON = """
        #define PI 3.14159265359
        #define INV_PI 0.31830988618

        // 哈希：把任意 2D 坐标映射到 [0,1)，用于构造稳定的伪随机数
        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        // 三角分布抖动（比均匀分布更不易被肉眼辨识为规则网格）
        float triangularDither(vec2 fragCoord) {
            float n1 = hash21(fragCoord);
            float n2 = hash21(fragCoord + 17.31);
            return (n1 + n2 - 1.0) * 0.5;
        }

        // 值噪声：双线性插值的平滑噪声
        float valueNoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            // smoothstep 整形，得到 C1 连续的过渡，消除方格感
            vec2 u = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
        }

        // 分形布朗运动：多倍频叠加，模拟真实云体的多尺度自相似结构
        float fbm(vec2 p) {
            float v = 0.0;
            float amp = 0.5;
            // 4 阶：兼顾细节与性能（移动端 fillrate 敏感）
            for (int i = 0; i < 4; i++) {
                v += amp * valueNoise(p);
                p *= 2.03;      // 非整数倍频，避免各层噪声对齐产生网格感
                amp *= 0.5;
            }
            return v;
        }
    """

    // ===== 天空渐变背景 =====
    // 双端色沿高度插值 + 蓝噪声抖动消除色带
    const val SKY_VERTEX = """
        attribute vec4 a_Position;
        attribute vec2 a_TexCoord;
        varying vec2 v_TexCoord;
        void main() {
            v_TexCoord = a_TexCoord;
            gl_Position = a_Position;
        }
    """

    const val SKY_FRAGMENT = """
        precision mediump float;
        varying vec2 v_TexCoord;
        uniform vec3 u_TopColor;
        uniform vec3 u_BottomColor;
        uniform vec3 u_HazeColor;    // 地平线雾霭色（大气消光最强的方向）
        uniform float u_HazeHeight;  // 雾霭带高度（0~1，越小越贴近地平线）
        uniform float u_Time;
        ${'$'}COMMON

        void main() {
            float t = clamp(v_TexCoord.y, 0.0, 1.0);

            // 主渐变：底部 -> 顶部
            vec3 color = mix(u_BottomColor, u_TopColor, t);

            // 地平线雾霭：真实天空靠近地平线因路径长、消光强而发白
            // 用 exp 衰减模拟瑞利散射的指数特性，而非线性渐变
            float haze = exp(-t / max(u_HazeHeight, 0.001));
            color = mix(color, u_HazeColor, haze * 0.55);

            // 消光抖动：把 8bit 色带打散为不可辨噪点
            // 幅度约 1/245，与真实照片的传感器噪声同量级
            color += triangularDither(gl_FragCoord.xy) / 245.0;

            gl_FragColor = vec4(color, 1.0);
        }
    """

    // ===== 体积云 =====
    // 域扭曲 FBM 生成絮状云缘 + 逐粒子随机旋转 + 深度雾化 + 四段光照分层
    const val CLOUD_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Alpha;
        attribute float a_Speed;
        attribute float a_Rotation;   // 逐粒子随机旋转弧度
        attribute float a_Depth;      // 0=近景 1=远景，用于空气透视
        varying float v_Alpha;
        varying float v_Rotation;
        varying float v_Depth;
        uniform float u_Time;
        uniform float u_SpeedMultiplier;
        uniform vec2 u_Resolution;

        void main() {
            // 远景层移动更慢（视差）：近云快、远云慢，制造纵深
            float parallax = mix(1.0, 0.35, a_Depth);
            float x = a_Position.x + u_Time * a_Speed * u_SpeedMultiplier * 0.02 * parallax;
            // 水平无缝循环
            x = mod(x, 1.2) - 0.1;

            gl_Position = vec4(x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            // 远景粒子略小，配合雾化强化空气透视
            gl_PointSize = a_Size * u_Resolution.x * 0.15 * mix(1.0, 0.7, a_Depth);

            v_Alpha = a_Alpha;
            v_Rotation = a_Rotation;
            v_Depth = a_Depth;
        }
    """

    const val CLOUD_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        varying float v_Rotation;
        varying float v_Depth;
        uniform vec3 u_CloudColor;      // 云体本色
        uniform vec3 u_HighlightColor;  // 云顶受光
        uniform vec3 u_ShadowColor;     // 云底阴影
        uniform float u_Time;
        ${'$'}COMMON

        void main() {
            // 1) 逐粒子随机旋转：破除"整片同心圆"的规整感
            vec2 p = gl_PointCoord - 0.5;
            float c = cos(v_Rotation);
            float s = sin(v_Rotation);
            vec2 coord = vec2(c * p.x - s * p.y, s * p.x + c * p.y) + 0.5;

            // 2) 域扭曲 FBM：以噪声偏移采样坐标，生成絮状而非圆盘状云缘
            vec2 noiseCoord = coord * 3.0 + vec2(u_Time * 0.012, u_Time * 0.005);
            float warp = fbm(noiseCoord);
            // 二阶扭曲：以第一次的结果再扰动一次，得到更自然的卷曲边缘
            float warp2 = fbm(noiseCoord + warp * 1.8);
            coord += (warp - 0.5) * 0.35 + (warp2 - 0.5) * 0.18;

            // 越界即丢弃，得到不规则云形
            if (coord.x < 0.0 || coord.x > 1.0 || coord.y < 0.0 || coord.y > 1.0) {
                discard;
            }

            // 3) 密度场：以到中心的距离塑造主体，叠加噪声调制内部结构
            float dist = length(p);
            float body = smoothstep(0.5, 0.12, dist);
            // 噪声调制，避免云内部是一坨均匀色块
            float density = body * mix(0.72, 1.0, warp2);
            if (density < 0.02) discard;

            // 4) 四段光照分层：云底暗 → 云体 → 云顶亮 → 受光缘
            //    用粒子内高度 y 驱动，y=0 为粒子下缘（云底），y=1 为上缘（云顶）
            float h = coord.y;
            // 受光强度受噪声调制，形成不均匀的光斑
            float lightMod = mix(0.85, 1.15, warp);
            vec3 shadow = u_ShadowColor;
            vec3 body3  = u_CloudColor;
            vec3 topLit = u_HighlightColor;
            vec3 rimLit = u_HighlightColor * 1.06;   // 边缘略过曝，模拟银边

            vec3 color = mix(shadow, body3, smoothstep(0.05, 0.45, h));
            color = mix(color, topLit, smoothstep(0.45, 0.85, h) * lightMod);
            // 云顶受光缘：最顶部提亮，形成"银边"
            color = mix(color, rimLit, smoothstep(0.86, 1.0, h) * lightMod * 0.7);

            float alpha = density * v_Alpha;

            // 5) 深度雾化：远景云混入天空雾霭色，还原空气透视
            //    指数衰减与大气消射的波长依赖一致
            vec3 fogColor = u_ShadowColor * 0.5 + u_CloudColor * 0.5;
            float fogAmount = smoothstep(0.25, 1.0, v_Depth) * 0.75;
            color = mix(color, fogColor, fogAmount);

            // 抖动同样施加到云上，避免云体内部出现色带
            color += triangularDither(gl_FragCoord.xy + v_Rotation * 31.0) / 245.0;

            gl_FragColor = vec4(color, alpha);
        }
    """

    // ===== 雨滴粒子 =====
    // 逐粒子随机旋转的细长雨条，模拟真实雨滴的随机倾角
    const val RAIN_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Alpha;
        attribute float a_Speed;
        attribute float a_Rotation;
        attribute float a_Depth;
        varying float v_Alpha;
        varying float v_Rotation;
        varying float v_Depth;
        uniform float u_Time;
        uniform float u_SpeedMultiplier;
        uniform vec2 u_Resolution;

        void main() {
            // 雨滴下落：远景速度更慢（视差），营造纵深
            float parallax = mix(1.0, 0.4, a_Depth);
            float speed = a_Speed * u_SpeedMultiplier * parallax;
            float y = mod(a_Position.y - u_Time * speed, 1.2) - 0.1;
            // 轻微横向摆动（风），近景摆幅更大
            float sway = sin(u_Time * 1.6 + a_Position.y * 9.0) * 0.006 * mix(1.0, 0.4, a_Depth);
            float x = a_Position.x + sway;

            gl_Position = vec4(x * 2.0 - 1.0, y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.003 * mix(1.0, 0.65, a_Depth);

            v_Alpha = a_Alpha;
            v_Rotation = a_Rotation;
            v_Depth = a_Depth;
        }
    """

    const val RAIN_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        varying float v_Rotation;
        varying float v_Depth;
        uniform float u_Time;
        ${'$'}COMMON

        void main() {
            vec2 p = gl_PointCoord - 0.5;
            // 逐雨滴随机倾角：真实降雨的雨条并非完全平行
            float c = cos(v_Rotation);
            float s = sin(v_Rotation);
            vec2 coord = vec2(c * p.x - s * p.y, s * p.x + c * p.y);

            // 细长雨条：横向窄、纵向长
            float width = 0.055;
            if (abs(coord.x) > width) discard;

            // 横向呈软边（不是硬边线），纵向两端渐隐
            float across = 1.0 - abs(coord.x) / width;
            float along = 1.0 - abs(coord.y) * 1.6;
            float alpha = across * max(along, 0.0) * v_Alpha;

            // 雨条颜色：略带蓝灰，受光后接近白
            // 远景更暗更淡（空气透视）
            vec3 near = vec3(0.80, 0.86, 0.93);
            vec3 far = vec3(0.55, 0.62, 0.72);
            vec3 color = mix(near, far, v_Depth);

            gl_FragColor = vec4(color, alpha * 0.72);
        }
    """

    // ===== 雪花粒子 =====
    // 六角对称晶体，缓慢下落 + 自转
    const val SNOW_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Alpha;
        attribute float a_Speed;
        attribute float a_Rotation;
        attribute float a_Depth;
        varying float v_Alpha;
        varying float v_Rotation;
        varying float v_Depth;
        uniform float u_Time;
        uniform float u_SpeedMultiplier;
        uniform vec2 u_Resolution;

        void main() {
            float parallax = mix(1.0, 0.35, a_Depth);
            // 雪花下落慢且有横向漂移（真实雪花的摆动轨迹）
            float y = mod(a_Position.y - u_Time * a_Speed * u_SpeedMultiplier, 1.2) - 0.1;
            float drift = sin(u_Time * 0.7 + a_Position.y * 6.0) * 0.012;
            float x = a_Position.x + drift;

            gl_Position = vec4(x * 2.0 - 1.0, y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.004 * mix(1.0, 0.7, a_Depth);

            v_Alpha = a_Alpha;
            // 雪花自转：模拟晶体的随机取向
            v_Rotation = a_Rotation + u_Time * (0.15 + a_Speed * 2.0);
            v_Depth = a_Depth;
        }
    """

    const val SNOW_FRAGMENT = """
        precision mediump float;
        varying float v_Alpha;
        varying float v_Rotation;
        varying float v_Depth;
        ${'$'}COMMON

        void main() {
            vec2 p = gl_PointCoord - 0.5;
            float c = cos(v_Rotation);
            float s = sin(v_Rotation);
            vec2 coord = vec2(c * p.x - s * p.y, s * p.x + c * p.y);
            float dist = length(coord);
            if (dist > 0.5) discard;

            // 六角对称：叠加三组夹角 60° 的余弦瓣，逼近真实雪花晶体轮廓
            float ang = atan(coord.y, coord.x);
            float hexPattern =
                abs(cos(ang * 3.0)) * 0.5 + abs(cos(ang * 3.0 + PI / 3.0)) * 0.5;
            float crystal = smoothstep(0.5, 0.16, dist) * mix(0.72, 1.0, hexPattern);

            float alpha = crystal * v_Alpha;
            // 远景雪花更淡（空气透视）
            vec3 color = mix(vec3(1.0), vec3(0.82, 0.86, 0.92), v_Depth);

            gl_FragColor = vec4(color, alpha * 0.92);
        }
    """

    // ===== 星星（夜间） =====
    // 分层星等 + 缓慢闪烁 + 大气消光（低空星更暗更红）
    const val STAR_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        attribute float a_Phase;
        attribute float a_Mag;    // 星等（0~1），影响亮度与色温
        varying float v_Brightness;
        varying float v_Mag;
        uniform float u_Time;
        uniform vec2 u_Resolution;
        void main() {
            gl_Position = vec4(a_Position.x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.002;
            // 大气闪烁：不同星闪烁相位与幅度不同，低频更接近真实
            float twinkle = 0.72 + 0.28 * sin(u_Time * 1.3 + a_Phase)
                                 * sin(u_Time * 0.47 + a_Phase * 1.7);
            v_Brightness = twinkle;
            v_Mag = a_Mag;
        }
    """

    const val STAR_FRAGMENT = """
        precision mediump float;
        varying float v_Brightness;
        varying float v_Mag;
        ${'$'}COMMON
        void main() {
            vec2 p = gl_PointCoord - 0.5;
            float dist = length(p);
            if (dist > 0.5) discard;

            // 核心紧致 + 外围柔和光晕，模拟点光源的衍射观感
            float core = smoothstep(0.30, 0.0, dist);
            float halo = smoothstep(0.5, 0.08, dist) * 0.35;
            float alpha = (core + halo) * v_Brightness * mix(0.35, 1.0, v_Mag);

            // 色温：亮星偏白，暗星偏暖（真实低空星的消光红化）
            vec3 cool = vec3(0.86, 0.91, 1.0);
            vec3 warm = vec3(1.0, 0.93, 0.85);
            vec3 color = mix(warm, cool, v_Mag);

            gl_FragColor = vec4(color, alpha);
        }
    """

    // ===== 太阳 / 月亮 =====
    // 米氏散射前向峰：核心 + 内晕 + 外晕 + 柔和边缘
    const val SUN_VERTEX = """
        attribute vec2 a_Position;
        attribute float a_Size;
        uniform vec2 u_Resolution;
        void main() {
            gl_Position = vec4(a_Position.x * 2.0 - 1.0, a_Position.y * 2.0 - 1.0, 0.0, 1.0);
            gl_PointSize = a_Size * u_Resolution.y * 0.08;
        }
    """

    const val SUN_FRAGMENT = """
        precision mediump float;
        uniform vec3 u_Color;
        uniform float u_Time;
        uniform float u_Intensity;
        ${'$'}COMMON
        void main() {
            vec2 p = gl_PointCoord - 0.5;
            float dist = length(p);
            if (dist > 0.5) discard;

            // 三层光晕模拟米氏散射：紧致核心 + 中距内晕 + 广域外晕
            float core = smoothstep(0.14, 0.0, dist);
            float inner = smoothstep(0.26, 0.05, dist) * 0.42;
            float outer = smoothstep(0.5, 0.12, dist) * 0.16;

            // 边缘柔化：避免硬边圆盘感
            float edge = 1.0 - smoothstep(0.44, 0.5, dist);
            float alpha = (core + inner + outer) * edge * u_Intensity;

            // 极缓慢的呼吸（真实日晕随大气扰动轻微变化）
            float breathe = 1.0 + 0.03 * sin(u_Time * 0.5);
            gl_FragColor = vec4(u_Color * breathe, alpha);
        }
    """
}

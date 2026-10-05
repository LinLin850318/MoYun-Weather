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
    // 云形贴图 + 多通道噪声位移 + 真实深度雾化
    //
    // 与早期"圆盘渐变 + 域扭曲 FBM"版本的关键差异：
    //
    // 1. **顶点属性打包**：尺寸/旋转角/贴图通道/透明度四合一进一个 vec4，
    //    噪声通道索引塞进 position.w。整颗粒子只需 2 个 vec4（32 字节），
    //    相比"每个属性一个 location"把顶点带宽减半。
    //
    // 2. **贴图化云形**：云的形状来自云形贴图（RGBA 四通道各存一种形态），
    //    噪声贴图（RGBA 四通道各存一种尺度的 FBM）按粒子索引取通道做域位移。
    //    逐粒子索引错开后，同一帧内相邻粒子的翻涌方向与粗细都不同。
    //
    // 3. **真实深度**：深度雾化与距离淡出都基于透视变换后的**视空间深度**
    //    （顶点算出、经 varying 插值传入片元），而不是逐粒子的估算深度参数，
    //    因此与深度测试、透视投影三者严格一致。
    //
    // 4. **点精灵内旋转**：旋转量在顶点算好cos/sin 传下去，片元里零三角函数。
    const val CLOUD_VERTEX = """
        #version 300 es
        precision highp float;

        // 位置：xy = 视空间坐标，z = 视空间深度（负值，相机朝 -z 看），w = 噪声通道索引
        layout(location = 0) in vec4 position;
        // 打包属性：x = 尺寸, y = 旋转角(弧度), z = 云形贴图通道索引, w = 透明度
        layout(location = 1) in vec4 attrib;

        uniform mat4  u_projView;
        uniform float u_pointSizeScale;  // 点尺寸整体缩放（随分辨率自适应）
        uniform float u_maxPointSize;    // 驱动上报的点尺寸上限，必须钳制
        uniform float u_time;
        uniform float u_speedMultiplier;
        uniform float u_frustumTanX;     // tan(水平半 FOV)
        uniform float u_frustumTanY;     // tan(垂直半 FOV)
        uniform vec2  u_depthRange;      // (最近深度, 最远深度)，用于归一化视差

        out float v_cos;
        out float v_sin;
        out float v_alpha;
        out float v_viewDepth;           // 视空间深度，驱动空气透视与距离淡出
        // 通道索引用 flat：同一粒子内所有片元必须取到同一通道。
        // 若走插值会在点精灵三角化时产生通道撕裂（同一朵云出现彩虹边）。
        // 用 flat float（而非 flat int）：部分移动 GPU 驱动对 int varying 支持不稳，
        // float 是绝对安全的；索引取整在片元内做。
        flat out float v_texIndex;
        flat out float v_noiseIndex;

        void main() {
            float depth = max(-position.z, 0.001);

            // 归一化深度 0(近)~1(远)
            float dn = clamp(
                (depth - u_depthRange.x) / max(u_depthRange.y - u_depthRange.x, 0.001),
                0.0, 1.0);

            // 视锥在该深度的半宽/半高。
            // 顶点数据里存的是**视锥归一化坐标**，此处再乘回实际尺度 ——
            // 这样粒子缓冲与分辨率/横竖屏无关，无需在 onSurfaceChanged 重建。
            float halfH = u_frustumTanY * depth;
            float halfW = u_frustumTanX * depth;

            // 逐粒子漂移速度：由位置与旋转角派生的伪随机数，
            // 避免所有云同速平移形成"整体平移壁纸"的观感。
            float seed = fract(sin(dot(position.xy + attrib.y, vec2(12.9898, 78.233))) * 43758.545);
            float speed = 0.25 + 0.75 * seed;
            // 视差：远景云移动更慢，制造纵深
            float parallax = mix(1.0, 0.35, dn);

            // 水平无缝循环：以「该粒子深度处的视锥宽度」为周期。
            // 位移量正比于 halfW，故屏幕上的移动速度恒定（不受透视缩放影响），
            // 且每个粒子各自独立循环，不会出现整体跳变。
            float period = 2.0 * halfW;
            float drift = u_time * speed * parallax * u_speedMultiplier * 0.05 * halfW;
            float xNorm = mod(position.x + drift / halfW + 1.0, 2.0) - 1.0;

            // 缓慢的垂直起伏，幅度同样随视差衰减
            float yNorm = position.y
                        + sin(u_time * 0.12 * parallax + seed * 6.2831) * 0.06 * dn;

            // 点尺寸：云是"天幕"而非独立物体，屏幕投影尺寸应**基本恒定**，
            // 只保留轻微的深度变化（远云略大，强化纵深）。
            // 若严格按 depth 补偿透视，近景云会缩成几个像素的碎点、远景云糊满全屏，
            // 因此只取 depth 的部分幂次（0.58~1.0，约1.7 倍跨度）。
            float sizeComp = 0.55 + 0.45 * (depth / max(u_depthRange.y, 0.001));
            // 钳制到驱动上限：超限的点精灵行为未定义（部分设备直接不绘制）
            gl_PointSize = clamp(attrib.x * u_pointSizeScale * sizeComp, 1.0, u_maxPointSize);
            gl_Position = u_projView * vec4(xNorm * halfW, yNorm * halfH, position.z, 1.0);

            // 逐粒子随机旋转：破除点精灵的规整轴对齐感。
            // cos/sin 在顶点算好后传给片元，片元里零三角函数运算。
            v_cos = cos(attrib.y);
            v_sin = sin(attrib.y);
            v_alpha = attrib.w;

            v_viewDepth = depth;

            // 通道索引：+0.5 后取整（写回 float varying，避免 int varying 驱动兼容问题）
            v_texIndex = attrib.z + 0.5;
            v_noiseIndex = position.w + 0.5;
        }
    """

    const val CLOUD_FRAGMENT = """
        #version 300 es
        precision highp float;

        in float v_cos;
        in float v_sin;
        in float v_alpha;
        in float v_viewDepth;
        flat in float v_texIndex;
        flat in float v_noiseIndex;

        uniform sampler2D u_cloudMap;     // 云形遮罩：RGBA 四通道各存一种云形
        uniform sampler2D u_noiseMap;     // 噪声：RGBA 四通道各存一种尺度的 FBM
        uniform float u_time;
        uniform float u_timeFactor;       // 噪声流动速度
        uniform float u_displaceScale;    // 噪声位移幅度（0 关闭域扭曲）
        uniform vec3  u_topColor;         // 云顶受光色
        uniform vec3  u_bottomColor;      // 云底阴影色
        uniform vec3  u_fogColor;         // 大气消光雾色
        uniform float u_fogDensity;       // 雾浓度：越大远景褪色越快
        uniform float u_edgeSoftness;     // 深度淡出指数：越大近处越实
        uniform float u_alphaScale;       // 整体不透明度

        out vec4 outColor;
        ${'$'}COMMON

        // 用常量索引取通道，避免部分移动 GPU 驱动（Mali/Adreno 旧版）对
        // 「vec4[变量int]」动态索引的编译期误编译或执行期原生 GPU fault
        // （表现为着色器能编译通过、但一执行就 SIGSEGV、进程无日志秒退）。
        // 动态索引在某些驱动上是已知不稳定项，这里全部改为常量索引 .r/.g/.b/.a。
        float sampleChannel(vec4 tex, float idx) {
            int i = int(floor(idx + 0.5));
            if (i <= 0) return tex.r;
            else if (i == 1) return tex.g;
            else if (i == 2) return tex.b;
            return tex.a;
        }

        void main() {
            // 1) 逐粒子随机旋转（cos/sin 已在顶点算好）
            float x = gl_PointCoord.x - 0.5;
            float y = gl_PointCoord.y - 0.5;
            vec2 coord = vec2(v_cos * x - v_sin * y, v_sin * x + v_cos * y) + 0.5;

            // 2) 噪声域位移：按粒子取噪声贴图的一个通道。
            //    不同粒子用不同通道，翻涌方向与尺度天然错开。
            //    注意这里用未旋转的 gl_PointCoord 做采样，保证旋转只影响形状、
            //    不影响噪声本身的各向同性（否则噪声会跟着粒子一起转，
            //    旋转与噪声的相关性会让云看起来在"拧麻花"）。
            //
            //    u_time 以秒计且持续累加，1 小时后即达 3600，
            //    再与 u_timeFactor 相乘会让 float有效位数急剧下降
            //    （噪声动画在长时间运行后出现"卡住不动"）。
            //    故先用 fract 把时间折回[0,1) 周期 —— 噪声贴图是 REPEAT 的，
            //    折回等价于整数个周期，视觉上完全无缝。
            vec2 flow = fract(vec2(u_time, u_time * 0.6) * u_timeFactor);
            vec2 noiseCoord = gl_PointCoord.st + flow;
            vec4 displace = texture(u_noiseMap, noiseCoord);
            float d = sampleChannel(displace, v_noiseIndex);
            coord += (d - 0.5) * u_displaceScale;

            // 3) 越界丢弃：得到不规则絮状云缘
            if (coord.x < 0.0 || coord.x > 1.0 || coord.y < 0.0 || coord.y > 1.0) {
                discard;
            }

            // 4) 云形遮罩：按粒子索引取对应通道，得到 4 种云形态之一
            vec4 cloudTex = texture(u_cloudMap, coord);
            float mask = sampleChannel(cloudTex, v_texIndex);
            // 阈值化：把连续遮罩压成明确的云缘，同时柔化过渡
            float alpha = smoothstep(0.08, 1.0, mask);
            if (alpha < 0.004) discard;

            // 5) 云顶受光 → 云底背光：粒子内 y 越大越靠云底
            float h = smoothstep(0.25, 1.0, gl_PointCoord.y);
            vec3 color = mix(u_topColor, u_bottomColor, h);
            // 噪声调制受光强度：同一朵云内部也有明暗起伏，避免整片死白
            color *= mix(0.88, 1.12, displace.r);

            // 6) 真实深度雾化：远景混入大气消光色，还原空气透视。
            //    用指数消光 exp(-k·d) 而非线性 mix —— 真实大气消光是指数律的。
            //    （参考实现里 smoothstep(0.0, -60.0, depth) 的 edge0 > edge1
            //      违反 GLSL 规范、结果未定义，且 depth 已归一化到 [-1,1]，
            //      -60 的量级使该式几乎恒为 0，等于没有雾化，故改为指数律。）
            float dist = max(v_viewDepth, 0.0);
            float fog = 1.0 - exp(-u_fogDensity * dist);
            fog = clamp(fog, 0.0, 1.0);
            color = mix(color, u_fogColor, fog);
            // 雾中云的不透明度也同步下降，避免远景堆积成一片死白
            alpha *= mix(1.0, 0.75, fog);

            // 7) 距离淡出：近处清晰、远处消隐
            //    同样基于真实深度，保证与雾化、深度测试三者一致
            float depthFade = 1.0 / (1.0 + pow(dist * 0.06, u_edgeSoftness));
            alpha *= depthFade;

            // 8) 逐粒子透明度
            alpha *= v_alpha * u_alphaScale;
            if (alpha < 0.004) discard;

            // 抖动：消除云体大面积渐变上的 8bit 色带
            color += triangularDither(gl_FragCoord.xy) / 245.0;

            outColor = vec4(color, alpha);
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

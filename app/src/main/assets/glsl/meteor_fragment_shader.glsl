#version 300 es
precision highp float;

in vec2 vUv;
in float starID;
in float curtTime;
in float uLife1;
out vec4 oFragColor;

uniform vec2 uResolution;
uniform float uSpeed;
uniform float uOpacity;

float PI = 3.1415926;
float PI2 = 6.2831852;

float randomFloat(in float value, in float seed) {
    return fract(sin(value * 999.9) * seed);
}

//生成随机位置
vec2 randVector(in vec2 vec, in float seed) {
    return vec2(fract(sin(vec.x * 999.9 + vec.y) * seed), fract(sin(vec.y * 999.9 + vec.x) * seed));
}

/* 画流星 */
vec3 drawMeteor(vec2 newUV, float curtTime, float life, float angle, vec2 position) {
    //总控
    if (curtTime >= life) return vec3(0.); //超出生命周期的直接隐藏
    vec3 starColor = vec3(1.0f);        // 流星的颜色
    float ShowTime = 0.3 * life; //流星的显示动画的时长
    float HideTime = 0.5 * life; //流星的隐藏动画的时长

    //UV变化
    newUV += position;
    newUV *= 10.; //uv缩放
    float angleInRadians = angle * PI / 180.; //旋转画布
    vec2 rotation = vec2(sin(angleInRadians), cos(angleInRadians));
    newUV = vec2(newUV.x * rotation.y + newUV.y * rotation.x, newUV.y * rotation.y - newUV.x * rotation.x);

    //创建轨道
    newUV.x = newUV.x * 50.;    // 放大x轴坐标，乘的数字即雨滴的轨道数量
    newUV.y *= 0.15; //缩小y坐标
    float dx = fract(newUV.x); // 给x轴坐标取小数，生成竖向阶梯
    newUV.x = floor(newUV.x); //每个竖轨道内的x坐标是固定的
    if (newUV.x != 0.) return vec3(0.); //只保留一个流星

    //速度控制
    float time = curtTime * 0.4; //时间
    float speed = uSpeed; //每个竖条内获得统一的随机值，-0.4～1

    //绘制原始条带
    float trail = 35.; //每个竖条根据速度，计算一个统一的值
    float yv = fract(newUV.y + time * speed) * trail; //根据竖条内的y坐标和一些随机值，计算在y轴上变化的yv
    yv = 1.0 / yv; //生成向下的条带
    if (floor((newUV.y + time * speed) / 1.) != 0.) yv = 0.; //同一生命周期内只能出现一个流星，避免尾部循环第二个
    float originalLine = yv;

    //控制流星的长度
    float trailControl = 0.;
    float alphaControl = 1.;
    if (curtTime <= ShowTime) {
        trailControl = mix(1., 0., pow((curtTime / ShowTime), 0.06));
        alphaControl = mix(0., 1., curtTime / ShowTime * 1.7);
    } else if ((life - curtTime) <= HideTime) {
        trailControl = mix(1., 0., pow(((life - curtTime) / HideTime), 0.1));
        alphaControl = mix(0., 1., (life - curtTime) / HideTime);
    }
    yv = clamp(yv * yv, 0., 1.);
    //yv = smoothstep(trailControl, 1., yv);
    yv = smoothstep(trailControl, 1., yv);

    //绘制圆形头部
    yv = sin(yv * PI) * (speed * 5.0); //给条带加模糊（同时产生了向上偏移）
    float d2 = sin(dx * PI);
    yv *= d2 * d2; //生成圆形头

    //输出结果
    starColor = starColor * yv * alphaControl/*  + glowColor */; //添加颜色
    return starColor;
}

vec4 weatherEffect(vec2 uv) {

    vec4 color = vec4(0.0);
    vec2 coord = uv * uResolution.xy; //像素坐标

    vec2 newUV = (coord.xy - 0.5 * uResolution.xy) / uResolution.y; //创建坐标系，y轴从下到上是-0.5～0.5，x轴是从左到右理论上是-0.5～0.5，但是会跟随画面被等比裁切。新坐标系的原点在屏幕中央。

    float randomAngleTmp = mix(280., 295., randomFloat(starID, 8349.71));
    vec2 randomPosition = vec2(mix(-0.3, -0.4, randomFloat(starID, 636.93)), mix(-0.3, -0.6, randomFloat(starID, 748.91)));
    vec3 starColor = drawMeteor(newUV, curtTime, uLife1, randomAngleTmp, randomPosition);

    color = vec4(starColor, 1.0);

    color *= uv.y;

    return color;
}

void main() {
    vec2 uv = vUv;

    vec4 effect = weatherEffect(uv);
    effect.a *= uOpacity;

    oFragColor = effect;
}
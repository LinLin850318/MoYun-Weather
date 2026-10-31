#version 300 es
uniform mat4 uMatrix;
uniform vec2 uResolution;
in vec3 aPosition;
in vec2 aUv;
out vec2 vUv;
void main() {
    vUv = aUv;
    float screenAspect = uResolution.x / uResolution.y;
    // 图片资源宽高比
    float imageAspect = 3.08;
    vec4 tPosition = uMatrix * vec4(aPosition, 1.0);
        // 放大系数1.7
        float scale = max(1.7 / screenAspect, 1.0);
        // 保持比例称满窗口
        tPosition.y *= screenAspect / imageAspect;
        // 按照中心原点放大
        tPosition.xy *= vec2(scale, scale);
        // 靠顶显示
        tPosition.y += (1.0 - 1.7 / imageAspect);
    gl_Position = tPosition;
}
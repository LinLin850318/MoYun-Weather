#version 300 es
precision mediump float;
in vec4 vColor;
uniform sampler2D uDiffuseTexture;
out vec4 oFragColor;
uniform float uOpacity;

in float cosAngle;
in float sinAngle;
in float alpha;
void main() {

    // 计算旋转后的纹理坐标
    vec2 rotatedCoord;
    vec2 center = vec2(0.5); // 假设旋转中心是纹理中心

    // 将坐标平移到中心，旋转，再平移回去
    rotatedCoord = gl_PointCoord - center;
    rotatedCoord = vec2(
        rotatedCoord.x * cosAngle - rotatedCoord.y * sinAngle,
        rotatedCoord.x * sinAngle + rotatedCoord.y * cosAngle
    );
    rotatedCoord += center;

    // 采样纹理
    vec4 color = texture(uDiffuseTexture, rotatedCoord);
    oFragColor = color;
    oFragColor.a *= alpha * 0.5 * uOpacity;
}

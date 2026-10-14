#version 300 es

in vec4 aPosition;
in float aAlpha;
uniform mat4 uMatrix;
uniform float uPointSize;
uniform float uPointScaleRadio;
out float cosAngle;
out float sinAngle;
out float alpha;
void main() {
    gl_Position = uMatrix * vec4(aPosition.x, aPosition.y, 1.0, 1.0);
    gl_PointSize = aPosition.z * uPointScaleRadio;
    float angle = aPosition.w;
    cosAngle = cos(angle);
    sinAngle = sin(angle);
    alpha = aAlpha;
}

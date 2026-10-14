#version 300 es

in vec3 aPosition;
in float aAlpha;
uniform mat4 uMatrix;
//uniform float uPointSize;
out float alpha;

void main() {
    gl_Position = uMatrix * vec4(aPosition.xy, 1.0, 1.0);
    gl_PointSize = aPosition.z * aAlpha;
    alpha = aAlpha;
}

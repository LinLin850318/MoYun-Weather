#version 310 es
precision lowp float;
in vec4 vUv;
in vec2 vDepth;
out vec4 oFragColor;

uniform sampler2D uTexColor;
uniform sampler2D uBlurTexColor;
uniform float alpha;
void main() {
    vec4 col = vec4(0.0);
    if (vDepth.x < vDepth.y) {
        col = texture(uBlurTexColor, vUv.xy);
    } else {
        col = texture(uTexColor, vUv.xy);
    }
    oFragColor = vec4(col.xyz, col.a*vUv.w*alpha*0.8);
}
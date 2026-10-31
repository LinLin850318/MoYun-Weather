#version 300 es
precision mediump float;
in vec2 vUv;

uniform float uOpacity;
uniform sampler2D uTex;

out vec4 oFragColor;

void main() {
    vec4 color = texture(uTex, vec2(vUv.x, 1.0-vUv.y));
    color.a *= uOpacity;
    oFragColor = color;
}
#version 300 es
precision mediump float;
uniform sampler2D uTex;
uniform float uOpacity;
in vec2 vUv;
out vec4 oFragColor;

void main() {
    oFragColor = texture(uTex, vUv)*uOpacity;
}

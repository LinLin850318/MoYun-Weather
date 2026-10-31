#version 300 es
precision highp float;

in vec2 vUv;
out vec4 o_FragColor;

uniform sampler2D SkyLut_last;
uniform sampler2D SkyLut_new;
uniform float percent;

void main() {
    vec2 uv = vec2(0.5, vUv.y);
    o_FragColor = vec4(mix(texture(SkyLut_last, uv).rgb, texture(SkyLut_new, uv).rgb, percent), 1.0);
}
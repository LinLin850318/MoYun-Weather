#version 300 es
precision mediump float;
in vec2 vUv;

out vec4 oFragColor;

uniform sampler2D mainTexture;
uniform float alpha;

void main() {
    vec4 col = texture(mainTexture, vUv);
    oFragColor = vec4(col.xyz, col.w*alpha);
}
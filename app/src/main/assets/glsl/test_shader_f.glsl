#version 300 es
precision mediump float;
in vec2 vUv;
uniform sampler2D uTex;
out vec4 FragColor;

void main()
{
    FragColor = vec4(vec3(texture(uTex, vUv)), 1.0);
} 
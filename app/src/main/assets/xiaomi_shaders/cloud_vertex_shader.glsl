#version 300 es
uniform mat4 uMatrix;
uniform bool uRowLoop;

in vec3 aPosition;
in vec2 aUv;

out vec2 vUv;
out vec2 vUvY;
out vec2 vPosition;

#define TEXTURE_PART_NUM 2.0

void main() {
    vUv = vec2(aUv.x, 1. - aUv.y);
    vUv.x *= uRowLoop ? 4.0 : 1.0;

    vUvY = vec2(vUv.y);
    vUvY.x /= TEXTURE_PART_NUM;
    vUvY.y /= TEXTURE_PART_NUM;
    vUvY.y += 1. / TEXTURE_PART_NUM;

    vec4 p = uMatrix * vec4(aPosition, 1.0);
    p /= p.w;
    vPosition = p.xy;
    gl_Position = p;
}
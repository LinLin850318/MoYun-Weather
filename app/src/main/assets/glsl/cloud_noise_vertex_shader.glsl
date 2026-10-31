#version 300 es
uniform mat4 uMatrix;

in vec3 aPosition;
in vec2 aUv;

out vec2 vUv;
out vec2 texCoord;
void main() {
    vUv = aUv;
    texCoord = aUv;
    gl_Position = uMatrix * vec4(aPosition, 1.0);
}

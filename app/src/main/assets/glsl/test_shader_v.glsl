#version 300 es
in vec2 aPos;
in vec2 aUV;
out vec2 vUv;

void main()
{
    vUv = aUV;
    gl_Position = vec4(aPos.x, aPos.y, 0.0, 1.0);
}
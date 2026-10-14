#version 300 es

//in vec2 aPosition;
layout (location = 0) in vec2 aPosition;
uniform mat4 uMatrix;

void main() {
    gl_Position = uMatrix * vec4(aPosition.x, aPosition.y, -1.0, 1.0);
}

#version 300 es

in vec2 aPosition;
uniform mat4 uMatrix;
uniform float uPointSize;

void main() {
  gl_Position = uMatrix * vec4(aPosition, 1.0, 1.0);
  gl_PointSize = uPointSize;
}

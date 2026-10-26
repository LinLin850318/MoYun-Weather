uniform mat4 uMVPMatrix;
attribute vec4 aVertexCoord;
attribute vec4 aVertexColor;
varying vec4 vVertexColor;

void main() {
    gl_Position = uMVPMatrix * aVertexCoord;
    vVertexColor = aVertexColor;
}
attribute vec4 aPosition;
attribute vec2 aTexCoord;
varying vec2 vTexCoord;
varying float vHeight;
void main() {
    vTexCoord = aTexCoord;
    vHeight = aPosition.y * 0.5 + 0.5;
    gl_Position = aPosition;
}

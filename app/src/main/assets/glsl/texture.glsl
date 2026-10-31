attribute vec4 aPosition;   // in 2d worldspace
attribute vec2 aTexCoord;   // texture coordinates for vertex
uniform mat4 uMvpTransform; // transforms from worldspace to clip space
varying vec2 vTexCoord;          // output original texture coords for fragment
                                 // shader. [0,1]

void main() {
    gl_Position = uMvpTransform * aPosition;
    vTexCoord = aTexCoord;
}

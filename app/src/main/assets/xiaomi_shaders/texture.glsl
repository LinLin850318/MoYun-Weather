
uniform mat4 uMvpTransform;
in vec2 aTexCoord;
out vec2 vTexCoord;

void main() {
    gl_Position = uMvpTransform * aPosition;
    vTexCoord = aTexCoord;
}

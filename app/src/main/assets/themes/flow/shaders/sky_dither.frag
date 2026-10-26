precision highp float;

const float COLOR = 255.0;
const vec2 CVEC = vec2(12.9898,78.233);
const float FACTOR = 43758.5453;
uniform float uRandomMultiple;
varying vec4 vVertexColor;

// generate a random num [0..1)
float rand(vec2 v) {
    return fract(sin(dot(v.xy ,CVEC)) * FACTOR);
}

// random dither, add a random for current color's rgb component
vec4 randomDither() {
    float random = rand(gl_FragCoord.xy)*uRandomMultiple;
    float r = (vVertexColor.r*COLOR + random)/COLOR;
    float g = (vVertexColor.g*COLOR + random)/COLOR;
    float b = (vVertexColor.b*COLOR + random)/COLOR;
    return vec4(r, g, b, vVertexColor.a);
}

void main() {
    vec4 color = randomDither();
    gl_FragColor = vec4(color.rgb, color.a);
}
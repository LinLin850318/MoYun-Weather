#version 300 es
precision lowp float;
uniform sampler2D uTex;
in vec2 vUv;
out vec4 oFragColor;
#define FLT_EPS             0.00006103515625
uniform bool uPreMult;


void main() {
    oFragColor = texture(uTex, vUv);
    if(uPreMult){
        oFragColor.rgb *= 1.0/(oFragColor.a + FLT_EPS);
    }
}

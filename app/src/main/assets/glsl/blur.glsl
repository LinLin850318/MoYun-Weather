#version 300 es

precision mediump float;
uniform sampler2D uBlurTexture;
in vec2 vBlurTexCoords[5];
out vec4 oFragColor;
void main()
{
    vec4 sum = vec4(0.0);
    sum += texture(uBlurTexture, vBlurTexCoords[0]) * 0.164074;
    sum += texture(uBlurTexture, vBlurTexCoords[1]) * 0.216901;
    sum += texture(uBlurTexture, vBlurTexCoords[2]) * 0.23805;
    sum += texture(uBlurTexture, vBlurTexCoords[3]) * 0.216901;
    sum += texture(uBlurTexture, vBlurTexCoords[4]) * 0.164074;
    oFragColor = sum;
    //oFragColor = vec4(1.0,1.0,0.0,0.5);
}

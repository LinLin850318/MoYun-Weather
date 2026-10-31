#version 300 es
precision mediump float;
in vec2 vUv;
uniform sampler2D uTex;
out vec4 oFragColor;

#define BLOOM_QUALITY 3

vec3 textureBlur(in int size) {
    vec2 coord = vUv;
    vec2 texelSize = 1.0 / vec2(textureSize(uTex, 0));

    float lod = ceil(-log2(1.0 - coord.x));

    vec2 tileCoord = coord;
    tileCoord -= 1.0 - exp2(1.0 - lod);
    tileCoord *= exp2(lod);

    // Saturate the coord
    if(any(greaterThanEqual(vec2(0.0), tileCoord)))return vec3(0.0);
    if(any(greaterThanEqual(tileCoord, vec2(1.0))))return vec3(0.0);

    float maxLength = length(vec2(size));

    vec4 color = vec4(0.0);
    for(int i = -size; i <= size; i++) {
        vec2 offset = vec2(0, i);
        float weight = 1.0 - smoothstep(0.0, 1.0, sqrt(length(offset) / maxLength));

        vec2 sampleCoord = coord + texelSize * offset;

        color.xyz += texture(uTex, sampleCoord).xyz * weight;
        color.w   += weight;
    }
    return color.xyz / color.w;
}

void main() {
    oFragColor.xyz = textureBlur(BLOOM_QUALITY);
    oFragColor.w   = 1.0;
}

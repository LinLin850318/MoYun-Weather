#version 300 es
precision highp float;
in vec2 vUv;
uniform sampler2D uTex;
uniform sampler2D uBlurTex;
uniform float uRange;

out vec4 oFragColor;

#define BLOOM_LEVELS 3
#define BLOOM_STRENGTH 1.0

vec3 readBloomTile(in float lod) {
    // Calculate those values to compute both tile transform and sampling bounds
    float offset = 1.0 - exp2(1.0 - lod);
    float width = exp2(-lod);
    vec2 coord = vUv;

    // Inverse atlas transform
    coord *= width; // /= exp2(lod)
    coord += offset;

    vec2 bounds = vec2(offset, offset + width);
    vec2 texelSize = 1.0 / vec2(textureSize(uBlurTex, 0));
    float margin = max(texelSize.x, texelSize.y);
    bounds.x += margin;
    bounds.y -= margin;
    coord = clamp(coord, bounds.x, bounds.y);

    return texture(uBlurTex, coord).xyz;
}

vec3 getBloom() {
    float weight = 1.0;
    vec4 color = vec4(0.0);
    for(int i = 1; i <= BLOOM_LEVELS; i++) {
        color.xyz += readBloomTile(float(i)) * weight;
        color.w   += weight;
        weight *= 0.667;
    }
    return color.xyz / color.w;
}

vec3 tonemapACES(in vec3 color) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 1.5;
    return clamp((color * (a * color + b)) / (color * (c * color + d) + e), 0.0, 1.0);
}

void main() {
    vec2 uv = vUv;

    oFragColor.xyz  = texture(uTex, uv).xyz;
    oFragColor.xyz += getBloom() * BLOOM_STRENGTH;

    oFragColor.xyz  = tonemapACES(oFragColor.xyz);
    oFragColor.xyz  = pow(oFragColor.xyz, vec3(1.0 / 2.2)) * uRange;
    //
    oFragColor.w    = (oFragColor.x + oFragColor.y + oFragColor.z) / 2.7;

    //fragColor = texture(iChannel0, uv);
}
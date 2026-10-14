#version 320 es
precision highp float;
in vec2 vUv;
uniform sampler2D uTex;

#define BLOOM_LEVELS 3
#define BLOOM_THRESHOLD 0.1

out vec4 oFragColor;

float luma(in vec3 color) {
    return dot(color, vec3(0.299, 0.587, 0.114));
}

vec3 writeBloomTile(float lod) {
    vec2 coord = vUv;
    coord -= 1.0 - exp2(1.0 - lod);
    coord *= exp2(lod);

    coord *= step(0., coord.x);
    coord *= step(0., coord.y);
    coord *= step(coord.x, 1.);
    coord *= step(coord.y, 1.);

    // Saturate the coord
    // Apply threshold
    vec3 color = textureLod(uTex, coord, lod).xyz;
    if(coord.x == 0.0 && coord.y == 0.0) {
        color = vec3(0.0);
    }
    return luma(color) < BLOOM_THRESHOLD ? vec3(0.0) : color;
}

void main() {
    for(int i = 1; i <= BLOOM_LEVELS; i++) {
        oFragColor.xyz += writeBloomTile(float(i));
    }
    oFragColor.w = 1.0;
}
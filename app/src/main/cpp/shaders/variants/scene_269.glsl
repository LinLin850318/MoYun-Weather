#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform vec2 uResolution;
uniform float uTime;

// 场景着色器变体 269
float layer0(vec2 p) {
    float v = sin(p.x * 1.00 + uTime * 0.10) * cos(p.y * 1.10);
    v += 0.5 * sin((p.x + p.y) * 2.00);
    return v * 0.5 + 0.5;
}

float layer1(vec2 p) {
    float v = sin(p.x * 1.30 + uTime * 0.12) * cos(p.y * 1.30);
    v += 0.5 * sin((p.x + p.y) * 2.10);
    return v * 0.5 + 0.5;
}

float layer2(vec2 p) {
    float v = sin(p.x * 1.60 + uTime * 0.14) * cos(p.y * 1.50);
    v += 0.5 * sin((p.x + p.y) * 2.20);
    return v * 0.5 + 0.5;
}

float layer3(vec2 p) {
    float v = sin(p.x * 1.90 + uTime * 0.16) * cos(p.y * 1.70);
    v += 0.5 * sin((p.x + p.y) * 2.30);
    return v * 0.5 + 0.5;
}

float layer4(vec2 p) {
    float v = sin(p.x * 2.20 + uTime * 0.18) * cos(p.y * 1.90);
    v += 0.5 * sin((p.x + p.y) * 2.40);
    return v * 0.5 + 0.5;
}

float layer5(vec2 p) {
    float v = sin(p.x * 2.50 + uTime * 0.20) * cos(p.y * 2.10);
    v += 0.5 * sin((p.x + p.y) * 2.50);
    return v * 0.5 + 0.5;
}

float layer6(vec2 p) {
    float v = sin(p.x * 2.80 + uTime * 0.22) * cos(p.y * 2.30);
    v += 0.5 * sin((p.x + p.y) * 2.60);
    return v * 0.5 + 0.5;
}

float layer7(vec2 p) {
    float v = sin(p.x * 3.10 + uTime * 0.24) * cos(p.y * 2.50);
    v += 0.5 * sin((p.x + p.y) * 2.70);
    return v * 0.5 + 0.5;
}

float layer8(vec2 p) {
    float v = sin(p.x * 3.40 + uTime * 0.26) * cos(p.y * 2.70);
    v += 0.5 * sin((p.x + p.y) * 2.80);
    return v * 0.5 + 0.5;
}

float layer9(vec2 p) {
    float v = sin(p.x * 3.70 + uTime * 0.28) * cos(p.y * 2.90);
    v += 0.5 * sin((p.x + p.y) * 2.90);
    return v * 0.5 + 0.5;
}

float layer10(vec2 p) {
    float v = sin(p.x * 4.00 + uTime * 0.30) * cos(p.y * 3.10);
    v += 0.5 * sin((p.x + p.y) * 3.00);
    return v * 0.5 + 0.5;
}

float layer11(vec2 p) {
    float v = sin(p.x * 4.30 + uTime * 0.32) * cos(p.y * 3.30);
    v += 0.5 * sin((p.x + p.y) * 3.10);
    return v * 0.5 + 0.5;
}

float layer12(vec2 p) {
    float v = sin(p.x * 4.60 + uTime * 0.34) * cos(p.y * 3.50);
    v += 0.5 * sin((p.x + p.y) * 3.20);
    return v * 0.5 + 0.5;
}

float layer13(vec2 p) {
    float v = sin(p.x * 4.90 + uTime * 0.36) * cos(p.y * 3.70);
    v += 0.5 * sin((p.x + p.y) * 3.30);
    return v * 0.5 + 0.5;
}

float layer14(vec2 p) {
    float v = sin(p.x * 5.20 + uTime * 0.38) * cos(p.y * 3.90);
    v += 0.5 * sin((p.x + p.y) * 3.40);
    return v * 0.5 + 0.5;
}

float layer15(vec2 p) {
    float v = sin(p.x * 5.50 + uTime * 0.40) * cos(p.y * 4.10);
    v += 0.5 * sin((p.x + p.y) * 3.50);
    return v * 0.5 + 0.5;
}

float layer16(vec2 p) {
    float v = sin(p.x * 5.80 + uTime * 0.42) * cos(p.y * 4.30);
    v += 0.5 * sin((p.x + p.y) * 3.60);
    return v * 0.5 + 0.5;
}

float layer17(vec2 p) {
    float v = sin(p.x * 6.10 + uTime * 0.44) * cos(p.y * 4.50);
    v += 0.5 * sin((p.x + p.y) * 3.70);
    return v * 0.5 + 0.5;
}

float layer18(vec2 p) {
    float v = sin(p.x * 6.40 + uTime * 0.46) * cos(p.y * 4.70);
    v += 0.5 * sin((p.x + p.y) * 3.80);
    return v * 0.5 + 0.5;
}

float layer19(vec2 p) {
    float v = sin(p.x * 6.70 + uTime * 0.48) * cos(p.y * 4.90);
    v += 0.5 * sin((p.x + p.y) * 3.90);
    return v * 0.5 + 0.5;
}

float layer20(vec2 p) {
    float v = sin(p.x * 7.00 + uTime * 0.50) * cos(p.y * 5.10);
    v += 0.5 * sin((p.x + p.y) * 4.00);
    return v * 0.5 + 0.5;
}

float layer21(vec2 p) {
    float v = sin(p.x * 7.30 + uTime * 0.52) * cos(p.y * 5.30);
    v += 0.5 * sin((p.x + p.y) * 4.10);
    return v * 0.5 + 0.5;
}

float layer22(vec2 p) {
    float v = sin(p.x * 7.60 + uTime * 0.54) * cos(p.y * 5.50);
    v += 0.5 * sin((p.x + p.y) * 4.20);
    return v * 0.5 + 0.5;
}

float layer23(vec2 p) {
    float v = sin(p.x * 7.90 + uTime * 0.56) * cos(p.y * 5.70);
    v += 0.5 * sin((p.x + p.y) * 4.30);
    return v * 0.5 + 0.5;
}

float layer24(vec2 p) {
    float v = sin(p.x * 8.20 + uTime * 0.58) * cos(p.y * 5.90);
    v += 0.5 * sin((p.x + p.y) * 4.40);
    return v * 0.5 + 0.5;
}

float layer25(vec2 p) {
    float v = sin(p.x * 8.50 + uTime * 0.60) * cos(p.y * 6.10);
    v += 0.5 * sin((p.x + p.y) * 4.50);
    return v * 0.5 + 0.5;
}

float layer26(vec2 p) {
    float v = sin(p.x * 8.80 + uTime * 0.62) * cos(p.y * 6.30);
    v += 0.5 * sin((p.x + p.y) * 4.60);
    return v * 0.5 + 0.5;
}

float layer27(vec2 p) {
    float v = sin(p.x * 9.10 + uTime * 0.64) * cos(p.y * 6.50);
    v += 0.5 * sin((p.x + p.y) * 4.70);
    return v * 0.5 + 0.5;
}

float layer28(vec2 p) {
    float v = sin(p.x * 9.40 + uTime * 0.66) * cos(p.y * 6.70);
    v += 0.5 * sin((p.x + p.y) * 4.80);
    return v * 0.5 + 0.5;
}

float layer29(vec2 p) {
    float v = sin(p.x * 9.70 + uTime * 0.68) * cos(p.y * 6.90);
    v += 0.5 * sin((p.x + p.y) * 4.90);
    return v * 0.5 + 0.5;
}

float layer30(vec2 p) {
    float v = sin(p.x * 10.00 + uTime * 0.70) * cos(p.y * 7.10);
    v += 0.5 * sin((p.x + p.y) * 5.00);
    return v * 0.5 + 0.5;
}

float layer31(vec2 p) {
    float v = sin(p.x * 10.30 + uTime * 0.72) * cos(p.y * 7.30);
    v += 0.5 * sin((p.x + p.y) * 5.10);
    return v * 0.5 + 0.5;
}

float layer32(vec2 p) {
    float v = sin(p.x * 10.60 + uTime * 0.74) * cos(p.y * 7.50);
    v += 0.5 * sin((p.x + p.y) * 5.20);
    return v * 0.5 + 0.5;
}

float layer33(vec2 p) {
    float v = sin(p.x * 10.90 + uTime * 0.76) * cos(p.y * 7.70);
    v += 0.5 * sin((p.x + p.y) * 5.30);
    return v * 0.5 + 0.5;
}

float layer34(vec2 p) {
    float v = sin(p.x * 11.20 + uTime * 0.78) * cos(p.y * 7.90);
    v += 0.5 * sin((p.x + p.y) * 5.40);
    return v * 0.5 + 0.5;
}

float layer35(vec2 p) {
    float v = sin(p.x * 11.50 + uTime * 0.80) * cos(p.y * 8.10);
    v += 0.5 * sin((p.x + p.y) * 5.50);
    return v * 0.5 + 0.5;
}

float layer36(vec2 p) {
    float v = sin(p.x * 11.80 + uTime * 0.82) * cos(p.y * 8.30);
    v += 0.5 * sin((p.x + p.y) * 5.60);
    return v * 0.5 + 0.5;
}

float layer37(vec2 p) {
    float v = sin(p.x * 12.10 + uTime * 0.84) * cos(p.y * 8.50);
    v += 0.5 * sin((p.x + p.y) * 5.70);
    return v * 0.5 + 0.5;
}

float layer38(vec2 p) {
    float v = sin(p.x * 12.40 + uTime * 0.86) * cos(p.y * 8.70);
    v += 0.5 * sin((p.x + p.y) * 5.80);
    return v * 0.5 + 0.5;
}

float layer39(vec2 p) {
    float v = sin(p.x * 12.70 + uTime * 0.88) * cos(p.y * 8.90);
    v += 0.5 * sin((p.x + p.y) * 5.90);
    return v * 0.5 + 0.5;
}

void main() {
    vec2 p = vUv * vec2(uResolution.x / uResolution.y, 1.0);
    float acc = 0.0;
    acc += layer0(p);
    acc += layer1(p);
    acc += layer2(p);
    acc += layer3(p);
    acc += layer4(p);
    acc += layer5(p);
    acc += layer6(p);
    acc += layer7(p);
    acc += layer8(p);
    acc += layer9(p);
    acc += layer10(p);
    acc += layer11(p);
    acc += layer12(p);
    acc += layer13(p);
    acc += layer14(p);
    acc += layer15(p);
    acc += layer16(p);
    acc += layer17(p);
    acc += layer18(p);
    acc += layer19(p);
    acc += layer20(p);
    acc += layer21(p);
    acc += layer22(p);
    acc += layer23(p);
    acc += layer24(p);
    acc += layer25(p);
    acc += layer26(p);
    acc += layer27(p);
    acc += layer28(p);
    acc += layer29(p);
    acc += layer30(p);
    acc += layer31(p);
    acc += layer32(p);
    acc += layer33(p);
    acc += layer34(p);
    acc += layer35(p);
    acc += layer36(p);
    acc += layer37(p);
    acc += layer38(p);
    acc += layer39(p);
    acc /= 40.0;
    vec3 col = mix(vec3(0.05,0.12,0.26), vec3(0.75,0.86,0.97), acc);
    fragColor = vec4(col, 1.0);
}
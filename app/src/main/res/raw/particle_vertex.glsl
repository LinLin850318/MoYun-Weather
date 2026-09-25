attribute vec3 aPosition;
attribute float aSize;
attribute float aAlpha;
attribute float aType;
uniform mat4 uProjection;
uniform mat4 uView;
uniform float uTime;
uniform float uSpeed;
uniform float uParticleScale;
varying float vAlpha;
varying float vType;
varying float vRandom;

void main() {
    vec3 pos = aPosition;
    // Rain falls down
    if (aType < 0.5) {
        pos.y -= uTime * 2.0 * uSpeed * (0.5 + aSize * 0.01);
        pos.y = mod(pos.y + 1.0, 2.0) - 1.0;
        pos.x += sin(uTime * 2.0 + aPosition.z * 10.0) * 0.02;
    }
    // Clouds drift
    else if (aType < 1.5) {
        pos.x += uTime * 0.05 * uSpeed * (0.3 + aSize * 0.005);
        if (pos.x > 1.5) pos.x = -1.5;
    }
    // Snow
    else if (aType < 2.5) {
        pos.y -= uTime * 0.5 * uSpeed * (0.3 + aSize * 0.02);
        pos.y = mod(pos.y + 1.0, 2.0) - 1.0;
        pos.x += sin(uTime * 1.5 + aPosition.z * 8.0) * 0.03;
    }

    vec4 mvPosition = uView * vec4(pos, 1.0);
    gl_Position = uProjection * mvPosition;
    gl_PointSize = aSize * uParticleScale * (300.0 / -mvPosition.z);
    vAlpha = aAlpha;
    vType = aType;
    vRandom = fract(sin(aPosition.z * 1000.0) * 43758.5453);
}

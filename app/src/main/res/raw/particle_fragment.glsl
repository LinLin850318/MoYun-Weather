precision mediump float;
varying float vAlpha;
varying float vType;
varying float vRandom;
uniform vec3 uParticleColor;

void main() {
    vec2 coord = gl_PointCoord - 0.5;
    float dist = length(coord);

    // Rain: thin vertical line
    if (vType < 0.5) {
        if (abs(coord.x) > 0.1) discard;
        float alpha = smoothstep(0.5, 0.0, abs(coord.y)) * vAlpha;
        gl_FragColor = vec4(uParticleColor, alpha * 0.7);
    }
    // Cloud: soft circle
    else if (vType < 1.5) {
        if (dist > 0.5) discard;
        float alpha = smoothstep(0.5, 0.1, dist) * vAlpha;
        gl_FragColor = vec4(uParticleColor, alpha * 0.5);
    }
    // Snow: soft dot
    else if (vType < 2.5) {
        if (dist > 0.5) discard;
        float alpha = smoothstep(0.5, 0.0, dist) * vAlpha;
        gl_FragColor = vec4(1.0, 1.0, 1.0, alpha * 0.9);
    }
    // Wind streak
    else {
        if (abs(coord.y) > 0.15) discard;
        float alpha = smoothstep(0.5, 0.0, abs(coord.x)) * vAlpha;
        gl_FragColor = vec4(uParticleColor, alpha * 0.4);
    }
}

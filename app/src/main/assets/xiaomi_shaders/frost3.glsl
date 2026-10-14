
//precision highp float;
//#define FROSTYNESS 0.5
//#define RANDNERF 2.5

uniform shader uChannel0;
uniform shader uChannel1;
uniform shader uChannel2;
uniform shader uChannel0000;
uniform vec2 uResolution;// 分辨率
uniform vec2 uResolution_tex;// 分辨率
uniform vec2 resolution_texMip;// 分辨率
//uniform float uTime;//
uniform float progress;//
uniform float uControl;//
//out vec4 o_FragColor;


 float rand(vec2 uv) {
     float a = dot(uv, vec2(92., 80.));
     float b = dot(uv, vec2(41., 62.));
     float x = sin(a) + cos(b) * 51.;
    return fract(x);
}

vec4 main(vec2 coords)
{
     vec2 uv_tex = coords / uResolution * uResolution_tex;
     vec4 o_FragColor;
     vec2 uv = (coords) / uResolution;
    vec4 frost = uChannel1.eval(uv_tex / 1.0);
    float icespread = uChannel2.eval(uv_tex).r;
    vec2 rnd = vec2(rand(frost.rg) - 0.5, rand(frost.gr) - 0.5);
    float dist = distance(uv, vec2(0.5, 0.45));
    float vignette = mix(60.1524, 0.0, 1.0- dist * 0.025);
    rnd *= frost.rg * vignette;
     vec4 regular = uChannel0.eval(coords);
    vec4 frozen = uChannel0.eval(coords+rnd*uResolution);

    frozen *= vec4(0.9, 0.9, 1.1, 1.0);
    o_FragColor = mix(max(frozen, regular * 0.4), regular, (1.0 - min(dist * 1.5, 1.0) * progress));
    return o_FragColor;
}

#version 300 es
precision lowp float;

#define PI 3.141592653589793
#define ONE_OVER_PI 0.3183098861837907
#define FLT_EPS             0.00006103515625


struct DirectionalLight {
    vec3 direction;
    float intensity;
};
struct ColorConfig {
    bool fromLight;
    float picker;
    float multi;
    float intensity;
    float whitePer;
};

in vec2 vUv;
in vec2 vUvY;
out vec4 fragColor;

uniform sampler2D uTex;

uniform float normalScale;

uniform float opacity;

layout(std140) uniform CloudConfig {
    vec2 SunDirection;
    float whitePer;
    vec3 directionalLights0;
    vec3 directionalLights1;
    vec3 directionalLights2;
    ColorConfig configs[5];
};

uniform float uSmooth;
uniform float uProgress;
uniform float uReverse;

uniform sampler2D uBgLightTex;
uniform sampler2D uCloudNoiseTex;
uniform float uStartEdge;
uniform float uEndEdge;

uniform float uFogDensity;

uniform vec3 FrustumA;
uniform vec3 FrustumC;

//uniform int isBehindSun;
uniform float uSunIntensity;

uniform float cloudDepth;

uniform float uInnerIntensity;

uniform bool uUseNoise;

uniform bool uPreMult;

vec2 texCoord2uv(vec2 _texCoord)
{
    vec2 texCoord = _texCoord;
    texCoord.y = 1. - texCoord.y;
    float u = _texCoord.x;
    vec3 dir = normalize(mix(FrustumA, FrustumC, texCoord.y));
    float theta = asin(dir.y);
    float v = 0.5 + 0.5 * sign(theta) * sqrt(abs(theta) / (PI / 2.));
    return vec2(u, v);
}

vec3 bgEnviromentLight(float probe, float yOffset){

    vec2 st = vec2(SunDirection.y, probe);
    st = texCoord2uv(st);
    st.y += yOffset;
    st.y = (st.y * 256.0 - 115.0) / 141.0;
    return texture(uBgLightTex, st).rgb;
}

vec3 bgEnviromentLight(float probe){
    return bgEnviromentLight(probe, 0.);
}

float perFromVal(float val, float from, float to) {
    return (val - from) / (to - from);
}

float matchAlphaToAlpha(float curAlpha, float tarAlpha) {
    return (tarAlpha - curAlpha) / (1. - curAlpha);
}

float calcDepthAlpha(float depth){
    float per = (1. + uSmooth) - clamp(uProgress, 0., 1.);
    return clamp(perFromVal(depth, per - uSmooth, per), 0., 1.);
}


float depthCuttingAlpha(float alpha, float depthAlpha){
    float smoothAlpha = clamp(uProgress, 0., 2.);
    smoothAlpha = 1.- clamp(smoothAlpha-1., 0.,1.);
    smoothAlpha *= clamp(uProgress*3., 0., 1.);
    bool reverse = uReverse == 1.;
    alpha *= reverse ? matchAlphaToAlpha(alpha * depthAlpha, alpha) : alpha * depthAlpha * smoothAlpha;

    return alpha;
}

vec3 readColorConfig(in ColorConfig config, float yOffset){
    vec3 col = bgEnviromentLight(config.picker, config.whitePer).rgb;
    col *= config.multi;
    return col;
}

vec3 readColorConfig(in ColorConfig config){
    return readColorConfig(config, 0.);
}

vec3 getNormal(vec2 uv){
    uv.y = vUvY.x;
    vec3 col = texture(uTex, uv).rgb;
    col = col * 2. - 1.;
    return col;
}


vec4 getUTex(vec2 uv){
    uv.y = vUvY.y;
    if(uv.y<=0.505 || uv.y>=0.995) {
        return vec4(0.);
    }
    return texture(uTex, uv).rgba;
}

void main() {
    vec2 uv = vUv.xy;
    vec4 uTexRGB = getUTex(uv);
    fragColor = vec4(0.0,0.0,0.0,0.0);
    if (uTexRGB.b < 0.001)return;
    float depthAlpha = calcDepthAlpha(uTexRGB.r);
    if((uReverse < 0.5 && depthAlpha < 0.01) || (uReverse > 0.5 && depthAlpha > 0.99))return;
    float cloudNoise = 0.;
    if(uUseNoise) {
        cloudNoise = texture(uCloudNoiseTex, uv).r;
    }
    //uv += cloudNoise.xy * mix(0.01, 0.025, uTexRGB.g);// noise
    vec4 diffuseColor = vec4(vec3(1.), opacity);
    diffuseColor.a *= uTexRGB.b;
    // edge
    float edge = smoothstep(uEndEdge, uStartEdge, uTexRGB.r);
    diffuseColor.a = max(diffuseColor.a * 0.5, diffuseColor.a - edge * edge * cloudNoise);// dont use
    diffuseColor.a *= smoothstep(1.0, 0.5, uTexRGB.g);// 背面透明度
    if (diffuseColor.a < 0.001)return;
    highp vec3 mapN = getNormal(uv);
    mapN.xy *= normalScale;
    highp vec3 normal = normalize(mapN) * (gl_FrontFacing ? 1.0 : - 1.0);
    vec3 directionalLights3 = vec3(directionalLights0.xy, -directionalLights0.z);
    float lightStrengths[4];
    lightStrengths[0] = max(dot(directionalLights0, normal), 0.0) * ONE_OVER_PI;
    lightStrengths[1] = max(dot(directionalLights1, normal), 0.0) * ONE_OVER_PI;
    lightStrengths[2] = max(dot(directionalLights2, normal), 0.0) * ONE_OVER_PI;
    lightStrengths[3] = max(dot(directionalLights3, normal), 0.0) * ONE_OVER_PI;

    float backMulti = smoothstep(0.05, 1.0, mix(1. - cloudDepth, 1., uTexRGB.g));
    float baseEdgeMulti = mix(1., 2.1, backMulti * min(1., configs[2].intensity));
    baseEdgeMulti = mix(baseEdgeMulti, 1., whitePer * 0.9);

    float lightIntensity[4];
    /**
    * Read Color Config
    */
    //base
    ColorConfig colorConfig = configs[0];
    colorConfig.multi *= mix(1., 1.5, backMulti);// 越薄的地方，亮度越高
    colorConfig.multi *= baseEdgeMulti;
    colorConfig.picker = mix(0.05, colorConfig.picker, cloudDepth);
    colorConfig.multi = mix(1., colorConfig.multi, cloudDepth);
    colorConfig.whitePer = mix(0., colorConfig.whitePer, cloudDepth);
    vec3 bgBaseColor = readColorConfig(colorConfig);
    //diffuse
    //vec3 bgDiffuseColor = readColorConfig(configs[1]);
    //sun
    colorConfig = configs[2];
    colorConfig.picker = mix(configs[2].picker, configs[3].picker, lightStrengths[0]);
    colorConfig.whitePer += mix(0.05, -0.15, lightStrengths[0]);
    vec3 bgSunColor = readColorConfig(colorConfig);
    lightIntensity[0] = mix(0.3, colorConfig.intensity, uSunIntensity);
    //ground
    colorConfig = configs[3];
    colorConfig.picker = mix(configs[3].picker, configs[4].picker, lightStrengths[1]);
    colorConfig.whitePer += mix(0.05, -0.15, lightStrengths[1]);
    vec3 bgGroundColor = readColorConfig(colorConfig);
    lightIntensity[1] = mix(0.3, colorConfig.intensity, uSunIntensity);
    //ambient
    colorConfig = configs[4];
    colorConfig.picker = mix(configs[4].picker, 1.0, lightStrengths[2]);
    colorConfig.whitePer += mix(0.05, -0.15, lightStrengths[2]);
    vec3 bgAmbientColor = readColorConfig(colorConfig);
    lightIntensity[2] = mix(0.3, colorConfig.intensity, uSunIntensity);
    //backLight
    colorConfig = configs[2];
    colorConfig.picker = mix(configs[2].picker, configs[3].picker, lightStrengths[3]);
    colorConfig.whitePer += mix(0.05, -0.15, lightStrengths[3]);
    //colorConfig.picker = colorConfig.picker;
    colorConfig.multi = mix(0., 1.3, backMulti);// 太阳照到边缘薄的地方，增加亮度
    vec3 bgBackLightColor = readColorConfig(colorConfig);
    lightIntensity[3] = mix(1.5, 1.0, uSunIntensity) * colorConfig.intensity;
    /*
    * diy noon color
    */
    bgSunColor = mix(bgSunColor, vec3(1., 0.74, 0.53), whitePer);
    bgGroundColor = mix(bgGroundColor, vec3(0.85, 0.54, 0.37), whitePer);
    bgAmbientColor = mix(bgAmbientColor, vec3(0.96, 0.63, 0.42), whitePer);
    bgBackLightColor = mix(bgBackLightColor, vec3(1., 0.74, 0.53), whitePer);

    /**
    * Prepare Diffuse Color
    */
    vec3 bgDiffuseColor = mix(vec3(uTexRGB.r), vec3(1.), 0.8);
    bgDiffuseColor = mix(bgDiffuseColor, vec3(0.8), uFogDensity);
    diffuseColor.rgb = bgDiffuseColor;

    /**
    * Cloud Color
    */
    vec3 _r = bgBaseColor;
    float fogMulti = (1. - pow(max(0., uFogDensity), 2.));
    _r += lightStrengths[0] * bgSunColor * lightIntensity[0] * fogMulti;
    _r += lightStrengths[1] * bgGroundColor * lightIntensity[1] * fogMulti;
    _r += lightStrengths[2] * bgAmbientColor * lightIntensity[2] * fogMulti;
    _r += lightStrengths[3] * bgBackLightColor * lightIntensity[3] * fogMulti;
    vec3 lightningColor = mix(bgBaseColor, vec3(1.), 0.1);
    _r += lightningColor * (0.1 + pow(smoothstep(0.05, 1., uTexRGB.a), 1.)) * uInnerIntensity * 0.4;
    _r *= mix(1., 1.5, uInnerIntensity);
    _r *= diffuseColor.rgb;
    _r = mix(_r, bgEnviromentLight(0.95).rgb, uFogDensity);
    fragColor = vec4(_r, diffuseColor.a);

    /*
    * prepare for cloud through text
    */
    float cuttingAlpha = depthCuttingAlpha(fragColor.a, depthAlpha);
    fragColor.a = max(0., min(1., cuttingAlpha));
    if(uPreMult){
        fragColor.rgb *= fragColor.a + FLT_EPS;
    }
    /*    if(fragColor.a > 0.99){
            fragColor = vec4(1.0, 0.0, 0.0, 1.0);
        }*/
}
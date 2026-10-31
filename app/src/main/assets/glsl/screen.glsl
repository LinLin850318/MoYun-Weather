#version 300 es
precision mediump float;
uniform sampler2D uDiffuseTexture;
uniform float uAlphaThreshold;
uniform vec3 FrustumA;
uniform vec3 FrustumC;
uniform vec2 SunDirection;
uniform sampler2D uBgLightTex;
uniform int uTime;
uniform bool uIsSnow;
uniform bool uIsNight;
uniform bool uIsTemperature; // 当前渲染的是温度字粒子还是面板粒子
uniform float uAlpha;

in vec2 vUv;
out vec4 oFragColor;

#define PI 3.141592653589793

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

void main()
{
    //    oFragColor = texture(uDiffuseTexture, vUv);
    //    oFragColor.a = (oFragColor.a > uAlphaThreshold) ? 0.1 : 0.0;
    vec4 texColor = texture(uDiffuseTexture, vUv);
    if (texColor.a < 0.01) {
        return;
    }
    vec3 normal = normalize(texColor.xyz);
    vec3 sunColor = vec3(0.59,0.55,0.61);
    float timePer = smoothstep(0., 12., float(uTime)) - smoothstep(12., 23., float(uTime));
    vec3 lightDir = normalize(mix(vec3(-0.2, 0.4, 0.2), vec3(0.0, 1.0, 0.2), timePer));
    if (uTime >= 12) {
        lightDir.x *= -1.0;
    }
    //    lightDir = normalize(vec3(-0.2, 0.4, 0.2));
    vec3 viewDir = vec3(0.0, 0.0, 1.0);
    vec3 halfDir = normalize(viewDir + lightDir);

    // 直接上屏流程
    if (uIsSnow) { // 计算粒子光照（雪）
        // 夜晚 diffuse vec3(0.5) + intensity 0.5
        // 白天 diffuse half-lambert + intensity 1.0

        float gloss = uIsNight ? 10.0 : 10.0;
        float specularIntensity = uIsNight ? 0.6 : 0.8;
        float ambientIntensity = uIsNight ? 2.0 : 2.0;

        vec3 ambient = texture(uBgLightTex, vUv).rgb * ambientIntensity;
        float intensity = uIsNight ? 0.9 : 1.0;

        vec3 baseColor = vec3(1.0);
        float lightStrength = dot(normal, lightDir) * 0.5 + 0.5;
        vec3 diffuse = baseColor * lightStrength * sunColor * intensity;

        float specular = pow(max(dot(normal, halfDir), 0.0), gloss);
        vec3 specularLight = specular * sunColor * specularIntensity;

        oFragColor.rgb = mix(ambient, baseColor * intensity, lightStrength) + specularLight;
        //        oFragColor.rgb = specularLight;
        oFragColor.a = (texColor.a > uAlphaThreshold) ? 1.0 : 0.0;
        oFragColor.a *= uAlpha;

        //        oFragColor.rgb = mix(ambient, baseColor, lightStrength);
        //        oFragColor.rgb = diffuse + ambient;


    } else { // 计算粒子光照（雨）
        // 夜晚 bgEnviromentLight(0.5) + alpha 0.6 + gloss 20.0 + specularIntensity 1.0
        // 白天 bgEnviromentLight(0.85) + alpha 0.4 + gloss 100.0 + specularIntensity 100.0
        //        float envProbe = uIsNight ? 0.5 : 0.85;
        //        float alpha = uIsNight ? 0.6 : 0.6;
        //        float gloss = uIsNight ? 20.0 : 20.0;
        float alpha = 0.6;
        float gloss = 10.0;

        float specularIntensity = uIsNight ? (uIsTemperature ? 1.0 : 1.2) : (uIsTemperature ? 0.5 : 1.0);
        float ambientIntensity = uIsNight ?  (uIsTemperature ? 2.0 : 1.3) : (uIsTemperature ? 1.5 : 1.3);

        vec3 ambient = texture(uBgLightTex, vUv).rgb * ambientIntensity;

        float intensity = (uIsNight && uIsTemperature) ? 0.8 : 1.0;
        float specular = pow(max(dot(normal, halfDir), 0.0), gloss);
        vec3 specularLight = specular * sunColor * intensity * specularIntensity;

        oFragColor.rgb = ambient + specularLight;
        oFragColor.a = (texColor.a > uAlphaThreshold) ? alpha: 0.0;
        oFragColor.a *= uAlpha;
    }
}

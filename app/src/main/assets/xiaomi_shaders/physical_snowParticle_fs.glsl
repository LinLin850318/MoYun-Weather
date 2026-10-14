#version 300 es

precision lowp float;
uniform sampler2D uDiffuseTexture;
uniform sampler2D uNormalTexture;
in float alpha;
out vec4 oFragColor;

void main() {
//    oFragColor = texture(uDiffuseTexture, gl_PointCoord);
//    oFragColor *= vec4(1.0, 1.0, 1.0, 0.784);
//    oFragColor.rgb *= alpha;

    vec3 normal = texture(uNormalTexture, gl_PointCoord).rgb;
    normal = normalize(normal * 2.0 - 1.0);
    oFragColor.rgb = normal;
    oFragColor.a = texture(uDiffuseTexture, gl_PointCoord).a * 0.784;
    oFragColor.rgb *= alpha;
}

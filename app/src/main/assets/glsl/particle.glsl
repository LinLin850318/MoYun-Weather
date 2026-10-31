#version 300 es

precision mediump float;
uniform sampler2D uDiffuseTexture;
uniform sampler2D uNormalTexture;
out vec4 oFragColor;
void main() {
  //  oFragColor = texture(uDiffuseTexture, gl_PointCoord);
  //  oFragColor *= vec4(1.0, 1.0, 1.0, 0.784);

  // 单个粒子均采样球形法线贴图，使用RGBA16F格式保存[-1, 1]范围的法线向量
  // 混合模式选择ADD ONE ONE，实现粒子间法线的融合
  // 透明度使用经模糊处理的粒子纹理alpha值，保证后续blur和透明度裁切的一致性
  vec3 normal = texture(uNormalTexture, gl_PointCoord).rgb;
  normal = normalize(normal * 2.0 - 1.0);
  oFragColor.rgb = normal;
  oFragColor.a = texture(uDiffuseTexture, gl_PointCoord).a * 0.784;
}

#version 300 es
precision mediump float;

in vec3 vAttri;// x->是否为主分支，y->当前点与起点的归一化距离，z->当前点与终点的归一化距离
out vec4 fragColor;

uniform float uTime;
uniform sampler2D uTex;

uniform float uExpandPath;
uniform float uMainBranchShow;
uniform float uMainBranchFade;
uniform float uSubBranchFade;

//#define DT 0.01666667
//#define EXPAND_PATH float(10.0 * DT)// 10帧用于显示全部路径
//#define MAIN_BRANCH_SHOW float(10.0 * DT)// 10帧用于显示主分支
//#define MAIN_BRANCH_FADE float(30.0 * DT)// 30帧用于淡出主分支
//#define SUB_BRANCH_FADE float(25.0 * DT)// 25帧用于淡出次分支

void main(){
//    float time = fract(uTime);
//    float time = mod(uTime, 2.0);
    float time = uTime;

    vec4 color = texture(uTex, gl_PointCoord);

    float progress = 0.0;
    if (time <= uExpandPath) {
        progress = time / uExpandPath;
        if (vAttri.y >= progress) discard;
    }
    if (vAttri.x < 0.99) { // 次分支
        if (time > uExpandPath && time <= uExpandPath + uSubBranchFade) {
            progress = (time - uExpandPath) / uSubBranchFade;
            color.a *= (1.0 - progress);  // 次分支逐渐变细
        }
        if (time > uExpandPath + uSubBranchFade) {
            color.a = 0.0;
        }
    } else { // 主分支
        if (time > uExpandPath && time <= uExpandPath + uMainBranchShow) {
            // todo 主分支变粗变亮
        }
        if (time > uExpandPath + uMainBranchShow && time <= uExpandPath + uMainBranchShow +uMainBranchFade) {
            progress = (time - uExpandPath - uMainBranchShow) / uMainBranchFade;
            color.a *= (1.0 - progress); // todo 主分支逐渐变细，亮度衰退
        }
        if (time > uExpandPath + uMainBranchShow + uMainBranchFade) {
            color.a = 0.0;
        }
    }

    fragColor = vec4(color.rgb * color.a, color.a);
//    fragColor = color;
}
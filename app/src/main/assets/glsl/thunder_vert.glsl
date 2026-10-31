#version 300 es
precision mediump float;
uniform mat4 uMatrix;
uniform vec2 uResolution;

uniform float uMainBranchSize;
uniform float uStartSize;
uniform float uEndSize;

uniform float uExpandPath;
uniform float uMainBranchShow;
uniform float uMainBranchFade;
uniform float uSubBranchFade;

uniform float uTime;

layout (location = 0) in vec3 aPosition;
layout (location = 1) in vec3 aAttri;// x->是否为主分支，y->当前点与起点的归一化距离，z->当前点与终点的归一化距离

out vec3 vAttri;

//#define DT 0.01666667
//#define EXPAND_PATH float(10.0 * DT)// 10帧用于显示全部路径
//#define MAIN_BRANCH_SHOW float(10.0 * DT)// 10帧用于显示主分支
//#define MAIN_BRANCH_FADE float(30.0 * DT)// 30帧用于淡出主分支
//#define SUB_BRANCH_FADE float(25.0 * DT)// 25帧用于淡出次分支

float easeInQuint(float x) {
    return x * x * x * x * x;
}

void main() {
    vAttri = aAttri;
    vec3 pos = aPosition;
    float ratio = uResolution.x / uResolution.y;
    pos.y *= ratio;

//    gl_PointSize = mix(uStartSize, uEndSize, 1.0 - aAttri.z);
//    if(aAttri.x > 0.99) {
//        gl_PointSize = uStartSize;
//    }

//    float time = fract(uTime);
//    float time = mod(uTime, 2.0);
    float time = uTime;
    float progress = 0.0;
    if (time <= uExpandPath) {
        // 展示分支阶段
        gl_PointSize = mix(uStartSize, uEndSize, 1.0 - aAttri.z);
    }
    if (vAttri.x < 0.99) { // 次分支
        if (time > uExpandPath && time <= uExpandPath + uSubBranchFade) {
            progress = (time - uExpandPath) / uSubBranchFade;
            gl_PointSize = mix(uStartSize, uEndSize, 1.0 - aAttri.z) * (1.0 - progress);// 次分支逐渐变细
        }
        if (time > uExpandPath + uSubBranchFade) {
            gl_PointSize = 0.0;
        }
    } else { // 主分支
        if (time > uExpandPath && time <= uExpandPath + uMainBranchShow) {
//            gl_PointSize = uMainBranchSize;// 主分支立刻变粗变亮
//            gl_PointSize = mix(uMainBranchSize, uMainBranchSize * 0.2, 1.0 - aAttri.z);// 主分支立刻变粗变亮
            gl_PointSize = mix(uMainBranchSize, uMainBranchSize * 0.2, easeInQuint(1.0 - aAttri.z));// 主分支立刻变粗变亮
        }
        if (time > uExpandPath + uMainBranchShow && time <= uExpandPath + uMainBranchShow +uMainBranchFade) {
            progress = (time - uExpandPath - uMainBranchShow) / uMainBranchFade;
//            gl_PointSize = uMainBranchSize * (1.0 - progress);// 主分支逐渐变细，亮度衰退
//            gl_PointSize = mix(uMainBranchSize, uMainBranchSize * 0.2, 1.0 - aAttri.z) * (1.0 - progress);//主分支逐渐变细，亮度衰退
            gl_PointSize = mix(uMainBranchSize, uMainBranchSize * 0.2, easeInQuint(1.0 - aAttri.z)) * (1.0 - progress)
            ;// 主分支逐渐变细，亮度衰退
        }
        if (time > uExpandPath + uMainBranchShow + uMainBranchFade) {
            gl_PointSize = 0.0;
        }
    }

    gl_Position = uMatrix * vec4(pos, 1.0);
}

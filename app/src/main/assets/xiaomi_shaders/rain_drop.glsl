
uniform vec2 uResolution;
uniform float uTime;
uniform shader uContent;
vec3 N13(float p) {
    vec3 p3 = fract(vec3(p) * vec3(.1031,.11369,.13787));
    p3 += dot(p3, p3.yzx + 19.19);
    return fract(vec3((p3.x + p3.y)*p3.z, (p3.x+p3.z)*p3.y, (p3.y+p3.z)*p3.x));
}

float N(float t) {
    return fract(sin(t*12345.564)*7658.76);
}
float Saw(float b, float t) {
    return smoothstep(0., b, t)*smoothstep(1., b, t);
}
vec2 DropLayer2(vec2 uv, float t) {
    vec2 UV = uv;
    uv.y += t*0.55;
    vec2 a = vec2(6., 1.);
    vec2 grid = a * 3.;
    vec2 id = floor(uv*grid);
    float colShift = N(id.x);
    uv.y += colShift;
    id = floor(uv*grid);
    vec3 n = N13(id.x*35.2+id.y*2376.1);
    vec2 st = fract(uv*grid)-vec2(.5, 0);
    float x = n.x-.5;
    float y = UV.y*20.;
/*    float wiggle = sin(y+sin(y));
    x += wiggle*(.5-abs(x))*(n.z-.5);*/
    x *= .7;
    float ti = fract(t+n.z);
    y = (Saw(.9, ti)-.5)*.9+.5;
    vec2 p = vec2(x, y);
    float d = length((st-p)*a.yx);
    float mainDrop = smoothstep(.4, .0, d);
    float rr = smoothstep(1.0, y, st.y);
    float r = sqrt(rr);
    float cd = abs(st.x-x);
    float trail = smoothstep(.23*r, .15*rr, cd);
    float trailFront = smoothstep(-.02, .02, st.y-y);
    trail *= trailFront*rr;
    y = UV.y;
    float trail2 = smoothstep(.2*r, .0, cd);
    float droplets = max(0., (sin(y*(1.-y)*120.)-st.y))*trail2*trailFront*n.z;
    y = fract(y*10.)+(st.y-.5);
    float dd = length(st-vec2(x, y));
    droplets = smoothstep(.3, 0., dd);
    float m = mainDrop+droplets*r*trailFront;
    return vec2(m, trail);
}

float StaticDrops(vec2 uv, float t) {
    uv *= 40.;
    vec2 id = floor(uv);
    uv = fract(uv)-.5;
    vec3 n = N13(id.x*107.45+id.y*3543.654);
    vec2 p = (n.xy-.5)*.7;
    float d = length(uv-p);
    float fade = Saw(.025, fract(t+n.z));
    float c = smoothstep(.3, 0., d)*fract(n.z*10.)*fade;
    return c;
}


float Drops(vec2 uv, float t, float rs, float ra) {
    float s = StaticDrops(uv, t * 1.2) * rs;
    vec2 m1 = DropLayer2(uv, t * 1.85) * ra;
    float c = smoothstep(.3, 1., s+m1.x);
    return c;
}

vec4 main(vec2 coords)
{
    vec2 UV = coords / uResolution;
    vec2 uv = (UV * uResolution - .5 *uResolution) / uResolution.y;
    uv.y = 1.0 - uv.y;
    float T = uTime * 2.5;
    float alpha = smoothstep(0.0, 2.0, uTime);
    float t = T * .2;
    float rainAmount = sin(UV.x * UV.y)*.3+.7;
    float staticDrops = smoothstep(-.5, 1., rainAmount)*2.;
    float c = Drops(uv, t, staticDrops, rainAmount);
    vec2 e = vec2(.0005, 0.);
    float cx = Drops(uv+e, t, staticDrops, rainAmount);
    vec2 n = vec2(cx-c, cx-c);
    vec2 texUV = UV+n;
    vec4 textureColor = alpha < 1.0 ? mix(uContent.eval(UV * uResolution), uContent.eval(texUV * uResolution), alpha): uContent.eval(texUV * uResolution);
    //vec4 textureColor = uContent.eval(coords);
    return textureColor;
}

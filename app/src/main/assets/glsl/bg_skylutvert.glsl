#version 300 es

precision highp float;

out vec2 texCoord;

void main(){
    // 0:[0,0]; 1:[2,0]; 2:[0,2]; 3:[2,2];
    texCoord = vec2(float((gl_VertexID<<1)&2), float(gl_VertexID&2));
    gl_Position = vec4(texCoord * vec2(2., -2.) + vec2(-1., 1.), 0.5, 1.);
}
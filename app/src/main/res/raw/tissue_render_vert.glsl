#version 310 es
precision highp float;

out vec2 vUv;

void main() {
    vec2 pos = vec2(
        (gl_VertexID & 1) == 0 ? -1.0 : 1.0,
        (gl_VertexID & 2) == 0 ? -1.0 : 1.0
    );
    vUv = vec2(
        (gl_VertexID & 1) == 0 ? 0.0 : 1.0,
        (gl_VertexID & 2) == 0 ? 1.0 : 0.0
    );
    gl_Position = vec4(pos, 0.0, 1.0);
}

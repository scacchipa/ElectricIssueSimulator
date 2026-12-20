#version 310 es
precision highp float;
precision highp int;

in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uColorTex;
uniform int uCols;
uniform int uRows;
uniform float uInsetFraction;
uniform vec4 uBackgroundColor;

void main() {
    vec2 gridPos = vUv * vec2(float(uCols), float(uRows));
    ivec2 cellCoord = clamp(ivec2(floor(gridPos)), ivec2(0), ivec2(uCols - 1, uRows - 1));
    vec2 cellLocal = fract(gridPos);

    if (cellLocal.x < uInsetFraction || cellLocal.x > (1.0 - uInsetFraction) ||
        cellLocal.y < uInsetFraction || cellLocal.y > (1.0 - uInsetFraction)) {
        fragColor = uBackgroundColor;
    } else {
        fragColor = texelFetch(uColorTex, cellCoord, 0);
    }
}

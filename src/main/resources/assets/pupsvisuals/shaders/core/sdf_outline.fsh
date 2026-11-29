#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vColor;
in vec2 vLocalPos;
flat in ivec2 vSize16;
flat in ivec2 vParams16;

out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 halfSize, float radius) {
    vec2 q = abs(p) - halfSize + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

void main() {
    vec2 size = max(vec2(1.0), vec2(vSize16) / 16.0);
    vec2 halfSize = size * 0.5;
    float radius = clamp(float(vParams16.x) / 16.0, 0.0, min(halfSize.x, halfSize.y));
    float thickness = max(0.5, float(vParams16.y) / 16.0);

    float dist = sdRoundedBox(vLocalPos - halfSize, halfSize - thickness * 0.5, max(0.0, radius - thickness * 0.5));
    float stroke = abs(dist) - thickness * 0.5;
    float alpha = 1.0 - smoothstep(-0.65, 0.65, stroke);

    vec4 outColor = vColor * ColorModulator;
    outColor.a *= alpha;
    if (outColor.a <= 0.002) {
        discard;
    }
    fragColor = outColor;
}

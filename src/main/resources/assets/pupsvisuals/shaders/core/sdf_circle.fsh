#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vColor;
in vec2 vOffset;
flat in ivec2 vCircle16;
flat in ivec2 vAngles16;

out vec4 fragColor;

const float PI = 3.14159265359;
const float TWO_PI = 6.28318530718;

void main() {
    float radius = max(0.5, float(vCircle16.x) / 16.0);
    float thickness = float(vCircle16.y) / 16.0;
    float startDeg = float(vAngles16.x) / 16.0;
    float sweepDeg = float(vAngles16.y) / 16.0;

    float len = length(vOffset);
    float dist;

    if (thickness <= 0.05) {
        dist = len - radius;
    } else {
        float midR = radius - thickness * 0.5;
        float halfT = thickness * 0.5;
        if (sweepDeg >= 359.5) {
            dist = abs(len - midR) - halfT;
        } else {
            float angle = degrees(atan(vOffset.y, vOffset.x));
            float rel = mod(angle - startDeg + 720.0, 360.0);
            float halfSweep = clamp(sweepDeg, 0.0, 360.0) * 0.5;
            float centerRel = rel - halfSweep;
            if (centerRel > 180.0) centerRel -= 360.0;
            if (centerRel < -180.0) centerRel += 360.0;

            if (abs(centerRel) <= halfSweep) {
                dist = abs(len - midR) - halfT;
            } else {
                float endA = radians(startDeg + (centerRel > 0.0 ? sweepDeg : 0.0));
                vec2 capCenter = vec2(cos(endA), sin(endA)) * midR;
                dist = length(vOffset - capCenter) - halfT;
            }
        }
    }

    float alpha = 1.0 - smoothstep(-0.65, 0.65, dist);
    vec4 outColor = vColor * ColorModulator;
    outColor.a *= alpha;
    if (outColor.a <= 0.002) {
        discard;
    }
    fragColor = outColor;
}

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
    float modeParam = float(vParams16.y) / 16.0;
    vec2 p = vLocalPos - halfSize;

    if (modeParam > 0.1) {
        // Outer soft glow / shadow
        float dist = sdRoundedBox(p, halfSize, radius);
        float t = 1.0 - smoothstep(-0.5, modeParam, dist);
        vec4 outColor = vColor * ColorModulator;
        outColor.a *= t * t;
        if (outColor.a <= 0.002) discard;
        fragColor = outColor;
        return;
    }

    if (modeParam < -0.1) {
        // Crisp AA rounded outline (thickness encoded as negative)
        float thickness = max(0.5, -modeParam);
        float dist = sdRoundedBox(p, halfSize - thickness * 0.5, max(0.0, radius - thickness * 0.5));
        float stroke = abs(dist) - thickness * 0.5;
        float alpha = 1.0 - smoothstep(-0.65, 0.65, stroke);
        vec4 outColor = vColor * ColorModulator;
        outColor.a *= alpha;
        if (outColor.a <= 0.002) discard;
        fragColor = outColor;
        return;
    }

    float dist = sdRoundedBox(p, halfSize, radius);
    float bodyAlpha = 1.0 - smoothstep(-0.65, 0.65, dist);

    if (modeParam < -0.03) {
        // iOS Liquid Glass mode (uv2v = -1): frosted glass fill + optical bevel specular rim + top sheen
        vec2 normPos = p / max(halfSize, vec2(1.0));
        vec2 cornerArea = max(halfSize - radius * 0.35, vec2(1.0));
        vec2 outward = normalize(p / cornerArea + vec2(0.0001));

        float lightTL = pow(max(0.0, dot(outward, normalize(vec2(-0.75, -0.82)))), 1.35);
        float lightBR = pow(max(0.0, dot(outward, normalize(vec2(0.75, 0.82)))), 2.0) * 0.55;
        float rimBand = smoothstep(-1.7, -0.45, dist) * (1.0 - smoothstep(-0.1, 0.65, dist));
        float innerFrost = smoothstep(-6.0, 0.0, dist) * 0.09;
        float topSheen = exp(-max(0.0, vLocalPos.y) * 0.18) * 0.14;
        float diagWave = clamp(0.5 - (normPos.x * 0.35 + normPos.y * 0.55) * 0.5, 0.0, 1.0) * 0.08;

        vec4 baseCol = vColor * ColorModulator;
        vec3 glassRgb = baseCol.rgb + vec3(0.88, 0.94, 1.0) * (topSheen + diagWave + innerFrost);
        float rimStrength = rimBand * (0.28 + 0.68 * lightTL + lightBR);
        glassRgb = mix(glassRgb, vec3(0.95, 0.98, 1.0), clamp(rimStrength, 0.0, 0.92));

        float finalA = max(baseCol.a, rimStrength * 0.92) * bodyAlpha;
        if (finalA <= 0.002) discard;
        fragColor = vec4(clamp(glassRgb, 0.0, 1.0), finalA);
        return;
    }

    // Crisp AA filled rounded rect
    vec4 outColor = vColor * ColorModulator;
    outColor.a *= bodyAlpha;
    if (outColor.a <= 0.002) discard;
    fragColor = outColor;
}

#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vColor;
in vec2 vUv;
flat in ivec2 vTimePreset;
flat in ivec2 vMouse4096;

out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    float t = float(vTimePreset.x) * 0.004;
    int preset = vTimePreset.y;
    vec2 mouse = (vec2(vMouse4096) / 4096.0 - 0.5) * 0.08;

    vec2 uv = vUv + mouse * (0.4 + 0.6 * length(vUv - 0.5));

    vec3 deepBg;
    vec3 waveA;
    vec3 waveB;
    vec3 waveC;

    if (preset == 0) {
        // iOS Ocean: deep navy + cerulean + ice cyan + indigo
        deepBg = vec3(0.03, 0.06, 0.14);
        waveA = vec3(0.09, 0.36, 0.78);
        waveB = vec3(0.22, 0.74, 0.96);
        waveC = vec3(0.36, 0.25, 0.85);
    } else if (preset == 1) {
        // Dynamic Violet: Pulse signature purple/sky mesh
        deepBg = vec3(0.04, 0.03, 0.11);
        waveA = vec3(0.45, 0.20, 0.88);
        waveB = vec3(0.20, 0.68, 0.95);
        waveC = vec3(0.82, 0.28, 0.72);
    } else if (preset == 2) {
        // Sunset Bloom: iPhone warm coral / amber / plum
        deepBg = vec3(0.09, 0.03, 0.08);
        waveA = vec3(0.92, 0.26, 0.42);
        waveB = vec3(0.96, 0.62, 0.18);
        waveC = vec3(0.55, 0.18, 0.68);
    } else {
        // Midnight Aurora: emerald / teal / night sky
        deepBg = vec3(0.02, 0.06, 0.08);
        waveA = vec3(0.06, 0.68, 0.52);
        waveB = vec3(0.14, 0.82, 0.90);
        waveC = vec3(0.18, 0.34, 0.78);
    }

    // Flowing iPhone silk mesh waves
    vec2 p = uv;
    float w1 = sin(p.x * 3.1 + t * 1.1 + cos(p.y * 2.4 - t * 0.7) * 1.3);
    float w2 = cos(p.y * 3.6 - t * 0.9 + sin(p.x * 2.8 + t * 0.6) * 1.1);
    float ribbon = exp(-abs(p.y - 0.52 + 0.18 * w1) * 4.2);
    float ribbon2 = exp(-abs(p.y - 0.42 - 0.16 * w2) * 3.4);

    vec2 orb1 = vec2(0.28 + 0.16 * sin(t * 0.65), 0.34 + 0.14 * cos(t * 0.52));
    vec2 orb2 = vec2(0.74 + 0.15 * cos(t * 0.58), 0.62 + 0.16 * sin(t * 0.47));
    vec2 orb3 = vec2(0.52 + 0.18 * sin(t * 0.40 + 2.0), 0.78 + 0.10 * cos(t * 0.75));

    float g1 = exp(-dot(p - orb1, p - orb1) * 4.5);
    float g2 = exp(-dot(p - orb2, p - orb2) * 4.0);
    float g3 = exp(-dot(p - orb3, p - orb3) * 5.2);

    vec3 col = deepBg;
    col = mix(col, waveA, clamp(g1 * 0.85 + ribbon * 0.45, 0.0, 1.0));
    col = mix(col, waveB, clamp(g2 * 0.78 + ribbon2 * 0.42, 0.0, 1.0));
    col += waveC * (g3 * 0.48 + pow(ribbon * ribbon2, 1.4) * 0.30);

    // Subtle specular bloom at top center (lockscreen atmosphere)
    float topBloom = exp(-length((p - vec2(0.5, 0.16)) * vec2(1.0, 1.8)) * 3.2);
    col += vec3(0.25, 0.32, 0.48) * topBloom * 0.35;

    // Gentle vignette + micro-dithering to eliminate 8-bit gradient banding
    float vig = 1.0 - dot(vUv - 0.5, vUv - 0.5) * 0.45;
    col *= clamp(vig, 0.65, 1.0);
    float dither = (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
    col = clamp(col + dither, 0.0, 1.0);

    fragColor = vec4(col, vColor.a) * ColorModulator;
}

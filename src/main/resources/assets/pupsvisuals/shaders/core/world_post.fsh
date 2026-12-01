#version 330

uniform sampler2D InSampler;

layout(std140) uniform PostConfig {
    vec4 BlurParams;   // x: dirX, y: dirY, z: radialStrength, w: sampleCount
    vec4 GradeParams;  // x: saturation, y: contrast, z: warmth, w: acesStrength
    vec4 TintParams;   // x: vibrance, y: vignette, z: lift, w: gradeEnabled
};

in vec2 texCoord;
out vec4 fragColor;

vec3 acesFilm(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec2 uv = clamp(texCoord, vec2(0.001), vec2(0.999));
    vec3 col = texture(InSampler, uv).rgb;

    int steps = int(clamp(BlurParams.w, 1.0, 16.0));
    float blurLen = length(BlurParams.xy) + abs(BlurParams.z);
    if (steps > 1 && blurLen > 0.00025) {
        vec2 radialDir = (uv - vec2(0.5)) * BlurParams.z;
        vec2 totalStep = BlurParams.xy + radialDir;
        vec3 accum = col * 1.4;
        float totalW = 1.4;
        float invHalf = 1.0 / max(1.0, float(steps - 1));
        for (int i = 1; i < steps; i++) {
            float k = (float(i) * invHalf) - 0.5;
            float w = 1.0 - abs(k) * 0.65;
            vec2 sampleUv = clamp(uv + totalStep * k, vec2(0.001), vec2(0.999));
            accum += texture(InSampler, sampleUv).rgb * w;
            totalW += w;
        }
        col = accum / totalW;
    }

    if (TintParams.w > 0.5) {
        float sat = GradeParams.x;
        float contrast = GradeParams.y;
        float warmth = GradeParams.z;
        float aces = GradeParams.w;
        float vibrance = TintParams.x;
        float vignette = TintParams.y;
        float lift = TintParams.z;

        // Subtle lift & contrast around perceptual mid-gray
        col = clamp(col + vec3(lift), 0.0, 1.0);
        col = clamp((col - 0.5) * contrast + 0.5, 0.0, 1.0);

        // Temperature balance (warm sunset <-> cool nordic)
        col.r = clamp(col.r + warmth * 0.11, 0.0, 1.0);
        col.g = clamp(col.g + warmth * 0.02, 0.0, 1.0);
        col.b = clamp(col.b - warmth * 0.12, 0.0, 1.0);

        // Vibrance (boosts less saturated tones more naturally than raw saturation)
        float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
        float maxC = max(col.r, max(col.g, col.b));
        float minC = min(col.r, min(col.g, col.b));
        float satCurr = maxC - minC;
        float vibBoost = 1.0 + vibrance * (1.0 - satCurr);
        col = clamp(mix(vec3(luma), col, vibBoost * sat), 0.0, 1.0);

        // Soft filmic ACES tone mapping blend
        if (aces > 0.01) {
            vec3 filmed = acesFilm(col * 1.12);
            col = mix(col, filmed, aces);
        }

        // Gentle photographic edge vignette
        if (vignette > 0.005) {
            vec2 d = uv - vec2(0.5);
            float dist = dot(d, d) * 1.85;
            col *= clamp(1.0 - dist * vignette, 0.35, 1.0);
        }
    }

    fragColor = vec4(col, 1.0);
}

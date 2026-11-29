#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec3 vWorldDir;

out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float hash13(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

float noise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    mat2 rot = mat2(0.80, 0.60, -0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += a * noise2(p);
        p = rot * p * 2.04 + vec2(17.1, 31.7);
        a *= 0.5;
    }
    return v;
}

float starsLayer(vec3 dir, float scale, float timeSec) {
    vec3 cell = floor(dir * scale);
    float rnd = hash13(cell);
    if (rnd < 0.968) return 0.0;
    vec3 center = normalize(cell + 0.5 + (vec3(hash13(cell + 1.1), hash13(cell + 2.3), hash13(cell + 3.7)) - 0.5) * 0.65);
    float dist = length(dir - center) * scale;
    float core = exp(-dist * dist * 16.0);
    float twinkle = 0.62 + 0.38 * sin(timeSec * (2.2 + rnd * 4.5) + rnd * 40.0);
    return core * twinkle;
}

void main() {
    vec3 rd = normalize(vWorldDir);
    vec3 sunDir = normalize(ModelOffset);
    vec3 moonDir = -sunDir;

    float uTime = TextureMat[0][0];
    int uPreset = int(TextureMat[0][1] + 0.5);
    float uClouds = TextureMat[0][2];
    float uStars = TextureMat[0][3];
    float uSunGlow = TextureMat[1][0];
    float uRain = TextureMat[1][1];
    float uFogBlend = TextureMat[1][2];

    float sunY = sunDir.y;
    float day = smoothstep(-0.14, 0.26, sunY);
    float night = smoothstep(0.08, -0.24, sunY);
    float twilight = smoothstep(0.38, 0.01, abs(sunY)) * (1.0 - night * 0.45);
    float elev = clamp(rd.y, 0.0, 1.0);
    float horizonPow = pow(1.0 - elev, 3.2);

    // Preset palettes
    vec3 dayZenith = vec3(0.09, 0.30, 0.72);
    vec3 dayHoriz  = vec3(0.52, 0.76, 0.96);
    vec3 duskHoriz = vec3(0.98, 0.45, 0.24);
    vec3 nightZen  = vec3(0.015, 0.025, 0.075);
    vec3 nightHor  = vec3(0.06, 0.10, 0.20);
    vec3 auroraA   = vec3(0.10, 0.90, 0.65);
    vec3 auroraB   = vec3(0.55, 0.30, 0.95);

    if (uPreset == 1) { // Dusk
        dayZenith = vec3(0.16, 0.22, 0.56);
        dayHoriz  = vec3(0.95, 0.54, 0.38);
        duskHoriz = vec3(1.00, 0.38, 0.26);
        nightZen  = vec3(0.04, 0.025, 0.09);
        nightHor  = vec3(0.18, 0.09, 0.22);
    } else if (uPreset == 2) { // Aurora
        nightZen  = vec3(0.01, 0.035, 0.08);
        nightHor  = vec3(0.04, 0.14, 0.20);
    } else if (uPreset == 3) { // Sakura
        dayZenith = vec3(0.24, 0.32, 0.74);
        dayHoriz  = vec3(0.96, 0.72, 0.84);
        duskHoriz = vec3(0.98, 0.46, 0.68);
        nightZen  = vec3(0.06, 0.03, 0.11);
        nightHor  = vec3(0.22, 0.11, 0.26);
    } else if (uPreset == 4) { // Galaxy
        nightZen  = vec3(0.01, 0.015, 0.055);
        nightHor  = vec3(0.08, 0.06, 0.18);
        auroraA   = vec3(0.45, 0.55, 1.00);
        auroraB   = vec3(0.88, 0.42, 0.85);
    } else if (uPreset == 5) { // Storm
        dayZenith = vec3(0.11, 0.15, 0.24);
        dayHoriz  = vec3(0.32, 0.38, 0.46);
        duskHoriz = vec3(0.54, 0.36, 0.44);
        nightZen  = vec3(0.02, 0.03, 0.06);
        nightHor  = vec3(0.09, 0.12, 0.18);
    }

    vec3 zenithCol = mix(nightZen, dayZenith, day);
    vec3 horizonCol = mix(nightHor, dayHoriz, day);
    horizonCol = mix(horizonCol, duskHoriz, twilight * 0.75);

    vec3 sky = mix(zenithCol, horizonCol, horizonPow);

    // Rain desaturation & overcast gloom
    if (uRain > 0.01) {
        vec3 stormCol = mix(vec3(0.14, 0.17, 0.22), vec3(0.26, 0.30, 0.36), horizonPow) * (0.25 + 0.75 * day);
        sky = mix(sky, stormCol, clamp(uRain * 0.68, 0.0, 0.72));
    }

    // Mie forward scattering corona around Sun and cool scatter around Moon
    float sunDot = max(dot(rd, sunDir), 0.0);
    float moonDot = max(dot(rd, moonDir), 0.0);
    float mieWide = pow(sunDot, 5.0) * (0.35 + twilight * 0.55);
    float mieTight = pow(sunDot, 48.0) * 0.85;
    vec3 sunScatCol = mix(vec3(1.0, 0.92, 0.78), vec3(1.0, 0.48, 0.20), twilight);
    sky += sunScatCol * (mieWide * 0.55 + mieTight * 0.65) * uSunGlow * (1.0 - night * 0.88) * (1.0 - uRain * 0.65);

    vec3 moonScatCol = vec3(0.45, 0.62, 0.95);
    sky += moonScatCol * (pow(moonDot, 12.0) * 0.22 + pow(moonDot, 96.0) * 0.35) * night * uSunGlow * (1.0 - uRain * 0.6);

    // Night Stars + Milky Way Nebula
    float starVis = clamp((night * 0.9 + twilight * 0.35 + (uPreset == 4 ? 0.55 : 0.0)) * uStars * (1.0 - uRain * 0.85), 0.0, 1.35);
    if (starVis > 0.01 && rd.y > -0.05) {
        float horizonFade = smoothstep(-0.04, 0.22, rd.y);
        float s1 = starsLayer(rd, 130.0, uTime);
        float s2 = starsLayer(rd.yzx, 220.0, uTime * 1.3);
        vec3 starTint = mix(vec3(0.75, 0.86, 1.0), vec3(1.0, 0.90, 0.78), hash13(floor(rd * 130.0)));
        sky += starTint * (s1 * 1.15 + s2 * 0.75) * starVis * horizonFade;

        // Milky Way ribbon
        vec3 mwAxis = normalize(vec3(0.42, 0.72, -0.55));
        float mwPlane = abs(dot(rd, mwAxis));
        float mwBand = exp(-mwPlane * mwPlane * 16.0);
        float mwDetail = fbm(rd.xz * 4.2 + rd.yy * 3.1 + 3.0);
        float mwMask = mwBand * smoothstep(0.32, 0.78, mwDetail);
        vec3 mwCol = mix(vec3(0.18, 0.25, 0.55), vec3(0.52, 0.36, 0.78), mwDetail);
        sky += mwCol * mwMask * 0.42 * starVis * horizonFade;
    }

    // Northern Aurora Borealis (stronger in Aurora preset or deep clear night)
    float auroraAmt = (uPreset == 2 ? (0.45 + 0.55 * night) : night * 0.18) * (1.0 - uRain * 0.8);
    if (auroraAmt > 0.01 && rd.y > 0.02) {
        vec2 ap = rd.xz / (rd.y + 0.35);
        float waveA = sin(ap.x * 2.2 + uTime * 0.22 + fbm(ap * 0.9 + uTime * 0.05) * 3.8);
        float ribbonA = exp(-abs(waveA) * 4.5) * smoothstep(0.02, 0.24, rd.y) * smoothstep(0.88, 0.25, rd.y);
        float rays = 0.65 + 0.35 * noise2(vec2(ap.x * 9.0, rd.y * 4.0 - uTime * 0.6));
        vec3 aurCol = mix(auroraA, auroraB, clamp(noise2(ap * 1.4 + uTime * 0.04), 0.0, 1.0));
        sky += aurCol * ribbonA * rays * auroraAmt * 0.68;
    }

    // Volumetric-style FBM Sky Clouds (perspective dome projection)
    if (uClouds > 0.01 && rd.y > -0.04) {
        float cPersp = max(rd.y, 0.02) + 0.16;
        vec2 cloudUv = rd.xz / cPersp;
        vec2 wind = vec2(uTime * 0.028, uTime * 0.014);

        float base = fbm(cloudUv * 0.72 + wind);
        float detail = fbm(cloudUv * 1.85 - wind * 0.6 + 5.2);
        float density = base * 0.74 + detail * 0.26;
        float coverage = clamp(0.42 + (1.0 - clamp(uClouds, 0.0, 2.0) * 0.5) * 0.26 - uRain * 0.12, 0.18, 0.72);
        float cMask = smoothstep(coverage, coverage + 0.22, density);

        // Directional rim lighting & self-shadow offset toward sun/moon
        vec3 lightDir = sunY > -0.1 ? sunDir : moonDir;
        vec2 sunStep = lightDir.xz / max(abs(lightDir.y) + 0.35, 0.35) * 0.18;
        float denseTowardSun = fbm((cloudUv + sunStep) * 0.72 + wind);
        float edgeLight = clamp((density - denseTowardSun) * 3.2 + 0.5, 0.0, 1.0);
        float scatter = pow(max(dot(rd, lightDir), 0.0), 6.0);

        vec3 cloudLit = mix(vec3(0.22, 0.28, 0.44), vec3(0.98, 0.99, 1.00), day);
        cloudLit = mix(cloudLit, vec3(1.00, 0.62, 0.38), twilight * 0.85);
        vec3 cloudDark = mix(vec3(0.06, 0.09, 0.18), vec3(0.55, 0.66, 0.82), day);
        cloudDark = mix(cloudDark, vec3(0.45, 0.26, 0.44), twilight * 0.7);
        if (uRain > 0.05) {
            cloudLit = mix(cloudLit, vec3(0.42, 0.46, 0.52) * (0.3 + 0.7 * day), uRain * 0.7);
            cloudDark = mix(cloudDark, vec3(0.20, 0.23, 0.28) * (0.3 + 0.7 * day), uRain * 0.7);
        }

        vec3 cCol = mix(cloudDark, cloudLit, clamp(edgeLight * 0.85 + scatter * 0.45, 0.0, 1.0));
        cCol += sunScatCol * scatter * 0.35 * (1.0 - night * 0.8) * (1.0 - cMask * 0.35);

        float cHorizFade = smoothstep(-0.02, 0.16, rd.y);
        sky = mix(sky, cCol, cMask * cHorizFade * 0.88);
    }

    // Horizon fog integration so nether/terrain boundary has zero seam
    float horizonFog = smoothstep(0.10, -0.18, rd.y) * uFogBlend;
    sky = mix(sky, FogColor.rgb, clamp(horizonFog, 0.0, 1.0));

    // Gentle vignette & 8-bit micro-dithering
    float dither = (hash12(gl_FragCoord.xy + fract(uTime) * 100.0) - 0.5) / 255.0;
    sky = clamp(sky + dither, 0.0, 1.0);

    fragColor = vec4(sky, 1.0) * ColorModulator;
}

#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
out vec4 fragColor;

uniform float Time;
uniform float Strength;
uniform float Combo;
uniform vec2 Resolution;

vec3 rotateHue(vec3 color, float angle) {
    vec3 axis = vec3(0.57735026919);
    float cosine = cos(angle);
    float sine = sin(angle);
    return color * cosine
            + cross(axis, color) * sine
            + axis * dot(axis, color) * (1.0 - cosine);
}

float randomValue(vec2 coordinate) {
    return fract(sin(dot(coordinate, vec2(127.1, 311.7))) * 43758.5453123);
}

vec2 clampUv(vec2 coordinate) {
    return clamp(coordinate, vec2(0.001), vec2(0.999));
}

void main() {
    float aspect = Resolution.x / max(Resolution.y, 1.0);
    vec2 centered = (texCoord - vec2(0.5)) * vec2(aspect, 1.0);
    float radius = length(centered);
    float angle = atan(centered.y, centered.x);

    float breathing = sin(Time * 0.72 + radius * 8.0);
    float spiralWave = sin(radius * 28.0 - Time * 1.7
            + sin(angle * 5.0 + Time * 0.43));
    float orbitWave = sin(angle * 7.0 - Time * 0.83 + radius * 17.0);
    float swirl = (0.105 + 0.075 * Combo) * Strength
            * sin(radius * 13.0 - Time * 1.15 + angle * 2.4);
    float warpedAngle = angle + swirl
            + 0.025 * Strength * orbitWave;
    float warpedRadius = radius
            + spiralWave * (0.0045 + 0.0045 * Combo) * Strength
            + 0.0025 * Strength * sin(angle * 11.0 + Time * 1.9);

    vec2 warpedCentered = vec2(cos(warpedAngle), sin(warpedAngle)) * warpedRadius;
    vec2 warpedUv = vec2(0.5) + warpedCentered / vec2(aspect, 1.0);
    warpedUv += vec2(
            sin(texCoord.y * 15.0 + Time * 1.23 + sin(texCoord.x * 8.0 - Time * 0.7)),
            cos(texCoord.x * 13.0 - Time * 0.91 + sin(texCoord.y * 9.0 + Time * 0.51))
    ) * (0.0035 + 0.003 * Combo) * Strength;

    float chromaticAmount = (0.0012 + 0.0065 * Strength)
            * (0.35 + 0.65 * Combo) * (0.75 + 0.25 * sin(Time * 1.31));
    vec2 chromaticDirection = normalize(centered + vec2(0.0001, 0.0001))
            * chromaticAmount;
    vec2 chromaticUv = chromaticDirection / vec2(aspect, 1.0);

    vec3 redSample = texture(DiffuseSampler, clampUv(warpedUv + chromaticUv)).rgb;
    vec3 greenSample = texture(DiffuseSampler, clampUv(warpedUv)).rgb;
    vec3 blueSample = texture(DiffuseSampler, clampUv(warpedUv - chromaticUv)).rgb;
    vec3 color = vec3(redSample.r, greenSample.g, blueSample.b);

    vec2 echoDirection = vec2(
            cos(Time * 0.73 + radius * 12.0),
            sin(Time * 0.91 + angle * 4.0)
    );
    vec2 echoOffset = echoDirection * (0.002 + 0.006 * Combo * Strength)
            / vec2(aspect, 1.0);
    vec3 echoForward = texture(DiffuseSampler, clampUv(warpedUv + echoOffset)).rgb;
    vec3 echoBackward = texture(DiffuseSampler, clampUv(warpedUv - echoOffset)).rgb;
    color = color * 0.58 + echoForward * 0.23 + echoBackward * 0.19;

    float hueRotation = (Time * 0.62 + breathing * 1.35
            + sin(radius * 9.0 - Time * 0.47) * 0.9) * Strength;
    color = rotateHue(color, hueRotation);

    float luminance = dot(color, vec3(0.299, 0.587, 0.114));
    float saturation = 1.0 + Strength * (0.95 + Combo * 0.65);
    color = mix(vec3(luminance), color, saturation);
    color = (color - vec3(0.5)) * (1.0 + Strength * 0.42) + vec3(0.5);

    float inversionPulse = smoothstep(0.84, 0.99,
            0.5 + 0.5 * sin(Time * 1.17 + radius * 4.0 + angle * 2.0));
    color = mix(color, vec3(1.0) - color, inversionPulse * Strength * 0.22);

    vec2 glowStep = vec2(1.0) / max(Resolution, vec2(1.0)) * (2.0 + 5.0 * Strength);
    vec3 glowNorth = texture(DiffuseSampler, clampUv(warpedUv + vec2(0.0, glowStep.y))).rgb;
    vec3 glowSouth = texture(DiffuseSampler, clampUv(warpedUv - vec2(0.0, glowStep.y))).rgb;
    vec3 glowEast = texture(DiffuseSampler, clampUv(warpedUv + vec2(glowStep.x, 0.0))).rgb;
    vec3 glowWest = texture(DiffuseSampler, clampUv(warpedUv - vec2(glowStep.x, 0.0))).rgb;
    vec3 glow = max((glowNorth + glowSouth + glowEast + glowWest) * 0.25 - vec3(0.67), vec3(0.0));
    color += glow * (0.2 + 0.35 * Strength);

    vec2 pixelCoordinate = floor(texCoord * Resolution);
    float grain = randomValue(pixelCoordinate + floor(Time * 19.0)) - 0.5;
    color += grain * 0.012 * Strength;

    float radialLight = 1.0 - smoothstep(0.18, 0.85, radius);
    color *= 0.94 + radialLight * 0.10 * Strength;
    color *= 0.98 + 0.035 * sin(Time * 2.2 + radius * 5.0) * Strength;

    fragColor = vec4(clamp(color, vec3(0.0), vec3(1.0)), 1.0);
}

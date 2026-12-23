#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
out vec4 fragColor;

uniform float Time;
uniform float Strength;
uniform vec2 Resolution;

vec2 clampUv(vec2 uv) {
    return clamp(uv, vec2(0.001), vec2(0.999));
}

float waveField(vec2 p, float time) {
    float a = sin(p.x * 8.0 + time * 0.83 + sin(p.y * 5.0 - time * 0.37));
    float b = cos(p.y * 11.0 - time * 0.71 + sin(p.x * 6.0 + time * 0.52));
    float c = sin((p.x + p.y) * 13.0 + time * 0.46 + cos(p.y * 8.0));
    float d = cos(length(p - vec2(0.5)) * 19.0 - time * 0.92);
    return a * 0.38 + b * 0.31 + c * 0.20 + d * 0.11;
}

void main() {
    float time = Time;
    vec2 uv = texCoord;
    vec2 centered = uv - vec2(0.5);

    // Upper and middle screen regions approximate distant scenery and receive
    // stronger displacement than nearby foreground at the bottom of the view.
    float distanceMask = smoothstep(0.08, 0.88, 1.0 - uv.y);
    float horizonMask = 0.42 + 0.58 * distanceMask;
    float radial = 0.65 + 0.35 * smoothstep(0.08, 0.72, length(centered));

    vec2 broadFlow = vec2(
        waveField(uv * vec2(1.25, 1.0), time),
        waveField(uv.yx * vec2(1.0, 1.35) + vec2(0.31, 0.17), time * 0.87 + 4.2)
    );
    vec2 fineFlow = vec2(
        sin(uv.y * 34.0 + time * 1.7 + sin(uv.x * 13.0 - time * 0.6)),
        cos(uv.x * 29.0 - time * 1.43 + sin(uv.y * 17.0 + time * 0.7))
    );

    float breathe = 0.72 + 0.28 * sin(time * 0.91 + waveField(uv * 0.7, time));
    float displacement = Strength * horizonMask * radial * breathe;
    vec2 warpedUv = uv + (broadFlow * 0.012 + fineFlow * 0.0045) * displacement;

    // Uneven compression and expansion bands create a turbulent, liquid-lens feel.
    float verticalSqueeze = sin(uv.y * 9.0 + time * 0.64 + broadFlow.x * 2.0)
            * 0.0065 * Strength * horizonMask;
    float horizontalSqueeze = cos(uv.x * 7.0 - time * 0.57 + broadFlow.y * 2.2)
            * 0.0055 * Strength * horizonMask;
    warpedUv += vec2(horizontalSqueeze, verticalSqueeze);

    vec2 chromaDirection = normalize(centered + vec2(0.00001))
            * (0.0018 + 0.0065 * displacement);
    vec3 red = texture(DiffuseSampler, clampUv(warpedUv + chromaDirection)).rgb;
    vec3 green = texture(DiffuseSampler, clampUv(warpedUv)).rgb;
    vec3 blue = texture(DiffuseSampler, clampUv(warpedUv - chromaDirection)).rgb;
    vec3 color = vec3(red.r, green.g, blue.b);

    vec2 echo = vec2(
        sin(time * 0.73 + uv.y * 12.0),
        cos(time * 0.61 + uv.x * 10.0)
    ) * (0.0015 + 0.0035 * displacement);
    vec3 echoA = texture(DiffuseSampler, clampUv(warpedUv + echo)).rgb;
    vec3 echoB = texture(DiffuseSampler, clampUv(warpedUv - echo)).rgb;
    color = color * 0.72 + echoA * 0.15 + echoB * 0.13;

    float luminance = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(vec3(luminance), color, 1.0 + 0.48 * Strength);
    color *= 0.96 + 0.07 * sin(time * 1.8 + broadFlow.x * 3.0) * Strength;

    fragColor = vec4(clamp(color, vec3(0.0), vec3(1.0)), 1.0);
}

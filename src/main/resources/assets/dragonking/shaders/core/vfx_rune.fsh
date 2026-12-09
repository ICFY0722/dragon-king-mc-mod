#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float VfxTime;
uniform vec4 VfxParams;
uniform int VfxGlowPass;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

float fogVisibility() {
    return 1.0 - smoothstep(FogStart, FogEnd, vertexDistance) * FogColor.a;
}

void main() {
    vec4 tint = vertexColor * ColorModulator;
    vec2 uv = vec2(texCoord0.x + VfxTime * VfxParams.x, texCoord0.y);
    vec4 etching = texture(Sampler0, uv);
    vec4 noise = texture(Sampler1, vec2(uv.x - VfxTime * 0.065, uv.y * 0.8));
    float wave = 0.5 + 0.5 * cos(6.2831853 * (texCoord0.x * 3.0 - VfxTime * VfxParams.w));
    float pulse = 0.72 + 0.48 * pow(wave, 5.0);
    float distanceFromCenter = abs(texCoord0.y * 2.0 - 1.0);
    float flame = VfxParams.y * smoothstep(0.62, 0.88, distanceFromCenter)
        * (1.0 - smoothstep(0.92, 1.0, distanceFromCenter)) * noise.g * noise.r;
    float script = etching.r * pulse + etching.b * (0.74 + 0.42 * wave);
    float rail = etching.g * (0.37 + 0.27 * wave);
    float metal = etching.a * (0.60 + 0.40 * noise.r);
    float emission = script + rail + flame;
    float coverage = clamp(max(max(etching.r, etching.g), max(etching.b, etching.a * 0.65)) + flame, 0.0, 1.0);

    vec3 hotTint = mix(tint.rgb, vec3(1.0, 0.96, 0.87), 0.45);
    vec3 glow = mix(tint.rgb, hotTint, clamp(script, 0.0, 1.0)) * emission * VfxParams.z;
    float alpha = tint.a * coverage;
    vec3 rgb = (tint.rgb * metal * 0.18 + glow) / max(coverage, 0.003);
    if (VfxGlowPass != 0) {
        alpha *= fogVisibility();
        rgb = glow / max(coverage, 0.003);
    }
    if (alpha < 0.003) discard;
    fragColor = VfxGlowPass != 0 ? vec4(rgb, alpha)
        : linear_fog(vec4(rgb, alpha), vertexDistance, FogStart, FogEnd, FogColor);
}

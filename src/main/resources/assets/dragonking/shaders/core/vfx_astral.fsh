#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float VfxTime;
uniform vec4 VfxParams;
uniform int VfxGlowPass;
uniform mat3 IViewRotMat;

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;
in vec3 vViewPos;
in vec3 vNormal;

out vec4 fragColor;

float fogVisibility() {
    return 1.0 - smoothstep(FogStart, FogEnd, vertexDistance) * FogColor.a;
}

void main() {
    vec4 tint = vertexColor * ColorModulator;
    vec3 n = vNormal * inversesqrt(max(dot(vNormal, vNormal), 1e-8));
    vec3 v = -vViewPos * inversesqrt(max(dot(vViewPos, vViewPos), 1e-8));
    vec3 worldNormal = IViewRotMat * n;
    float fresnel = pow(1.0 - clamp(abs(dot(n, v)), 0.0, 1.0), max(VfxParams.x, 0.1));

    vec2 uv = texCoord0 * vec2(2.0, 1.5) + vec2(VfxTime * 0.041, -VfxTime * 0.023);
    vec4 noise = texture(Sampler0, uv);
    float scaleShadow = 0.65 + 0.35 * noise.r;
    float qi = 0.5 + 0.5 * sin(VfxTime * 3.7 + texCoord0.y * 12.0 + noise.r * 6.0);
    float veins = smoothstep(0.40, 0.87, noise.b) * mix(0.28, 1.0, qi) * VfxParams.z;
    float energy = fresnel * VfxParams.y + veins;

    vec3 hotTint = mix(tint.rgb, vec3(1.0, 0.96, 0.89), clamp(energy * 0.42, 0.0, 0.62));
    vec3 emission = hotTint * energy * VfxParams.w;
    float keyLight = max(0.0, dot(worldNormal, normalize(vec3(-0.4, 0.8, 0.35))));
    vec3 interior = tint.rgb * scaleShadow * (0.13 + 0.32 * keyLight);
    float alpha = tint.a;
    if (VfxGlowPass != 0) alpha *= fogVisibility();
    if (alpha < 0.003) discard;

    fragColor = VfxGlowPass != 0 ? vec4(emission, alpha)
        : linear_fog(vec4(interior + emission, alpha), vertexDistance, FogStart, FogEnd, FogColor);
}

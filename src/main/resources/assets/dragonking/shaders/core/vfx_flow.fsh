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

in vec2 texCoord0;
in vec4 vertexColor;
in float vertexDistance;

out vec4 fragColor;

float fogVisibility() {
    return 1.0 - smoothstep(FogStart, FogEnd, vertexDistance) * FogColor.a;
}

void main() {
    vec4 tint = vertexColor * ColorModulator;
    float time = VfxTime * VfxParams.x;
    vec2 uv = vec2(texCoord0.x - time, texCoord0.y);
    vec4 warp = texture(Sampler0, vec2(uv.x * 0.5, uv.y * 0.75 + time * 0.25));
    uv.y += (warp.r - 0.5) * 0.26 + (warp.g - 0.5) * 0.13;
    vec4 noise = texture(Sampler0, uv);

    float band = max(0.0, 1.0 - abs(texCoord0.y * 2.0 - 1.0));
    float erosion = clamp(VfxParams.y, 0.0, 1.0) * mix(0.68, 0.04, noise.r * 0.62 + noise.g * 0.38);
    float width = max(0.045, fwidth(band - erosion));
    float plume = smoothstep(erosion, erosion + width + 0.16, band) * smoothstep(0.0, 0.17, band);
    float core = pow(band, max(VfxParams.w, 0.1)) * mix(0.48, 1.0, noise.r);
    float alpha = tint.a * plume * mix(0.37 + 0.38 * noise.g, 1.0, core);
    if (VfxGlowPass != 0) alpha *= fogVisibility();
    if (alpha < 0.003) discard;

    vec3 hotTint = mix(tint.rgb, vec3(1.0, 0.96, 0.88), 0.64);
    vec3 rgb = mix(tint.rgb * (0.66 + 0.47 * noise.g), hotTint, pow(core, 2.5));
    rgb *= VfxParams.z * (0.53 + 0.52 * core + 0.16 * noise.a * noise.b);
    fragColor = VfxGlowPass != 0 ? vec4(rgb, alpha)
        : linear_fog(vec4(rgb, alpha), vertexDistance, FogStart, FogEnd, FogColor);
}

#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform float BloomStrength;

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec3 radiance = texture(Sampler0, texCoord0).rgb * 0.65
        + texture(Sampler1, texCoord0).rgb * 0.27
        + texture(Sampler2, texCoord0).rgb * 0.08;
    float peak = max(radiance.r, max(radiance.g, radiance.b));
    float mapped = 1.0 - exp(-peak * BloomStrength);
    fragColor = vec4(radiance * (mapped / max(peak, 1e-6)), 0.0);
}

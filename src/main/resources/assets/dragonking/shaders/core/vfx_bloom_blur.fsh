#version 150

uniform sampler2D Sampler0;
uniform vec2 TexelSize;
uniform vec2 BlurDir;

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec2 d = TexelSize * BlurDir;
    // Bilinear offsets pair the taps of a normalized nine-tap Gaussian.
    fragColor = texture(Sampler0, texCoord0) * 0.227027
        + (texture(Sampler0, texCoord0 + d * 1.384615)
        + texture(Sampler0, texCoord0 - d * 1.384615)) * 0.316216
        + (texture(Sampler0, texCoord0 + d * 3.230769)
        + texture(Sampler0, texCoord0 - d * 3.230769)) * 0.070270;
}

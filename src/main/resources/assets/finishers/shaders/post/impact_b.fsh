#version 330

uniform sampler2D InSampler;

in vec2 texCoord;
out vec4 fragColor;

float luma(vec2 uv) {
    return dot(texture(InSampler, uv).rgb, vec3(0.299, 0.587, 0.114));
}

void main() {
    vec2 px = 2.0 / vec2(textureSize(InSampler, 0));
    float here = luma(texCoord);
    float edge = abs(here - luma(texCoord + vec2(px.x, 0.0))) + abs(here - luma(texCoord + vec2(0.0, px.y)));
    // Pure black or white, with outlines so shapes stay readable.
    float white = step(0.45, here) * (1.0 - step(0.12, edge));
    fragColor = vec4(vec3(1.0 - white), 1.0);
}

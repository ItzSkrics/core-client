#version 330

// Core Client colour grading. Settings come from a 5x1 texture the mod rewrites when you
// move a slider, so everything is live without reloading shaders.
//   texel 0: exposure, contrast, saturation, vibrance
//   texel 1: temperature, tint, vignette, sharpen
//   texel 2: shadow tint r g b, fade (lifted blacks)
//   texel 3: highlight tint r g b, strength
//   texel 4: grain

uniform sampler2D InSampler;
uniform sampler2D ParamsSampler;

in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

vec4 param(int i) {
    return texelFetch(ParamsSampler, ivec2(i, 0), 0);
}

float range(float v, float lo, float hi) {
    return lo + (hi - lo) * v;
}

void main() {
    vec3 src = texture(InSampler, texCoord).rgb;
    vec4 p0 = param(0), p1 = param(1), p2 = param(2), p3 = param(3), p4 = param(4);
    float strength = p3.a;
    if (strength < 0.002) {
        fragColor = vec4(src, 1.0);
        return;
    }

    float exposure = range(p0.r, -1.0, 1.0);
    float contrast = range(p0.g, 0.5, 1.5);
    float saturation = range(p0.b, 0.0, 2.0);
    float vibrance = range(p0.a, -1.0, 1.0);
    float temperature = range(p1.r, -1.0, 1.0);
    float tint = range(p1.g, -1.0, 1.0);
    float vignette = p1.b;
    float sharpen = p1.a;
    vec3 shadows = vec3(range(p2.r, -0.1, 0.1), range(p2.g, -0.1, 0.1), range(p2.b, -0.1, 0.1));
    float fade = range(p2.a, 0.0, 0.2);
    vec3 highlights = vec3(range(p3.r, 0.8, 1.2), range(p3.g, 0.8, 1.2), range(p3.b, 0.8, 1.2));
    float grain = p4.r * 0.12;

    vec3 c = src;

    // clarity: unsharp mask from the 4 neighbours
    if (sharpen > 0.004) {
        vec2 px = 1.0 / InSize;
        vec3 blur = texture(InSampler, texCoord + vec2(px.x, 0.0)).rgb
                  + texture(InSampler, texCoord - vec2(px.x, 0.0)).rgb
                  + texture(InSampler, texCoord + vec2(0.0, px.y)).rgb
                  + texture(InSampler, texCoord - vec2(0.0, px.y)).rgb;
        c += (c - blur * 0.25) * sharpen * 1.5;
    }

    // exposure and white balance (warm = more red, less blue; tint = magenta vs green)
    c *= exp2(exposure);
    c *= vec3(1.0 + temperature * 0.12, 1.0 - tint * 0.07, 1.0 - temperature * 0.12);

    // split toning: colour the shadows and the highlights separately
    float l = dot(c, LUMA);
    c += shadows * (1.0 - smoothstep(0.0, 0.6, l));
    c *= mix(vec3(1.0), highlights, smoothstep(0.35, 1.0, l));

    // contrast around mid grey
    c = (c - 0.5) * contrast + 0.5;

    // saturation, plus vibrance which boosts dull colours more than strong ones
    l = dot(c, LUMA);
    float mx = max(c.r, max(c.g, c.b));
    float mn = min(c.r, min(c.g, c.b));
    c = mix(vec3(l), c, saturation * (1.0 + vibrance * (1.0 - clamp(mx - mn, 0.0, 1.0))));

    // faded blacks, like old film
    c = c * (1.0 - fade) + fade;

    // vignette (round, whatever the window shape)
    vec2 d = texCoord - 0.5;
    d.x *= OutSize.x / OutSize.y;
    c *= 1.0 - vignette * smoothstep(0.35, 0.95, length(d) * 1.1);

    // film grain
    if (grain > 0.0) {
        float n = fract(sin(dot(texCoord * OutSize, vec2(12.9898, 78.233))) * 43758.5453);
        c += (n - 0.5) * grain;
    }

    fragColor = vec4(mix(src, clamp(c, 0.0, 1.0), strength), 1.0);
}

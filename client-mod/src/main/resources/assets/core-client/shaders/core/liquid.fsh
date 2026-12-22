#version 330

// Core Client: liquid metal main menu background, drawn as one full-screen quad.
// Sampler0 is a 4x1 texture of settings the mod writes every frame:
//   texel 0: time (24-bit, seconds mod 4096)   texel 1: accent rgb, brightness
//   texel 2: mouse x, y (16-bit each, 0..1)     texel 3: aspect ratio * 1000 (16-bit)
//   texel 4: last click x, y (16-bit each)      texel 5: seconds since that click * 5000 (16-bit)

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// ---- Core Client liquid metal (shared body) ----
float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 3; i++) {
        v += a * noise(p);
        p = rot * p * 1.9 + 17.0;
        a *= 0.42;
    }
    return v;
}

// height of the liquid surface: domain-warped noise that keeps folding into itself
float surface(vec2 p, float t, vec2 mouse, vec2 click, float age) {
    vec2 q = vec2(fbm(p + vec2(0.0, t * 0.11)), fbm(p + vec2(5.2, 1.3) - t * 0.09));
    vec2 r = vec2(fbm(p + 1.9 * q + vec2(1.7, 9.2) + t * 0.15), fbm(p + 1.9 * q + vec2(8.3, 2.8) - t * 0.13));
    float h = fbm(p + 2.0 * r);
    // ripples spreading out from the cursor
    float d = length(p - mouse);
    h += 0.02 * sin(d * 30.0 - t * 5.0) * exp(-d * 3.5);
    // a click drops a splash into the metal: a ring wave runs outwards and fades
    if (age < 6.0) {
        float cd = length(p - click);
        float x = cd - age * 0.9;
        h += 0.10 * exp(-age * 0.9) * exp(-x * x * 18.0) * sin(x * 24.0);
        h += 0.06 * exp(-age * 5.0) * exp(-cd * cd * 40.0);
    }
    return h;
}

// reflected environment: soft curved light ribbons over a dark room, plus two hot highlights
float studio(vec3 r, float t) {
    float w = r.y * 2.6 + 0.8 * sin(r.x * 1.7 + t * 0.23) + 0.35 * sin(r.x * 4.1 - t * 0.31);
    float bands = 0.5 + 0.5 * sin(w * 3.14159);
    bands = pow(bands, 3.5);
    float sky = 0.06 + 0.32 * smoothstep(0.6, -0.9, r.y);
    float e = sky + 1.1 * bands;
    vec2 s = vec2(r.x - 0.30 - 0.25 * sin(t * 0.21), r.y + 0.42);
    e += 1.5 * exp(-dot(s, s) / 0.006);
    vec2 s2 = vec2(r.x + 0.5, r.y - 0.2 + 0.1 * sin(t * 0.17));
    e += 0.7 * exp(-dot(s2, s2) / 0.015);
    return e;
}

vec3 chrome(float e, vec3 tint) {
    vec3 dark = tint * 0.025;
    vec3 mid = tint * 0.85;
    vec3 c = e < 0.55 ? mix(dark, mid, e / 0.55) : mix(mid, vec3(1.0), clamp((e - 0.55) / 0.45, 0.0, 1.0));
    return c;
}

vec3 liquid(vec2 uv, float t, vec3 accent, vec2 mouseUv, float aspect, float brightness, vec2 clickUv, float age) {
    vec2 p = vec2(uv.x * aspect, uv.y) * 1.25;
    vec2 m = vec2(mouseUv.x * aspect, mouseUv.y) * 1.25;
    vec2 k = vec2(clickUv.x * aspect, clickUv.y) * 1.25;
    float eps = 0.004;
    float h = surface(p, t, m, k, age);
    float hx = surface(p + vec2(eps, 0.0), t, m, k, age);
    float hy = surface(p + vec2(0.0, eps), t, m, k, age);
    float strength = 1.1;
    vec3 n = normalize(vec3(-(hx - h) / eps * strength, -(hy - h) / eps * strength, 1.0));
    vec3 r = reflect(vec3(0.0, 0.0, -1.0), n);
    r = vec3(r.x, r.y, -r.z);
    vec3 tint = mix(accent, vec3(0.80, 0.83, 0.88), 0.22);
    vec3 c = chrome(studio(r, t), tint);
    // deep folds catch less light; crests rim-light in the accent
    c *= 0.55 + 0.6 * smoothstep(0.25, 0.75, h);
    c += accent * 0.18 * pow(1.0 - n.z, 2.0);
    // calmer and darker behind the logo and buttons, plus a vignette
    vec2 cc = vec2((uv.x - 0.5) * aspect / 0.62, (uv.y - 0.55) / 0.5);
    c *= 1.0 - 0.68 * exp(-dot(cc, cc));
    vec2 v = (uv - 0.5) * 2.0;
    c *= 1.0 - 0.4 * smoothstep(0.6, 1.5, length(v));
    return c * brightness;
}

float b8(float v) {
    return floor(v * 255.0 + 0.5);
}

void main() {
    vec4 p0 = texelFetch(Sampler0, ivec2(0, 0), 0);
    vec4 p1 = texelFetch(Sampler0, ivec2(1, 0), 0);
    vec4 p2 = texelFetch(Sampler0, ivec2(2, 0), 0);
    vec4 p3 = texelFetch(Sampler0, ivec2(3, 0), 0);
    vec4 p4 = texelFetch(Sampler0, ivec2(4, 0), 0);
    vec4 p5 = texelFetch(Sampler0, ivec2(5, 0), 0);
    vec2 click = vec2((b8(p4.r) * 256.0 + b8(p4.g)) / 65535.0, (b8(p4.b) * 256.0 + b8(p4.a)) / 65535.0);
    float age = (b8(p5.r) * 256.0 + b8(p5.g)) / 5000.0;
    float t = (b8(p0.r) * 65536.0 + b8(p0.g) * 256.0 + b8(p0.b)) / 16777215.0 * 4096.0;
    vec2 mouse = vec2((b8(p2.r) * 256.0 + b8(p2.g)) / 65535.0, (b8(p2.b) * 256.0 + b8(p2.a)) / 65535.0);
    float aspect = max(0.2, (b8(p3.r) * 256.0 + b8(p3.g)) / 1000.0);
    vec3 c = liquid(texCoord0, t, p1.rgb, mouse, aspect, p1.a, click, age);
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}

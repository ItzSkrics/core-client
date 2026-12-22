#version 330

// Core Client menu backgrounds (liquid metal, silk, aurora, gradient, contours, smoke, stars),
// drawn as one full-screen quad. Sampler0 is a 6x1 texture of settings the mod writes every frame:
//   texel 0: time (24-bit, seconds mod 4096)   texel 1: accent rgb, brightness
//   texel 2: mouse x, y (16-bit each, 0..1)     texel 3: aspect ratio * 1000 (16-bit), mode
//   texel 4: last click x, y (16-bit each)      texel 5: seconds since that click * 5000 (16-bit)

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// ---- Core Client menu backgrounds (shared body) ----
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

vec3 hueShift(vec3 c, float a) {
    vec3 k = vec3(0.57735);
    float ca = cos(a);
    return c * ca + cross(k, c) * sin(a) + k * dot(k, c) * (1.0 - ca);
}

// a second colour that goes with the accent (a cool blue when the accent is white or grey)
vec3 secondColour(vec3 accent) {
    float sat = max(accent.r, max(accent.g, accent.b)) - min(accent.r, min(accent.g, accent.b));
    return mix(vec3(0.36, 0.46, 0.78), clamp(hueShift(accent, 0.75), 0.0, 1.0), clamp(sat * 3.0, 0.0, 1.0));
}

// ---------------- liquid metal (calm) ----------------
float metalSurface(vec2 p, float t, vec2 click, float age) {
    vec2 q = vec2(fbm(p + vec2(0.0, t * 0.07)), fbm(p + vec2(5.2, 1.3) - t * 0.06));
    vec2 r = vec2(fbm(p + 1.4 * q + vec2(1.7, 9.2) + t * 0.09), fbm(p + 1.4 * q + vec2(8.3, 2.8) - t * 0.08));
    float h = fbm(p + 1.5 * r);
    if (age < 6.0) {
        float cd = length(p - click);
        float x = cd - age * 0.7;
        h += 0.07 * exp(-age * 1.0) * exp(-x * x * 18.0) * sin(x * 22.0);
    }
    return h;
}

float metalStudio(vec3 r, float t) {
    float w = r.y * 2.2 + 0.7 * sin(r.x * 1.5 + t * 0.15) + 0.3 * sin(r.x * 3.7 - t * 0.2);
    float bands = pow(0.5 + 0.5 * sin(w * 3.14159), 2.6);
    float e = 0.07 + 0.25 * smoothstep(0.6, -0.9, r.y) + 0.75 * bands;
    vec2 s = vec2(r.x - 0.3 - 0.25 * sin(t * 0.13), r.y + 0.42);
    e += 0.9 * exp(-dot(s, s) / 0.01);
    return e;
}

vec3 liquidMetal(vec2 p, float t, vec3 accent, vec2 click, float age) {
    p *= 0.9;
    vec2 k = click * 0.9;
    float eps = 0.005;
    float h = metalSurface(p, t, k, age);
    float hx = metalSurface(p + vec2(eps, 0.0), t, k, age);
    float hy = metalSurface(p + vec2(0.0, eps), t, k, age);
    vec3 n = normalize(vec3(-(hx - h) / eps * 0.8, -(hy - h) / eps * 0.8, 1.0));
    vec3 r = reflect(vec3(0.0, 0.0, -1.0), n);
    r.z = -r.z;
    vec3 tint = mix(accent, vec3(0.78, 0.81, 0.86), 0.25);
    float e = metalStudio(r, t);
    vec3 c = e < 0.55 ? mix(tint * 0.03, tint * 0.7, e / 0.55) : mix(tint * 0.7, vec3(0.95), clamp((e - 0.55) / 0.6, 0.0, 1.0));
    c *= 0.6 + 0.5 * smoothstep(0.2, 0.8, h);
    return c * 0.85;
}

// ---------------- silk ----------------
float silkHeight(vec2 q, float t) {
    return fbm(q + vec2(fbm(q * 0.8 + t * 0.035), fbm(q * 0.8 - t * 0.028)) * 1.3 + t * 0.015);
}

vec3 silk(vec2 p, float t, vec3 accent) {
    vec2 q = p * 0.85;
    float eps = 0.01;
    float h = silkHeight(q, t);
    float hx = silkHeight(q + vec2(eps, 0.0), t);
    float hy = silkHeight(q + vec2(0.0, eps), t);
    vec3 n = normalize(vec3(-(hx - h) / eps * 1.4, -(hy - h) / eps * 1.4, 1.0));
    vec3 l = normalize(vec3(-0.45, -0.6, 0.65));
    float diff = clamp(dot(n, l), 0.0, 1.0);
    float spec = pow(max(dot(reflect(-l, n), vec3(0.0, 0.0, 1.0)), 0.0), 14.0);
    vec3 dark = accent * 0.03 + 0.01;
    vec3 c = mix(dark, accent * 0.62 + 0.04, pow(diff, 1.3));
    c += mix(accent, vec3(1.0), 0.5) * spec * 0.35;
    return c;
}

// ---------------- aurora ----------------
vec3 aurora(vec2 p, vec2 uv, float t, vec3 accent) {
    vec3 second = secondColour(accent);
    vec3 c = mix(vec3(0.012, 0.014, 0.024), second * 0.035, 1.0 - uv.y);
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float x = p.x * 0.7 + fi * 1.9;
        float top = 0.26 + 0.1 * sin(x * 1.2 + t * 0.07 + fi) + 0.12 * (fbm(vec2(x * 1.4, t * 0.03 + fi * 3.0)) - 0.5);
        float d = uv.y - top;
        float curtain = exp(-max(d, 0.0) * 4.0) * smoothstep(-0.01, 0.035, d);
        float rays = 0.35 + 0.65 * smoothstep(0.25, 0.75, fbm(vec2(x * 7.0, t * 0.05 + fi)));
        c += mix(accent, second, fi * 0.5) * curtain * rays * 0.55;
    }
    // a few faint stars above
    vec2 g = floor(uv * vec2(160.0, 90.0));
    float s = step(0.993, hash(g));
    c += s * 0.35 * (0.6 + 0.4 * sin(t * 1.3 + hash(g + 7.0) * 6.28)) * smoothstep(0.55, 0.0, uv.y);
    return c;
}

// ---------------- soft gradient ----------------
vec3 meshGradient(vec2 p, float t, vec3 accent, float aspect) {
    vec3 second = secondColour(accent);
    vec3 cols[4];
    cols[0] = accent * 0.75;
    cols[1] = second * 0.7;
    cols[2] = mix(accent, second, 0.5) * 0.45;
    cols[3] = vec3(0.02, 0.022, 0.03);
    vec3 sum = vec3(0.012, 0.013, 0.018) * 0.6;
    float wsum = 0.6;
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        vec2 c = vec2(aspect * (0.5 + 0.42 * sin(t * (0.05 + fi * 0.013) + fi * 1.9)), 0.5 + 0.4 * cos(t * (0.043 + fi * 0.011) + fi * 2.7));
        vec2 d = p - c;
        float w = exp(-dot(d, d) / (0.18 + 0.05 * fi));
        sum += cols[i] * w;
        wsum += w;
    }
    return sum / wsum;
}

// ---------------- contours ----------------
vec3 contours(vec2 p, float t, vec3 accent) {
    vec2 q = p * 1.1;
    float h = fbm(q + 0.6 * vec2(fbm(q * 0.7 + t * 0.02), fbm(q * 0.7 - t * 0.018 + 4.0)));
    float v = h * 16.0;
    float fw = fwidth(v);
    float line = 1.0 - smoothstep(0.0, fw * 1.4, abs(fract(v - 0.5) - 0.5));
    float major = 1.0 - smoothstep(0.0, fw * 1.8, abs(fract(v / 4.0 - 0.5) - 0.5) * 4.0);
    vec3 c = vec3(0.012, 0.014, 0.02) + accent * 0.03 * h;
    c += accent * (line * 0.26 + major * 0.3) * (0.5 + h);
    return c;
}

// ---------------- smoke ----------------
vec3 smoke(vec2 p, float t, vec3 accent) {
    vec2 q = p * 1.4;
    float s = fbm(q + 1.5 * vec2(fbm(q + t * 0.04), fbm(q - t * 0.035 + 3.1)) - vec2(0.0, t * 0.05));
    s = smoothstep(0.28, 0.8, s);
    vec3 tone = mix(accent * 0.55, secondColour(accent) * 0.45, fbm(q * 0.5 + 9.0));
    return vec3(0.01, 0.011, 0.016) + tone * s;
}

// ---------------- stars ----------------
vec3 stars(vec2 p, vec2 uv, float t, vec3 accent) {
    vec3 second = secondColour(accent);
    vec3 c = mix(vec3(0.006, 0.007, 0.014), second * 0.03, uv.y);
    c += mix(accent, second, 0.5) * 0.07 * smoothstep(0.35, 0.9, fbm(p * 1.1 + t * 0.006));
    for (int l = 1; l <= 3; l++) {
        float fl = float(l);
        float scale = 34.0 * fl;
        vec2 q = (p + vec2(t * 0.006 * fl, 0.0)) * scale;
        vec2 cell = floor(q);
        float hsh = hash(cell + fl * 13.0);
        if (hsh > 0.975) {
            vec2 pos = cell + 0.5 + 0.35 * vec2(hash(cell + 3.1) - 0.5, hash(cell + 7.7) - 0.5);
            float d = length(q - pos);
            float tw = 0.65 + 0.35 * sin(t * (0.8 + hsh) + hsh * 40.0);
            c += mix(vec3(1.0), accent, 0.3) * exp(-d * d * 9.0) * tw * (0.9 / fl);
        }
    }
    return c;
}

vec3 background(int mode, vec2 uv, float t, vec3 accent, vec2 mouseUv, float aspect, float brightness, vec2 clickUv, float age) {
    vec2 p = vec2(uv.x * aspect, uv.y);
    vec2 click = vec2(clickUv.x * aspect, clickUv.y);
    vec2 mouse = vec2(mouseUv.x * aspect, mouseUv.y);
    // the click splash and the cursor gently push the picture around (liquid metal ripples its surface instead)
    if (mode != 0) {
        vec2 dc = p - click;
        float cd = length(dc) + 1e-4;
        float x = cd - age * 0.55;
        p += dc / cd * 0.012 * exp(-age * 1.1) * exp(-x * x * 30.0) * sin(x * 28.0) * step(age, 6.0);
        vec2 dm = p - mouse;
        p += dm * 0.015 * exp(-dot(dm, dm) * 12.0);
    }
    vec3 c;
    if (mode == 0) c = liquidMetal(p, t, accent, click, age);
    else if (mode == 1) c = silk(p, t, accent);
    else if (mode == 2) c = aurora(p, uv, t, accent);
    else if (mode == 3) c = meshGradient(p, t, accent, aspect);
    else if (mode == 4) c = contours(p, t, accent);
    else if (mode == 5) c = smoke(p, t, accent);
    else c = stars(p, uv, t, accent);
    // quieter behind the logo and buttons, plus a soft vignette
    vec2 cc = vec2((uv.x - 0.5) * aspect / 0.62, (uv.y - 0.55) / 0.5);
    c *= 1.0 - 0.5 * exp(-dot(cc, cc));
    vec2 v = (uv - 0.5) * 2.0;
    c *= 1.0 - 0.35 * smoothstep(0.6, 1.5, length(v));
    // a touch of dither so slow gradients don't band
    c += (hash(uv * 1024.0 + t) - 0.5) / 255.0;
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
    float t = (b8(p0.r) * 65536.0 + b8(p0.g) * 256.0 + b8(p0.b)) / 16777215.0 * 4096.0;
    vec2 mouse = vec2((b8(p2.r) * 256.0 + b8(p2.g)) / 65535.0, (b8(p2.b) * 256.0 + b8(p2.a)) / 65535.0);
    float aspect = max(0.2, (b8(p3.r) * 256.0 + b8(p3.g)) / 1000.0);
    int mode = int(b8(p3.b));
    vec2 click = vec2((b8(p4.r) * 256.0 + b8(p4.g)) / 65535.0, (b8(p4.b) * 256.0 + b8(p4.a)) / 65535.0);
    float age = (b8(p5.r) * 256.0 + b8(p5.g)) / 5000.0;
    vec3 c = background(mode, texCoord0, t, p1.rgb, mouse, aspect, p1.a, click, age);
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}

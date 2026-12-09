package dev.coreclient.ui;

/** Easing helpers. All take and return 0..1. */
public final class Anim {
	private Anim() {}

	public static float clamp(float t) {
		return Math.max(0f, Math.min(1f, t));
	}

	/** Progress of a segment that starts at {@code start} seconds and lasts {@code duration}. */
	public static float seg(float time, float start, float duration) {
		return clamp((time - start) / duration);
	}

	public static float cubicOut(float t) {
		t = clamp(t);
		float u = 1f - t;
		return 1f - u * u * u;
	}

	public static float cubicInOut(float t) {
		t = clamp(t);
		return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
	}

	/** Overshoots a little before settling: nice for "pop" effects. */
	public static float backOut(float t) {
		t = clamp(t);
		float c1 = 1.70158f, c3 = c1 + 1f;
		return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
	}
}

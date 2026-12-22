package dev.coreclient.emote;

import java.util.List;

/**
 * The built-in emotes. Each one is a small pose function of time, so they stay smooth at any
 * frame rate and weigh nothing. Ids are sent over the network, so never reorder them;
 * add new emotes at the end.
 */
public enum Emote {
	WAVE("Wave", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float swing = (float) Math.sin(t * 11f) * 0.32f;
			p.rArm(0f, 0f, 2.65f + swing);
			p.head(0f, 0f, swing * -0.15f);
		}
	},
	CLAP("Clap", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float c = 0.18f + 0.36f * (0.5f + 0.5f * (float) Math.sin(t * 15f));
			p.rArm(-1.3f, -c, 0f);
			p.lArm(-1.3f, c, 0f);
			p.head(0.12f, 0f, 0f);
		}
	},
	CHEER("Cheer", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float pump = (float) Math.abs(Math.sin(t * 7f)) * 0.35f;
			p.rArm(-0.2f, 0f, 2.75f + pump);
			p.lArm(-0.2f, 0f, -2.75f - pump);
			p.head(-0.25f - pump * 0.3f, 0f, 0f);
		}
	},
	DAB("Dab", 1.8f, false) {
		@Override public void pose(Pose p, float t) {
			p.lArm(-0.35f, 0f, -2.25f);           // left arm flung up and out
			p.rArm(-1.75f, -0.95f, 0.35f);        // right arm across the face
			p.head(0.65f, 0.55f, 0f);             // face into the elbow
			p.body(0.1f, 0.15f, 0f);
		}
	},
	FACEPALM("Facepalm", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float shake = (float) Math.sin(t * 9f) * 0.12f * Math.min(1f, t);
			p.rArm(-2.25f, -0.55f, 0f);
			p.head(0.55f, shake, 0f);
		}
	},
	POINT("Point", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float bob = (float) Math.sin(t * 6f) * 0.04f;
			p.rArm(-1.57f + bob, -0.08f, 0f);
			p.head(-0.05f, 0f, 0f);
		}
	},
	SHRUG("Shrug", 1.9f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.55f, 0.35f, 0.75f);
			p.lArm(-0.55f, -0.35f, -0.75f);
			p.head(0.05f, 0f, 0.28f);
		}
	},
	DANCE("Dance", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float s = (float) Math.sin(t * 6.4f);
			float c = (float) Math.cos(t * 6.4f);
			float k = (float) Math.sin(t * 12.8f);
			p.rArm(-1.0f * s - 0.2f, 0.2f, 0.4f + 0.3f * c);
			p.lArm(1.0f * s - 0.2f, -0.2f, -0.4f + 0.3f * c);
			p.rLeg(0.35f * k, 0f, 0.05f);
			p.lLeg(-0.35f * k, 0f, -0.05f);
			p.body(0f, 0.25f * s, 0.06f * c);
			p.head(0.05f, 0.2f * s, 0.12f * c);
		}
	},

	// ---- added in v1.0.21 (ids 8+) ----
	BOW("Bow", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float b = bump(t, 2.2f);
			p.head(0.75f * b, 0f, 0f);
			p.body(0.22f * b, 0f, 0f);
			p.rArm(-0.8f * b, -0.6f * b, 0f);
			p.lArm(0.45f * b, 0f, -0.15f);
		}
	},
	SALUTE("Salute", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-2.5f, -0.45f, 0.35f);
			p.head(-0.1f, 0f, 0f);
		}
	},
	THUMBS_UP("Thumbs up", 1.8f, false) {
		@Override public void pose(Pose p, float t) {
			float bob = s(t * 7f) * 0.05f;
			p.rArm(-1.35f + bob, -0.15f, 0.25f);
			p.head(-0.05f, 0f, 0.08f);
		}
	},
	LAUGH("Laugh", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 14f) * 0.08f;
			p.head(-0.35f + k, 0f, 0f);
			p.rArm(-0.7f, -0.55f, 0f);
			p.lArm(-0.7f, 0.55f, 0f);
			p.body(k * 0.5f, 0f, 0f);
		}
	},
	CRY("Cry", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			float sh = s(t * 16f) * 0.05f;
			p.rArm(-2.1f, -0.45f, 0f);
			p.lArm(-2.1f, 0.45f, 0f);
			p.head(0.45f + sh, 0f, 0f);
		}
	},
	ANGRY("Angry", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float st = Math.abs(s(t * 9f));
			p.rArm(0.15f, 0f, 0.35f + 0.12f * st);
			p.lArm(0.15f, 0f, -0.35f - 0.12f * st);
			p.head(0.25f, s(t * 20f) * 0.15f, 0f);
			p.rLeg(-0.3f * st, 0f, 0f);
		}
	},
	THINK("Think", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-2.0f, -0.65f, 0.1f);
			p.lArm(-0.75f, 0.75f, 0f);
			p.head(-0.2f, 0.15f, 0.15f + s(t * 2f) * 0.05f);
		}
	},
	CALL_ME("Call me", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-2.45f, -0.25f, 0.55f);
			p.lArm(0f, 0f, -0.1f);
			p.head(0.05f, 0f, 0.3f);
		}
	},
	FLEX("Flex", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float pump = Math.abs(s(t * 6f)) * 0.22f;
			p.rArm(-0.6f, 0.5f, 1.4f + pump);
			p.lArm(-0.6f, -0.5f, -1.4f - pump);
			p.head(-0.15f, 0f, 0f);
		}
	},
	ROBOT("Robot", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			int k = (int) (t * 4f) & 3;
			float[] r = {-1.57f, 0f, -1.57f, -0.8f}, l = {0f, -1.57f, -0.8f, -1.57f}, h = {0.4f, -0.4f, 0f, 0.4f};
			p.rArm(r[k], 0f, 0.05f);
			p.lArm(l[k], 0f, -0.05f);
			p.head(0f, h[k], 0f);
		}
	},
	WAVE_BOTH("Big wave", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float w = s(t * 10f) * 0.3f;
			p.rArm(0f, 0f, 2.6f + w);
			p.lArm(0f, 0f, -2.6f + w);
			p.head(0f, 0f, w * 0.2f);
		}
	},
	JUMPING_JACKS("Jumping jacks", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = 0.5f - 0.5f * c(t * 8f);
			p.rArm(0f, 0f, 0.2f + 2.7f * k);
			p.lArm(0f, 0f, -0.2f - 2.7f * k);
			p.rLeg(0f, 0f, 0.05f + 0.3f * k);
			p.lLeg(0f, 0f, -0.05f - 0.3f * k);
		}
	},
	RUNNING_MAN("Running man", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 9f);
			p.rLeg(-0.8f * k, 0f, 0f);
			p.lLeg(0.8f * k, 0f, 0f);
			p.rArm(0.7f * k, 0f, 0.1f);
			p.lArm(-0.7f * k, 0f, -0.1f);
			p.head(0.1f, 0f, 0f);
		}
	},
	FLOSS("Floss", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 8f), q = s(t * 16f);
			p.rArm(-0.35f * q, 0f, 0.55f * k);
			p.lArm(0.35f * q, 0f, 0.55f * k);
			p.body(0f, -0.3f * k, 0f);
			p.rLeg(0f, 0f, -0.1f * k);
			p.lLeg(0f, 0f, -0.1f * k);
		}
	},
	HEADBANG("Headbang", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float h = s(t * 14f);
			p.head(0.25f + 0.45f * h, 0f, 0f);
			p.rArm(-0.3f, 0f, 2.7f);
			p.lArm(-0.3f, 0f, -2.7f);
			p.body(0.05f + 0.08f * h, 0f, 0f);
		}
	},
	SWAY("Sway", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 3.5f);
			p.body(0f, 0f, 0.1f * k);
			p.head(0f, 0f, 0.15f * k);
			p.rArm(0f, 0f, 0.5f + 0.3f * k);
			p.lArm(0f, 0f, -0.5f + 0.3f * k);
		}
	},
	DISCO("Disco", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = 0.5f + 0.5f * s(t * 6f);
			p.rArm(lerp(-0.3f, -2.8f, k), lerp(-0.3f, 0f, k), lerp(-0.3f, 0.5f, k));
			p.lArm(0.1f, -0.5f, -0.55f);
			p.body(0f, 0f, 0.08f * (k - 0.5f) * 2f);
			p.head(-0.1f * k, 0.25f * (k - 0.5f), 0f);
			p.rLeg(0f, 0f, 0.15f * k);
		}
	},
	ZOMBIE("Zombie", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 3f);
			p.rArm(-1.5f + 0.08f * k, 0.05f, 0f);
			p.lArm(-1.5f - 0.08f * k, -0.05f, 0f);
			p.head(0.25f, 0f, 0.25f + 0.05f * k);
			p.rLeg(0.3f * k, 0f, 0f);
			p.lLeg(-0.3f * k, 0f, 0f);
		}
	},
	CHICKEN("Chicken", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float f = Math.abs(s(t * 10f));
			p.rArm(0.2f, 0f, 0.3f + 0.6f * f);
			p.lArm(0.2f, 0f, -0.3f - 0.6f * f);
			p.head(-0.1f + 0.45f * Math.max(0f, s(t * 5f)), 0f, 0f);
			p.rLeg(-0.15f * f, 0f, 0f);
		}
	},
	SWIM("Swim", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float a = t * 5f;
			p.rArm(-wrap(a), 0f, 0.1f);
			p.lArm(-wrap(a + PI), 0f, -0.1f);
			p.head(0f, 0.3f * s(a), 0f);
		}
	},
	MEDITATE("Meditate", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = s(t * 1.6f) * 0.05f;
			p.rArm(-0.5f, 0f, 0.55f + b);
			p.lArm(-0.5f, 0f, -0.55f - b);
			p.head(0.3f + b, 0f, 0f);
		}
	},
	SLEEP("Sleep", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = s(t * 1.5f) * 0.04f;
			p.head(0.55f + b, 0f, 0.35f);
			p.rArm(0.05f, 0f, 0.08f);
			p.lArm(0.05f, 0f, -0.08f);
			p.body(0.08f, 0f, 0.05f);
		}
	},
	CONDUCTOR("Conductor", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float a = t * 5f;
			p.rArm(-1.6f + 0.5f * s(a), -0.2f, 0.4f + 0.4f * c(a));
			p.lArm(-1.2f, 0.3f, -0.3f + 0.1f * s(2f * a));
			p.head(-0.1f, 0.15f * s(a), 0f);
		}
	},
	AIR_GUITAR("Air guitar", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			p.lArm(-1.25f, 0.55f, -0.3f);
			p.rArm(-0.65f + 0.25f * s(t * 18f), -0.45f, 0.1f);
			p.head(0.2f + 0.15f * Math.abs(s(t * 7f)), 0f, 0.15f);
			p.rLeg(-0.2f, 0f, 0.15f);
		}
	},
	DRUMS("Drums", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float a = s(t * 14f);
			p.rArm(-1.0f - 0.35f * a, -0.15f, 0f);
			p.lArm(-1.0f + 0.35f * a, 0.15f, 0f);
			p.head(0.15f + 0.1f * Math.abs(a), 0f, 0f);
		}
	},
	HELICOPTER("Helicopter", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			p.rArm(0f, 0f, wrap(t * 14f));
			p.lArm(0f, 0f, -0.1f);
			p.head(0f, 0f, 0.1f);
		}
	},
	BOXING("Boxing", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 8f), jr = Math.max(0f, k), jl = Math.max(0f, -k);
			p.rArm(-1.1f - 0.5f * jr, -0.4f + 0.4f * jr, 0f);
			p.lArm(-1.1f - 0.5f * jl, 0.4f - 0.4f * jl, 0f);
			p.body(0f, 0.25f * k, 0f);
			p.head(0.1f, 0f, 0f);
			p.rLeg(0.2f, 0f, 0f);
			p.lLeg(-0.2f, 0f, 0f);
		}
	},
	KARATE("Karate chop", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float k = clamp01((t - 0.45f) / 0.15f);
			p.rArm(lerp(-2.8f, -0.9f, k), -0.2f, 0f);
			p.lArm(-1.3f, 0.3f, 0f);
			p.head(0.1f + 0.15f * k, 0f, 0f);
			p.rLeg(-0.35f * k, 0f, 0f);
		}
	},
	T_POSE("T-pose", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(0f, 0f, HALF_PI);
			p.lArm(0f, 0f, -HALF_PI);
			p.rLeg(0f, 0f, 0f);
			p.lLeg(0f, 0f, 0f);
		}
	},
	GRIDDY("Griddy", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 10f);
			p.rLeg(-0.9f * Math.max(0f, k), 0f, 0f);
			p.lLeg(-0.9f * Math.max(0f, -k), 0f, 0f);
			p.rArm(0.7f + 0.2f * k, 0f, 0.15f);
			p.lArm(0.7f - 0.2f * k, 0f, -0.15f);
			p.head(0.2f, 0f, 0f);
			p.body(0.12f, 0f, 0f);
		}
	},
	WIGGLE("Wiggle", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 7f);
			p.rArm(-0.9f * k, 0f, 0.2f);
			p.lArm(0.9f * k, 0f, -0.2f);
			p.body(0f, 0.2f * k, 0f);
			p.rLeg(-0.45f * Math.max(0f, k), 0f, 0f);
			p.lLeg(-0.45f * Math.max(0f, -k), 0f, 0f);
		}
	},
	BLOW_KISS("Blow a kiss", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float k = smooth(clamp01((t - 0.7f) / 0.3f));
			p.rArm(lerp(-2.15f, -1.7f, k), lerp(-0.5f, 0.15f, k), lerp(0f, 0.4f, k));
			p.head(-0.1f, 0f, 0.1f);
		}
	},
	HEART("Heart", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-1.75f, -0.55f, 0f);
			p.lArm(-1.75f, 0.55f, 0f);
			p.head(0.05f, 0f, 0.12f * s(t * 3f));
		}
	},
	BECKON("Come here", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-1.45f + 0.35f * Math.abs(s(t * 7f)), 0.1f, 0f);
			p.head(0.05f, 0f, 0.15f);
		}
	},
	NO("No", 1.8f, false) {
		@Override public void pose(Pose p, float t) {
			float w = s(t * 12f);
			p.head(0f, w * 0.45f, 0f);
			p.rArm(-1.9f, -0.2f, 0.1f + 0.2f * w);
		}
	},
	YES("Yes", 1.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.head(0.1f + 0.3f * s(t * 10f), 0f, 0f);
		}
	},
	STRETCH("Stretch", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			float u = smooth(clamp01(t / 0.8f)), lean = t > 1f ? s((t - 1f) * 3f) : 0f;
			p.rArm(-0.1f, 0f, 2.9f * u);
			p.lArm(-0.1f, 0f, -2.9f * u);
			p.body(-0.1f * u, 0f, 0.12f * lean);
			p.head(-0.3f * u, 0f, 0.1f * lean);
		}
	},
	YAWN("Yawn", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float u = bump(t, 2.2f);
			p.rArm(-2.1f * u, -0.5f * u, 0f);
			p.lArm(0f, 0f, -1.2f * u);
			p.head(-0.4f * u, 0f, 0f);
		}
	},
	HERO("Hero", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(0.15f, 0.6f, 0.55f);
			p.lArm(0.15f, -0.6f, -0.55f);
			p.head(-0.2f, 0f, 0f);
			p.rLeg(0f, 0f, 0.15f);
			p.lLeg(0f, 0f, -0.15f);
		}
	},
	PEACE("Peace", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-2.6f, -0.2f, 0.45f);
			p.lArm(0f, 0f, -0.15f);
			p.head(0f, 0.2f, 0.2f);
		}
	},
	SHUSH("Shush", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-2.0f, -0.55f, 0f);
			p.head(0.1f, 0f, 0f);
		}
	},
	PRAY("Pray", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-1.35f, -0.5f, 0f);
			p.lArm(-1.35f, 0.5f, 0f);
			p.head(0.35f + 0.03f * s(t * 2f), 0f, 0f);
		}
	};

	static final float PI = (float) Math.PI, HALF_PI = PI / 2f;
	static float s(float x) { return (float) Math.sin(x); }
	static float c(float x) { return (float) Math.cos(x); }
	static float lerp(float a, float b, float k) { return a + (b - a) * k; }
	static float clamp01(float x) { return x < 0f ? 0f : (x > 1f ? 1f : x); }
	static float smooth(float x) { return x * x * (3f - 2f * x); }
	/** 0 -> 1 -> 0 over the emote, holding at 1 in the middle. */
	static float bump(float t, float d) { return smooth(clamp01(t / 0.5f)) * smooth(clamp01((d - t) / 0.5f)); }
	/** Keep a spinning angle in -PI..PI so blending in and out never spins the long way. */
	static float wrap(float a) { a = (a + PI) % (2f * PI); if (a < 0) a += 2f * PI; return a - PI; }

	public final String title;
	/** Seconds; looping emotes repeat until the player moves. */
	public final float duration;
	public final boolean loop;

	Emote(String title, float duration, boolean loop) {
		this.title = title;
		this.duration = duration;
		this.loop = loop;
	}

	/** Fill the pose for time t (seconds since start). */
	public abstract void pose(Pose p, float t);

	public static final List<Emote> ALL = List.of(values());

	public static Emote byId(int id) {
		return id >= 0 && id < ALL.size() ? ALL.get(id) : null;
	}
}

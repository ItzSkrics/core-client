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
			float swing = s(t * 11f);
			p.rArm(-1.57f, 1.3f, 0f);
			p.elbows(1.55f + 0.38f * swing, Float.NaN);
			p.head(0f, 0f, swing * -0.05f);
		}
	},
	CLAP("Clap", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float c = 0.2f + 0.3f * (0.5f + 0.5f * s(t * 15f));
			p.rArm(-1.05f, -c, 0f);
			p.lArm(-1.05f, c, 0f);
			p.elbows(0.75f, 0.75f);
			p.head(0.12f, 0f, 0f);
		}
	},
	CHEER("Cheer", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float pump = Math.abs(s(t * 5.5f));
			p.rArm(-0.2f, 0f, 2.75f + pump * 0.3f);
			p.lArm(-0.2f, 0f, -2.75f - pump * 0.3f);
			p.elbows(0.2f + 0.7f * pump, 0.2f + 0.7f * pump);
			p.head(-0.25f - pump * 0.1f, 0f, 0f);
			p.body(-0.06f, 0f, 0f);
			p.drop(-1.4f * pump + 0.35f * (1f - pump));
		}
	},
	DAB("Dab", 1.8f, false) {
		@Override public void pose(Pose p, float t) {
			p.lArm(-0.35f, 0f, -2.25f);
			p.rArm(-1.45f, -0.75f, 0.35f);
			p.elbows(1.45f, 0.05f);
			p.head(0.65f, 0.55f, 0f);
			p.body(0.1f, 0.15f, 0f);
		}
	},
	FACEPALM("Facepalm", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float shake = s(t * 9f) * 0.12f * Math.min(1f, t);
			p.rArm(-1.15f, -0.45f, 0f);
			p.elbows(1.75f, Float.NaN);
			p.head(0.55f, shake, 0f);
		}
	},
	POINT("Point", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float bob = s(t * 6f) * 0.04f;
			p.rArm(-1.57f + bob, -0.08f, 0f);
			p.elbows(0.05f, Float.NaN);
			p.head(-0.05f, 0f, 0f);
		}
	},
	SHRUG("Shrug", 1.9f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.15f, 0.55f, 0.25f);
			p.lArm(-0.15f, -0.55f, -0.25f);
			p.elbows(1.35f, 1.35f);
			p.head(0.05f, 0f, 0.28f);
		}
	},
	DANCE("Dance", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 2f, on = onBeat(b), side = s(PI * b);
			p.drop(0.15f + 0.55f * on);
			p.body(0.05f + 0.05f * on, 0.22f * side, 0.06f * side);
			p.head(0.1f * on, -0.14f * side, -0.05f * side);
			p.rArm(-0.45f - 0.45f * side, 0.15f, 0.25f);
			p.lArm(-0.45f + 0.45f * side, -0.15f, -0.25f);
			p.elbows(1.35f + 0.3f * side, 1.35f - 0.3f * side);
			p.rLeg(-0.3f * Math.max(0f, side), 0f, 0.04f);
			p.lLeg(-0.3f * Math.max(0f, -side), 0f, -0.04f);
			p.knees(0.6f * Math.max(0f, side), 0.6f * Math.max(0f, -side));
		}
	},

	// ---- added in v1.0.21 (ids 8+) ----
	BOW("Bow", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float b = bump(t, 2.2f);
			p.body(0.85f * b, 0f, 0f);
			p.head(0.15f * b, 0f, 0f);
			p.rArm(-0.35f * b, -0.45f * b, 0f);
			p.lArm(0.45f * b, 0.2f * b, -0.1f);
			p.elbows(1.5f * b, 1.2f * b);
		}
	},
	SALUTE("Salute", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-1.35f, 0.75f, 0.25f);
			p.elbows(2.25f, Float.NaN);
			p.head(-0.1f, 0f, 0f);
		}
	},
	THUMBS_UP("Thumbs up", 1.8f, false) {
		@Override public void pose(Pose p, float t) {
			float bob = s(t * 7f) * 0.05f;
			p.rArm(-0.55f + bob, -0.1f, 0.15f);
			p.elbows(1.05f, Float.NaN);
			p.head(-0.05f, 0f, 0.08f);
		}
	},
	LAUGH("Laugh", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float k = s(t * 14f) * 0.08f, lean = bump(t, 2.4f);
			p.body(-0.18f * lean + k, 0f, 0f);
			p.head(-0.25f * lean + k, 0f, 0f);
			p.rArm(-0.3f, -0.45f, 0f);
			p.lArm(-0.3f, 0.45f, 0f);
			p.elbows(1.25f, 1.25f);
			p.drop(0.25f * lean);
		}
	},
	CRY("Cry", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			float sh = s(t * 16f) * 0.04f;
			p.rArm(-0.95f, -0.35f, 0f);
			p.lArm(-0.95f, 0.35f, 0f);
			p.elbows(1.75f, 1.75f);
			p.body(0.22f, 0f, sh);
			p.head(0.3f + sh, 0f, 0f);
			p.drop(0.35f);
		}
	},
	ANGRY("Angry", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float f = frac(t * 1.8f);
			boolean right = (((int) Math.floor(t * 1.8f)) & 1) == 0;
			float lift = key(f, 0f, 0f, 0.35f, 1f, 0.55f, 0f, 1f, 0f);
			p.rArm(0.15f, 0f, 0.35f + 0.12f * lift);
			p.lArm(0.15f, 0f, -0.35f - 0.12f * lift);
			p.elbows(0.7f, 0.7f);
			p.head(0.25f, s(t * 20f) * 0.12f, 0f);
			p.body(0.12f, 0f, 0f);
			if (right) { p.rLeg(-0.7f * lift, 0f, 0f); p.knees(1.2f * lift, 0f); }
			else { p.lLeg(-0.7f * lift, 0f, 0f); p.knees(0f, 1.2f * lift); }
			p.drop(0.25f + 0.4f * key(f, 0f, 0f, 0.55f, 0f, 0.62f, 1f, 1f, 0f));
		}
	},
	THINK("Think", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.8f, -0.45f, 0.1f);
			p.lArm(-0.35f, 0.6f, 0f);
			p.elbows(2.0f, 1.35f);
			p.head(-0.2f, 0.15f, 0.15f + s(t * 2f) * 0.05f);
			p.body(0f, 0f, 0.04f);
			p.knees(0.35f, 0f);
		}
	},
	CALL_ME("Call me", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.55f, 0.9f, 0.3f);
			p.elbows(2.5f, Float.NaN);
			p.lArm(0f, 0f, -0.1f);
			p.head(0.05f, 0f, 0.3f);
		}
	},
	FLEX("Flex", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float pump = Math.abs(s(t * 6f));
			p.rArm(-1.57f, 1.4f, 0f);
			p.lArm(-1.57f, -1.4f, 0f);
			p.elbows(1.6f + 0.35f * pump, 1.6f + 0.35f * pump);
			p.head(-0.15f, 0f, 0f);
		}
	},
	ROBOT("Robot", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// snaps to each pose fast, then holds: that's what sells it
			float b = t * 3f;
			int i = ((int) Math.floor(b)) & 3, j = (i + 3) & 3;
			float e = smooth(clamp01(frac(b) / 0.22f));
			float[] rp = {-0.2f, -1.45f, -0.2f, -1.45f}, lp = {-1.45f, -0.2f, -1.45f, -0.2f};
			float[] re = {1.57f, 0f, 1.57f, 1.57f}, le = {1.57f, 1.57f, 0f, 1.57f};
			float[] yw = {0.35f, -0.35f, 0.35f, -0.35f}, dr = {0.4f, 1.3f, 0.4f, 1.3f};
			p.rArm(lerp(rp[j], rp[i], e), 0f, 0.05f);
			p.lArm(lerp(lp[j], lp[i], e), 0f, -0.05f);
			p.elbows(lerp(re[j], re[i], e), lerp(le[j], le[i], e));
			p.body(0f, lerp(yw[j], yw[i], e), 0f);
			p.head(0f, -lerp(yw[j], yw[i], e) * 1.2f, 0f);
			p.drop(lerp(dr[j], dr[i], e) * 0.45f);
		}
	},
	WAVE_BOTH("Big wave", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float w = s(t * 10f);
			p.rArm(-1.57f, 1.3f, 0f);
			p.lArm(-1.57f, -1.3f, 0f);
			p.elbows(1.55f + 0.38f * w, 1.55f - 0.38f * w);
			p.head(0f, 0f, w * 0.06f);
		}
	},
	JUMPING_JACKS("Jumping jacks", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// two hops a cycle: out (arms up, legs wide) and back in
			float f = frac(t / 0.9f), g = frac(f * 2f);
			float k = key(f, 0f, 0f, 0.2f, 1f, 0.5f, 1f, 0.7f, 0f, 1f, 0f);
			float hop = s(PI * key(g, 0f, 0f, 0.15f, 0f, 0.85f, 1f, 1f, 1f));
			float squash = key(g, 0f, 1f, 0.15f, 0f, 0.85f, 0f, 1f, 1f);
			p.drop(-2.6f * hop + 0.7f * squash);
			p.rArm(0f, 0f, 0.15f + 2.75f * k);
			p.lArm(0f, 0f, -0.15f - 2.75f * k);
			p.elbows(0.35f * (1f - k) + 0.1f, 0.35f * (1f - k) + 0.1f);
			p.rLeg(0f, 0f, 0.04f + 0.32f * k);
			p.lLeg(0f, 0f, -0.04f - 0.32f * k);
			p.head(-0.1f * k, 0f, 0f);
		}
	},
	RUNNING_MAN("Running man", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// one knee lifts while the planted foot slides back, land, switch
			float b = t * 2.2f, f = frac(b);
			boolean right = (((int) Math.floor(b)) & 1) == 0;
			float lift = key(f, 0f, 0f, 0.45f, 1f, 1f, 0f);
			float slide = smooth(f);
			float upT = -1.25f * lift, upK = 1.8f * lift, backT = 0.5f * slide, backK = 0.3f * slide;
			if (right) { p.rLeg(upT, 0f, 0f); p.lLeg(backT, 0f, 0f); p.knees(upK, backK); }
			else { p.lLeg(upT, 0f, 0f); p.rLeg(backT, 0f, 0f); p.knees(backK, upK); }
			float arm = lift * (right ? 1f : -1f);
			p.rArm(0.7f * arm, 0f, 0.1f);
			p.lArm(-0.7f * arm, 0f, -0.1f);
			p.elbows(1.5f, 1.5f);
			p.drop(0.2f + 0.6f * (1f - lift));
			p.body(0.12f, 0.12f * arm, 0f);
			p.head(-0.05f + 0.08f * (1f - lift), -0.08f * arm, 0f);
		}
	},
	FLOSS("Floss", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// arms swing side to side, in front then behind; the hips go the other way
			float b = t * 2.6f, k = s(PI * b), q = s(TAU * b);
			p.rArm(-0.45f * q, 0f, 0.6f * k);
			p.lArm(0.45f * q, 0f, 0.6f * k);
			p.elbows(0.15f, 0.15f);
			p.body(0f, 0.12f * q, -0.08f * k);
			p.rLeg(0f, 0f, -0.12f * k);
			p.lLeg(0f, 0f, -0.12f * k);
			p.drop(0.1f + 0.3f * onBeat(b * 2f));
			p.head(0f, 0.1f * k, 0.06f * k);
		}
	},
	HEADBANG("Headbang", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 2.4f, on = onBeat(b);
			p.drop(0.3f + 0.7f * on);
			p.body(0.12f + 0.16f * on, 0f, 0f);
			p.head(0.1f + 0.55f * on, 0f, 0f);
			p.rArm(-0.3f, 0f, 2.7f);
			p.lArm(-0.3f, 0f, -2.7f);
			p.elbows(0.5f + 0.3f * on, 0.5f + 0.3f * on);
			p.rLeg(0f, 0f, 0.1f);
			p.lLeg(0f, 0f, -0.1f);
		}
	},
	SWAY("Sway", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 1.2f, side = s(PI * b);
			p.body(0f, 0.1f * side, 0.07f * side);
			p.head(0f, -0.05f * side, 0.1f * side);
			p.rArm(0f, 0f, 0.4f + 0.25f * side);
			p.lArm(0f, 0f, -0.4f + 0.25f * side);
			p.elbows(0.45f, 0.45f);
			p.knees(0.5f * Math.max(0f, side), 0.5f * Math.max(0f, -side));
			p.drop(0.15f + 0.25f * Math.abs(side));
		}
	},
	DISCO("Disco", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 2f, k = 0.5f + 0.5f * s(PI * b), on = onBeat(b);
			p.rArm(lerp(-0.3f, -2.8f, k), lerp(-0.3f, 0f, k), lerp(-0.3f, 0.5f, k));
			p.lArm(0.35f, -0.25f, -0.6f);
			p.elbows(lerp(0.9f, 0.05f, k), 1.6f);
			p.body(0f, 0.15f * (k - 0.5f), 0.14f * (k - 0.5f));
			p.head(-0.15f * k, 0.25f * (k - 0.5f), 0f);
			p.rLeg(-0.15f * (1f - k), 0f, 0.08f);
			p.knees(0.7f * (1f - k), 0f);
			p.drop(0.2f + 0.5f * on);
		}
	},
	ZOMBIE("Zombie", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 0.9f, side = s(PI * b);
			p.rArm(-1.45f + 0.06f * side, 0.05f, 0f);
			p.lArm(-1.45f - 0.06f * side, -0.05f, 0f);
			p.elbows(0.25f, 0.25f);
			p.body(0.18f, 0.06f * side, 0.06f * side);
			p.head(0.3f, 0.05f * side, 0.35f + 0.08f * side);
			p.rLeg(-0.35f * Math.max(0f, side), 0f, 0f);
			p.lLeg(-0.35f * Math.max(0f, -side), 0f, 0f);
			p.knees(0.4f * Math.max(0f, side), 0.4f * Math.max(0f, -side));
			p.drop(0.35f + 0.2f * Math.abs(side));
		}
	},
	CHICKEN("Chicken", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 2.4f, flap = Math.abs(s(TAU * b)), step = s(PI * b);
			float peck = key(frac(b), 0f, 0f, 0.2f, 1f, 0.45f, 0f, 1f, 0f);
			p.drop(1.3f + 0.35f * onBeat(b));
			p.body(0.35f, 0.1f * step, 0f);
			p.head(-0.35f + 0.8f * peck, 0f, 0f);
			p.rArm(0.3f, 0.35f, 0.35f + 0.55f * flap);
			p.lArm(0.3f, -0.35f, -0.35f - 0.55f * flap);
			p.elbows(2.4f, 2.4f);
			p.rLeg(-0.35f * Math.max(0f, step), 0f, 0.05f);
			p.lLeg(-0.35f * Math.max(0f, -step), 0f, -0.05f);
			p.knees(0.7f * Math.max(0f, step), 0.7f * Math.max(0f, -step));
		}
	},
	SWIM("Swim", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float a = t * 5f;
			p.rArm(-wrap(a), 0f, 0.1f);
			p.lArm(-wrap(a + PI), 0f, -0.1f);
			p.elbows(0.3f, 0.3f);
			p.body(0.15f, 0.12f * s(a), 0.1f * s(a));
			p.head(0f, 0.35f * s(a), 0f);
			p.rLeg(0.25f * s(a * 3f), 0f, 0f);
			p.lLeg(-0.25f * s(a * 3f), 0f, 0f);
			p.knees(0.2f, 0.2f);
		}
	},
	MEDITATE("Meditate", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// kneeling (seiza): knees on the ground, shins folded under, hands on the thighs
			float b = s(t * 1.6f) * 0.04f;
			p.noIk().drop(9f);
			p.rLeg(-1.45f, 0.08f, 0f);
			p.lLeg(-1.45f, -0.08f, 0f);
			p.knees(2.95f, 2.95f);
			p.body(-0.04f + b, 0f, 0f);
			p.rArm(-0.55f, -0.1f, 0.1f);
			p.lArm(-0.55f, 0.1f, -0.1f);
			p.elbows(0.55f, 0.55f);
			p.head(0.3f + b, 0f, 0f);
		}
	},
	SLEEP("Sleep", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// lie down on your back
			float b = s(t * 1.5f) * 0.02f;
			p.noIk().drop(10f);
			p.body(-HALF_PI + b, 0f, 0f);
			p.rLeg(-HALF_PI, 0.05f, 0.05f);
			p.lLeg(-HALF_PI, -0.05f, -0.05f);
			p.knees(0.15f, 0.35f);
			p.rArm(0f, 0f, 0.12f);
			p.lArm(-0.3f, 0f, -0.2f);
			p.elbows(0.3f, 1.4f);
			p.headAdditive = false;
			p.head(0f, 0f, 0.35f);
		}
	},
	CONDUCTOR("Conductor", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float a = t * 5f;
			p.rArm(-1.3f + 0.45f * s(a), -0.2f, 0.4f + 0.4f * c(a));
			p.lArm(-0.9f, 0.3f, -0.3f + 0.1f * s(2f * a));
			p.elbows(0.5f + 0.3f * c(a), 0.9f);
			p.head(-0.1f, 0.15f * s(a), 0f);
		}
	},
	AIR_GUITAR("Air guitar", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 2.4f, on = onBeat(b);
			p.lArm(-1.15f, 0.55f, -0.3f);
			p.rArm(-0.4f + 0.2f * s(t * 18f), -0.45f, 0.1f);
			p.elbows(1.25f + 0.25f * s(t * 18f), 0.45f);
			p.body(-0.12f, 0.15f, 0f);
			p.head(0.1f + 0.3f * on, 0f, 0.15f);
			p.rLeg(-0.15f, 0f, 0.14f);
			p.lLeg(0.1f, 0f, -0.14f);
			p.drop(0.6f + 0.4f * on);
		}
	},
	DRUMS("Drums", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float a = s(t * 14f), on = onBeat(t * 2.4f);
			p.rArm(-0.55f - 0.3f * a, -0.15f, 0f);
			p.lArm(-0.55f + 0.3f * a, 0.15f, 0f);
			p.elbows(1.0f + 0.45f * a, 1.0f - 0.45f * a);
			p.body(0.1f, 0f, 0f);
			p.head(0.1f + 0.2f * on, 0f, 0f);
			p.drop(0.2f + 0.45f * on);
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
			p.rArm(lerp(-0.75f, -1.55f, jr), lerp(-0.4f, -0.05f, jr), 0f);
			p.lArm(lerp(-0.75f, -1.55f, jl), lerp(0.4f, 0.05f, jl), 0f);
			p.elbows(lerp(2.0f, 0.1f, jr), lerp(2.0f, 0.1f, jl));
			p.body(0.1f, 0.3f * k, 0f);
			p.head(0.15f, -0.15f * k, 0f);
			p.rLeg(0.3f, 0f, 0.08f);
			p.lLeg(-0.3f, 0f, -0.08f);
			p.drop(0.7f + 0.3f * Math.abs(s(t * 5f)));
		}
	},
	KARATE("Karate chop", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float k = clamp01((t - 0.45f) / 0.15f);
			p.rArm(lerp(-2.8f, -1.2f, k), -0.2f, 0f);
			p.lArm(-0.8f, 0.3f, 0f);
			p.elbows(lerp(1.4f, 0.15f, k), 1.6f);
			p.body(0.1f * k, -0.25f + 0.5f * k, 0f);
			p.head(0.1f + 0.1f * k, 0.2f - 0.4f * k, 0f);
			p.rLeg(-0.35f, 0f, 0.1f);
			p.lLeg(0.25f, 0f, -0.1f);
			p.drop(0.8f + 0.4f * k);
		}
	},
	T_POSE("T-pose", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(0f, 0f, HALF_PI);
			p.lArm(0f, 0f, -HALF_PI);
			p.elbows(0f, 0f);
			p.rLeg(0f, 0f, 0f);
			p.lLeg(0f, 0f, 0f);
		}
	},
	GRIDDY("Griddy", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// heel taps: knee comes up, heel kicks out in front, switch legs; arms pump low and behind
			float b = t * 2.4f, f = frac(b), sw = s(PI * b);
			boolean right = (((int) Math.floor(b)) & 1) == 0;
			float thigh = key(f, 0f, 0f, 0.3f, -1.15f, 0.55f, -0.6f, 1f, 0f);
			float knee = key(f, 0f, 0.15f, 0.3f, 1.6f, 0.55f, 0f, 1f, 0.15f);
			if (right) { p.rLeg(thigh, 0f, 0.03f); p.lLeg(0.08f, 0f, -0.03f); p.knees(knee, 0.2f); }
			else { p.lLeg(thigh, 0f, -0.03f); p.rLeg(0.08f, 0f, 0.03f); p.knees(0.2f, knee); }
			p.drop(0.45f + 0.35f * onBeat(b));
			p.body(0.24f, 0.14f * sw, 0f);
			p.head(-0.05f + 0.08f * onBeat(b), -0.1f * sw, 0f);
			p.rArm(0.45f + 0.5f * sw, 0.1f, 0.12f);
			p.lArm(0.45f - 0.5f * sw, -0.1f, -0.12f);
			p.elbows(1.25f - 0.35f * sw, 1.25f + 0.35f * sw);
		}
	},
	WIGGLE("Wiggle", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			float b = t * 2.4f, k = s(PI * b);
			p.rArm(-0.7f * k, 0f, 0.25f);
			p.lArm(0.7f * k, 0f, -0.25f);
			p.elbows(0.8f + 0.4f * k, 0.8f - 0.4f * k);
			p.body(0f, 0.25f * k, 0.05f * k);
			p.head(0.05f * onBeat(b), -0.1f * k, 0f);
			p.knees(0.6f * Math.max(0f, k), 0.6f * Math.max(0f, -k));
			p.drop(0.2f + 0.45f * onBeat(b));
		}
	},
	BLOW_KISS("Blow a kiss", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			float k = smooth(clamp01((t - 0.7f) / 0.3f));
			p.rArm(lerp(-0.95f, -1.7f, k), lerp(-0.4f, 0.15f, k), lerp(0f, 0.4f, k));
			p.elbows(lerp(2.0f, 0.2f, k), Float.NaN);
			p.head(-0.1f, 0f, 0.1f);
		}
	},
	HEART("Heart", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.75f, -0.5f, 0f);
			p.lArm(-0.75f, 0.5f, 0f);
			p.elbows(1.45f, 1.45f);
			p.head(0.05f, 0f, 0.12f * s(t * 3f));
		}
	},
	BECKON("Come here", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			float curl = Math.abs(s(t * 7f));
			p.rArm(-1.1f, 0.1f, 0f);
			p.elbows(0.4f + 1.0f * curl, Float.NaN);
			p.head(0.05f, 0f, 0.15f);
		}
	},
	NO("No", 1.8f, false) {
		@Override public void pose(Pose p, float t) {
			float w = s(t * 12f);
			p.head(0f, w * 0.45f, 0f);
			p.rArm(-0.75f, -0.2f, 0.1f + 0.2f * w);
			p.elbows(1.5f, Float.NaN);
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
			p.elbows(0.05f, 0.05f);
			p.body(-0.1f * u, 0f, 0.14f * lean);
			p.head(-0.3f * u, 0f, 0.1f * lean);
			p.drop(-0.6f * u * (1f - Math.abs(lean)));
		}
	},
	YAWN("Yawn", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			float u = bump(t, 2.2f);
			p.rArm(-0.9f * u, -0.45f * u, 0f);
			p.lArm(0f, 0f, -1.2f * u);
			p.elbows(1.85f * u, 0.2f);
			p.head(-0.4f * u, 0f, 0f);
		}
	},
	HERO("Hero", 2.4f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(0.35f, 0.15f, 0.65f);
			p.lArm(0.35f, -0.15f, -0.65f);
			p.elbows(1.55f, 1.55f);
			p.body(-0.08f, 0f, 0f);
			p.head(-0.2f, 0f, 0f);
			p.rLeg(0f, 0f, 0.18f);
			p.lLeg(0f, 0f, -0.18f);
			p.drop(0.15f);
		}
	},
	PEACE("Peace", 2.0f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-1.15f, 0.55f, 0.3f);
			p.elbows(1.7f, Float.NaN);
			p.lArm(0f, 0f, -0.15f);
			p.head(0f, 0.2f, 0.2f);
		}
	},
	SHUSH("Shush", 2.2f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.8f, -0.4f, 0f);
			p.elbows(2.05f, Float.NaN);
			p.head(0.1f, 0f, 0f);
		}
	},
	PRAY("Pray", 2.6f, false) {
		@Override public void pose(Pose p, float t) {
			p.rArm(-0.65f, -0.5f, 0f);
			p.lArm(-0.65f, 0.5f, 0f);
			p.elbows(1.55f, 1.55f);
			p.head(0.35f + 0.03f * s(t * 2f), 0f, 0f);
		}
	},
	TWERK("Twerk", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// bent over, hands on the knees, hips bouncing fast with a little side-to-side
			float k = smooth(clamp01(t / 0.35f));
			float b = t * 4.4f, pop = Math.abs(s(PI * b)), side = s(PI * b * 0.5f);
			p.drop(k * (2.9f + 0.85f * pop));
			p.body(k * (0.88f - 0.1f * pop), 0.06f * side * k, 0.05f * side * k);
			p.head(-0.72f * k + 0.05f * pop, 0f, -0.04f * side);
			// arms hang to the knees from the leaning torso
			p.rArm(-0.6f * k, 0.12f, 0.1f);
			p.lArm(-0.6f * k, -0.12f, -0.1f);
			p.elbows(0.35f * k, 0.35f * k);
		}
	},
	ORANGE_SWING("Orange swing", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// hop from foot to foot; the free leg kicks out bent while both arms scoop across to that side
			float b = t * 2.2f, side = s(PI * b), beat = onBeat(b);
			float r = Math.max(0f, side), l = Math.max(0f, -side);
			// arms swing together in an arc: low across the body, up and out to the side
			p.rArm(-0.35f - 0.55f * Math.abs(side), 0.45f * l, 0.2f + 1.25f * r);
			p.lArm(-0.35f - 0.55f * Math.abs(side), -0.45f * r, -0.2f - 1.25f * l);
			p.elbows(0.35f + 0.5f * l, 0.35f + 0.5f * r);
			// the leg on the other side lifts, knee out
			p.lLeg(-0.55f * r, 0f, -0.45f * r);
			p.rLeg(-0.55f * l, 0f, 0.45f * l);
			p.knees(0.25f + 1.15f * l, 0.25f + 1.15f * r);
			p.drop(0.9f * beat - 0.55f * (1f - beat));
			p.body(0.04f, 0.22f * side, -0.08f * side);
			p.head(0.06f * beat, -0.15f * side, 0.06f * side);
		}
	},
	BOUNCE("Bounce", 1.0f, true) {
		@Override public void pose(Pose p, float t) {
			// knees bounce on every beat, arms pump up in front one after the other, small steps
			float b = t * 2.4f, beat = onBeat(b), sw = s(PI * b);
			float r = Math.max(0f, sw), l = Math.max(0f, -sw);
			p.drop(0.35f + 1.05f * beat);
			p.rArm(-0.35f - 1.05f * r, -0.15f, 0.12f);
			p.lArm(-0.35f - 1.05f * l, 0.15f, -0.12f);
			p.elbows(1.45f - 0.5f * r, 1.45f - 0.5f * l);
			p.body(-0.06f + 0.06f * beat, 0.13f * sw, 0.03f * sw);
			p.head(0.1f * beat - 0.04f, -0.1f * sw, -0.04f * sw);
			p.rLeg(-0.18f * r, 0f, 0.04f);
			p.lLeg(-0.18f * l, 0f, -0.04f);
			p.knees(0.45f * r, 0.45f * l);
		}
	};

	static final float PI = (float) Math.PI, HALF_PI = PI / 2f, TAU = PI * 2f;
	/** 1 on every whole beat, 0 halfway between: use it to dip on the beat. */
	static float onBeat(float b) { return 0.5f + 0.5f * (float) Math.cos(TAU * b); }
	static float frac(float x) { return x - (float) Math.floor(x); }
	/** Smooth keyframes: key(f, t0, v0, t1, v1, ...) with times rising from 0 to 1. */
	static float key(float f, float... tv) {
		if (f <= tv[0]) return tv[1];
		for (int i = 2; i < tv.length; i += 2) {
			if (f <= tv[i]) return lerp(tv[i - 1], tv[i + 1], smooth((f - tv[i - 2]) / (tv[i] - tv[i - 2])));
		}
		return tv[tv.length - 1];
	}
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

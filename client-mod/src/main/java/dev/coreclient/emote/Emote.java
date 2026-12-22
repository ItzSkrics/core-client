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
	};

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

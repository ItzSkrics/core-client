package dev.coreclient.emote;

/**
 * Target rotations (radians) for each body part at one moment of an emote.
 * NaN means "leave what vanilla computed". Model space: pitch < 0 swings a limb forward,
 * right arm roll > 0 raises it out to the side (left arm uses the negative), head pitch > 0 looks down.
 */
public final class Pose {
	public float headPitch = Float.NaN, headYaw = Float.NaN, headRoll = Float.NaN;
	public float bodyPitch = Float.NaN, bodyYaw = Float.NaN, bodyRoll = Float.NaN;
	public float rArmPitch = Float.NaN, rArmYaw = Float.NaN, rArmRoll = Float.NaN;
	public float lArmPitch = Float.NaN, lArmYaw = Float.NaN, lArmRoll = Float.NaN;
	public float rLegPitch = Float.NaN, rLegYaw = Float.NaN, rLegRoll = Float.NaN;
	public float lLegPitch = Float.NaN, lLegYaw = Float.NaN, lLegRoll = Float.NaN;

	/** Knee bends (radians, shin swings back). NaN = 0. Added on top of the automatic bend from {@link #drop}. */
	public float rKnee = Float.NaN, lKnee = Float.NaN;
	/**
	 * How far the hips sink (model pixels, + = lower). The legs bend by themselves to keep the feet on the
	 * ground, unless {@link #ik} is off. Negative lifts the whole player off the ground (a jump).
	 */
	public float drop = 0f;
	public boolean ik = true;

	/** Elbow bends (radians, forearm swings toward the front of the arm). NaN = a relaxed default. */
	public float rElbow = Float.NaN, lElbow = Float.NaN;

	/** Head angles are added on top of where the player is looking instead of replacing it. */
	public boolean headAdditive = true;

	public Pose rArm(float pitch, float yaw, float roll) { rArmPitch = pitch; rArmYaw = yaw; rArmRoll = roll; return this; }
	public Pose lArm(float pitch, float yaw, float roll) { lArmPitch = pitch; lArmYaw = yaw; lArmRoll = roll; return this; }
	public Pose rLeg(float pitch, float yaw, float roll) { rLegPitch = pitch; rLegYaw = yaw; rLegRoll = roll; return this; }
	public Pose lLeg(float pitch, float yaw, float roll) { lLegPitch = pitch; lLegYaw = yaw; lLegRoll = roll; return this; }
	public Pose head(float pitch, float yaw, float roll) { headPitch = pitch; headYaw = yaw; headRoll = roll; return this; }
	public Pose knees(float right, float left) { rKnee = right; lKnee = left; return this; }
	public Pose drop(float px) { drop = px; return this; }
	public Pose noIk() { ik = false; return this; }
	public Pose elbows(float right, float left) { rElbow = right; lElbow = left; return this; }
	/** Torso angles. The torso turns about the hips and carries the head and arms with it. Pitch > 0 leans forward. */
	public Pose body(float pitch, float yaw, float roll) { bodyPitch = pitch; bodyYaw = yaw; bodyRoll = roll; return this; }
}

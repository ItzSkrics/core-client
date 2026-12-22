package dev.coreclient.emote;

import dev.coreclient.CoreClient;
import dev.coreclient.screen.EmoteWheelScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Plays emotes: who is emoting, blending poses onto the player model, camera and networking. */
public final class Emotes {
	private Emotes() {}

	private static final class Playing {
		final Emote emote;
		final long start;
		long stopAt = -1;

		Playing(Emote emote, long start) {
			this.emote = emote;
			this.start = start;
		}
	}

	private static final float FADE_IN = 0.18f, FADE_OUT = 0.22f;
	/** entity id -> emote being played. Read on the render thread, written on the client thread. */
	private static final Map<Integer, Playing> ACTIVE = new ConcurrentHashMap<>();
	private static final Pose POSE = new Pose();

	private static Perspective savedPerspective;
	private static boolean wheelKeyWasDown;
	private static boolean warnedLocalOnly;

	public static void init() {
		ArmFeature.register();
		PayloadTypeRegistry.playC2S().register(EmotePayloads.Send.ID, EmotePayloads.Send.CODEC);
		PayloadTypeRegistry.playS2C().register(EmotePayloads.Play.ID, EmotePayloads.Play.CODEC);
		ClientPlayNetworking.registerGlobalReceiver(EmotePayloads.Play.ID, (payload, context) ->
				context.client().execute(() -> {
					MinecraftClient c = context.client();
					if (c.player != null && payload.entityId() == c.player.getId()) return; // we already play our own
					Emote e = Emote.byId(payload.emote());
					if (e == null) stop(payload.entityId());
					else ACTIVE.put(payload.entityId(), new Playing(e, System.nanoTime()));
				}));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ACTIVE.clear();
			warnedLocalOnly = false;
		});
	}

	// ---------- local player ----------

	public static void play(Emote emote) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || emote == null) return;
		ACTIVE.put(client.player.getId(), new Playing(emote, System.nanoTime()));

		if (CoreClient.CONFIG.emoteCamera && savedPerspective == null) {
			savedPerspective = client.options.getPerspective();
			if (savedPerspective.isFirstPerson()) client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
		}
		send(client, emote.ordinal());
	}

	public static void stopLocal() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null) return;
		Playing p = ACTIVE.get(client.player.getId());
		if (p != null && p.stopAt < 0) {
			p.stopAt = System.nanoTime();
			send(client, -1);
		}
	}

	private static void stop(int entityId) {
		Playing p = ACTIVE.get(entityId);
		if (p != null && p.stopAt < 0) p.stopAt = System.nanoTime();
	}

	public static boolean isPlayingLocal() {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player != null && ACTIVE.containsKey(client.player.getId());
	}

	private static void send(MinecraftClient client, int id) {
		if (ClientPlayNetworking.canSend(EmotePayloads.Send.ID)) {
			ClientPlayNetworking.send(new EmotePayloads.Send(id));
		} else if (id >= 0 && !warnedLocalOnly && client.getCurrentServerEntry() != null) {
			warnedLocalOnly = true;
			client.inGameHud.setOverlayMessage(Text.literal("Emotes are only visible to you on this server"), false);
		}
	}

	/** Called every client tick: the wheel key, stopping on movement, camera restore. */
	public static void tick(MinecraftClient client) {
		var cfg = CoreClient.CONFIG;
		long h = client.getWindow().getHandle();

		boolean keyDown = dev.coreclient.feature.Keys.isDown(dev.coreclient.feature.Keys.EMOTES);
		if (cfg.emotes && keyDown && !wheelKeyWasDown && client.currentScreen == null && client.player != null) {
			client.setScreen(new EmoteWheelScreen());
		}
		wheelKeyWasDown = keyDown;

		if (client.player != null && client.currentScreen == null && isPlayingLocal() && cfg.emoteStopOnMove) {
			GameOptions o = client.options;
			if (o.forwardKey.isPressed() || o.backKey.isPressed() || o.leftKey.isPressed() || o.rightKey.isPressed()
					|| o.jumpKey.isPressed() || o.attackKey.isPressed() || o.useKey.isPressed()) {
				stopLocal();
			}
		}

		// forget finished emotes and give the camera back
		long now = System.nanoTime();
		ACTIVE.entrySet().removeIf(e -> finished(e.getValue(), now));
		if (savedPerspective != null && !isPlayingLocal()) {
			if (client.options.getPerspective() == Perspective.THIRD_PERSON_FRONT) client.options.setPerspective(savedPerspective);
			savedPerspective = null;
		}
	}

	private static boolean finished(Playing p, long now) {
		float t = (now - p.start) / 1e9f;
		if (p.stopAt >= 0) return (now - p.stopAt) / 1e9f > FADE_OUT;
		return !p.emote.loop && t > p.emote.duration;
	}

	// ---------- rendering ----------

	/** How much of the emote is showing right now (0..1, smoothed), or 0 when it isn't playing. */
	private static float weight(Playing p, long now) {
		float t = (now - p.start) / 1e9f;
		float w = Math.min(1f, t / FADE_IN);
		if (!p.emote.loop) w = Math.min(w, (p.emote.duration - t) / FADE_OUT);
		if (p.stopAt >= 0) w = Math.min(w, 1f - (now - p.stopAt) / 1e9f / FADE_OUT);
		if (w <= 0f) return 0f;
		return w * w * (3f - 2f * w); // smoothstep
	}

	/** Relaxed bend used when an emote doesn't say how its elbows should look. */
	private static final float RELAXED = 0.22f;
	private static final float LEG = 12f; // leg length in model pixels (thigh 6 + shin 6)

	/** Everything worked out from one emote frame, shared by the model mixin and the bendy limbs. */
	public static final class Rig {
		public float w, drop, legAdd, elbowR, elbowL, kneeR, kneeL;
	}

	private static final Rig RIG = new Rig();
	private static final Quaternionf Q_TORSO = new Quaternionf(), Q_PART = new Quaternionf();
	private static final Vector3f V = new Vector3f();

	/** Pose for this player right now, or false when it isn't emoting. Fills POSE and the rig. */
	private static boolean evaluate(int entityId, Rig r) {
		Playing p = ACTIVE.get(entityId);
		if (p == null) return false;
		long now = System.nanoTime();
		float w = weight(p, now);
		if (w <= 0f) return false;
		Pose pose = POSE;
		reset(pose);
		p.emote.pose(pose, (now - p.start) / 1e9f);
		r.w = w;
		r.drop = pose.drop * w;
		// keep the feet planted: thigh forward by a, shin back by 2a => hips drop by LEG * (1 - cos a)
		float a = 0f;
		if (pose.ik && r.drop > 0f) a = (float) Math.acos(Math.max(-1f, 1f - r.drop / LEG));
		r.legAdd = -a;
		r.kneeR = w * nz(pose.rKnee) + 2f * a;
		r.kneeL = w * nz(pose.lKnee) + 2f * a;
		r.elbowR = w * (Float.isNaN(pose.rElbow) ? RELAXED : pose.rElbow);
		r.elbowL = w * (Float.isNaN(pose.lElbow) ? RELAXED : pose.lElbow);
		return true;
	}

	private static float nz(float f) {
		return Float.isNaN(f) ? 0f : f;
	}

	/** Swimming, flying, riding or sneaking players keep their vanilla legs and torso. */
	public static boolean grounded(BipedEntityRenderState s) {
		return !s.isInSneakingPose && !s.hasVehicle && !s.isSwimming && !s.isGliding;
	}

	/** Joint bends for the bendy limb renderer, or false when the player isn't emoting. */
	public static boolean limbs(int entityId, Rig out) {
		return evaluate(entityId, out);
	}

	/** Called from the model mixin after vanilla posed the player. */
	public static void apply(BipedEntityModel<?> model, int entityId, boolean grounded) {
		Rig r = RIG;
		if (!evaluate(entityId, r)) return;
		Pose pose = POSE;
		float w = r.w;

		if (pose.headAdditive) {
			add(model.head, pose.headPitch, pose.headYaw, pose.headRoll, w);
		} else {
			blend(model.head, pose.headPitch, pose.headYaw, pose.headRoll, w);
		}
		blend(model.body, pose.bodyPitch, pose.bodyYaw, pose.bodyRoll, w);
		blend(model.rightArm, pose.rArmPitch, pose.rArmYaw, pose.rArmRoll, w);
		blend(model.leftArm, pose.lArmPitch, pose.lArmYaw, pose.lArmRoll, w);
		blend(model.rightLeg, pose.rLegPitch, pose.rLegYaw, pose.rLegRoll, w);
		blend(model.leftLeg, pose.lLegPitch, pose.lLegYaw, pose.lLegRoll, w);

		boolean bendy = model instanceof PlayerEntityModel && CoreClient.CONFIG.emoteBendArms;
		if (grounded) {
			model.rightLeg.pitch += r.legAdd;
			model.leftLeg.pitch += r.legAdd;
			torso(model, r.drop);
		}

		// the bendy limbs (ArmFeature) are drawn instead of the stiff vanilla ones
		if (bendy) {
			model.rightArm.visible = false;
			model.leftArm.visible = false;
			if (grounded) {
				model.rightLeg.visible = false;
				model.leftLeg.visible = false;
			}
		}
	}

	/**
	 * Turn the torso about the hips (not the neck, like vanilla), lower everything by the hip drop, and
	 * carry the head and arms along so they stay attached to the shoulders whichever way the torso goes.
	 */
	private static void torso(BipedEntityModel<?> m, float drop) {
		ModelPart body = m.body;
		if (body.pitch == 0f && body.yaw == 0f && body.roll == 0f && drop == 0f) return;
		Quaternionf qt = Q_TORSO.rotationZYX(body.roll, body.yaw, body.pitch);
		float hipY = 12f + drop;
		attach(body, qt, hipY, false);
		attach(m.head, qt, hipY, true);
		attach(m.rightArm, qt, hipY, true);
		attach(m.leftArm, qt, hipY, true);
		m.rightLeg.originY += drop;
		m.leftLeg.originY += drop;
	}

	/** Move a part's pivot with the torso; optionally turn the part with it too. */
	private static void attach(ModelPart part, Quaternionf qt, float hipY, boolean rotate) {
		Vector3f v = V.set(part.originX, part.originY - 12f, part.originZ);
		qt.transform(v);
		part.originX = v.x;
		part.originY = hipY + v.y;
		part.originZ = v.z;
		if (rotate) {
			Quaternionf q = Q_PART.set(qt).mul(new Quaternionf().rotationZYX(part.roll, part.yaw, part.pitch));
			q.getEulerAnglesZYX(V);
			part.pitch = V.x;
			part.yaw = V.y;
			part.roll = V.z;
		}
	}

	private static void blend(ModelPart part, float pitch, float yaw, float roll, float w) {
		if (!Float.isNaN(pitch)) part.pitch += (pitch - part.pitch) * w;
		if (!Float.isNaN(yaw)) part.yaw += (yaw - part.yaw) * w;
		if (!Float.isNaN(roll)) part.roll += (roll - part.roll) * w;
	}

	private static void add(ModelPart part, float pitch, float yaw, float roll, float w) {
		if (!Float.isNaN(pitch)) part.pitch += pitch * w;
		if (!Float.isNaN(yaw)) part.yaw += yaw * w;
		if (!Float.isNaN(roll)) part.roll += roll * w;
	}

	private static void reset(Pose p) {
		p.headPitch = p.headYaw = p.headRoll = Float.NaN;
		p.bodyPitch = p.bodyYaw = p.bodyRoll = Float.NaN;
		p.rArmPitch = p.rArmYaw = p.rArmRoll = Float.NaN;
		p.lArmPitch = p.lArmYaw = p.lArmRoll = Float.NaN;
		p.rLegPitch = p.rLegYaw = p.rLegRoll = Float.NaN;
		p.lLegPitch = p.lLegYaw = p.lLegRoll = Float.NaN;
		p.rElbow = p.lElbow = Float.NaN;
		p.rKnee = p.lKnee = Float.NaN;
		p.drop = 0f;
		p.ik = true;
		p.headAdditive = true;
	}
}

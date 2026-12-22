package dev.coreclient.feature;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.lang.ref.WeakReference;

/** Reach, combo and target tracking for the PvP HUD modules. Everything here is client-side only. */
public final class Combat {
	private Combat() {}

	private static final long REACH_SHOW_MS = 3000, COMBO_RESET_MS = 3000, TARGET_SHOW_MS = 4000;

	private static double reach = -1;
	private static long reachAt;
	private static int combo;
	private static long comboAt;
	private static WeakReference<LivingEntity> target = new WeakReference<>(null);
	private static long targetAt;
	private static int lastHurtTime;

	public static void init() {
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClient()) onHit(player, entity);
			return ActionResult.PASS;
		});
	}

	private static void onHit(PlayerEntity p, Entity e) {
		long now = System.currentTimeMillis();
		// reach = eyes to the nearest point of the target's hitbox, like the server measures it
		Vec3d eye = p.getEyePos();
		Box b = e.getBoundingBox();
		double x = Math.max(b.minX, Math.min(eye.x, b.maxX));
		double y = Math.max(b.minY, Math.min(eye.y, b.maxY));
		double z = Math.max(b.minZ, Math.min(eye.z, b.maxZ));
		reach = eye.distanceTo(new Vec3d(x, y, z));
		reachAt = now;
		combo = now - comboAt < COMBO_RESET_MS ? combo + 1 : 1;
		comboAt = now;
		if (e instanceof LivingEntity le) {
			target = new WeakReference<>(le);
			targetAt = now;
		}
	}

	public static void tick(MinecraftClient c) {
		if (c.player == null) {
			combo = 0;
			return;
		}
		// getting hit breaks your combo
		int hurt = c.player.hurtTime;
		if (hurt > lastHurtTime) combo = 0;
		lastHurtTime = hurt;
		if (System.currentTimeMillis() - comboAt > COMBO_RESET_MS) combo = 0;
	}

	public static String reachText() {
		if (reach < 0 || System.currentTimeMillis() - reachAt > REACH_SHOW_MS) return "-";
		return String.format("%.2f", reach);
	}

	public static int combo() {
		return combo;
	}

	/** The last thing you hit, while it's alive and recent. */
	public static LivingEntity target() {
		LivingEntity t = target.get();
		if (t == null || !t.isAlive() || System.currentTimeMillis() - targetAt > TARGET_SHOW_MS) return null;
		return t;
	}
}

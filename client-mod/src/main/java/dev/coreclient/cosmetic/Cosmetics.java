package dev.coreclient.cosmetic;

import dev.coreclient.CoreClient;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Registers the cosmetics renderer and spawns trail particles. */
public final class Cosmetics {
	private Cosmetics() {}

	private static int tick;

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void init() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer) {
				helper.register((FeatureRenderer) new CosmeticsFeature((FeatureRendererContext) renderer));
			}
		});
	}

	public static Cosmetic equipped(Cosmetic.Slot slot) {
		var c = CoreClient.CONFIG;
		return Cosmetic.byName(switch (slot) {
			case HEAD -> c.cosHead;
			case BACK -> c.cosBack;
			case AURA -> c.cosAura;
			case TRAIL -> c.cosTrail;
		});
	}

	/** Click a slot card: None -> first -> second -> ... -> None. */
	public static void cycle(Cosmetic.Slot slot) {
		List<Cosmetic> options = Cosmetic.inSlot(slot);
		Cosmetic cur = equipped(slot);
		int i = cur == null ? -1 : options.indexOf(cur);
		Cosmetic next = i + 1 < options.size() ? options.get(i + 1) : null;
		String name = next == null ? "" : next.name();
		var c = CoreClient.CONFIG;
		switch (slot) {
			case HEAD -> c.cosHead = name;
			case BACK -> c.cosBack = name;
			case AURA -> c.cosAura = name;
			case TRAIL -> c.cosTrail = name;
		}
		c.save();
	}

	/** Trail particles at your feet while you move: at most one every other tick. */
	public static void tick(MinecraftClient client) {
		Cosmetic trail = equipped(Cosmetic.Slot.TRAIL);
		ClientPlayerEntity p = client.player;
		if (trail == null || p == null || client.world == null || client.isPaused() || p.isInvisible()) return;
		if ((++tick & 1) != 0) return;
		Vec3d v = p.getVelocity();
		if (v.x * v.x + v.z * v.z < 0.0009) return;

		var r = p.getRandom();
		double x = p.getX() + (r.nextDouble() - 0.5) * 0.5, y = p.getY() + 0.05, z = p.getZ() + (r.nextDouble() - 0.5) * 0.5;
		if (trail == Cosmetic.SPARKLE) {
			int color = (tick & 2) == 0 ? Palette.accent() : Palette.primary();
			client.particleManager.addParticle(new DustParticleEffect(color & 0xFFFFFF, 0.7f), x, y + 0.1, z, 0, 0.02, 0);
		} else if (trail == Cosmetic.EMBERS) {
			int color = r.nextInt(3) == 0 ? Palette.secondary() : Palette.accent();
			client.particleManager.addParticle(new DustParticleEffect(color & 0xFFFFFF, 0.9f), x, y, z, 0, 0.08, 0);
		}
	}
}

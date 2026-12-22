package dev.coreclient.cosmetic;

import dev.coreclient.CoreClient;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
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

	/** While the wardrobe is open, hovering a card previews it here (slot -> cosmetic, or NONE). */
	private static final java.util.EnumMap<Cosmetic.Slot, Cosmetic> PREVIEW = new java.util.EnumMap<>(Cosmetic.Slot.class);
	private static final java.util.EnumSet<Cosmetic.Slot> PREVIEW_NONE = java.util.EnumSet.noneOf(Cosmetic.Slot.class);

	public static void preview(Cosmetic.Slot slot, Cosmetic c) {
		PREVIEW.remove(slot);
		PREVIEW_NONE.remove(slot);
		if (c == null) PREVIEW_NONE.add(slot); else PREVIEW.put(slot, c);
	}

	public static void clearPreview() {
		PREVIEW.clear();
		PREVIEW_NONE.clear();
	}

	/** What to draw right now: a wardrobe preview if one is active, else what's equipped. */
	public static Cosmetic shown(Cosmetic.Slot slot) {
		if (PREVIEW_NONE.contains(slot)) return null;
		Cosmetic p = PREVIEW.get(slot);
		return p != null ? p : equipped(slot);
	}

	/** Equip c in its slot, or take it off if it's already on. */
	public static void toggle(Cosmetic c) {
		set(c.slot, equipped(c.slot) == c ? null : c);
	}

	public static void set(Cosmetic.Slot slot, Cosmetic c) {
		String name = c == null ? "" : c.name();
		var cfg = CoreClient.CONFIG;
		switch (slot) {
			case HEAD -> cfg.cosHead = name;
			case BACK -> cfg.cosBack = name;
			case AURA -> cfg.cosAura = name;
			case TRAIL -> cfg.cosTrail = name;
		}
		cfg.save();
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
		} else if (trail == Cosmetic.FLAMES) {
			client.particleManager.addParticle(ParticleTypes.FLAME, x, y + 0.05, z, 0, 0.01, 0);
		} else if (trail == Cosmetic.SOUL_FIRE) {
			client.particleManager.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.05, z, 0, 0.01, 0);
		} else if (trail == Cosmetic.HEARTS) {
			if (tick % 8 == 0) client.particleManager.addParticle(ParticleTypes.HEART, x, y + 0.4, z, 0, 0.05, 0);
		} else if (trail == Cosmetic.NOTES) {
			if (tick % 4 == 0) client.particleManager.addParticle(ParticleTypes.NOTE, x, y + 0.3, z, r.nextInt(25) / 24.0, 0, 0);
		} else if (trail == Cosmetic.SNOW) {
			client.particleManager.addParticle(ParticleTypes.SNOWFLAKE, x, y + 0.3, z, 0, 0.02, 0);
		} else if (trail == Cosmetic.RUNES) {
			client.particleManager.addParticle(ParticleTypes.ENCHANT, x, y + 1.0, z, (r.nextDouble() - 0.5) * 0.6, -0.6, (r.nextDouble() - 0.5) * 0.6);
		}
	}
}

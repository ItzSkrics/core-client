package dev.coreclient.cosmetic;

import dev.coreclient.CoreClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Draws the equipped cosmetics on your own player. Cheap by design: it bails out before doing
 * anything for every other player, when nothing is equipped, or when you're invisible, and each
 * cosmetic is a few dozen coloured quads with no textures to load.
 */
public class CosmeticsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	private static final Identifier WHITE = Identifier.of("core-client", "textures/cosmetic/white.png");
	private static final int FULL_BRIGHT = 0xF000F0;
	private static RenderLayer solid, glow;

	public CosmeticsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
	}

	private static RenderLayer solid() {
		if (solid == null) solid = RenderLayers.entityTranslucent(WHITE);
		return solid;
	}

	private static RenderLayer glow() {
		if (glow == null) glow = RenderLayers.entityTranslucentEmissive(WHITE);
		return glow;
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || state.id != client.player.getId() || state.invisible) return;
		Cosmetic head = Cosmetics.shown(Cosmetic.Slot.HEAD), back = Cosmetics.shown(Cosmetic.Slot.BACK), aura = Cosmetics.shown(Cosmetic.Slot.AURA);
		if (head == null && back == null && aura == null) return;

		float t = state.age / 20f;
		PlayerEntityModel model = getContextModel();

		if (head != null) {
			matrices.push();
			model.head.applyTransform(matrices);
			matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
			if (head.mesh != null) drawMesh(matrices, queue, light, head.mesh);
			else switch (head) {
				case HALO -> halo(matrices, queue, t);
				case CROWN -> draw(matrices, queue, light, false, Pieces::crown);
				case HORNS -> draw(matrices, queue, light, false, Pieces::horns);
				case EARS -> draw(matrices, queue, light, false, Pieces::ears);
				case HEADBAND -> draw(matrices, queue, light, false, () -> Pieces.headband(t));
				default -> {}
			}
			matrices.pop();
		}

		if (back != null) {
			matrices.push();
			model.body.applyTransform(matrices);
			matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
			if (back.mesh != null) drawMesh(matrices, queue, light, back.mesh);
			else switch (back) {
				case WINGS -> wings(matrices, queue, light, t, state.limbSwingAmplitude);
				case CAPE -> cape(matrices, queue, light, t, state.limbSwingAmplitude, state.sneaking);
				case BACKPACK -> draw(matrices, queue, light, false, Pieces::backpack);
				default -> {}
			}
			matrices.pop();
		}

		if (aura == Cosmetic.ORBIT) orbit(matrices, queue, t);
	}

	private static void drawMesh(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, String id) {
		MeshModel model = MeshModel.get(id);
		if (model == null) return;
		queue.submitCustom(matrices, model.layer, (entry, consumer) -> model.emit(entry, consumer, light));
	}

	/** Submit one batch of geometry with the current matrix. */
	private static void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, boolean emissive, Runnable geometry) {
		int l = emissive ? FULL_BRIGHT : light;
		queue.submitCustom(matrices, emissive ? glow() : solid(), (entry, consumer) -> {
			Geo.begin(entry, consumer, l);
			geometry.run();
		});
	}

	private static void halo(MatrixStack m, OrderedRenderCommandQueue q, float t) {
		m.push();
		m.translate(0f, -11.5f + (float) Math.sin(t * 2.2f) * 0.45f, 0f);
		m.multiply(RotationAxis.POSITIVE_Y.rotation(t * 0.8f));
		draw(m, q, FULL_BRIGHT, true, Pieces::halo);
		m.pop();
	}

	private static void wings(MatrixStack m, OrderedRenderCommandQueue q, int light, float t, float moving) {
		float flap = 0.22f * (float) Math.sin(t * (3f + moving * 5f)) + 0.15f * Math.min(1f, moving);
		for (int side = -1; side <= 1; side += 2) {
			m.push();
			m.translate(side * 1.2f, 1.5f, 2.3f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(side * (0.5f + flap)));
			m.multiply(RotationAxis.POSITIVE_Z.rotation(side * -0.55f)); // lift the tips above the shoulders
			m.scale(1.3f, 1.3f, 1.3f);
			final int s = side;
			draw(m, q, light, false, () -> Pieces.wing(s));
			m.pop();
		}
	}

	private static void cape(MatrixStack m, OrderedRenderCommandQueue q, int light, float t, float moving, boolean sneaking) {
		m.push();
		m.translate(0f, 0.2f, 2.15f);
		float swing = 0.08f + 0.75f * Math.min(1f, moving) + 0.035f * (float) Math.sin(t * 2f) + (sneaking ? 0.35f : 0f);
		m.multiply(RotationAxis.POSITIVE_X.rotation(swing));
		draw(m, q, light, false, Pieces::cape);
		m.pop();
	}

	private static void orbit(MatrixStack m, OrderedRenderCommandQueue q, float t) {
		for (int k = 0; k < 3; k++) {
			double a = t * 1.7 + k * (Math.PI * 2 / 3);
			m.push();
			m.translate((float) Math.cos(a) * 0.62f, 0.62f + (float) Math.sin(t * 2.4f + k) * 0.08f, (float) Math.sin(a) * 0.62f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(-(float) a));
			m.multiply(RotationAxis.POSITIVE_X.rotation(t * 2.5f + k));
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			draw(m, q, FULL_BRIGHT, true, Pieces::shard);
			m.pop();
		}
	}
}

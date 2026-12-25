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
				case TOP_HAT -> draw(matrices, queue, light, false, Pieces::topHat);
				case WIZARD_HAT -> draw(matrices, queue, light, false, Pieces::wizardHat);
				case BEANIE -> draw(matrices, queue, light, false, Pieces::beanie);
				case ANTLERS -> draw(matrices, queue, light, false, Pieces::antlers);
				case BUNNY_EARS -> draw(matrices, queue, light, false, Pieces::bunnyEars);
				case HEADPHONES -> draw(matrices, queue, light, false, Pieces::headphones);
				case VISOR -> {
					draw(matrices, queue, light, false, Pieces::visorFrame);
					draw(matrices, queue, FULL_BRIGHT, true, () -> Pieces.visorGlow(t));
				}
				case PROPELLER -> draw(matrices, queue, light, false, () -> Pieces.propellerCap(t));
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
				case IMAGE_CAPE -> imageCape(matrices, queue, light, t, state.limbSwingAmplitude, state.sneaking);
				case BACKPACK -> draw(matrices, queue, light, false, Pieces::backpack);
				case DRAGON_WINGS -> dragonWings(matrices, queue, light, t, state.limbSwingAmplitude);
				case BUTTERFLY -> butterfly(matrices, queue, light, t);
				case SWORD -> {
					matrices.push();
					matrices.translate(0f, 6f, 2.9f);
					matrices.multiply(RotationAxis.POSITIVE_Z.rotation(0.78f));
					draw(matrices, queue, light, false, Pieces::sword);
					matrices.pop();
				}
				case JETPACK -> {
					draw(matrices, queue, light, false, Pieces::jetpack);
					draw(matrices, queue, FULL_BRIGHT, true, () -> Pieces.jetFlames(t));
				}
				case DEVIL_TAIL -> draw(matrices, queue, light, false, () -> Pieces.tail(t, false));
				case FOX_TAIL -> draw(matrices, queue, light, false, () -> Pieces.tail(t, true));
				default -> {}
			}
			matrices.pop();
		}

		if (aura != null) switch (aura) {
			case ORBIT -> orbit(matrices, queue, t);
			case CRYSTALS -> crystals(matrices, queue, t);
			case GYRO -> gyro(matrices, queue, t);
			case ORBS -> orbs(matrices, queue, t);
			case PET -> pet(matrices, queue, light, t);
			default -> {}
		}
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
			m.translate(side * 1.5f, 1.6f, 2.4f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(-side * (0.4f + flap)));
			m.multiply(RotationAxis.POSITIVE_X.rotation(-0.32f)); // lean back so the feathers show from above too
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

	private static RenderLayer imageLayer;

	/** Your own picture as a cape: the picture outside, a darker copy inside, coloured edges. */
	private static void imageCape(MatrixStack m, OrderedRenderCommandQueue q, int light, float t, float moving, boolean sneaking) {
		Identifier tex = ImageCape.texture();
		if (tex == null) { // no picture chosen yet: the normal cape
			cape(m, q, light, t, moving, sneaking);
			return;
		}
		if (imageLayer == null) imageLayer = RenderLayers.entityTranslucent(tex);
		m.push();
		m.translate(0f, 0.2f, 2.15f);
		float swing = 0.08f + 0.75f * Math.min(1f, moving) + 0.035f * (float) Math.sin(t * 2f) + (sneaking ? 0.35f : 0f);
		m.multiply(RotationAxis.POSITIVE_X.rotation(swing));
		q.submitCustom(m, imageLayer, (entry, consumer) -> {
			Geo.begin(entry, consumer, light);
			// outside (+z), seen from behind: the picture's left edge is on the viewer's left (+x)
			Geo.quadUV(5f, 0f, 0.6f, 0f, 0f, -5f, 0f, 0.6f, 1f, 0f, -5f, 16f, 0.6f, 1f, 1f, 5f, 16f, 0.6f, 0f, 1f, 0xFFFFFFFF);
			// inside, like the picture showing through the cloth
			Geo.quadUV(-5f, 0f, 0f, 1f, 0f, 5f, 0f, 0f, 0f, 0f, 5f, 16f, 0f, 0f, 1f, -5f, 16f, 0f, 1f, 1f, 0xFF6A6A6A);
		});
		int e = ImageCape.edgeColor();
		draw(m, q, light, false, () -> {
			Geo.box(-5.2f, 0f, 0f, -5f, 16f, 0.6f, e);
			Geo.box(5f, 0f, 0f, 5.2f, 16f, 0.6f, e);
			Geo.box(-5.2f, 15.8f, 0f, 5.2f, 16f, 0.6f, e);
			Geo.box(-5.2f, -0.2f, 0f, 5.2f, 0f, 0.6f, e);
		});
		m.pop();
	}

	private static void dragonWings(MatrixStack m, OrderedRenderCommandQueue q, int light, float t, float moving) {
		float beat = 0.35f * (float) Math.sin(t * (2.2f + moving * 4f));
		for (int side = -1; side <= 1; side += 2) {
			m.push();
			m.translate(side * 1.4f, 2.0f, 2.3f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(-side * (0.45f + beat)));
			m.multiply(RotationAxis.POSITIVE_Z.rotation(side * -0.35f));
			m.multiply(RotationAxis.POSITIVE_X.rotation(-0.38f)); // lean back so the membrane shows from above too
			m.scale(1.25f, 1.25f, 1.25f);
			final int s = side;
			draw(m, q, light, false, () -> Pieces.dragonWing(s));
			m.pop();
		}
	}

	private static void butterfly(MatrixStack m, OrderedRenderCommandQueue q, int light, float t) {
		float flap = 0.45f + 0.4f * (float) Math.sin(t * 7f);
		for (int side = -1; side <= 1; side += 2) {
			m.push();
			m.translate(side * 0.6f, 3.5f, 2.4f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(-side * flap));
			m.multiply(RotationAxis.POSITIVE_X.rotation(-0.35f)); // lean back so the wings show from above too
			final int s = side;
			draw(m, q, light, false, () -> Pieces.butterflyWing(s));
			m.pop();
		}
	}

	private static void crystals(MatrixStack m, OrderedRenderCommandQueue q, float t) {
		for (int k = 0; k < 4; k++) {
			double a = t * 0.9 + k * (Math.PI / 2);
			m.push();
			m.translate((float) Math.cos(a) * 0.7f, 0.15f + k * 0.18f + (float) Math.sin(t * 1.6f + k * 1.7f) * 0.06f, (float) Math.sin(a) * 0.7f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(t * 1.8f + k));
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			draw(m, q, FULL_BRIGHT, true, Pieces::crystal);
			m.pop();
		}
	}

	private static void gyro(MatrixStack m, OrderedRenderCommandQueue q, float t) {
		for (int k = 0; k < 2; k++) {
			m.push();
			m.translate(0f, 0.55f, 0f);
			m.multiply(RotationAxis.POSITIVE_Y.rotation(t * (k == 0 ? 0.9f : -1.2f)));
			m.multiply(RotationAxis.POSITIVE_X.rotation(k == 0 ? 0.35f : -0.5f));
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			draw(m, q, FULL_BRIGHT, true, Pieces::gyroRing);
			m.pop();
		}
	}

	private static void orbs(MatrixStack m, OrderedRenderCommandQueue q, float t) {
		for (int k = 0; k < 5; k++) {
			double a = t * 1.3 + k * (Math.PI * 2 / 5);
			float r = 0.55f + 0.12f * (float) Math.sin(t * 2 + k);
			m.push();
			m.translate((float) Math.cos(a) * r, 0.2f + 0.5f * (0.5f + 0.5f * (float) Math.sin(a * 2 + k)), (float) Math.sin(a) * r);
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			draw(m, q, FULL_BRIGHT, true, Pieces::orb);
			m.pop();
		}
	}

	private static void pet(MatrixStack m, OrderedRenderCommandQueue q, int light, float t) {
		m.push();
		m.translate(-0.62f, -0.15f + (float) Math.sin(t * 2.2f) * 0.06f, 0.05f);  // beside your right shoulder
		m.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.sin(t * 0.7f) * 0.4f));
		m.multiply(RotationAxis.POSITIVE_Z.rotation((float) Math.sin(t * 1.3f) * 0.08f));
		m.scale(1 / 16f, 1 / 16f, 1 / 16f);
		draw(m, q, light, false, () -> Pieces.petCube(t));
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

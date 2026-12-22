package dev.coreclient.emote;

import dev.coreclient.CoreClient;
import dev.coreclient.mixin.PlayerModelAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * Bendy arms and legs for emotes. Vanilla limbs are one stiff box, so while a player emotes we hide
 * them (see {@link Emotes#apply}) and draw each one here from the player's own skin as two halves with a
 * smooth elbow or knee: the ring of vertices at the elbow turns by half the bend and the hand end by the full
 * bend, so the joint stretches instead of cracking open. Sleeves (the outer skin layer) bend too.
 * When the emote fades out the bend reaches 0 and the vanilla arm takes over, so there's no pop.
 */
public class ArmFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	private final LivingEntityRenderer<?, PlayerEntityRenderState, ?> renderer;
	private final Emotes.Rig rig = new Emotes.Rig();

	@SuppressWarnings({"unchecked", "rawtypes"})
	static void register() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer) {
				helper.register((FeatureRenderer) new ArmFeature((FeatureRendererContext) renderer, (LivingEntityRenderer) renderer));
			}
		});
	}

	private ArmFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context,
					   LivingEntityRenderer<?, PlayerEntityRenderState, ?> renderer) {
		super(context);
		this.renderer = renderer;
	}

	@Override
	public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
		if (!CoreClient.CONFIG.emoteBendArms || state.invisible || state.spectator) return;
		if (!Emotes.limbs(state.id, rig)) return;

		PlayerEntityModel model = getContextModel();
		boolean slim = ((PlayerModelAccessor) model).core$thinArms();
		Identifier skin = renderer.getTexture(state);
		RenderLayer layer = RenderLayers.entityTranslucent(skin);
		int overlay = LivingEntityRenderer.getOverlay(state, 0f);

		int aw = slim ? 3 : 4;
		// arms: elbow halfway down (arm spans y -2..10), forearm swings forward
		limb(matrices, queue, layer, model.rightArm, slim ? -2f : -3f, -2f, aw, 40, 16, 40, 32, state.rightSleeveVisible, 4f, -rig.elbowR, light, overlay);
		limb(matrices, queue, layer, model.leftArm, -1f, -2f, aw, 32, 48, 48, 48, state.leftSleeveVisible, 4f, -rig.elbowL, light, overlay);
		// legs: knee halfway down (leg spans y 0..12), shin swings back
		if (Emotes.grounded(state)) {
			limb(matrices, queue, layer, model.rightLeg, -2f, 0f, 4, 0, 16, 0, 32, state.rightPantsLegVisible, 6f, rig.kneeR, light, overlay);
			limb(matrices, queue, layer, model.leftLeg, -2f, 0f, 4, 16, 48, 0, 48, state.leftPantsLegVisible, 6f, rig.kneeL, light, overlay);
		}
	}

	/** One limb: base layer plus its outer layer (sleeve / pants), bent at jointY by angle (radians about x). */
	private static void limb(MatrixStack matrices, OrderedRenderCommandQueue queue, RenderLayer layer, ModelPart part,
							 float x0, float y0, int w, int u, int v, int ou, int ov, boolean outer,
							 float jointY, float angle, int light, int overlay) {
		matrices.push();
		part.applyTransform(matrices);
		matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
		queue.submitCustom(matrices, layer, (entry, vc) -> {
			Bent b = new Bent(entry, vc, light, overlay, angle, jointY);
			b.box(x0, y0, -2f, w, 12, 4, u, v, 0f);
			if (outer) b.box(x0, y0, -2f, w, 12, 4, ou, ov, 0.25f);
		});
		matrices.pop();
	}

	/** Emits one limb box split at the joint, using Minecraft's box UV layout on a 64x64 skin. */
	private static final class Bent {
		private final float jointY;
		private final MatrixStack.Entry e;
		private final VertexConsumer vc;
		private final int light, overlay;
		private final float c1, s1, c2, s2; // half and full rotation

		Bent(MatrixStack.Entry e, VertexConsumer vc, int light, int overlay, float angle, float jointY) {
			this.jointY = jointY;
			this.e = e;
			this.vc = vc;
			this.light = light;
			this.overlay = overlay;
			this.c1 = (float) Math.cos(angle / 2f);
			this.s1 = (float) Math.sin(angle / 2f);
			this.c2 = (float) Math.cos(angle);
			this.s2 = (float) Math.sin(angle);
		}

		/** k: 0 = shoulder ring (still), 1 = elbow ring (half bend), 2 = hand ring (full bend). */
		private float[] at(float x, float y, float z, int k) {
			if (k == 0) return new float[]{x, y, z};
			float c = k == 1 ? c1 : c2, s = k == 1 ? s1 : s2;
			float dy = y - jointY;
			return new float[]{x, jointY + dy * c - z * s, dy * s + z * c};
		}

		void box(float x0, float y0, float z0, int w, int h, int d, int u, int v, float grow) {
			float X0 = x0 - grow, Y0 = y0 - grow, Z0 = z0 - grow;
			float X1 = x0 + w + grow, Y1 = y0 + h + grow, Z1 = z0 + d + grow;
			float j = u, k = u + d, l = u + d + w, m = u + d + w + w, n = u + d + w + d, o = u + d + w + d + w;
			float p = v, q = v + d, r = v + d + h, mid = q + h / 2f;

			// corners as {x, z}; top ring at Y0, bottom ring at Y1 (same numbering as vanilla's Cuboid)
			float[] c1 = {X0, Z0}, c2 = {X1, Z0}, c5 = {X0, Z1}, c6 = {X1, Z1};
			// shoulder cap and hand cap
			quad(at(c6[0], Y0, c6[1], 0), at(c5[0], Y0, c5[1], 0), at(c1[0], Y0, c1[1], 0), at(c2[0], Y0, c2[1], 0), k, p, l, q);
			quad(at(X1, Y1, Z0, 2), at(X0, Y1, Z0, 2), at(X0, Y1, Z1, 2), at(X1, Y1, Z1, 2), l, q, m, p);
			// four sides, each split at the elbow: west, north (front), east, south (back)
			side(c1, c5, Y0, Y1, j, q, k, r, mid);
			side(c2, c1, Y0, Y1, k, q, l, r, mid);
			side(c6, c2, Y0, Y1, l, q, n, r, mid);
			side(c5, c6, Y0, Y1, n, q, o, r, mid);
		}

		/** A side face from corner a to corner b (top edge), down to the bottom ring, in two bands. */
		private void side(float[] a, float[] b, float Y0, float Y1, float u1, float v1, float u2, float v2, float vm) {
			float ey = jointY;
			float[] ta = at(a[0], Y0, a[1], 0), tb = at(b[0], Y0, b[1], 0);
			float[] ma = at(a[0], ey, a[1], 1), mb = at(b[0], ey, b[1], 1);
			float[] ba = at(a[0], Y1, a[1], 2), bb = at(b[0], Y1, b[1], 2);
			quad(ta, tb, mb, ma, u1, v1, u2, vm);
			quad(ma, mb, bb, ba, u1, vm, u2, v2);
		}

		/** Vanilla's UV order: v0 -> (u2, v1), v1 -> (u1, v1), v2 -> (u1, v2), v3 -> (u2, v2). */
		private void quad(float[] a, float[] b, float[] c, float[] d, float u1, float v1, float u2, float v2) {
			float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
			float wx = d[0] - a[0], wy = d[1] - a[1], wz = d[2] - a[2];
			float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
			float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			if (len < 1e-6f) return;
			nx /= len; ny /= len; nz /= len;
			vert(a, u2, v1, nx, ny, nz);
			vert(b, u1, v1, nx, ny, nz);
			vert(c, u1, v2, nx, ny, nz);
			vert(d, u2, v2, nx, ny, nz);
		}

		private void vert(float[] p, float u, float v, float nx, float ny, float nz) {
			vc.vertex(e, p[0], p[1], p[2]).color(0xFFFFFFFF).texture(u / 64f, v / 64f).overlay(overlay)
					.light(light & 0xFFFF, (light >> 16) & 0xFFFF).normal(e, nx, ny, nz);
		}
	}
}

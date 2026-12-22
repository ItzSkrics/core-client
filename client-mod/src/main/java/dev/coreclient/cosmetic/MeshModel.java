package dev.coreclient.cosmetic;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

/**
 * A 3D model cosmetic (made with Meshy, converted by brand/meshes.py): positions, UVs and
 * normals in model pixels, plus a texture. Loaded once from the mod's resources and kept.
 */
public final class MeshModel {
	private static final Map<String, MeshModel> CACHE = new HashMap<>();

	private final float[] v;   // per vertex: x y z u v nx ny nz
	private final int[] idx;   // triangles
	public final RenderLayer layer;

	private MeshModel(float[] v, int[] idx, Identifier texture) {
		this.v = v;
		this.idx = idx;
		this.layer = RenderLayers.entityTranslucent(texture);
	}

	/** Returns the model, or null if it is missing or broken (the cosmetic then just doesn't draw). */
	public static MeshModel get(String id) {
		if (CACHE.containsKey(id)) return CACHE.get(id);
		MeshModel m = null;
		try {
			var res = MinecraftClient.getInstance().getResourceManager()
					.getResource(Identifier.of("core-client", "models/" + id + ".cmesh"));
			if (res.isPresent()) {
				try (InputStream in = res.get().getInputStream()) {
					m = read(in.readAllBytes(), Identifier.of("core-client", "textures/cosmetic/" + id + ".png"));
				}
			}
		} catch (Exception e) {
			System.err.println("[Core Client] Could not load cosmetic model " + id + ": " + e);
		}
		CACHE.put(id, m);
		return m;
	}

	private static MeshModel read(byte[] bytes, Identifier texture) {
		ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
		if (b.get() != 'C' || b.get() != 'M' || b.get() != 'S' || b.get() != 'H') throw new IllegalArgumentException("not a cmesh");
		int version = b.getInt(), verts = b.getInt(), indices = b.getInt();
		if (version != 1) throw new IllegalArgumentException("cmesh version " + version);
		float[] v = new float[verts * 8];
		b.asFloatBuffer().get(v);
		b.position(16 + verts * 32);
		int[] idx = new int[indices];
		b.asIntBuffer().get(idx);
		return new MeshModel(v, idx, texture);
	}

	/** Emits every triangle (as a quad with a repeated last corner, which entity layers expect). */
	public void emit(MatrixStack.Entry e, VertexConsumer vc, int light) {
		int lu = light & 0xFFFF, lv = (light >> 16) & 0xFFFF;
		for (int t = 0; t < idx.length; t += 3) {
			for (int k = 0; k < 4; k++) {
				int i = idx[t + Math.min(k, 2)] * 8;
				vc.vertex(e, v[i], v[i + 1], v[i + 2]).color(0xFFFFFFFF).texture(v[i + 3], v[i + 4])
						.overlay(OverlayTexture.DEFAULT_UV).light(lu, lv).normal(e, v[i + 5], v[i + 6], v[i + 7]);
			}
		}
	}
}

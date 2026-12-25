package dev.coreclient.cosmetic;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Tiny geometry helpers for cosmetics: coloured boxes and quads in model pixels (1/16 block,
 * y pointing down, -z is the front). Everything uses one white texture, so colour is free.
 */
final class Geo {
	private Geo() {}

	static VertexConsumer vc;
	static MatrixStack.Entry e;
	static int light;

	static void begin(MatrixStack.Entry entry, VertexConsumer consumer, int lightLevel) {
		e = entry;
		vc = consumer;
		light = lightLevel;
	}

	private static void v(float x, float y, float z, int argb, float u, float w, float nx, float ny, float nz) {
		vc.vertex(e, x, y, z).color(argb).texture(u, w).overlay(OverlayTexture.DEFAULT_UV)
				.light(light & 0xFFFF, (light >> 16) & 0xFFFF).normal(e, nx, ny, nz);
	}

	/** One quad (a-b-c-d counter-clockwise when seen from the front side). */
	static void quad(float ax, float ay, float az, float bx, float by, float bz,
					 float cx, float cy, float cz, float dx, float dy, float dz, int argb) {
		// face normal from two edges
		float ux = bx - ax, uy = by - ay, uz = bz - az, wx = dx - ax, wy = dy - ay, wz = dz - az;
		float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (len > 1e-6f) { nx /= len; ny /= len; nz /= len; }
		v(ax, ay, az, argb, 0, 0, nx, ny, nz);
		v(bx, by, bz, argb, 0, 1, nx, ny, nz);
		v(cx, cy, cz, argb, 1, 1, nx, ny, nz);
		v(dx, dy, dz, argb, 1, 0, nx, ny, nz);
	}

	/** One textured quad: corners a-b-c-d with texture coords (au,av) ... (du,dv). */
	static void quadUV(float ax, float ay, float az, float au, float av,
					   float bx, float by, float bz, float bu, float bv,
					   float cx, float cy, float cz, float cu, float cv,
					   float dx, float dy, float dz, float du, float dv, int argb) {
		float ux = bx - ax, uy = by - ay, uz = bz - az, wx = dx - ax, wy = dy - ay, wz = dz - az;
		float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (len > 1e-6f) { nx /= len; ny /= len; nz /= len; }
		v(ax, ay, az, argb, au, av, nx, ny, nz);
		v(bx, by, bz, argb, bu, bv, nx, ny, nz);
		v(cx, cy, cz, argb, cu, cv, nx, ny, nz);
		v(dx, dy, dz, argb, du, dv, nx, ny, nz);
	}

	/** Flat shape visible from both sides (wings, capes). */
	static void quad2(float ax, float ay, float az, float bx, float by, float bz,
					  float cx, float cy, float cz, float dx, float dy, float dz, int argb) {
		quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, argb);
		quad(dx, dy, dz, cx, cy, cz, bx, by, bz, ax, ay, az, argb);
	}

	/** Axis-aligned box. Top and bottom faces get slightly lighter/darker shading. */
	static void box(float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
		int top = Palette.shade(argb, 1.12f), bottom = Palette.shade(argb, 0.7f), side = Palette.shade(argb, 0.88f);
		quad(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, argb);    // front (-z)
		quad(x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, side);    // back
		quad(x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, side);    // left
		quad(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, side);    // right
		quad(x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, top);     // top (y0 is up)
		quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, bottom);  // bottom
	}

	/** Four-sided spike from a square base (y = base) to a tip (y = base - h). */
	static void spike(float cx, float base, float cz, float half, float h, float tipX, float tipZ, int argb, int tipColor) {
		float x0 = cx - half, x1 = cx + half, z0 = cz - half, z1 = cz + half, ty = base - h, tx = cx + tipX, tz = cz + tipZ;
		int side = Palette.shade(argb, 0.85f);
		quad(x0, base, z0, x1, base, z0, tx, ty, tz, tx, ty, tz, argb);
		quad(x1, base, z1, x0, base, z1, tx, ty, tz, tx, ty, tz, side);
		quad(x0, base, z1, x0, base, z0, tx, ty, tz, tx, ty, tz, side);
		quad(x1, base, z0, x1, base, z1, tx, ty, tz, tx, ty, tz, argb);
	}
}

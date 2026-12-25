package dev.coreclient.cosmetic;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * "Image cape": any picture you choose, cropped to cape shape (10 x 16) and worn as a cape.
 * The picture lives in .minecraft/core-client/cape.png; the launcher's "Choose image" writes
 * the same file, and a change to it is picked up while the game runs.
 */
public final class ImageCape {
	private ImageCape() {}

	private static final Logger LOG = LoggerFactory.getLogger("core-client");
	public static final Identifier TEXTURE = Identifier.of("core-client", "dynamic/image_cape");
	/** Texture size: 10 x 16 cape pixels, 24 texels each, so photos stay sharp. */
	private static final int W = 240, H = 384;

	private static NativeImageBackedTexture texture;
	private static long loadedStamp = Long.MIN_VALUE;
	private static long lastCheck;
	private static volatile boolean picking;
	private static volatile boolean dirty;
	/** Average colour of the picture, for the cape's edges. */
	private static int edge = 0xFF2A2F3A;

	public static Path file() {
		return FabricLoader.getInstance().getGameDir().resolve("core-client").resolve("cape.png");
	}

	public static boolean hasImage() {
		return Files.isRegularFile(file());
	}

	public static int edgeColor() {
		return edge;
	}

	/** The cape texture, or null when there's no picture (render thread only). */
	public static Identifier texture() {
		long now = System.currentTimeMillis();
		if (dirty || now - lastCheck > 1000) {
			lastCheck = now;
			long stamp;
			try {
				stamp = Files.isRegularFile(file()) ? Files.getLastModifiedTime(file()).toMillis() ^ Files.size(file()) : Long.MIN_VALUE + 1;
			} catch (Exception e) {
				stamp = Long.MIN_VALUE + 1;
			}
			if (dirty || stamp != loadedStamp) {
				dirty = false;
				loadedStamp = stamp;
				load();
			}
		}
		return texture != null ? TEXTURE : null;
	}

	private static void load() {
		NativeImage img = null;
		try {
			if (hasImage()) img = decode(Files.readAllBytes(file()));
		} catch (Throwable t) {
			LOG.warn("Couldn't read the cape image: {}", t.toString());
		}
		var textures = MinecraftClient.getInstance().getTextureManager();
		if (img == null) {
			if (texture != null) {
				textures.destroyTexture(TEXTURE);
				texture = null;
			}
			return;
		}
		texture = new Smooth(img);
		textures.registerTexture(TEXTURE, texture);
	}

	private static final class Smooth extends NativeImageBackedTexture {
		Smooth(NativeImage img) {
			super(() -> "core-client image cape", img);
			this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
		}
	}

	/** Any PNG/JPG/BMP/GIF, cropped from the middle to the cape's 10:16 shape and resampled. */
	private static NativeImage decode(byte[] bytes) {
		ByteBuffer data = MemoryUtil.memAlloc(bytes.length);
		try (MemoryStack stack = MemoryStack.stackPush()) {
			data.put(bytes).flip();
			IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), n = stack.mallocInt(1);
			ByteBuffer px = STBImage.stbi_load_from_memory(data, w, h, n, 4);
			if (px == null) throw new IllegalArgumentException(STBImage.stbi_failure_reason());
			try {
				int sw = w.get(0), sh = h.get(0);
				// "cover" crop: the largest 10:16 window in the middle of the picture
				float target = 10f / 16f;
				float cw = sw, ch = sh;
				if (sw / (float) sh > target) cw = sh * target;
				else ch = sw / target;
				float ox = (sw - cw) / 2f, oy = (sh - ch) / 2f;
				NativeImage out = new NativeImage(W, H, false);
				long r = 0, g = 0, b = 0;
				// box-filter each output texel (several samples) so big photos don't shimmer
				int ss = 3;
				for (int y = 0; y < H; y++) {
					for (int x = 0; x < W; x++) {
						int ar = 0, ag = 0, ab = 0, aa = 0;
						for (int j = 0; j < ss; j++) {
							for (int i = 0; i < ss; i++) {
								int sx = Math.min(sw - 1, (int) (ox + (x + (i + 0.5f) / ss) * cw / W));
								int sy = Math.min(sh - 1, (int) (oy + (y + (j + 0.5f) / ss) * ch / H));
								int o = (sy * sw + sx) * 4;
								ar += px.get(o) & 0xFF;
								ag += px.get(o + 1) & 0xFF;
								ab += px.get(o + 2) & 0xFF;
								aa += px.get(o + 3) & 0xFF;
							}
						}
						int k = ss * ss;
						ar /= k; ag /= k; ab /= k; aa /= k;
						if (aa < 255) { // see-through parts become the cape's dark cloth
							ar = (ar * aa + 0x22 * (255 - aa)) / 255;
							ag = (ag * aa + 0x25 * (255 - aa)) / 255;
							ab = (ab * aa + 0x2E * (255 - aa)) / 255;
						}
						out.setColorArgb(x, y, 0xFF000000 | ar << 16 | ag << 8 | ab);
						r += ar; g += ag; b += ab;
					}
				}
				long cnt = (long) W * H;
				edge = 0xFF000000 | (int) (r / cnt * 0.7) << 16 | (int) (g / cnt * 0.7) << 8 | (int) (b / cnt * 0.7);
				return out;
			} finally {
				STBImage.stbi_image_free(px);
			}
		} finally {
			MemoryUtil.memFree(data);
		}
	}

	/** Opens the system file picker (off the render thread), copies the picture in and wears it. */
	public static void pick() {
		if (picking) return;
		picking = true;
		Thread t = new Thread(() -> {
			try {
				String chosen;
				try (MemoryStack stack = MemoryStack.stackPush()) {
					PointerBuffer filters = stack.mallocPointer(6);
					for (String f : new String[] {"*.png", "*.jpg", "*.jpeg", "*.bmp", "*.gif", "*.tga"}) filters.put(stack.UTF8(f));
					filters.flip();
					chosen = TinyFileDialogs.tinyfd_openFileDialog("Choose a picture for your cape", "", filters, "Images", false);
				}
				if (chosen == null) return;
				byte[] bytes = Files.readAllBytes(Path.of(chosen));
				decode(bytes); // fail here (with a message) rather than wear a broken cape
				Files.createDirectories(file().getParent());
				Path tmp = file().resolveSibling("cape.png.tmp");
				Files.write(tmp, bytes);
				Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING);
				dirty = true;
				MinecraftClient.getInstance().execute(() -> Cosmetics.set(Cosmetic.Slot.BACK, Cosmetic.IMAGE_CAPE));
			} catch (Throwable e) {
				LOG.warn("Cape image not used: {}", e.toString());
				try {
					TinyFileDialogs.tinyfd_messageBox("Core Client", "That picture couldn't be read. Try a PNG or JPG.", "ok", "warning", true);
				} catch (Throwable ignored) {}
			} finally {
				picking = false;
			}
		}, "Core cape picker");
		t.setDaemon(true);
		t.start();
	}
}

package humanavatars.client;

import com.mojang.blaze3d.platform.NativeImage;
import humanavatars.HumanAvatars;
import humanavatars.mesh.Pixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Reads how solid each pixel of a skin is, for the 3D outer layer: from the downloaded skin's image kept in memory,
 * or from the game's files for the built-in skins. Kept until the skin's texture changes.
 */
public final class SkinPixels {
	private SkinPixels() {}

	private record Entry(Object texture, Pixels pixels) {}

	private static final Map<Identifier, Entry> CACHE = new HashMap<>();

	/** The skin's pixels, or null when they cannot be read (then the outer layer stays flat). */
	public static Pixels get(Identifier id) {
		if (id == null) return null;
		AbstractTexture texture;
		try {
			texture = Minecraft.getInstance().getTextureManager().getTexture(id);
		} catch (RuntimeException e) {
			return null;
		}
		Entry e = CACHE.get(id);
		if (e != null && e.texture == texture) return e.pixels;
		Pixels px = null;
		try {
			if (texture instanceof DynamicTexture dynamic && dynamic.getPixels() != null && !dynamic.getPixels().isClosed()) {
				px = copy(dynamic.getPixels());
			} else {
				Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
				if (res.isPresent()) {
					try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
						px = copy(img);
					}
				}
			}
		} catch (Exception ex) {
			HumanAvatars.LOG.debug("Human Avatars: could not read the pixels of {}: {}", id, ex.toString());
		}
		if (CACHE.size() > 256) CACHE.clear();
		CACHE.put(id, new Entry(texture, px));
		return px;
	}

	private static Pixels copy(NativeImage img) {
		int w = img.getWidth(), h = img.getHeight();
		byte[] a = new byte[w * h];
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) a[y * w + x] = (byte) (img.getPixel(x, y) >>> 24);
		return new Pixels() {
			public int width() { return w; }
			public int height() { return h; }
			public int alpha(int x, int y) { return x < 0 || y < 0 || x >= w || y >= h ? 0 : a[y * w + x] & 255; }
		};
	}
}

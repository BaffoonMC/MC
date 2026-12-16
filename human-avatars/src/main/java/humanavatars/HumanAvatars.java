package humanavatars;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Human Avatars: every player drawn as a smooth, rounded human body made from their own skin, with hands, fingers
 * and feet, bending elbows and knees and a more natural walk. Settings live in config/humanavatars.properties.
 */
public final class HumanAvatars implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("humanavatars");

	/** Draw players as human bodies at all. */
	public static boolean enabled = true;
	/** The walk: knees, elbows, feet, hips. Off leaves the game's own animation on the smooth body. */
	public static boolean walk = true;
	/** Armour shaped and bent with the body (off draws the game's own blocky armour). */
	public static boolean armor = true;
	/** The smooth arm and hand in first person. */
	public static boolean firstPerson = true;
	/** Fingers and thumbs. */
	public static boolean fingers = true;
	/** The skin's outer layer as 3D pixels (close up). */
	public static boolean layer3d = true;
	/** The cape as soft, curving cloth. */
	public static boolean softCape = true;

	@Override
	public void onInitializeClient() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("humanavatars.properties");
		Properties p = new Properties();
		try {
			if (Files.exists(file)) try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
			enabled = bool(p, "enabled", true);
			walk = bool(p, "walk", true);
			armor = bool(p, "armor", true);
			firstPerson = bool(p, "firstPersonHand", true);
			fingers = bool(p, "fingers", true);
			layer3d = bool(p, "3dLayer", true);
			softCape = bool(p, "softCape", true);
			p.setProperty("enabled", String.valueOf(enabled));
			p.setProperty("walk", String.valueOf(walk));
			p.setProperty("armor", String.valueOf(armor));
			p.setProperty("firstPersonHand", String.valueOf(firstPerson));
			p.setProperty("fingers", String.valueOf(fingers));
			p.setProperty("3dLayer", String.valueOf(layer3d));
			p.setProperty("softCape", String.valueOf(softCape));
			try (Writer w = Files.newBufferedWriter(file)) { p.store(w, "Human Avatars: set any of these to false and restart the game"); }
		} catch (Exception e) {
			LOG.warn("Human Avatars: could not read or write {}: {}", file, e.toString());
		}
		LOG.info("Human Avatars ready (enabled {}, walk {}, armour {}, first-person hand {}, fingers {}, 3D layer {}, soft cape {})",
			enabled, walk, armor, firstPerson, fingers, layer3d, softCape);
	}

	private static boolean bool(Properties p, String key, boolean def) {
		String v = p.getProperty(key);
		return v == null ? def : Boolean.parseBoolean(v.trim());
	}
}

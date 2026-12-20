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
 * and feet, bending elbows and knees and a more natural walk. Settings: Options > Skin Customization > Human Avatars
 * (saved in config/humanavatars.properties).
 */
public final class HumanAvatars implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("humanavatars");

	/** The body style: off (the game's own blocky players), the smooth human body, or a faceted low-poly one. */
	public enum Style {
		OFF("Off"), CLASSIC("Classic + animation"), NORMAL("Smooth"), PREMIUM("Premium block"), REALISTIC("Realistic"), LOW_POLY("Low-poly");
		public final String label;
		Style(String label) { this.label = label; }
		public Style next() { return values()[(ordinal() + 1) % values().length]; }
	}

	public static Style style = Style.NORMAL;
	/** Draw players as human bodies at all (follows the style; turned off by itself if drawing ever fails). */
	public static boolean enabled = true;

	/** How the body meshes are cut and shaped for the current style. */
	public static humanavatars.mesh.Look look() {
		return switch (style) {
			case CLASSIC -> humanavatars.mesh.Look.CLASSIC;
			case PREMIUM -> humanavatars.mesh.Look.PREMIUM;
			case REALISTIC -> humanavatars.mesh.Look.REALISTIC;
			case LOW_POLY -> humanavatars.mesh.Look.LOW_POLY;
			default -> humanavatars.mesh.Look.SMOOTH;
		};
	}

	public static void setStyle(Style s) {
		style = s;
		enabled = s != Style.OFF;
	}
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

	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("humanavatars.properties"); }

	@Override
	public void onInitializeClient() {
		Path file = file();
		Properties p = new Properties();
		try {
			if (Files.exists(file)) try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
			String st = p.getProperty("style");
			Style s = Style.NORMAL;
			if (st != null) {
				for (Style v : Style.values()) if (v.name().equalsIgnoreCase(st.trim()) || v.label.equalsIgnoreCase(st.trim())) s = v;
				if (st.trim().equalsIgnoreCase("normal")) s = Style.NORMAL;
			} else if (!bool(p, "enabled", true)) {
				s = Style.OFF;
			}
			setStyle(s);
			walk = bool(p, "walk", true);
			armor = bool(p, "armor", true);
			firstPerson = bool(p, "firstPersonHand", true);
			fingers = bool(p, "fingers", true);
			layer3d = bool(p, "3dLayer", true);
			softCape = bool(p, "softCape", true);
		} catch (Exception e) {
			LOG.warn("Human Avatars: could not read {}: {}", file, e.toString());
		}
		save();
		LOG.info("Human Avatars ready (style {}, walk {}, armour {}, first-person hand {}, fingers {}, 3D layer {}, soft cape {})",
			style, walk, armor, firstPerson, fingers, layer3d, softCape);
	}

	/** Writes the settings to config/humanavatars.properties (the in-game settings screen calls this too). */
	public static void save() {
		Path file = file();
		Properties p = new Properties();
		p.setProperty("style", style.name().toLowerCase(java.util.Locale.ROOT));
		p.setProperty("walk", String.valueOf(walk));
		p.setProperty("armor", String.valueOf(armor));
		p.setProperty("firstPersonHand", String.valueOf(firstPerson));
		p.setProperty("fingers", String.valueOf(fingers));
		p.setProperty("3dLayer", String.valueOf(layer3d));
		p.setProperty("softCape", String.valueOf(softCape));
		try (Writer w = Files.newBufferedWriter(file)) {
			p.store(w, "Human Avatars. style: off, classic, normal (smooth), premium, realistic or low_poly. Change these in game: Options > Skin Customization > Human Avatars");
		} catch (Exception e) {
			LOG.warn("Human Avatars: could not write {}: {}", file, e.toString());
		}
	}

	private static boolean bool(Properties p, String key, boolean def) {
		String v = p.getProperty(key);
		return v == null ? def : Boolean.parseBoolean(v.trim());
	}
}

package stainedlight;

import com.mojang.math.Transformation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Sunlight that passes through stained glass lands as a patch of that colour on the first solid surface behind it.
 *
 * Everything happens on the client. About once a second the mod looks for stained glass near the player, follows the
 * sun's ray through each piece to the floor or wall it reaches, and keeps a flat, glowing, see-through rectangle there
 * (a text display that only this client knows about). The patches slide as the sun moves and go out at night, in rain,
 * and when something solid stands between the glass and the sun.
 *
 * Room glow: when the daylight reaching the room you are standing in comes through stained glass, everything you
 * see takes on that colour. The mod walks outward from you through the open space of the room, counts the stained
 * windows that face daylight against the plain openings (doorways, clear glass, holes in the roof), and tints the
 * view by how much of the room's light is coloured. It fades in and out as you walk between rooms.
 *
 * Keys (all can be rebound in Options > Controls): L turns it on and off, J the shafts of light in the air, K the wash of colour over the whole view (off unless asked for), ] and [ make it brighter and dimmer,
 * = and - make it reach further and nearer. The choices are kept in config/stainedlight.properties.
 */
public final class Client {
	private static final int UP_DOWN = 14, MAX_PATCHES = 300, REACH = 28, EVERY_TICKS = 20;
	private static final float S = 0.70710678F;
	private static final Quaternionf FLOOR = new Quaternionf(-S, 0, 0, S), WALL_EAST = new Quaternionf(0, S, 0, S),
		WALL_WEST = new Quaternionf(0, -S, 0, S), NONE = new Quaternionf();

	/** One rectangle of light: which glass it belongs to, and which part it is (0 the pool on the floor or wall, 1 to 4 the shaft in the air). */
	private record Slot(long glass, int part) { }
	private final Map<Slot, Display.TextDisplay> patches = new HashMap<>();
	private ClientLevel current;
	private int nextId = -40_000_000, clock;

	// what the player has chosen
	private boolean enabled = true;
	private int intensity = 100;   // percent, 10 to 300
	private int radius = 20;       // blocks, 8 to 40
	private boolean roomGlow = false;
	private boolean shafts = true;
	// the room glow now on screen, and the one it is easing towards: strength, red, green, blue (each 0 to 1)
	private final float[] glow = new float[4], glowTarget = new float[4];
	private final Path file = FMLPaths.CONFIGDIR.get().resolve("stainedlight.properties");

	private final KeyMapping toggle = new KeyMapping("key.stainedlight.toggle", InputConstants.KEY_L, KeyMapping.Category.MISC);
	private final KeyMapping room = new KeyMapping("key.stainedlight.room", InputConstants.KEY_K, KeyMapping.Category.MISC);
	private final KeyMapping beams = new KeyMapping("key.stainedlight.shafts", InputConstants.KEY_J, KeyMapping.Category.MISC);
	private final KeyMapping brighter = new KeyMapping("key.stainedlight.brighter", InputConstants.KEY_RBRACKET, KeyMapping.Category.MISC);
	private final KeyMapping dimmer = new KeyMapping("key.stainedlight.dimmer", InputConstants.KEY_LBRACKET, KeyMapping.Category.MISC);
	private final KeyMapping further = new KeyMapping("key.stainedlight.further", InputConstants.KEY_EQUALS, KeyMapping.Category.MISC);
	private final KeyMapping nearer = new KeyMapping("key.stainedlight.nearer", InputConstants.KEY_MINUS, KeyMapping.Category.MISC);

	// the display entity's setters are private, so they are reached by name
	private final Method setTransformation = ObfuscationReflectionHelper.findMethod(Display.class, "setTransformation", Transformation.class);
	private final Method setBrightness = ObfuscationReflectionHelper.findMethod(Display.class, "setBrightnessOverride", Brightness.class);
	private final Method setText = ObfuscationReflectionHelper.findMethod(Display.TextDisplay.class, "setText", Component.class);
	private final Method setBackground = ObfuscationReflectionHelper.findMethod(Display.TextDisplay.class, "setBackgroundColor", int.class);

	public static void start() {
		Client c = new Client();
		c.load();
		RegisterKeyMappingsEvent.BUS.addListener(e -> { e.register(c.toggle); e.register(c.room); e.register(c.beams); e.register(c.brighter); e.register(c.dimmer); e.register(c.further); e.register(c.nearer); });
		TickEvent.ClientTickEvent.Post.BUS.addListener(e -> c.clientTick());
		Identifier id = Identifier.fromNamespaceAndPath(StainedLight.MODID, "room_glow");
		AddGuiOverlayLayersEvent.BUS.addListener(e -> {
			e.getLayeredDraw().add(ForgeLayeredDraw.PRE_SLEEP_STACK, id, (gg, dt) -> c.drawGlow(gg));
			e.getLayeredDraw().putBelow(ForgeLayeredDraw.PRE_SLEEP_STACK, id, ForgeLayeredDraw.CAMERA_OVERLAY);   // under the hotbar and the rest of the HUD
		});
	}

	private void load() {
		if (!Files.exists(file)) return;
		try (InputStream in = Files.newInputStream(file)) {
			Properties p = new Properties(); p.load(in);
			enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
			intensity = (int) clamp(Integer.parseInt(p.getProperty("intensity", "100")), 10, 300);
			radius = (int) clamp(Integer.parseInt(p.getProperty("radius", "20")), 8, 40);
			roomGlow = Boolean.parseBoolean(p.getProperty("room_wash", "false"));
			shafts = Boolean.parseBoolean(p.getProperty("shafts", "true"));
		} catch (Exception ignored) { }
	}

	private void save() {
		Properties p = new Properties();
		p.setProperty("enabled", String.valueOf(enabled)); p.setProperty("intensity", String.valueOf(intensity)); p.setProperty("radius", String.valueOf(radius)); p.setProperty("room_wash", String.valueOf(roomGlow)); p.setProperty("shafts", String.valueOf(shafts));
		try (OutputStream out = Files.newOutputStream(file)) { p.store(out, "Stained Light. intensity is a percentage (10 to 300), radius is in blocks (8 to 40)."); } catch (Exception ignored) { }
	}

	private void clientTick() {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) { patches.clear(); current = null; return; }
		String said = null;
		while (toggle.consumeClick()) { enabled = !enabled; said = "Stained Light: " + (enabled ? "on" : "off"); }
		while (room.consumeClick()) { roomGlow = !roomGlow; said = "Stained Light room glow: " + (roomGlow ? "on" : "off"); }
		while (beams.consumeClick()) { shafts = !shafts; said = "Stained Light shafts: " + (shafts ? "on" : "off"); }
		while (brighter.consumeClick()) { intensity = Math.min(300, intensity + 10); said = "Stained Light brightness: " + intensity + "%"; }
		while (dimmer.consumeClick()) { intensity = Math.max(10, intensity - 10); said = "Stained Light brightness: " + intensity + "%"; }
		while (further.consumeClick()) { radius = Math.min(40, radius + 4); said = "Stained Light range: " + radius + " blocks"; }
		while (nearer.consumeClick()) { radius = Math.max(8, radius - 4); said = "Stained Light range: " + radius + " blocks"; }
		if (said != null) { save(); mc.player.sendOverlayMessage(Component.literal(said)); clock = 0; }   // clock = 0: redraw straight away
		if (mc.isPaused()) return;
		tick(level);
		if (clock % 10 == 1) room(level, mc.player.blockPosition().above());
		for (int i = 0; i < 4; i++) glow[i] += (glowTarget[i] - glow[i]) * (i == 0 ? 0.07F : 0.15F);   // ease, so walking between rooms fades instead of snapping
	}

	/** How high the sun is, 1 straight overhead, 0 on the horizon, below 0 at night. */
	private static double sunHeight(ClientLevel level) {
		double d = ((level.getOverworldClockTime() % 24000L) / 24000.0 - 0.25 + 1.0) % 1.0;
		return Math.cos((d * 2.0 + (0.5 - Math.cos(d * Math.PI) / 2.0)) / 3.0 * Math.PI * 2.0);
	}

	private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

	/** Works out what colour, and how strongly, the room around the player is lit through stained glass. */
	private void room(ClientLevel level, BlockPos eye) {
		glowTarget[0] = 0F;
		if (!enabled || !roomGlow || level.dimension() != Level.OVERWORLD || !level.dimensionType().hasSkyLight()) return;
		double day = clamp((sunHeight(level) - 0.05) / 0.3, 0.0, 1.0) * (1.0 - 0.6 * level.getRainLevel(1.0F));
		if (day <= 0.0 || level.getBrightness(LightLayer.SKY, eye) >= 15) return;        // night, or standing under open sky
		final int far = 10, most = 3000;
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		Set<Long> been = new HashSet<>();
		queue.add(eye); been.add(eye.asLong());
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		double coloured = 0, plain = 0, r = 0, g = 0, b = 0;
		while (!queue.isEmpty() && been.size() < most) {
			BlockPos at = queue.poll();
			for (int[] s : SIDES) {
				p.set(at.getX() + s[0], at.getY() + s[1], at.getZ() + s[2]);
				if (Math.abs(p.getX() - eye.getX()) > far || Math.abs(p.getY() - eye.getY()) > far || Math.abs(p.getZ() - eye.getZ()) > far) continue;
				if (!been.add(p.asLong())) continue;
				BlockState state = level.getBlockState(p);
				Block block = state.getBlock();
				DyeColor dye = block instanceof StainedGlassBlock sg ? sg.getColor() : block instanceof StainedGlassPaneBlock sp ? sp.getColor() : null;
				if (dye != null) {                                                        // a stained window: counts if daylight reaches it
					if (level.getBrightness(LightLayer.SKY, p) >= 12) {
						int c = dye.getTextureDiffuseColor();
						coloured++; r += (c >> 16 & 255) / 255.0; g += (c >> 8 & 255) / 255.0; b += (c & 255) / 255.0;
					}
					continue;
				}
				if (state.isSolidRender()) continue;                                      // a wall
				if (level.getBrightness(LightLayer.SKY, p) >= 15) { plain++; continue; }  // a plain opening to the outside: uncoloured daylight comes in here
				queue.add(p.immutable());
			}
		}
		if (coloured == 0) return;
		double share = coloured / (coloured + plain);                                  // how much of the room's daylight is coloured
		double lamps = 1.0 - 0.7 * level.getBrightness(LightLayer.BLOCK, eye) / 15.0;    // torches and lamps wash the colour out
		glowTarget[0] = (float) Math.min(0.55, 0.14 * share * Math.min(1.0, coloured / 4.0) * day * lamps * intensity / 100.0);
		glowTarget[1] = (float) (r / coloured); glowTarget[2] = (float) (g / coloured); glowTarget[3] = (float) (b / coloured);
	}

	private void drawGlow(GuiGraphicsExtractor gg) {
		if (glow[0] < 0.004F) return;
		int argb = ((int) (glow[0] * 255) << 24) | ((int) (glow[1] * 255) << 16) | ((int) (glow[2] * 255) << 8) | (int) (glow[3] * 255);
		gg.fill(0, 0, gg.guiWidth(), gg.guiHeight(), argb);
	}

	private void tick(ClientLevel level) {
		if (level != current) { patches.clear(); current = level; clock = 0; }   // the old world took its entities with it
		if (clock++ % EVERY_TICKS != 0) return;
		Minecraft mc = Minecraft.getInstance();
		Set<Slot> seen = new HashSet<>();
		if (enabled && mc.player != null && level.dimension() == Level.OVERWORLD && level.dimensionType().hasSkyLight()) scan(level, mc.player.blockPosition(), seen);
		for (Iterator<Map.Entry<Slot, Display.TextDisplay>> it = patches.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Slot, Display.TextDisplay> e = it.next();
			if (!seen.contains(e.getKey())) { level.removeEntity(e.getValue().getId(), Entity.RemovalReason.DISCARDED); it.remove(); }
		}
	}

	private void scan(ClientLevel level, BlockPos centre, Set<Slot> seen) {
		// where the sun is: it rises in the east (+x), is overhead at noon and sets in the west
		double d = ((level.getOverworldClockTime() % 24000L) / 24000.0 - 0.25 + 1.0) % 1.0;
		double turn = (d * 2.0 + (0.5 - Math.cos(d * Math.PI) / 2.0)) / 3.0, angle = turn * Math.PI * 2.0;
		double sunX = -Math.sin(angle), sunY = Math.cos(angle);
		if (sunY < 0.10) return;                                             // night, or too low to bother
		double strength = Math.min(1.0, (sunY - 0.10) / 0.25) * (1.0 - 0.85 * level.getRainLevel(1.0F));
		if (strength < 0.05) return;
		if (Math.abs(sunX) < 1.0E-4) sunX = 1.0E-4;

		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		int found = 0;
		for (int y = centre.getY() + UP_DOWN; y >= centre.getY() - UP_DOWN && found < MAX_PATCHES; y--)
			for (int x = centre.getX() - radius; x <= centre.getX() + radius && found < MAX_PATCHES; x++)
				for (int z = centre.getZ() - radius; z <= centre.getZ() + radius && found < MAX_PATCHES; z++) {
					BlockState state = level.getBlockState(p.set(x, y, z));
					Block b = state.getBlock();
					DyeColor dye; double depth = 1.0;                               // depth: how much of the block's north-south width the glass fills
					if (b instanceof StainedGlassBlock g) dye = g.getColor();
					else if (b instanceof StainedGlassPaneBlock g) {
						dye = g.getColor();
						if (!state.getValue(CrossCollisionBlock.NORTH) && !state.getValue(CrossCollisionBlock.SOUTH)) depth = 0.15;
					} else continue;
					if (patch(level, x, y, z, sunX, sunY, dye, depth, strength, seen)) found++;
				}
	}

	/** Follows the sun's ray through one piece of glass and puts (or moves) its patch of light. */
	private boolean patch(ClientLevel level, int gx, int gy, int gz, double sunX, double sunY, DyeColor dye, double depth, double strength, Set<Slot> seen) {
		if (cast(level, gx, gy, gz, sunX, sunY, 160) != null) return false;       // something solid between this glass and the sun
		double[] hit = cast(level, gx, gy, gz, -sunX, -sunY, REACH);
		if (hit == null || hit[0] < 0.75) return false;                            // the light lands nowhere near, or right against the glass
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		// is the light coming in through the glass's side (a window) or through its top (a skylight)? that decides how far each block's light spreads
		boolean window = !level.getBlockState(p.set(gx + (sunX > 0 ? 1 : -1), gy, gz)).isSolidRender();
		double hx = gx + 0.5 - sunX * hit[0], hy = gy + 0.5 - sunY * hit[0], z = gz + 0.5;
		int cx = (int) hit[2], cy = (int) hit[3];
		long key = BlockPos.asLong(gx, gy, gz);
		double lift = 0.011 + (Math.floorMod(key * 31L, 7L)) * 0.0012;              // each patch at a slightly different height, so overlapping ones don't flicker
		int alpha = (int) Math.min(255, 130 * (intensity / 100.0) * strength * (1.0 - 0.4 * Math.min(1.0, hit[0] / REACH)));
		int argb = (alpha << 24) | (dye.getTextureDiffuseColor() & 0xFFFFFF);
		double px, py, w, h; Quaternionf rot; Vector3f move;
		if (hit[1] == 1.0) {                                                        // landed on top of a block: a patch on the floor
			double len = window ? clamp(Math.abs(sunX / sunY), 0.2, 5.0) : 1.0, lo = hx - len / 2, hi = hx + len / 2;
			while (lo < hx && !floorAt(level, p, lo, cy, gz)) lo += 0.125;           // trim what would run under a wall or off an edge
			while (hi > hx && !floorAt(level, p, hi, cy, gz)) hi -= 0.125;
			w = hi - lo; h = depth;
			if (w < 0.1) return false;
			px = (lo + hi) / 2; py = cy + 1 + lift;
			rot = FLOOR; move = new Vector3f((float) (-0.1 * w), 0F, (float) (0.5 * h));
		} else {                                                                    // landed on a block's side: a patch on the wall
			int open = sunX > 0 ? 1 : -1;                                             // the light travels away from the sun, so the lit face looks back towards it
			double tall = window ? 1.0 : clamp(Math.abs(sunY / sunX), 0.2, 5.0), lo = hy - tall / 2, hi = hy + tall / 2;
			while (lo < hy && !wallAt(level, p, cx, lo, gz, open)) lo += 0.125;
			while (hi > hy && !wallAt(level, p, cx, hi, gz, open)) hi -= 0.125;
			h = hi - lo; w = depth;
			if (h < 0.1) return false;
			px = (open > 0 ? cx + 1 : cx) + open * lift; py = (lo + hi) / 2;
			rot = open > 0 ? WALL_EAST : WALL_WEST;
			move = new Vector3f(0F, (float) (-0.5 * h), (float) (open * 0.1 * w));
		}
		// a text display holding one space is a flat rectangle an eighth of a block wide and a quarter tall; stretch it to the size wanted
		Transformation t = new Transformation(move, rot, new Vector3f((float) (8 * w), (float) (4 * h), 1F), NONE);
		if (!place(level, new Slot(key, 0), px, py, z, t, argb, seen)) return false;
		if (shafts) shaft(level, key, gx + 0.5, gy + 0.5, z, sunX, sunY, hit[0], window, depth, dye.getTextureDiffuseColor() & 0xFFFFFF, strength, seen);
		return true;
	}

	/**
	 * The shaft of coloured light hanging in the air between the glass and where it lands. It is made of flat sheets
	 * that run along the sun's ray: three end to end across the glass's width, growing fainter away from the window,
	 * and one edge-on to those, so the shaft shows from every side. Shafts from neighbouring panes line up into one beam.
	 */
	private void shaft(ClientLevel level, long key, double gx, double gy, double z, double sunX, double sunY, double length, boolean window, double depth, int rgb, double strength, Set<Slot> seen) {
		float rx = (float) -sunX, ry = (float) -sunY;                               // the way the light travels
		double from = 0.5, each = (length - from) / 3.0;
		if (each < 0.15) return;
		double base = 30 * (intensity / 100.0) * strength;
		Vector3f along = new Vector3f(rx, ry, 0F);
		// sheets lying across the glass (north-south), three in a row
		Vector3f acrossX = new Vector3f(0F, 0F, 1F), acrossZ = new Vector3f(-ry, rx, 0F);
		Quaternionf across = new Quaternionf().setFromNormalized(new Matrix3f(acrossX, along, acrossZ));
		for (int i = 0; i < 3; i++) {
			double mid = from + each * (i + 0.5);
			int alpha = (int) Math.min(255, base * (1.0 - 0.3 * i));
			Vector3f move = new Vector3f(acrossX).mul((float) (-0.1 * depth)).add(new Vector3f(along).mul((float) (-0.5 * each)));
			Transformation t = new Transformation(move, across, new Vector3f((float) (8 * depth), (float) (4 * each), 1F), NONE);
			place(level, new Slot(key, 1 + i), gx + rx * mid, gy + ry * mid, z, t, (alpha << 24) | rgb, seen);
		}
		// one sheet standing in the plane the sun moves in, as wide as the gap to the next pane's shaft
		double wide = Math.max(0.15, window ? Math.abs(rx) : Math.abs(ry)), whole = length - from, mid = from + whole / 2;
		Vector3f sideX = new Vector3f(ry, -rx, 0F), sideZ = new Vector3f(0F, 0F, 1F);
		Quaternionf side = new Quaternionf().setFromNormalized(new Matrix3f(sideX, along, sideZ));
		Vector3f move = new Vector3f(sideX).mul((float) (-0.1 * wide)).add(new Vector3f(along).mul((float) (-0.5 * whole)));
		Transformation t = new Transformation(move, side, new Vector3f((float) (8 * wide), (float) (4 * whole), 1F), NONE);
		place(level, new Slot(key, 4), gx + rx * mid, gy + ry * mid, z, t, ((int) Math.min(255, base * 0.8) << 24) | rgb, seen);
	}

	/** Puts one rectangle of light where it belongs, making it if it isn't there yet. */
	private boolean place(ClientLevel level, Slot slot, double x, double y, double z, Transformation t, int argb, Set<Slot> seen) {
		Display.TextDisplay e = patches.get(slot);
		if (e == null || e.isRemoved()) {
			e = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.LOAD);
			if (e == null) return false;
			e.setId(nextId--);
			e.snapTo(x, y, z);
			try { setText.invoke(e, Component.literal(" ")); setBrightness.invoke(e, Brightness.FULL_BRIGHT); } catch (ReflectiveOperationException ex) { return false; }
			level.addEntity(e);
			patches.put(slot, e);
		} else e.snapTo(x, y, z);
		try { setTransformation.invoke(e, t); setBackground.invoke(e, argb); } catch (ReflectiveOperationException ex) { return false; }
		seen.add(slot);
		return true;
	}

	private static boolean floorAt(ClientLevel level, BlockPos.MutableBlockPos p, double x, int y, int z) {
		int bx = (int) Math.floor(x);
		return level.getBlockState(p.set(bx, y, z)).isSolidRender() && !level.getBlockState(p.set(bx, y + 1, z)).isSolidRender();
	}

	private static boolean wallAt(ClientLevel level, BlockPos.MutableBlockPos p, int x, double y, int z, int open) {
		int by = (int) Math.floor(y);
		return level.getBlockState(p.set(x, by, z)).isSolidRender() && !level.getBlockState(p.set(x + open, by, z)).isSolidRender();
	}

	private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

	/**
	 * Walks from the middle of a block along a direction in the east-west / up-down plane (the plane the sun moves in).
	 * Returns null if it meets nothing solid, otherwise { distance, 0 if it entered the block sideways or 1 if from above or below, block x, block y }.
	 */
	private static double[] cast(ClientLevel level, int bx, int by, int bz, double dx, double dy, int maxCells) {
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		int cx = bx, cy = by, stepX = dx > 0 ? 1 : -1, stepY = dy > 0 ? 1 : -1;
		double tDeltaX = Math.abs(1.0 / dx), tDeltaY = Math.abs(dy) < 1.0E-9 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
		double tMaxX = 0.5 * tDeltaX, tMaxY = tDeltaY == Double.MAX_VALUE ? Double.MAX_VALUE : 0.5 * tDeltaY;
		for (int i = 0; i < maxCells; i++) {
			double t; int axis;
			if (tMaxX < tMaxY) { t = tMaxX; cx += stepX; tMaxX += tDeltaX; axis = 0; }
			else { t = tMaxY; cy += stepY; tMaxY += tDeltaY; axis = 1; }
			if (cy > level.getMaxY() || cy < level.getMinY()) return null;
			if (level.getBlockState(p.set(cx, cy, bz)).isSolidRender()) return new double[]{t, axis, cx, cy};
		}
		return null;
	}
}

package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.ItemElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import turniplabs.halplibe.helper.network.NetworkHandler;

import java.util.Random;

/**
 * The operating screen, vanilla grey, with a heart monitor and the patient's face in the corner.
 *  CHOOSE: open the skull, or go in through the eye (each greyed out without its tools).
 *  PICK:   the opened skull - pick one of four frayed links in its front lobe; each is another trade.
 *  STITCH: close up on that nerve - a needle swings across a bar; click (or space) with it in the green. Five
 *          stitches and the link holds. Three slips and you're into the core.
 *  TAP:    the head cut in half - click to tap the pick in with the mallet; stop with its tip in the green (right-
 *          click, or Enter). Past the bottom of the gauge is the core.
 *  SWEEP:  the pick swings to and fro - click with it in the green to cut each of four links. Three cut: Hollow;
 *          fewer, or stopped short of the green: nothing changes. Sweeping wide twice blinds that eye.
 *  DONE:   how it went; click to close.
 * Art: textures/gui/surgery_{pick,stitch,eye}.png (laid out as the concept mock-ups; the game draws the rest).
 */
@Environment(EnvType.CLIENT)
public class ScreenSurgery extends Screen {
	private static final int W = 256, H = 212;
	private static final int CHOOSE = 0, PICK = 1, STITCH = 2, TAP = 3, SWEEP = 4, DONE = 5;
	private static final int MX = 56, MY = 24, MW = 144, MH = 124;          // the skull / nerve view
	private static final int EX = 24, EY = 26;                             // the cut-open head
	private static final int[][] FRAYS = {{44, 22, 64, 30}, {28, 62, 40, 80}, {96, 70, 112, 58}, {80, 96, 98, 104}};
	private static final int[][] LINKS = {{84, 30, 96, 22}, {82, 44, 98, 40}, {86, 58, 100, 62}, {92, 16, 102, 30}};
	private static final double LO = 0.48, HI = 0.66;                       // where the pick's tip must stop
	private final int entity, x, y, z, profession, tools;
	private int sedated;
	private int state = CHOOSE;
	private final int[] targets = new int[4];
	private int target = -1, hover = -1;
	private int stitches, slips;
	private double green0, greenW, speed, phase;
	private double depth;
	private boolean shallow;
	private int cuts, wide, swings;
	private int bpm = 72, flash;
	private String[] result = {};
	private int resultColor = 0x404040;
	private final Random rand = new Random();
	private ItemElement items;
	private int left, top;
	private long start = System.nanoTime();

	public ScreenSurgery(int entity, int x, int y, int z, int profession, int sedated, int tools) {
		this.entity = entity; this.x = x; this.y = y; this.z = z;
		this.profession = Math.floorMod(profession, Villagers.PROFESSIONS.length);
		this.sedated = sedated; this.tools = tools;
		for (int i = 0, k = 0; i < Villagers.PROFESSIONS.length && k < 4; i++) if (i != this.profession) targets[k++] = i;
	}

	private static String name(int prof) {
		String p = Villagers.PROFESSIONS[prof];
		return Character.toUpperCase(p.charAt(0)) + p.substring(1);
	}

	@Override
	public void init() {
		super.init();
		items = new ItemElement(mc);
		left = (width - W) / 2;
		top = (height - H) / 2;
	}

	@Override
	public void tick() {
		super.tick();
		if (mc.thePlayer == null) { mc.displayScreen(null); return; }
		double dx = mc.thePlayer.x - (x + 0.5), dy = mc.thePlayer.y - (y + 0.5), dz = mc.thePlayer.z - (z + 0.5);
		if (dx * dx + dy * dy + dz * dz > 8 * 8) { mc.displayScreen(null); return; }
		if (flash > 0) flash--;
		if (state != DONE && --sedated <= 0) finish(new String[]{"It's waking up.", "You put the tools down."}, 0xA06020, -1, 0, 0);
		Entity e = mc.currentWorld != null ? mc.currentWorld.getEntityByID(entity) : null;
		if (state != DONE && (e == null || !e.isAlive())) mc.displayScreen(null);
	}

	private double secs() { return (System.nanoTime() - start) / 1.0E9; }

	// ---------- drawing helpers ----------
	private void rect(int rx, int ry, int rw, int rh, int c) { drawRect(left + rx, top + ry, left + rx + rw, top + ry + rh, c); }
	private void inset(int rx, int ry, int rw, int rh, int fill) {
		rect(rx, ry, rw, rh, fill); rect(rx, ry, rw, 1, 0xFF373737); rect(rx, ry, 1, rh, 0xFF373737);
		rect(rx, ry + rh - 1, rw, 1, 0xFFFFFFFF); rect(rx + rw - 1, ry, 1, rh, 0xFFFFFFFF);
	}
	private void panel() {
		rect(0, 0, W, H, 0xFF101014);
		rect(4, 4, 248, 204, 0xFFC6C6C6); rect(5, 5, 246, 1, 0xFFFFFFFF); rect(5, 5, 1, 202, 0xFFFFFFFF);
		rect(5, 206, 246, 1, 0xFF555555); rect(250, 5, 1, 202, 0xFF555555);
		rect(4, 4, 248, 1, 0xFF000000); rect(4, 207, 248, 1, 0xFF000000); rect(4, 4, 1, 204, 0xFF000000); rect(251, 4, 1, 204, 0xFF000000);
	}
	private void art(String name) {
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/" + name + ".png").bind();
		drawTexturedModalRect(left, top, 0, 0, W, H, 1.0 / 256.0, 1.0 / 256.0);
	}
	private void line(double x0, double y0, double x1, double y1, int c, int w) {
		int n = (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) + 1;
		for (int i = 0; i <= n; i++) {
			int px = (int) Math.round(x0 + (x1 - x0) * i / n), py = (int) Math.round(y0 + (y1 - y0) * i / n);
			rect(px, py, 1, w, c);
		}
	}
	private void text(String s, int tx, int ty, int c) { drawStringNoShadow(fontRenderer, s, left + tx, top + ty, c); }
	private void centered(String s, int ty, int c) { drawStringCenteredNoShadow(fontRenderer, s, left + W / 2, top + ty, c); }

	private void header(String title) {
		text(title, 12, 10, 0x404040);
		// the patient: its face, 2x
		inset(230, 6, 18, 18, 0xFF3C3C3C);
		mc.textureManager.loadTexture("/assets/btavillagers/textures/entity/villager/" + profession + ".png").bind();
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate(left + 231, top + 7, 0.0F).scale(2.0F, 2.0F, 1.0F);
		drawTexturedModalRect(0, 0, 8, 8, 8, 8, 1.0 / 64.0, 1.0 / 64.0);
		GLRenderer.popFrame();
		// the heart: a trace running across a little dark screen
		inset(188, 8, 40, 14, 0xFF080E0A);
		boolean flat = bpm <= 0;
		int col = flat ? 0xFFFF463C : 0xFF50FF78;
		double scroll = secs() * Math.max(bpm, 1) / 60.0 * 22.0;
		int prev = -1;
		for (int i = 0; i < 36; i++) {
			double t = ((i + scroll) * Math.max(bpm, 1) / 60.0) % 22.0;
			int yy = 18 - (flat ? 0 : t > 6 && t < 7 ? 6 : t > 7 && t < 8 ? -2 : t > 9 && t < 11 ? 1 : 0);
			if (prev >= 0) rect(190 + i, Math.min(prev, yy), 1, Math.abs(prev - yy) + 1, col);
			prev = yy;
		}
		String b = flat ? "flat" : bpm + " bpm";
		text(b, 184 - fontRenderer.stringWidth(b), 11, flat ? 0xAA1E1E : bpm < 100 ? 0x286E28 : 0xAA7814);
	}

	private void pips(int px, int py, int done, int total, int bad) {
		for (int i = 0; i < total; i++) {
			int bx = px + i * 10;
			inset(bx, py, 9, 9, i < done ? 0xFF3C4078 : i >= total - bad ? 0xFF783C3C : 0xFF464646);
			if (i < done) { line(bx + 2, py + 2, bx + 6, py + 6, 0xFFC8CEFA, 1); line(bx + 6, py + 2, bx + 2, py + 6, 0xFFC8CEFA, 1); }
		}
	}

	// ---------- the screens ----------
	@Override
	public void render(int mx, int my, float partialTick) {
		this.renderBackground();
		if (state == PICK) art("surgery_pick");
		else if (state == STITCH || (state == DONE && target >= 0)) art("surgery_stitch");
		else if (state == TAP || state == SWEEP || (state == DONE && target < 0 && depth > 0)) art("surgery_eye");
		else panel();
		if (flash > 0) rect(4, 4, 248, 204, (flash * 12 << 24) | 0xA01010);
		switch (state) {
			case CHOOSE: choose(mx, my); break;
			case PICK: pick(mx, my); break;
			case STITCH: stitch(); break;
			case TAP: case SWEEP: eye(); break;
			default: done(); break;
		}
		super.render(mx, my, partialTick);
		if (state == CHOOSE) {
			ItemStack[][] icons = {{new ItemStack(Surgery.boneSaw), new ItemStack(Surgery.suture)}, {new ItemStack(Surgery.orbitoclast), new ItemStack(Surgery.orbitoclast)}};
			for (int k = 0; k < 2; k++) {
				int by = 26 + k * 86;
				items.render(icons[k][0], left + 19, top + by + 7);
				if (k == 0) items.render(icons[k][1], left + 19, top + by + 27);
			}
		}
	}

	private boolean can(int k) { return k == 0 ? (tools & 3) == 3 : (tools & 4) != 0; }

	private void choose(int mx, int my) {
		header("Operating Table");
		String[][] lines = {
			{"Open the skull", "Bone Saw, a Suture", "A new trade:", "you choose which.", "Slow. Slip and cut the core."},
			{"Through the eye", "the Orbitoclast", "Hollow: calm, it follows", "you, it won't trade.", "Quick. Too deep and it dies."}};
		for (int k = 0; k < 2; k++) {
			int by = 26 + k * 86;
			boolean over = can(k) && over(mx, my, 12, by, 232, 80);
			inset(12, by, 232, 80, over ? 0xFF969696 : 0xFF8B8B8B);
			if (over) { rect(11, by - 1, 234, 1, 0xFFFFFFFF); rect(11, by + 80, 234, 1, 0xFFFFFFFF); rect(11, by - 1, 1, 82, 0xFFFFFFFF); rect(244, by - 1, 1, 82, 0xFFFFFFFF); }
			inset(18, by + 6, 18, 18, 0xFF8B8B8B);
			if (k == 0) inset(18, by + 26, 18, 18, 0xFF8B8B8B);
			text(lines[k][0], 44, by + 6, can(k) ? (over ? 0xFFFFFF : 0x282828) : 0x5A5A5A);
			text("Needs:", 44, by + 20, 0x505050); text(lines[k][1], 84, by + 20, can(k) ? 0x282828 : 0x962020);
			text("Does:", 44, by + 34, 0x505050); text(lines[k][2], 84, by + 34, 0x282828); text(lines[k][3], 84, by + 44, 0x282828);
			text(can(k) ? lines[k][4] : "You haven't the tools for it.", 44, by + 62, 0x961E1E);
		}
		int s = Math.max(0, sedated / 20);
		text("Sedative: " + s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60 + " left    Gloves: on", 12, 196, 0x286E28);
	}

	private int frayAt(int mx, int my) {
		for (int i = 0; i < 4; i++) {
			int[] f = FRAYS[i];
			int fx = MX + Math.min(f[0], f[2]) - 6, fy = MY + Math.min(f[1], f[3]) - 6;
			if (over(mx, my, fx, fy, Math.abs(f[2] - f[0]) + 13, Math.abs(f[3] - f[1]) + 13)) return i;
		}
		return -1;
	}

	private void pick(int mx, int my) {
		header("Operating Table");
		hover = frayAt(mx, my);
		if (hover >= 0) {                                                   // white corner brackets round it
			int[] f = FRAYS[hover];
			int bx = MX + Math.min(f[0], f[2]) - 4, by = MY + Math.min(f[1], f[3]) - 4, bw = Math.abs(f[2] - f[0]) + 9, bh = Math.abs(f[3] - f[1]) + 9;
			int[][] cs = {{bx, by, 1, 1}, {bx + bw, by, -1, 1}, {bx, by + bh, 1, -1}, {bx + bw, by + bh, -1, -1}};
			for (int[] c : cs) { line(c[0], c[1], c[0] + 3 * c[2], c[1], 0xFFFFFFFF, 1); line(c[0], c[1], c[0], c[1] + 3 * c[3], 0xFFFFFFFF, 1); }
		}
		centered("Front lobe: their trade.", MY + MH + 6, 0x404040);
		centered(hover >= 0 ? "Stitch it: " + name(profession) + " > " + name(targets[hover]) : "Pick a frayed link to stitch.", MY + MH + 18, hover >= 0 ? 0x286E28 : 0x5A5A5A);
		pips(W / 2 - 25, MY + MH + 32, 0, 5, 0);
	}

	private double cordY(int px) { return MY + 62 + 4.0 * (px - 26) / 92.0; }

	private void newStitch() {
		greenW = 0.2 - stitches * 0.02;
		green0 = 0.1 + rand.nextDouble() * (0.8 - greenW);
		speed = 2.2 + stitches * 0.45 + slips * 0.3;
		phase = rand.nextDouble() * Math.PI * 2;
	}

	private double needleAt() { return 0.5 + 0.5 * Math.sin(secs() * speed + phase); }

	private void stitch() {
		header("Operating Table");
		for (int i = 0; i < stitches; i++) {                                // each stitch: an X of dark thread over the join
			int sx = MX + 63 + i * 4; int sy = (int) cordY(63 + i * 4);
			line(sx - 2, sy - 4, sx + 2, sy + 4, 0xFF1E2254, 1); line(sx + 2, sy - 4, sx - 2, sy + 4, 0xFF1E2254, 1);
		}
		if (stitches < 5) {                                                // where the next one goes
			int nx = MX + 63 + stitches * 4, ny = (int) cordY(63 + stitches * 4);
			for (int t = 0; t < 360; t += 45) rect(nx + (int) Math.round(Math.cos(Math.toRadians(t)) * 4), ny + (int) Math.round(Math.sin(Math.toRadians(t)) * 4), 1, 1, 0xFFFFFFFF);
		}
		centered("Stitch the cord back together.", MY + MH + 6, 0x404040);
		int bx = W / 2 - 50, by = MY + MH + 19;
		inset(bx, by, 100, 8, 0xFF282828);
		rect(bx + 1 + (int) (98 * green0), by + 1, Math.max(2, (int) (98 * greenW)), 6, 0xFF46AA50);
		rect(bx + 1 + (int) (96 * needleAt()), by - 1, 2, 10, 0xFFFFFFFF);
		pips(W / 2 - 25, MY + MH + 32, stitches, 5, 0);
		if (slips > 0) text("Slips: " + slips + "/3", W / 2 + 32, MY + MH + 33, 0x961E1E);
	}

	private void eye() {
		header("Through the eye");
		// the pick, in over the eye under the brow, as deep as you've tapped it
		double ex = EX + 76.0, ey = EY + 47.0, dx = 0.9409, dy = -0.3387;
		double reach = state == SWEEP ? 14 + 30 * depth : 14 + 30 * depth;
		double swing = state == SWEEP ? Math.toRadians(sweepAngle()) : 0.0;
		double cx = dx * Math.cos(swing) - dy * Math.sin(swing), cy = dx * Math.sin(swing) + dy * Math.cos(swing);
		double tx = ex + cx * reach, ty = ey + cy * reach, hx = ex - dx * 46, hy = ey - dy * 46;
		line(hx, hy, tx, ty, 0xFF3C3E48, 2); line(hx, hy, tx, ty, 0xFFD6DCE6, 1);
		rect((int) hx - 2, (int) hy - 2, 5, 5, 0xFF787E8A); rect((int) hx - 1, (int) hy - 1, 3, 3, 0xFFC4CAD4);
		for (int i = 0; i < cuts && i < 4; i++) {                          // the links it's cut: gone dark
			int[] l = LINKS[i];
			line(EX + l[0], EY + l[1], EX + l[2], EY + l[3], 0xFF781E1E, 1);
			rect(EX + (l[0] + l[2]) / 2, EY + (l[1] + l[3]) / 2, 1, 1, 0xFF180A0E);
		}
		if (state == TAP) {
			int gx = 204, gy = 30, gh = 100;                               // the depth gauge
			inset(gx, gy, 12, gh, 0xFF1E1E1E);
			rect(gx + 1, gy + 1 + (int) ((gh - 2) * LO), 10, (int) ((gh - 2) * (HI - LO)), 0xFF3C9646);
			for (int k = 0; k < gh; k += 8) rect(gx + 1, gy + k, 3, 1, 0xFF787878);
			rect(gx - 2, gy + 1 + (int) ((gh - 2) * Math.min(1.0, depth)), 16, 2, 0xFFFFFFFF);
			text("Depth", gx + 6 - fontRenderer.stringWidth("Depth") / 2, gy + gh + 3, 0x404040);
			centered("Click: tap the mallet.", EY + 124 + 8, 0x404040);
			centered("Right-click: stop there and sweep.", EY + 124 + 20, 0x5A5A5A);
		} else {
			int ax = 214, ay = 92, r = 26;                                 // the sweep: an arc, green in the middle
			for (int t = -60; t <= 60; t += 3) {
				double a = Math.toRadians(t - 90);
				rect(ax + (int) (Math.cos(a) * r), ay + (int) (Math.sin(a) * r), 1, 1, Math.abs(t) <= 14 ? 0xFF3C9646 : 0xFF5A5A5A);
			}
			double a = Math.toRadians(sweepAngle() - 90);
			line(ax, ay, ax + Math.cos(a) * (r - 2), ay + Math.sin(a) * (r - 2), 0xFFFFFFFF, 1);
			rect(ax - 1, ay - 1, 3, 3, 0xFF282828);
			text("Sweep", ax - fontRenderer.stringWidth("Sweep") / 2, ay + 8, 0x404040);
			String c = "Cut: " + cuts + "/4";
			text(c, ax - fontRenderer.stringWidth(c) / 2, ay + 20, 0x961E1E);
			centered("Click with it in the green.", EY + 124 + 8, 0x404040);
			centered("Sweeps left: " + (4 - swings), EY + 124 + 20, 0x5A5A5A);
		}
	}

	private double sweepAngle() { return 60.0 * Math.sin(secs() * (2.4 + swings * 0.35) + phase); }

	private void done() {
		header(target >= 0 ? "Operating Table" : "Through the eye");
		if (target >= 0 && stitches >= 5) {                                // the link joined, a signal running along it
			line(MX + 67, MY + 63, MX + 77, MY + 64, 0xFFFFE26E, 3);
			int k = (int) (secs() * 40) % 92;
			rect(MX + 26 + k - 1, (int) cordY(26 + k) - 1, 3, 4, 0xFFFFFFD2);
		}
		int ly = (state == DONE && (target >= 0 || depth > 0)) ? MY + MH + 6 : 40;
		for (int i = 0; i < result.length; i++) centered(result[i], ly + i * 12, i == 0 ? resultColor : 0x404040);
		centered("Click to close.", 196, 0x707070);
	}

	private void finish(String[] lines, int color, int kind, int outcome, int value) {
		result = lines; resultColor = color; state = DONE;
		if (kind >= 0) NetworkHandler.sendToServer(new SurgeryMsg(entity, x, y, z, kind, outcome, value));
		if (kind >= 0 && outcome == SurgeryMsg.DIED) bpm = 0;
	}

	private boolean over(int mx, int my, int bx, int by, int bw, int bh) {
		return mx >= left + bx && mx < left + bx + bw && my >= top + by && my < top + by + bh;
	}

	private void click(String sound, float pitch) { mc.sndManager.playSound(sound, SoundCategory.GUI_SOUNDS, 1.0F, pitch); }

	private void act(boolean primary) {
		switch (state) {
			case STITCH: {
				double n = needleAt();
				if (n >= green0 && n <= green0 + greenW) {
					stitches++; bpm = Math.max(66, bpm - 4); click("random.click", 1.4F);
					if (stitches >= 5) finish(new String[]{"The link holds.", name(profession) + "  >  " + name(targets[target])}, 0x286E28, SurgeryMsg.SKULL, SurgeryMsg.OK, targets[target]);
					else newStitch();
				} else {
					slips++; bpm += 16; flash = 8; click("random.hurt", 1.6F);
					if (slips >= 3) finish(new String[]{"Your hand slips - into the core.", "Its heart stops on the table."}, 0xAA1E1E, SurgeryMsg.SKULL, SurgeryMsg.DIED, 0);
					else newStitch();
				}
				break;
			}
			case TAP:
				if (primary) {
					depth += 0.07 + rand.nextDouble() * 0.04; bpm += 4; click("random.click", 0.6F);
					if (depth > 0.86) { flash = 10; finish(new String[]{"Too deep. You hit the core.", "It doesn't wake."}, 0xAA1E1E, SurgeryMsg.EYE, SurgeryMsg.DIED, 0); }
				} else {
					shallow = depth < LO;
					state = SWEEP; phase = rand.nextDouble() * Math.PI * 2; click("random.click", 1.0F);
				}
				break;
			case SWEEP: {
				double a = sweepAngle();
				swings++;
				if (Math.abs(a) <= 14.0) { cuts++; click("random.click", 1.3F); }
				else { wide++; bpm += 10; flash = 6; click("random.hurt", 1.4F); }
				if (swings >= 4) {
					if (shallow || cuts < 3) finish(new String[]{shallow ? "Not deep enough." : "Swept short.", "Nothing changes - and it", "will remember you did it."}, 0xA06020, SurgeryMsg.EYE, SurgeryMsg.NOTHING, 0);
					else finish(new String[]{"Hollow.", "Calm now. It will follow you.", wide >= 2 ? "Swept wide: blind in that eye." : "Bruised eyes, for a week."}, 0x6A3A9A, SurgeryMsg.EYE, SurgeryMsg.OK, wide >= 2 ? 1 : 0);
				}
				break;
			}
			default: break;
		}
	}

	@Override
	public void mouseClicked(int mx, int my, int button) {
		super.mouseClicked(mx, my, button);
		switch (state) {
			case CHOOSE:
				if (button != 0) return;
				for (int k = 0; k < 2; k++) {
					if (!can(k) || !over(mx, my, 12, 26 + k * 86, 232, 80)) continue;
					click("random.click", 1.0F);
					if (k == 0) state = PICK;
					else { state = TAP; depth = 0.0; bpm = 78; }
				}
				return;
			case PICK: {
				if (button != 0) return;
				int f = frayAt(mx, my);
				if (f < 0) return;
				target = f; state = STITCH; bpm = 84; click("random.click", 1.0F); newStitch();
				return;
			}
			case DONE: mc.displayScreen(null); return;
			default: act(button == 0);
		}
	}

	@Override
	public void keyPressed(char c, int key, int mx, int my) {
		if (key == 1) { mc.displayScreen(null); return; }
		if (c == ' ') { if (state == STITCH || state == SWEEP || state == TAP) act(true); return; }
		if (key == 28 && state == TAP) { act(false); return; }                // Enter: stop and sweep
		super.keyPressed(c, key, mx, my);
	}

	@Override public boolean isPauseScreen() { return false; }
}

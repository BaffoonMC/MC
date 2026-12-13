package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Screen;

/**
 * Reading a note: "You found a note:" over a torn sheet of parchment (tools/note_art.py), the message scrawled on it
 * in ink - each letter a little off the line, as if written in a hurry - and signed further down, off to the right.
 * Click anywhere, or press Esc, to put it away.
 */
@Environment(EnvType.CLIENT)
public class ScreenSpheristNote extends Screen {
	private static final int W = 236, H = 172;                  // the sheet, as drawn into the texture
	private static final int INK = 0x2A1A10, INK2 = 0x3A2416;
	private final String[] lines;
	private final int which;

	public ScreenSpheristNote(int which) {
		super();
		this.which = which;
		this.lines = SpheristNotes.NOTES[Math.floorMod(which, SpheristNotes.count())];
	}

	@Override public boolean isPauseScreen() { return false; }

	/** Writes s in ink, by hand: every letter jogged a pixel or so up or down, the line wandering a little. */
	private void scrawl(String s, int x, int y, int seed) {
		int cx = x;
		for (int i = 0; i < s.length(); i++) {
			String ch = String.valueOf(s.charAt(i));
			int h = (seed * 31 + i * 17) * 0x9E3779B1;
			int dy = ((h >>> 28) % 3) - 1 + (int) Math.round(Math.sin((i + seed) * 0.45) * 0.8);
			drawStringNoShadow(fontRenderer, ch, cx, y + dy, ((h >>> 24) & 3) == 0 ? INK2 : INK);
			cx += fontRenderer.stringWidth(ch) + (((h >>> 20) & 7) == 0 ? 1 : 0);
		}
	}

	/** Breaks a line into pieces no wider than maxW, at spaces. */
	private java.util.List<String> wrap(String line, int maxW) {
		java.util.List<String> out = new java.util.ArrayList<>();
		StringBuilder cur = new StringBuilder();
		for (String word : line.split(" ")) {
			String tryLine = cur.length() == 0 ? word : cur + " " + word;
			if (cur.length() > 0 && fontRenderer.stringWidth(tryLine) > maxW) { out.add(cur.toString()); cur = new StringBuilder(word); }
			else cur = new StringBuilder(tryLine);
		}
		out.add(cur.toString());
		return out;
	}

	@Override
	public void render(int mx, int my, float partialTick) {
		renderBackground();
		int left = (width - W) / 2, top = (height - H) / 2 + 8;
		drawStringCenteredShadow(fontRenderer, "You found a note:", width / 2, top - 16, 0xE0B040);
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/spherist_note.png").bind();
		drawTexturedModalRect(left, top, 0, 0, W, H);
		// written as big as the sheet allows: the largest hand at which the whole note still fits
		java.util.List<String> body = null, sign = new java.util.ArrayList<>();
		for (String line : lines) if (line.startsWith(">")) sign.add(line.substring(1));
		float k = 1.0F;
		for (float kk : new float[]{1.6F, 1.45F, 1.3F, 1.15F, 1.0F}) {
			int maxW = (int) ((W - 40) / kk);
			java.util.List<String> b = new java.util.ArrayList<>();
			for (int i = 0; i < lines.length; i++) {
				if (lines[i].startsWith(">")) continue;
				if (lines[i].isEmpty()) { b.add(""); continue; }
				java.util.List<String> parts = wrap(lines[i], maxW - (i == 0 ? 0 : 6));
				for (int j = 0; j < parts.size(); j++) b.add((i == 0 ? "" : j == 0 ? "\u0001" : "\u0002") + parts.get(j));
			}
			int h = 0;
			for (String l : b) h += l.isEmpty() ? 6 : 12;
			body = b; k = kk;
			if ((h + 8 + sign.size() * 12) * kk <= H - 30) break;
		}
		net.minecraft.client.render.renderer.GLRenderer.pushFrame();
		net.minecraft.client.render.renderer.GLRenderer.modelM4f().translate(left + 14, top + 13, 0.0F).scale(k, k, 1.0F);
		int y = 0, n = 0;
		for (String l : body) {
			if (l.isEmpty()) { y += 6; n++; continue; }
			int indent = l.charAt(0) == '\u0001' ? 6 : l.charAt(0) == '\u0002' ? 6 : 0;
			String t = indent > 0 ? l.substring(1) : l;
			scrawl(t, indent, y, which * 7 + n++);
			y += 12;
		}
		int inner = (int) ((W - 28) / k), sy = Math.max(y + 6, (int) ((H - 30) / k) - sign.size() * 12);
		for (String l : sign) {                                               // the sign-off: lower down, to the right
			scrawl(l, inner - fontRenderer.stringWidth(l), sy, which * 7 + n++);
			sy += 12;
		}
		net.minecraft.client.render.renderer.GLRenderer.popFrame();
		drawStringCenteredShadow(fontRenderer, "(click to put it away)", width / 2, top + H + 6, 0x9A8A70);
		super.render(mx, my, partialTick);
	}

	@Override
	public void mouseClicked(int mx, int my, int button) {
		mc.displayScreen(null);
	}
}

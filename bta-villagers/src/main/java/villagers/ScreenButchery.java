package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.ItemElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import turniplabs.halplibe.helper.network.NetworkHandler;

/**
 * The butchery window: the body's state across the top, the flay cut as the big button,
 * and the six organs below it - each one clickable once the body is open far enough.
 * Drawn from plain rectangles like the trading window, with the real organ items as icons.
 */
@Environment(EnvType.CLIENT)
public class ScreenButchery extends Screen {
	private static final int W = 196, H = 148;
	private static final String[] STAGES = {"Empty", "Whole", "Skinned", "Flayed", "Opened", "Skeleton"};
	private static final String[] ROTS = {"Fresh", "Bloated", "Rotting", "Decayed"};
	private final int x, y, z, kind;
	private int stage, rot, organs;
	private ItemElement items;
	private int left, top;
	private String status = "";

	public ScreenButchery(int x, int y, int z, int stage, int rot, int organs, int kind) {
		this.x = x; this.y = y; this.z = z; this.kind = kind;
		this.stage = stage; this.rot = rot; this.organs = organs;
	}

	public void refresh(int hx, int hy, int hz, int stage, int rot, int organs) {
		if (hx != x || hy != y || hz != z) return;
		this.stage = stage; this.rot = rot; this.organs = organs;
		if (stage == 5) status = "Nothing left but clean bone.";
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
		if (dx * dx + dy * dy + dz * dz > 8 * 8) mc.displayScreen(null);
	}

	private boolean organTaken(int i) { return (organs & (1 << i)) != 0; }

	private boolean organReady(int i) { return stage >= 1 && stage <= 4 && stage >= Flaying.ORGAN_MIN_STAGE[i] && !organTaken(i); }

	private boolean over(int mx, int my, int bx, int by, int bw, int bh) {
		return mx >= left + bx && mx < left + bx + bw && my >= top + by && my < top + by + bh;
	}

	private void button(int bx, int by, int bw, int bh, boolean live, boolean hovered) {
		drawRect(left + bx, top + by, left + bx + bw, top + by + bh, 0xFF000000);
		int fill = !live ? 0xFF2A2A2A : hovered ? 0xFF6A3A3A : 0xFF3C3C3C;
		drawRect(left + bx + 1, top + by + 1, left + bx + bw - 1, top + by + bh - 1, fill);
		drawRect(left + bx + 1, top + by + 1, left + bx + bw - 1, top + by + 2, !live ? 0xFF333333 : hovered ? 0xFFA06A6A : 0xFF6A6A6A);
	}

	private static final int FLAY_X = 8, FLAY_Y = 34, FLAY_W = 180, FLAY_H = 20;
	private static final int ORG_Y = 60, ORG_H = 24, ORG_W = 88;

	private int orgX(int i) { return 8 + (i % 2) * (ORG_W + 4); }
	private int orgY(int i) { return ORG_Y + (i / 2) * (ORG_H + 2); }

	@Override
	public void render(int mx, int my, float partialTick) {
		drawRect(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF000000);
		drawRect(left, top, left + W, top + H, 0xFF555555);
		drawRect(left, top, left + W - 2, top + H - 2, 0xFFFFFFFF);
		drawRect(left + 2, top + 2, left + W - 2, top + H - 2, 0xFFC6C6C6);

		drawStringCenteredNoShadow(fontRenderer, kind == 1 ? "Butchery - Cow" : "Butchery - Villager", left + W / 2, top + 6, 0x404040);
		String state = STAGES[Math.min(stage, 5)] + (stage >= 1 && stage <= 4 ? " - " + ROTS[rot & 3] : "");
		drawStringCenteredNoShadow(fontRenderer, state, left + W / 2, top + 18, rot >= 2 && stage >= 1 && stage <= 4 ? 0x6A7A30 : 0x804040);

		boolean canFlay = stage >= 1 && stage <= 4;
		String flayLabel = stage == 4 ? "Strip to the bone" : stage >= 1 && stage <= 3 ? "Flay (" + STAGES[stage] + " > " + STAGES[stage + 1] + ")" : "-";
		button(FLAY_X, FLAY_Y, FLAY_W, FLAY_H, canFlay, canFlay && over(mx, my, FLAY_X, FLAY_Y, FLAY_W, FLAY_H));
		drawStringCenteredNoShadow(fontRenderer, flayLabel, left + W / 2, top + FLAY_Y + 6, canFlay ? 0xF0E0E0 : 0x707070);

		for (int i = 0; i < 6; i++) {
			boolean live = organReady(i);
			int bx = orgX(i), by = orgY(i);
			button(bx, by, ORG_W, ORG_H, live, live && over(mx, my, bx, by, ORG_W, ORG_H));
			String name = Flaying.ORGANS[i].substring(0, 1).toUpperCase() + Flaying.ORGANS[i].substring(1);
			String label = organTaken(i) ? "Taken" : live ? name : stage == 5 ? "-" : name;
			int col = organTaken(i) ? 0x606060 : live ? 0xF0E0E0 : 0x8A8A8A;
			drawStringNoShadow(fontRenderer, label, left + bx + 24, top + by + 8, col);
		}

		if (!status.isEmpty()) drawStringCenteredNoShadow(fontRenderer, status, left + W / 2, top + H - 12, 0x604040);
		super.render(mx, my, partialTick);

		for (int i = 0; i < 6; i++) {
			if (organTaken(i)) continue;
			ItemStack icon = new ItemStack(rot >= 2 ? (kind == 1 ? Flaying.cowOrganRotten[i] : Flaying.organRotten[i])
				: (kind == 1 ? Flaying.cowOrgan[i] : Flaying.organ[i]), 1);
			items.render(icon, left + orgX(i) + 4, top + orgY(i) + 4);
		}
	}

	@Override
	public void mouseClicked(int mx, int my, int button) {
		super.mouseClicked(mx, my, button);
		if (button != 0) return;
		if (stage >= 1 && stage <= 4 && over(mx, my, FLAY_X, FLAY_Y, FLAY_W, FLAY_H)) {
			mc.sndManager.playSound("random.click", SoundCategory.GUI_SOUNDS, 1.0F, 1.0F);
			NetworkHandler.sendToServer(new ButcherMsg(x, y, z, 0));
			return;
		}
		for (int i = 0; i < 6; i++) {
			if (!over(mx, my, orgX(i), orgY(i), ORG_W, ORG_H)) continue;
			if (!organReady(i)) {
				status = organTaken(i) ? "That one is already out." :
					stage < Flaying.ORGAN_MIN_STAGE[i] ? "Flay deeper to reach the " + Flaying.ORGANS[i] + "." : "";
				return;
			}
			mc.sndManager.playSound("random.click", SoundCategory.GUI_SOUNDS, 1.0F, 1.0F);
			NetworkHandler.sendToServer(new ButcherMsg(x, y, z, 1 + i));
			return;
		}
	}

	@Override
	public void keyPressed(char c, int key, int mx, int my) {
		if (key == 1 || c == 'e' || c == 'E') { mc.displayScreen(null); return; }
		super.keyPressed(c, key, mx, my);
	}

	@Override public boolean isPauseScreen() { return false; }
}

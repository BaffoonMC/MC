package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.LightIndexHelper;

/**
 * The blimp plan, unrolled: the parchment with the cult's blimp drawn across it in red ink (tools/blimp_plan_art.py),
 * and written on it here - each part's name by its leader line with what it takes under it (the items themselves, and
 * how many), the workbench grid filled in with how the parts go together, and the cult's own note in the margin.
 * Click anywhere, or press Esc, to roll it up.
 */
@Environment(EnvType.CLIENT)
public class ScreenBlimpPlan extends Screen {
	private static final int W = 248, H = 168;                  // the sheet, as drawn into the texture
	private static final int INK = 0x80201A, INK2 = 0x5A140E;

	@Override public boolean isPauseScreen() { return false; }

	private static ItemStack st(Item it, int n) { return it == null ? null : new ItemStack(it, n); }
	private static ItemStack st(net.minecraft.core.block.Block<?> b, int n) { return new ItemStack(b, n); }

	private void item(ItemStack s, int x, int y) {
		if (s == null) return;
		try {
			ItemModel m = (ItemModel) ItemModelDispatcher.getInstance().getDispatch(s.getItem());
			Lighting.enableInventoryLight();
			m.renderGui(GLRenderer.getTessellator(), null, s, x, y, LightIndexHelper.lightIndex2i(15, 15), 1.0F);
			Lighting.disable();
			m.renderItemOverlayIntoGUI(GLRenderer.getTessellator(), fontRenderer, mc.textureManager, s, x, y, null, 1.0F);
		} catch (Throwable ignored) {
		}
	}

	private void callout(int left, int top, int x, int y, String name, ItemStack... parts) {
		drawStringNoShadow(fontRenderer, name, left + x, top + y, INK);
		for (int i = 0; i < parts.length; i++) item(parts[i], left + x + i * 18, top + y + 10);
	}

	@Override
	public void render(int mx, int my, float partialTick) {
		renderBackground();
		int left = (width - W) / 2, top = (height - H) / 2 - 6;
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/blimp_plan.png").bind();
		drawTexturedModalRect(left, top, 0, 0, W, H);
		String title = "Plan of the Sky-Ship";
		drawStringNoShadow(fontRenderer, title, left + 128 - fontRenderer.stringWidth(title) / 2, top + 8, INK2);
		// what each part takes (tools/blimp_plan_art.py CALLOUTS)
		callout(left, top, 8, 22, "Envelope", st(Blocks.WOOL, 8), st(Items.STRING, 1));
		callout(left, top, 170, 24, "Fins, rigging", st(Items.LEATHER, 2), st(Items.STRING, 3));
		callout(left, top, 8, 94, "Engine", st(Items.INGOT_STEEL, 4), st(Items.INGOT_IRON, 4), st(Items.DUST_REDSTONE, 1));
		callout(left, top, 170, 94, "Gondola", st(Blocks.PLANKS_OAK, 5), st(Items.LEATHER, 1));
		// and how they go together, in the grid (GRID: 97, 108, cells of 18)
		ItemStack[] grid = {
			st(Items.LEATHER, 1), st(Flaying.blimpEnvelope, 1), st(Items.LEATHER, 1),
			st(Items.STRING, 1), st(Flaying.blimpPlan, 1), st(Items.STRING, 1),
			st(Flaying.blimpEngine, 1), st(Flaying.blimpGondola, 1), st(Items.STRING, 1)};
		for (int i = 0; i < 9; i++) item(grid[i], left + 98 + (i % 3) * 18, top + 109 + (i / 3) * 18);
		drawStringNoShadow(fontRenderer, "For the harvest.", left + 8, top + 134, INK2);
		drawStringNoShadow(fontRenderer, "Burn if taken.", left + 8, top + 145, INK2);
		drawStringCenteredShadow(fontRenderer, "Make each part at a workbench, then the blimp as drawn.", width / 2, top + H + 4, 0xC8B89A);
		drawStringCenteredShadow(fontRenderer, "The plan stays on the bench. (click to roll it up)", width / 2, top + H + 15, 0x9A8A70);
		super.render(mx, my, partialTick);
	}

	@Override
	public void mouseClicked(int mx, int my, int button) {
		mc.displayScreen(null);
	}
}

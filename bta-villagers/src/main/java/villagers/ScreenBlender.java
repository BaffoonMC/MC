package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.container.ScreenFurnace;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.player.inventory.container.ContainerInventory;

/** The furnace's screen, dressed as the Flesh Blender: carcass in, redstone to power it, paste out. */
@Environment(EnvType.CLIENT)
public class ScreenBlender extends ScreenFurnace {
	private final TileEntityFurnace blender;

	public ScreenBlender(ContainerInventory inventory, TileEntityFurnace blender) {
		super(inventory, blender);
		this.blender = blender;
	}

	@Override
	protected void drawGuiContainerForegroundLayer() {
		I18n t = I18n.getInstance();
		drawStringNoShadow(fontRenderer, t.translateKey(TileEntityBlender.TITLE), 52, 6, 0x404040);
		drawStringNoShadow(fontRenderer, t.translateKey("gui.furnace.label.inventory"), 8, ySize - 96 + 2, 0x404040);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTick) {
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/blender.png").bind();
		int x = (width - xSize) / 2, y = (height - ySize) / 2;
		drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
		if (blender.isBurning()) {                                     // the power spark drains as the redstone runs out
			int l = blender.getBurnTimeRemainingScaled(12);
			drawTexturedModalRect(x + 56, y + 36 + 12 - l, 176, 12 - l, 14, l + 2);
		}
		int k = blender.getCookProgressScaled(24);
		drawTexturedModalRect(x + 79, y + 34, 176, 14, k + 1, 16);
	}
}

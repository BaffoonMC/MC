package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Material;

/**
 * The innermost blocks of a Foam cell. Solid to walk on, but drawn as a patch of the cell's smooth
 * curved skin rather than as a cube - so they must not hide the faces of whatever lies behind them.
 */
public class BlockLogicFoamSkin extends BlockLogic {
	public BlockLogicFoamSkin(Block<?> block, Material material) {
		super(block, material);
	}

	@Override
	public boolean isSolidRender() {
		return false;
	}
}

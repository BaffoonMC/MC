package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Materials;

/** The villager flesh blocks: soft, squelching building blocks. Their looks are in models/block/flesh/. */
public class BlockLogicFlesh extends BlockLogic {
	public BlockLogicFlesh(Block<?> block) {
		super(block, Materials.SPONGE);
	}
}

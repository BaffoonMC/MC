package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicRotatable;
import net.minecraft.core.block.material.Materials;

/** The stitched villager face: placed like a pumpkin, looking back at whoever put it down. */
public class BlockLogicFleshFace extends BlockLogicRotatable {
	public BlockLogicFleshFace(Block<?> block) {
		super(block, Materials.SPONGE);
	}
}

package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import org.useless.dragonfly.models.block.StaticBlockModel;

/** The lying body: one model per rot level and facing - models/block/flay/carcass_{rot}_{facing}.json. */
@Environment(EnvType.CLIENT)
public class BlockModelCarcass extends BlockModelGeneric<BlockLogicCarcass> {
	private final StaticBlockModel[][] states = new StaticBlockModel[4][4];

	public BlockModelCarcass(Block<BlockLogicCarcass> block, String base, String prefix) {
		super(block, BlockModelDispatcher.loadDataModel(base + prefix + "_0_0"));
		for (int r = 0; r < 4; r++)
			for (int k = 0; k < 4; k++)
				states[r][k] = BlockModelDispatcher.loadDataModel(base + prefix + "_" + r + "_" + k).asModel();
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		return states[(data >> 2) & 3][data & 3];
	}
}

package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import org.useless.dragonfly.models.block.StaticBlockModel;

/** Four stains, chosen by meta: models/block/flay/blood_splat_{0..3}.json. */
@Environment(EnvType.CLIENT)
public class BlockModelBloodSplat extends BlockModelGeneric<BlockLogicBloodSplat> {
	private final StaticBlockModel[] stains = new StaticBlockModel[4];

	public BlockModelBloodSplat(Block<BlockLogicBloodSplat> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "blood_splat_0"));
		for (int i = 0; i < 4; i++) stains[i] = BlockModelDispatcher.loadDataModel(base + "blood_splat_" + i).asModel();
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		return stains[data & 3];
	}
}

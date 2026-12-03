package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import org.useless.dragonfly.models.block.StaticBlockModel;

/** The cauldron's looks: empty, or water/broth at three levels - models/block/cauldron/. */
@Environment(EnvType.CLIENT)
public class BlockModelCauldron extends BlockModelGeneric<BlockLogicCauldron> {
	private final StaticBlockModel empty;
	private final StaticBlockModel[] waterLvl = new StaticBlockModel[4];
	private final StaticBlockModel[] brothLvl = new StaticBlockModel[4];

	public BlockModelCauldron(Block<BlockLogicCauldron> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "empty"));
		empty = BlockModelDispatcher.loadDataModel(base + "empty").asModel();
		for (int l = 1; l <= 3; l++) {
			waterLvl[l] = BlockModelDispatcher.loadDataModel(base + "water_" + l).asModel();
			brothLvl[l] = BlockModelDispatcher.loadDataModel(base + "broth_" + l).asModel();
		}
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		int lvl = BlockLogicCauldron.water(data);
		if (lvl == 0) return empty;
		return BlockLogicCauldron.filling(data) > 0 ? brothLvl[lvl] : waterLvl[lvl];
	}
}

package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.useless.dragonfly.models.block.StaticBlockModel;

/**
 * The meat hook: empty ironwork, a hung body at each flay stage and rot level, or the skeleton.
 * Models: flay/hook_0_{f}, flay/hook_{1..4}_{rot}_{f}, flay/hook_5_{f}; the stage and rot come from the tile entity.
 */
@Environment(EnvType.CLIENT)
public class BlockModelMeatHook extends BlockModelGeneric<BlockLogicMeatHook> {
	private static final int EYE = 5; // index in Flaying.ORGANS
	private final StaticBlockModel[] empty = new StaticBlockModel[4];
	private final StaticBlockModel[] skeleton = new StaticBlockModel[4];
	private final StaticBlockModel[][][][] hung = new StaticBlockModel[5][4][4][2]; // [stage][rot][facing][eyes taken]

	public BlockModelMeatHook(Block<BlockLogicMeatHook> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "hook_0_0"));
		for (int k = 0; k < 4; k++) {
			empty[k] = BlockModelDispatcher.loadDataModel(base + "hook_0_" + k).asModel();
			skeleton[k] = BlockModelDispatcher.loadDataModel(base + "hook_5_" + k).asModel();
			for (int st = 1; st <= 4; st++)
				for (int r = 0; r < 4; r++) {
					hung[st][r][k][0] = BlockModelDispatcher.loadDataModel(base + "hook_" + st + "_" + r + "_" + k).asModel();
					hung[st][r][k][1] = BlockModelDispatcher.loadDataModel(base + "hook_" + st + "_" + r + "_" + k + "_ne").asModel();
				}
		}
	}

	@Override
	public StaticBlockModel getModel(WorldSource world, TilePosc pos) {
		int k = world.getBlockData(pos) & 3;
		TileEntity t = world.getTileEntity(pos);
		if (t instanceof TileEntityMeatHook) {
			TileEntityMeatHook h = (TileEntityMeatHook) t;
			if (h.stage >= 1 && h.stage <= 4) return hung[h.stage][h.rot & 3][k][h.organTaken(EYE) ? 1 : 0];
			if (h.stage == 5) return skeleton[k];
		}
		return empty[k];
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		return empty[data & 3];
	}
}

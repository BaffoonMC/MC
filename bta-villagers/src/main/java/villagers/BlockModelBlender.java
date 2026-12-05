package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import org.useless.dragonfly.models.block.StaticBlockModel;

/** The Flesh Blender, turned to face its front, empty when idle and churning full when running: models/block/blender/. */
@Environment(EnvType.CLIENT)
public class BlockModelBlender extends BlockModelGeneric<BlockLogicBlender> {
	private static final String[] SIDES = {"north", "south", "west", "east"};   // the game's direction ids 2..5
	private final StaticBlockModel[] idle = new StaticBlockModel[4], active = new StaticBlockModel[4];

	public BlockModelBlender(Block<BlockLogicBlender> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "idle_south"));
		for (int i = 0; i < 4; i++) {
			idle[i] = BlockModelDispatcher.loadDataModel(base + "idle_" + SIDES[i]).asModel();
			active[i] = BlockModelDispatcher.loadDataModel(base + "active_" + SIDES[i]).asModel();
		}
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		int dir = data & 7;
		int i = dir >= 2 && dir <= 5 ? dir - 2 : 1;              // anything else (the item in hand): south
		return (BlockLogicBlender.running(data) ? active : idle)[i];
	}
}

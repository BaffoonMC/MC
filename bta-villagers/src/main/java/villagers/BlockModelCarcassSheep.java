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

/** The dead sheep's looks: woolly in its own colour (the wool hides the rot), or bare at four rot levels. */
@Environment(EnvType.CLIENT)
public class BlockModelCarcassSheep extends BlockModelGeneric<BlockLogicCarcassSheep> {
	private final StaticBlockModel[][] bare = new StaticBlockModel[4][4];    // [rot][facing]
	private final StaticBlockModel[][] wool = new StaticBlockModel[16][4];   // [color][facing]

	public BlockModelCarcassSheep(Block<BlockLogicCarcassSheep> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "sheepcarcassw_0_0"));
		for (int f = 0; f < 4; f++) {
			for (int r = 0; r < 4; r++)
				bare[r][f] = BlockModelDispatcher.loadDataModel(base + "sheepcarcass_" + r + "_" + f).asModel();
			for (int c = 0; c < 16; c++)
				wool[c][f] = BlockModelDispatcher.loadDataModel(base + "sheepcarcassw_" + c + "_" + f).asModel();
		}
	}

	@Override
	public StaticBlockModel getModel(WorldSource world, TilePosc pos) {
		int data = world.getBlockData(pos);
		TileEntity t = world.getTileEntity(pos);
		if (t instanceof TileEntityFleece && ((TileEntityFleece) t).woolly)
			return wool[((TileEntityFleece) t).color & 15][data & 3];
		return bare[(data >> 2) & 3][data & 3];
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		return wool[0][data & 3];
	}
}

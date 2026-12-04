package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import org.useless.dragonfly.models.block.StaticBlockModel;

/** The stitched face, turned to whichever side it looks out of - models/block/flesh/face_{side}.json. */
@Environment(EnvType.CLIENT)
public class BlockModelFleshFace extends BlockModelGeneric<BlockLogicFleshFace> {
	private final StaticBlockModel north, south, west, east;

	public BlockModelFleshFace(Block<BlockLogicFleshFace> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "face_south"));
		north = BlockModelDispatcher.loadDataModel(base + "face_north").asModel();
		south = BlockModelDispatcher.loadDataModel(base + "face_south").asModel();
		west = BlockModelDispatcher.loadDataModel(base + "face_west").asModel();
		east = BlockModelDispatcher.loadDataModel(base + "face_east").asModel();
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		switch (data & 7) {            // the game's direction ids: 2 north, 3 south, 4 west, 5 east
			case 2: return north;
			case 4: return west;
			case 5: return east;
			default: return south;      // south, and in the hand
		}
	}
}

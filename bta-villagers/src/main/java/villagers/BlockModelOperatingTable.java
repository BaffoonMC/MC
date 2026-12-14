package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.core.block.Block;
import org.useless.dragonfly.models.block.StaticBlockModel;

/** The Operating Table, run along the way it was placed: models/block/surgery/table_{north,south,west,east}. */
@Environment(EnvType.CLIENT)
public class BlockModelOperatingTable extends BlockModelGeneric<BlockLogicOperatingTable> {
	private static final String[] SIDES = {"north", "south", "west", "east"};   // the game's direction ids 2..5
	private final StaticBlockModel[] facing = new StaticBlockModel[4];

	public BlockModelOperatingTable(Block<BlockLogicOperatingTable> block, String base) {
		super(block, BlockModelDispatcher.loadDataModel(base + "table_south"));
		for (int i = 0; i < 4; i++) facing[i] = BlockModelDispatcher.loadDataModel(base + "table_" + SIDES[i]).asModel();
	}

	@Override
	public StaticBlockModel getModelFromData(int data) { return facing[BlockLogicOperatingTable.facing(data) - 2]; }
}

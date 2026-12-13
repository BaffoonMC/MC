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
	/** The villager carcass only: a body that knows who it was is drawn in its own skin, by key (see TileEntityBody). */
	private final java.util.Map<String, StaticBlockModel[]> bodies = new java.util.HashMap<>();
	private static final String[] BODY_KEYS = {"v0", "v1", "v2", "v3", "v4", "c0", "c1", "c2", "bp",
		"d0b", "d0m", "d1b", "d1m", "d2b", "d2m", "d3b", "d3m", "d4b", "d4m"};

	public BlockModelCarcass(Block<BlockLogicCarcass> block, String base, String prefix) {
		super(block, BlockModelDispatcher.loadDataModel(base + prefix + "_0_0"));
		for (int r = 0; r < 4; r++)
			for (int k = 0; k < 4; k++)
				states[r][k] = BlockModelDispatcher.loadDataModel(base + prefix + "_" + r + "_" + k).asModel();
		if (prefix.equals("carcass"))
			for (String key : BODY_KEYS) {
				StaticBlockModel[] m = new StaticBlockModel[4];
				for (int k = 0; k < 4; k++) m[k] = BlockModelDispatcher.loadDataModel(base + "carcass_body_" + key + "_" + k).asModel();
				bodies.put(key, m);
			}
	}

	@Override
	public StaticBlockModel getModel(net.minecraft.core.world.WorldSource world, net.minecraft.core.world.pos.TilePosc pos) {
		int data = world.getBlockData(pos);
		net.minecraft.core.block.entity.TileEntity t = world.getTileEntity(pos);
		if (t instanceof TileEntityBody) {                           // carried or set down: the body it was, in its own skin
			String key = ((TileEntityBody) t).skinKey();
			StaticBlockModel[] m = key == null ? null : bodies.get(key);
			if (m != null) return m[data & 3];
		}
		return getModelFromData(data);
	}

	@Override
	public StaticBlockModel getModelFromData(int data) {
		return states[(data >> 2) & 3][data & 3];
	}
}

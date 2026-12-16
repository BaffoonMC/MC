package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.item.Item;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.type.WorldType;
import turniplabs.halplibe.helper.BlockBuilder;

/**
 * The Grid: a black void, a glowing green floor ruled into cells (brighter every eighth line) running off to the
 * edge of sight, and smooth shapes - spheres, cones, cubes, cylinders - standing about on it. The 3D Glasses take you
 * there and back. In it, you're seen from behind (GridView), and your body is smooth, rounded, shaded
 * (SmoothEntityModel): the one thing in the world that isn't blocks.
 */
public final class Grid {
	private Grid() {}

	public static final int FLOOR_Y = 63;
	public static Block<BlockLogic> floor, floorX, floorZ, floorXZ;
	public static Item glasses;
	public static Biome biome;
	public static WorldType type;
	public static Dimension dim;

	static void register(String mod, int blockStart, int itemStart, java.util.function.IntUnaryOperator freeBlock, java.util.function.IntUnaryOperator freeItem) {
		int b = freeBlock.applyAsInt(blockStart);
		floor = tile(mod, "grid_floor", b);
		floorX = tile(mod, "grid_floor_x", b = freeBlock.applyAsInt(b + 1));
		floorZ = tile(mod, "grid_floor_z", b = freeBlock.applyAsInt(b + 1));
		floorXZ = tile(mod, "grid_floor_xz", b = freeBlock.applyAsInt(b + 1));
		glasses = new ItemGlasses3D(mod + ".glasses_3d", mod + ":item/glasses_3d", freeItem.applyAsInt(itemStart));
		biome = net.minecraft.core.world.biome.Biomes.register(mod + ":grid", new BiomeGrid(mod + ".grid"));
		type = net.minecraft.core.world.type.WorldTypes.register(mod + ":grid", new WorldTypeGrid("worldType." + mod + ".grid"));
		Dimension d = new Dimension(mod + ".grid", Dimension.OVERWORLD, 1.0F, null, type);
		for (int id = 3; id < 64; id++) {                             // the next free number (ids must stay contiguous)
			try { Dimension.registerDimension(id, d); d.id = id; dim = d; break; } catch (IllegalArgumentException taken) {}
		}
		System.out.println("[btavillagers] Grid: floor " + floor.id() + ".." + floorXZ.id() + ", glasses " + glasses.id + ", dimension " + (dim == null ? "NOT registered" : dim.id));
	}

	private static Block<BlockLogic> tile(String mod, String name, int id) {
		return new BlockBuilder(mod).setHardness(-1.0F).setResistance(6000000.0F).setLuminance(15)
			.setBlockSound(net.minecraft.core.sound.BlockSounds.GLASS)
			.build(name, name, id, bl -> new BlockLogic(bl, Materials.STONE));
	}

	/** Which floor tile goes at x, z: the cell lines, and every eighth one bright. */
	static int floorAt(int x, int z) {
		boolean mx = Math.floorMod(x, 8) == 0, mz = Math.floorMod(z, 8) == 0;
		return (mx && mz ? floorXZ : mx ? floorX : mz ? floorZ : floor).id();
	}

	private static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }

	/** Shapes for a chunk: about one in three gets one, at a set place, of a set kind and size. */
	static void decorate(World world, Chunk chunk) {
		if (world == null || world.isClientSide || chunk == null) return;
		long h = mix(world.getRandomSeed() ^ (chunk.pos.x * 341873128712L) ^ (chunk.pos.z * 132897987541L));
		if ((h & 7) > 2) return;
		int kind = (int) ((h >>> 3) & 3);
		double x = (chunk.pos.x << 4) + 2 + ((h >>> 8) & 11), z = (chunk.pos.z << 4) + 2 + ((h >>> 12) & 11);
		float size = MobGridShape.baseSize(kind) * (0.75F + ((h >>> 16) & 15) / 20.0F);
		MobGridShape s = new MobGridShape(world);
		s.setShape(kind, size);
		s.moveTo(x + 0.5, FLOOR_Y + 1 + (kind == MobGridShape.SPHERE ? 0.0 : 0.0), z + 0.5, (float) ((h >>> 20) & 359), 0.0F);
		world.entityJoinedWorld(s);
	}

	/** Arriving: stood on the floor, where you were (scaled like the Nether). */
	static void arrive(Entity e) {
		e.moveTo(e.x, FLOOR_Y + 1 + e.heightOffset + 0.01, e.z, e.yRot, 0.0F);
	}
}

package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.pos.TilePos;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Puts villages into the world: called as each overworld chunk finishes decorating, it builds whatever part of a
 * village falls in that chunk. Villages sit in grassy biomes, about one per 1024 x 1024 blocks.
 */
public final class VillageGen {
	private VillageGen() {}

	private static final Set<Biome> BIOMES = new HashSet<>();
	static {
		Biome[] b = {Biomes.OVERWORLD_PLAINS, Biomes.OVERWORLD_GRASSLANDS, Biomes.OVERWORLD_MEADOW, Biomes.OVERWORLD_SHRUBLAND,
			Biomes.OVERWORLD_OUTBACK_GRASSY, Biomes.OVERWORLD_CAATINGA_PLAINS, Biomes.OVERWORLD_RETRO,
			Biomes.OVERWORLD_LEGACY_PLAINS, Biomes.OVERWORLD_LEGACY_SAVANNA, Biomes.OVERWORLD_LEGACY_SHRUBLAND};
		for (Biome x : b) if (x != null) BIOMES.add(x);
	}

	/** Whether a village may stand here. */
	public static VillagePlan.BiomeCheck biomes(World world) {
		return (x, z) -> {
			Biome b = world.getBiomeProvider().getBiome(x, 64, z);
			return b != null && BIOMES.contains(b);
		};
	}

	/** Recently used village plans, by world seed and region (working one out takes a few biome lookups). */
	private static final Map<String, VillagePlan[]> PLANS = new LinkedHashMap<String, VillagePlan[]>(64, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<String, VillagePlan[]> e) { return size() > 256; }
	};

	public static VillagePlan plan(World world, int rx, int rz) {
		long seed = world.getRandomSeed();
		String key = seed + ":" + rx + ":" + rz;
		synchronized (PLANS) {
			VillagePlan[] p = PLANS.get(key);
			if (p == null) PLANS.put(key, p = new VillagePlan[]{VillagePlan.of(seed, rx, rz, biomes(world))});
			return p[0];
		}
	}

	public static VillagePlan nearest(World world, int x, int z) {
		return VillagePlan.nearest(world.getRandomSeed(), x, z, 6, biomes(world));
	}

	public static VillagePlan nearestAbandoned(World world, int x, int z) {
		return VillagePlan.nearest(world.getRandomSeed(), x, z, 10, biomes(world), true);
	}

	/** Builds this chunk's part of a village, if it has one. */
	public static void decorate(Chunk chunk) {
		World world = chunk.world;
		if (world == null || world.isClientSide || world.dimension != Dimension.OVERWORLD) return;
		int cx = chunk.pos.x(), cz = chunk.pos.z();
		VillagePlan plan = plan(world, VillagePlan.regionOf(cx), VillagePlan.regionOf(cz));
		if (plan == null || Math.abs(cx - plan.chunkX) > 1 || Math.abs(cz - plan.chunkZ) > 1) return;
		try {
			VillageBuilder.buildChunk(plan, cx, cz, new WorldSite(world));
		} catch (Throwable t) {
			Villagers.LOG.error("Villagers: couldn't build the village part in chunk " + cx + ", " + cz, t);
		}
	}

	private static final Map<String, Block<?>> BLOCKS = new HashMap<>();

	static Block<?> block(String field) {
		synchronized (BLOCKS) {
			if (BLOCKS.containsKey(field)) return BLOCKS.get(field);
			Block<?> b = null;
			try {
				Field f = Blocks.class.getField(field);
				b = (Block<?>) f.get(null);
			} catch (Exception e) {
				Villagers.LOG.warn("Villagers: no block called " + field + " for the villages");
			}
			BLOCKS.put(field, b);
			return b;
		}
	}

	/** Not ground: what grows or lies on top of it, or tree trunks. */
	private static boolean cover(Material m) {
		return m == Materials.AIR || m == Materials.LEAVES || m == Materials.PLANT || m == Materials.TOP_SNOW || m == Materials.DECORATION
			|| m == Materials.VEGETABLE || m == Materials.CACTUS || m == Materials.WEB || m == Materials.FIRE || m == Materials.WOOD
			|| m == Materials.TOP_ASH;
	}

	private static boolean wet(Material m) { return m == Materials.WATER || m == Materials.LAVA || m == Materials.ICE; }

	static final class WorldSite implements VillageBuilder.Site {
		private final World world;
		private final TilePos pos = new TilePos();

		WorldSite(World world) { this.world = world; }

		private Material material(int x, int y, int z) {
			pos.set(x, y, z);
			Block<?> b = world.getBlockType(pos);
			return b == null ? Materials.AIR : b.getMaterial();
		}

		@Override public int ground(int x, int z) {
			for (int y = Math.min(world.getHeightValue(x, z) + 1, 255); y > 1; y--) {
				Material m = material(x, y, z);
				if (cover(m)) continue;
				return wet(m) ? WATER : y;
			}
			return WATER;
		}

		@Override public boolean solid(int x, int y, int z) {
			Material m = material(x, y, z);
			return !cover(m) && !wet(m) || m == Materials.WOOD;
		}

		@Override public void place(int x, int y, int z, String field, int meta) {
			if (y < 1 || y > 255) return;
			Block<?> b = field.equals("AIR") ? null : block(field);
			if (b == null && !field.equals("AIR")) return;
			world.setBlockTypeData(new TilePos(x, y, z), b == null ? Blocks.AIR : b, meta);
		}

		@Override public boolean air(int x, int y, int z) { return material(x, y, z) == Materials.AIR; }

		@Override public void note(int x, int y, int z) {
			net.minecraft.core.block.entity.TileEntity t = world.getTileEntity(x, y, z);
			if (!(t instanceof net.minecraft.core.block.entity.TileEntityChest)) return;
			net.minecraft.core.item.ItemStack note = ItemSpheristNote.random(world.rand);
			net.minecraft.core.block.entity.TileEntityChest c = (net.minecraft.core.block.entity.TileEntityChest) t;
			if (note != null) c.setItem(world.rand.nextInt(c.getContainerSize()), note);
		}

		@Override public void impale(double x, double y, double z, float yaw, int face, boolean mouth) {
			MobImpaled.plant(world, x, y, z, yaw, face, mouth);
		}

		@Override public void corpse(double x, double y, double z, float yaw, int face, int rot) {
			MobCorpse.lay(world, 0, x, y, z, yaw, rot, 0, false, 0, face);
		}

		@Override public void cultist(double x, double y, double z) {
			MobCultist c = new MobCultist(world);
			c.setPos(x, y, z);
			c.spawnInit();
			c.setRank(MobCultist.ACOLYTE);
			c.setPersistent();
			world.entityJoinedWorld(c);
		}

		@Override public void bearer(double x, double y, double z) {
			MobBearer b = new MobBearer(world);                    // it brings its own rider on its first tick
			b.setPos(x, y, z);
			b.spawnInit();
			world.entityJoinedWorld(b);
		}

		@Override public void blood(int x, int z, int stain) {
			if (Flaying.bloodSplat == null) return;
			int g = ground(x, z);
			if (g == WATER || material(x, g + 1, z) != Materials.AIR || !world.isBlockNormalCube(new TilePos(x, g, z))) return;
			world.setBlockTypeData(new TilePos(x, g + 1, z), Flaying.bloodSplat, (stain & 3) | 4);   // old, dried: it stays
		}

		@Override public void spawn(double x, double y, double z, int profession) {
			if (profession < 0) {
				MobDefendor d = new MobDefendor(world);
				d.setPos(x, y, z);
				d.spawnInit();
				world.entityJoinedWorld(d);
			} else {
				MobVillager v = new MobVillager(world);
				v.setPos(x, y, z);
				v.spawnInit();
				v.setSkinVariant(profession % Villagers.PROFESSIONS.length);
				world.entityJoinedWorld(v);
			}
		}
	}
}

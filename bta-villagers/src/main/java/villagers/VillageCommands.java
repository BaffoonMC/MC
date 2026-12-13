package villagers;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;

/**
 * /locate village (or villager): finds the nearest village and gives its coordinates and distance; with cheats or
 * op, it also takes you there. /locate village info only gives the coordinates. /locate abandoned does the same for
 * the villages the cult has emptied (and drops you on the road just outside, to walk in).
 */
public final class VillageCommands {
	private VillageCommands() {}

	public static void register(CommandDispatcher<CommandSource> dispatcher) {
		Command<CommandSource> go = c -> locate(c.getSource(), true);
		Command<CommandSource> look = c -> locate(c.getSource(), false);
		Command<CommandSource> goAbandoned = c -> locateAbandoned(c.getSource(), true);
		Command<CommandSource> lookAbandoned = c -> locateAbandoned(c.getSource(), false);
		for (String name : new String[]{"abandoned", "abandoned_village", "abandonedvillage"}) {
			dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("locate")
				.then(ArgumentBuilderLiteral.<CommandSource>literal(name).executes(goAbandoned)
					.then(ArgumentBuilderLiteral.<CommandSource>literal("info").executes(lookAbandoned))));
		}
		for (String name : new String[]{"village", "villager", "villages"}) {
			dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("locate")
				.then(ArgumentBuilderLiteral.<CommandSource>literal(name).executes(go)
					.then(ArgumentBuilderLiteral.<CommandSource>literal("info").executes(look))));
		}
	}

	/** /locate abandoned: the nearest village the cult has emptied, and (with cheats) a trip to its edge. */
	private static int locateAbandoned(CommandSource source, boolean teleport) {
		World world = source.getWorld();
		if (world == null || world.dimension != Dimension.OVERWORLD) {
			source.sendMessage("Abandoned villages are only in the Overworld.");
			return 0;
		}
		TilePosc at = source.getBlockCoordinates();
		int x = at == null ? 0 : at.x(), z = at == null ? 0 : at.z();
		VillagePlan v = VillageGen.nearestAbandoned(world, x, z);
		if (v == null) {
			source.sendMessage("No abandoned village found within about 10000 blocks.");
			return 0;
		}
		int vx = v.centerX(), vz = v.centerZ();
		int dist = (int) Math.round(Math.sqrt((double) (vx - x) * (vx - x) + (double) (vz - z) * (vz - z)));
		source.sendMessage("Nearest abandoned village: " + vx + ", " + vz + " (" + dist + " blocks away)");
		Player player = source.getSender();
		if (teleport && player != null) {
			if (!source.hasAdmin()) {
				source.sendMessage("Teleporting there needs cheats on (or op on a server).");
			} else {
				int tz = v.chunkZ * 16 + 8 + 30;             // out on the road to the south, so you walk in to it
				int y = world.getHeightValue(vx, tz);
				source.teleportPlayerToPos(player, vx + 0.5, y + 1 + player.heightOffset, tz + 0.5);
				source.sendMessage("You arrive on the road in. It is very quiet.");
			}
		}
		return 1;
	}

	private static int locate(CommandSource source, boolean teleport) {
		World world = source.getWorld();
		if (world == null || world.dimension != Dimension.OVERWORLD) {
			source.sendMessage("Villages are only in the Overworld.");
			return 0;
		}
		TilePosc at = source.getBlockCoordinates();
		int x = at == null ? 0 : at.x(), z = at == null ? 0 : at.z();
		VillagePlan v = VillageGen.nearest(world, x, z);
		if (v == null) {
			source.sendMessage("No village found within about 6000 blocks.");
			return 0;
		}
		int vx = v.centerX(), vz = v.centerZ();
		int dist = (int) Math.round(Math.sqrt((double) (vx - x) * (vx - x) + (double) (vz - z) * (vz - z)));
		source.sendMessage("Nearest village: " + vx + ", " + vz + " (" + dist + " blocks away)" + (v.abandoned ? " - abandoned" : ""));
		Player player = source.getSender();
		if (teleport && player != null) {
			if (!source.hasAdmin()) {
				source.sendMessage("Teleporting there needs cheats on (or op on a server).");
			} else {
				int tz = v.chunkZ * 16 + 15;                 // on the path just south of the well
				int y = world.getHeightValue(vx, tz);
				source.teleportPlayerToPos(player, vx + 0.5, y + 1 + player.heightOffset, tz + 0.5);
				source.sendMessage("Teleported to the village.");
			}
		}
		return 1;
	}
}

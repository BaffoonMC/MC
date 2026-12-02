package worldedit;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentTypeInteger;
import com.mojang.brigadier.builder.ArgumentBuilderLiteral;
import com.mojang.brigadier.builder.ArgumentBuilderRequired;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.core.net.command.CommandManager;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.command.arguments.ArgumentTypeBlock;
import net.minecraft.core.net.command.helpers.BlockInput;
import net.minecraft.core.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** The //commands: selections, shapes, and undo. */
public class WeCommands implements CommandManager.CommandRegistry {

	/** refuse edits bigger than this many blocks, so a typo can't eat a world */
	private static final int MAX_BLOCKS = 300_000;
	private static final int MAX_RADIUS = 64;
	private static final int UNDO_LEVELS = 10;

	private static class Session {
		int[] p1, p2;
		final ArrayDeque<ArrayList<int[]>> undo = new ArrayDeque<>();
	}

	private static final Map<String, Session> SESSIONS = new HashMap<>();

	private static Session session(CommandSource s) {
		String key = s.getSender() != null ? s.getSender().username : "console";
		return SESSIONS.computeIfAbsent(key, k -> new Session());
	}

	@Override
	public void register(CommandDispatcher<CommandSource> dispatcher) {
		// the classic double-slash spellings: chat strips one slash, so the
		// literal each command registers under starts with the second one
		dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("/pos1").executes(pos(true)));
		dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("/pos2").executes(pos(false)));
		dispatcher.register(withBlock("/set", ctx -> set(ctx, block(ctx))));
		dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("/replace")
			.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("from", ArgumentTypeBlock.block())
				.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("to", ArgumentTypeBlock.block())
					.executes(ctx -> replace(ctx)))));
		dispatcher.register(withBlock("/walls", ctx -> walls(ctx, block(ctx))));
		dispatcher.register(withBlockRadius("/sphere", ctx -> sphere(ctx, false)));
		dispatcher.register(withBlockRadius("/hsphere", ctx -> sphere(ctx, true)));
		dispatcher.register(withCyl("/cyl", false));
		dispatcher.register(withCyl("/hcyl", true));
		dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("/undo").executes(WeCommands::undo));

		// the same commands spelled out under /we, in case a chat screen
		// swallows the double slash
		dispatcher.register(ArgumentBuilderLiteral.<CommandSource>literal("we")
			.then(ArgumentBuilderLiteral.<CommandSource>literal("pos1").executes(pos(true)))
			.then(ArgumentBuilderLiteral.<CommandSource>literal("pos2").executes(pos(false)))
			.then(subWithBlock("set", ctx -> set(ctx, block(ctx))))
			.then(ArgumentBuilderLiteral.<CommandSource>literal("replace")
				.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("from", ArgumentTypeBlock.block())
					.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("to", ArgumentTypeBlock.block())
						.executes(ctx -> replace(ctx)))))
			.then(subWithBlock("walls", ctx -> walls(ctx, block(ctx))))
			.then(subWithBlockRadius("sphere", ctx -> sphere(ctx, false)))
			.then(subWithBlockRadius("hsphere", ctx -> sphere(ctx, true)))
			.then(subWithCyl("cyl", false))
			.then(subWithCyl("hcyl", true))
			.then(ArgumentBuilderLiteral.<CommandSource>literal("undo").executes(WeCommands::undo)));
	}

	// ---------- tree helpers ----------

	private static ArgumentBuilderLiteral<CommandSource> withBlock(String name, Command<CommandSource> cmd) {
		return ArgumentBuilderLiteral.<CommandSource>literal(name)
			.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("block", ArgumentTypeBlock.block()).executes(cmd));
	}

	private static ArgumentBuilderLiteral<CommandSource> subWithBlock(String name, Command<CommandSource> cmd) {
		return withBlock(name, cmd);
	}

	private static ArgumentBuilderLiteral<CommandSource> withBlockRadius(String name, Command<CommandSource> cmd) {
		return ArgumentBuilderLiteral.<CommandSource>literal(name)
			.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("block", ArgumentTypeBlock.block())
				.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("radius", ArgumentTypeInteger.integer()).executes(cmd)));
	}

	private static ArgumentBuilderLiteral<CommandSource> subWithBlockRadius(String name, Command<CommandSource> cmd) {
		return withBlockRadius(name, cmd);
	}

	private static ArgumentBuilderLiteral<CommandSource> withCyl(String name, boolean hollow) {
		return ArgumentBuilderLiteral.<CommandSource>literal(name)
			.then(ArgumentBuilderRequired.<CommandSource, BlockInput>argument("block", ArgumentTypeBlock.block())
				.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("radius", ArgumentTypeInteger.integer())
					.executes(ctx -> cyl(ctx, hollow, 1))
					.then(ArgumentBuilderRequired.<CommandSource, Integer>argument("height", ArgumentTypeInteger.integer())
						.executes(ctx -> cyl(ctx, hollow, ctx.getArgument("height", Integer.class))))));
	}

	private static ArgumentBuilderLiteral<CommandSource> subWithCyl(String name, boolean hollow) {
		return withCyl(name, hollow);
	}

	private static BlockInput block(CommandContext<CommandSource> ctx) {
		return ctx.getArgument("block", BlockInput.class);
	}

	// ---------- commands ----------

	private static Command<CommandSource> pos(boolean first) {
		return ctx -> {
			CommandSource src = ctx.getSource();
			var tp = src.getBlockCoordinates();
			int[] p = { tp.x(), tp.y(), tp.z() };
			Session s = session(src);
			if (first) s.p1 = p; else s.p2 = p;
			src.sendMessage("Position " + (first ? "1" : "2") + " set to " + p[0] + ", " + p[1] + ", " + p[2]
				+ (s.p1 != null && s.p2 != null ? "  (" + selSize(s) + " blocks selected)" : ""));
			return 1;
		};
	}

	private static long selSize(Session s) {
		long dx = Math.abs(s.p1[0] - s.p2[0]) + 1L;
		long dy = Math.abs(s.p1[1] - s.p2[1]) + 1L;
		long dz = Math.abs(s.p1[2] - s.p2[2]) + 1L;
		return dx * dy * dz;
	}

	private static boolean needSelection(CommandSource src, Session s) {
		if (s.p1 == null || s.p2 == null) {
			src.sendMessage("Make a selection first: stand at one corner, //pos1, other corner, //pos2.");
			return true;
		}
		if (selSize(s) > MAX_BLOCKS) {
			src.sendMessage("Selection is " + selSize(s) + " blocks - the limit is " + MAX_BLOCKS + ".");
			return true;
		}
		return false;
	}

	private static int set(CommandContext<CommandSource> ctx, BlockInput block) {
		CommandSource src = ctx.getSource();
		Session s = session(src);
		if (needSelection(src, s)) return 0;
		World w = src.getWorld();
		ArrayList<int[]> undo = new ArrayList<>();
		int n = 0;
		for (int x = Math.min(s.p1[0], s.p2[0]); x <= Math.max(s.p1[0], s.p2[0]); x++)
			for (int y = Math.min(s.p1[1], s.p2[1]); y <= Math.max(s.p1[1], s.p2[1]); y++)
				for (int z = Math.min(s.p1[2], s.p2[2]); z <= Math.max(s.p1[2], s.p2[2]); z++)
					n += place(w, x, y, z, block.getBlockId(), block.getMetadata(), undo);
		finish(src, s, undo, n);
		return n;
	}

	private static int replace(CommandContext<CommandSource> ctx) {
		CommandSource src = ctx.getSource();
		BlockInput from = ctx.getArgument("from", BlockInput.class);
		BlockInput to = ctx.getArgument("to", BlockInput.class);
		Session s = session(src);
		if (needSelection(src, s)) return 0;
		World w = src.getWorld();
		ArrayList<int[]> undo = new ArrayList<>();
		int n = 0;
		for (int x = Math.min(s.p1[0], s.p2[0]); x <= Math.max(s.p1[0], s.p2[0]); x++)
			for (int y = Math.min(s.p1[1], s.p2[1]); y <= Math.max(s.p1[1], s.p2[1]); y++)
				for (int z = Math.min(s.p1[2], s.p2[2]); z <= Math.max(s.p1[2], s.p2[2]); z++)
					if (w.getBlockId(x, y, z) == from.getBlockId())
						n += place(w, x, y, z, to.getBlockId(), to.getMetadata(), undo);
		finish(src, s, undo, n);
		return n;
	}

	private static int walls(CommandContext<CommandSource> ctx, BlockInput block) {
		CommandSource src = ctx.getSource();
		Session s = session(src);
		if (needSelection(src, s)) return 0;
		World w = src.getWorld();
		int x0 = Math.min(s.p1[0], s.p2[0]), x1 = Math.max(s.p1[0], s.p2[0]);
		int y0 = Math.min(s.p1[1], s.p2[1]), y1 = Math.max(s.p1[1], s.p2[1]);
		int z0 = Math.min(s.p1[2], s.p2[2]), z1 = Math.max(s.p1[2], s.p2[2]);
		ArrayList<int[]> undo = new ArrayList<>();
		int n = 0;
		for (int x = x0; x <= x1; x++)
			for (int y = y0; y <= y1; y++)
				for (int z = z0; z <= z1; z++)
					if (x == x0 || x == x1 || z == z0 || z == z1)
						n += place(w, x, y, z, block.getBlockId(), block.getMetadata(), undo);
		finish(src, s, undo, n);
		return n;
	}

	private static int sphere(CommandContext<CommandSource> ctx, boolean hollow) {
		CommandSource src = ctx.getSource();
		BlockInput block = block(ctx);
		int r = ctx.getArgument("radius", Integer.class);
		if (r < 1 || r > MAX_RADIUS) { src.sendMessage("Radius must be 1-" + MAX_RADIUS + "."); return 0; }
		var tp = src.getBlockCoordinates();
		int cx = tp.x(), cy = tp.y(), cz = tp.z();
		World w = src.getWorld();
		double outer = (r + 0.5) * (r + 0.5), inner = (r - 0.5) * (r - 0.5);
		ArrayList<int[]> undo = new ArrayList<>();
		int n = 0;
		for (int x = -r; x <= r; x++)
			for (int y = -r; y <= r; y++)
				for (int z = -r; z <= r; z++) {
					double d = x * x + y * y + z * z;
					if (d > outer) continue;
					if (hollow && d < inner) continue;
					n += place(w, cx + x, cy + y, cz + z, block.getBlockId(), block.getMetadata(), undo);
				}
		finish(src, s(srcKey(src)), undo, n);
		return n;
	}

	private static int cyl(CommandContext<CommandSource> ctx, boolean hollow, int height) {
		CommandSource src = ctx.getSource();
		BlockInput block = block(ctx);
		int r = ctx.getArgument("radius", Integer.class);
		if (r < 1 || r > MAX_RADIUS) { src.sendMessage("Radius must be 1-" + MAX_RADIUS + "."); return 0; }
		if (height < 1) height = 1;
		if (height > 128) height = 128;
		var tp = src.getBlockCoordinates();
		int cx = tp.x(), cy = tp.y(), cz = tp.z();
		World w = src.getWorld();
		double outer = (r + 0.5) * (r + 0.5), inner = (r - 0.5) * (r - 0.5);
		ArrayList<int[]> undo = new ArrayList<>();
		int n = 0;
		for (int x = -r; x <= r; x++)
			for (int z = -r; z <= r; z++) {
				double d = x * x + z * z;
				if (d > outer) continue;
				if (hollow && d < inner) continue;
				for (int y = 0; y < height; y++)
					n += place(w, cx + x, cy + y, cz + z, block.getBlockId(), block.getMetadata(), undo);
			}
		finish(src, s(srcKey(src)), undo, n);
		return n;
	}

	private static int undo(CommandContext<CommandSource> ctx) {
		CommandSource src = ctx.getSource();
		Session s = session(src);
		ArrayList<int[]> last = s.undo.pollFirst();
		if (last == null) { src.sendMessage("Nothing to undo."); return 0; }
		World w = src.getWorld();
		for (int i = last.size() - 1; i >= 0; i--) {
			int[] e = last.get(i);
			w.setBlockAndMetadataWithNotify(e[0], e[1], e[2], e[3], e[4]);
		}
		src.sendMessage("Undid " + last.size() + " blocks. (" + s.undo.size() + " more undo levels)");
		return last.size();
	}

	// ---------- plumbing ----------

	private static String srcKey(CommandSource src) {
		return src.getSender() != null ? src.getSender().username : "console";
	}

	private static Session s(String key) {
		return SESSIONS.computeIfAbsent(key, k -> new Session());
	}

	/** change one block, remembering what it was; returns 1 if changed */
	private static int place(World w, int x, int y, int z, int id, int meta, ArrayList<int[]> undo) {
		if (undo.size() >= MAX_BLOCKS) return 0;
		int oldId = w.getBlockId(x, y, z);
		int oldMeta = w.getBlockMetadata(x, y, z);
		if (oldId == id && oldMeta == meta) return 0;
		undo.add(new int[]{ x, y, z, oldId, oldMeta });
		w.setBlockAndMetadataWithNotify(x, y, z, id, meta);
		return 1;
	}

	private static void finish(CommandSource src, Session s, ArrayList<int[]> undo, int n) {
		if (n > 0) {
			s.undo.addFirst(undo);
			while (s.undo.size() > UNDO_LEVELS) s.undo.pollLast();
		}
		src.sendMessage(n + " blocks changed." + (n > 0 ? " //undo to revert." : ""));
		if (undo.size() >= MAX_BLOCKS) src.sendMessage("Stopped at the " + MAX_BLOCKS + "-block safety limit.");
	}
}

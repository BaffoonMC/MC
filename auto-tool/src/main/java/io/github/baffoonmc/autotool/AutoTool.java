package io.github.baffoonmc.autotool;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Switches to the best hotbar tool when you start breaking a block. Saved in config/auto_tool.properties. */
public final class AutoTool implements ClientModInitializer {
	public static boolean enabled = true;

	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("auto_tool.properties"); }

	@Override
	public void onInitializeClient() {
		Properties p = new Properties();
		try {
			if (Files.exists(file())) try (Reader r = Files.newBufferedReader(file())) { p.load(r); }
			enabled = !"false".equalsIgnoreCase(p.getProperty("enabled", "true").trim());
		} catch (Exception ignored) {
		}
		save();
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("enabled", String.valueOf(enabled));
		try (Writer w = Files.newBufferedWriter(file())) {
			p.store(w, "Auto Tool: true or false (also in game: Options > Controls)");
		} catch (Exception ignored) {
		}
	}

	/** Picks the hotbar slot that breaks this block fastest (and gets its drops), if it beats what is in hand. */
	public static void pick(Player player, BlockState state) {
		if (!enabled || player == null || state == null || player.isCreative() || player.isSpectator() || state.isAir()) return;
		Inventory inv = player.getInventory();
		int current = inv.getSelectedSlot();
		boolean needsTool = state.requiresCorrectToolForDrops();
		int best = current;
		float bestScore = score(inv.getItem(current), state, needsTool);
		for (int i = 0; i < 9; i++) {
			if (i == current) continue;
			ItemStack s = inv.getItem(i);
			if (s.isEmpty() || nearlyBroken(s)) continue;
			float sc = score(s, state, needsTool);
			if (sc > bestScore + 0.01f) { best = i; bestScore = sc; }
		}
		if (best != current) inv.setSelectedSlot(best);
	}

	/** Breaking speed, with a big bonus for a tool that gets the block's drops where the block needs one. */
	private static float score(ItemStack s, BlockState state, boolean needsTool) {
		if (s.isEmpty()) return needsTool ? 0 : 1;
		float speed = s.getDestroySpeed(state);
		if (needsTool && s.isCorrectToolForDrops(state)) speed += 1000;
		if (nearlyBroken(s)) speed = Math.min(speed, 0.5f);
		return speed;
	}

	/** Leave tools with only a couple of uses left alone, so they don't get broken by accident. */
	private static boolean nearlyBroken(ItemStack s) {
		return s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() <= 2;
	}
}

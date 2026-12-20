package io.github.baffoonmc.chestsorter.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * All four actions are done with ordinary inventory clicks (the same ones you'd make by hand),
 * so they work in single player and on any server, with nothing installed on the server.
 */
public final class ChestActions {
	public static final int SORT = 0;
	public static final int TAKE_ALL = 1;
	public static final int DEPOSIT_ALL = 2;
	public static final int QUICK_STACK = 3;

	private ChestActions() {
	}

	/**
	 * Only real, unrenamed containers. Server menus (shops, vote menus...) are chest windows too,
	 * but they have custom titles, and clicking through them could buy things.
	 */
	public static boolean supports(Screen screen) {
		if (!(screen instanceof AbstractContainerScreen<?> s)) {
			return false;
		}
		AbstractContainerMenu menu = s.getMenu();
		if (!(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu)) {
			return false;
		}
		return screen.getTitle().getContents() instanceof TranslatableContents t && t.getKey().startsWith("container.");
	}

	public static void run(AbstractContainerMenu menu, int action) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.gameMode == null || !menu.getCarried().isEmpty()) {
			return;
		}
		Inventory inv = player.getInventory();
		switch (action) {
			case SORT -> sort(mc, menu, player, inv);
			case TAKE_ALL -> {
				for (int i = 0; i < menu.slots.size(); i++) {
					Slot slot = menu.slots.get(i);
					if (slot.container != inv && slot.hasItem()) {
						click(mc, menu, player, i, ContainerInput.QUICK_MOVE);
					}
				}
			}
			case DEPOSIT_ALL, QUICK_STACK -> {
				Set<Item> inChest = new HashSet<>();
				for (Slot slot : menu.slots) {
					if (slot.container != inv && slot.hasItem()) {
						inChest.add(slot.getItem().getItem());
					}
				}
				for (int i = 0; i < menu.slots.size(); i++) {
					Slot slot = menu.slots.get(i);
					boolean main = slot.container == inv && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36;
					if (main && slot.hasItem() && (action == DEPOSIT_ALL || inChest.contains(slot.getItem().getItem()))) {
						click(mc, menu, player, i, ContainerInput.QUICK_MOVE);
					}
				}
			}
			default -> {
			}
		}
	}

	private static void click(Minecraft mc, AbstractContainerMenu menu, Player player, int slot, ContainerInput type) {
		mc.gameMode.handleContainerInput(menu.containerId, slot, 0, type, player);
	}

	private static Comparator<ItemStack> order() {
		return Comparator
				.comparingInt((ItemStack s) -> s.getItem() instanceof BlockItem ? 0 : 1)
				.thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
				.thenComparingInt(s -> -s.getCount());
	}

	private static boolean same(ItemStack a, ItemStack b) {
		return a.isEmpty() ? b.isEmpty() : !b.isEmpty() && ItemStack.isSameItemSameComponents(a, b) && a.getCount() == b.getCount();
	}

	/** Merge partial stacks, then put everything in order, using pick-up / put-down clicks. */
	private static void sort(Minecraft mc, AbstractContainerMenu menu, Player player, Inventory inv) {
		List<Integer> idx = new ArrayList<>();
		for (int i = 0; i < menu.slots.size(); i++) {
			if (menu.slots.get(i).container != inv) {
				idx.add(i);
			}
		}

		// 1) merge: move each partial stack onto an earlier partial stack of the same item
		for (int a = idx.size() - 1; a > 0; a--) {
			for (int b = 0; b < a; b++) {
				ItemStack sa = menu.slots.get(idx.get(a)).getItem();
				ItemStack sb = menu.slots.get(idx.get(b)).getItem();
				if (sa.isEmpty()) {
					break;
				}
				if (!sb.isEmpty() && sb.getCount() < sb.getMaxStackSize() && ItemStack.isSameItemSameComponents(sa, sb)) {
					click(mc, menu, player, idx.get(a), ContainerInput.PICKUP);
					click(mc, menu, player, idx.get(b), ContainerInput.PICKUP);
					if (!menu.getCarried().isEmpty()) {
						click(mc, menu, player, idx.get(a), ContainerInput.PICKUP);
					}
				}
			}
		}

		// 2) order: put the right stack into each slot in turn, swapping through the cursor
		List<ItemStack> want = new ArrayList<>();
		for (int i : idx) {
			ItemStack s = menu.slots.get(i).getItem();
			if (!s.isEmpty()) {
				want.add(s.copy());
			}
		}
		want.sort(order());

		for (int p = 0; p < want.size(); p++) {
			ItemStack target = want.get(p);
			if (same(menu.slots.get(idx.get(p)).getItem(), target)) {
				continue;
			}
			for (int q = p + 1; q < idx.size(); q++) {
				if (same(menu.slots.get(idx.get(q)).getItem(), target)) {
					click(mc, menu, player, idx.get(q), ContainerInput.PICKUP);
					click(mc, menu, player, idx.get(p), ContainerInput.PICKUP);
					if (!menu.getCarried().isEmpty()) {
						click(mc, menu, player, idx.get(q), ContainerInput.PICKUP);
					}
					break;
				}
			}
			if (!menu.getCarried().isEmpty()) {
				return; // something unexpected (e.g. lag); stop rather than drop items
			}
		}
	}
}

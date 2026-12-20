package io.github.baffoonmc.chestsorter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The four chest actions. They run on the server, triggered by an ordinary "menu button" click
 * from the client, so they work in single player and on any server that also has the mod.
 */
public final class ChestActions {
	public static final int SORT = 120;
	public static final int TAKE_ALL = 121;
	public static final int DEPOSIT_ALL = 122;
	public static final int QUICK_STACK = 123;

	private ChestActions() {
	}

	/** Chests, trapped chests, double chests, barrels, ender chests, chest minecarts and shulker boxes. */
	public static boolean supports(AbstractContainerMenu menu) {
		return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;
	}

	public static boolean handle(AbstractContainerMenu menu, Player player, int id) {
		if (!supports(menu) || id < SORT || id > QUICK_STACK) {
			return false;
		}

		Inventory inv = player.getInventory();

		switch (id) {
			case SORT -> sort(menu, inv);
			case TAKE_ALL -> {
				for (int i = 0; i < menu.slots.size(); i++) {
					Slot slot = menu.slots.get(i);
					if (slot.container != inv && slot.hasItem() && slot.mayPickup(player)) {
						menu.quickMoveStack(player, i);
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
					boolean mainInventory = slot.container == inv && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36;
					if (!mainInventory || !slot.hasItem()) {
						continue;
					}
					if (id == QUICK_STACK && !inChest.contains(slot.getItem().getItem())) {
						continue;
					}
					menu.quickMoveStack(player, i);
				}
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	/** Merge identical stacks, then order: blocks first, then items, each alphabetically by id, biggest stacks first. */
	private static void sort(AbstractContainerMenu menu, Inventory inv) {
		List<Slot> slots = new ArrayList<>();
		for (Slot slot : menu.slots) {
			if (slot.container != inv) {
				slots.add(slot);
			}
		}
		if (slots.isEmpty()) {
			return;
		}

		List<ItemStack> merged = new ArrayList<>();
		for (Slot slot : slots) {
			if (!slot.hasItem()) {
				continue;
			}
			ItemStack stack = slot.getItem().copy();
			for (ItemStack target : merged) {
				if (stack.isEmpty()) {
					break;
				}
				if (ItemStack.isSameItemSameComponents(target, stack) && target.getCount() < target.getMaxStackSize()) {
					int move = Math.min(stack.getCount(), target.getMaxStackSize() - target.getCount());
					target.grow(move);
					stack.shrink(move);
				}
			}
			if (!stack.isEmpty()) {
				merged.add(stack);
			}
		}

		merged.sort(Comparator
				.comparingInt((ItemStack s) -> s.getItem() instanceof BlockItem ? 0 : 1)
				.thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
				.thenComparingInt(s -> -s.getCount()));

		for (int i = 0; i < slots.size(); i++) {
			slots.get(i).set(i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
		}
		slots.get(0).container.setChanged();
	}
}

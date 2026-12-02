package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

/** Opens the Butchery screen for the meat hook at {@code pos}, sending the position to the client. */
public record ButcheryMenuProvider(BlockPos pos) implements ExtendedMenuProvider<BlockPos> {
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return pos;
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("container.flaying_villagers.butchery");
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new ButcheryMenu(containerId, inventory, pos);
	}
}

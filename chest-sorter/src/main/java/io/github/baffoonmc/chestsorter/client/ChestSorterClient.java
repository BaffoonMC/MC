package io.github.baffoonmc.chestsorter.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

import io.github.baffoonmc.chestsorter.mixin.client.ContainerScreenAccess;

public final class ChestSorterClient implements ClientModInitializer {
	private static final int MIDDLE_BUTTON = 2;

	@Override
	public void onInitializeClient() {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof AbstractContainerScreen<?> containerScreen) || !ChestActions.supports(screen)) {
				return;
			}
			ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
				if (click.button() != MIDDLE_BUTTON) {
					return true;
				}
				// In creative, middle-clicking an item still copies it as usual.
				Slot hovered = ((ContainerScreenAccess) containerScreen).chestSorter$getHoveredSlot();
				if (client.player != null && client.player.isCreative() && hovered != null && hovered.hasItem()) {
					return true;
				}
				ChestActions.run(containerScreen.getMenu(), ChestActions.SORT);
				return false;
			});
		});
	}
}

package io.github.baffoonmc.flayingvillagers.client;

import net.minecraft.client.gui.screens.MenuScreens;

import net.fabricmc.api.ClientModInitializer;

import io.github.baffoonmc.flayingvillagers.FlayingVillagers;

public final class FlayingVillagersClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MenuScreens.register(FlayingVillagers.BUTCHERY_MENU, ButcheryScreen::new);
	}
}

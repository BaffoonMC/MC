package io.github.baffoonmc.chestsorter.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccess {
	@Accessor("hoveredSlot")
	Slot chestSorter$getHoveredSlot();
}

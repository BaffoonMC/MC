package io.github.baffoonmc.chestsorter.mixin.client;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;

import io.github.baffoonmc.chestsorter.ChestActions;
import io.github.baffoonmc.chestsorter.client.ChestSorterClient;

/** Adds the four buttons beside chest and shulker box windows. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;
	@Shadow @Final protected int imageWidth;
	@Shadow @Final protected AbstractContainerMenu menu;

	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void chestSorter$addButtons(CallbackInfo ci) {
		if (!ChestActions.supports(this.menu)) {
			return;
		}
		int w = 70;
		int x = this.leftPos + this.imageWidth + 4;
		if (x + w > this.width) {
			x = this.leftPos - w - 4;
		}
		int y = this.topPos + 4;
		chestSorter$button(x, y, "sort", ChestActions.SORT);
		chestSorter$button(x, y + 18, "take", ChestActions.TAKE_ALL);
		chestSorter$button(x, y + 36, "deposit", ChestActions.DEPOSIT_ALL);
		chestSorter$button(x, y + 54, "quick", ChestActions.QUICK_STACK);
	}

	private void chestSorter$button(int x, int y, String key, int id) {
		this.addRenderableWidget(Button.builder(Component.translatable("gui.chest_sorter." + key), b -> ChestSorterClient.send(this.menu, id))
				.bounds(x, y, 70, 16)
				.tooltip(Tooltip.create(Component.translatable("gui.chest_sorter." + key + ".tip")))
				.build());
	}
}

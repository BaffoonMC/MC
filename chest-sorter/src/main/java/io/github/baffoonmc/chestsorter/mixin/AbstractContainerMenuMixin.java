package io.github.baffoonmc.chestsorter.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import io.github.baffoonmc.chestsorter.ChestActions;

/** Server side: the chest buttons arrive as ordinary menu-button clicks. */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
	@Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
	private void chestSorter$onButton(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
		if (ChestActions.handle((AbstractContainerMenu) (Object) this, player, id)) {
			cir.setReturnValue(true);
		}
	}
}

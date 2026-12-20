package io.github.baffoonmc.autotool.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import io.github.baffoonmc.autotool.AutoTool;

/** Just before a block starts breaking (also when you sweep onto a new block while holding the button). */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "startDestroyBlock", at = @At("HEAD"))
	private void autoTool$pick(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null) {
			AutoTool.pick(mc.player, mc.level.getBlockState(pos));
		}
	}
}

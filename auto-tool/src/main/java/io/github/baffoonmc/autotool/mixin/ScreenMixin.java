package io.github.baffoonmc.autotool.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import io.github.baffoonmc.autotool.AutoTool;

/** An "Auto Tool: ON/OFF" button in the top right of Options > Controls. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Inject(method = "init(II)V", at = @At("TAIL"))
	private void autoTool$button(int width, int height, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (!self.getClass().getSimpleName().equals("ControlsScreen")) return;
		((ScreenInvoker) self).autoTool$addWidget(Button.builder(label(), b -> {
				AutoTool.enabled = !AutoTool.enabled;
				AutoTool.save();
				b.setMessage(label());
			})
			.bounds(width - 126, 6, 120, 20)
			.tooltip(Tooltip.create(Component.literal("Switch to the best hotbar tool when you start breaking a block.")))
			.build());
	}

	private static Component label() {
		return Component.literal("Auto Tool: " + (AutoTool.enabled ? "ON" : "OFF"));
	}
}

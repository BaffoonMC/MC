package humanavatars.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.network.chat.Component;

import humanavatars.client.SettingsScreen;

/** A "Human Avatars..." button in the top right of Options > Skin Customization. */
@Mixin(Screen.class)
public abstract class SkinCustomizationScreenMixin {
	@Inject(method = "init(II)V", at = @At("TAIL"))
	private void humanavatars$settingsButton(int width, int height, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (!(self instanceof SkinCustomizationScreen)) return;
		((ScreenInvoker) self).humanavatars$addWidget(Button.builder(Component.literal("Human Avatars..."),
				b -> net.minecraft.client.Minecraft.getInstance().setScreenAndShow(new SettingsScreen(self)))
			.bounds(width - 136, 6, 130, 20).build());
	}
}

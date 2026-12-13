package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenGameOver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.DeathScenes;
import villagers.ScreenDeathScene;

/** Killed by the cult: its death scene plays first, and hands over to the death screen when it is done. */
@Mixin(Minecraft.class)
public abstract class MinecraftDeathSceneMixin {
	@Inject(method = "displayScreen", at = @At("HEAD"), cancellable = true)
	private void vil$deathScene(Screen screen, CallbackInfo ci) {
		Minecraft mc = (Minecraft) (Object) this;
		// the game opens its death screen by being asked for no screen while you are dead (and swaps it in itself)
		boolean gameOver = screen != null ? screen.getClass() == ScreenGameOver.class
			: mc.currentWorld != null && mc.thePlayer != null && mc.thePlayer.getHealth() <= 0;
		if (!gameOver) return;
		int scene = DeathScenes.take();
		if (scene < 0) return;
		ci.cancel();
		mc.displayScreen(new ScreenDeathScene(scene));
	}
}

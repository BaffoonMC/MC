package villagers.mixin.client;

import net.minecraft.client.sound.SoundEngine;
import net.minecraft.client.sound.SoundEntry;
import net.minecraft.core.sound.SoundCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.ScreenDeathScene;

/**
 * While a death scene plays, the world goes quiet: every sound but the scene's own (which it plays as GUI sounds) is
 * dropped - the mobs still about, the rain, the music. (Its own go out as world sounds, flagged by ScreenDeathScene.ownSound.) All of the engine's play calls end in these four.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineDeathSceneMixin {
	private static boolean vil$hush(SoundCategory c) { return ScreenDeathScene.playing && !ScreenDeathScene.ownSound && c != SoundCategory.GUI_SOUNDS; }

	@Inject(method = "playSoundWithID(Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;FFLjava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
	private void vil$hushA(String s, SoundCategory c, float v, float p, String id, boolean b, CallbackInfo ci) { if (vil$hush(c)) ci.cancel(); }

	@Inject(method = "playSoundWithID(Lnet/minecraft/client/sound/SoundEntry;Lnet/minecraft/core/sound/SoundCategory;FFLjava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
	private void vil$hushB(SoundEntry s, SoundCategory c, float v, float p, String id, boolean b, CallbackInfo ci) { if (vil$hush(c)) ci.cancel(); }

	@Inject(method = "playSoundWithIdAtPos(Ljava/lang/String;Lnet/minecraft/core/sound/SoundCategory;FFFFFLjava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
	private void vil$hushC(String s, SoundCategory c, float x, float y, float z, float v, float p, String id, boolean b, CallbackInfo ci) { if (vil$hush(c)) ci.cancel(); }

	@Inject(method = "playSoundWithIdAtPos(Lnet/minecraft/client/sound/SoundEntry;Lnet/minecraft/core/sound/SoundCategory;FFFFFLjava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
	private void vil$hushD(SoundEntry s, SoundCategory c, float x, float y, float z, float v, float p, String id, boolean b, CallbackInfo ci) { if (vil$hush(c)) ci.cancel(); }

	@Inject(method = "playMusic(Ljava/lang/String;FFFFF)V", at = @At("HEAD"), cancellable = true)
	private void vil$noMusicA(String s, float a, float b, float c, float d, float e, CallbackInfo ci) { if (ScreenDeathScene.playing && !ScreenDeathScene.ownSound) ci.cancel(); }

	@Inject(method = "playMusic(Lnet/minecraft/client/sound/SoundEntry;FFFFF)V", at = @At("HEAD"), cancellable = true)
	private void vil$noMusicB(SoundEntry s, float a, float b, float c, float d, float e, CallbackInfo ci) { if (ScreenDeathScene.playing && !ScreenDeathScene.ownSound) ci.cancel(); }
}

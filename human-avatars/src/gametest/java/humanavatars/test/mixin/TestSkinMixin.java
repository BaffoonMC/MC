package humanavatars.test.mixin;

import humanavatars.test.TestSkins;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** For the tests only: dresses every player and mannequin in the test skin and cape. */
@Mixin(AvatarRenderer.class)
public abstract class TestSkinMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void humanavatarsTest$skin(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		if (!TestSkins.active) return;
		ClientAsset.Texture body = new ClientAsset.ResourceTexture(entity instanceof LocalPlayer ? TestSkins.SKIN_IN_MEMORY : TestSkins.SKIN,
			entity instanceof LocalPlayer ? TestSkins.SKIN_IN_MEMORY : TestSkins.SKIN);
		ClientAsset.Texture cape = TestSkins.cape ? new ClientAsset.ResourceTexture(TestSkins.CAPE, TestSkins.CAPE) : null;
		state.skin = PlayerSkin.insecure(body, cape, state.skin.elytra(), state.skin.model());
		state.showCape = TestSkins.cape;
	}
}

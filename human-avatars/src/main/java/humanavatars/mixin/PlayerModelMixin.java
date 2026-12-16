package humanavatars.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import humanavatars.HumanAvatars;
import humanavatars.client.HumanRender;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the human walk on top of the game's pose, and bends a held item's place at the elbow. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void humanavatars$walk(AvatarRenderState state, CallbackInfo ci) {
		if (!HumanAvatars.enabled) return;
		try {
			HumanRender.humanise((PlayerModel) (Object) this, state);
		} catch (RuntimeException e) {
			HumanAvatars.LOG.error("Human Avatars: the walk failed, so it is off for this session", e);
			HumanAvatars.walk = false;
		}
	}

	@Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
	private void humanavatars$elbow(AvatarRenderState state, HumanoidArm arm, PoseStack poseStack, CallbackInfo ci) {
		HumanRender.elbow(state, arm, poseStack);
	}
}

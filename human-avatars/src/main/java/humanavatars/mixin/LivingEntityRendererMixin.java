package humanavatars.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import humanavatars.HumanAvatars;
import humanavatars.client.HumanRender;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where a player's model would be drawn, draws the smooth human body instead. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

	@WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
	private void humanavatars$drawHuman(SubmitNodeCollector collector, Model<?> model, Object state, PoseStack poseStack, RenderType renderType,
	                                    int light, int overlay, int tint, UvMapping uv, int outline, Operation<Void> original) {
		if (HumanAvatars.enabled && (Object) this instanceof AvatarRenderer && model instanceof PlayerModel player && state instanceof AvatarRenderState avatar) {
			try {
				HumanRender.submitPlayer(player, avatar, poseStack, collector, renderType, light, overlay, tint, uv, outline);
				return;
			} catch (RuntimeException | LinkageError e) {
				HumanAvatars.LOG.error("Human Avatars hit a problem drawing a player and has turned itself off for this session", e);
				HumanAvatars.enabled = false;
			}
		}
		original.call(collector, model, state, poseStack, renderType, light, overlay, tint, uv, outline);
	}

	@Inject(method = SUBMIT, at = @At("RETURN"))
	private void humanavatars$done(CallbackInfo ci) {
		HumanRender.endPlayer();
	}
}

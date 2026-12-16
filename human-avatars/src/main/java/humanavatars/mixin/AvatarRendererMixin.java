package humanavatars.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import humanavatars.HumanAvatars;
import humanavatars.client.HumanRender;
import humanavatars.client.HumanState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notes sprinting and standing on the ground for the walk, and draws the first-person arm with a real hand. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void humanavatars$motion(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		((HumanState) state).humanavatars$setMotion(entity.isSprinting(), entity.onGround());
	}

	@WrapOperation(method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Lnet/minecraft/client/model/geom/ModelPart;Z)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/UvMapping;)V"))
	private void humanavatars$hand(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, RenderType renderType, int light, int overlay,
	                               UvMapping uv, Operation<Void> original, @Local(argsOnly = true) Identifier skin) {
		if (HumanAvatars.enabled) {
			try {
				PlayerModel model = ((AvatarRenderer<?>) (Object) this).getModel();
				if (HumanRender.submitFirstPerson(model, part, poseStack, collector, renderType, light, overlay, uv, skin)) return;
			} catch (RuntimeException | LinkageError e) {
				HumanAvatars.LOG.error("Human Avatars: the first-person hand failed, so it is off for this session", e);
				HumanAvatars.firstPerson = false;
			}
		}
		original.call(collector, part, poseStack, renderType, light, overlay, uv);
	}
}

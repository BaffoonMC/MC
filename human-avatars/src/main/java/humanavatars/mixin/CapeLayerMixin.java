package humanavatars.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import humanavatars.HumanAvatars;
import humanavatars.client.HumanRender;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The cape is drawn as soft cloth that drapes from the shoulders instead of the game's stiff board. */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
	@WrapOperation(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;III)V"))
	private void humanavatars$softCape(SubmitNodeCollector collector, Model<?> model, Object state, PoseStack poseStack, RenderType renderType,
	                                   int light, int overlay, int outline, Operation<Void> original) {
		if (HumanAvatars.enabled) {
			try {
				if (HumanRender.submitCape(model, state, poseStack, collector, renderType, light, overlay, outline)) return;
			} catch (RuntimeException | LinkageError e) {
				HumanAvatars.LOG.error("Human Avatars: the soft cape failed, so it is off for this session", e);
				HumanAvatars.softCape = false;
			}
		}
		original.call(collector, model, state, poseStack, renderType, light, overlay, outline);
	}
}

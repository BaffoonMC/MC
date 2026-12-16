package humanavatars.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import humanavatars.HumanAvatars;
import humanavatars.client.HumanRender;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Armour on a player is drawn on the smooth body, bending with it, instead of as the game's blocks. */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
	@WrapOperation(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
	private void humanavatars$armor(OrderedSubmitNodeCollector collector, Model<?> model, Object state, PoseStack poseStack, RenderType renderType,
	                                int light, int overlay, int tint, UvMapping uv, int outline, Operation<Void> original) {
		if (HumanAvatars.enabled) {
			try {
				if (HumanRender.submitArmor(model, state, poseStack, collector, renderType, light, overlay, tint, uv, outline)) return;
			} catch (RuntimeException | LinkageError e) {
				HumanAvatars.LOG.error("Human Avatars: shaped armour failed, so it is off for this session", e);
				HumanAvatars.armor = false;
			}
		}
		// elytra (and anything else not shaped here) still moves with the body's dip, lean and turn
		boolean pushed = model instanceof net.minecraft.client.model.object.equipment.ElytraModel && HumanRender.followBody(state, poseStack);
		original.call(collector, model, state, poseStack, renderType, light, overlay, tint, uv, outline);
		if (pushed) poseStack.popPose();
	}
}

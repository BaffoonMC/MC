package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.component.HudComponentVehicleHealthBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import villagers.MobBlimp;

/**
 * On a blimp, the health bar for what you're riding shows little blimps - a wool balloon over its gondola - instead of
 * the pig's hearts (textures/gui/sprites/hud/heart/vehicle/blimp, every state the bar asks for).
 */
@Mixin(HudComponentVehicleHealthBar.class)
public abstract class HudComponentVehicleHealthBarMixin {
	@ModifyConstant(method = "render", constant = @Constant(stringValue = "minecraft:gui/hud/heart/vehicle/pig/"))
	private String vil$blimpIcons(String pig) {
		Minecraft mc = Minecraft.getMinecraft();
		return mc != null && mc.thePlayer != null && mc.thePlayer.vehicle instanceof MobBlimp ? "btavillagers:gui/hud/heart/vehicle/blimp/" : pig;
	}
}

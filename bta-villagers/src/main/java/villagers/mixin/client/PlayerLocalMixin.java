package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.block.entity.TileEntityFurnace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.DyeColor;
import net.minecraft.core.world.Dimension;
import villagers.Flaying;
import villagers.ScreenBlender;
import villagers.Travel;
import villagers.TileEntityBlender;

/** Opening a furnace screen for the Flesh Blender shows the blender's own screen instead. */
@Mixin(PlayerLocal.class)
public abstract class PlayerLocalMixin {
	@Inject(method = "displayFurnaceScreen", at = @At("HEAD"), cancellable = true)
	private void vil$blender(TileEntityFurnace te, CallbackInfo ci) {
		if (te instanceof TileEntityBlender) {
			PlayerLocal self = (PlayerLocal) (Object) this;
			Minecraft.getMinecraft().displayScreen(new ScreenBlender(self.inventory, te));
			ci.cancel();
		}
	}

	/** The abandoned villages' fog, silence and soundscape follow the player from here. */
	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void vil$villageDread(CallbackInfo ci) {
		try { villagers.VillageDread.tick((PlayerLocal) (Object) this); } catch (Throwable ignored) {}
	}

	/** In the Grid: seen from behind, sparks on arrival (GridView). */
	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void vil$gridView(CallbackInfo ci) {
		try { villagers.GridView.tick((PlayerLocal) (Object) this); } catch (Throwable ignored) {}
	}

	/** The transporter's flag is honoured here, at the same point in the tick where a vanilla portal fires. */
	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void vil$transporter(CallbackInfo ci) {
		if (!Travel.pending) return;
		Travel.pending = false;
		PlayerLocal self = (PlayerLocal) (Object) this;
		Dimension to = Travel.pendingTo != null ? Travel.pendingTo : Flaying.foamDim;
		if (to == null || self.world == null || self.world.isClientSide || !self.isAlive()) return;
		Minecraft mc = Minecraft.getMinecraft();
		boolean there = self.dimension == to.id;                           // used where it goes: home again
		boolean away = self.dimension != Dimension.OVERWORLD.id;
		int target = there ? Dimension.OVERWORLD.id : to.id;
		Travel.leaving(self, away);
		mc.sndManager.playSound("portal.travel", SoundCategory.WORLD_SOUNDS, 1.0F, 0.6F);
		mc.usePortal(target, DyeColor.RED);
	}
}

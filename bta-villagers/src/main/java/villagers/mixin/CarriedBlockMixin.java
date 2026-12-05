package villagers.mixin;

import net.minecraft.core.block.motion.CarriedBlock;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.BlockLogicCarcass;
import villagers.Flaying;

/**
 * A carcass keeps rotting while it's carried, at the meat hook's pace (about nine minutes a level). Once it's
 * past rotten it falls apart in the carrier's arms into a heap of bones, as it would on the ground.
 */
@Mixin(CarriedBlock.class)
public abstract class CarriedBlockMixin {
	@Inject(method = "heldTick", at = @At("TAIL"))
	private void vil$rot(World world, Entity holder, CallbackInfo ci) {
		if (world == null || world.isClientSide) return;
		CarriedBlock self = (CarriedBlock) (Object) this;
		int kind = Flaying.kindOf(self.block());
		if (kind < 0 || world.rand.nextInt(1200 * 9) != 0) return;
		int rot = BlockLogicCarcass.rotOf(self.metadata);
		if (rot < 3) {
			self.metadata = (self.metadata & ~12) | ((rot + 1) << 2);
			return;
		}
		if (holder instanceof Player) ((Player) holder).setHeldObject(null);           // it falls apart
		int bones = kind == 1 ? 3 : kind == 2 ? 2 : 2;
		world.dropItem((int) Math.floor(holder.x), (int) Math.floor(holder.y), (int) Math.floor(holder.z), new ItemStack(Items.BONE, bones));
		world.playSoundEffect(null, SoundCategory.WORLD_SOUNDS, holder.x, holder.y, holder.z, "mob.slimeattack", 0.8F, 0.5F);
	}
}

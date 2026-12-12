package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.enums.EnumDropCause;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

import java.util.Random;

/**
 * The meat hook. Hang a carcass on it, then work it with the flaying knife:
 * each pass takes the body one stage further - skin, flesh, deep flesh, bare bones -
 * and the butchery window picks which organs come out along the way.
 * Meta holds the facing; everything else lives in the tile entity.
 */
public class BlockLogicMeatHook extends BlockLogic {
	public BlockLogicMeatHook(Block<?> block) {
		super(block, Materials.METAL);
		setBlockBounds(0.25, 0.0, 0.25, 0.75, 1.0, 0.75);
	}

	@Override
	public void onPlacedByMob(World w, TilePosc pos, Side side, net.minecraft.core.entity.Mob mob, double xHit, double yHit) {
		int facing = ((int) Math.floor((mob.yRot * 4.0F / 360.0F) + 0.5)) & 3;
		w.setBlockMetadataWithNotify(pos.x(), pos.y(), pos.z(), facing);
	}

	static TileEntityMeatHook te(WorldSource w, int x, int y, int z) {
		TileEntity t = w.getTileEntity(x, y, z);
		return t instanceof TileEntityMeatHook ? (TileEntityMeatHook) t : null;
	}

	@Override
	public boolean onInteracted(World w, TilePosc pos, Player p, Side side, double xHit, double yHit) {
		TileEntityMeatHook hook = te(w, pos.x(), pos.y(), pos.z());
		if (hook == null) return false;
		ItemStack held = p.getHeldItem();
		boolean knife = held != null && held.getItem() == Flaying.knife;

		net.minecraft.core.block.motion.CarriedBlock carried = Flaying.carriedCarcass(p);
		if (carried != null && hook.stage != 0) {
			if (!w.isClientSide) p.sendStatusMessage("This hook is taken.");
			return true;
		}
		if (carried != null && Flaying.kindOf(carried.block()) > 3) {   // nothing the hook has no models for
			if (!w.isClientSide) p.sendStatusMessage("The hook won't take that body yet.");
			return true;
		}
		if (carried != null) {                                  // hang the body you're carrying
			if (!w.isClientSide) {
				hook.stage = 1;
				hook.kind = Flaying.kindOf(carried.block());
				// turn the hook so the body's face looks back at whoever hung it
				w.setBlockMetadataWithNotify(pos.x(), pos.y(), pos.z(), Flaying.hookFacing(hook.kind, p.yRot));
				hook.rot = BlockLogicCarcass.rotOf(carried.metadata());
				hook.organs = 0;
				p.setHeldObject(null);
				hook.sync();
				w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "mob.slimeattack", 0.8F, 0.7F);
			}
			return true;
		}
		if (p.getHeldObject() != null) return false;

		if (hook.stage == 0) {
			boolean villagerBody = held != null && held.getItem() == Flaying.carcassItem;
			boolean cowBody = held != null && held.getItem() == Flaying.cowCarcassItem;
			boolean pigBody = held != null && held.getItem() == Flaying.pigCarcassItem;
			boolean sheepBody = held != null && Flaying.sheepCarcassItem != null && held.getItem() == Flaying.sheepCarcassItem;
			if (villagerBody || cowBody || pigBody || sheepBody) {
				if (!w.isClientSide) {
					hook.stage = 1;
					hook.kind = cowBody ? 1 : pigBody ? 2 : sheepBody ? 3 : 0;
					w.setBlockMetadataWithNotify(pos.x(), pos.y(), pos.z(), Flaying.hookFacing(hook.kind, p.yRot));
					hook.rot = held.getMetadata() & 3;
					hook.organs = 0;
					held.consumeItem(p);
					hook.sync();
					w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "mob.slimeattack", 0.8F, 0.7F);
				}
				return true;
			}
			if (!w.isClientSide) p.sendStatusMessage("An empty meat hook. Hang a carcass on it.");
			return true;
		}

		if (hook.stage == 5) {
			if (!w.isClientSide) {
				int bones = hook.kind == 1 ? 5 : hook.kind == 2 || hook.kind == 3 ? 4 : 3;
				hook.stage = 0; hook.rot = 0; hook.organs = 0; hook.kind = 0;
				hook.sync();
				w.dropItem(pos.x(), pos.y(), pos.z(), new ItemStack(Items.BONE, bones));
				w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "random.pop", 0.8F, 0.9F);
			}
			return true;
		}

		if (knife) {
			if (!w.isClientSide) hook.sync();
			if (!w.isClientSide) NetworkHandler_openButchery(p, pos, hook);
			return true;
		}

		if (hook.stage == 1) {                                  // take the unflayed body down, into your arms
			if (!w.isClientSide) {
				Flaying.carry(p, hook.kind, hook.rot, 0);
				hook.stage = 0; hook.rot = 0; hook.organs = 0; hook.kind = 0;
				hook.sync();
				w.playSoundEffectAtTile(null, SoundCategory.WORLD_SOUNDS, pos, "mob.slimeattack", 0.6F, 0.9F);
			}
			return true;
		}
		if (!w.isClientSide) p.sendStatusMessage("Half flayed already - use the flaying knife to finish the job.");
		return true;
	}

	private static void NetworkHandler_openButchery(Player p, TilePosc pos, TileEntityMeatHook hook) {
		turniplabs.halplibe.helper.network.NetworkHandler.sendToPlayer(p,
			new OpenButcheryMsg(pos.x(), pos.y(), pos.z(), hook.stage, hook.rot, hook.organs, hook.kind));
	}

	/** One pass of the knife: stage forward, with the yield depending on how far gone the body is. */
	public static void flay(World w, int x, int y, int z, Player p) {
		TileEntityMeatHook hook = te(w, x, y, z);
		if (hook == null || hook.stage < 1 || hook.stage > 4) return;
		Random r = w.rand;
		int rot = hook.rot;
		boolean cow = hook.kind == 1, pig = hook.kind == 2 || hook.kind == 3;  // a shorn sheep butchers like a pig
		net.minecraft.core.item.Item meat = Flaying.meatOf(hook.kind);
		switch (hook.stage) {
			case 1: // the skin comes off
				drop(w, x, y, z, rot >= 2 ? new ItemStack(Villagers.rottenMeat, cow ? 2 : 1)
					: cow || pig ? new ItemStack(Items.LEATHER, cow ? 3 : 1) : new ItemStack(Flaying.villagerSkin, 2));
				break;
			case 2:
			case 3:
				drop(w, x, y, z, rot >= 2 ? new ItemStack(Villagers.rottenMeat, 1)
					: new ItemStack(meat, 1 + r.nextInt(cow || pig ? 3 : 2)));
				break;
			case 4: // down to the bones
				if (rot <= 1) drop(w, x, y, z, new ItemStack(meat, (cow ? 4 : 3) + r.nextInt(3)));
				else if (rot == 2) { drop(w, x, y, z, new ItemStack(meat, 1 + r.nextInt(2))); drop(w, x, y, z, new ItemStack(Villagers.rottenMeat, 2)); }
				else drop(w, x, y, z, new ItemStack(Villagers.rottenMeat, 3 + r.nextInt(3)));
				drop(w, x, y, z, new ItemStack(Items.BONE, cow ? 3 : 2));
				break;
		}
		hook.stage++;
		if (hook.stage == 5) { hook.rot = 0; hook.organs = 0; }
		hook.sync();
		w.playSoundEffect(null, SoundCategory.WORLD_SOUNDS, x + 0.5, y + 0.5, z + 0.5, "mob.slimeattack", 0.9F, 0.6F);
	}

	/** Cut organ i out, if the body is opened far enough and it is still there. */
	public static void extract(World w, int x, int y, int z, int i, Player p) {
		TileEntityMeatHook hook = te(w, x, y, z);
		if (hook == null || i < 0 || i >= 6) return;
		if (hook.stage < Flaying.ORGAN_MIN_STAGE[i] || hook.stage > 4 || hook.organTaken(i)) return;
		boolean rotten = hook.rot >= 2;
		boolean cow = hook.kind == 1 || hook.kind == 3, pig = hook.kind == 2;    // grazers: wheat in the stomach
		net.minecraft.core.item.Item[] fresh = Flaying.organsOf(hook.kind);
		net.minecraft.core.item.Item[] bad = Flaying.rottenOrgansOf(hook.kind);
		ItemStack out = new ItemStack(rotten ? bad[i] : fresh[i], Flaying.ORGAN_COUNT[i]);
		drop(w, x, y, z, out);
		if (i == 4 && !rotten) { // something half-digested in the stomach
			ItemStack bonus = cow ? new ItemStack(Items.WHEAT, 1 + w.rand.nextInt(2))
				: pig ? new ItemStack(Items.SEEDS_WHEAT, 1 + w.rand.nextInt(3))
				: w.rand.nextInt(3) == 0 ? new ItemStack(Items.FOOD_BREAD, 1) : new ItemStack(Items.SEEDS_WHEAT, 2);
			drop(w, x, y, z, bonus);
		}
		hook.organs |= 1 << i;
		hook.sync();
		w.playSoundEffect(null, SoundCategory.WORLD_SOUNDS, x + 0.5, y + 0.5, z + 0.5, "mob.slimeattack", 0.7F, 1.1F);
	}

	private static void drop(World w, int x, int y, int z, ItemStack s) { w.dropItem(x, y - 1, z, s); }

	@Override
	public ItemStack[] getBreakResult(World w, EnumDropCause cause, int data, TileEntity te) {
		ItemStack hookItem = new ItemStack(this.block, 1);
		if (te instanceof TileEntityMeatHook) {
			TileEntityMeatHook h = (TileEntityMeatHook) te;
			if (h.stage == 1) {
				ItemStack body = new ItemStack(Flaying.carcassOf(h.kind), 1);
				body.setMetadata(h.rot);
				return new ItemStack[]{hookItem, body};
			}
			if (h.stage > 1 && h.stage < 5) return new ItemStack[]{hookItem, new ItemStack(Flaying.meatOf(h.kind), 1)};
			if (h.stage == 5) return new ItemStack[]{hookItem, new ItemStack(Items.BONE, 3)};
		}
		return new ItemStack[]{hookItem};
	}

	@Override
	public AABBdc getBoundsFromState(WorldSource src, TilePosc pos) { return new AABBd(0.25, 0.0, 0.25, 0.75, 1.0, 0.75); }

	@Override public boolean isCubeShaped() { return false; }
	@Override public boolean isSolidRender() { return false; }
}

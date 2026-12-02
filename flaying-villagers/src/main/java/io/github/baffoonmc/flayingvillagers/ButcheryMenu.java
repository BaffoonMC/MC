package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Butchery screen's server side. It has no item slots; the screen's buttons send
 * "menu button clicks" (the same packet the enchanting table uses):
 * button 0 = next flaying cut, buttons 1..6 = cut out an {@link Organ}.
 */
public class ButcheryMenu extends AbstractContainerMenu {
	public static final int FLAY_BUTTON = 0;

	private final BlockPos pos;
	private final ContainerLevelAccess access;

	public ButcheryMenu(int containerId, Inventory inventory, BlockPos pos) {
		super(FlayingVillagers.BUTCHERY_MENU, containerId);
		this.pos = pos;
		Level level = inventory.player.level();
		this.access = level.isClientSide() ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(level, pos);
	}

	public BlockPos pos() {
		return pos;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, FlayingVillagers.MEAT_HOOK);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		Level level = player.level();

		if (level.isClientSide()) {
			return true;
		}

		BlockState state = level.getBlockState(pos);

		if (!state.is(FlayingVillagers.MEAT_HOOK)) {
			return false;
		}

		InteractionHand hand = knifeHand(player);

		if (hand == null) {
			return false;
		}

		boolean done;

		if (id == FLAY_BUTTON) {
			done = MeatHookBlock.flay(state, level, pos, player);
		} else {
			Organ organ = Organ.byButton(id);
			done = organ != null && MeatHookBlock.extract(state, level, pos, player, organ);
		}

		if (done) {
			player.getItemInHand(hand).hurtAndBreak(1, player, hand);

			// Nothing left on the hook: close the screen.
			if (level.getBlockState(pos).getValue(MeatHookBlock.STAGE) == MeatHookBlock.EMPTY && player instanceof ServerPlayer serverPlayer) {
				serverPlayer.closeContainer();
			}
		}

		return done;
	}

	private static InteractionHand knifeHand(Player player) {
		if (player.getMainHandItem().is(FlayingVillagers.BUTCHERING_TOOLS)) {
			return InteractionHand.MAIN_HAND;
		}

		if (player.getOffhandItem().is(FlayingVillagers.BUTCHERING_TOOLS)) {
			return InteractionHand.OFF_HAND;
		}

		return null;
	}
}

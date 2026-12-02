package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A villager's body. Right-click it with a sword four times to butcher it;
 * the last cut drops the loot from loot_table/blocks/villager_carcass.json.
 * Left alone, it rots away after {@link FlayingVillagers#DECAY_TICKS}.
 */
public class VillagerCarcassBlock extends Block {
	public static final int MAX_CUTS = 3;
	public static final IntegerProperty CUTS = IntegerProperty.create("cuts", 0, MAX_CUTS);

	/** Vanilla level event id for "block broken" particles and sound. */
	private static final int BREAK_PARTICLES_EVENT = 2001;

	private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 5.0, 15.0);

	public VillagerCarcassBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
				.setValue(CUTS, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING, CUTS);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (!stack.is(FlayingVillagers.BUTCHERING_TOOLS)) {
			return InteractionResult.PASS;
		}

		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		// Squishy red particles + sound for each cut.
		level.levelEvent(BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.NETHER_WART_BLOCK.defaultBlockState()));
		stack.hurtAndBreak(1, player, hand);

		int cuts = state.getValue(CUTS);

		if (cuts < MAX_CUTS) {
			level.setBlock(pos, state.setValue(CUTS, cuts + 1), Block.UPDATE_ALL);
		} else {
			Block.dropResources(state, level, pos, null);
			level.removeBlock(pos, false);
		}

		return InteractionResult.SUCCESS;
	}

	/** Runs when the decay timer scheduled at death runs out. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.levelEvent(BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()));
		level.removeBlock(pos, false);
	}
}

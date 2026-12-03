package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A villager's body lying on the ground. Right-click it to pick it up (you get a Villager Carcass item),
 * then right-click a Meat Hook with it to hang it up for flaying. You can also put it back down on the ground.
 * Left alone it slowly rots (see {@link Rot}): bloated, rotting, decayed, then it crumbles into bones.
 */
public class VillagerCarcassBlock extends Block {
	/** Vanilla level event id for "block broken" particles and sound. */
	static final int BREAK_PARTICLES_EVENT = 2001;

	private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 8.0, 15.0);

	public VillagerCarcassBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.NORTH)
				.setValue(Rot.ROT, Rot.FRESH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING, Rot.ROT);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		// Head points away from the player who puts it down.
		return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection());
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return !level.getBlockState(pos.below()).canBeReplaced();
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** Pick the body up. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ItemStack body = Rot.withRot(new ItemStack(FlayingVillagers.VILLAGER_CARCASS_ITEM), state.getValue(Rot.ROT));

		if (!player.addItem(body)) {
			Block.popResource(level, pos, body);
		}

		level.levelEvent(BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()));
		level.removeBlock(pos, false);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	/** On average about every five and a half minutes the body rots one level further (unless ice touches it). */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (random.nextInt(5) == 0 && !Rot.isPreserved(level, pos)) {
			decay(state, level, pos, random);
		}
	}

	/** Older worlds scheduled a one-off "rot away" tick at death: treat it as one step of decay. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		decay(state, level, pos, random);
	}

	private static void decay(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int rot = state.getValue(Rot.ROT);

		if (rot < Rot.DECAYED) {
			level.setBlock(pos, state.setValue(Rot.ROT, rot + 1), Block.UPDATE_ALL);
			return;
		}

		// Fully decayed: it crumbles away, leaving some bones.
		level.levelEvent(BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()));
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(net.minecraft.world.item.Items.BONE, 1 + random.nextInt(3)));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		Rot.flies(state.getValue(Rot.ROT), level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, random);
	}
}

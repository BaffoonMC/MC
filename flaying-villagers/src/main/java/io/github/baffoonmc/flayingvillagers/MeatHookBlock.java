package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A meat hook that hangs from the underside of a block.
 *
 * <ul>
 *   <li>Right-click it with a Villager Carcass to hang the body upside down.</li>
 *   <li>Right-click the hung body with a Flaying Knife, one stage per cut:
 *       robe cut off (string, maybe an emerald), skin peeled (leather), fully flayed (leather),
 *       meat stripped (raw villager flesh) leaving a villager skeleton, then the skeleton
 *       taken down (bones and a Villager Skull), leaving the hook empty.</li>
 *   <li>Right-click an un-cut body with an empty hand to take it back down, or a skeleton to take it apart.</li>
 * </ul>
 */
public class MeatHookBlock extends Block {
	public static final int EMPTY = 0;
	public static final int WHOLE = 1;
	public static final int SKELETON = 5;

	/** 0 = empty hook, 1 = whole body, 2 = robe cut off, 3 = half skinned, 4 = fully flayed, 5 = skeleton. */
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", EMPTY, SKELETON);

	private static final VoxelShape SHAPE_EMPTY = Block.box(6.0, 3.0, 6.0, 10.0, 16.0, 10.0);
	private static final VoxelShape SHAPE_HUNG = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

	public MeatHookBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
				.setValue(STAGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING, STAGE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
	}

	/** Hooks hang from the block above, like a hanging lantern. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return !level.getBlockState(pos.above()).canBeReplaced();
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(STAGE) == 0 ? SHAPE_EMPTY : SHAPE_HUNG;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		int stage = state.getValue(STAGE);

		// Hang a body on an empty hook.
		if (stage == 0 && stack.is(FlayingVillagers.VILLAGER_CARCASS_ITEM)) {
			if (!level.isClientSide()) {
				// The body faces the player who hangs it.
				level.setBlock(pos, state
						.setValue(STAGE, 1)
						.setValue(BlockStateProperties.HORIZONTAL_FACING, player.getDirection().getOpposite()), Block.UPDATE_ALL);
				level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()));
				stack.consume(1, player);
			}

			return InteractionResult.SUCCESS;
		}

		// Flay a hung body.
		if (stage > 0 && stack.is(FlayingVillagers.BUTCHERING_TOOLS)) {
			if (!level.isClientSide()) {
				cut(state, level, pos, stage);
				stack.hurtAndBreak(1, player, hand);
			}

			return InteractionResult.SUCCESS;
		}

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** Take an un-cut body back down, or take a skeleton apart. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		int stage = state.getValue(STAGE);

		if (stage == SKELETON) {
			if (!level.isClientSide()) {
				cut(state, level, pos, stage);
			}

			return InteractionResult.SUCCESS;
		}

		if (stage != WHOLE) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			ItemStack body = new ItemStack(FlayingVillagers.VILLAGER_CARCASS_ITEM);

			if (!player.addItem(body)) {
				Block.popResource(level, pos.below(), body);
			}

			level.setBlock(pos, state.setValue(STAGE, EMPTY), Block.UPDATE_ALL);
		}

		return InteractionResult.SUCCESS;
	}

	private static void cut(BlockState state, Level level, BlockPos pos, int stage) {
		RandomSource random = level.getRandom();
		BlockPos dropAt = pos.below();

		if (stage == SKELETON) {
			// Bony clatter instead of the squishy sound.
			level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, dropAt, Block.getId(Blocks.BONE_BLOCK.defaultBlockState()));
		} else {
			// Red, squishy particles and sound on the body.
			level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, dropAt, Block.getId(Blocks.NETHER_WART_BLOCK.defaultBlockState()));
			level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.NETHER_WART_BLOCK.defaultBlockState()));
		}

		switch (stage) {
			case 1 -> { // cut the robe off
				drop(level, dropAt, Items.STRING, 1 + random.nextInt(2));
				if (random.nextFloat() < 0.5F) {
					drop(level, dropAt, Items.EMERALD, 1);
				}
			}
			case 2 -> drop(level, dropAt, Items.LEATHER, 1 + random.nextInt(2));                    // peel the skin
			case 3 -> drop(level, dropAt, Items.LEATHER, 1);                                        // finish skinning
			case 4 -> drop(level, dropAt, FlayingVillagers.RAW_VILLAGER_FLESH, 3 + random.nextInt(3)); // strip the meat
			default -> {                                                                            // take the skeleton down
				drop(level, dropAt, Items.BONE, 3 + random.nextInt(3));
				drop(level, dropAt, FlayingVillagers.VILLAGER_SKULL_ITEM, 1);
			}
		}

		int next = stage >= SKELETON ? EMPTY : stage + 1;
		level.setBlock(pos, state.setValue(STAGE, next), Block.UPDATE_ALL);
	}

	private static void drop(Level level, BlockPos pos, Item item, int count) {
		Block.popResource(level, pos, new ItemStack(item, count));
	}
}

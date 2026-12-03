package io.github.baffoonmc.flayingvillagers;

import java.util.List;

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
 *   <li>Right-click the hung body with a Flaying Knife to open the Butchery screen, where you choose
 *       the next flaying cut or which organ to cut out.</li>
 *   <li>Right-click an un-cut body with an empty hand to take it back down, or a skeleton to take it apart.</li>
 * </ul>
 *
 * Stages: 0 = empty hook, 1 = whole body, 2 = robe cut off, 3 = half skinned, 4 = fully flayed, 5 = skeleton.
 * A body left hanging slowly rots ({@link Rot}); rotting meat and organs turn into rotten flesh, and a fully
 * decayed body falls apart into its skeleton. Ice touching the hook's block keeps it fresh.
 */
public class MeatHookBlock extends Block {
	public static final int EMPTY = 0;
	public static final int WHOLE = 1;
	public static final int SKELETON = 5;

	public static final IntegerProperty STAGE = IntegerProperty.create("stage", EMPTY, SKELETON);

	private static final VoxelShape SHAPE_EMPTY = Block.box(6.0, 3.0, 6.0, 10.0, 16.0, 10.0);
	private static final VoxelShape SHAPE_HUNG = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

	private static final List<Item> STOMACH_CONTENTS = List.of(
			Items.WHEAT, Items.BREAD, Items.CARROT, Items.POTATO, Items.BEETROOT, Items.APPLE);

	public MeatHookBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(clearOrgans(this.stateDefinition.any()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
				.setValue(STAGE, EMPTY)
				.setValue(Rot.ROT, Rot.FRESH)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.HORIZONTAL_FACING, STAGE, Rot.ROT);

		for (Organ organ : Organ.values()) {
			builder.add(organ.removed());
		}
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
		return state.getValue(STAGE) == EMPTY ? SHAPE_EMPTY : SHAPE_HUNG;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		int stage = state.getValue(STAGE);

		// Hang a body on an empty hook.
		if (stage == EMPTY && stack.is(FlayingVillagers.VILLAGER_CARCASS_ITEM)) {
			if (!level.isClientSide()) {
				// The body faces the player who hangs it.
				level.setBlock(pos, clearOrgans(state
						.setValue(STAGE, WHOLE)
						.setValue(Rot.ROT, Rot.rotOf(stack))
						.setValue(BlockStateProperties.HORIZONTAL_FACING, player.getDirection().getOpposite())), Block.UPDATE_ALL);
				level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()));
				stack.consume(1, player);
			}

			return InteractionResult.SUCCESS;
		}

		// Open the Butchery screen to choose what to cut.
		if (stage != EMPTY && stack.is(FlayingVillagers.BUTCHERING_TOOLS)) {
			if (!level.isClientSide()) {
				player.openMenu(new ButcheryMenuProvider(pos));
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
				flay(state, level, pos, player);
			}

			return InteractionResult.SUCCESS;
		}

		if (stage != WHOLE) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			give(player, level, pos, Rot.withRot(new ItemStack(FlayingVillagers.VILLAGER_CARCASS_ITEM), state.getValue(Rot.ROT)));
			level.setBlock(pos, clearOrgans(state.setValue(STAGE, EMPTY)).setValue(Rot.ROT, Rot.FRESH), Block.UPDATE_ALL);
		}

		return InteractionResult.SUCCESS;
	}

	// ---- Butchery actions (called from the Butchery screen on the server) ----

	/** Whether this organ can be cut out right now. */
	public static boolean canExtract(BlockState state, Organ organ) {
		int stage = state.getValue(STAGE);
		return stage >= organ.minStage() && stage <= Organ.LAST_STAGE && !state.getValue(organ.removed());
	}

	/** Make the next flaying cut. Returns false if there is nothing to cut. */
	public static boolean flay(BlockState state, Level level, BlockPos pos, Player player) {
		int stage = state.getValue(STAGE);

		if (stage == EMPTY) {
			return false;
		}

		RandomSource random = level.getRandom();
		BlockPos below = pos.below();
		int rot = state.getValue(Rot.ROT);

		if (stage == SKELETON) {
			// Bony clatter instead of the squishy sound.
			level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, below, Block.getId(Blocks.BONE_BLOCK.defaultBlockState()));
		} else {
			squish(level, pos);
		}

		switch (stage) {
			case 1 -> { // cut the robe off
				give(player, level, pos, new ItemStack(Items.STRING, 1 + random.nextInt(2)));
				if (random.nextFloat() < 0.5F) {
					give(player, level, pos, new ItemStack(Items.EMERALD));
				}
			}
			case 2 -> { // peel the skin
				if (rot >= Rot.DECAYED || (rot == Rot.ROTTING && random.nextBoolean())) {
					give(player, level, pos, new ItemStack(Items.ROTTEN_FLESH));
				} else {
					give(player, level, pos, new ItemStack(Items.LEATHER, rot == Rot.ROTTING ? 1 : 1 + random.nextInt(2)));
				}
			}
			case 3 -> give(player, level, pos, new ItemStack(rot >= Rot.ROTTING ? Items.ROTTEN_FLESH : Items.LEATHER)); // finish skinning
			case 4 -> { // strip the meat
				if (rot <= Rot.BLOATED) {
					give(player, level, pos, new ItemStack(FlayingVillagers.RAW_VILLAGER_FLESH, 3 + random.nextInt(3)));
				} else if (rot == Rot.ROTTING) {
					give(player, level, pos, new ItemStack(FlayingVillagers.RAW_VILLAGER_FLESH, 1 + random.nextInt(2)));
					give(player, level, pos, new ItemStack(Items.ROTTEN_FLESH, 2));
				} else {
					give(player, level, pos, new ItemStack(Items.ROTTEN_FLESH, 3 + random.nextInt(3)));
				}
			}
			default -> {                                                                                              // take the skeleton down
				give(player, level, pos, new ItemStack(Items.BONE, 3 + random.nextInt(3)));
				give(player, level, pos, new ItemStack(FlayingVillagers.VILLAGER_SKULL_ITEM));
			}
		}

		BlockState next = stage >= SKELETON ? clearOrgans(state.setValue(STAGE, EMPTY)) : state.setValue(STAGE, stage + 1);

		if (next.getValue(STAGE) == SKELETON || next.getValue(STAGE) == EMPTY) {
			next = next.setValue(Rot.ROT, Rot.FRESH);
		}

		level.setBlock(pos, next, Block.UPDATE_ALL);
		return true;
	}

	/** Cut out one organ. Returns false if it can't be reached or is already gone. */
	public static boolean extract(BlockState state, Level level, BlockPos pos, Player player, Organ organ) {
		if (!canExtract(state, organ)) {
			return false;
		}

		squish(level, pos);

		if (isRotten(state)) {
			give(player, level, pos, new ItemStack(organ.rottenItem(), organ.count()));
			level.setBlock(pos, state.setValue(organ.removed(), true), Block.UPDATE_ALL);
			return true;
		}

		give(player, level, pos, new ItemStack(organ.item(), organ.count()));

		if (organ == Organ.STOMACH) {
			// Whatever the villager last ate.
			RandomSource random = level.getRandom();
			give(player, level, pos, new ItemStack(STOMACH_CONTENTS.get(random.nextInt(STOMACH_CONTENTS.size())), 1 + random.nextInt(2)));

			if (random.nextFloat() < 0.15F) {
				give(player, level, pos, new ItemStack(Items.EMERALD)); // a swallowed emerald
			}
		}

		level.setBlock(pos, state.setValue(organ.removed(), true), Block.UPDATE_ALL);
		return true;
	}

	/** Rotting or worse: organs and meat are spoiled. */
	public static boolean isRotten(BlockState state) {
		return state.getValue(Rot.ROT) >= Rot.ROTTING;
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		int stage = state.getValue(STAGE);
		return stage >= WHOLE && stage <= Organ.LAST_STAGE;
	}

	/** On average about every nine minutes a hanging body rots one level; fully decayed, it falls apart into its skeleton. */
	@Override
	protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, RandomSource random) {
		if (random.nextInt(8) != 0 || Rot.isPreserved(level, pos)) {
			return;
		}

		int rot = state.getValue(Rot.ROT);

		if (rot < Rot.DECAYED) {
			level.setBlock(pos, state.setValue(Rot.ROT, rot + 1), Block.UPDATE_ALL);
		} else {
			level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, pos.below(), Block.getId(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()));
			level.setBlock(pos, clearOrgans(state.setValue(STAGE, SKELETON)).setValue(Rot.ROT, Rot.FRESH), Block.UPDATE_ALL);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		int stage = state.getValue(STAGE);

		if (stage >= WHOLE && stage <= Organ.LAST_STAGE) {
			Rot.flies(state.getValue(Rot.ROT), level, pos.getX() + 0.5, pos.getY() - 0.8, pos.getZ() + 0.5, random);
		}
	}

	private static BlockState clearOrgans(BlockState state) {
		for (Organ organ : Organ.values()) {
			state = state.setValue(organ.removed(), false);
		}

		return state;
	}

	private static void squish(Level level, BlockPos pos) {
		// Red, squishy particles and sound on the body.
		level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, pos.below(), Block.getId(Blocks.NETHER_WART_BLOCK.defaultBlockState()));
		level.levelEvent(VillagerCarcassBlock.BREAK_PARTICLES_EVENT, pos, Block.getId(Blocks.NETHER_WART_BLOCK.defaultBlockState()));
	}

	/** Put the item in the player's inventory, or drop it under the body if it's full. */
	private static void give(Player player, Level level, BlockPos pos, ItemStack stack) {
		if (player == null || !player.addItem(stack)) {
			Block.popResource(level, pos.below(), stack);
		}
	}
}

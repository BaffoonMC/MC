package io.github.baffoonmc.flayingvillagers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Decay of a villager body left alone: 0 fresh, 1 bloated, 2 rotting, 3 decayed.
 * Rot advances on random ticks unless a block of ice touches the body's block (cold storage).
 * A body picked up as a Villager Carcass keeps its rot level on the item.
 */
public final class Rot {
	public static final IntegerProperty ROT = IntegerProperty.create("rot", 0, 3);
	public static final int FRESH = 0;
	public static final int BLOATED = 1;
	public static final int ROTTING = 2;
	public static final int DECAYED = 3;

	private Rot() {
	}

	/** Ice on any side keeps the body from rotting. */
	public static boolean isPreserved(LevelReader level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			if (level.getBlockState(pos.relative(direction)).is(BlockTags.ICE)) {
				return true;
			}
		}

		return false;
	}

	/** Flies (small dark specks) around a rotting body; more of them the worse it gets. */
	public static void flies(int rot, Level level, double x, double y, double z, RandomSource random) {
		if (rot == FRESH) {
			return;
		}

		for (int i = 0; i < rot; i++) {
			if (random.nextInt(3) == 0) {
				level.addParticle(ParticleTypes.ASH,
						x + (random.nextDouble() - 0.5) * 1.2, y + random.nextDouble() * 0.8, z + (random.nextDouble() - 0.5) * 1.2,
						0.0, 0.0, 0.0);
			}
		}
	}

	public static ItemStack withRot(ItemStack stack, int rot) {
		if (rot > FRESH) {
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(ROT, rot));
		}

		return stack;
	}

	public static int rotOf(ItemStack stack) {
		Integer rot = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(ROT);
		return rot == null ? FRESH : rot;
	}
}

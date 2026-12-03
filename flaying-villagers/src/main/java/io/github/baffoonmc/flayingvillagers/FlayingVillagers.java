package io.github.baffoonmc.flayingvillagers;

import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

public final class FlayingVillagers implements ModInitializer {
	public static final String MOD_ID = "flaying_villagers";

	/** Mobs that leave a body (villagers and wandering traders by default; editable with a data pack). */
	public static final TagKey<EntityType<?>> FLAYABLE = TagKey.create(Registries.ENTITY_TYPE, id("flayable"));

	/** Items that can flay a hung body (the Flaying Knife by default; editable with a data pack). */
	public static final TagKey<Item> BUTCHERING_TOOLS = TagKey.create(Registries.ITEM, id("butchering_tools"));

	// ---- Blocks ----

	public static final Block VILLAGER_CARCASS = registerBlock("villager_carcass", VillagerCarcassBlock::new,
			BlockBehaviour.Properties.of()
					// Can't be mined: pick it up with your hand instead.
					.strength(-1.0F, 3600000.0F)
					.noOcclusion());

	public static final Block MEAT_HOOK = registerBlock("meat_hook", MeatHookBlock::new,
			BlockBehaviour.Properties.of()
					.strength(1.5F, 6.0F)
					.noOcclusion());

	public static final Block VILLAGER_SKULL = registerBlock("villager_skull", VillagerSkullBlock::new,
			BlockBehaviour.Properties.of()
					.strength(1.0F)
					.noOcclusion());

	// ---- Items ----

	public static final Item VILLAGER_CARCASS_ITEM = registerItem("villager_carcass",
			props -> new BlockItem(VILLAGER_CARCASS, props.stacksTo(1).useBlockDescriptionPrefix()));

	public static final Item MEAT_HOOK_ITEM = registerItem("meat_hook",
			props -> new BlockItem(MEAT_HOOK, props.useBlockDescriptionPrefix()));

	public static final Item VILLAGER_SKULL_ITEM = registerItem("villager_skull",
			props -> new BlockItem(VILLAGER_SKULL, props.useBlockDescriptionPrefix()));

	/** The flaying tool: an iron skinning knife. Also a quick, light weapon (4 damage, fast swings). */
	public static final Item FLAYING_KNIFE = registerItem("flaying_knife",
			props -> new Item(props.sword(ToolMaterial.IRON, 1.0F, -2.0F)));

	public static final Item RAW_VILLAGER_FLESH = registerItem("raw_villager_flesh",
			props -> new Item(props.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));

	public static final Item COOKED_VILLAGER_FLESH = registerItem("cooked_villager_flesh",
			props -> new Item(props.food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build())));

	// ---- Organs (cut out in the Butchery screen) ----

	public static final Item VILLAGER_EYE = registerItem("villager_eye", Item::new);
	public static final Item VILLAGER_BRAIN = registerItem("villager_brain", props -> new Item(props.food(food(2, 0.3F))));
	public static final Item VILLAGER_HEART = registerItem("villager_heart", props -> new Item(props.food(food(4, 0.4F))));
	public static final Item VILLAGER_LUNGS = registerItem("villager_lungs", props -> new Item(props.food(food(2, 0.2F))));
	public static final Item VILLAGER_LIVER = registerItem("villager_liver", props -> new Item(props.food(food(3, 0.4F))));
	public static final Item VILLAGER_STOMACH = registerItem("villager_stomach", Item::new);

	// ---- Cooked organs (furnace, smoker or campfire) ----

	public static final Item COOKED_VILLAGER_EYE = registerItem("cooked_villager_eye", props -> new Item(props.food(food(2, 0.3F))));
	public static final Item COOKED_VILLAGER_BRAIN = registerItem("cooked_villager_brain", props -> new Item(props.food(food(5, 0.6F))));
	public static final Item COOKED_VILLAGER_HEART = registerItem("cooked_villager_heart", props -> new Item(props.food(food(7, 0.8F))));
	public static final Item COOKED_VILLAGER_LUNGS = registerItem("cooked_villager_lungs", props -> new Item(props.food(food(4, 0.5F))));
	public static final Item COOKED_VILLAGER_LIVER = registerItem("cooked_villager_liver", props -> new Item(props.food(food(6, 0.8F))));
	public static final Item COOKED_VILLAGER_STOMACH = registerItem("cooked_villager_stomach", props -> new Item(props.food(food(5, 0.6F))));

	// ---- Rotten organs (cut from a rotting body): edible like rotten flesh, with the same chance of Hunger ----

	public static final Item ROTTEN_VILLAGER_EYE = registerItem("rotten_villager_eye", props -> new Item(props.food(food(1, 0.1F), Consumables.ROTTEN_FLESH)));
	public static final Item ROTTEN_VILLAGER_BRAIN = registerItem("rotten_villager_brain", props -> new Item(props.food(food(2, 0.1F), Consumables.ROTTEN_FLESH)));
	public static final Item ROTTEN_VILLAGER_HEART = registerItem("rotten_villager_heart", props -> new Item(props.food(food(3, 0.1F), Consumables.ROTTEN_FLESH)));
	public static final Item ROTTEN_VILLAGER_LUNGS = registerItem("rotten_villager_lungs", props -> new Item(props.food(food(2, 0.1F), Consumables.ROTTEN_FLESH)));
	public static final Item ROTTEN_VILLAGER_LIVER = registerItem("rotten_villager_liver", props -> new Item(props.food(food(3, 0.1F), Consumables.ROTTEN_FLESH)));
	public static final Item ROTTEN_VILLAGER_STOMACH = registerItem("rotten_villager_stomach", props -> new Item(props.food(food(2, 0.1F), Consumables.ROTTEN_FLESH)));

	// ---- Butchery screen ----

	public static final MenuType<ButcheryMenu> BUTCHERY_MENU = Registry.register(BuiltInRegistries.MENU, id("butchery"),
			new ExtendedMenuType<>(ButcheryMenu::new, BlockPos.STREAM_CODEC.cast()));

	private static FoodProperties food(int nutrition, float saturation) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
	}

	private static Item registerItem(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}

	@Override
	public void onInitialize() {
		ServerLivingEntityEvents.AFTER_DEATH.register(FlayingVillagers::onDeath);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			output.accept(MEAT_HOOK_ITEM);
			output.accept(VILLAGER_CARCASS_ITEM);
			output.accept(VILLAGER_SKULL_ITEM);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.accept(FLAYING_KNIFE);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output -> {
			output.accept(RAW_VILLAGER_FLESH);
			output.accept(COOKED_VILLAGER_FLESH);
			output.accept(COOKED_VILLAGER_EYE);
			output.accept(COOKED_VILLAGER_BRAIN);
			output.accept(COOKED_VILLAGER_HEART);
			output.accept(COOKED_VILLAGER_LUNGS);
			output.accept(COOKED_VILLAGER_LIVER);
			output.accept(COOKED_VILLAGER_STOMACH);

			for (Organ organ : Organ.values()) {
				output.accept(organ.rottenItem());
			}
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
			for (Organ organ : Organ.values()) {
				output.accept(organ.item());
			}
		});
	}

	private static void onDeath(LivingEntity entity, DamageSource source) {
		if (!entity.is(FLAYABLE) || entity.isBaby()) {
			return;
		}

		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		BlockPos pos = findSpot(level, entity.blockPosition());

		if (pos == null) {
			return;
		}

		BlockState body = VILLAGER_CARCASS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, entity.getDirection());

		level.setBlock(pos, body, Block.UPDATE_ALL);
	}

	/**
	 * Finds a free spot with something under it near where the mob died. Works on paths, farmland,
	 * slabs, stairs, carpet, snow and grass, and drops down a few blocks if it died in mid-air.
	 */
	private static BlockPos findSpot(ServerLevel level, BlockPos start) {
		BlockPos[] candidates = {start, start.above(), start.below(), start.below(2), start.below(3)};

		for (BlockPos pos : candidates) {
			BlockPos below = pos.below();

			if (level.getBlockState(pos).canBeReplaced()
					&& level.getFluidState(pos).isEmpty()
					&& !level.getBlockState(below).canBeReplaced()) {
				return pos;
			}
		}

		return null;
	}
}

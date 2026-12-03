package io.github.baffoonmc.flayingvillagers;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Organs you can cut out of a hung body in the Butchery screen.
 * Each one is a true/false block state on the Meat Hook ("removed"), so the hole shows on the body.
 */
public enum Organ {
	EYES("eyes", 1),
	BRAIN("brain", 3),
	HEART("heart", 3),
	LUNGS("lungs", 3),
	LIVER("liver", 3),
	STOMACH("stomach", 3);

	/** Organs can be taken from this stage up to the fully flayed stage; stripping the meat loses the rest. */
	public static final int LAST_STAGE = 4;

	private final String id;
	private final int minStage;
	private final BooleanProperty removed;

	Organ(String id, int minStage) {
		this.id = id;
		this.minStage = minStage;
		this.removed = BooleanProperty.create(id + "_out");
	}

	public String id() {
		return id;
	}

	/** First flaying stage at which this organ can be reached (1 = whole body, 3 = skin peeled off the skull and chest). */
	public int minStage() {
		return minStage;
	}

	public BooleanProperty removed() {
		return removed;
	}

	/** Menu button id for this organ (0 is the flaying cut). */
	public int buttonId() {
		return ordinal() + 1;
	}

	public static Organ byButton(int id) {
		Organ[] all = values();
		return id >= 1 && id <= all.length ? all[id - 1] : null;
	}

	public Item item() {
		return switch (this) {
			case EYES -> FlayingVillagers.VILLAGER_EYE;
			case BRAIN -> FlayingVillagers.VILLAGER_BRAIN;
			case HEART -> FlayingVillagers.VILLAGER_HEART;
			case LUNGS -> FlayingVillagers.VILLAGER_LUNGS;
			case LIVER -> FlayingVillagers.VILLAGER_LIVER;
			case STOMACH -> FlayingVillagers.VILLAGER_STOMACH;
		};
	}

	/** Registry name of the organ item (the eyes give "villager_eye" items). */
	public String itemId() {
		return this == EYES ? "villager_eye" : "villager_" + id;
	}

	/** What you get instead when the body is rotting. */
	public Item rottenItem() {
		return switch (this) {
			case EYES -> FlayingVillagers.ROTTEN_VILLAGER_EYE;
			case BRAIN -> FlayingVillagers.ROTTEN_VILLAGER_BRAIN;
			case HEART -> FlayingVillagers.ROTTEN_VILLAGER_HEART;
			case LUNGS -> FlayingVillagers.ROTTEN_VILLAGER_LUNGS;
			case LIVER -> FlayingVillagers.ROTTEN_VILLAGER_LIVER;
			case STOMACH -> FlayingVillagers.ROTTEN_VILLAGER_STOMACH;
		};
	}

	/** How many of the organ item you get. */
	public int count() {
		return this == EYES ? 2 : 1;
	}
}

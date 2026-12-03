package io.github.baffoonmc.flayingvillagers.client;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;

import io.github.baffoonmc.flayingvillagers.ButcheryMenu;
import io.github.baffoonmc.flayingvillagers.FlayingVillagers;
import io.github.baffoonmc.flayingvillagers.MeatHookBlock;
import io.github.baffoonmc.flayingvillagers.Organ;
import io.github.baffoonmc.flayingvillagers.Rot;

/**
 * The Butchery screen: an anatomy diagram of the hung villager on the left, and on the right
 * the next flaying cut plus one button per organ. Hovering an organ button outlines it on the diagram.
 */
public class ButcheryScreen extends AbstractContainerScreen<ButcheryMenu> {
	private static final Identifier PANEL = FlayingVillagers.id("textures/gui/butchery.png");
	private static final Identifier PARTS = FlayingVillagers.id("textures/gui/butchery_parts.png");
	private static final int PANEL_TEX = 256;
	private static final int PARTS_TEX_W = 512;
	private static final int PARTS_TEX_H = 256;

	/** Where the 80x140 anatomy figure sits inside the panel. */
	private static final int FIG_X = 14;
	private static final int FIG_Y = 26;
	private static final int FIG_W = 80;
	private static final int FIG_H = 140;

	private static final int COLUMN_X = 108;
	private static final int TEXT = 0xFF404040;

	private Button flayButton;
	private final Map<Organ, Button> organButtons = new EnumMap<>(Organ.class);

	public ButcheryScreen(ButcheryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 230, 180);
	}

	@Override
	protected void init() {
		super.init();
		this.inventoryLabelY = 100000; // no "Inventory" label: this screen has no slots

		int x = leftPos + COLUMN_X;
		this.flayButton = this.addRenderableWidget(Button.builder(Component.empty(), button -> click(ButcheryMenu.FLAY_BUTTON))
				.bounds(x, topPos + 32, 114, 20)
				.build());

		int y = topPos + 72;

		for (Organ organ : Organ.values()) {
			Button button = this.addRenderableWidget(Button.builder(organName(organ), b -> click(organ.buttonId()))
					.bounds(x, y, 114, 16)
					.build());
			this.organButtons.put(organ, button);
			y += 17;
		}

		refresh();
	}

	private void click(int buttonId) {
		if (this.minecraft != null && this.minecraft.gameMode != null) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
		}
	}

	private BlockState hookState() {
		if (this.minecraft == null || this.minecraft.level == null) {
			return null;
		}

		BlockState state = this.minecraft.level.getBlockState(this.menu.pos());
		return state.is(FlayingVillagers.MEAT_HOOK) ? state : null;
	}

	private static Component organName(Organ organ) {
		return Component.translatable("item.flaying_villagers." + organ.itemId());
	}

	/** Update button labels, enabled states and tooltips from the hook's current block state. */
	private void refresh() {
		BlockState state = hookState();
		int stage = state == null ? MeatHookBlock.EMPTY : state.getValue(MeatHookBlock.STAGE);

		if (this.flayButton != null) {
			this.flayButton.setMessage(Component.translatable("gui.flaying_villagers.cut." + stage));
			this.flayButton.active = stage != MeatHookBlock.EMPTY;
			this.flayButton.setTooltip(stage == 4 ? Tooltip.create(Component.translatable("gui.flaying_villagers.strip_warning")) : null);
		}

		for (Map.Entry<Organ, Button> entry : this.organButtons.entrySet()) {
			Organ organ = entry.getKey();
			Button button = entry.getValue();
			boolean available = state != null && MeatHookBlock.canExtract(state, organ);
			button.active = available;

			String reason = null;

			if (state != null && !available) {
				if (state.getValue(organ.removed())) {
					reason = "taken";
				} else if (stage > Organ.LAST_STAGE) {
					reason = "too_late";
				} else if (organ == Organ.BRAIN) {
					reason = "needs_open_skull";
				} else {
					reason = "needs_open_chest";
				}
			}

			if (reason == null && available && MeatHookBlock.isRotten(state)) {
				reason = "rotten_organ";
			}

			button.setTooltip(reason == null ? null : Tooltip.create(Component.translatable("gui.flaying_villagers." + reason)));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		refresh();
		extractBackground(graphics, mouseX, mouseY, delta);
		super.extractRenderState(graphics, mouseX, mouseY, delta);

		BlockState state = hookState();
		int stage = state == null ? MeatHookBlock.EMPTY : state.getValue(MeatHookBlock.STAGE);
		Component stageText = Component.translatable("gui.flaying_villagers.stage." + stage);

		if (state != null && stage >= MeatHookBlock.WHOLE && stage <= Organ.LAST_STAGE) {
			stageText = Component.translatable("gui.flaying_villagers.stage." + stage).append(" - ")
					.append(Component.translatable("gui.flaying_villagers.rot." + state.getValue(Rot.ROT)));
		}

		graphics.text(this.font, stageText, leftPos + COLUMN_X, topPos + 20, TEXT, false);
		graphics.text(this.font, Component.translatable("gui.flaying_villagers.organs"), leftPos + COLUMN_X, topPos + 60, TEXT, false);

		extractTooltip(graphics, mouseX, mouseY);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight, PANEL_TEX, PANEL_TEX);

		BlockState state = hookState();

		if (state == null) {
			return;
		}

		int stage = state.getValue(MeatHookBlock.STAGE);

		if (stage == MeatHookBlock.EMPTY) {
			return;
		}

		int fx = leftPos + FIG_X;
		int fy = topPos + FIG_Y;

		// Figure: 0 = clothed, 1 = bare, 2 = opened up, 3 = skeleton.
		int figure = stage == 1 ? 0 : stage == 2 ? 1 : stage <= Organ.LAST_STAGE ? 2 : 3;
		blitPart(graphics, fx, fy, figure * FIG_W, 0, FIG_W, FIG_H);

		if (stage <= Organ.LAST_STAGE) {
			if (state.getValue(Organ.EYES.removed())) {
				blitPart(graphics, fx + 26, fy + 16, 112, 144, 28, 4);      // empty eye sockets
			}

			if (stage >= 3) {
				if (!state.getValue(Organ.LUNGS.removed())) {
					blitPart(graphics, fx + 26, fy + 44, 0, 144, 28, 20);
				}
				if (!state.getValue(Organ.HEART.removed())) {
					blitPart(graphics, fx + 34, fy + 50, 32, 144, 12, 12);
				}
				if (!state.getValue(Organ.LIVER.removed())) {
					blitPart(graphics, fx + 26, fy + 66, 48, 144, 16, 12);
				}
				if (!state.getValue(Organ.STOMACH.removed())) {
					blitPart(graphics, fx + 40, fy + 66, 64, 144, 14, 16);
				}
				blitPart(graphics, fx + 28, fy + 2, state.getValue(Organ.BRAIN.removed()) ? 144 : 80, 144, 24, 12);   // brain or the hole it left
			}
		}

		// Outline the organ whose button is hovered.
		for (Map.Entry<Organ, Button> entry : this.organButtons.entrySet()) {
			if (entry.getValue().isHovered()) {
				int[] r = organArea(entry.getKey());
				outline(graphics, fx + r[0] - 2, fy + r[1] - 2, r[2] + 4, r[3] + 4, 0xFFFFE070);
			}
		}
	}

	/** Organ area on the figure: x, y, width, height. */
	private static int[] organArea(Organ organ) {
		return switch (organ) {
			case EYES -> new int[] {26, 16, 28, 4};
			case BRAIN -> new int[] {28, 2, 24, 12};
			case HEART -> new int[] {34, 50, 12, 12};
			case LUNGS -> new int[] {26, 44, 28, 20};
			case LIVER -> new int[] {26, 66, 16, 12};
			case STOMACH -> new int[] {40, 66, 14, 16};
		};
	}

	private static void blitPart(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int w, int h) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, PARTS, x, y, u, v, w, h, PARTS_TEX_W, PARTS_TEX_H);
	}

	private static void outline(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
		graphics.fill(x, y, x + w, y + 1, color);
		graphics.fill(x, y + h - 1, x + w, y + h, color);
		graphics.fill(x, y, x + 1, y + h, color);
		graphics.fill(x + w - 1, y, x + w, y + h, color);
	}
}

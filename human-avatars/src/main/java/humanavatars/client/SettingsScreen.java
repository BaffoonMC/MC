package humanavatars.client;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import humanavatars.HumanAvatars;

/** Options > Skin Customization > Human Avatars: the body style and each feature, switched live and saved on Done. */
public final class SettingsScreen extends Screen {
	private final Screen parent;

	public SettingsScreen(Screen parent) {
		super(Component.literal("Human Avatars"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int w = 240, gap = 24;
		int x = this.width / 2 - w / 2;
		int y = Math.max(36, this.height / 2 - 120);

		this.addRenderableWidget(Button.builder(styleLabel(), b -> {
			HumanAvatars.setStyle(HumanAvatars.style.next());
			b.setMessage(styleLabel());
		}).bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal("Click to switch: Off (normal Minecraft players), Classic + animation (normal look, better movement), Smooth, Premium block (sculpted blocks), Realistic (human anatomy) or Low-poly (faceted)."))).build());
		y += gap + 8;

		toggle(x, y, w, "Natural walk", () -> HumanAvatars.walk, v -> HumanAvatars.walk = v); y += gap;
		toggle(x, y, w, "Shaped armour", () -> HumanAvatars.armor, v -> HumanAvatars.armor = v); y += gap;
		toggle(x, y, w, "Fingers", () -> HumanAvatars.fingers, v -> HumanAvatars.fingers = v); y += gap;
		toggle(x, y, w, "First-person hand", () -> HumanAvatars.firstPerson, v -> HumanAvatars.firstPerson = v); y += gap;
		toggle(x, y, w, "3D skin layer (Smooth only)", () -> HumanAvatars.layer3d, v -> HumanAvatars.layer3d = v); y += gap;
		toggle(x, y, w, "Soft cape", () -> HumanAvatars.softCape, v -> HumanAvatars.softCape = v); y += gap + 8;

		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(x, y, w, 20).build());
	}

	private static Component styleLabel() {
		return Component.literal("Body style: " + HumanAvatars.style.label);
	}

	private static Component label(String name, boolean on) {
		return Component.literal(name + ": " + (on ? "ON" : "OFF"));
	}

	private void toggle(int x, int y, int w, String name, BooleanSupplier get, Consumer<Boolean> set) {
		this.addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
			set.accept(!get.getAsBoolean());
			b.setMessage(label(name, get.getAsBoolean()));
		}).bounds(x, y, w, 20).build());
	}

	@Override
	public void onClose() {
		HumanAvatars.save();
		if (this.minecraft != null) this.minecraft.setScreenAndShow(this.parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.text(this.font, this.title, this.width / 2 - this.font.width(this.title) / 2, Math.max(14, this.height / 2 - 140), 0xFFFFFFFF, true);
	}
}

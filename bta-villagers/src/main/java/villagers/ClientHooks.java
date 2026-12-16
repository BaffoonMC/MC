package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

/** Client-only calls, kept apart so a dedicated server never loads screen classes. */
@Environment(EnvType.CLIENT)
public final class ClientHooks {
	private ClientHooks() {}

	public static void openTrade(int entityId, int profession, int pricePercent) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		mc.displayScreen(new ScreenVillagerTrade(entityId, profession, pricePercent));
	}

	public static void openSurgery(int entity, int x, int y, int z, int profession, int sedated, int tools) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		mc.displayScreen(new ScreenSurgery(entity, x, y, z, profession, sedated, tools));
	}

	public static void openButchery(int x, int y, int z, int stage, int rot, int organs, int kind) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		syncHook(x, y, z, stage, rot, organs, kind);
		mc.displayScreen(new ScreenButchery(x, y, z, stage, rot, organs, kind));
	}

	/** Write what the server says the hook holds into the client-side tile entity, and repaint it. */
	public static void syncHook(int x, int y, int z, int stage, int rot, int organs, int kind) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.currentWorld == null) return;
		net.minecraft.core.block.entity.TileEntity t = mc.currentWorld.getTileEntity(x, y, z);
		if (t instanceof TileEntityMeatHook) {
			TileEntityMeatHook h = (TileEntityMeatHook) t;
			h.stage = stage; h.rot = rot; h.organs = organs; h.kind = kind;
			mc.currentWorld.markBlockNeedsUpdate(x, y, z);
		}
		if (mc.currentScreen instanceof ScreenButchery) ((ScreenButchery) mc.currentScreen).refresh(x, y, z, stage, rot, organs);
	}

	public static void openNote(int which) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		mc.displayScreen(new ScreenSpheristNote(which));
	}

	public static void openPlan() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		mc.displayScreen(new ScreenBlimpPlan());
	}

	public static void setInhuman(boolean inhuman) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.thePlayer instanceof InhumanHolder) ((InhumanHolder) mc.thePlayer).vil$setInhuman(inhuman);
	}
}

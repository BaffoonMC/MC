package stainedlight;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(StainedLight.MODID)
public final class StainedLight {
	public static final String MODID = "stainedlight";

	public StainedLight(FMLJavaModLoadingContext context) {
		if (FMLEnvironment.dist == Dist.CLIENT) Client.start();   // nothing to do on a server
	}
}

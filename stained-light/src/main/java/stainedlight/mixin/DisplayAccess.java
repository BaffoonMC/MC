package stainedlight.mixin;

import com.mojang.math.Transformation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccess {
	@Invoker("setTransformation") void stainedlight$transformation(Transformation t);
	@Invoker("setBrightnessOverride") void stainedlight$brightness(Brightness b);
}

package stainedlight.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.TextDisplay.class)
public interface TextDisplayAccess {
	@Invoker("setText") void stainedlight$text(Component c);
	@Invoker("setBackgroundColor") void stainedlight$background(int argb);
}

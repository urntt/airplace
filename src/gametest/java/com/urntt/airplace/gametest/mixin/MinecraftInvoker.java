package com.urntt.airplace.gametest.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets a test use the held item the way other mods do: directly, while the use key is held. */
@Mixin(Minecraft.class)
public interface MinecraftInvoker {
	@Invoker("startUseItem")
	void airplace$startUseItem();
}

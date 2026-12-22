package com.urntt.airplace.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.airplace.AirPlacement;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
	/**
	 * Sees each press of the use key when the game takes it. That tells a new press from a held key even if the key
	 * was released for less than a tick, and also when another mod takes the press instead of vanilla.
	 */
	@ModifyReturnValue(method = "consumeClick", at = @At("RETURN"))
	private boolean airplace$noteUsePress(final boolean pressed) {
		if (pressed && (Object) this == Minecraft.getInstance().options.keyUse) {
			AirPlacement.onUsePressed();
		}
		return pressed;
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.buildersbag.client.BagInput;

/** Fabric has no scroll event */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin
{
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void buildersbag$scrollPalette(long window, double scrollX, double scrollY, CallbackInfo callback)
	{
		if (window == minecraft.getWindow().getWindow() && BagInput.onScroll(minecraft, scrollY))
			callback.cancel();
	}
}

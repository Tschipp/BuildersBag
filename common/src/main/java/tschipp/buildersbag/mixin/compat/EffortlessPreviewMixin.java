// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.render.BlockPreviewRenderer",
		"fabric.nl.requios.effortlessbuilding.render.BlockPreviewRenderer" }, remap = false)
public abstract class EffortlessPreviewMixin
{
	@ModifyVariable(method = "render", at = @At("STORE"), ordinal = 0, require = 0)
	private static ItemStack buildersbag$drawForHeldBag(ItemStack held)
	{
		return EffortlessBuildingCompat.asRandomizerTool(Minecraft.getInstance().player, held);
	}
}

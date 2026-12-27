// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.buildpipeline.BuildPipeline",
		"fabric.nl.requios.effortlessbuilding.buildpipeline.BuildPipeline" }, remap = false)
public abstract class EffortlessBuildPipelineMixin
{
	@Inject(method = "isBuildTriggerItem", at = @At("HEAD"), cancellable = true, require = 0)
	private static void buildersbag$buildWithBags(ItemStack stack, CallbackInfoReturnable<Boolean> callback)
	{
		LocalPlayer player = Minecraft.getInstance().player;
		if (stack.getItem() instanceof BagItem && player != null)
			callback.setReturnValue(EffortlessBuildingCompat.buildsWith(player, stack));
	}
}

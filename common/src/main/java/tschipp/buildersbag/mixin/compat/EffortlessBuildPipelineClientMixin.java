// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.buildpipeline.BuildPipelineClient",
		"fabric.nl.requios.effortlessbuilding.buildpipeline.BuildPipelineClient" }, remap = false)
public abstract class EffortlessBuildPipelineClientMixin
{
	@ModifyVariable(method = "updateDisplayTrackers", at = @At("STORE"), ordinal = 0, require = 0)
	private static ItemStack buildersbag$countForHeldBag(ItemStack held, @Local(argsOnly = true) Player player)
	{
		return EffortlessBuildingCompat.asRandomizerTool(player, held);
	}
}

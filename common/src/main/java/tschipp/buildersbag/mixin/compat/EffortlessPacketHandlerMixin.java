// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.network.PacketHandler",
		"fabric.nl.requios.effortlessbuilding.network.PacketHandler" }, remap = false)
public abstract class EffortlessPacketHandlerMixin
{
	@Inject(method = "handlePlaceBuildMode", at = @At("HEAD"), require = 0)
	private static void buildersbag$startBuild(CallbackInfo callback, @Local(argsOnly = true) ServerPlayer player)
	{
		EffortlessBuildingCompat.startBuild(player);
	}

	@Inject(method = "handlePlaceBuildMode", at = @At("RETURN"), require = 0)
	private static void buildersbag$finishBuild(CallbackInfo callback, @Local(argsOnly = true) ServerPlayer player)
	{
		EffortlessBuildingCompat.finishBuild(player);
	}

	@ModifyVariable(method = "handlePlaceBuildMode", at = @At("STORE"), ordinal = 0, require = 0)
	private static ItemStack buildersbag$buildWithHeldBag(ItemStack held, @Local(argsOnly = true) ServerPlayer player)
	{
		return EffortlessBuildingCompat.asRandomizerTool(player, held);
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

import java.lang.invoke.MethodHandles;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.utilities.InventoryHelper",
		"fabric.nl.requios.effortlessbuilding.utilities.InventoryHelper" }, remap = false)
public abstract class EffortlessInventoryHelperMixin
{
	@Inject(method = "findTotalItemsInInventory", at = @At("HEAD"), cancellable = true, require = 0)
	private static void buildersbag$ignoreInventory(Player player, Item item, CallbackInfoReturnable<Integer> callback)
	{
		if (EffortlessBuildingCompat.ignoresInventory(player))
			callback.setReturnValue(0);
	}

	/** Bags go before an AE2 network. */
	@WrapOperation(method = "supplementFromNetwork", at = @At(value = "INVOKE", target = "extractFromNetwork"),
			require = 0)
	private static int buildersbag$supply(Player player, Item item, int needed, Operation<Integer> original)
	{
		return EffortlessBuildingCompat.supply(player, item, needed, MethodHandles.lookup().lookupClass(), original);
	}

	@Inject(method = "consumeItems", at = @At("HEAD"), cancellable = true, require = 0)
	private static void buildersbag$useFromHeldBag(Player player, Item item, int count,
			CallbackInfoReturnable<Integer> callback)
	{
		if (EffortlessBuildingCompat.usedFromHeldBag(player, item, count))
			callback.setReturnValue(count);
	}

	@Inject(method = "consumeItems", at = @At("RETURN"), require = 0)
	private static void buildersbag$useFromBags(Player player, Item item, int count,
			CallbackInfoReturnable<Integer> callback)
	{
		EffortlessBuildingCompat.used(player, item, count, callback.getReturnValue());
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

import java.util.List;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.utilities.ItemUsageTracker",
		"fabric.nl.requios.effortlessbuilding.utilities.ItemUsageTracker" }, remap = false)
public abstract class EffortlessItemUsageMixin
{
	@WrapOperation(method = "computeItem", at = @At(value = "INVOKE", target = "findTotalItemsInInventory"), require = 0)
	private int buildersbag$countBags(Player player, Item item, Operation<Integer> original,
			@Local(argsOnly = true) List<BlockPos> positions)
	{
		return EffortlessBuildingCompat.available(player, item, positions.size(), original.call(player, item));
	}

	/** An AE2 network doesn't pay for a bag in hand. */
	@ModifyExpressionValue(method = "computeItem", at = @At(value = "INVOKE", target = "hasLinkedTerminal"), require = 0)
	private boolean buildersbag$ignoreNetwork(boolean linked, @Local(argsOnly = true) Player player)
	{
		return linked && EffortlessBuildingCompat.heldBlocks(player).isEmpty();
	}
}

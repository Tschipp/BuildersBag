// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.utilities.UndoManager",
		"fabric.nl.requios.effortlessbuilding.utilities.UndoManager" }, remap = false)
public abstract class EffortlessUndoMixin
{
	/** Pays right here, since the block is always placed if there is one. */
	@WrapOperation(method = { "undo", "redo" }, at = @At(value = "INVOKE", target = "findTotalItemsInInventory"),
			require = 0)
	private static int buildersbag$payFromBags(Player player, Item item, Operation<Integer> original,
			@Share("restoring") LocalRef<EffortlessBuildingCompat.Restoring> restoring)
	{
		int found = original.call(player, item);
		if (found > 0)
			return found;

		if (restoring.get() == null)
			restoring.set(new EffortlessBuildingCompat.Restoring());
		return restoring.get().pay(player, item) ? 1 : 0;
	}

	@WrapOperation(method = { "undo", "redo" }, at = @At(value = "INVOKE", target = "consumeItems"), require = 0)
	private static int buildersbag$dontPayTwice(Player player, Item item, int count, Operation<Integer> original,
			@Share("restoring") LocalRef<EffortlessBuildingCompat.Restoring> restoring)
	{
		return restoring.get() != null && restoring.get().isPaid() ? count : original.call(player, item, count);
	}
}

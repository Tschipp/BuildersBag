// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tschipp.buildersbag.api.SuppliedBlocks;

@Pseudo
@Mixin(targets = "romelo333.notenoughwands.varia.Tools", remap = false)
public abstract class NotEnoughWandsToolsMixin
{
	@Inject(target = @Desc(value = "consumeInventoryItem", args = { ItemStack.class, Inventory.class, Player.class },
			ret = ItemStack.class), at = @At("RETURN"), cancellable = true, require = 0)
	private static void buildersbag$takeFromBags(ItemStack item, Inventory inventory, Player player,
			CallbackInfoReturnable<ItemStack> callback)
	{
		if (callback.getReturnValue().isEmpty() && player instanceof ServerPlayer serverPlayer
				&& SuppliedBlocks.take(serverPlayer, item, 1) == 1)
			callback.setReturnValue(item.copyWithCount(1));
	}

	@Inject(target = @Desc(value = "countInventoryItems", args = { ItemStack.class, Inventory.class }, ret = int.class),
			at = @At("RETURN"), cancellable = true, require = 0)
	private static void buildersbag$countBags(ItemStack item, Inventory inventory, CallbackInfoReturnable<Integer> callback)
	{
		callback.setReturnValue(callback.getReturnValue()
				+ SuppliedBlocks.available(inventory.player, item, Integer.MAX_VALUE));
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import mod.chiselsandbits.api.inventory.bit.IBitInventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tschipp.buildersbag.compat.BagBitInventory;

@Pseudo
@Mixin(targets = "mod.chiselsandbits.inventory.management.BitInventoryManager", remap = false)
public abstract class BitInventoryManagerMixin
{
	@Inject(target = @Desc(value = "create", args = Player.class, ret = IBitInventory.class), at = @At("RETURN"),
			cancellable = true, require = 0)
	private void buildersbag$addBags(Player player, CallbackInfoReturnable<IBitInventory> callback)
	{
		callback.setReturnValue(BagBitInventory.of(player, callback.getReturnValue()));
	}
}

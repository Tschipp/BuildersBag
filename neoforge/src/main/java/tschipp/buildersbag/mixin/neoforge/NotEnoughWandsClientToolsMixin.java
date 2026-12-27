// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.neoforge;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import tschipp.buildersbag.api.SuppliedBlocks;

/**
 * The mod only draws ghost blocks if it finds a slot with the block, so one that's only in the bags gets a slot number
 * of its own.
 */
@Pseudo
@Mixin(targets = "romelo333.notenoughwands.varia.ClientTools", remap = false)
public abstract class NotEnoughWandsClientToolsMixin
{
	/** Added to the block's item id, for a slot number the inventory doesn't have. */
	@Unique
	private static final int buildersbag$BAG_SLOTS = 1 << 24;

	@WrapOperation(method = "renderPlacementPreview", at = @At(value = "INVOKE", target =
			"Lromelo333/notenoughwands/varia/Tools;finditem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Inventory;)I"),
			require = 0)
	private static int buildersbag$findInBags(ItemStack item, Inventory inventory, Operation<Integer> original)
	{
		int slot = original.call(item, inventory);
		return slot < 0 && SuppliedBlocks.available(inventory.player, item, 1) > 0
				? buildersbag$BAG_SLOTS + Item.getId(item.getItem()) : slot;
	}

	@WrapOperation(method = "renderPlacementPreview", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/world/entity/player/Inventory;getItem(I)Lnet/minecraft/world/item/ItemStack;"), require = 0)
	private static ItemStack buildersbag$blockFromBags(Inventory inventory, int slot, Operation<ItemStack> original,
			@Local(ordinal = 0) ItemStack requested)
	{
		return slot >= buildersbag$BAG_SLOTS ? requested : original.call(inventory, slot);
	}
}

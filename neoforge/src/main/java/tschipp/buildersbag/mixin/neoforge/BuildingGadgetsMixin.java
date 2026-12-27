// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.neoforge;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.buildersbag.api.SuppliedBlocks;

import java.util.List;

@Pseudo
@Mixin(targets = "com.direwolf20.buildinggadgets2.util.BuildingUtils", remap = false)
public abstract class BuildingGadgetsMixin
{
	/** Asks for one block at a time, first to see if it's there and then to take it. Found stacks leave the list. */
	@Inject(method = "checkInventoryForItems", at = @At("TAIL"), require = 0)
	private static void buildersbag$takeFromBags(Inventory inventory, List<ItemStack> missing, boolean simulate,
			CallbackInfo callback)
	{
		missing.removeIf(stack -> simulate
				? SuppliedBlocks.available(inventory.player, stack, stack.getCount()) == stack.getCount()
				: inventory.player instanceof ServerPlayer player
						&& SuppliedBlocks.take(player, stack, stack.getCount()) > 0);
	}

	@ModifyReturnValue(method = "countItemStacks", at = @At("RETURN"), require = 0)
	private static int buildersbag$countBags(int counted, Player player, ItemStack block)
	{
		return counted + SuppliedBlocks.available(player, block, Integer.MAX_VALUE);
	}

	@WrapOperation(method = "giveItemToPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;addItem(Lnet/minecraft/world/item/ItemStack;)Z"),
			require = 0)
	private static boolean buildersbag$giveBackToBags(Player player, ItemStack returned, Operation<Boolean> addItem)
	{
		if (!(player instanceof ServerPlayer serverPlayer))
			return addItem.call(player, returned);
		SuppliedBlocks.giveBack(serverPlayer, returned);
		return true;
	}
}

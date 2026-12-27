// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import tschipp.buildersbag.bag.BagContainer;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.PreviewCounts;

/**
 * Takes blocks from the bags a player carries or wears that have the Supplier module on, crafting them if needed.
 * Creative players aren't special here, so they must be handled separately if they shouldn't be charged.
 */
public final class SuppliedBlocks
{
	private SuppliedBlocks()
	{
	}

	/**
	 * Fast enough to call every frame on the client. A big count takes a few frames and is approximate until then. It
	 * stops at 4096 per bag.
	 */
	public static int available(Player player, ItemStack block, int wanted)
	{
		if (wanted <= 0 || !(block.getItem() instanceof BlockItem))
			return 0;

		Level level = player.level();
		int found = 0;

		if (level.isClientSide)
		{
			for (ItemStack bag : PlayerBags.all(player))
				found += PreviewCounts.SUPPLIED.available(bag, level, block, wanted - found);
			return found;
		}

		for (BagCraftingContext crafting : PlayerBags.suppliers(player))
			found += crafting.makeable(block, wanted - found);
		return found;
	}

	/** @return how many were taken, may be fewer than asked for */
	public static int take(ServerPlayer player, ItemStack block, int amount)
	{
		if (!(block.getItem() instanceof BlockItem))
			return 0;

		int taken = 0;
		for (BagCraftingContext crafting : PlayerBags.suppliers(player))
		{
			int count = taken >= amount ? 0 : crafting.makeable(block, amount - taken);
			if (count > 0 && !crafting.take(block, count).isEmpty())
			{
				taken += count;
				crafting.giveSurplusTo(player);
			}
		}
		return taken;
	}

	public static void giveBack(ServerPlayer player, ItemStack blocks)
	{
		ItemStack left = blocks.copy();

		if (left.getItem() instanceof BlockItem && BagContainer.accepts(left))
			for (BagCraftingContext crafting : PlayerBags.suppliers(player))
			{
				if (left.isEmpty())
					break;
				crafting.giveBack(left);
				left.setCount(crafting.drainSurplus().stream().mapToInt(ItemStack::getCount).sum());
			}

		if (!left.isEmpty())
			player.getInventory().placeItemBackInInventory(left);
	}
}

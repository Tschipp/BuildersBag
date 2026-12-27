// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SolidBucketItem;
import tschipp.buildersbag.api.SuppliedBlocks;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.SelectedBlockContainer;
import tschipp.buildersbag.client.render.HeldBlockDisplay;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.linear.api.BlockSupply;
import tschipp.linear.api.HeldItemHandler;
import tschipp.linear.api.LinearApi;

import java.util.List;

public final class LinearCompat
{
	public static final String MOD_ID = "linear";

	private static final int PICK_ATTEMPTS = 8;

	private static final int COUNTED_CANDIDATES = 8;

	private LinearCompat()
	{
	}

	public static void init()
	{
		LinearApi.registerSupply(new BagSupply());
		LinearApi.registerHeldItem(new BagInHand());
	}

	private static final class BagSupply implements BlockSupply
	{
		@Override
		public int available(Player player, ItemStack block, int wanted)
		{
			return SuppliedBlocks.available(player, block, wanted);
		}

		@Override
		public int take(ServerPlayer player, ItemStack block, int amount)
		{
			return SuppliedBlocks.take(player, block, amount);
		}
	}

	private static final class BagInHand implements HeldItemHandler
	{
		@Override
		public boolean handles(ItemStack held)
		{
			return held.getItem() instanceof BagItem;
		}

		@Override
		public ItemStack preview(Player player, ItemStack held)
		{
			Item shown = HeldBlockDisplay.displayed(held, player.level());
			return shown == null ? ItemStack.EMPTY : new ItemStack(shown);
		}

		@Override
		public int available(Player player, ItemStack held, int wanted)
		{
			BagCraftingContext crafting = BagCraftingContext.of(held, player.level()).orElse(null);
			if (crafting == null)
				return 0;

			List<Item> candidates = crafting.placementCandidates();
			if (candidates.isEmpty())
			{
				ItemStack selected = SelectedBlockContainer.toStack(held);
				return selected.isEmpty() ? 0 : crafting.placeable(selected.getItem(), wanted);
			}

			// Random/Palette pick per position, so use the best of a few as a lower bound.
			int best = 0;
			for (Item candidate : candidates.subList(0, Math.min(COUNTED_CANDIDATES, candidates.size())))
				best = Math.max(best, crafting.placeable(candidate, wanted));
			return best;
		}

		@Override
		public ItemStack takeNext(ServerPlayer player, ItemStack held)
		{
			BagCraftingContext crafting = BagCraftingContext.of(held, player.level()).orElse(null);
			if (crafting == null)
				return ItemStack.EMPTY;

			for (int attempt = 0; attempt < PICK_ATTEMPTS; attempt++)
			{
				ItemStack toPlace = BagItem.choose(crafting, held, player.getRandom());
				if (toPlace.isEmpty() || !(toPlace.getItem() instanceof BlockItem))
					return ItemStack.EMPTY;
				// Linear would leave the empty bucket in the hand, in place of the bag.
				if (toPlace.getItem() instanceof SolidBucketItem)
					continue;

				if (player.isCreative())
					return toPlace.copyWithCount(1);

				ItemStack taken = crafting.take(toPlace, 1);
				crafting.giveSurplusTo(player);
				if (!taken.isEmpty())
					return taken;
			}
			return ItemStack.EMPTY;
		}

		@Override
		public void giveBack(ServerPlayer player, ItemStack held, ItemStack block)
		{
			if (player.isCreative())
				return;

			BagCraftingContext crafting = BagCraftingContext.of(held, player.level()).orElse(null);
			if (crafting == null)
			{
				player.getInventory().placeItemBackInInventory(block);
				return;
			}

			crafting.giveBack(block);
			crafting.giveSurplusTo(player);
		}
	}
}

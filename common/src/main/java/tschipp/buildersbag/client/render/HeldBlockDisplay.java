// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.render;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.BagStateCache;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;

public final class HeldBlockDisplay
{
	public static final int CYCLE_TICKS = 30;

	private static final BagStateCache<List<Item>> CANDIDATES = new BagStateCache<>(64, (bag, level) ->
			BagCraftingContext.of(bag, level).map(BagCraftingContext::placementCandidates).orElse(List.of()));

	private HeldBlockDisplay()
	{
	}

	public static Item displayed(ItemStack bag, Level level)
	{
		Holder<Item> holder = bag.get(ModContent.SELECTED_BLOCK.get());
		Item selected = holder == null ? null : holder.value();
		if (level == null)
			return selected;

		List<Item> cycle = CANDIDATES.get(bag, level);
		return cycle.isEmpty() ? selected : pick(cycle, level.getGameTime());
	}

	public static <T> T pick(List<T> cycle, long gameTime)
	{
		return cycle.get((int) Math.floorMod(gameTime / CYCLE_TICKS, (long) cycle.size()));
	}
}

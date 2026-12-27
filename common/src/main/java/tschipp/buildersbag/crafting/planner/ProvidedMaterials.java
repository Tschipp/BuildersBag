// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import tschipp.buildersbag.api.MaterialSource;
import tschipp.buildersbag.api.MaterialSources;
import tschipp.buildersbag.bag.BagContainer;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.crafting.index.RecipeIndex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ProvidedMaterials(int slot, int budget, List<Offer> offers)
{
	public record Offer(int itemId, int count, int cost)
	{
	}

	public record Draw(int slot, int itemId, int count)
	{
	}

	public static List<ProvidedMaterials> in(List<ItemStack> slots, Level level)
	{
		List<ProvidedMaterials> found = new ArrayList<>();
		for (int slot = 0; slot < slots.size(); slot++)
			if (BagContainer.isSource(slots.get(slot)))
				found.add(of(slot, slots.get(slot), level));
		return found;
	}

	private static ProvidedMaterials of(int slot, ItemStack stack, Level level)
	{
		MaterialSource source = MaterialSources.of(stack);
		int budget = source.budget(stack, level);
		Collector collected = new Collector();
		source.addMaterials(stack, level, collected);

		List<Offer> offers = new ArrayList<>();
		collected.counts.forEach((kind, count) ->
		{
			if (kind.cost <= budget)
				offers.add(new Offer(RecipeIndex.itemId(kind.item), count, kind.cost));
		});
		return new ProvidedMaterials(slot, budget, offers);
	}

	public boolean has(int itemId)
	{
		return offers.stream().anyMatch(offer -> offer.itemId == itemId);
	}

	private static final class Collector implements MaterialSource.Sink
	{
		private final Map<Kind, Integer> counts = new LinkedHashMap<>();

		private record Kind(Item item, int cost)
		{
		}

		@Override
		public void add(ItemStack items)
		{
			if (BagSlots.isPlain(items))
				add(items.getItem(), items.getCount(), 0);
		}

		@Override
		public void add(Item item, int count, int cost)
		{
			if (cost < 0)
				throw new IllegalArgumentException("An item can't cost " + cost);
			if (count > 0)
				counts.merge(new Kind(item, cost), count,
						(one, other) -> (int) Math.min((long) one + other, Integer.MAX_VALUE));
		}
	}
}

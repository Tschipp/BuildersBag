// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.BagContainer;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.crafting.index.RecipeIndex;

import java.util.ArrayList;
import java.util.List;

/**
 * Merges each family of interchangeable blocks into its most common member. A family is everything the active groups
 * connect, so different Chisel mods' same blocks are one family.
 */
final class BagCompactor
{
	static final int NO_FAMILY = -1;

	private final RecipeIndex index;
	private final boolean[] moduleEnabled;
	private final Int2IntOpenHashMap families = new Int2IntOpenHashMap();

	BagCompactor(RecipeIndex index, boolean[] moduleEnabled)
	{
		this.index = index;
		this.moduleEnabled = moduleEnabled;
		this.families.defaultReturnValue(NO_FAMILY);
	}

	List<ItemStack> compact(List<ItemStack> contents)
	{
		Int2ObjectOpenHashMap<Int2IntOpenHashMap> byFamily = new Int2ObjectOpenHashMap<>();

		for (ItemStack stack : contents)
		{
			int family = familyOf(stack);
			if (family != NO_FAMILY)
				byFamily.computeIfAbsent(family, id -> new Int2IntOpenHashMap())
						.addTo(RecipeIndex.itemId(stack.getItem()), stack.getCount());
		}

		List<ItemStack> compacted = new ArrayList<>(contents.size());

		for (ItemStack stack : contents)
		{
			int family = familyOf(stack);
			if (family == NO_FAMILY)
			{
				int left = BagSlots.add(compacted, stack, stack.getCount());
				if (left > 0)
					compacted.add(stack.copyWithCount(left));
				continue;
			}

			Int2IntOpenHashMap members = byFamily.remove(family);
			if (members != null)
				BagSlots.addStacks(compacted, new ItemStack(RecipeIndex.item(mostCommon(members))),
						members.values().intStream().sum());
		}

		return compacted;
	}

	private int familyOf(ItemStack stack)
	{
		// A renamed block would lose its name, and a source is no material.
		if (stack.isEmpty() || !BagSlots.isPlain(stack) || BagContainer.isSource(stack))
			return NO_FAMILY;

		return familyOf(RecipeIndex.itemId(stack.getItem()));
	}

	int familyOf(int itemId)
	{
		if (!families.containsKey(itemId))
			findFamily(itemId);
		return families.get(itemId);
	}

	private void findFamily(int family)
	{
		IntArrayList open = IntArrayList.of(family);
		IntOpenHashSet visited = new IntOpenHashSet();

		while (!open.isEmpty())
			for (int group : index.groupsOf(open.popInt()))
				if (moduleEnabled[index.groupModule(group)] && visited.add(group))
					for (int member : index.groupMembers(group))
						if (families.putIfAbsent(member, family) == NO_FAMILY)
							open.add(member);
	}

	private static int mostCommon(Int2IntOpenHashMap counts)
	{
		int winner = -1;
		int best = -1;

		for (Int2IntMap.Entry entry : counts.int2IntEntrySet())
			if (entry.getIntValue() > best || (entry.getIntValue() == best && entry.getIntKey() < winner))
			{
				best = entry.getIntValue();
				winner = entry.getIntKey();
			}

		return winner;
	}
}

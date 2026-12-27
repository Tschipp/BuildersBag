// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import it.unimi.dsi.fastutil.ints.Int2BooleanMap;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import tschipp.buildersbag.crafting.index.RecipeIndex;

/**
 * Which modules can do the last step of making an item.
 * <p>
 * A way that needs the item itself doesn't count. With logs in the bag, a chisel can turn planks into their variants
 * and back, but planks still only come from crafting.
 */
public final class LastSteps
{
	private final RecipeIndex index;
	private final int[] depth;
	private final boolean[] moduleEnabled;
	private final int[] moduleMaxDepth;

	public LastSteps(RecipeIndex index, AvailabilitySolver.Result reach, boolean[] moduleEnabled, int[] moduleMaxDepth)
	{
		this.index = index;
		this.depth = reach.depth();
		this.moduleEnabled = moduleEnabled;
		this.moduleMaxDepth = moduleMaxDepth;
	}

	public IntSet modulesFor(int itemId)
	{
		IntSet modules = new IntArraySet();
		Int2BooleanMap known = new Int2BooleanOpenHashMap();

		for (int id : index.producedBy(itemId))
		{
			RecipeIndex.Conversion conversion = index.conversion(id);
			if (!modules.contains(conversion.moduleIndex())
					&& works(conversion, AvailabilitySolver.UNREACHABLE, itemId, known))
				modules.add(conversion.moduleIndex());
		}
		for (int group : index.groupsOf(itemId))
			if (!modules.contains(index.groupModule(group))
					&& works(group, AvailabilitySolver.UNREACHABLE, itemId, known))
				modules.add(index.groupModule(group));

		return modules;
	}

	private boolean works(RecipeIndex.Conversion conversion, int below, int without, Int2BooleanMap known)
	{
		if (conversion.isCreation())
			return false;
		for (int key : conversion.ingredientKeys())
			if (!hasOne(index.keyMembers(key), conversion.moduleIndex(), below, without, known))
				return false;
		return moduleEnabled[conversion.moduleIndex()];
	}

	private boolean works(int group, int below, int without, Int2BooleanMap known)
	{
		int module = index.groupModule(group);
		return moduleEnabled[module] && hasOne(index.groupMembers(group), module, below, without, known);
	}

	/** Whether the module gets to use one of these items, from those less than {@code below} steps from the bag. */
	private boolean hasOne(int[] items, int module, int below, int without, Int2BooleanMap known)
	{
		int limit = Math.min(below, moduleMaxDepth[module]);
		for (int item : items)
			if (depth[item] < limit && comesWithout(item, without, known))
				return true;
		return false;
	}

	private boolean comesWithout(int item, int without, Int2BooleanMap known)
	{
		if (item == without)
			return false;
		// The shortest way to an item only leads through items closer to the bag.
		if (depth[item] <= depth[without])
			return true;
		if (known.containsKey(item))
			return known.get(item);

		boolean comes = false;
		for (int id : index.producedBy(item))
			comes = comes || works(index.conversion(id), depth[item], without, known);
		for (int group : index.groupsOf(item))
			comes = comes || works(group, depth[item], without, known);

		known.put(item, comes);
		return comes;
	}
}

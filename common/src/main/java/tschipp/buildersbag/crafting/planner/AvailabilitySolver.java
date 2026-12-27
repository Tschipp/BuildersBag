// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntCollection;
import tschipp.buildersbag.crafting.index.RecipeIndex;

import java.util.Arrays;

/**
 * What a bag can make at all, ignoring counts.
 * Each conversion counts the ingredients it's still missing. At zero its result is available too.
 */
public final class AvailabilitySolver
{
	static final int UNREACHABLE = Integer.MAX_VALUE / 4;

	private AvailabilitySolver()
	{
	}

	public static Result solve(RecipeIndex index, IntCollection seeds, boolean[] moduleEnabled, int[] moduleMaxDepth)
	{
		int itemCount = index.itemCount();
		boolean[] available = new boolean[itemCount];
		int[] depth = new int[itemCount];
		Arrays.fill(depth, UNREACHABLE);

		int[] missing = new int[index.conversionCount()];
		for (int id = 0; id < missing.length; id++)
			missing[id] = index.conversion(id).ingredientKeys().length;

		boolean[] keySatisfied = new boolean[index.keyCount()];
		IntArrayList queue = new IntArrayList();

		for (int seed : seeds)
			if (seed >= 0 && seed < itemCount && !available[seed])
			{
				available[seed] = true;
				depth[seed] = 0;
				queue.add(seed);
			}

		// First in, first out, so every item is reached the shortest way.
		for (int head = 0; head < queue.size(); head++)
		{
			int item = queue.getInt(head);

			expandGroup(index, moduleEnabled, moduleMaxDepth, available, depth, queue, item);

			for (int key : index.keysContaining(item))
			{
				if (keySatisfied[key])
					continue;
				keySatisfied[key] = true;

				for (int conversionId : index.consumedByKey(key))
				{
					RecipeIndex.Conversion conversion = index.conversion(conversionId);
					if (!moduleEnabled[conversion.moduleIndex()])
						continue;
					if (--missing[conversionId] != 0)
						continue;

					int produced = conversion.outputItem();
					if (available[produced])
						continue;

					int reached = chainDepth(index, conversion, depth) + 1;
					if (reached > moduleMaxDepth[conversion.moduleIndex()])
						continue;

					available[produced] = true;
					depth[produced] = reached;
					queue.add(produced);
				}
			}
		}

		return new Result(available, depth);
	}

	private static void expandGroup(RecipeIndex index, boolean[] moduleEnabled, int[] moduleMaxDepth,
			boolean[] available, int[] depth, IntArrayList queue, int item)
	{
		int reached = depth[item] + 1;

		for (int group : index.groupsOf(item))
		{
			int module = index.groupModule(group);
			if (!moduleEnabled[module] || reached > moduleMaxDepth[module])
				continue;

			for (int member : index.groupMembers(group))
				if (!available[member])
				{
					available[member] = true;
					depth[member] = reached;
					queue.add(member);
				}
		}
	}

	static int chainDepth(RecipeIndex index, RecipeIndex.Conversion conversion, int[] depth)
	{
		int worst = 0;
		for (int key : conversion.ingredientKeys())
		{
			int best = UNREACHABLE;
			for (int member : index.keyMembers(key))
				best = Math.min(best, depth[member]);
			worst = Math.max(worst, best);
		}
		return worst;
	}

	public record Result(boolean[] available, int[] depth)
	{
		public boolean isAvailable(int itemId)
		{
			return itemId >= 0 && itemId < available.length && available[itemId];
		}
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import tschipp.buildersbag.crafting.index.RecipeIndex;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

public final class CraftingPlanner
{
	private static final int CLOCK_CHECK_MASK = 255;

	/**
	 * @param conversionId -1 for a group conversion
	 * @param groupId      -1 if it isn't a group conversion
	 */
	public record Step(int conversionId, int groupId, int groupSource, int outputItem, int batches)
	{
		public boolean isGroupConversion()
		{
			return conversionId < 0;
		}
	}

	private final RecipeIndex index;
	private final AvailabilitySolver.Result reach;
	private final boolean[] moduleEnabled;
	private final int[] moduleMaxDepth;
	private final int[] modulePriority;
	private final int nodeBudget;
	private final long timeBudgetNanos;

	private final IntOpenHashSet inProgress = new IntOpenHashSet();
	private final List<Step> steps = new ArrayList<>();
	private int nodesExpanded;
	private long deadline;
	private boolean outOfTime;

	public CraftingPlanner(RecipeIndex index, AvailabilitySolver.Result reach, boolean[] moduleEnabled,
			int[] moduleMaxDepth, int[] modulePriority, int nodeBudget, long timeBudgetNanos)
	{
		this.index = index;
		this.reach = reach;
		this.moduleEnabled = moduleEnabled;
		this.moduleMaxDepth = moduleMaxDepth;
		this.modulePriority = modulePriority;
		this.nodeBudget = nodeBudget;
		this.timeBudgetNanos = timeBudgetNanos;
	}

	/**
	 * @param inventory changed in place, left untouched if planning fails
	 */
	public Optional<List<Step>> plan(VirtualInventory inventory, int itemId, int count)
	{
		steps.clear();
		inProgress.clear();
		nodesExpanded = 0;
		outOfTime = false;

		long now = System.nanoTime();
		deadline = timeBudgetNanos >= Long.MAX_VALUE - Math.max(now, 0) ? Long.MAX_VALUE : now + timeBudgetNanos;

		int mark = inventory.mark();
		if (resolve(inventory, itemId, count, 0, RecipeIndex.NO_GROUP))
			return Optional.of(List.copyOf(steps));

		inventory.rewind(mark);
		return Optional.empty();
	}

	private boolean resolve(VirtualInventory inventory, int itemId, int count, int depth, int fromGroup)
	{
		if (count <= 0)
			return true;
		if (++nodesExpanded > nodeBudget || outOfTime())
			return false;

		int remaining = count - inventory.take(itemId, count);
		if (remaining == 0)
			return true;

		if (!reach.isAvailable(itemId) && !canCreate(itemId, depth))
			return false;

		// Don't re-enter an item we're already making (iron ingot -> block -> ingot).
		if (!inProgress.add(itemId))
			return false;

		try
		{
			for (int conversionId : sortedProducers(itemId))
			{
				RecipeIndex.Conversion conversion = index.conversion(conversionId);
				if (!moduleEnabled[conversion.moduleIndex()])
					continue;
				if (depth + 1 > moduleMaxDepth[conversion.moduleIndex()])
					continue;
				if (conversion.isCreation() && depth > 0)
					continue;

				if (tryConversion(inventory, conversion, conversionId, remaining, depth))
					return true;
			}

			return tryGroup(inventory, itemId, remaining, depth, fromGroup);
		}
		finally
		{
			inProgress.remove(itemId);
		}
	}

	private boolean canCreate(int itemId, int depth)
	{
		return depth == 0 && IntStream.of(index.producedBy(itemId)).anyMatch(id -> index.conversion(id).isCreation());
	}

	private boolean outOfTime()
	{
		if (!outOfTime && (nodesExpanded & CLOCK_CHECK_MASK) == 0 && System.nanoTime() >= deadline)
			outOfTime = true;
		return outOfTime;
	}

	private boolean tryConversion(VirtualInventory inventory, RecipeIndex.Conversion conversion, int conversionId,
			int remaining, int depth)
	{
		int batches = Math.ceilDiv(remaining, conversion.outputCount());
		int mark = inventory.mark();
		int stepCount = steps.size();

		if (!inventory.pay(conversion.moduleIndex(), (long) conversion.cost() * batches))
			return false;

		for (int key : conversion.ingredientKeys())
			if (!resolveKey(inventory, key, batches, depth + 1))
			{
				inventory.rewind(mark);
				truncate(stepCount);
				return false;
			}

		steps.add(new Step(conversionId, -1, -1, conversion.outputItem(), batches));

		int produced = batches * conversion.outputCount();
		inventory.add(conversion.outputItem(), produced - remaining);
		return true;
	}

	/**
	 * Never goes through {@code fromGroup} again. A second conversion in the same group can't reach anything the first
	 * one couldn't, and in a big group trying it eats the whole budget.
	 */
	private boolean tryGroup(VirtualInventory inventory, int itemId, int remaining, int depth, int fromGroup)
	{
		int[] groups = index.groupsOf(itemId);
		if (groups.length == 0)
			return false;

		// All groups together, so a sibling already in the bag wins no matter which group it's from.
		Int2IntLinkedOpenHashMap groupOf = new Int2IntLinkedOpenHashMap();

		for (int group : sorted(groups, this::byPriority, id -> id))
		{
			int module = index.groupModule(group);
			if (group == fromGroup || !moduleEnabled[module] || depth + 1 > moduleMaxDepth[module]
					|| inventory.budget(module) == 0)
				continue;

			for (int member : index.groupMembers(group))
				if (member != itemId)
					groupOf.putIfAbsent(member, group);
		}

		int[] siblings = nearestFirst(inventory, groupOf.keySet().toIntArray());

		for (int sibling : siblings)
		{
			if (remaining == 0)
				break;

			int module = index.groupModule(groupOf.get(sibling));
			int taken = inventory.take(sibling, Math.min(remaining, inventory.budget(module)));
			if (taken == 0)
				continue;
			inventory.pay(module, taken);
			steps.add(new Step(-1, groupOf.get(sibling), sibling, itemId, taken));
			remaining -= taken;
		}
		if (remaining == 0)
			return true;

		for (int sibling : siblings)
		{
			int mark = inventory.mark();
			int stepCount = steps.size();

			if (inventory.pay(index.groupModule(groupOf.get(sibling)), remaining)
					&& resolve(inventory, sibling, remaining, depth + 1, groupOf.get(sibling)))
			{
				steps.add(new Step(-1, groupOf.get(sibling), sibling, itemId, remaining));
				return true;
			}

			inventory.rewind(mark);
			truncate(stepCount);
		}

		return false;
	}

	private boolean resolveKey(VirtualInventory inventory, int keyId, int amount, int depth)
	{
		int[] members = nearestFirst(inventory, index.keyMembers(keyId));

		for (int member : members)
			amount -= inventory.take(member, amount);
		if (amount == 0)
			return true;

		for (int member : members)
		{
			int mark = inventory.mark();
			int stepCount = steps.size();

			if (resolve(inventory, member, amount, depth, RecipeIndex.NO_GROUP))
				return true;

			inventory.rewind(mark);
			truncate(stepCount);
		}

		return false;
	}

	/** By module priority first, so stonecutting beats crafting even when the crafting recipe is shorter. */
	private int[] sortedProducers(int itemId)
	{
		return sorted(index.producedBy(itemId),
				id -> -modulePriority[index.conversion(id).moduleIndex()],
				id -> AvailabilitySolver.chainDepth(index, index.conversion(id), reach.depth()));
	}

	private int[] nearestFirst(VirtualInventory inventory, int[] items)
	{
		return sorted(items, item -> inventory.count(item) > 0 ? 0 : inventory.isProvided(item) ? 1 : 2,
				item -> reach.depth()[item]);
	}

	private int byPriority(int group)
	{
		return -modulePriority[index.groupModule(group)];
	}

	private static int[] sorted(int[] ids, IntUnaryOperator first, IntUnaryOperator second)
	{
		int[] sorted = ids.clone();
		IntArrays.stableSort(sorted, (a, b) ->
		{
			int order = Integer.compare(first.applyAsInt(a), first.applyAsInt(b));
			return order != 0 ? order : Integer.compare(second.applyAsInt(a), second.applyAsInt(b));
		});
		return sorted;
	}

	private void truncate(int size)
	{
		while (steps.size() > size)
			steps.remove(steps.size() - 1);
	}
}

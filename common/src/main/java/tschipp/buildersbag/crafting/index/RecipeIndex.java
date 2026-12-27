// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.index;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import tschipp.buildersbag.api.BagModule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Flat int arrays, only with what can lead to a placeable block.
 * Recipes that convert any member into any other are stored as groups.
 */
public final class RecipeIndex
{
	public static final int NO_GROUP = -1;

	/** @param ingredientKeys ids into {@link #keyMembers(int)} */
	public record Conversion(int[] ingredientKeys, int outputItem, int outputCount, int moduleIndex, int cost)
	{
		public boolean isCreation()
		{
			return ingredientKeys.length == 0;
		}
	}

	private final List<ResourceKey<BagModule>> modules;
	private final Object2IntOpenHashMap<ResourceKey<BagModule>> moduleIndices;
	private final int[][] keyMembers;
	private final Conversion[] conversions;
	private final int[][] producedBy;
	private final int[][] consumedByKey;
	private final int[][] keysContaining;
	private final int[][] groupsOf;
	private final int[][] groupMembers;
	private final int[] groupModule;
	private final int[] cheapestCost;

	private RecipeIndex(List<ResourceKey<BagModule>> modules, int[][] keyMembers, Conversion[] conversions,
			int[][] producedBy, int[][] consumedByKey, int[][] keysContaining, int[][] groupsOf, int[][] groupMembers,
			int[] groupModule)
	{
		this.modules = modules;
		this.moduleIndices = new Object2IntOpenHashMap<>(modules.size());
		this.moduleIndices.defaultReturnValue(-1);
		for (int i = 0; i < modules.size(); i++)
			this.moduleIndices.put(modules.get(i), i);

		this.keyMembers = keyMembers;
		this.conversions = conversions;
		this.producedBy = producedBy;
		this.consumedByKey = consumedByKey;
		this.keysContaining = keysContaining;
		this.groupsOf = groupsOf;
		this.groupMembers = groupMembers;
		this.groupModule = groupModule;
		this.cheapestCost = cheapestCost(modules.size(), conversions, groupModule);
	}

	private static int[] cheapestCost(int moduleCount, Conversion[] conversions, int[] groupModule)
	{
		int[] cheapest = new int[moduleCount];
		Arrays.fill(cheapest, Integer.MAX_VALUE);
		for (Conversion conversion : conversions)
			cheapest[conversion.moduleIndex()] = Math.min(cheapest[conversion.moduleIndex()], conversion.cost());
		for (int module : groupModule)
			cheapest[module] = Math.min(cheapest[module], 1);

		// Without conversions it pays for something else, at least 1.
		for (int module = 0; module < moduleCount; module++)
			if (cheapest[module] == Integer.MAX_VALUE)
				cheapest[module] = 1;
		return cheapest;
	}

	public int moduleCount()
	{
		return modules.size();
	}

	public List<ResourceKey<BagModule>> modules()
	{
		return modules;
	}

	public int moduleIndex(ResourceKey<BagModule> module)
	{
		return moduleIndices.getInt(module);
	}

	public int groupCount()
	{
		return groupMembers.length;
	}

	public Conversion conversion(int id)
	{
		return conversions[id];
	}

	public int conversionCount()
	{
		return conversions.length;
	}

	public int[] producedBy(int itemId)
	{
		return producedBy[itemId];
	}

	public int[] consumedByKey(int keyId)
	{
		return consumedByKey[keyId];
	}

	public int[] keysContaining(int itemId)
	{
		return keysContaining[itemId];
	}

	public int[] keyMembers(int keyId)
	{
		return keyMembers[keyId];
	}

	public int keyCount()
	{
		return keyMembers.length;
	}

	public int itemCount()
	{
		return producedBy.length;
	}

	public int[] groupsOf(int itemId)
	{
		return groupsOf[itemId];
	}

	public int[] groupMembers(int groupId)
	{
		return groupMembers[groupId];
	}

	public int groupModule(int groupId)
	{
		return groupModule[groupId];
	}

	public int cheapestCost(int moduleIndex)
	{
		return cheapestCost[moduleIndex];
	}

	public static int itemId(Item item)
	{
		return BuiltInRegistries.ITEM.getId(item);
	}

	public static Item item(int itemId)
	{
		return BuiltInRegistries.ITEM.byId(itemId);
	}

	/** @param useful {@code null} keeps everything */
	static RecipeIndex of(int itemCount, List<ResourceKey<BagModule>> modules, List<int[]> keyMembers,
			List<Conversion> conversions, List<int[]> groups, int[] groupModules, boolean[] useful)
	{
		List<IntArrayList> itemGroups = newBuckets(itemCount);
		for (int group = 0; group < groups.size(); group++)
			for (int member : groups.get(group))
				itemGroups.get(member).add(group);

		Conversion[] kept = conversions.stream()
				.filter(conversion -> useful == null || useful[conversion.outputItem()])
				.toArray(Conversion[]::new);

		int[][] producedBy = invert(kept.length, itemCount, id -> new int[] { kept[id].outputItem() });
		int[][] consumedByKey = invert(kept.length, keyMembers.size(), id -> kept[id].ingredientKeys());

		List<IntArrayList> containing = newBuckets(itemCount);
		for (int key = 0; key < keyMembers.size(); key++)
			for (int member : keyMembers.get(key))
				containing.get(member).add(key);

		return new RecipeIndex(List.copyOf(modules), keyMembers.toArray(int[][]::new), kept, producedBy, consumedByKey,
				toArrays(containing), toArrays(itemGroups), groups.toArray(int[][]::new), groupModules);
	}

	private static int[][] invert(int sourceCount, int bucketCount, IntFunction<int[]> targets)
	{
		List<IntArrayList> buckets = newBuckets(bucketCount);
		for (int source = 0; source < sourceCount; source++)
			for (int target : targets.apply(source))
				buckets.get(target).add(source);
		return toArrays(buckets);
	}

	private static List<IntArrayList> newBuckets(int count)
	{
		List<IntArrayList> buckets = new ArrayList<>(count);
		for (int i = 0; i < count; i++)
			buckets.add(new IntArrayList(0));
		return buckets;
	}

	private static int[][] toArrays(List<IntArrayList> buckets)
	{
		int[][] result = new int[buckets.size()][];
		for (int i = 0; i < buckets.size(); i++)
			result[i] = buckets.get(i).toIntArray();
		return result;
	}
}

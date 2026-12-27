// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.index;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.crafting.planner.AvailabilitySolver;
import tschipp.buildersbag.crafting.planner.VirtualInventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

public final class TestGraph
{
	public static final int MODULE_CRAFTING = 0;
	public static final int MODULE_GROUP = 1;
	public static final int MODULE_ALT = 2;
	public static final int MODULES = 3;

	private static final List<ResourceKey<BagModule>> MODULE_KEYS = List.of(
			ResourceKey.create(BagModule.REGISTRY, ResourceLocation.fromNamespaceAndPath("test", "crafting")),
			ResourceKey.create(BagModule.REGISTRY, ResourceLocation.fromNamespaceAndPath("test", "group")),
			ResourceKey.create(BagModule.REGISTRY, ResourceLocation.fromNamespaceAndPath("test", "alt")));

	private final List<int[]> keys = new ArrayList<>();
	private final List<RecipeIndex.Conversion> conversions = new ArrayList<>();
	private final List<int[]> groups = new ArrayList<>();
	private final List<Integer> groupModules = new ArrayList<>();
	private final int itemCount;

	public TestGraph(int itemCount)
	{
		this.itemCount = itemCount;
	}

	public TestGraph recipe(int output, int outputCount, int[]... ingredients)
	{
		return recipe(MODULE_CRAFTING, output, outputCount, ingredients);
	}

	public TestGraph recipe(int module, int output, int outputCount, int[]... ingredients)
	{
		return recipeCosting(1, module, output, outputCount, ingredients);
	}

	public TestGraph recipeCosting(int cost, int module, int output, int outputCount, int[]... ingredients)
	{
		int[] keyIds = new int[ingredients.length];
		for (int i = 0; i < ingredients.length; i++)
			keyIds[i] = key(ingredients[i]);

		conversions.add(new RecipeIndex.Conversion(keyIds, output, outputCount, module, cost));
		return this;
	}

	public TestGraph group(int... members)
	{
		return groupOwnedBy(MODULE_GROUP, members);
	}

	public TestGraph groupOwnedBy(int module, int... members)
	{
		groups.add(members);
		groupModules.add(module);
		return this;
	}

	public RecipeIndex build()
	{
		int[] groupOwners = new int[groupModules.size()];
		for (int i = 0; i < groupOwners.length; i++)
			groupOwners[i] = groupModules.get(i);

		return RecipeIndex.of(itemCount, MODULE_KEYS, keys, conversions, groups, groupOwners, null);
	}

	private int key(int[] items)
	{
		int[] members = IntStream.of(items).sorted().distinct().toArray();
		for (int i = 0; i < keys.size(); i++)
			if (Arrays.equals(keys.get(i), members))
				return i;

		keys.add(members);
		return keys.size() - 1;
	}

	public static int[] any(int... items)
	{
		return items;
	}

	public static AvailabilitySolver.Result reach(RecipeIndex index, VirtualInventory contents, boolean[] enabled,
			int[] maxDepth)
	{
		return AvailabilitySolver.solve(index, contents.counts().keySet(), enabled, maxDepth);
	}

	public static boolean[] allModulesEnabled()
	{
		boolean[] enabled = new boolean[MODULES];
		Arrays.fill(enabled, true);
		return enabled;
	}

	public static int[] maxDepth(int depth)
	{
		int[] depths = new int[MODULES];
		Arrays.fill(depths, depth);
		return depths;
	}

	public static int[] priorities(int preferredModule)
	{
		int[] weights = new int[MODULES];
		if (preferredModule >= 0)
			weights[preferredModule] = 1;
		return weights;
	}
}

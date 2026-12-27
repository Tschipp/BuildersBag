// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;
import tschipp.buildersbag.crafting.planner.AvailabilitySolver;
import tschipp.buildersbag.crafting.planner.CraftingPlanner;
import tschipp.buildersbag.crafting.planner.CraftingPlanner.Step;
import tschipp.buildersbag.crafting.planner.VirtualInventory;
import tschipp.buildersbag.data.ModBagModules;

import java.util.List;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CraftingIndexGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void indexBuildsFromRealRecipes(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());

		if (index.moduleCount() == 0)
			helper.fail("no bag modules were loaded from the datapack registry");
		if (index.conversionCount() == 0)
			helper.fail("no conversions were collected from the recipe manager");

		if (index.moduleIndex(ModBagModules.CRAFTING) < 0)
			helper.fail("the crafting module is missing from the index");
		if (index.moduleIndex(ModBagModules.STONECUTTING) < 0)
			helper.fail("the stonecutting module is missing from the index");

		if (index.moduleIndex(ModBagModules.CHIPPED) < 0)
			helper.fail("every registered module should get an index");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void oneLogReachesFencesTransitively(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		boolean[] enabled = new boolean[index.moduleCount()];
		int[] maxDepth = new int[index.moduleCount()];
		enable(index, enabled, maxDepth);

		int log = RecipeIndex.itemId(Items.OAK_LOG);
		AvailabilitySolver.Result result = AvailabilitySolver.solve(index, IntArrayList.of(log), enabled, maxDepth);

		expect(helper, result, Items.OAK_PLANKS, "planks from a log");
		expect(helper, result, Items.STICK, "sticks from planks");
		expect(helper, result, Items.OAK_FENCE, "a fence from planks and sticks");

		if (result.isAvailable(RecipeIndex.itemId(Items.DIAMOND_BLOCK)))
			helper.fail("a log must not make diamond blocks reachable");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void plannerProducesAWorkablePlan(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		boolean[] enabled = new boolean[index.moduleCount()];
		int[] maxDepth = new int[index.moduleCount()];
		enable(index, enabled, maxDepth);

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(RecipeIndex.itemId(Items.OAK_LOG), 2);

		AvailabilitySolver.Result reach = AvailabilitySolver.solve(index, inventory.counts().keySet(), enabled, maxDepth);
		CraftingPlanner planner = new CraftingPlanner(index, reach, enabled, maxDepth, new int[index.moduleCount()], 20_000,
				Long.MAX_VALUE);
		Optional<List<Step>> plan = planner.plan(inventory, RecipeIndex.itemId(Items.OAK_FENCE), 3);

		if (plan.isEmpty())
			helper.fail("two oak logs should be enough for three oak fences");
		if (plan.get().isEmpty())
			helper.fail("the plan has no steps");

		helper.succeed();
	}

	private static void enable(RecipeIndex index, boolean[] enabled, int[] maxDepth)
	{
		for (int i = 0; i < index.moduleCount(); i++)
		{
			enabled[i] = true;
			maxDepth[i] = 8;
		}
	}

	private static void expect(GameTestHelper helper, AvailabilitySolver.Result result, Item item, String what)
	{
		if (!result.isAvailable(RecipeIndex.itemId(item)))
			helper.fail("expected " + what + " (" + BuiltInRegistries.ITEM.getKey(item) + ")");
	}
}

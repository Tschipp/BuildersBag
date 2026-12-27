// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.TestGraph;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tschipp.buildersbag.crafting.index.TestGraph.MODULES;
import static tschipp.buildersbag.crafting.index.TestGraph.MODULE_ALT;
import static tschipp.buildersbag.crafting.index.TestGraph.MODULE_CRAFTING;
import static tschipp.buildersbag.crafting.index.TestGraph.MODULE_GROUP;
import static tschipp.buildersbag.crafting.index.TestGraph.allModulesEnabled;
import static tschipp.buildersbag.crafting.index.TestGraph.any;
import static tschipp.buildersbag.crafting.index.TestGraph.maxDepth;

class LastStepsTest
{
	@Test
	@DisplayName("a chain across modules counts for the module that finishes it")
	void chainsAcrossModules()
	{
		int clay = 0, cactus = 1, terracotta = 2, dye = 3, green = 4, glazed = 5;
		RecipeIndex index = new TestGraph(6)
				.recipe(MODULE_ALT, terracotta, 1, any(clay))
				.recipe(MODULE_ALT, dye, 1, any(cactus))
				.recipe(green, 8, any(terracotta), any(dye))
				.recipe(MODULE_ALT, glazed, 1, any(green))
				.build();

		assertEquals(Set.of(MODULE_ALT), modules(index, terracotta, maxDepth(8), clay, cactus));
		assertEquals(Set.of(MODULE_CRAFTING), modules(index, green, maxDepth(8), clay, cactus));
		assertEquals(Set.of(MODULE_ALT), modules(index, glazed, maxDepth(8), clay, cactus));
		assertEquals(Set.of(), modules(index, glazed, maxDepth(8), clay), "nothing gives dye");
		assertEquals(Set.of(), modules(index, glazed, maxDepth(2), clay, cactus), "that's the third step");
	}

	@Test
	@DisplayName("every module that can finish it counts, even if it takes longer")
	void severalModulesCanFinishIt()
	{
		int stone = 0, bricks = 1, stairs = 2;
		RecipeIndex index = new TestGraph(3)
				.recipe(MODULE_ALT, stairs, 1, any(stone))
				.recipe(MODULE_ALT, bricks, 1, any(stone))
				.recipe(stairs, 4, any(bricks))
				.build();

		assertEquals(Set.of(MODULE_ALT, MODULE_CRAFTING), modules(index, stairs, maxDepth(8), stone));
	}

	@Test
	@DisplayName("a module that only gets there from the item itself doesn't count")
	void waysBackDoNotCount()
	{
		int log = 0, planks = 1, carved = 2, tiled = 3, slab = 4;
		RecipeIndex index = new TestGraph(5)
				.recipe(planks, 4, any(log))
				.group(planks, carved, tiled)
				.recipe(MODULE_ALT, slab, 2, any(tiled))
				.recipe(MODULE_ALT, planks, 1, any(slab))
				.build();

		assertEquals(Set.of(MODULE_CRAFTING), modules(index, planks, maxDepth(8), log));
		assertEquals(Set.of(MODULE_GROUP), modules(index, carved, maxDepth(8), log));
		assertEquals(Set.of(MODULE_ALT), modules(index, slab, maxDepth(8), log));

		assertEquals(Set.of(MODULE_CRAFTING, MODULE_GROUP, MODULE_ALT), modules(index, planks, maxDepth(8), log, carved));
	}

	@Test
	@DisplayName("a module that creates it from nothing doesn't count")
	void creationsDoNotCount()
	{
		int log = 0, planks = 1;
		RecipeIndex index = new TestGraph(2)
				.recipe(planks, 4, any(log))
				.recipe(MODULE_ALT, planks, 1)
				.build();

		assertEquals(Set.of(MODULE_CRAFTING), modules(index, planks, maxDepth(8), log));
	}

	@Test
	@DisplayName("in random graphs, every makeable item has a module, and each of those really can finish it")
	void randomGraphs()
	{
		int items = 14;
		int checked = 0;

		for (int seed = 0; seed < 2000; seed++)
		{
			Random random = new Random(seed);
			List<int[]> recipes = new ArrayList<>();
			for (int i = 0; i < 16; i++)
				recipes.add(new int[] { random.nextInt(MODULES), random.nextInt(items), random.nextInt(items),
						random.nextInt(items), random.nextInt(items) });
			int[] group = random.ints(4, 0, items).distinct().toArray();
			int[] seeds = random.ints(2, 0, items).distinct().toArray();

			RecipeIndex index = graph(items, recipes, group, -1);
			AvailabilitySolver.Result reach = solve(index, maxDepth(8), seeds);
			for (int item = 0; item < items; item++)
			{
				if (reach.depth()[item] == 0)
					continue;

				Set<Integer> modules = modules(index, item, maxDepth(8), seeds);
				assertEquals(reach.isAvailable(item), !modules.isEmpty(), "item " + item + " of graph " + seed);

				AvailabilitySolver.Result without = solve(graph(items, recipes, group, item), maxDepth(items), seeds);
				assertFalse(without.isAvailable(item));
				for (int module : modules)
				{
					assertTrue(finishes(module, item, recipes, group, without),
							"module " + module + " can't make item " + item + " of graph " + seed);
					checked++;
				}
			}
		}
		assertTrue(checked > 5000, "too few to tell anything: " + checked);
	}

	/** @param recipes module, output, two items for the first ingredient, one for the second */
	private static RecipeIndex graph(int items, List<int[]> recipes, int[] group, int without)
	{
		TestGraph graph = new TestGraph(items);
		for (int[] recipe : recipes)
			if (recipe[1] != without)
				graph.recipe(recipe[0], recipe[1], 1, any(recipe[2], recipe[3]), any(recipe[4]));
		return graph.group(IntStream.of(group).filter(item -> item != without).toArray()).build();
	}

	private static boolean finishes(int module, int item, List<int[]> recipes, int[] group,
			AvailabilitySolver.Result available)
	{
		boolean fromGroup = module == MODULE_GROUP && IntStream.of(group).anyMatch(member -> member == item)
				&& IntStream.of(group).anyMatch(available::isAvailable);
		return fromGroup || recipes.stream().anyMatch(recipe -> recipe[0] == module && recipe[1] == item
				&& (available.isAvailable(recipe[2]) || available.isAvailable(recipe[3]))
				&& available.isAvailable(recipe[4]));
	}

	private static AvailabilitySolver.Result solve(RecipeIndex index, int[] maxDepth, int... seeds)
	{
		return AvailabilitySolver.solve(index, IntArrayList.of(seeds), allModulesEnabled(), maxDepth);
	}

	private static Set<Integer> modules(RecipeIndex index, int item, int[] maxDepth, int... seeds)
	{
		return Set.copyOf(new LastSteps(index, solve(index, maxDepth, seeds), allModulesEnabled(), maxDepth)
				.modulesFor(item));
	}
}

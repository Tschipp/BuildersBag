// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.TestGraph;
import tschipp.buildersbag.crafting.planner.AvailabilitySolver;
import tschipp.buildersbag.crafting.planner.CraftingPlanner;
import tschipp.buildersbag.crafting.planner.CraftingPlanner.Step;
import tschipp.buildersbag.crafting.planner.VirtualInventory;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tschipp.buildersbag.crafting.index.TestGraph.MODULE_ALT;
import static tschipp.buildersbag.crafting.index.TestGraph.allModulesEnabled;
import static tschipp.buildersbag.crafting.index.TestGraph.any;
import static tschipp.buildersbag.crafting.index.TestGraph.maxDepth;
import static tschipp.buildersbag.crafting.index.TestGraph.priorities;
import static tschipp.buildersbag.crafting.index.TestGraph.reach;

class CraftingTest
{
	private static final int LOG = 0;
	private static final int PLANKS = 1;
	private static final int STICK = 2;
	private static final int FENCE = 3;

	private static final int INGOT = 4;
	private static final int BLOCK = 5;

	private static final int STONE_A = 6;
	private static final int STONE_B = 7;
	private static final int STONE_C = 8;

	private static final int ITEMS = 9;

	private static RecipeIndex woodGraph()
	{
		return new TestGraph(ITEMS)
				.recipe(PLANKS, 4, any(LOG))
				.recipe(STICK, 4, any(PLANKS), any(PLANKS))
				.recipe(FENCE, 3, any(PLANKS), any(PLANKS), any(PLANKS), any(PLANKS), any(STICK), any(STICK))
				.build();
	}

	@Test
	@DisplayName("one log makes a fence reachable, transitively")
	void availabilityIsTransitive()
	{
		RecipeIndex index = woodGraph();
		AvailabilitySolver.Result result = AvailabilitySolver.solve(index, IntArrayList.of(LOG),
				allModulesEnabled(), maxDepth(8));

		assertTrue(result.isAvailable(PLANKS), "planks from a log");
		assertTrue(result.isAvailable(STICK), "sticks from planks");
		assertTrue(result.isAvailable(FENCE), "fence from planks and sticks");
	}

	@Test
	@DisplayName("availability respects the module depth limit")
	void availabilityRespectsMaxDepth()
	{
		RecipeIndex index = woodGraph();
		AvailabilitySolver.Result result = AvailabilitySolver.solve(index, IntArrayList.of(LOG),
				allModulesEnabled(), maxDepth(1));

		assertTrue(result.isAvailable(PLANKS), "planks are one step away");
		assertFalse(result.isAvailable(STICK), "sticks are two steps away and must be cut off");
	}

	@Test
	@DisplayName("surplus from an over-producing recipe lands back in the bag")
	void surplusIsKept()
	{
		RecipeIndex index = woodGraph();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 1);

		CraftingPlanner planner = planner(index, inventory);
		assertTrue(planner.plan(inventory, STICK, 2).isPresent(), "one log is enough for two sticks");

		assertEquals(0, inventory.count(LOG), "the log is spent");
		assertEquals(2, inventory.count(PLANKS), "two planks left over");
		assertEquals(2, inventory.count(STICK), "two sticks left over");
	}

	@Test
	@DisplayName("a later request spends leftovers instead of raw material")
	void leftoversAreSpentBeforeCrafting()
	{
		RecipeIndex index = woodGraph();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 2);

		CraftingPlanner planner = planner(index, inventory);
		assertTrue(planner.plan(inventory, PLANKS, 3).isPresent(), "first request");
		assertEquals(1, inventory.count(LOG), "only one log needed for three planks");
		assertEquals(1, inventory.count(PLANKS), "one plank left over");

		assertTrue(planner.plan(inventory, PLANKS, 1).isPresent(), "second request");
		assertEquals(1, inventory.count(LOG), "the leftover plank covered it, no second log spent");
	}

	@Test
	@DisplayName("a fence needs six planks, so one log is not enough")
	void fenceNeedsTwoLogs()
	{
		RecipeIndex index = woodGraph();

		VirtualInventory oneLog = new VirtualInventory();
		oneLog.seed(LOG, 1);
		assertFalse(planner(index, oneLog)
				.plan(oneLog, FENCE, 3).isPresent(), "4 planks cannot cover 4 planks plus 2 sticks");

		VirtualInventory twoLogs = new VirtualInventory();
		twoLogs.seed(LOG, 2);
		assertTrue(planner(index, twoLogs)
				.plan(twoLogs, FENCE, 3).isPresent(), "two logs are enough");
	}

	@Test
	@DisplayName("a plan fails cleanly when the bag is short, leaving the inventory untouched")
	void insufficientInputLeavesInventoryUnchanged()
	{
		RecipeIndex index = woodGraph();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(PLANKS, 1);

		CraftingPlanner planner = planner(index, inventory);
		assertFalse(planner.plan(inventory, FENCE, 3).isPresent(), "one plank cannot make a fence");
		assertEquals(1, inventory.count(PLANKS), "a failed plan must not consume anything");
	}

	@Test
	@DisplayName("ingot/block cycles terminate in both layers")
	void cyclesTerminate()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(BLOCK, 1, any(INGOT), any(INGOT), any(INGOT), any(INGOT), any(INGOT), any(INGOT), any(INGOT),
						any(INGOT), any(INGOT))
				.recipe(INGOT, 9, any(BLOCK))
				.build();

		AvailabilitySolver.Result result = AvailabilitySolver.solve(index, IntArrayList.of(INGOT),
				allModulesEnabled(), maxDepth(8));
		assertTrue(result.isAvailable(BLOCK), "nine ingots make a block");

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(INGOT, 9);
		CraftingPlanner planner = planner(index, inventory);
		assertTrue(planner.plan(inventory, BLOCK, 1).isPresent(), "planning a block terminates");

		VirtualInventory empty = new VirtualInventory();
		assertFalse(planner(index, empty)
				.plan(empty, BLOCK, 1).isPresent(), "an empty bag cannot bootstrap a cycle");
	}

	@Test
	@DisplayName("equivalence groups convert in one step, in both directions")
	void equivalenceGroupsConvertBothWays()
	{
		RecipeIndex index = new TestGraph(ITEMS).group(STONE_A, STONE_B, STONE_C).build();

		AvailabilitySolver.Result result = AvailabilitySolver.solve(index, IntArrayList.of(STONE_B),
				allModulesEnabled(), maxDepth(8));
		assertTrue(result.isAvailable(STONE_A), "any member reaches any other");
		assertTrue(result.isAvailable(STONE_C), "the whole group lands in one step");

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(STONE_B, 5);
		CraftingPlanner planner = planner(index, inventory);
		Optional<List<Step>> plan = planner.plan(inventory, STONE_C, 5);

		assertTrue(plan.isPresent(), "group conversion is 1:1");
		assertEquals(1, plan.get().size(), "one conversion step");
		assertTrue(plan.get().getFirst().isGroupConversion());
		assertEquals(STONE_B, plan.get().getFirst().groupSource());
	}

	@Test
	@DisplayName("the planner prefers the shallower of two recipes for the same item")
	void plannerPrefersShallowRecipes()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(PLANKS, 4, any(LOG))
				.recipe(STICK, 4, any(PLANKS), any(PLANKS))
				.recipe(FENCE, 1, any(STICK))
				.recipe(FENCE, 1, any(LOG))
				.build();

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 1);

		int[] depth = reach(index, inventory, allModulesEnabled(), maxDepth(8)).depth();
		assertEquals(1, depth[PLANKS], "planks are one step from a log");
		assertEquals(2, depth[STICK], "sticks are two");
		assertEquals(1, depth[FENCE], "the direct log recipe wins the depth");

		List<Step> steps = planner(index, inventory).plan(inventory, FENCE, 1).orElseThrow();
		assertEquals(1, steps.size(), "and the plan");
	}

	@Test
	@DisplayName("an ingredient can be a mix of everything it accepts")
	void mixedIngredientsAddUp()
	{
		int[] either = any(STONE_A, STONE_B);
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(BLOCK, 1, either, either, either, either, either, either, either, either)
				.build();

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(STONE_A, 33);
		inventory.seed(STONE_B, 31);
		assertTrue(planner(index, inventory).plan(inventory, BLOCK, 8).isPresent(), "64 planks are eight chests");
		assertEquals(0, inventory.count(STONE_A) + inventory.count(STONE_B), "all of them used");
		assertFalse(planner(index, inventory).plan(inventory, BLOCK, 1).isPresent(), "and nothing left for a ninth");
	}

	@Test
	@DisplayName("a group conversion can use up several members")
	void mixedGroupMembersAddUp()
	{
		RecipeIndex index = new TestGraph(ITEMS).group(STONE_A, STONE_B, STONE_C).build();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(STONE_B, 3);
		inventory.seed(STONE_C, 2);

		List<Step> steps = planner(index, inventory).plan(inventory, STONE_A, 5).orElseThrow();
		assertEquals(5, steps.stream().mapToInt(Step::batches).sum(), "one conversion per item");
	}

	@Test
	@DisplayName("big groups that craft into each other don't use up the search")
	void bigGroupsStayCheap()
	{
		int size = 40;
		int[] slabs = IntStream.range(0, size).toArray();
		int[] bricks = IntStream.range(size, 2 * size).toArray();
		TestGraph graph = new TestGraph(2 * size).group(slabs).group(bricks);
		for (int i = 0; i < size; i++)
			graph.recipe(slabs[i], 1, any(bricks[i])).recipe(bricks[i], 1, any(slabs[i]), any(slabs[i]));
		RecipeIndex index = graph.build();

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(slabs[5], 1);
		assertTrue(planner(index, inventory).plan(inventory, slabs[0], 1).isPresent(), "a slab converts to any other slab");
	}

	@Test
	@DisplayName("the order of the bag's slots doesn't change what it can make")
	void slotOrderDoesNotMatter()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(PLANKS, 1, any(LOG))
				.recipe(BLOCK, 1, any(PLANKS))
				.recipe(BLOCK, 1, any(INGOT))
				.recipe(FENCE, 1, any(BLOCK))
				.build();

		for (IntArrayList slots : List.of(IntArrayList.of(LOG, INGOT), IntArrayList.of(INGOT, LOG)))
			assertTrue(AvailabilitySolver.solve(index, slots, allModulesEnabled(), maxDepth(2)).isAvailable(FENCE),
					"a fence from slots " + slots);
	}

	@Test
	@DisplayName("module priority outranks recipe depth")
	void priorityBeatsDepth()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(TestGraph.MODULE_CRAFTING, FENCE, 1, any(LOG))
				.recipe(TestGraph.MODULE_ALT, PLANKS, 1, any(LOG))
				.recipe(TestGraph.MODULE_ALT, FENCE, 1, any(PLANKS))
				.build();

		assertEquals(TestGraph.MODULE_CRAFTING, moduleThatMadeFence(index, priorities(-1)),
				"with nothing to separate them, the shallower recipe wins");

		assertEquals(TestGraph.MODULE_ALT, moduleThatMadeFence(index, priorities(TestGraph.MODULE_ALT)),
				"a higher-priority module wins even though its route is deeper");
	}

	@Test
	@DisplayName("a step is paid per batch, by the module that actually ran it")
	void workFollowsThePlan()
	{
		RecipeIndex index = woodGraph();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 4);

		List<Step> steps = planner(index, inventory)
				.plan(inventory, STICK, 2).orElseThrow();

		Int2LongOpenHashMap costs = BagCraftingContext.costByModule(index, steps);

		assertEquals(1, costs.size(), "only the module that ran is charged");
		assertEquals(2, costs.get(TestGraph.MODULE_CRAFTING), "one per batch, every batch");
	}

	@Test
	@DisplayName("a conversion is charged what it costs, and nothing if it's free")
	void workDependsOnTheConversion()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipeCosting(200, TestGraph.MODULE_ALT, INGOT, 1, any(LOG))
				.recipeCosting(0, TestGraph.MODULE_CRAFTING, BLOCK, 1, any(INGOT), any(INGOT))
				.build();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 4);

		List<Step> steps = planner(index, inventory)
				.plan(inventory, BLOCK, 2).orElseThrow();
		Int2LongOpenHashMap costs = BagCraftingContext.costByModule(index, steps);

		assertEquals(4L * 200, costs.get(TestGraph.MODULE_ALT), "four ingots");
		assertFalse(costs.containsKey(TestGraph.MODULE_CRAFTING), "the blocks are free");
	}

	@Test
	@DisplayName("the cheapest cost of a module is that of its cheapest conversion, 1 for groups and without any")
	void cheapestCost()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipeCosting(200, TestGraph.MODULE_ALT, INGOT, 1, any(LOG))
				.recipeCosting(100, TestGraph.MODULE_ALT, STICK, 1, any(LOG))
				.group(STONE_A, STONE_B)
				.build();

		assertEquals(100, index.cheapestCost(TestGraph.MODULE_ALT));
		assertEquals(1, index.cheapestCost(TestGraph.MODULE_GROUP));
		assertEquals(1, index.cheapestCost(TestGraph.MODULE_CRAFTING));
	}

	@Test
	@DisplayName("a module makes as many as it can pay for, across a whole chain")
	void limitedWorkEndsThePlan()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipeCosting(200, TestGraph.MODULE_ALT, INGOT, 1, any(LOG))
				.recipe(BLOCK, 1, any(INGOT), any(INGOT))
				.build();

		for (int blocks = 1; blocks <= 3; blocks++)
		{
			VirtualInventory inventory = new VirtualInventory();
			inventory.seed(LOG, 64);
			inventory.setBudget(TestGraph.MODULE_ALT, 999);

			assertEquals(blocks <= 2, planner(index, inventory).plan(inventory, BLOCK, blocks).isPresent(),
					blocks + " blocks");
			assertEquals(blocks <= 2 ? 999 - blocks * 400 : 999, inventory.budget(TestGraph.MODULE_ALT),
					"budget after " + blocks);
			assertEquals(blocks <= 2 ? 64 - 2 * blocks : 64, inventory.count(LOG), "logs left after " + blocks);
		}
	}

	@Test
	@DisplayName("a module that can't pay leaves it to the next one, and gets back what a dead end cost")
	void limitedWorkFallsBack()
	{
		// The preferred way fails after paying for the planks.
		RecipeIndex index = new TestGraph(ITEMS)
				.recipeCosting(10, TestGraph.MODULE_ALT, PLANKS, 1, any(LOG))
				.recipeCosting(1, TestGraph.MODULE_ALT, FENCE, 1, any(PLANKS), any(STICK))
				.recipe(FENCE, 1, any(PLANKS), any(PLANKS))
				.build();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 2);
		inventory.setBudget(TestGraph.MODULE_ALT, 20);

		assertTrue(planner(index, inventory, allModulesEnabled(), priorities(TestGraph.MODULE_ALT))
				.plan(inventory, FENCE, 1).isPresent(), "20 is enough for two planks, if nothing else is charged");
		assertEquals(0, inventory.budget(TestGraph.MODULE_ALT));

		VirtualInventory poor = new VirtualInventory();
		poor.seed(LOG, 2);
		poor.setBudget(TestGraph.MODULE_ALT, 19);
		assertFalse(planner(index, poor).plan(poor, FENCE, 1).isPresent(), "one short");
		assertEquals(19, poor.budget(TestGraph.MODULE_ALT), "and nothing is gone");
	}

	@Test
	@DisplayName("a group conversion costs 1 per item, and other groups make up for one that runs out")
	void limitedWorkInGroups()
	{
		RecipeIndex index = overlappingGroups();

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(STONE_B, 5);
		inventory.seed(STONE_C, 5);
		inventory.setBudget(TestGraph.MODULE_GROUP, 2);

		assertTrue(planner(index, inventory).plan(inventory, STONE_A, 7).isPresent(), "2 from B, 5 from C");
		assertEquals(3, inventory.count(STONE_B));
		assertEquals(0, inventory.count(STONE_C));
		assertEquals(0, inventory.budget(TestGraph.MODULE_GROUP));

		VirtualInventory tooMany = new VirtualInventory();
		tooMany.seed(STONE_B, 5);
		tooMany.seed(STONE_C, 5);
		tooMany.setBudget(TestGraph.MODULE_GROUP, 2);
		assertFalse(planner(index, tooMany).plan(tooMany, STONE_A, 8).isPresent(), "8 would take 3 from B");
		assertEquals(2, tooMany.budget(TestGraph.MODULE_GROUP), "and nothing is gone");
	}

	@Test
	@DisplayName("a group conversion charges the group owner, not a recipe module")
	void groupStepsAreCharged()
	{
		RecipeIndex index = new TestGraph(ITEMS).group(STONE_A, STONE_B, STONE_C).build();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(STONE_B, 5);

		List<Step> steps = planner(index, inventory)
				.plan(inventory, STONE_C, 5).orElseThrow();

		Int2LongOpenHashMap costs = BagCraftingContext.costByModule(index, steps);

		assertEquals(1, costs.size(), "only the group module is charged");
		assertEquals(5, costs.get(TestGraph.MODULE_GROUP), "one conversion per item converted");
	}

	private static RecipeIndex overlappingGroups()
	{
		return new TestGraph(ITEMS)
				.groupOwnedBy(TestGraph.MODULE_GROUP, STONE_A, STONE_B)
				.groupOwnedBy(TestGraph.MODULE_ALT, STONE_A, STONE_C)
				.build();
	}

	@Test
	@DisplayName("an item in two groups is reachable through either of them")
	void aSharedMemberIsReachableThroughEitherGroup()
	{
		RecipeIndex index = overlappingGroups();

		for (int source : new int[] { STONE_B, STONE_C })
		{
			AvailabilitySolver.Result result = AvailabilitySolver.solve(index, IntArrayList.of(source),
					allModulesEnabled(), maxDepth(8));
			assertTrue(result.isAvailable(STONE_A), "the shared member is available from " + source);

			VirtualInventory inventory = new VirtualInventory();
			inventory.seed(source, 3);
			assertTrue(planner(index, inventory)
					.plan(inventory, STONE_A, 3).isPresent(), "three of the shared member from " + source);
		}
	}

	@Test
	@DisplayName("switching one group's module off leaves the other group's route open")
	void disablingOneGroupLeavesTheOtherWorking()
	{
		RecipeIndex index = overlappingGroups();
		boolean[] enabled = allModulesEnabled();
		enabled[TestGraph.MODULE_GROUP] = false;

		VirtualInventory viaAlt = new VirtualInventory();
		viaAlt.seed(STONE_C, 1);
		assertTrue(planner(index, viaAlt, enabled).plan(viaAlt, STONE_A, 1).isPresent(),
				"the alt module's group still converts");

		VirtualInventory viaGroup = new VirtualInventory();
		viaGroup.seed(STONE_B, 1);
		assertFalse(planner(index, viaGroup, enabled).plan(viaGroup, STONE_A, 1).isPresent(),
				"the switched-off module's group must not");
	}

	@Test
	@DisplayName("a group step charges the module of the group it actually went through")
	void workFollowsTheGroupThatRan()
	{
		RecipeIndex index = overlappingGroups();

		VirtualInventory fromB = new VirtualInventory();
		fromB.seed(STONE_B, 1);
		Int2LongOpenHashMap viaGroup = BagCraftingContext.costByModule(index,
				planner(index, fromB).plan(fromB, STONE_A, 1).orElseThrow());
		assertEquals(1, viaGroup.get(TestGraph.MODULE_GROUP), "B to A is the group module's conversion");
		assertFalse(viaGroup.containsKey(TestGraph.MODULE_ALT), "the alt module did not run");

		VirtualInventory fromC = new VirtualInventory();
		fromC.seed(STONE_C, 1);
		Int2LongOpenHashMap viaAlt = BagCraftingContext.costByModule(index,
				planner(index, fromC).plan(fromC, STONE_A, 1).orElseThrow());
		assertEquals(1, viaAlt.get(TestGraph.MODULE_ALT), "C to A is the alt module's conversion");
		assertFalse(viaAlt.containsKey(TestGraph.MODULE_GROUP), "the group module did not run");
	}

	@Test
	@DisplayName("compaction treats groups that share an item as one family")
	void compactionFollowsSharedItems()
	{
		RecipeIndex index = overlappingGroups();

		BagCompactor compactor = new BagCompactor(index, allModulesEnabled());
		int family = compactor.familyOf(STONE_B);
		assertNotEquals(BagCompactor.NO_FAMILY, family, "B is in a group");
		assertEquals(family, compactor.familyOf(STONE_A), "B and A are in the same group");
		assertEquals(family, compactor.familyOf(STONE_C), "B turns into C by way of A");
		assertEquals(BagCompactor.NO_FAMILY, compactor.familyOf(LOG), "a log is in no group");

		boolean[] altOff = allModulesEnabled();
		altOff[TestGraph.MODULE_ALT] = false;
		compactor = new BagCompactor(index, altOff);
		assertEquals(compactor.familyOf(STONE_B), compactor.familyOf(STONE_A), "their module is still on");
		assertEquals(BagCompactor.NO_FAMILY, compactor.familyOf(STONE_C), "C's only module is off");
	}

	@Test
	@DisplayName("a spent time budget ends the search even with nodes to spare")
	void theTimeBudgetStopsThePlanner()
	{
		// Long enough that the clock gets checked.
		int length = 300;
		TestGraph chain = new TestGraph(length + 1);
		for (int item = 1; item <= length; item++)
			chain.recipe(item, 1, any(item - 1));
		RecipeIndex index = chain.build();

		VirtualInventory unlimited = new VirtualInventory();
		unlimited.seed(0, 1);
		assertTrue(new CraftingPlanner(index, reach(index, unlimited, allModulesEnabled(), maxDepth(length)),
				allModulesEnabled(), maxDepth(length), priorities(-1), 10_000, Long.MAX_VALUE)
				.plan(unlimited, length, 1).isPresent(), "the chain is solvable");

		VirtualInventory noTime = new VirtualInventory();
		noTime.seed(0, 1);
		assertFalse(new CraftingPlanner(index, reach(index, noTime, allModulesEnabled(), maxDepth(length)),
				allModulesEnabled(), maxDepth(length), priorities(-1), 10_000, 0L)
				.plan(noTime, length, 1).isPresent(), "with no time at all the planner has to give up");
		assertEquals(1, noTime.count(0), "and leave the inventory as it found it");
	}

	@Test
	@DisplayName("a creation tops up what the bag has, for as long as the budget lasts")
	void creationsArePaidFromTheBudget()
	{
		RecipeIndex index = new TestGraph(ITEMS).recipeCosting(3, MODULE_ALT, STONE_A, 1).build();
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(STONE_A, 2);
		inventory.setBudget(MODULE_ALT, 10);

		assertFalse(planner(index, inventory).plan(inventory, STONE_A, 6).isPresent(), "four more would cost 12");
		assertEquals(2, inventory.count(STONE_A), "a failed plan takes nothing");
		assertEquals(10, inventory.budget(MODULE_ALT), "and costs nothing");

		Optional<List<Step>> plan = planner(index, inventory).plan(inventory, STONE_A, 5);
		assertTrue(plan.isPresent(), "three more cost 9");
		assertEquals(0, inventory.count(STONE_A), "the bag's own go first");
		assertEquals(1, inventory.budget(MODULE_ALT));
		assertEquals(9, BagCraftingContext.costByModule(index, plan.get()).get(MODULE_ALT));

		boolean[] off = allModulesEnabled();
		off[MODULE_ALT] = false;
		assertFalse(planner(index, new VirtualInventory(), off).plan(new VirtualInventory(), STONE_A, 1).isPresent());
	}

	@Test
	@DisplayName("a creation is never an ingredient, and doesn't make anything reachable")
	void creationsAreNoIngredients()
	{
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(PLANKS, 4, any(LOG))
				.recipe(STICK, 4, any(PLANKS), any(PLANKS))
				.recipeCosting(1, MODULE_ALT, PLANKS, 1)
				.group(PLANKS, STONE_A)
				.build();

		assertFalse(reach(index, new VirtualInventory(), allModulesEnabled(), maxDepth(8)).isAvailable(PLANKS));

		VirtualInventory oneLog = new VirtualInventory();
		oneLog.seed(LOG, 1);
		assertFalse(planner(index, oneLog).plan(oneLog, STICK, 12).isPresent(), "that takes six planks");
		assertFalse(planner(index, oneLog).plan(oneLog, STONE_A, 5).isPresent(), "that takes five");
		assertTrue(planner(index, oneLog).plan(oneLog, PLANKS, 5).isPresent(), "planks themselves can be created");
	}

	private static CraftingPlanner planner(RecipeIndex index, VirtualInventory contents)
	{
		return planner(index, contents, allModulesEnabled());
	}

	private static CraftingPlanner planner(RecipeIndex index, VirtualInventory contents, boolean[] enabled)
	{
		return planner(index, contents, enabled, priorities(-1));
	}

	private static CraftingPlanner planner(RecipeIndex index, VirtualInventory contents, boolean[] enabled, int[] priorities)
	{
		return new CraftingPlanner(index, reach(index, contents, enabled, maxDepth(8)), enabled, maxDepth(8), priorities,
				10_000, Long.MAX_VALUE);
	}

	private static int moduleThatMadeFence(RecipeIndex index, int[] priorities)
	{
		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(LOG, 8);

		Optional<List<Step>> plan = planner(index, inventory, allModulesEnabled(), priorities)
				.plan(inventory, FENCE, 1);

		assertTrue(plan.isPresent(), "a log reaches a fence either way");
		Step last = plan.get().getLast();
		assertEquals(FENCE, last.outputItem(), "the final step is the one that made the fence");
		return index.conversion(last.conversionId()).moduleIndex();
	}
}

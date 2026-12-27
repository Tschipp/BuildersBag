// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;
import tschipp.buildersbag.crafting.planner.AvailabilitySolver;
import tschipp.buildersbag.crafting.planner.CraftingPlanner;
import tschipp.buildersbag.crafting.planner.CraftingPlanner.Step;
import tschipp.buildersbag.crafting.planner.VirtualInventory;
import tschipp.buildersbag.data.ModBagModules;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChiselSuccessorsGameTest
{
	private static final List<ResourceKey<BagModule>> GROUP_MODULES =
			List.of(ModBagModules.CHIPPED, ModBagModules.RECHISELED, ModBagModules.CHISEL_REBORN);

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void rechiseledGroupsAreExtracted(GameTestHelper helper)
	{
		int groups = groupsOwnedBy(index(helper), ModBagModules.RECHISELED).length;
		if (groups < 20)
			helper.fail("Rechiseled ships dozens of chiseling recipes; only " + groups + " groups came out");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void chiselRebornGroupsAreExtracted(GameTestHelper helper)
	{
		int groups = groupsOwnedBy(index(helper), ModBagModules.CHISEL_REBORN).length;
		if (groups < 5)
			helper.fail("Chisel Reborn defines many chisel groups; only " + groups + " came out");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSlabIsNeverGroupedWithItsBlock(GameTestHelper helper)
	{
		RecipeIndex index = index(helper);
		int andesite = RecipeIndex.itemId(Items.ANDESITE);
		int slab = RecipeIndex.itemId(Items.ANDESITE_SLAB);
		int rechiseled = index.moduleIndex(ModBagModules.RECHISELED);

		boolean inAGroup = false;
		for (int group : index.groupsOf(andesite))
		{
			if (index.groupModule(group) != rechiseled)
				continue;
			inAGroup = true;
			if (Arrays.stream(index.groupMembers(group)).anyMatch(member -> member == slab))
				helper.fail("andesite and its slab share Rechiseled group " + group);
		}

		if (!inAGroup)
			helper.fail("andesite should sit in a Rechiseled group");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRechiseledVariantIsMadeFromItsBase(GameTestHelper helper)
	{
		expectNoFailure(helper, conversionFailure(index(helper), ModBagModules.RECHISELED,
				RecipeIndex.itemId(Items.ANDESITE)));
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aChiselRebornVariantIsMadeFromAnother(GameTestHelper helper)
	{
		RecipeIndex index = index(helper);
		int[] groups = groupsOwnedBy(index, ModBagModules.CHISEL_REBORN);
		if (groups.length == 0)
			helper.fail("no Chisel Reborn groups to convert within");

		expectNoFailure(helper, conversionFailure(index, ModBagModules.CHISEL_REBORN, index.groupMembers(groups[0])[0]));
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSharedBlockConvertsThroughEachModOnItsOwn(GameTestHelper helper)
	{
		RecipeIndex index = index(helper);

		for (int item = 0; item < index.itemCount(); item++)
		{
			int candidate = item;
			List<ResourceKey<BagModule>> owners = GROUP_MODULES.stream()
					.filter(module -> hasGroupOf(index, candidate, module))
					.toList();
			if (owners.size() < 2)
				continue;

			for (ResourceKey<BagModule> module : owners)
			{
				String failure = conversionFailure(index, module, item);
				if (failure != null)
					helper.fail(failure);
			}

			helper.succeed();
			return;
		}

		helper.fail("expected some block to sit in groups of two of Chipped, Rechiseled and Chisel Reborn");
	}

	private static String conversionFailure(RecipeIndex index, ResourceKey<BagModule> module, int item)
	{
		int moduleIndex = index.moduleIndex(module);

		int target = -1;
		for (int group : index.groupsOf(item))
			if (target < 0 && index.groupModule(group) == moduleIndex)
				for (int member : index.groupMembers(group))
					if (member != item)
					{
						target = member;
						break;
					}

		if (target < 0)
			return name(item) + " has no " + module.location() + " group to convert within";

		boolean[] enabled = new boolean[index.moduleCount()];
		int[] maxDepth = new int[index.moduleCount()];
		Arrays.fill(maxDepth, 8);
		enabled[moduleIndex] = true;

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(item, 4);
		AvailabilitySolver.Result reach = AvailabilitySolver.solve(index, inventory.counts().keySet(), enabled, maxDepth);
		CraftingPlanner planner = new CraftingPlanner(index, reach, enabled, maxDepth, new int[index.moduleCount()], 20_000,
				Long.MAX_VALUE);
		Optional<List<Step>> plan = planner.plan(inventory, target, 4);

		if (plan.isEmpty())
			return "four " + name(item) + " should become four " + name(target) + " through " + module.location();
		if (index.groupModule(plan.get().getLast().groupId()) != moduleIndex)
			return "converting " + name(item) + " went through a group of a module other than " + module.location();
		return null;
	}

	private static void expectNoFailure(GameTestHelper helper, String failure)
	{
		if (failure != null)
			helper.fail(failure);
		helper.succeed();
	}

	private static boolean hasGroupOf(RecipeIndex index, int item, ResourceKey<BagModule> module)
	{
		int moduleIndex = index.moduleIndex(module);
		return Arrays.stream(index.groupsOf(item)).anyMatch(group -> index.groupModule(group) == moduleIndex);
	}

	private static int[] groupsOwnedBy(RecipeIndex index, ResourceKey<BagModule> module)
	{
		int moduleIndex = index.moduleIndex(module);
		return IntStream.range(0, index.groupCount())
				.filter(group -> index.groupModule(group) == moduleIndex)
				.toArray();
	}

	private static RecipeIndex index(GameTestHelper helper)
	{
		return RecipeIndexCache.get(helper.getLevel());
	}

	private static String name(int itemId)
	{
		return String.valueOf(BuiltInRegistries.ITEM.getKey(RecipeIndex.item(itemId)));
	}
}

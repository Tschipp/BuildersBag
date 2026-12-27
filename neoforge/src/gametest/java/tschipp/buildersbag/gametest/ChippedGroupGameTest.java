// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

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
import java.util.stream.IntStream;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.chippedGroup;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChippedGroupGameTest
{
	/** Chipped has 277 palettes, a lot fewer means reading them broke. */
	private static final int EXPECTED_GROUPS = 200;

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void groupsAreExtractedFromChippedRecipes(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());

		int chipped = index.moduleIndex(ModBagModules.CHIPPED);
		long chippedGroups = IntStream.range(0, index.groupCount())
				.filter(group -> index.groupModule(group) == chipped)
				.count();

		if (chippedGroups < EXPECTED_GROUPS)
			helper.fail("expected at least " + EXPECTED_GROUPS + " Chipped equivalence groups, got " + chippedGroups);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aVanillaBlockConvertsToItsChippedVariant(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int amethyst = RecipeIndex.itemId(Items.AMETHYST_BLOCK);

		int group = chippedGroup(index, amethyst);
		if (group == RecipeIndex.NO_GROUP)
			helper.fail("an amethyst block should sit in a Chipped palette");

		int variant = otherMember(index, group, amethyst);
		if (variant < 0)
			helper.fail("the amethyst palette has no second member");

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(amethyst, 4);

		Optional<List<Step>> plan = planner(index, inventory).plan(inventory, variant, 4);
		if (plan.isEmpty())
			helper.fail("four amethyst blocks should convert to four " + name(variant));
		if (plan.get().size() != 1 || !plan.get().getFirst().isGroupConversion())
			helper.fail("a palette conversion is one group step, not " + plan.get());
		if (inventory.count(amethyst) != 0)
			helper.fail("a group conversion is 1:1, so all four should have been spent");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void palettesDoNotBleedIntoEachOther(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int diamond = RecipeIndex.itemId(Items.DIAMOND_BLOCK);
		int netherite = RecipeIndex.itemId(Items.NETHERITE_BLOCK);

		if (index.groupsOf(diamond).length == 0)
			helper.fail("a diamond block should sit in a Chipped palette");
		for (int group : index.groupsOf(diamond))
			for (int other : index.groupsOf(netherite))
				if (group == other)
					helper.fail("diamond and netherite are separate palettes on one workbench, not one group");

		VirtualInventory inventory = new VirtualInventory();
		inventory.seed(diamond, 8);

		if (planner(index, inventory).plan(inventory, netherite, 1).isPresent())
			helper.fail("eight diamond blocks must not produce a netherite block");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag", timeoutTicks = 600)
	public static void theIndexBuildsQuicklyWithChipped(GameTestHelper helper)
	{
		RecipeIndexCache.invalidateServer();

		long start = System.nanoTime();
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		long millis = (System.nanoTime() - start) / 1_000_000;

		Constants.LOG.info("Rebuilt the index with Chipped in {} ms: {} conversions, {} groups", millis,
				index.conversionCount(), index.groupCount());

		if (millis > 2_000)
			helper.fail("index build took " + millis + " ms with Chipped installed");

		helper.succeed();
	}

	private static CraftingPlanner planner(RecipeIndex index, VirtualInventory contents)
	{
		boolean[] enabled = new boolean[index.moduleCount()];
		int[] maxDepth = new int[index.moduleCount()];
		for (int i = 0; i < index.moduleCount(); i++)
		{
			enabled[i] = true;
			maxDepth[i] = 8;
		}
		return new CraftingPlanner(index, AvailabilitySolver.solve(index, contents.counts().keySet(), enabled, maxDepth),
				enabled, maxDepth, new int[index.moduleCount()], 20_000, Long.MAX_VALUE);
	}

	private static int otherMember(RecipeIndex index, int group, int itemId)
	{
		for (int member : index.groupMembers(group))
			if (member != itemId)
				return member;
		return -1;
	}

	private static String name(int itemId)
	{
		Item item = RecipeIndex.item(itemId);
		return String.valueOf(BuiltInRegistries.ITEM.getKey(item));
	}
}

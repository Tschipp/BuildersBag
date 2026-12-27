// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.client.render.HeldBlockDisplay;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class HeldBlockGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagShowsItsSelectedBlock(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.STONE_BRICKS.builtInRegistryHolder());

		Item shown = HeldBlockDisplay.displayed(bag, helper.getLevel());
		if (shown != Items.STONE_BRICKS)
			helper.fail("a bag selecting stone bricks should show stone bricks, not " + shown);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagWithNothingToShowShowsItself(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.STONE, 5)));

		if (HeldBlockDisplay.displayed(bag, helper.getLevel()) != null)
			helper.fail("with no selection and Random off there is nothing to show");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void randomShowsWhatItWouldPlaceInsteadOfTheSelection(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.STONE, 5), new ItemStack(Items.OAK_PLANKS, 5)));
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.DIRT.builtInRegistryHolder());
		enable(bag, ModBagModules.RANDOM);

		Item shown = HeldBlockDisplay.displayed(bag, helper.getLevel());
		if (shown != Items.STONE && shown != Items.OAK_PLANKS)
			helper.fail("with Random on the bag should show stone or planks, not " + shown);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void randomWithNothingToPlaceFallsBackToTheSelection(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.STONE_BRICKS.builtInRegistryHolder());
		enable(bag, ModBagModules.RANDOM);

		Item shown = HeldBlockDisplay.displayed(bag, helper.getLevel());
		if (shown != Items.STONE_BRICKS)
			helper.fail("an empty bag has nothing for Random to show, so the selection should show, not " + shown);
		helper.succeed();
	}
}

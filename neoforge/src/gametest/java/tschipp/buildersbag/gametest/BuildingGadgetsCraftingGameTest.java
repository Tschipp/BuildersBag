// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.data.ModBagModules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static tschipp.buildersbag.gametest.BuildingGadgetsSupplyGameTest.gadgetUser;
import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BuildingGadgetsCraftingGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagCraftsWhatTheGadgetAsksFor(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = craftingBag(helper, new ItemStack(Items.OAK_LOG, 2));
		Player player = gadgetUser(helper, bag);

		if (!BuildingGadgetsTestSupport.placeOne(player, new ItemStack(Items.OAK_PLANKS)))
			helper.fail("a bag of logs should supply planks");
		expect(helper, bag, "after the planks", Items.OAK_LOG, 1, Items.OAK_PLANKS, 3);

		if (!BuildingGadgetsTestSupport.placeOne(player, new ItemStack(Items.OAK_STAIRS)))
			helper.fail("a bag of logs and planks should supply stairs");
		expect(helper, bag, "after the stairs", Items.OAK_LOG, 0, Items.OAK_PLANKS, 1, Items.OAK_STAIRS, 3);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theGadgetGetsExactlyWhatTheBagCanMake(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = craftingBag(helper, new ItemStack(Items.OAK_LOG, 2));
		Player player = gadgetUser(helper, bag);

		int placed = 0;
		while (placed < 20 && BuildingGadgetsTestSupport.placeOne(player, new ItemStack(Items.OAK_STAIRS)))
			placed++;

		if (placed != 4)
			helper.fail("two logs make four stairs, but the gadget placed " + placed);
		expect(helper, bag, "after the stairs ran out", Items.OAK_LOG, 0, Items.OAK_PLANKS, 2, Items.OAK_STAIRS, 0);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void leftoversWithoutRoomGoToThePlayer(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		// A full bag: crafting a plank would leave three planks with nowhere to go.
		List<ItemStack> contents = new ArrayList<>();
		for (ItemStack stack : Collections.nCopies(35, new ItemStack(Items.COBBLESTONE, 64)))
			contents.add(stack.copy());
		contents.add(new ItemStack(Items.OAK_LOG, 2));
		ItemStack bag = craftingBag(helper, contents.toArray(ItemStack[]::new));

		Player player = gadgetUser(helper, bag);
		if (!BuildingGadgetsTestSupport.placeOne(player, new ItemStack(Items.OAK_PLANKS)))
			helper.fail("the gadget should have got a plank");
		expect(helper, bag, "with one log used", Items.OAK_LOG, 1, Items.OAK_PLANKS, 0, Items.COBBLESTONE, 35 * 64);
		if (BuildingGadgetsSupplyGameTest.outsideTheBag(player, Items.OAK_PLANKS) != 3)
			helper.fail("the three planks left over should land in the inventory");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aHeldBlockIsToppedUpByCrafting(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = craftingBag(helper, new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_LOG));
		if (!BuildingGadgetsTestSupport.placeOne(gadgetUser(helper, bag), new ItemStack(Items.OAK_PLANKS, 2)))
			helper.fail("one plank and a log should cover two planks");
		expect(helper, bag, "after the two planks", Items.OAK_LOG, 0, Items.OAK_PLANKS, 3);
		helper.succeed();
	}

	private static ItemStack craftingBag(GameTestHelper helper, ItemStack... contents)
	{
		return enable(supplyingBag(helper, contents), ModBagModules.CRAFTING);
	}

	/** @param counts item, count, item, count... */
	private static void expect(GameTestHelper helper, ItemStack bag, String when, Object... counts)
	{
		for (int i = 0; i < counts.length; i += 2)
		{
			Item item = (Item) counts[i];
			int wanted = (Integer) counts[i + 1];
			if (total(bag, item) != wanted)
				helper.fail(when + ", the bag should hold " + wanted + " " + item + ", not " + total(bag, item)
						+ ": " + BagItem.getContents(bag));
		}
	}
}

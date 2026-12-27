// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;

import java.util.Collections;
import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.named;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BuildingGadgetsSupplyGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theGadgetTakesExactlyWhatTheBagHolds(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.STONE, 3));
		Player player = gadgetUser(helper, bag);

		int placed = placeUpTo(player, new ItemStack(Items.STONE), 10);
		if (placed != 3 || total(bag, Items.STONE) != 0)
			helper.fail("three stone should place three blocks and empty the bag, placed " + placed
					+ " with " + total(bag, Items.STONE) + " left");

		BagItem.setContents(bag, List.of(new ItemStack(Items.STONE, 3)));
		placed = placeUpTo(player, new ItemStack(Items.STONE, 2), 10);
		if (placed != 1 || total(bag, Items.STONE) != 1)
			helper.fail("three stone, two per block, should place once and leave one, placed " + placed
					+ " with " + total(bag, Items.STONE) + " left");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theGadgetCountsWhatTheBagHolds(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.STONE, 64), new ItemStack(Items.STONE, 20));
		Player player = gadgetUser(helper, bag);

		int counted = BuildingGadgetsTestSupport.count(player, new ItemStack(Items.STONE));
		if (counted != 84)
			helper.fail("the gadget should count the 84 stone in the bag, counted " + counted);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRefundGoesBackIntoTheBag(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.STONE, 5));
		Player player = gadgetUser(helper, bag);

		BuildingGadgetsTestSupport.refund(player, new ItemStack(Items.STONE));

		// The gadget throws away whatever an insert hands back, so a lost refund would show up here.
		if (total(bag, Items.STONE) != 6 || outsideTheBag(player, Items.STONE) != 0)
			helper.fail("the refunded stone should be back in the bag: bag " + total(bag, Items.STONE)
					+ ", inventory " + outsideTheBag(player, Items.STONE));

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRefundTheBagCannotTakeGoesToThePlayer(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, Collections.nCopies(36, new ItemStack(Items.STONE, 64)).stream()
				.map(ItemStack::copy).toArray(ItemStack[]::new));
		Player player = gadgetUser(helper, bag);
		BuildingGadgetsTestSupport.refund(player, new ItemStack(Items.STONE));
		if (total(bag, Items.STONE) != 36 * 64 || outsideTheBag(player, Items.STONE) != 1)
			helper.fail("a refund into a full bag should land in the inventory: bag " + total(bag, Items.STONE)
					+ ", inventory " + outsideTheBag(player, Items.STONE));

		ItemStack beds = supplyingBag(helper, new ItemStack(Items.WHITE_BED));
		Player sleeper = gadgetUser(helper, beds);
		BuildingGadgetsTestSupport.refund(sleeper, new ItemStack(Items.WHITE_BED));
		if (total(beds, Items.WHITE_BED) + outsideTheBag(sleeper, Items.WHITE_BED) != 2)
			helper.fail("a refunded bed got lost: bag " + total(beds, Items.WHITE_BED) + ", inventory "
					+ outsideTheBag(sleeper, Items.WHITE_BED));

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theGadgetLeavesBlocksWithDataAlone(GameTestHelper helper)
	{
		if (skipWithout(helper, BuildingGadgetsTestSupport.MOD_ID))
			return;

		// The gadget also reaches into shulker boxes, but the bag wouldn't save that, so the stone would never run out.
		ItemStack stone = new ItemStack(Items.STONE);
		ItemStack keepsake = named(new ItemStack(Items.STONE, 3));
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.STONE, 5))));
		ItemStack bag = supplyingBag(helper, keepsake.copy(), box.copy());
		Player player = gadgetUser(helper, bag);

		if (BuildingGadgetsTestSupport.count(player, stone) != 0 || placeUpTo(player, stone, 1) != 0)
			helper.fail("the gadget should find no stone to use");

		BuildingGadgetsTestSupport.refund(player, stone);
		int placed = placeUpTo(player, stone, 3);
		if (placed != 1)
			helper.fail("the gadget should get just the refunded stone, placed " + placed);

		List<ItemStack> contents = BagItem.getContents(bag);
		if (!ItemStack.matches(contents.get(0), keepsake) || !ItemStack.matches(contents.get(1), box))
			helper.fail("the renamed stone and the box should be as they were, the bag holds " + contents);

		helper.succeed();
	}

	private static int placeUpTo(Player player, ItemStack needed, int attempts)
	{
		int placed = 0;
		while (placed < attempts && BuildingGadgetsTestSupport.placeOne(player, needed))
			placed++;
		return placed;
	}

	static Player carrying(GameTestHelper helper, ItemStack bag)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, bag);
		return player;
	}

	static Player gadgetUser(GameTestHelper helper, ItemStack bag)
	{
		Player player = TestSupport.survivalPlayer(helper, ItemStack.EMPTY);
		player.getInventory().setItem(0, bag);
		return player;
	}

	static int outsideTheBag(Player player, Item item)
	{
		int count = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
		{
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(item))
				count += stack.getCount();
		}
		return count;
	}
}

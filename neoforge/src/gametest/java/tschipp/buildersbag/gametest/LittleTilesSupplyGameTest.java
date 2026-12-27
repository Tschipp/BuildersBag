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
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static tschipp.buildersbag.gametest.BuildingGadgetsSupplyGameTest.carrying;
import static tschipp.buildersbag.gametest.BuildingGadgetsSupplyGameTest.outsideTheBag;
import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class LittleTilesSupplyGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagPaysWithWholeBlocks(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		ItemStack bag = payingBag(helper, new ItemStack(Items.STONE, 3));
		Player player = carrying(helper, bag);

		if (!LittleTilesTestSupport.pay(player, Blocks.STONE, 2))
			helper.fail("three stone should pay for two blocks' worth of tiles");
		expectInBag(helper, bag, Items.STONE, 1);

		if (LittleTilesTestSupport.pay(player, Blocks.STONE, 2))
			helper.fail("one stone should not pay for two blocks' worth of tiles");
		expectInBag(helper, bag, Items.STONE, 1);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theRestOfABlockIsUsedUpBeforeTheNext(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		ItemStack bag = payingBag(helper, new ItemStack(Items.STONE, 2));
		Player player = carrying(helper, bag);

		for (double left = 0.75; left >= 0; left -= 0.25)
		{
			if (!LittleTilesTestSupport.pay(player, Blocks.STONE, 0.25))
				helper.fail("a quarter of a block should have been paid, with " + left + " left after it");
			expectInBag(helper, bag, Items.STONE, 1);
			if (LittleTilesTestSupport.looseLeftovers(player) != left)
				helper.fail("the player should have " + left + " of the block, found "
						+ LittleTilesTestSupport.looseLeftovers(player));
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theRestOfABlockGoesIntoTheLittleTilesBag(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		ItemStack bag = payingBag(helper, new ItemStack(Items.STONE, 2));
		ItemStack littleTilesBag = LittleTilesTestSupport.littleTilesBag();
		Player player = carrying(helper, bag);
		player.getInventory().setItem(1, littleTilesBag);

		if (!LittleTilesTestSupport.pay(player, Blocks.STONE, 0.25))
			helper.fail("a stone should pay for a quarter of a block");
		expectInBag(helper, bag, Items.STONE, 1);
		if (LittleTilesTestSupport.volumeIn(littleTilesBag) != 0.75 || LittleTilesTestSupport.looseLeftovers(player) != 0)
			helper.fail("three quarters should be in the LittleTiles bag, found "
					+ LittleTilesTestSupport.volumeIn(littleTilesBag) + " there and "
					+ LittleTilesTestSupport.looseLeftovers(player) + " loose");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagCraftsWhatTheTilesAreMadeOf(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		List<ItemStack> contents = new ArrayList<>(Collections.nCopies(35, new ItemStack(Items.COBBLESTONE, 64)));
		contents.add(new ItemStack(Items.OAK_LOG, 2));
		ItemStack bag = enable(payingBag(helper, contents.toArray(ItemStack[]::new)), ModBagModules.CRAFTING);
		Player player = carrying(helper, bag);

		if (!LittleTilesTestSupport.pay(player, Blocks.OAK_PLANKS, 1))
			helper.fail("a log should pay for a block's worth of planks");
		expectInBag(helper, bag, Items.OAK_LOG, 1);
		if (total(bag, Items.OAK_PLANKS) + outsideTheBag(player, Items.OAK_PLANKS) != 3)
			helper.fail("three planks should be left, found " + total(bag, Items.OAK_PLANKS) + " in the bag and "
					+ outsideTheBag(player, Items.OAK_PLANKS) + " outside");

		List<Item> offered = LittleTilesTestSupport.offered(player, bag);
		if (!offered.containsAll(List.of(Items.COBBLESTONE, Items.OAK_LOG, Items.OAK_PLANKS))
				|| offered.contains(Items.OAK_SLAB))
			helper.fail("LittleTiles' screens should offer the full blocks the bag has or can craft, got " + offered);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInAnotherContainerPaysNothing(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER,
				ItemContainerContents.fromItems(List.of(payingBag(helper, new ItemStack(Items.STONE)))));

		if (LittleTilesTestSupport.pay(carrying(helper, box), Blocks.STONE, 1))
			helper.fail("the bag in the box should not have paid");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void supplierAloneDoesNotPayForTiles(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.STONE));
		Player player = carrying(helper, bag);

		boolean paid = LittleTilesTestSupport.pay(player, Blocks.STONE, 1);
		if (paid || total(bag, Items.STONE) != 1)
			helper.fail("only the LittleTiles module may pay for tiles: paid " + paid + ", the bag holds "
					+ total(bag, Items.STONE) + " stone");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRefundedBlockIsNotLostInTheBag(GameTestHelper helper)
	{
		if (skipWithout(helper, LittleTilesTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.STONE));
		Player player = carrying(helper, bag);

		LittleTilesTestSupport.refund(player, Blocks.STONE, 1);
		int left = total(bag, Items.STONE) + outsideTheBag(player, Items.STONE);
		if (left != 2)
			helper.fail("one stone in the bag and one given back should be two, found " + left);

		helper.succeed();
	}

	private static ItemStack payingBag(GameTestHelper helper, ItemStack... contents)
	{
		return enable(bagOf(helper, ModBagTypes.TIER_FIVE, contents), ModBagModules.LITTLE_TILES);
	}
}

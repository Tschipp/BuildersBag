// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.WornBags;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import static tschipp.buildersbag.gametest.TestSupport.DIAMONDS;
import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.diamondsInBox;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.filledBox;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.survivalPlayer;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class LinearLineGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagOfLogsPaysForALineOfPlanks(GameTestHelper helper)
	{
		if (skipWithout(helper, LinearTestSupport.MOD_ID))
			return;

		ItemStack bag = enable(supplyingBag(helper,
				new ItemStack(Items.OAK_LOG)), ModBagModules.CRAFTING);
		ServerPlayer player = survivalPlayer(helper, new ItemStack(Items.OAK_PLANKS));
		player.getInventory().setItem(9, bag);

		int placed;
		try (var ignored = swapWornBags(WornBags.NONE))
		{
			placed = LinearTestSupport.drawLine(helper, player, 0, 2);
		}

		if (placed != 3)
			helper.fail("a plank in hand and a log in the bag should make a line of three, placed " + placed);
		for (int x = 0; x <= 2; x++)
			helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(x, 1, 1));
		if (total(bag, Items.OAK_LOG) != 0 || total(bag, Items.OAK_PLANKS) != 1)
			helper.fail("the bag should hold no log and one plank, holds " + BagItem.getContents(bag));
		if (!player.getMainHandItem().is(Items.OAK_PLANKS) || player.getMainHandItem().getCount() != 1)
			helper.fail("the plank in hand should still be there, holds " + player.getMainHandItem());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInHandDrawsItsSelectedBlock(GameTestHelper helper)
	{
		if (skipWithout(helper, LinearTestSupport.MOD_ID))
			return;

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.STONE, 2));
		Holder<Item> stone = Items.STONE.builtInRegistryHolder();
		bag.set(ModContent.SELECTED_BLOCK.get(), stone);
		ServerPlayer player = survivalPlayer(helper, bag);

		int placed = LinearTestSupport.drawLine(helper, player, 0, 2);

		if (placed != 2 || total(bag, Items.STONE) != 0)
			helper.fail("two stone in the bag should draw two blocks of a line of three, placed " + placed
					+ " with " + total(bag, Items.STONE) + " left");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInHandDoesNotDrawPowderSnow(GameTestHelper helper)
	{
		if (skipWithout(helper, LinearTestSupport.MOD_ID))
			return;

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.POWDER_SNOW_BUCKET));
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.POWDER_SNOW_BUCKET.builtInRegistryHolder());
		ServerPlayer player = survivalPlayer(helper, bag);

		int placed = LinearTestSupport.drawLine(helper, player, 0, 2);

		if (placed != 0 || player.getMainHandItem() != bag || total(bag, Items.POWDER_SNOW_BUCKET) != 1)
			helper.fail("the bag should stay in hand with its powder snow, placed " + placed + " and the player holds "
					+ player.getMainHandItem());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRandomBagInHandPicksPerPosition(GameTestHelper helper)
	{
		if (skipWithout(helper, LinearTestSupport.MOD_ID))
			return;

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.COBBLESTONE, 2),
				new ItemStack(Items.STONE, 2));
		enable(bag, ModBagModules.RANDOM);
		ServerPlayer player = survivalPlayer(helper, bag);

		int placed = LinearTestSupport.drawLine(helper, player, 0, 2);

		if (placed != 3)
			helper.fail("four blocks in a Random bag should draw a line of three, placed " + placed);
		for (int x = 0; x <= 2; x++)
		{
			var state = helper.getBlockState(new BlockPos(x, 1, 1));
			if (!state.is(Blocks.COBBLESTONE) && !state.is(Blocks.STONE))
				helper.fail("a Random bag only places what it holds, found " + state + " at x=" + x);
		}
		if (total(bag, Items.COBBLESTONE) + total(bag, Items.STONE) != 1)
			helper.fail("three of the four blocks should have left the bag, holds " + BagItem.getContents(bag));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInHandDrawsAFilledShulkerBox(GameTestHelper helper)
	{
		if (skipWithout(helper, LinearTestSupport.MOD_ID))
			return;

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, filledBox(), new ItemStack(Items.SHULKER_BOX));
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.SHULKER_BOX.builtInRegistryHolder());
		ServerPlayer player = survivalPlayer(helper, bag);

		int placed = LinearTestSupport.drawLine(helper, player, 0, 2);

		if (placed != 2 || total(bag, Items.SHULKER_BOX) != 0)
			helper.fail("both boxes should be placed, placed " + placed + " and the bag holds " + BagItem.getContents(bag));
		int diamonds = diamondsInBox(helper, new BlockPos(0, 1, 1)) + diamondsInBox(helper, new BlockPos(1, 1, 1));
		if (diamonds != DIAMONDS)
			helper.fail("the diamonds should be in one of the boxes, found " + diamonds);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagDoesNotPayForAFilledShulkerBoxWithAnEmptyOne(GameTestHelper helper)
	{
		if (skipWithout(helper, LinearTestSupport.MOD_ID))
			return;

		// Linear places copies of what's in the hand, contents and all.
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.SHULKER_BOX));
		ServerPlayer player = survivalPlayer(helper, filledBox());
		player.getInventory().setItem(9, bag);

		int placed;
		try (var ignored = swapWornBags(WornBags.NONE))
		{
			placed = LinearTestSupport.drawLine(helper, player, 0, 2);
		}

		if (placed != 1 || total(bag, Items.SHULKER_BOX) != 1)
			helper.fail("only the box in hand should be placed, placed " + placed + " with " + total(bag, Items.SHULKER_BOX)
					+ " left in the bag");
		helper.succeed();
	}
}

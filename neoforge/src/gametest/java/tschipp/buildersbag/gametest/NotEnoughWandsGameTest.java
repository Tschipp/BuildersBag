// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.WornBags;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.stream.IntStream;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.survivalPlayer;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class NotEnoughWandsGameTest
{
	private static final int ROW = 3;

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagOfLogsPaysForTheBuildingWand(GameTestHelper helper)
	{
		if (skipWithout(helper, NotEnoughWandsTestSupport.MOD_ID))
			return;

		ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG)), ModBagModules.CRAFTING);
		use(helper, builder(helper, NotEnoughWandsTestSupport.buildingWand(), bag), Blocks.OAK_PLANKS);

		expectRow(helper, Blocks.OAK_PLANKS, 2, 3);
		expectInBag(helper, bag, Items.OAK_LOG, 0);
		expectInBag(helper, bag, Items.OAK_PLANKS, 1);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theInventoryPaysForTheWandFirst(GameTestHelper helper)
	{
		if (skipWithout(helper, NotEnoughWandsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 5));
		ServerPlayer player = builder(helper, NotEnoughWandsTestSupport.buildingWand(), bag);
		player.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS));
		use(helper, player, Blocks.OAK_PLANKS);

		expectRow(helper, Blocks.OAK_PLANKS, 2, 3);
		expectInBag(helper, bag, Items.OAK_PLANKS, 3);
		if (player.getInventory().countItem(Items.OAK_PLANKS) != 0)
			helper.fail("the plank in the inventory should be used first");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagWithoutSupplierDoesNotPayForWands(GameTestHelper helper)
	{
		if (skipWithout(helper, NotEnoughWandsTestSupport.MOD_ID))
			return;

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.OAK_PLANKS, 5));
		use(helper, builder(helper, NotEnoughWandsTestSupport.buildingWand(), bag), Blocks.OAK_PLANKS);

		expectRow(helper, Blocks.OAK_PLANKS, 2, 0);
		expectInBag(helper, bag, Items.OAK_PLANKS, 5);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aCreativeWandTakesNothing(GameTestHelper helper)
	{
		if (skipWithout(helper, NotEnoughWandsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 5));
		ServerPlayer player = builder(helper, NotEnoughWandsTestSupport.buildingWand(), bag);
		player.setGameMode(GameType.CREATIVE);
		use(helper, player, Blocks.OAK_PLANKS);

		expectRow(helper, Blocks.OAK_PLANKS, 2, 3);
		expectInBag(helper, bag, Items.OAK_PLANKS, 5);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theSwappingWandSwapsWhatTheBagHas(GameTestHelper helper)
	{
		if (skipWithout(helper, NotEnoughWandsTestSupport.MOD_ID))
			return;

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 2));
		ServerPlayer player = builder(helper,
				NotEnoughWandsTestSupport.swappingWand(helper, Blocks.OAK_PLANKS.defaultBlockState()), bag);
		use(helper, player, Blocks.COBBLESTONE);

		expectRow(helper, Blocks.OAK_PLANKS, 1, 2);
		expectRow(helper, Blocks.COBBLESTONE, 1, 1);
		expectInBag(helper, bag, Items.OAK_PLANKS, 0);
		if (player.getInventory().countItem(Items.COBBLESTONE) != 2)
			helper.fail("the player should get the two swapped blocks");
		helper.succeed();
	}

	private static ServerPlayer builder(GameTestHelper helper, ItemStack wand, ItemStack bag)
	{
		ServerPlayer player = survivalPlayer(helper, wand);
		player.getInventory().setItem(9, bag);
		return player;
	}

	private static void use(GameTestHelper helper, ServerPlayer player, Block row)
	{
		for (int x = 0; x < ROW; x++)
			helper.setBlock(new BlockPos(x, 1, 1), row);

		try (var ignored = swapWornBags(WornBags.NONE))
		{
			NotEnoughWandsTestSupport.use(helper, player, new BlockPos(1, 1, 1));
		}
	}

	private static void expectRow(GameTestHelper helper, Block block, int height, int expected)
	{
		long found = IntStream.range(0, ROW)
				.filter(x -> helper.getBlockState(new BlockPos(x, height, 1)).is(block)).count();
		if (found != expected)
			helper.fail("expected " + expected + " " + block + " at height " + height + ", found " + found);
	}
}

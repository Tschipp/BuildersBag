// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.SuppliedBlocks;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.WornBags;
import tschipp.buildersbag.crafting.PreviewCounts;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.Collections;
import java.util.function.Consumer;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expect;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.filledBox;
import static tschipp.buildersbag.gametest.TestSupport.holdsFilledBox;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.survivalPlayer;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;
import static tschipp.buildersbag.gametest.TestSupport.worn;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class SuppliedBlocksGameTest
{
	private static final ItemStack PLANKS = new ItemStack(Items.OAK_PLANKS);

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void allBagsSupplyTogether(GameTestHelper helper)
	{
		ItemStack logs = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG, 2)), ModBagModules.CRAFTING);
		ItemStack planks = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 5));

		with(helper, WornBags.NONE, player ->
		{
			expect(helper, "available", 13, SuppliedBlocks.available(player, PLANKS, 100));
			expect(helper, "available, asked for 10", 10, SuppliedBlocks.available(player, PLANKS, 10));
			expect(helper, "taken", 10, SuppliedBlocks.take(player, PLANKS, 10));
			expectInBag(helper, logs, Items.OAK_LOG, 0);
			expectInBag(helper, planks, Items.OAK_PLANKS, 3);

			expect(helper, "taken of the last three", 3, SuppliedBlocks.take(player, PLANKS, 64));
			expect(helper, "taken from empty bags", 0, SuppliedBlocks.take(player, PLANKS, 1));
			expect(helper, "in the inventory", 0, player.getInventory().countItem(Items.OAK_PLANKS));
		}, logs, planks);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aWornBagSuppliesToo(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 5));
		with(helper, worn(bag), player ->
		{
			expect(helper, "taken", 2, SuppliedBlocks.take(player, PLANKS, 2));
			expectInBag(helper, bag, Items.OAK_PLANKS, 3);
		});
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyBagsWithSupplierOnSupply(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.OAK_PLANKS, 5));
		with(helper, WornBags.NONE, player ->
		{
			expect(helper, "available", 0, SuppliedBlocks.available(player, PLANKS, 5));
			expect(helper, "taken", 0, SuppliedBlocks.take(player, PLANKS, 5));

			SuppliedBlocks.giveBack(player, new ItemStack(Items.OAK_PLANKS, 2));
			expectInBag(helper, bag, Items.OAK_PLANKS, 5);
			expect(helper, "in the inventory", 2, player.getInventory().countItem(Items.OAK_PLANKS));
		}, bag);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatWasNotNeededGoesBack(GameTestHelper helper)
	{
		ItemStack full = fullBag(helper, 0);
		ItemStack nearlyFull = fullBag(helper, 1);

		with(helper, WornBags.NONE, player ->
		{
			SuppliedBlocks.giveBack(player, new ItemStack(Items.OAK_PLANKS, 150));
			expectInBag(helper, full, Items.OAK_PLANKS, 0);
			expectInBag(helper, nearlyFull, Items.OAK_PLANKS, 64);
			expect(helper, "in the inventory", 86, player.getInventory().countItem(Items.OAK_PLANKS));

			SuppliedBlocks.giveBack(player, new ItemStack(Items.DIAMOND, 3));
			expect(helper, "diamonds in the inventory", 3, player.getInventory().countItem(Items.DIAMOND));
		}, full, nearlyFull);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBlockWithDataOnlyMatchesItself(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, filledBox());
		with(helper, WornBags.NONE, player ->
		{
			ItemStack emptyBox = new ItemStack(Items.SHULKER_BOX);
			expect(helper, "empty boxes available", 0, SuppliedBlocks.available(player, emptyBox, 1));
			expect(helper, "empty boxes taken", 0, SuppliedBlocks.take(player, emptyBox, 1));
			if (!holdsFilledBox(bag))
				helper.fail("the filled box should still be in the bag");

			expect(helper, "filled boxes available", 1, SuppliedBlocks.available(player, filledBox(), 5));
			expect(helper, "filled boxes taken", 1, SuppliedBlocks.take(player, filledBox(), 5));
			expectInBag(helper, bag, Items.SHULKER_BOX, 0);

			expect(helper, "diamonds taken", 0, SuppliedBlocks.take(player, new ItemStack(Items.DIAMOND), 1));
			expect(helper, "nothing taken", 0, SuppliedBlocks.take(player, ItemStack.EMPTY, 1));
		}, bag);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void previewsCountTheSame(GameTestHelper helper)
	{
		ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG, 20), new ItemStack(Items.OAK_PLANKS, 5),
				filledBox()), ModBagModules.CRAFTING);
		int budget = Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs;
		Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs = 10_000;
		PreviewCounts counts = PreviewCounts.SUPPLIED;
		counts.clear();

		try
		{
			expect(helper, "planks", 85, counts.available(bag, helper.getLevel(), PLANKS, 1000));
			expect(helper, "planks, asked for 10", 10, counts.available(bag, helper.getLevel(), PLANKS, 10));
			expect(helper, "filled boxes", 1, counts.available(bag, helper.getLevel(), filledBox(), 1000));
			expect(helper, "empty boxes", 0,
					counts.available(bag, helper.getLevel(), new ItemStack(Items.SHULKER_BOX), 1000));

			with(helper, WornBags.NONE, player -> SuppliedBlocks.take(player, PLANKS, 5), bag);
			expect(helper, "planks after taking five", 80, counts.available(bag, helper.getLevel(), PLANKS, 1000));

			ItemStack off = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.OAK_PLANKS, 5));
			expect(helper, "planks with Supplier off", 0, counts.available(off, helper.getLevel(), PLANKS, 1000));
			expect(helper, "planks of the bag itself", 5,
					PreviewCounts.OWN.available(off, helper.getLevel(), PLANKS, 1000));
		}
		finally
		{
			Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs = budget;
			counts.clear();
		}
		helper.succeed();
	}

	private static ItemStack fullBag(GameTestHelper helper, int emptySlots)
	{
		int slots = BagItem.getContents(bagOf(helper, ModBagTypes.TIER_FIVE)).size();
		return supplyingBag(helper, Collections.nCopies(slots - emptySlots, new ItemStack(Items.COBBLESTONE, 64))
				.toArray(ItemStack[]::new));
	}

	private static void with(GameTestHelper helper, WornBags worn, Consumer<ServerPlayer> test, ItemStack... bags)
	{
		ServerPlayer player = survivalPlayer(helper, ItemStack.EMPTY);
		for (int i = 0; i < bags.length; i++)
			player.getInventory().setItem(9 + i, bags[i]);

		try (var ignored = swapWornBags(worn))
		{
			test.accept(player);
		}
	}
}

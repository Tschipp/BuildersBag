// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.WornBags;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;
import tschipp.buildersbag.crafting.PreviewCounts;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.stream.IntStream;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expect;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.filledBox;
import static tschipp.buildersbag.gametest.TestSupport.isMissing;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.survivalPlayer;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class EffortlessBuildingGameTest
{
	private static final int SIZE = 3;
	private static final int FLOOR = SIZE * SIZE;

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bagsPayForWhatTheInventoryLacks(GameTestHelper helper)
	{
		ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG, 3)), ModBagModules.CRAFTING);
		with(helper, new ItemStack(Items.OAK_PLANKS), bag, player ->
		{
			player.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS, 2));
			buildFloor(helper, player);

			expect(helper, "planks placed", FLOOR, placed(helper, Blocks.OAK_PLANKS));
			expect(helper, "planks left in slot 10", 0, player.getInventory().getItem(10).getCount());
			// Two logs for the six planks missing, and one of the two left over keeps the hand filled.
			expect(helper, "planks in hand", 1, countInHand(player, Items.OAK_PLANKS));
			expectInBag(helper, bag, Items.OAK_LOG, 1);
			expectInBag(helper, bag, Items.OAK_PLANKS, 1);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bagsOnlyCraftWhatIsPlaced(GameTestHelper helper)
	{
		ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG, 3)), ModBagModules.CRAFTING);
		with(helper, new ItemStack(Items.OAK_PLANKS), bag, player ->
		{
			for (int x = 0; x < SIZE; x++)
				for (int z = 1; z < SIZE; z++)
					helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			buildFloor(helper, player);

			expect(helper, "planks placed", 3, placed(helper, Blocks.OAK_PLANKS));
			expectInBag(helper, bag, Items.OAK_LOG, 2);
			expectInBag(helper, bag, Items.OAK_PLANKS, 1);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bagsThatRunOutPayForSomeOfIt(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 4));
		with(helper, new ItemStack(Items.OAK_PLANKS), bag, player ->
		{
			buildFloor(helper, player);
			expect(helper, "planks placed", 5, placed(helper, Blocks.OAK_PLANKS));
			expectInBag(helper, bag, Items.OAK_PLANKS, 0);
			if (!player.getMainHandItem().isEmpty())
				helper.fail("there's nothing left to fill the hand with");
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagWithoutSupplierDoesNotPay(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.OAK_PLANKS, 20));
		with(helper, new ItemStack(Items.OAK_PLANKS), bag, player ->
		{
			buildFloor(helper, player);
			expect(helper, "planks placed", 1, placed(helper, Blocks.OAK_PLANKS));
			expectInBag(helper, bag, Items.OAK_PLANKS, 20);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void creativeBuildsTakeNothing(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 20));
		with(helper, new ItemStack(Items.OAK_PLANKS), bag, player ->
		{
			player.setGameMode(GameType.CREATIVE);
			buildFloor(helper, player);
			expect(helper, "planks placed", FLOOR, placed(helper, Blocks.OAK_PLANKS));
			expectInBag(helper, bag, Items.OAK_PLANKS, 20);
		});
	}

	/** The mod would copy the contents otherwise. */
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aFilledBoxInHandGetsNoHelp(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.SHULKER_BOX));
		with(helper, filledBox(), bag, player ->
		{
			buildFloor(helper, player);
			expect(helper, "boxes placed", 1, placed(helper, Blocks.SHULKER_BOX));
			expectInBag(helper, bag, Items.SHULKER_BOX, 1);
			if (!player.getMainHandItem().isEmpty())
				helper.fail("an empty box shouldn't replace the filled one");
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void oneLogIsNotSpentOnTwoKinds(GameTestHelper helper)
	{
		ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG)), ModBagModules.CRAFTING);
		with(helper, ItemStack.EMPTY, bag, player ->
		{
			player.setItemInHand(InteractionHand.MAIN_HAND,
					EffortlessBuildingTestSupport.randomizerTool(Items.OAK_PLANKS, Items.OAK_SLAB));
			buildFloor(helper, player);

			int planks = placed(helper, Blocks.OAK_PLANKS);
			int slabs = placed(helper, Blocks.OAK_SLAB);
			if (planks + slabs == 0)
				helper.fail("the bag should pay for the Randomizer Tool too");
			expect(helper, "worth of everything in slabs", 8, 2 * planks + slabs + 2 * total(bag, Items.OAK_PLANKS)
					+ total(bag, Items.OAK_SLAB) + 8 * total(bag, Items.OAK_LOG));
			expect(helper, "in the inventory", 0, player.getInventory().countItem(Items.OAK_PLANKS)
					+ player.getInventory().countItem(Items.OAK_SLAB));
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bagsGetBackWhatWasNotUsed(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 10), new ItemStack(Items.STONE, 10));
		with(helper, ItemStack.EMPTY, bag, player ->
		{
			player.setItemInHand(InteractionHand.MAIN_HAND,
					EffortlessBuildingTestSupport.randomizerTool(Items.OAK_PLANKS, Items.STONE));
			EffortlessBuildingCompat.startBuild(player);
			expect(helper, "planks supplied", 10, EffortlessBuildingTestSupport.supply(player, Items.OAK_PLANKS, 12));
			expect(helper, "stone supplied", 5, EffortlessBuildingTestSupport.supply(player, Items.STONE, 5));
			expectInBag(helper, bag, Items.OAK_PLANKS, 0);
			EffortlessBuildingTestSupport.use(player, Items.OAK_PLANKS, 7);
			EffortlessBuildingCompat.finishBuild(player);

			expectInBag(helper, bag, Items.OAK_PLANKS, 3);
			expectInBag(helper, bag, Items.STONE, 10);

			expect(helper, "supplied outside of a build", 0,
					EffortlessBuildingTestSupport.supply(player, Items.STONE, 5));
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void undoAndRedoArePaidByBags(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 2));
		with(helper, ItemStack.EMPTY, bag, player ->
		{
			BlockPos broken = new BlockPos(1, 1, 1);
			EffortlessBuildingTestSupport.recordBroken(helper, player, broken, Blocks.OAK_PLANKS);
			EffortlessBuildingTestSupport.undo(player);
			helper.assertBlockPresent(Blocks.OAK_PLANKS, broken);
			expectInBag(helper, bag, Items.OAK_PLANKS, 1);

			helper.setBlock(broken, Blocks.AIR);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_PLANKS));
			buildFloor(helper, player);
			expect(helper, "planks placed", 2, placed(helper, Blocks.OAK_PLANKS));
			EffortlessBuildingTestSupport.undo(player);
			expect(helper, "planks after undoing", 0, placed(helper, Blocks.OAK_PLANKS));
			expect(helper, "planks in the inventory", 2, player.getInventory().countItem(Items.OAK_PLANKS));

			player.getInventory().removeItem(
					player.getInventory().findSlotMatchingItem(new ItemStack(Items.OAK_PLANKS)), 1);
			BagItem.setContents(bag, List.of(new ItemStack(Items.OAK_PLANKS, 5)));
			EffortlessBuildingTestSupport.redo(player);
			expect(helper, "planks after redoing", 2, placed(helper, Blocks.OAK_PLANKS));
			expect(helper, "planks in the inventory", 0, player.getInventory().countItem(Items.OAK_PLANKS));
			expectInBag(helper, bag, Items.OAK_PLANKS, 4);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theHeldBagBuildsItsSelectedBlock(GameTestHelper helper)
	{
		ItemStack held = select(enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.OAK_LOG, 2)),
				ModBagModules.CRAFTING), Items.OAK_PLANKS);
		ItemStack other = supplyingBag(helper, new ItemStack(Items.OAK_PLANKS, 20));
		with(helper, held, other, player ->
		{
			player.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS, 20));
			buildFloor(helper, player);

			expect(helper, "planks placed", 8, placed(helper, Blocks.OAK_PLANKS));
			expectInBag(helper, held, Items.OAK_LOG, 0);
			expectInBag(helper, held, Items.OAK_PLANKS, 0);
			expectInBag(helper, other, Items.OAK_PLANKS, 20);
			expect(helper, "planks in the inventory", 20, player.getInventory().countItem(Items.OAK_PLANKS));
			if (player.getMainHandItem() != held)
				helper.fail("the bag should stay in hand");
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theHeldBagBuildsForFreeInCreative(GameTestHelper helper)
	{
		ItemStack held = select(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.STONE, 2)), Items.STONE);
		with(helper, held, ItemStack.EMPTY, player ->
		{
			player.setGameMode(GameType.CREATIVE);
			buildFloor(helper, player);
			expect(helper, "stone placed", FLOOR, placed(helper, Blocks.STONE));
			expectInBag(helper, held, Items.STONE, 2);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theHeldBagMixesItsPalette(GameTestHelper helper)
	{
		ItemStack held = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.STONE, 20),
				new ItemStack(Items.OAK_PLANKS, 20), new ItemStack(Items.DIRT, 20)), ModBagModules.PALETTE);
		BagPalette.modify(held, new ItemStack(Items.STONE).getItemHolder(), true);
		BagPalette.modify(held, new ItemStack(Items.OAK_PLANKS).getItemHolder(), true);
		with(helper, held, ItemStack.EMPTY, player ->
		{
			buildFloor(helper, player);

			int stone = placed(helper, Blocks.STONE);
			int planks = placed(helper, Blocks.OAK_PLANKS);
			expect(helper, "placed", FLOOR, stone + planks);
			expectInBag(helper, held, Items.STONE, 20 - stone);
			expectInBag(helper, held, Items.OAK_PLANKS, 20 - planks);
			expectInBag(helper, held, Items.DIRT, 20);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theHeldBagWithRandomNeverOverspends(GameTestHelper helper)
	{
		ItemStack held = enable(enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.STONE, 3),
				new ItemStack(Items.DIRT, 3), new ItemStack(Items.OAK_DOOR, 16), new ItemStack(Items.POWDER_SNOW_BUCKET),
				filledBox()), ModBagModules.RANDOM), ModBagModules.SUPPLIER);
		with(helper, held, ItemStack.EMPTY, player ->
		{
			List<Item> blocks = EffortlessBuildingCompat.heldBlocks(player);
			if (blocks.size() != 2 || !blocks.contains(Items.STONE) || !blocks.contains(Items.DIRT))
				helper.fail("expected to build with stone and dirt, not " + blocks);
			buildFloor(helper, player);

			int stone = placed(helper, Blocks.STONE);
			int dirt = placed(helper, Blocks.DIRT);
			if (stone != 3 && dirt != 3)
				helper.fail("one of them should have run out, placed " + stone + " stone and " + dirt + " dirt");
			expectInBag(helper, held, Items.STONE, 3 - stone);
			expectInBag(helper, held, Items.DIRT, 3 - dirt);
			expectInBag(helper, held, Items.OAK_DOOR, 16);
			expectInBag(helper, held, Items.SHULKER_BOX, 1);
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void clicksBuildOnlyWithSomethingToBuild(GameTestHelper helper)
	{
		ItemStack held = select(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.STONE, 5), filledBox()),
				Items.STONE);
		with(helper, held, ItemStack.EMPTY, player ->
		{
			expectBuilds(helper, player, "a selected block", true);
			player.setShiftKeyDown(true);
			expectBuilds(helper, player, "crouching", false);
			player.setShiftKeyDown(false);

			expectBuilds(helper, player, "a selected door", false, Items.OAK_DOOR);
			expectBuilds(helper, player, "a selected filled box", false, Items.SHULKER_BOX);
			held.remove(ModContent.SELECTED_BLOCK.get());
			expectBuilds(helper, player, "nothing selected", false);

			buildFloor(helper, player);
			expect(helper, "stone placed", 0, placed(helper, Blocks.STONE));
		});
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void thePreviewCountsBags(GameTestHelper helper)
	{
		int budget = Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs;
		Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs = 10_000;
		PreviewCounts.OWN.clear();

		ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.OAK_LOG, 2)), ModBagModules.CRAFTING);
		try
		{
			with(helper, new ItemStack(Items.OAK_PLANKS, 3), bag, player ->
			{
				expect(helper, "missing of 11", 0, missing(player, Items.OAK_PLANKS, 11));
				expect(helper, "missing of 20", 9, missing(player, Items.OAK_PLANKS, 20));
				player.setItemInHand(InteractionHand.MAIN_HAND, filledBox());
				BagItem.setContents(bag, List.of(new ItemStack(Items.SHULKER_BOX)));
				expect(helper, "missing boxes of 2 with a filled one in hand", 1,
						missing(player, Items.SHULKER_BOX, 2));

				player.getInventory().setItem(10, new ItemStack(Items.OAK_PLANKS, 5));
				player.setItemInHand(InteractionHand.MAIN_HAND,
						select(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.OAK_PLANKS, 4)), Items.OAK_PLANKS));
				expect(helper, "missing of 10 with a bag in hand", 6, missing(player, Items.OAK_PLANKS, 10));
			});
		}
		finally
		{
			Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs = budget;
			PreviewCounts.OWN.clear();
		}
	}

	private interface Test
	{
		void run(ServerPlayer player);
	}

	private static void with(GameTestHelper helper, ItemStack held, ItemStack carried, Test test)
	{
		if (!isMissing(EffortlessBuildingTestSupport.MOD_ID))
		{
			ServerPlayer player = survivalPlayer(helper, held);
			player.getInventory().setItem(9, carried);
			try (var ignored = swapWornBags(WornBags.NONE))
			{
				test.run(player);
			}
		}
		helper.succeed();
	}

	private static void buildFloor(GameTestHelper helper, ServerPlayer player)
	{
		EffortlessBuildingTestSupport.buildFloor(helper, player, new BlockPos(0, 1, 0),
				new BlockPos(SIZE - 1, 1, SIZE - 1));
	}

	private static int placed(GameTestHelper helper, Block block)
	{
		return (int) IntStream.range(0, FLOOR)
				.filter(i -> helper.getBlockState(new BlockPos(i % SIZE, 1, i / SIZE)).is(block)).count();
	}

	private static int missing(ServerPlayer player, Item item, int positions)
	{
		return EffortlessBuildingTestSupport.missing(player, item,
				IntStream.range(0, positions).mapToObj(x -> new BlockPos(x, 0, 0)).toList());
	}

	private static int countInHand(ServerPlayer player, Item item)
	{
		return player.getMainHandItem().is(item) ? player.getMainHandItem().getCount() : 0;
	}

	private static ItemStack select(ItemStack bag, Item block)
	{
		bag.set(ModContent.SELECTED_BLOCK.get(), new ItemStack(block).getItemHolder());
		return bag;
	}

	private static void expectBuilds(GameTestHelper helper, ServerPlayer player, String with, boolean expected,
			Item selected)
	{
		select(player.getMainHandItem(), selected);
		expectBuilds(helper, player, with, expected);
	}

	private static void expectBuilds(GameTestHelper helper, ServerPlayer player, String with, boolean expected)
	{
		if (EffortlessBuildingCompat.buildsWith(player, player.getMainHandItem()) != expected)
			helper.fail("with " + with + ", a click should " + (expected ? "" : "not ") + "build");
	}
}

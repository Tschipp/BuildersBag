// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import static tschipp.buildersbag.gametest.BuildingGadgetsSupplyGameTest.carrying;
import static tschipp.buildersbag.gametest.ChiselsAndBitsTestSupport.BITS_PER_BLOCK;
import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;
import static tschipp.buildersbag.gametest.TestSupport.worn;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChiselsAndBitsSupplyGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBlockIsBrokenBeforeTheHandRunsEmpty(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		ItemStack bag = breakingBag(helper, new ItemStack(Items.STONE, 2));
		Player player = holdingBits(helper, bag, 2);

		if (!ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
			helper.fail("the player has two bits, one should be paid");
		expectInBag(helper, bag, Items.STONE, 2);
		expectLoose(helper, player, 1);

		// Now the hand gets filled up. With nowhere else to go, the rest is gone, as Chisels & Bits does it.
		if (!ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
			helper.fail("the last bit should be paid too");
		expectInBag(helper, bag, Items.STONE, 1);
		expectLoose(helper, player, 64);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theRestGoesIntoTheBitBags(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		ItemStack bag = breakingBag(helper, new ItemStack(Items.STONE, 2));
		Player player = holdingBits(helper, bag, 1);
		player.getInventory().setItem(2, ChiselsAndBitsTestSupport.bitBag());

		if (!ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
			helper.fail("the bag should give a stone for the last bit");
		expectLoose(helper, player, 64);
		expectInBitBag(helper, player, BITS_PER_BLOCK - 64);

		if (!ChiselsAndBitsTestSupport.pay(player, BITS_PER_BLOCK - 1, Blocks.STONE))
			helper.fail("the player should have the bits of a whole block");
		expectInBag(helper, bag, Items.STONE, 1);
		if (!ChiselsAndBitsTestSupport.pay(player, 1000, Blocks.STONE))
			helper.fail("the second stone should pay for a thousand bits");
		expectInBag(helper, bag, Items.STONE, 0);
		expectLoose(helper, player, 64);
		expectInBitBag(helper, player, BITS_PER_BLOCK + 1 - 1000 - 64);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bitsWithoutRoomAreDroppedIfTheServerWantsIt(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		Player player = holdingBits(helper, breakingBag(helper, new ItemStack(Items.STONE)), 1);
		player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));

		ModConfigSpec.BooleanValue deleteExcess = ChiselsAndBitsTestSupport.deleteExcessBits();
		deleteExcess.set(false);
		try
		{
			ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE);
		}
		finally
		{
			deleteExcess.set(true);
		}

		int dropped = helper.getEntities(EntityType.ITEM).stream().mapToInt(item -> item.getItem().getCount()).sum();
		if (dropped != BITS_PER_BLOCK - 64)
			helper.fail("everything but the filled hand should be on the floor, found " + dropped + " bits");
		expectLoose(helper, player, 64);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theChiselWearsDownUntilItBreaks(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		ItemStack bag = breakingBag(helper, new ItemStack(Items.STONE, 64));
		Player player = carrying(helper, bag);

		ItemStack fresh = chiselIn(bag);
		if (!ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
			helper.fail("the bag should give a stone");
		if (chiselIn(bag).getDamageValue() != BITS_PER_BLOCK || fresh.getDamageValue() != 0)
			helper.fail("breaking a block should cost a damage per bit, the chisel has " + chiselIn(bag).getDamageValue());

		ItemStack nearlyBroken = fresh.copy();
		nearlyBroken.setDamageValue(fresh.getMaxDamage() - 1);
		setChisel(bag, nearlyBroken);
		if (!ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE) || !chiselIn(bag).isEmpty())
			helper.fail("the chisel should break its last block and be gone, found " + chiselIn(bag));

		if (ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
			helper.fail("no block should break without a chisel");
		expectInBag(helper, bag, Items.STONE, 62);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPatternGetsAllItsMaterialsOrNone(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		ItemStack bag = enable(breakingBag(helper, new ItemStack(Items.STONE), new ItemStack(Items.OAK_LOG)),
				ModBagModules.CRAFTING);
		Player player = carrying(helper, bag);
		if (ChiselsAndBitsTestSupport.pay(player, 100, Blocks.STONE, Blocks.OAK_LOG, Blocks.OAK_PLANKS))
			helper.fail("one log can't be both a log and planks");
		expectInBag(helper, bag, Items.STONE, 1);
		expectInBag(helper, bag, Items.OAK_LOG, 1);
		if (chiselIn(bag).getDamageValue() != 0)
			helper.fail("a refused pattern should not wear down the chisel");

		if (!ChiselsAndBitsTestSupport.pay(player, 100, Blocks.STONE, Blocks.OAK_PLANKS))
			helper.fail("the bag should give a stone and craft planks");
		expectInBag(helper, bag, Items.STONE, 0);
		expectInBag(helper, bag, Items.OAK_LOG, 0);
		expectInBag(helper, bag, Items.OAK_PLANKS, 3);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSlabIsNotAWholeBlockOfBits(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		ItemStack bag = breakingBag(helper, new ItemStack(Items.STONE_SLAB, 2));
		if (ChiselsAndBitsTestSupport.pay(carrying(helper, bag), 1, Blocks.STONE_SLAB))
			helper.fail("a slab should not become a block's worth of bits");
		expectInBag(helper, bag, Items.STONE_SLAB, 2);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void puttingBitsAwayLeavesTheBagAlone(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		Player player = holdingBits(helper, breakingBag(helper, new ItemStack(Items.STONE, 64)), 10);
		int most = ChiselsAndBitsTestSupport.mostToPutAway(player, Blocks.STONE);
		if (most != 10)
			helper.fail("only the player's own ten bits should be put away, not " + most);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aWornBagGivesBitsToo(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		ItemStack bag = breakingBag(helper, new ItemStack(Items.STONE));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		if (ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
			helper.fail("without a bag there is nothing to pay with");

		try (var ignored = swapWornBags(worn(bag)))
		{
			if (!ChiselsAndBitsTestSupport.pay(player, 1, Blocks.STONE))
				helper.fail("the worn bag should give a stone");
		}
		expectInBag(helper, bag, Items.STONE, 0);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void placingBitsByHandDrawsFromTheBag(GameTestHelper helper)
	{
		if (skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		BlockPos floor = new BlockPos(1, 1, 1);
		helper.setBlock(floor, Blocks.OAK_PLANKS);
		ItemStack bag = breakingBag(helper, new ItemStack(Items.STONE, 2));
		Player player = holdingBits(helper, bag, 1);
		Vec3 feet = helper.absoluteVec(floor.above().getBottomCenter());
		player.moveTo(feet.x, feet.y, feet.z, 0, 90);

		ChiselsAndBitsTestSupport.rightClick(player);
		long placed = ChiselsAndBitsTestSupport.placedBits(helper.getLevel(), helper.absolutePos(floor.above()),
				Blocks.STONE);
		if (placed != 1)
			helper.fail("a bit should have been placed, found " + placed);
		expectInBag(helper, bag, Items.STONE, 1);
		expectLoose(helper, player, 64);

		helper.succeed();
	}

	private static ItemStack breakingBag(GameTestHelper helper, ItemStack... contents)
	{
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, contents), ModBagModules.CHISELS_AND_BITS);
		setChisel(bag, ChiselsAndBitsTestSupport.chisel());
		return bag;
	}

	private static void setChisel(ItemStack bag, ItemStack chisel)
	{
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(ModBagModules.CHISELS_AND_BITS,
				states.get(ModBagModules.CHISELS_AND_BITS).withTool(chisel)));
	}

	private static ItemStack chiselIn(ItemStack bag)
	{
		return BagItem.getModuleStates(bag).get(ModBagModules.CHISELS_AND_BITS).tool();
	}

	private static Player holdingBits(GameTestHelper helper, ItemStack bag, int count)
	{
		Player player = carrying(helper, ChiselsAndBitsTestSupport.bits(Blocks.STONE, count));
		player.getInventory().setItem(1, bag);
		return player;
	}

	private static void expectLoose(GameTestHelper helper, Player player, int expected)
	{
		int loose = ChiselsAndBitsTestSupport.looseBits(player, Blocks.STONE);
		if (loose != expected)
			helper.fail("expected " + expected + " loose bits, found " + loose);
	}

	private static void expectInBitBag(GameTestHelper helper, Player player, int expected)
	{
		int stored = ChiselsAndBitsTestSupport.bitsIn(player.getInventory().getItem(2), Blocks.STONE);
		if (stored != expected)
			helper.fail("expected " + expected + " bits in the bit bag, found " + stored);
	}
}

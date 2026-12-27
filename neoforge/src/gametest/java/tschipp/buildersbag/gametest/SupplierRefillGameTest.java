// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.BuildersBagEvents;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.filledBox;
import static tschipp.buildersbag.gametest.TestSupport.holdsFilledBox;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;
import static tschipp.buildersbag.gametest.TestSupport.worn;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class SupplierRefillGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theLastBlockInHandIsToppedUp(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.COBBLESTONE, 10));

		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 1));

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 2)
			helper.fail("the held stack should have been grown to 2, found "
					+ player.getMainHandItem().getCount());
		expectInBag(helper, bag, Items.COBBLESTONE, 9);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aStackWithRoomToSpareIsLeftAlone(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.COBBLESTONE, 10));

		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 2));

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 2)
			helper.fail("a stack of two must not be topped up");
		expectInBag(helper, bag, Items.COBBLESTONE, 10);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBucketOfPowderSnowIsNotToppedUp(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.POWDER_SNOW_BUCKET));

		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POWDER_SNOW_BUCKET));

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 1)
			helper.fail("a full bucket must not be topped up");
		expectInBag(helper, bag, Items.POWDER_SNOW_BUCKET, 1);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagCraftsWhatItDoesNotHold(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.OAK_LOG, 4));
		enable(bag, ModBagModules.CRAFTING);

		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_PLANKS, 1));

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 2)
			helper.fail("the bag should have crafted a plank out of a log");
		expectInBag(helper, bag, Items.OAK_LOG, 3);
		expectInBag(helper, bag, Items.OAK_PLANKS, 3);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anEmptyBagRefillsNothing(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper);

		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 1));

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 1)
			helper.fail("an empty bag has nothing to give");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aTierOneBagSuppliesNothing(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.COBBLESTONE, 10)));

		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 1));

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 1)
			helper.fail("a tier one bag has no supplier module");
		expectInBag(helper, bag, Items.COBBLESTONE, 10);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void creativePlayersAreNotSupplied(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.CREATIVE);

		ItemStack bag = supplyingBag(helper, new ItemStack(Items.COBBLESTONE, 10));
		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 1));

		refill(helper, player);

		expectInBag(helper, bag, Items.COBBLESTONE, 10);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aWornBagSuppliesToo(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.COBBLESTONE, 10));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 1));

		try (var ignored = swapWornBags(worn(bag)))
		{
			refill(helper, player);
		}

		if (player.getMainHandItem().getCount() != 2)
			helper.fail("a worn bag should supply just like one in the inventory");
		expectInBag(helper, bag, Items.COBBLESTONE, 9);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theHeldStackCorrectionLandsInTheRightHand(GameTestHelper helper)
	{
		for (InteractionHand hand : InteractionHand.values())
		{
			Player player = builder(helper);
			player.getInventory().selected = 3;
			player.setItemInHand(hand, new ItemStack(Items.COBBLESTONE, 7));
			player.setItemInHand(other(hand), new ItemStack(Items.OAK_LOG, 5));

			ClientboundContainerSetSlotPacket packet = BuildersBagEvents.heldStackPacket(player, hand);

			Player client = builder(helper);
			client.getInventory().selected = 3;
			if (packet.getContainerId() != ClientboundContainerSetSlotPacket.PLAYER_INVENTORY)
				helper.fail("the correction should go to the inventory, not to container " + packet.getContainerId());
			client.getInventory().setItem(packet.getSlot(), packet.getItem());

			if (!client.getItemInHand(hand).is(Items.COBBLESTONE) || client.getItemInHand(hand).getCount() != 7)
				helper.fail("the correction did not reach the " + hand);
			if (!client.getItemInHand(other(hand)).isEmpty())
				helper.fail("the correction should not have touched the other hand");
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aFilledShulkerBoxIsOnlyToppedUpWithItsLike(GameTestHelper helper)
	{
		Player player = builder(helper);
		ItemStack bag = supplyingBag(helper, new ItemStack(Items.SHULKER_BOX));
		carry(player, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, filledBox());

		refill(helper, player);

		if (player.getMainHandItem().getCount() != 1)
			helper.fail("an empty box is no refill for a filled one");
		expectInBag(helper, bag, Items.SHULKER_BOX, 1);

		BagItem.setContents(bag, List.of(filledBox()));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHULKER_BOX));
		refill(helper, player);
		if (player.getMainHandItem().getCount() != 1 || !holdsFilledBox(bag))
			helper.fail("the filled box should have stayed in the bag");

		player.setItemInHand(InteractionHand.MAIN_HAND, filledBox());
		refill(helper, player);
		if (player.getMainHandItem().getCount() != 2)
			helper.fail("a box with the same contents is a refill");
		expectInBag(helper, bag, Items.SHULKER_BOX, 0);
		helper.succeed();
	}

	private static InteractionHand other(InteractionHand hand)
	{
		return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
	}

	private static Player builder(GameTestHelper helper)
	{
		return helper.makeMockPlayer(GameType.SURVIVAL);
	}

	/** Not {@code Inventory.add}, which would empty the caller's stack. */
	private static void carry(Player player, ItemStack bag)
	{
		player.getInventory().setItem(9, bag);
	}

	private static void refill(GameTestHelper helper, Player player)
	{
		BlockPos floor = helper.absolutePos(new BlockPos(1, 0, 1));
		BuildersBagEvents.onPlaceFromHand(player, InteractionHand.MAIN_HAND, floor, Direction.UP);
	}
}

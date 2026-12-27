// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.swapWornBags;
import static tschipp.buildersbag.gametest.TestSupport.worn;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CarriedBagGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInEitherHandIsFound(GameTestHelper helper)
	{
		for (InteractionHand hand : InteractionHand.values())
		{
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(hand, bagOf(helper, ModBagTypes.TIER_ONE));

			Optional<BagLocation> location = PlayerBags.carried(player);
			if (location.isEmpty())
				helper.fail("a bag in the " + hand + " should have been found");
			if (location.get().isAccessory())
				helper.fail("a held bag is not an accessory");
			if (location.get().hand() != hand)
				helper.fail("expected " + hand + ", got " + location.get().hand());
			if (location.get().resolve(player) != player.getItemInHand(hand))
				helper.fail("the location should resolve back to the very same stack, by identity");
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theMainHandWinsOverTheOffhand(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, bagOf(helper, ModBagTypes.TIER_ONE));
		player.setItemInHand(InteractionHand.OFF_HAND, bagOf(helper, ModBagTypes.TIER_ONE));

		BagLocation location = PlayerBags.carried(player).orElseThrow();
		if (location.hand() != InteractionHand.MAIN_HAND)
			helper.fail("with a bag in both hands the main hand should win");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aWornBagBeatsOneInHand(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, bagOf(helper, ModBagTypes.TIER_ONE));

		try (var ignored = swapWornBags(worn(bagOf(helper, ModBagTypes.TIER_ONE))))
		{
			BagLocation location = PlayerBags.carried(player).orElseThrow();
			if (!location.isAccessory())
				helper.fail("the worn bag should win over the one in hand");
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void carryingNoBagFindsNothing(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 4));

		if (PlayerBags.carried(player).isPresent())
			helper.fail("a player carrying no bag should have nothing to open");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void pickBlockFindsABagInEitherHand(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		if (!PlayerBags.held(player).isEmpty())
			helper.fail("a pickaxe is no bag");

		ItemStack offHand = bagOf(helper, ModBagTypes.TIER_ONE);
		player.setItemInHand(InteractionHand.OFF_HAND, offHand);
		if (PlayerBags.held(player) != offHand)
			helper.fail("the bag in the off hand should be found next to a pickaxe");

		ItemStack mainHand = bagOf(helper, ModBagTypes.TIER_ONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
		if (PlayerBags.held(player) != mainHand || PlayerBags.forSelection(player) != mainHand)
			helper.fail("with a bag in both hands the main hand should win");

		helper.succeed();
	}
}

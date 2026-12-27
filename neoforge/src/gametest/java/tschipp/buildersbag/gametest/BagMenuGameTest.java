// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleSlot;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.data.ModTags;
import tschipp.buildersbag.menu.BagMenu;

import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.INVENTORY_SLOT;
import static tschipp.buildersbag.gametest.TestSupport.shiftClick;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagMenuGameTest
{
	private static final int SELECTED_SLOT = 0;
	private static final int FIRST_BAG_SLOT = 1;

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theOpenBagCannotBeSwappedIntoItself(GameTestHelper helper)
	{
		// Hovering a bag slot and pressing the key of the slot the bag is in used to delete the bag.
		for (InteractionHand hand : InteractionHand.values())
		{
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			BagMenu menu = openBag(helper, player, hand);
			ItemStack bag = player.getItemInHand(hand);
			int key = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;

			menu.clicked(FIRST_BAG_SLOT, key, ClickType.SWAP, player);

			if (player.getItemInHand(hand) != bag)
				helper.fail("the open bag is gone from the " + hand);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void everythingButBagsGoesIntoTheBag(GameTestHelper helper)
	{
		if (goesIn(helper, bag(helper), false) || goesIn(helper, bag(helper), true))
			helper.fail("a bag must not take another bag");

		for (ItemStack stack : List.of(new ItemStack(Items.STONE, 64), new ItemStack(Items.SHULKER_BOX),
				new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_SWORD), TestAddon.Rod.charged(5),
				TestAddon.Backpack.holding(new ItemStack(Items.DIRT))))
			if (!goesIn(helper, stack, false) || !goesIn(helper, stack, true))
				helper.fail("a bag should take " + stack);
		helper.succeed();
	}

	private static boolean goesIn(GameTestHelper helper, ItemStack stack, boolean shiftClick)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = openBag(helper, player, InteractionHand.MAIN_HAND);
		if (shiftClick)
			shiftClick(menu, player, stack.copy());
		else
		{
			menu.setCarried(stack.copy());
			menu.clicked(FIRST_BAG_SLOT, 0, ClickType.PICKUP, player);
		}
		return !BagItem.getContents(player.getMainHandItem()).getFirst().isEmpty();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aToolSlotTakesOnlyItsTool(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = openBag(helper, player, InteractionHand.MAIN_HAND);
		Slot slot = toolSlot(moduleIn(menu, TestSupport.SHULKER_BOX));

		menu.setCarried(new ItemStack(Items.DIRT));
		menu.clicked(slot.index, 0, ClickType.PICKUP, player);
		if (slot.hasItem())
			helper.fail("dirt is not a shulker box");

		menu.setCarried(new ItemStack(Items.SHULKER_BOX));
		menu.clicked(slot.index, 0, ClickType.PICKUP, player);
		if (!slot.hasItem())
			helper.fail("the slot should take a shulker box");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyBlocksCanBeSelectedInTheMenu(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = openBag(helper, player, InteractionHand.MAIN_HAND);

		menu.setCarried(new ItemStack(Items.IRON_SWORD));
		menu.clicked(SELECTED_SLOT, 0, ClickType.PICKUP, player);
		if (menu.getSlot(SELECTED_SLOT).hasItem())
			helper.fail("a sword can't be placed, so it can't be selected");

		menu.setCarried(new ItemStack(Items.STONE));
		menu.clicked(SELECTED_SLOT, 0, ClickType.PICKUP, player);
		if (!menu.getSlot(SELECTED_SLOT).getItem().is(Items.STONE))
			helper.fail("stone should be selected");
		helper.succeed();
	}

	private static BagMenu openBag(GameTestHelper helper, Player player, InteractionHand hand)
	{
		player.setItemInHand(hand, bag(helper));
		return new BagMenu(0, player.getInventory(), BagLocation.ofHand(hand));
	}

	private static ItemStack bag(GameTestHelper helper)
	{
		ResourceKey<BagType> type = ModBagTypes.TIER_FIVE;
		Holder<BagType> holder = helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getHolderOrThrow(type);
		return BagItem.create(holder);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void shiftClickingFillsAnOpenToolSlot(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = openBag(helper, player, InteractionHand.MAIN_HAND);
		BagMenu.ModuleEntry shulker = moduleIn(menu, TestSupport.SHULKER_BOX);

		shiftClick(menu, player, new ItemStack(Items.SHULKER_BOX));
		if (toolSlot(shulker).hasItem() || !menu.getSlot(FIRST_BAG_SLOT).getItem().is(Items.SHULKER_BOX))
			helper.fail("with the tool slot closed the box should go into the bag");

		menu.clickMenuButton(player, BagMenu.buttonFor(menu.modules().indexOf(shulker), true));
		shiftClick(menu, player, new ItemStack(Items.RED_SHULKER_BOX));
		shiftClick(menu, player, new ItemStack(Items.BLUE_SHULKER_BOX));
		if (!toolSlot(shulker).getItem().is(Items.RED_SHULKER_BOX))
			helper.fail("the open tool slot should hold the red box, holds " + toolSlot(shulker).getItem());
		if (!menu.getSlot(FIRST_BAG_SLOT + 1).getItem().is(Items.BLUE_SHULKER_BOX))
			helper.fail("the blue box should be in the bag, not " + menu.getSlot(FIRST_BAG_SLOT + 1).getItem());

		shiftClick(menu, player, new ItemStack(Items.STICK));
		if (!menu.getSlot(FIRST_BAG_SLOT + 2).getItem().is(Items.STICK))
			helper.fail("a stick doesn't fit the slot and should be in the bag");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void shiftClickingFillsTheChiselSlot(GameTestHelper helper)
	{
		if (TestSupport.skipWithout(helper, ChiselsAndBitsTestSupport.MOD_ID))
			return;

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = openBag(helper, player, InteractionHand.MAIN_HAND);
		BagMenu.ModuleEntry bits = moduleIn(menu, ModBagModules.CHISELS_AND_BITS);
		ItemStack chisel = new ItemStack(BuiltInRegistries.ITEM.getTag(ModTags.BIT_CHISELS).orElseThrow().get(0));

		menu.clickMenuButton(player, BagMenu.buttonFor(menu.modules().indexOf(bits), true));
		shiftClick(menu, player, chisel.copy());

		if (!toolSlot(bits).getItem().is(chisel.getItem()) || !player.getInventory().getItem(INVENTORY_SLOT).isEmpty())
			helper.fail("the chisel should be in its slot, which holds " + toolSlot(bits).getItem());
		helper.succeed();
	}

	private static BagMenu.ModuleEntry moduleIn(BagMenu menu, ResourceKey<BagModule> id)
	{
		return menu.modules().stream().filter(module -> module.id().equals(id)).findFirst().orElseThrow();
	}

	private static Slot toolSlot(BagMenu.ModuleEntry module)
	{
		return module.slots().get(ModuleSlot.TOOL);
	}
}

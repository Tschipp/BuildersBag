// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.menu.BagMenu;

import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.chippedGroup;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.named;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagCompactGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void compactionCollapsesAPaletteIntoItsMostPrevalentMember(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int amethyst = RecipeIndex.itemId(Items.AMETHYST_BLOCK);
		int group = chippedGroup(index, amethyst);
		if (group == RecipeIndex.NO_GROUP)
			helper.fail("an amethyst block should sit in a Chipped palette");

		Item variant = RecipeIndex.item(otherMember(index, group, amethyst));

		ItemStack bag = chippedBag(helper);
		BagItem.setContents(bag, List.of(new ItemStack(Items.AMETHYST_BLOCK, 3), new ItemStack(variant, 5)));

		if (!context(helper, bag).compact())
			helper.fail("compacting a bag with two variants of one palette should change something");

		expectInBag(helper, bag, variant, 8);
		expectInBag(helper, bag, Items.AMETHYST_BLOCK, 0);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void compactionNeverLosesItems(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int amethyst = RecipeIndex.itemId(Items.AMETHYST_BLOCK);
		Item variant = RecipeIndex.item(otherMember(index, chippedGroup(index, amethyst), amethyst));

		ItemStack bag = chippedBag(helper);
		List<ItemStack> before = List.of(
				new ItemStack(Items.AMETHYST_BLOCK, 40),
				new ItemStack(variant, 30),
				new ItemStack(Items.OAK_LOG, 7),
				new ItemStack(Items.AMETHYST_BLOCK, 40));
		BagItem.setContents(bag, before);

		int total = total(before);
		context(helper, bag).compact();

		int after = total(BagItem.getContents(bag));
		if (after != total)
			helper.fail("compaction changed the item count from " + total + " to " + after);

		expectInBag(helper, bag, Items.AMETHYST_BLOCK, 110);
		expectInBag(helper, bag, Items.OAK_LOG, 7);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void compactionDoesNothingWithTheModuleOff(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int amethyst = RecipeIndex.itemId(Items.AMETHYST_BLOCK);
		Item variant = RecipeIndex.item(otherMember(index, chippedGroup(index, amethyst), amethyst));

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.AMETHYST_BLOCK, 3), new ItemStack(variant, 5)));

		if (context(helper, bag).compact())
			helper.fail("a disabled chipped module must not compact anything");

		expectInBag(helper, bag, Items.AMETHYST_BLOCK, 3);
		expectInBag(helper, bag, variant, 5);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void compactionLeavesStacksWithComponentsAlone(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int amethyst = RecipeIndex.itemId(Items.AMETHYST_BLOCK);
		Item variant = RecipeIndex.item(otherMember(index, chippedGroup(index, amethyst), amethyst));

		ItemStack named = new ItemStack(Items.AMETHYST_BLOCK, 2);
		named.set(DataComponents.CUSTOM_NAME,
				Component.literal("Keepsake"));

		ItemStack bag = chippedBag(helper);
		BagItem.setContents(bag, List.of(named, new ItemStack(variant, 5)));

		context(helper, bag).compact();

		boolean kept = false;
		for (ItemStack stack : BagItem.getContents(bag))
			if (stack.is(Items.AMETHYST_BLOCK) && stack.getCount() == 2
					&& !stack.getComponentsPatch().isEmpty())
				kept = true;

		if (!kept)
			helper.fail("the renamed stack should have been left exactly as it was");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anOpenMenuShowsTheCompactedContents(GameTestHelper helper)
	{
		RecipeIndex index = RecipeIndexCache.get(helper.getLevel());
		int amethyst = RecipeIndex.itemId(Items.AMETHYST_BLOCK);
		Item variant = RecipeIndex.item(otherMember(index, chippedGroup(index, amethyst), amethyst));

		ItemStack bag = chippedBag(helper);
		BagItem.setContents(bag, List.of(new ItemStack(Items.AMETHYST_BLOCK, 3), new ItemStack(variant, 5)));

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);

		BagMenu menu = new BagMenu(1, player.getInventory(), BagLocation.ofHand(InteractionHand.MAIN_HAND));
		menu.clickMenuButton(player, BagMenu.BUTTON_COMPACT);

		// Slot 0 is the selected-block marker.
		ItemStack first = menu.getSlot(1).getItem();
		if (!first.is(variant) || first.getCount() != 8)
			helper.fail("the open menu still shows " + first + ", not the compacted stack of 8 " + variant);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void partialStacksMergeWithoutAnyModule(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE, new ItemStack(Items.DIRT, 40), new ItemStack(Items.STONE, 3),
				named(new ItemStack(Items.DIRT, 2)), new ItemStack(Items.DIRT, 30), ItemStack.EMPTY,
				named(new ItemStack(Items.DIRT)), new ItemStack(Items.STONE));

		context(helper, bag).compact();

		List<ItemStack> expected = List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.STONE, 4),
				named(new ItemStack(Items.DIRT, 3)), new ItemStack(Items.DIRT, 6));
		List<ItemStack> contents = BagItem.getContents(bag);
		for (int slot = 0; slot < contents.size(); slot++)
			if (!ItemStack.matches(contents.get(slot), slot < expected.size() ? expected.get(slot) : ItemStack.EMPTY))
				helper.fail("expected " + expected + ", the bag holds " + contents);

		if (context(helper, bag).compact())
			helper.fail("a compacted bag has nothing left to merge");
		helper.succeed();
	}

	private static ItemStack chippedBag(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		enable(bag, ModBagModules.CHISELING);

		if (!context(helper, bag).isModuleActive(ModBagModules.CHIPPED))
			helper.fail("the chipped module should be active with Chiseling on");

		return bag;
	}

	private static int otherMember(RecipeIndex index, int group, int itemId)
	{
		if (group == RecipeIndex.NO_GROUP)
			throw new AssertionError("no group to pick a member from");

		for (int member : index.groupMembers(group))
			if (member != itemId)
				return member;

		throw new AssertionError("the palette has only one member");
	}

	private static int total(List<ItemStack> stacks)
	{
		int total = 0;
		for (ItemStack stack : stacks)
			total += stack.getCount();
		return total;
	}
}

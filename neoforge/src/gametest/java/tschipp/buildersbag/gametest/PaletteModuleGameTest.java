// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.client.render.HeldBlockDisplay;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.enable;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class PaletteModuleGameTest
{
	private static final BlockPos FLOOR = new BlockPos(1, 1, 1);

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyPaletteBlocksTheBagCanPlaceAreCandidates(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, List.of(new ItemStack(Items.STONE, 5)), Items.STONE, Items.OAK_PLANKS);
		enable(bag, ModBagModules.PALETTE);

		List<Item> candidates = candidates(helper, bag);
		if (!candidates.equals(List.of(Items.STONE)))
			helper.fail("only stone can be placed, so only stone may be chosen, got " + candidates);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void paletteWinsOverRandom(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, List.of(new ItemStack(Items.STONE, 5), new ItemStack(Items.DIRT, 5)), Items.DIRT);
		enable(bag, ModBagModules.PALETTE);
		enable(bag, ModBagModules.RANDOM);

		List<Item> candidates = candidates(helper, bag);
		if (!candidates.equals(List.of(Items.DIRT)))
			helper.fail("with both on, the palette decides - only dirt, got " + candidates);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPaletteWithNothingPlaceableFallsBackToRandom(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, List.of(new ItemStack(Items.DIRT, 5)), Items.OAK_PLANKS);
		enable(bag, ModBagModules.PALETTE);
		enable(bag, ModBagModules.RANDOM);

		List<Item> candidates = candidates(helper, bag);
		if (!candidates.contains(Items.DIRT))
			helper.fail("nothing in the palette can be placed, so Random should choose from what can, got " + candidates);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPaletteWithNothingPlaceableFallsBackToTheSelection(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, List.of(new ItemStack(Items.DIRT, 5)), Items.OAK_PLANKS);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.DIRT.builtInRegistryHolder());
		enable(bag, ModBagModules.PALETTE);

		if (!candidates(helper, bag).isEmpty())
			helper.fail("with Random off and nothing placeable in the palette there should be no candidates");
		if (HeldBlockDisplay.displayed(bag, helper.getLevel()) != Items.DIRT)
			helper.fail("the bag should fall back to showing its selection");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void placingTakesFromThePalette(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bag(helper, List.of(new ItemStack(Items.STONE, 5), new ItemStack(Items.DIRT, 5)), Items.DIRT);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.STONE.builtInRegistryHolder());
		enable(bag, ModBagModules.PALETTE);
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);

		helper.setBlock(FLOOR, Blocks.GLASS);
		BlockPos floor = helper.absolutePos(FLOOR);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		bag.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

		helper.assertBlockPresent(Blocks.DIRT, FLOOR.above());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagLooksLikeAPaletteBlock(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, List.of(new ItemStack(Items.STONE, 5), new ItemStack(Items.DIRT, 5)), Items.DIRT);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.STONE.builtInRegistryHolder());
		enable(bag, ModBagModules.PALETTE);

		Item shown = HeldBlockDisplay.displayed(bag, helper.getLevel());
		if (shown != Items.DIRT)
			helper.fail("the bag should look like the palette block it would place, not " + shown);
		helper.succeed();
	}

	private static ItemStack bag(GameTestHelper helper, List<ItemStack> contents, Item... palette)
	{
		Holder<BagType> holder = helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getHolderOrThrow(ModBagTypes.TIER_ONE);
		ItemStack bag = BagItem.create(holder);
		BagItem.setContents(bag, contents);
		for (Item block : palette)
			BagPalette.modify(bag, block.builtInRegistryHolder(), true);
		return bag;
	}

	private static List<Item> candidates(GameTestHelper helper, ItemStack bag)
	{
		return BagCraftingContext.of(bag, helper.getLevel()).orElseThrow().placementCandidates();
	}
}

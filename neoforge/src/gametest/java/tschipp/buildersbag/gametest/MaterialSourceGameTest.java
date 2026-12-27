// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.PreviewCounts;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.gametest.TestAddon.Backpack;
import tschipp.buildersbag.gametest.TestAddon.Rod;
import tschipp.buildersbag.gametest.TestAddon.Spring;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.Map;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expect;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.filledBox;
import static tschipp.buildersbag.gametest.TestSupport.named;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaterialSourceGameTest
{
	private static final BlockPos FLOOR = new BlockPos(1, 1, 1);

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void placingUsesTheBagsOwnBlocksThenTheSource(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE, Rod.charged(5), new ItemStack(Items.COBBLESTONE));
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.COBBLESTONE.builtInRegistryHolder());
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);
		helper.setBlock(FLOOR, Blocks.STONE);

		placeOn(helper, player, FLOOR);
		expectInBag(helper, bag, Items.COBBLESTONE, 0);
		expect(helper, "charge after placing the bag's own", 5, Rod.charge(inSlot(bag, 0)));

		placeOn(helper, player, FLOOR.above());
		helper.assertBlockPresent(Blocks.COBBLESTONE, FLOOR.above(2));
		expect(helper, "charge after placing one more", 4, Rod.charge(inSlot(bag, 0)));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagCraftsFromASource(GameTestHelper helper)
	{
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, Backpack.holding(new ItemStack(Items.OAK_LOG, 2))),
				ModBagModules.CRAFTING);

		expect(helper, "planks from two logs", 8, context(helper, bag).makeable(new ItemStack(Items.OAK_PLANKS), 100));
		expect(helper, "planks taken", 1, context(helper, bag).take(new ItemStack(Items.OAK_PLANKS), 1).getCount());

		expectInBag(helper, bag, Items.OAK_PLANKS, 3);
		List<ItemStack> left = Backpack.contents(inSlot(bag, 0));
		if (left.size() != 1 || !ItemStack.matches(left.getFirst(), new ItemStack(Items.OAK_LOG)))
			helper.fail("the backpack should be down to one log, holds " + left);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void allBlocksOfASourceShareItsBudget(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, Rod.charged(7));
		BagCraftingContext crafting = context(helper, bag);
		expect(helper, "cobblestone", 7, crafting.makeable(new ItemStack(Items.COBBLESTONE), 100));
		expect(helper, "stone", 2, crafting.makeable(new ItemStack(Items.STONE), 100));

		expect(helper, "stone taken", 2, crafting.take(new ItemStack(Items.STONE), 2).getCount());
		expect(helper, "charge", 1, Rod.charge(inSlot(bag, 0)));
		expect(helper, "stone after that", 0, crafting.makeable(new ItemStack(Items.STONE), 100));
		if (crafting.availableBlocks().contains(Items.STONE) || !crafting.availableBlocks().contains(Items.COBBLESTONE))
			helper.fail("a charge of one is enough for cobblestone only");

		expect(helper, "cobblestone taken", 1, crafting.take(new ItemStack(Items.COBBLESTONE), 1).getCount());
		if (!inSlot(bag, 0).is(Items.STICK))
			helper.fail("an empty rod should leave a stick, got " + inSlot(bag, 0));
		if (!crafting.availableBlocks().isEmpty())
			helper.fail("nothing is left to provide, but the bag offers " + crafting.availableBlocks());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatHasDataStaysInTheSource(GameTestHelper helper)
	{
		ItemStack keepsake = named(new ItemStack(Items.COBBLESTONE, 4));
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, Backpack.holding(filledBox(), keepsake,
				new ItemStack(Items.COBBLESTONE, 2), new ItemStack(Items.DIAMOND, 3)));
		BagCraftingContext crafting = context(helper, bag);

		if (!crafting.availableBlocks().equals(List.of(Items.COBBLESTONE)))
			helper.fail("only the plain cobblestone is for the bag, it offers " + crafting.availableBlocks());
		expect(helper, "named cobblestone", 0, crafting.makeable(keepsake, 10));
		expect(helper, "filled boxes", 0, crafting.makeable(filledBox(), 10));
		expect(helper, "cobblestone", 2, crafting.makeable(new ItemStack(Items.COBBLESTONE), 10));

		crafting.take(new ItemStack(Items.COBBLESTONE), 2);
		List<ItemStack> left = Backpack.contents(inSlot(bag, 0));
		if (left.stream().filter(stack -> ItemStack.matches(stack, filledBox()) || ItemStack.matches(stack, keepsake)
				|| ItemStack.matches(stack, new ItemStack(Items.DIAMOND, 3))).count() != 3)
			helper.fail("the rest should still be in the backpack, it holds " + left);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSourceMayProvideMoreThanBlocks(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, Backpack.holding(new ItemStack(Items.IRON_INGOT, 9)));
		enable(enable(bag, ModBagModules.CRAFTING), ModBagModules.RANDOM);
		BagCraftingContext crafting = context(helper, bag);

		if (!crafting.ownBlocks().isEmpty() || crafting.placementCandidates().contains(Items.IRON_INGOT))
			helper.fail("ingots can't be placed, so the wheel and Random shouldn't have them");
		expect(helper, "iron blocks", 1, crafting.take(new ItemStack(Items.IRON_BLOCK), 1).getCount());
		if (!Backpack.contents(inSlot(bag, 0)).isEmpty())
			helper.fail("the ingots should be used up, left are " + Backpack.contents(inSlot(bag, 0)));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theSourceItselfIsNeverUsed(GameTestHelper helper)
	{
		// One like new and one with contents, as those take different ways through the bag.
		for (ItemStack backpack : List.of(new ItemStack(Backpack.holding().getItem()),
				Backpack.holding(new ItemStack(Items.DIRT))))
		{
			ItemStack bag = enable(supplyingBag(helper, new ItemStack(Items.STONE), ItemStack.EMPTY, backpack.copy()),
					ModBagModules.RANDOM);
			BagCraftingContext crafting = context(helper, bag);

			if (crafting.placementCandidates().contains(backpack.getItem()))
				helper.fail("Random must not place " + backpack);
			if (!crafting.take(backpack, 1).isEmpty())
				helper.fail("the bag must not give away " + backpack);

			crafting.compact();
			if (BagItem.getContents(bag).stream().filter(stack -> ItemStack.matches(stack, backpack)).count() != 1)
				helper.fail("compacting should leave " + backpack + " as it is, got " + BagItem.getContents(bag));
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSourceInTheShulkerBoxProvidesToo(GameTestHelper helper)
	{
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
				List.of(Backpack.holding(new ItemStack(Items.DIRT, 2)), new ItemStack(Items.STONE))));
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.DIRT));
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(TestSupport.SHULKER_BOX,
				states.get(TestSupport.SHULKER_BOX).withEnabled(true).withTool(box)));

		if (!context(helper, bag).availableBlocks().equals(List.of(Items.STONE, Items.DIRT)))
			helper.fail("the box has stone, and dirt in a backpack, got " + context(helper, bag).availableBlocks());
		expect(helper, "dirt", 2, context(helper, bag).take(new ItemStack(Items.DIRT), 2).getCount());
		List<ItemStack> inBox = BagItem.getModuleStates(bag).get(TestSupport.SHULKER_BOX).tool()
				.get(DataComponents.CONTAINER).stream().toList();
		if (Backpack.contents(inBox.getFirst()).getFirst().getCount() != 1 || inBox.get(1).getCount() != 1)
			helper.fail("one dirt should be left in the backpack in the box, the box holds " + inBox);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatASourceProvidesCountsAsTheBagsOwn(GameTestHelper helper)
	{
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, Backpack.holding(new ItemStack(Items.STONE_BRICKS)),
				new ItemStack(Items.STONE)), ModBagModules.STONECUTTING);
		BagCraftingContext crafting = context(helper, bag);

		if (!List.copyOf(crafting.ownBlocks()).equals(List.of(Items.STONE, Items.STONE_BRICKS)))
			helper.fail("the wheel should start with stone, then stone bricks, got " + crafting.ownBlocks());

		Map<ResourceKey<BagModule>, List<Item>> byModule = crafting.availableBlocksByModule();
		List<Item> cut = byModule.get(ModBagModules.STONECUTTING);
		if (cut == null || cut.isEmpty() || cut.contains(Items.STONE_BRICKS))
			helper.fail("stonecutting adds blocks, but not the backpack's stone bricks, got " + cut);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void previewsCountTheSame(GameTestHelper helper)
	{
		ItemStack bag = supplyingBag(helper, Rod.charged(20), Spring.stack(), new ItemStack(Items.COBBLESTONE, 3));
		ItemStack cobblestone = new ItemStack(Items.COBBLESTONE);
		ItemStack dirt = new ItemStack(Items.DIRT);
		int budget = Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs;
		Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs = 10_000;
		PreviewCounts counts = PreviewCounts.SUPPLIED;
		counts.clear();

		try
		{
			expect(helper, "cobblestone", 23, counts.available(bag, helper.getLevel(), cobblestone, 1000));
			expect(helper, "cobblestone on the server", 23, context(helper, bag).makeable(cobblestone, 1000));

			context(helper, bag).take(cobblestone, 5);
			expect(helper, "cobblestone after taking five", 18,
					counts.available(bag, helper.getLevel(), cobblestone, 1000));

			expect(helper, "dirt", PreviewCounts.CAP,
					counts.available(bag, helper.getLevel(), dirt, Integer.MAX_VALUE));
			expect(helper, "dirt on the server", 1_000_000, context(helper, bag).makeable(dirt, 1_000_000));
			expect(helper, "dirt taken", 5000, context(helper, bag).take(dirt, 5000).getCount());
			expect(helper, "springs after that", 1, inSlot(bag, 1).getCount());
		}
		finally
		{
			Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs = budget;
			counts.clear();
		}
		helper.succeed();
	}

	private static ItemStack inSlot(ItemStack bag, int slot)
	{
		return BagItem.getContents(bag).get(slot);
	}

	private static void placeOn(GameTestHelper helper, Player player, BlockPos pos)
	{
		BlockPos floor = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		InteractionResult result = player.getMainHandItem().getItem()
				.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		if (!result.consumesAction())
			helper.fail("the bag should place cobblestone, got " + result);
	}
}

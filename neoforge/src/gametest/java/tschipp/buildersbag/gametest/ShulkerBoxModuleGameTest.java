// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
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
import tschipp.buildersbag.api.ModuleSettings.Tool;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.module.builtin.MaterialExpansionModule;
import tschipp.buildersbag.registry.ModContent;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ShulkerBoxModuleGameTest
{
	private static final BlockPos FLOOR = new BlockPos(1, 1, 1);
	private static final BlockPos ABOVE = FLOOR.above();

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theSlotTakesEveryColourOfBoxAndNothingElse(GameTestHelper helper)
	{
		Tool tool = module(helper).settings().tool().orElseThrow();

		for (Item box : List.of(Items.SHULKER_BOX, Items.RED_SHULKER_BOX, Items.BLACK_SHULKER_BOX))
			if (!tool.matches(new ItemStack(box)))
				helper.fail("the tool slot should take " + box);
		if (tool.matches(new ItemStack(Items.CHEST)))
			helper.fail("the tool slot should only take shulker boxes, not a chest");
		if (tool.damages() > 0)
			helper.fail("the box never wears down, got " + tool);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void withoutABoxTheModuleIsNotActive(GameTestHelper helper)
	{
		ItemStack bag = bag(helper);
		enable(bag, TestSupport.SHULKER_BOX);

		if (context(helper, bag).isModuleActive(TestSupport.SHULKER_BOX))
			helper.fail("switched on with an empty tool slot, the module has no slots to add");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagSpendsItsOwnBlocksBeforeTheBoxes(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, new ItemStack(Items.STONE, 2));
		insert(bag, true, new ItemStack(Items.STONE, 5), ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.DIRT));

		ItemStack taken = context(helper, bag).take(RecipeIndex.itemId(Items.STONE), 4);
		if (taken.getCount() != 4)
			helper.fail("two stone in the bag and five in the box should give four, got " + taken);

		expectInBag(helper, bag, Items.STONE, 0);
		NonNullList<ItemStack> box = boxContents(bag);
		if (!box.get(0).is(Items.STONE) || box.get(0).getCount() != 3)
			helper.fail("the box should be down to three stone in its first slot, holds " + box);
		if (!box.get(3).is(Items.DIRT))
			helper.fail("what the take didn't touch should stay in its slot, the box holds " + box);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void craftingLeftoversGoIntoTheBagNotTheBox(GameTestHelper helper)
	{
		ItemStack bag = bag(helper);
		enable(bag, ModBagModules.CRAFTING);
		insert(bag, true, new ItemStack(Items.OAK_LOG));

		ItemStack taken = context(helper, bag).take(RecipeIndex.itemId(Items.OAK_PLANKS), 1);
		if (taken.getCount() != 1)
			helper.fail("a log in the box should be enough for a plank, got " + taken);

		expectInBag(helper, bag, Items.OAK_PLANKS, 3);
		NonNullList<ItemStack> box = boxContents(bag);
		if (box.stream().anyMatch(stack -> !stack.isEmpty()))
			helper.fail("the log is used up and nothing goes back into the box, it holds " + box);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSwitchedOffModuleAddsNothing(GameTestHelper helper)
	{
		ItemStack bag = bag(helper);
		insert(bag, false, new ItemStack(Items.STONE, 5));

		if (!context(helper, bag).take(RecipeIndex.itemId(Items.STONE), 1).isEmpty())
			helper.fail("with the module off, the box's stone is not the bag's");
		if (boxContents(bag).getFirst().getCount() != 5)
			helper.fail("the box should be untouched, holds " + boxContents(bag));

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBagCraftsFromIngotsInTheBox(GameTestHelper helper)
	{
		ItemStack bag = bag(helper);
		enable(bag, ModBagModules.CRAFTING);
		insert(bag, true, new ItemStack(Items.IRON_INGOT, 10));

		if (context(helper, bag).take(RecipeIndex.itemId(Items.IRON_BLOCK), 1).isEmpty())
			helper.fail("nine of the ten ingots should make a block");
		if (boxContents(bag).getFirst().getCount() != 1)
			helper.fail("one ingot should be left in the box, it holds " + boxContents(bag));

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void placingTakesFromTheBox(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bag(helper);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.COBBLESTONE.builtInRegistryHolder());
		insert(bag, true, new ItemStack(Items.COBBLESTONE, 2));
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);

		helper.setBlock(FLOOR, Blocks.STONE);
		BlockPos floor = helper.absolutePos(FLOOR);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
		InteractionResult result = bag.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

		if (!result.consumesAction())
			helper.fail("the bag should place cobblestone from the box, got " + result);
		helper.assertBlockPresent(Blocks.COBBLESTONE, ABOVE);
		if (boxContents(bag).getFirst().getCount() != 1)
			helper.fail("placing should have taken one cobblestone from the box, it holds " + boxContents(bag));

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBoxGetsItsOwnWheelFilter(GameTestHelper helper)
	{
		ItemStack bag = bag(helper, new ItemStack(Items.STONE, 10));
		enable(bag, ModBagModules.STONECUTTING);
		insert(bag, true, new ItemStack(Items.STONE, 5), new ItemStack(Items.STONE_BRICKS, 3));

		Map<ResourceKey<BagModule>, List<Item>> byModule = context(helper, bag).availableBlocksByModule();

		List<Item> lent = byModule.get(TestSupport.SHULKER_BOX);
		if (!List.of(Items.STONE_BRICKS).equals(lent))
			helper.fail("the box's filter should list just its stone bricks, got " + lent);

		List<Item> cut = byModule.get(ModBagModules.STONECUTTING);
		if (cut == null || cut.isEmpty())
			helper.fail("stonecutting should still add blocks, got " + cut);
		if (cut.contains(Items.STONE_BRICKS))
			helper.fail("the box already has stone bricks; they are not something stonecutting adds");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyTheBagsOwnSlotsTakeAnythingIn(GameTestHelper helper)
	{
		ItemStack[] full = new ItemStack[36];
		Arrays.fill(full, new ItemStack(Items.DIRT, 64));
		ItemStack bag = bag(helper, full);
		enable(bag, ModBagModules.CRAFTING);
		insert(bag, true, new ItemStack(Items.OAK_LOG), new ItemStack(Items.STONE, 3), ItemStack.EMPTY,
				new ItemStack(Items.STONE, 4));

		BagCraftingContext crafting = context(helper, bag);
		if (crafting.take(RecipeIndex.itemId(Items.OAK_PLANKS), 1).isEmpty())
			helper.fail("the log in the box should make planks");
		List<ItemStack> surplus = crafting.drainSurplus();
		if (surplus.size() != 1 || surplus.getFirst().getCount() != 3)
			helper.fail("three planks should be handed out, got " + surplus);

		crafting.giveBack(new ItemStack(Items.STONE, 2));
		if (crafting.drainSurplus().isEmpty())
			helper.fail("stone given back should not go into the box");
		crafting.compact();
		NonNullList<ItemStack> box = boxContents(bag);
		if (!box.get(0).isEmpty() || box.get(1).getCount() != 3 || box.get(3).getCount() != 4)
			helper.fail("only the log should be gone from the box, it holds " + box);

		helper.succeed();
	}

	private static MaterialExpansionModule module(GameTestHelper helper)
	{
		return (MaterialExpansionModule) helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY)
				.getOrThrow(TestSupport.SHULKER_BOX);
	}

	private static ItemStack bag(GameTestHelper helper, ItemStack... contents)
	{
		Holder<BagType> holder = helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getHolderOrThrow(ModBagTypes.TIER_FIVE);
		ItemStack bag = BagItem.create(holder);
		BagItem.setContents(bag, List.of(contents));
		return bag;
	}

	private static void insert(ItemStack bag, boolean enabled, ItemStack... contents)
	{
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents)));

		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(TestSupport.SHULKER_BOX,
				states.get(TestSupport.SHULKER_BOX).withEnabled(enabled).withTool(box)));
	}

	private static NonNullList<ItemStack> boxContents(ItemStack bag)
	{
		NonNullList<ItemStack> contents = NonNullList.withSize(27, ItemStack.EMPTY);
		BagItem.getModuleStates(bag).get(TestSupport.SHULKER_BOX).tool()
				.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents);
		return contents;
	}
}

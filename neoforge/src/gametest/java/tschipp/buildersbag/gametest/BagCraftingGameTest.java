// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.crafting.CompoundIngredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSettings.Priority;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.module.builtin.EquivalenceGroupModule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.named;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagCraftingGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatLeavesSomethingBehindIsNotUsedUp(GameTestHelper helper)
	{
		// The recipe would leave four glass bottles.
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.HONEY_BOTTLE, 4)),
				ModBagModules.CRAFTING);
		if (!context(helper, bag).take(RecipeIndex.itemId(Items.HONEY_BLOCK), 1).isEmpty())
			helper.fail("the bag made a honey block and lost the bottles, it holds " + BagItem.getContents(bag));
		helper.succeed();
	}


	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bagCraftsFencesFromLogs(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.OAK_LOG, 2)));
		enable(bag, ModBagModules.CRAFTING);

		BagCraftingContext crafting = context(helper, bag);
		if (!crafting.isModuleActive(ModBagModules.CRAFTING))
			helper.fail("the crafting module should be active once switched on");

		ItemStack taken = crafting.take(RecipeIndex.itemId(Items.OAK_FENCE), 3);
		if (taken.isEmpty())
			helper.fail("two oak logs should yield three oak fences");

		expectInBag(helper, bag, Items.OAK_LOG, 0);
		if (total(bag, Items.OAK_PLANKS) + total(bag, Items.STICK) == 0)
			helper.fail("leftovers from the intermediate crafts should have stayed in the bag");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aFailedPlanLeavesTheBagUntouched(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.OAK_LOG, 1)));

		BagCraftingContext crafting = context(helper, bag);
		ItemStack taken = crafting.take(RecipeIndex.itemId(Items.DIAMOND_BLOCK), 1);

		if (!taken.isEmpty())
			helper.fail("a log must not turn into a diamond block");

		expectInBag(helper, bag, Items.OAK_LOG, 1);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void stonecuttingWorksWithoutCarryingAStonecutter(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.STONE, 4)));
		enable(bag, ModBagModules.STONECUTTING);

		BagCraftingContext crafting = context(helper, bag);
		if (!crafting.isModuleActive(ModBagModules.STONECUTTING))
			helper.fail("stonecutting should be active once switched on, with no tool at all");

		if (crafting.take(RecipeIndex.itemId(Items.STONE_BRICK_WALL), 4).isEmpty())
			helper.fail("four stone should cut into four stone brick walls");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aTierOneBagCannotCraft(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.OAK_LOG, 8)));
		enable(bag, ModBagModules.CRAFTING);

		BagCraftingContext crafting = context(helper, bag);
		if (crafting.isModuleActive(ModBagModules.CRAFTING))
			helper.fail("tier one does not list the crafting module");

		if (!crafting.take(RecipeIndex.itemId(Items.OAK_PLANKS), 1).isEmpty())
			helper.fail("a tier one bag should not be able to craft planks");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void everythingShownCanBeMade(GameTestHelper helper)
	{
		// The wheel shows whatever the solver reaches, so the planner has to find a way to all of it.
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.SMOOTH_STONE_SLAB, 64), new ItemStack(Items.OAK_LOG, 64),
				new ItemStack(Items.TUFF, 64), new ItemStack(Items.PURPUR_BLOCK, 64)));
		for (ResourceKey<BagModule> module : List.of(ModBagModules.CRAFTING, ModBagModules.STONECUTTING,
				ModBagModules.CHISELING))
			enable(bag, module);

		BagCraftingContext crafting = context(helper, bag);
		List<Item> shown = crafting.availableBlocks();
		List<Item> missing = shown.stream()
				.filter(block -> crafting.prepare(RecipeIndex.itemId(block), 1, Long.MAX_VALUE).isEmpty())
				.toList();

		if (!missing.isEmpty())
			helper.fail(missing.size() + " of " + shown.size() + " shown blocks can't be made, like " + missing.getFirst());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBlockWithDataIsNeverMaterial(GameTestHelper helper)
	{
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, named(new ItemStack(Items.OAK_LOG, 2))),
				ModBagModules.CRAFTING);
		BagCraftingContext crafting = context(helper, bag);

		if (crafting.availableBlocks().contains(Items.OAK_PLANKS)
				|| !crafting.take(RecipeIndex.itemId(Items.OAK_PLANKS), 1).isEmpty())
			helper.fail("the renamed logs must not become planks");
		if (!crafting.availableBlocks().contains(Items.OAK_LOG))
			helper.fail("the renamed logs can still be placed, so the bag should offer them");
		if (crafting.materialBlocks().contains(Items.OAK_LOG) || !crafting.take(RecipeIndex.itemId(Items.OAK_LOG), 1).isEmpty())
			helper.fail("whoever uses blocks up should not get the renamed logs");

		expectInBag(helper, bag, Items.OAK_LOG, 2);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void leftoversDoNotJoinABlockWithData(GameTestHelper helper)
	{
		ItemStack keepsake = named(new ItemStack(Items.OAK_PLANKS));
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, keepsake.copy(), new ItemStack(Items.OAK_LOG)),
				ModBagModules.CRAFTING);

		ItemStack taken = context(helper, bag).take(RecipeIndex.itemId(Items.OAK_PLANKS), 1);

		if (!ItemStack.matches(taken, new ItemStack(Items.OAK_PLANKS)))
			helper.fail("the log should have made a plain plank, got " + taken.getComponentsPatch());
		if (BagItem.getContents(bag).stream().noneMatch(stack -> ItemStack.matches(stack, keepsake)))
			helper.fail("the renamed plank should be as it was, the bag holds " + BagItem.getContents(bag));
		expectInBag(helper, bag, Items.OAK_PLANKS, 4);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aResultWithDataIsLeftOut(GameTestHelper helper)
	{
		expectRecipe(helper, "named_deepslate");

		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.DRIED_KELP_BLOCK, 8)),
				ModBagModules.CRAFTING);
		if (context(helper, bag).availableBlocks().contains(Items.REINFORCED_DEEPSLATE))
			helper.fail("the bag should not offer a block it would make without its name");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anIngredientWithDataIsNotMadeFromAPlainBlock(GameTestHelper helper)
	{
		expectRecipe(helper, "amethyst_from_named_kelp");
		expectRecipe(helper, "bedrock_from_named_kelp_or_lantern");

		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.DRIED_KELP_BLOCK, 8),
				named(new ItemStack(Items.DRIED_KELP_BLOCK))), ModBagModules.CRAFTING);
		BagCraftingContext crafting = context(helper, bag);

		for (Item block : List.of(Items.BUDDING_AMETHYST, Items.BEDROCK))
		{
			if (crafting.availableBlocks().contains(block))
				helper.fail("the bag should not offer " + block + ", which takes a renamed kelp block");
			if (!crafting.take(RecipeIndex.itemId(block), 1).isEmpty())
				helper.fail("the bag should not make " + block + " from a plain kelp block");
		}
		expectInBag(helper, bag, Items.DRIED_KELP_BLOCK, 9);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anIngredientStillTakesItsPlainBlocks(GameTestHelper helper)
	{
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.SEA_LANTERN, 2)),
				ModBagModules.CRAFTING);

		if (context(helper, bag).take(RecipeIndex.itemId(Items.BEDROCK), 2).getCount() != 2)
			helper.fail("the sea lanterns are listed without data, so they should do");
		expectInBag(helper, bag, Items.SEA_LANTERN, 0);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void groupsLeaveOutStacksWithData(GameTestHelper helper)
	{
		Ingredient palette = CompoundIngredient.of(Ingredient.of(Items.DIRT, Items.STONE),
				DataComponentIngredient.of(false, named(new ItemStack(Items.SAND))));
		Recipe<?> recipe = new ShapelessRecipe("", CraftingBookCategory.BUILDING, new ItemStack(Items.DIRT),
				NonNullList.of(Ingredient.EMPTY, palette));

		List<Collection<Item>> groups = new ArrayList<>();
		new EquivalenceGroupModule(ResourceLocation.withDefaultNamespace("crafting"),
				new ModuleSettings(Priority.NORMAL, 4, Optional.empty(), Optional.empty(), Optional.empty()))
				.addConversions(new ConversionSink()
				{
					@Override
					public List<Recipe<?>> recipes(ResourceLocation recipeType)
					{
						return List.of(recipe);
					}

					@Override
					public RegistryAccess registries()
					{
						return helper.getLevel().registryAccess();
					}

					@Override
					public boolean isClient()
					{
						return false;
					}

					@Override
					public void addConversion(List<Ingredient> ingredients, ItemStack result, int cost)
					{
						helper.fail("a palette should only add groups");
					}

					@Override
					public void addCreation(ItemStack result, int cost)
					{
						helper.fail("a palette should only add groups");
					}

					@Override
					public void addGroup(Collection<Item> items)
					{
						groups.add(items);
					}
				});

		if (!groups.equals(List.of(List.of(Items.DIRT, Items.STONE))))
			helper.fail("only the plain blocks should convert into each other, got " + groups);
		helper.succeed();
	}

	private static void expectRecipe(GameTestHelper helper, String path)
	{
		var recipe = ResourceLocation.fromNamespaceAndPath("buildersbag_test", path);
		if (helper.getLevel().getRecipeManager().byKey(recipe).isEmpty())
			helper.fail("the test recipe " + path + " is missing");
	}
}

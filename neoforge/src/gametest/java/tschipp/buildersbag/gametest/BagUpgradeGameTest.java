// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.BagUpgradeRecipe;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.List;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagUpgradeGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void craftingABagGivesItATier(GameTestHelper helper)
	{
		CraftingInput input = CraftingInput.of(3, 3, List.of(
				ItemStack.EMPTY, new ItemStack(Items.LEATHER), ItemStack.EMPTY,
				new ItemStack(Items.LEATHER), new ItemStack(Items.CHEST), new ItemStack(Items.LEATHER),
				new ItemStack(Items.COBBLESTONE), new ItemStack(Items.LEATHER), new ItemStack(Items.OAK_PLANKS)));

		ItemStack result = craft(helper, input);
		if (result.isEmpty())
			helper.fail("the beginner bag recipe should have matched");

		Holder<BagType> type = BagItem.getType(result).orElse(null);
		if (type == null)
			helper.fail("a freshly crafted bag has no bag_type and could not be opened");
		if (type.unwrapKey().filter(ModBagTypes.TIER_ONE::equals).isEmpty())
			helper.fail("the crafted bag should be tier one");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theFirstBagTakesAnyWoodenChestAndStone(GameTestHelper helper)
	{
		for (Item chest : List.of(Items.CHEST, Items.TRAPPED_CHEST))
			for (Item stone : List.of(Items.STONE, Items.ANDESITE, Items.COBBLESTONE, Items.BLACKSTONE))
			{
				ItemStack leather = new ItemStack(Items.LEATHER);
				CraftingInput input = CraftingInput.of(3, 3, List.of(
						ItemStack.EMPTY, leather, ItemStack.EMPTY,
						leather, new ItemStack(chest), leather,
						new ItemStack(stone), leather, new ItemStack(Items.OAK_PLANKS)));

				if (craft(helper, input).isEmpty())
					helper.fail(chest + " and " + stone + " should make a bag");
			}
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void everyIngredientOfTheBagRecipesExists(GameTestHelper helper)
	{
		// An empty tag would leave the recipe there, but impossible to craft.
		int checked = 0;
		for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes())
		{
			if (!holder.id().getNamespace().equals(Constants.MOD_ID))
				continue;

			checked++;
			for (Ingredient ingredient : holder.value().getIngredients())
				if (ingredient != Ingredient.EMPTY && ingredient.hasNoItems())
					helper.fail(holder.id() + " has an ingredient nothing fits");
		}

		if (checked != 5)
			helper.fail("expected the first bag's recipe and four upgrades, found " + checked);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void upgradeRecipesPassTheRecipeBookFilter(GameTestHelper helper)
	{
		// What ClientRecipeBook.categorizeAndGroupRecipes checks before showing a recipe.
		var registries = helper.getLevel().registryAccess();
		int checked = 0;

		for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes())
		{
			if (!(holder.value() instanceof BagUpgradeRecipe upgrade))
				continue;

			checked++;
			if (upgrade.isSpecial())
				helper.fail(holder.id() + " reports itself special, so the book skips it");
			if (upgrade.isIncomplete())
				helper.fail(holder.id() + " reports itself incomplete, so the book skips it - blank "
						+ "pattern slots are not missing ingredients");

			ItemStack result = upgrade.getResultItem(registries);
			if (result.isEmpty())
				helper.fail(holder.id() + " has no result, so it cannot show in the recipe book");
			if (BagItem.getType(result).isEmpty())
				helper.fail(holder.id() + " previews a bag with no tier");
		}

		if (checked != 4)
			helper.fail("expected the four upgrade recipes, found " + checked);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theShownBagIngredientNamesTheTierItWants(GameTestHelper helper)
	{
		int checked = 0;

		for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes())
		{
			if (!(holder.value() instanceof BagUpgradeRecipe upgrade))
				continue;

			checked++;
			ItemStack shown = bagIngredientOf(upgrade);
			if (shown.isEmpty())
				helper.fail(holder.id() + " shows no bag ingredient at all");

			var shownType = BagItem.getType(shown).flatMap(Holder::unwrapKey).orElse(null);
			var wanted = upgrade.from().unwrapKey().orElse(null);
			if (shownType == null || !shownType.equals(wanted))
				helper.fail(holder.id() + " shows " + shownType + " as its input but consumes " + wanted);
		}

		if (checked != 4)
			helper.fail("expected the four upgrade recipes, found " + checked);

		helper.succeed();
	}

	private static ItemStack bagIngredientOf(BagUpgradeRecipe upgrade)
	{
		for (Ingredient ingredient : upgrade.getIngredients())
			for (ItemStack stack : ingredient.getItems())
				if (stack.getItem() instanceof BagItem)
					return stack;

		return ItemStack.EMPTY;
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void upgradingKeepsContents(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.OAK_LOG, 7)));
		bag.set(DataComponents.CUSTOM_NAME, Component.literal("Logs"));

		CraftingInput input = CraftingInput.of(3, 3, List.of(
				ItemStack.EMPTY, new ItemStack(Items.LEATHER), ItemStack.EMPTY,
				new ItemStack(Items.LEATHER), bag, new ItemStack(Items.LEATHER),
				new ItemStack(Items.IRON_INGOT), new ItemStack(Items.LEATHER), new ItemStack(Items.GOLD_INGOT)));

		ItemStack result = craft(helper, input);
		if (result.isEmpty())
			helper.fail("the beginner bag should upgrade to a regular one");

		Holder<BagType> type = BagItem.getType(result).orElse(null);
		if (type == null || type.unwrapKey().filter(ModBagTypes.TIER_TWO::equals).isEmpty())
			helper.fail("the upgrade produced the wrong tier");

		int logs = 0;
		for (ItemStack stack : BagItem.getContents(result))
			if (stack.is(Items.OAK_LOG))
				logs += stack.getCount();

		if (logs != 7)
			helper.fail("the upgraded bag should still hold the 7 logs, found " + logs);
		if (!result.getHoverName().getString().equals("Logs"))
			helper.fail("the upgraded bag lost its name and is now called " + result.getHoverName().getString());

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aWrongTierBagDoesNotUpgrade(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);

		CraftingInput input = CraftingInput.of(3, 3, List.of(
				ItemStack.EMPTY, new ItemStack(Items.DIAMOND_BLOCK), ItemStack.EMPTY,
				new ItemStack(Items.LEATHER), bag, new ItemStack(Items.LEATHER),
				new ItemStack(Items.HOPPER), new ItemStack(Items.ENDER_CHEST), new ItemStack(Items.DISPENSER)));

		if (!craft(helper, input).isEmpty())
			helper.fail("the expert recipe must not accept a beginner bag");

		helper.succeed();
	}

	private static ItemStack craft(GameTestHelper helper, CraftingInput input)
	{
		Optional<RecipeHolder<?>> recipe = helper.getLevel().getRecipeManager()
				.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).map(holder -> holder);

		return recipe.map(holder -> ((Recipe<CraftingInput>) holder.value())
				.assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
	}
}

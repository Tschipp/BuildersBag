// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.neoforged.neoforge.common.Tags;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.BagUpgradeRecipe;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class ModRecipeProvider extends RecipeProvider
{
	private final CompletableFuture<HolderLookup.Provider> lookup;

	public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup)
	{
		super(output, lookup);
		this.lookup = lookup;
	}

	@Override
	protected void buildRecipes(RecipeOutput output)
	{
		Ingredient leather = Ingredient.of(Tags.Items.LEATHERS);
		Ingredient chest = Ingredient.of(Tags.Items.CHESTS_WOODEN);

		ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, beginnerBag())
				.pattern(" l ")
				.pattern("lcl")
				.pattern("slw")
				.define('l', leather)
				.define('c', chest)
				.define('s', Ingredient.fromValues(Stream.of(new Ingredient.TagValue(Tags.Items.STONES),
						new Ingredient.TagValue(ItemTags.STONE_CRAFTING_MATERIALS))))
				.define('w', ItemTags.PLANKS)
				.unlockedBy("has_leather", has(Tags.Items.LEATHERS))
				.save(output, Constants.id("bag"));

		upgrade(output, "regular", ModBagTypes.TIER_ONE,
				Map.of('l', leather, 's', Ingredient.of(Tags.Items.INGOTS_IRON), 'w', Ingredient.of(Tags.Items.INGOTS_GOLD)),
				" l ", "lbl", "slw");

		upgrade(output, "advanced", ModBagTypes.TIER_TWO,
				Map.of('l', leather, 'd', Ingredient.of(Tags.Items.GEMS_DIAMOND),
						's', Ingredient.of(Tags.Items.STORAGE_BLOCKS_IRON), 'w', Ingredient.of(Tags.Items.STORAGE_BLOCKS_GOLD)),
				" d ", "lbl", "slw");

		upgrade(output, "masterful", ModBagTypes.TIER_THREE,
				Map.of('l', leather, 'd', Ingredient.of(Items.CRAFTING_TABLE), 's', Ingredient.of(Items.PRISMARINE_SHARD),
						'c', chest, 'w', Ingredient.of(Tags.Items.ENDER_PEARLS)),
				" d ", "lbl", "scw");

		upgrade(output, "expert", ModBagTypes.TIER_FOUR,
				Map.of('l', leather, 'd', Ingredient.of(Tags.Items.STORAGE_BLOCKS_DIAMOND), 's', Ingredient.of(Items.HOPPER),
						'c', Ingredient.of(Tags.Items.CHESTS_ENDER), 'w', Ingredient.of(Items.DISPENSER)),
				" d ", "lbl", "scw");
	}

	private ItemStack beginnerBag()
	{
		return BagItem.create(bagType(ModBagTypes.TIER_ONE));
	}

	private Holder<BagType> bagType(ResourceKey<BagType> key)
	{
		return lookup.join().lookupOrThrow(BagType.REGISTRY).getOrThrow(key);
	}

	private void upgrade(RecipeOutput output, String name, ResourceKey<BagType> from, Map<Character, Ingredient> items,
			String... rows)
	{
		Map<Character, Ingredient> keys = new HashMap<>(items);
		keys.put('b', Ingredient.of(ModContent.BAG.get()));

		ResourceLocation id = Constants.id("bag_upgrade/" + name);
		AdvancementHolder advancement = output.advancement()
				.addCriterion("has_the_recipe", has(ModContent.BAG.get()))
				.rewards(AdvancementRewards.Builder.recipe(id))
				.requirements(AdvancementRequirements.Strategy.OR)
				.build(id.withPrefix("recipes/tools/"));

		output.accept(id, new BagUpgradeRecipe(ShapedRecipePattern.of(keys, rows), bagType(from), CraftingBookCategory.MISC),
				advancement);
	}
}

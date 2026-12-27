// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.compat.ChippedCompat;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.Arrays;
import java.util.List;

public record EquivalenceGroupModule(ResourceLocation recipeType, ModuleSettings settings) implements BagModule
{
	public static final MapCodec<EquivalenceGroupModule> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ResourceLocation.CODEC.fieldOf("recipe_type").forGetter(EquivalenceGroupModule::recipeType),
			ModuleSettings.CODEC.forGetter(EquivalenceGroupModule::settings)
	).apply(instance, EquivalenceGroupModule::new));

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return ModBagModuleTypes.EQUIVALENCE_GROUP.get();
	}

	/**
	 * One group per ingredient, not per recipe. A Chipped recipe is a whole workbench with one tag per palette, so
	 * merging them would let the alchemy bench turn diamond blocks into netherite.
	 */
	@Override
	public void addConversions(ConversionSink sink)
	{
		for (Recipe<?> recipe : sink.recipes(recipeType))
			for (Ingredient ingredient : ingredients(recipe))
				sink.addGroup(Arrays.stream(ingredient.getItems()).filter(BagSlots::isPlain).map(ItemStack::getItem).toList());
	}

	private static List<Ingredient> ingredients(Recipe<?> recipe)
	{
		return Platform.INSTANCE.isModLoaded(ChippedCompat.MOD_ID) ? ChippedCompat.ingredients(recipe)
				: recipe.getIngredients();
	}
}

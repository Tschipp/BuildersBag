// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.registry.ModBagModuleTypes;

public record RecipeTransformModule(ResourceLocation recipeType, ModuleSettings settings) implements BagModule
{
	public static final MapCodec<RecipeTransformModule> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ResourceLocation.CODEC.fieldOf("recipe_type").forGetter(RecipeTransformModule::recipeType),
			ModuleSettings.codec(8).forGetter(RecipeTransformModule::settings)
	).apply(instance, RecipeTransformModule::new));

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return ModBagModuleTypes.RECIPE_TRANSFORM.get();
	}

	@Override
	public void addConversions(ConversionSink sink)
	{
		for (Recipe<?> recipe : sink.recipes(recipeType))
			if (!recipe.isSpecial())
				sink.addConversion(recipe.getIngredients(), recipe.getResultItem(sink.registries()));
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Collection;
import java.util.List;

public interface ConversionSink
{
	/** Empty if the recipe type doesn't exist. */
	List<Recipe<?>> recipes(ResourceLocation recipeType);

	RegistryAccess registries();

	boolean isClient();

	default void addConversion(List<Ingredient> ingredients, ItemStack result)
	{
		addConversion(ingredients, result, 1);
	}

	void addConversion(List<Ingredient> ingredients, ItemStack result, int cost);

	/** Made from nothing but the module's internal budget. Not used as intermediary ingredients or shown in the wheel.*/
	void addCreation(ItemStack result, int cost);

	/** Every item converts 1:1 into every other, at a cost of 1 each. */
	void addGroup(Collection<Item> items);
}

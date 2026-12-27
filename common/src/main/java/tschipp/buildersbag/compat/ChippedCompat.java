// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import earth.terrarium.chipped.common.recipes.ChippedRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public final class ChippedCompat
{
	public static final String MOD_ID = "chipped";

	private ChippedCompat()
	{
	}

	/** Chipped's recipes have a list of their own and leave Recipe#getIngredients empty. */
	public static List<Ingredient> ingredients(Recipe<?> recipe)
	{
		return recipe instanceof ChippedRecipe workbench ? workbench.ingredients() : recipe.getIngredients();
	}
}

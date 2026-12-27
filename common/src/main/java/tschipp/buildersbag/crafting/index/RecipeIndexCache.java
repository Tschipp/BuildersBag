// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.index;

import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import tschipp.buildersbag.Constants;

/** Built on first use, since tag ingredients are empty until tags are bound. */
public final class RecipeIndexCache
{
	private static volatile Entry server;
	private static volatile Entry client;

	private RecipeIndexCache()
	{
	}

	public static RecipeIndex get(Level level)
	{
		RecipeManager manager = level.getRecipeManager();
		boolean isClient = level.isClientSide();
		Entry cached = isClient ? client : server;

		if (cached != null && cached.matches(manager))
			return cached.index();

		long start = System.nanoTime();
		RecipeIndex index = new RecipeIndexBuilder(manager, level.registryAccess(), isClient).build();
		Constants.LOG.debug("Built {} recipe index in {} ms: {} modules, {} conversions, {} groups, {} ingredient keys",
				isClient ? "client" : "server", (System.nanoTime() - start) / 1_000_000, index.moduleCount(),
				index.conversionCount(), index.groupCount(), index.keyCount());

		Entry rebuilt = new Entry(manager, manager.getRecipes().size(), index);
		if (isClient)
			client = rebuilt;
		else
			server = rebuilt;

		return index;
	}

	public static void invalidateServer()
	{
		server = null;
	}

	public static void invalidateClient()
	{
		client = null;
	}

	private record Entry(RecipeManager manager, int recipeCount, RecipeIndex index)
	{
		private boolean matches(RecipeManager other)
		{
			return manager == other && recipeCount == other.getRecipes().size();
		}
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import com.supermartijn642.rechiseled.api.chiseling.ChiselingBlockShape;
import com.supermartijn642.rechiseled.api.chiseling.ChiselingEntry;
import com.supermartijn642.rechiseled.api.chiseling.ChiselingRecipe;
import com.supermartijn642.rechiseled.api.chiseling.ChiselingRecipeManager;
import com.supermartijn642.rechiseled.api.chiseling.ItemWithWorth;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RechiseledCompat
{
	public static final String MOD_ID = "rechiseled";

	private RechiseledCompat()
	{
	}

	/** One group per recipe and worth, since groups have to be 1:1 and slabs are worth half. */
	public static List<List<Item>> groups(boolean client)
	{
		List<List<Item>> groups = new ArrayList<>();

		for (ChiselingRecipe recipe : ChiselingRecipeManager.get(client).getAllRecipes())
		{
			Map<Float, List<Item>> byWorth = new LinkedHashMap<>();
			for (ChiselingEntry entry : recipe.entries())
				for (ChiselingBlockShape shape : ChiselingBlockShape.values())
				{
					add(byWorth, entry.getRegularItem(shape));
					add(byWorth, entry.getConnectingItem(shape));
				}

			groups.addAll(byWorth.values());
		}

		return groups;
	}

	private static void add(Map<Float, List<Item>> byWorth, ItemWithWorth item)
	{
		if (item != null)
			byWorth.computeIfAbsent(item.worth(), worth -> new ArrayList<>()).add(item.item());
	}
}

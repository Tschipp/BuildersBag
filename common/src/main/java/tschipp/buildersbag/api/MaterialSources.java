// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class MaterialSources
{
	private static final Map<Item, MaterialSource> SOURCES = new ConcurrentHashMap<>();

	private MaterialSources()
	{
	}

	/** Call this on both sides, once the items exist. */
	public static void register(MaterialSource source, Item... items)
	{
		for (Item item : items)
			SOURCES.put(item, source);
	}

	@ApiStatus.Internal
	public static @Nullable MaterialSource of(ItemStack stack)
	{
		return SOURCES.get(stack.getItem());
	}
}

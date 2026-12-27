// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;
import tschipp.buildersbag.registry.ModContent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Components are replaced on every change, so a changed bag gets a new value.
 */
public final class BagStateCache<T>
{
	private final BiFunction<ItemStack, Level, T> builder;
	private final Map<Key, T> values;

	public BagStateCache(int size, BiFunction<ItemStack, Level, T> builder)
	{
		this.builder = builder;
		this.values = new LinkedHashMap<>(size, 0.75F, true)
		{
			@Override
			protected boolean removeEldestEntry(Map.Entry<Key, T> eldest)
			{
				return size() > size;
			}
		};
	}

	public synchronized T get(ItemStack bag, Level level)
	{
		return values.computeIfAbsent(Key.of(bag, RecipeIndexCache.get(level)), key -> builder.apply(bag, level));
	}

	public synchronized void clear()
	{
		values.clear();
	}

	private record Key(ItemStack bag, @Nullable Object contents, @Nullable Object states, @Nullable Object selected,
			@Nullable Object palette, RecipeIndex index)
	{
		static Key of(ItemStack bag, RecipeIndex index)
		{
			return new Key(bag, bag.get(DataComponents.CONTAINER), bag.get(ModContent.MODULE_STATES.get()),
					bag.get(ModContent.SELECTED_BLOCK.get()), bag.get(ModContent.PALETTE.get()), index);
		}

		@Override
		public boolean equals(Object other)
		{
			return other instanceof Key key && key.bag == bag && key.contents == contents && key.states == states
					&& key.selected == selected && key.palette == palette && key.index == index;
		}

		@Override
		public int hashCode()
		{
			int hash = System.identityHashCode(bag);
			hash = 31 * hash + System.identityHashCode(contents);
			hash = 31 * hash + System.identityHashCode(states);
			hash = 31 * hash + System.identityHashCode(selected);
			hash = 31 * hash + System.identityHashCode(palette);
			return 31 * hash + System.identityHashCode(index);
		}
	}
}

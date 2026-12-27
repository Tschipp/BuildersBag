// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.registry.ModContent;

import java.util.ArrayList;
import java.util.List;

public final class BagPalette
{
	private BagPalette()
	{
	}

	public static List<Holder<Item>> get(ItemStack bag)
	{
		return bag.getOrDefault(ModContent.PALETTE.get(), List.of());
	}

	public static void modify(ItemStack bag, Holder<Item> block, boolean add)
	{
		List<Holder<Item>> palette = new ArrayList<>(get(bag));
		int index = indexOf(palette, block.value());
		if (add == (index >= 0))
			return;

		if (add)
			palette.add(block);
		else
			palette.remove(index);

		if (palette.isEmpty())
			bag.remove(ModContent.PALETTE.get());
		else
			bag.set(ModContent.PALETTE.get(), List.copyOf(palette));
	}

	public static int indexOf(List<Holder<Item>> palette, Item item)
	{
		for (int index = 0; index < palette.size(); index++)
			if (palette.get(index).value() == item)
				return index;
		return -1;
	}

	public static int step(int size, int from, int direction)
	{
		if (from < 0)
			return direction > 0 ? 0 : size - 1;
		return Math.floorMod(from + Integer.signum(direction), size);
	}
}

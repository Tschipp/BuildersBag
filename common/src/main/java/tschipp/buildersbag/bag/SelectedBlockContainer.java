// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.registry.ModContent;

/** Only a marker: the menu copies the block in, it's never stored. */
public class SelectedBlockContainer extends BagBackedContainer
{
	public SelectedBlockContainer(ItemStack bag)
	{
		super(bag, NonNullList.of(ItemStack.EMPTY, toStack(bag)));
	}

	@Override
	protected void save()
	{
		ItemStack selected = items.get(0);
		if (selected.isEmpty())
			bag.remove(ModContent.SELECTED_BLOCK.get());
		else
			bag.set(ModContent.SELECTED_BLOCK.get(), selected.getItemHolder());
	}

	@Override
	protected Object storedValue()
	{
		return bag.get(ModContent.SELECTED_BLOCK.get());
	}

	@Override
	protected void read()
	{
		items.set(0, toStack(bag));
	}

	public static ItemStack toStack(ItemStack bag)
	{
		Holder<Item> selected = bag.get(ModContent.SELECTED_BLOCK.get());
		return selected == null ? ItemStack.EMPTY : new ItemStack(selected);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack)
	{
		return stack.getItem() instanceof BlockItem;
	}

	@Override
	public int getMaxStackSize()
	{
		return 1;
	}
}

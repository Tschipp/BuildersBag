// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.api.MaterialSources;
import tschipp.buildersbag.data.ModTags;

public class BagContainer extends BagBackedContainer
{
	public BagContainer(ItemStack bag)
	{
		super(bag, BagItem.getContents(bag));
	}

	@Override
	protected void save()
	{
		BagItem.setContents(bag, items);
	}

	@Override
	protected Object storedValue()
	{
		return bag.get(DataComponents.CONTAINER);
	}

	@Override
	protected void read()
	{
		NonNullList<ItemStack> current = BagItem.getContents(bag);
		for (int slot = 0; slot < items.size(); slot++)
			items.set(slot, slot < current.size() ? current.get(slot) : ItemStack.EMPTY);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack)
	{
		return accepts(stack);
	}

	public static boolean accepts(ItemStack stack)
	{
		return !(stack.getItem() instanceof BagItem) && !stack.is(ModTags.BAG_BLACKLIST);
	}

	public static boolean isSource(ItemStack stack)
	{
		return MaterialSources.of(stack) != null;
	}
}

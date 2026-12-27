// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public abstract class BagBackedContainer implements Container
{
	protected final ItemStack bag;
	protected final NonNullList<ItemStack> items;
	private Object seen;

	protected BagBackedContainer(ItemStack bag, NonNullList<ItemStack> items)
	{
		this.bag = bag;
		this.items = items;
		// Here, not on first access, or a change right after opening would go unnoticed.
		this.seen = storedValue();
	}

	protected abstract void save();

	/** Called from the constructor, so only use {@link #bag}. */
	protected abstract Object storedValue();

	protected abstract void read();

	protected final void refresh()
	{
		Object current = storedValue();
		if (current != seen)
			read();
		seen = current;
	}

	public ItemStack bag()
	{
		return bag;
	}

	@Override
	public int getContainerSize()
	{
		return items.size();
	}

	@Override
	public boolean isEmpty()
	{
		refresh();
		return items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot)
	{
		refresh();
		return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int slot, int amount)
	{
		refresh();
		ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
		if (!removed.isEmpty())
			setChanged();
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot)
	{
		refresh();
		ItemStack removed = ContainerHelper.takeItem(items, slot);
		setChanged();
		return removed;
	}

	@Override
	public void setItem(int slot, ItemStack stack)
	{
		if (slot < 0 || slot >= items.size())
			return;

		refresh();
		items.set(slot, stack);
		stack.limitSize(getMaxStackSize(stack));
		setChanged();
	}

	@Override
	public void setChanged()
	{
		refresh();
		save();
		seen = storedValue();
	}

	@Override
	public boolean stillValid(Player player)
	{
		return !bag.isEmpty();
	}

	@Override
	public void clearContent()
	{
		refresh();
		items.clear();
		setChanged();
	}
}

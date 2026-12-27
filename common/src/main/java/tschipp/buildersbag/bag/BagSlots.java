// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class BagSlots
{
	private BagSlots()
	{
	}

	/** Only plain stacks are used up as crafting material, or the others would lose their data. */
	public static boolean isPlain(ItemStack stack)
	{
		return stack.getComponentsPatch().isEmpty();
	}

	/** @return how much did not fit */
	public static int add(List<ItemStack> slots, ItemStack stack, int amount)
	{
		for (int slot = 0; slot < slots.size() && amount > 0; slot++)
		{
			ItemStack existing = slots.get(slot);
			int room = existing.getMaxStackSize() - existing.getCount();
			if (existing.isEmpty() || room <= 0 || !ItemStack.isSameItemSameComponents(existing, stack))
				continue;

			int added = Math.min(amount, room);
			existing.grow(added);
			amount -= added;
		}

		for (int slot = 0; slot < slots.size() && amount > 0; slot++)
		{
			if (!slots.get(slot).isEmpty())
				continue;

			int added = Math.min(amount, stack.getMaxStackSize());
			slots.set(slot, stack.copyWithCount(added));
			amount -= added;
		}

		return amount;
	}

	/** @return how much was not there to take */
	public static int remove(List<ItemStack> slots, ItemStack wanted, int amount)
	{
		for (int slot = 0; slot < slots.size() && amount > 0; slot++)
		{
			ItemStack stack = slots.get(slot);
			if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, wanted))
				continue;

			int taken = Math.min(amount, stack.getCount());
			stack.shrink(taken);
			amount -= taken;

			if (stack.isEmpty())
				slots.set(slot, ItemStack.EMPTY);
		}

		return amount;
	}

	public static void addStacks(List<ItemStack> stacks, ItemStack stack, int amount)
	{
		int size = stack.getMaxStackSize();
		for (; amount > 0; amount -= size)
			stacks.add(stack.copyWithCount(Math.min(amount, size)));
	}
}

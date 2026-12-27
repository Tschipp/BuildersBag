// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * @param name    the bag saves the stack under it, so it has to be unique within the module
 * @param accepts runs on both sides, so only use what the client knows too. Stack given is never empty.
 * @param damages for each 1 the module pays
 */
public record ModuleSlot(String name, Predicate<ItemStack> accepts, boolean required, int damages)
{
	public static final String TOOL = "tool";

	/** While this slot has no matching item, the module does nothing, even if it's switched on. */
	public static ModuleSlot required(String name, Predicate<ItemStack> accepts)
	{
		return new ModuleSlot(name, accepts, true, 0);
	}

	/** The module also works while this slot is empty, unless its {@link BagModule#budget} says otherwise. */
	public static ModuleSlot optional(String name, Predicate<ItemStack> accepts)
	{
		return new ModuleSlot(name, accepts, false, 0);
	}

	public ModuleSlot wornBy(int damages)
	{
		return new ModuleSlot(name, accepts, required, damages);
	}

	public boolean matches(ItemStack stack)
	{
		return !stack.isEmpty() && accepts.test(stack);
	}
}

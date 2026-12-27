// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleSlot;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;

/** Works on copies. Vanilla changes stacks in place, and doing that to a stored one would never sync. */
public class ModuleSlotsContainer extends BagBackedContainer
{
	private final ResourceKey<BagModule> module;
	private final List<ModuleSlot> slots;

	public ModuleSlotsContainer(ItemStack bag, ResourceKey<BagModule> module, List<ModuleSlot> slots)
	{
		super(bag, NonNullList.withSize(slots.size(), ItemStack.EMPTY));
		this.module = module;
		this.slots = slots;
		read();
	}

	public ResourceKey<BagModule> module()
	{
		return module;
	}

	@Override
	protected void save()
	{
		ModuleStates states = BagItem.getModuleStates(bag);
		ModuleState state = states.get(module);
		for (int slot = 0; slot < slots.size(); slot++)
			state = state.withSlot(slots.get(slot).name(), items.get(slot));
		bag.set(ModContent.MODULE_STATES.get(), states.with(module, state));
	}

	@Override
	protected Object storedValue()
	{
		return bag.get(ModContent.MODULE_STATES.get());
	}

	@Override
	protected void read()
	{
		ModuleState state = BagItem.getModuleStates(bag).get(module);
		for (int slot = 0; slot < slots.size(); slot++)
			items.set(slot, state.slot(slots.get(slot).name()).copy());
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack)
	{
		return slots.get(slot).matches(stack);
	}
}

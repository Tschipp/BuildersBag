// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.projecte;

import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage.EmcAction;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import moze_intel.projecte.api.proxy.IEMCProxy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSlot;
import tschipp.buildersbag.api.ModuleState;

import java.util.List;

public record ProjectEModule(ModuleSettings settings) implements BagModule
{
	public static final BagModuleType<ProjectEModule> TYPE = new BagModuleType<>(
			ModuleSettings.CODEC.xmap(ProjectEModule::new, ProjectEModule::settings));

	public static final String STAR = "star";

	private static final List<ModuleSlot> SLOTS = List.of(ModuleSlot.required(STAR, stack -> emcOf(stack) != null));

	@Override
	public BagModuleType<ProjectEModule> type()
	{
		return TYPE;
	}

	@Override
	public List<ModuleSlot> slots()
	{
		return SLOTS;
	}

	@Override
	public void addConversions(ConversionSink sink)
	{
		for (Item item : BuiltInRegistries.ITEM)
		{
			if (!(item instanceof BlockItem))
				continue;

			long emc = IEMCProxy.INSTANCE.getValue(item);
			if (emc > 0 && emc < UNLIMITED)
				sink.addCreation(new ItemStack(item), (int) emc);
		}
	}

	@Override
	public int budget(ModuleState state)
	{
		ItemStack star = state.slot(STAR);
		IItemEmcHolder emc = emcOf(star);
		return emc == null ? 0 : (int) Math.min(emc.getStoredEmc(star), UNLIMITED - 1);
	}

	@Override
	public ModuleState pay(ModuleState state, int cost, Level level)
	{
		ItemStack star = state.slot(STAR).copy();
		IItemEmcHolder emc = emcOf(star);
		if (emc != null)
			emc.extractEmc(star, cost, EmcAction.EXECUTE);
		return BagModule.super.pay(state, cost, level).withSlot(STAR, star);
	}

	private static @Nullable IItemEmcHolder emcOf(ItemStack stack)
	{
		return stack.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY);
	}
}

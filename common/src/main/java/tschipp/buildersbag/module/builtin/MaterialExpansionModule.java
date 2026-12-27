// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.List;

public record MaterialExpansionModule(ModuleSettings settings) implements BagModule
{
	public static final MapCodec<MaterialExpansionModule> CODEC = ModuleSettings.CODEC
			.validate(settings -> settings.tool().isPresent() ? DataResult.success(settings)
					: DataResult.error(() -> "A material_expansion module needs a tool, the item whose slots it adds"))
			.xmap(MaterialExpansionModule::new, MaterialExpansionModule::settings);

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return ModBagModuleTypes.MATERIAL_EXPANSION.get();
	}

	@Override
	public List<ItemStack> expansionSlots(ModuleState state)
	{
		return state.tool().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList();
	}

	@Override
	public ModuleState withExpansionSlots(ModuleState state, List<ItemStack> slots)
	{
		ItemStack container = state.tool().copy();
		container.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
		return state.withTool(container);
	}
}

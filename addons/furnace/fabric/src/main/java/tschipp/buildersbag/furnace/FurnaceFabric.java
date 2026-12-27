// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.furnace;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.api.BagModuleType;

import java.util.Objects;

public class FurnaceFabric implements ModInitializer
{
	@Override
	public void onInitialize()
	{
		FurnaceModule.fuelRules = new FurnaceModule.FuelRules()
		{
			@Override
			public int burnTime(ItemStack stack)
			{
				return Objects.requireNonNullElse(FuelRegistry.INSTANCE.get(stack.getItem()), 0);
			}

			@Override
			public ItemStack remainder(ItemStack stack)
			{
				return stack.getRecipeRemainder();
			}
		};

		Registry.register(BagModuleType.registry(), FurnaceAddon.id("furnace"), FurnaceModule.TYPE);
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, FurnaceAddon.id("heat"), FurnaceModule.Heat.TYPE);
	}
}

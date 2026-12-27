// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.furnace;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.client.ModuleRenderers;

@Mod(FurnaceAddon.MOD_ID)
public class FurnaceNeoForge
{
	public FurnaceNeoForge(IEventBus modBus)
	{
		FurnaceModule.fuelRules = new FurnaceModule.FuelRules()
		{
			@Override
			public int burnTime(ItemStack stack)
			{
				return stack.getBurnTime(RecipeType.SMELTING);
			}

			@Override
			public ItemStack remainder(ItemStack stack)
			{
				return stack.getCraftingRemainingItem();
			}
		};

		modBus.addListener(RegisterEvent.class, event ->
		{
			event.register(BagModuleType.REGISTRY, FurnaceAddon.id("furnace"), () -> FurnaceModule.TYPE);
			event.register(Registries.DATA_COMPONENT_TYPE, FurnaceAddon.id("heat"), () -> FurnaceModule.Heat.TYPE);
		});
	}

	@Mod(value = FurnaceAddon.MOD_ID, dist = Dist.CLIENT)
	public static class Client
	{
		public Client()
		{
			ModuleRenderers.register(() -> FurnaceModule.TYPE, new FurnaceRenderer());
		}
	}
}

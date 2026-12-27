// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.registry.ModBagModuleTypes;

public record BagModuleType<T extends BagModule>(MapCodec<T> codec)
{
	public static final ResourceKey<Registry<BagModuleType<? extends BagModule>>> REGISTRY =
			ResourceKey.createRegistryKey(Constants.id("bag_module_type"));

	public static Registry<BagModuleType<? extends BagModule>> registry()
	{
		return ModBagModuleTypes.REGISTRY;
	}
}

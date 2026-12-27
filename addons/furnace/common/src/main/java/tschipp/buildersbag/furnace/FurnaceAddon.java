// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.furnace;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import tschipp.buildersbag.api.BagModule;

public final class FurnaceAddon
{
	public static final String MOD_ID = "buildersbag_furnace";

	public static final ResourceKey<BagModule> FURNACE = ResourceKey.create(BagModule.REGISTRY, id("furnace"));

	private FurnaceAddon()
	{
	}

	static ResourceLocation id(String path)
	{
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}

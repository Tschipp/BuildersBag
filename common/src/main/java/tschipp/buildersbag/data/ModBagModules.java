// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.data;

import net.minecraft.resources.ResourceKey;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;

public class ModBagModules
{
	public static final ResourceKey<BagModule> CRAFTING = key("crafting");
	public static final ResourceKey<BagModule> STONECUTTING = key("stonecutting");
	public static final ResourceKey<BagModule> CHISELING = key("chiseling");
	public static final ResourceKey<BagModule> CHIPPED = key("chipped");
	public static final ResourceKey<BagModule> RECHISELED = key("rechiseled");
	public static final ResourceKey<BagModule> CHISEL_REBORN = key("chisel_reborn");
	public static final ResourceKey<BagModule> CHISELS_AND_BITS = key("chiselsandbits");
	public static final ResourceKey<BagModule> LITTLE_TILES = key("littletiles");
	public static final ResourceKey<BagModule> RANDOM = key("random");
	public static final ResourceKey<BagModule> PALETTE = key("palette");
	public static final ResourceKey<BagModule> SUPPLIER = key("supplier");

	private static ResourceKey<BagModule> key(String path)
	{
		return ResourceKey.create(BagModule.REGISTRY, Constants.id(path));
	}
}

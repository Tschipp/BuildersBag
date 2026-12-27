// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.data;

import net.minecraft.resources.ResourceKey;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagType;

public class ModBagTypes
{
	public static final ResourceKey<BagType> TIER_ONE = key("tier_one");
	public static final ResourceKey<BagType> TIER_TWO = key("tier_two");
	public static final ResourceKey<BagType> TIER_THREE = key("tier_three");
	public static final ResourceKey<BagType> TIER_FOUR = key("tier_four");
	public static final ResourceKey<BagType> TIER_FIVE = key("tier_five");

	private static ResourceKey<BagType> key(String path)
	{
		return ResourceKey.create(BagType.REGISTRY, Constants.id(path));
	}
}

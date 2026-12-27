// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;

public class ModTags
{
	public static final TagKey<Item> BAG_BLACKLIST = itemTag("bag_blacklist");

	public static final TagKey<Item> BIT_CHISELS = itemTag("bit_chisels");

	public static final TagKey<Item> ACCESSORIES_BACK_SLOT = backSlot("accessories", "back");

	public static final TagKey<Item> CURIOS_BACK_SLOT = backSlot("curios", "back");

	public static final TagKey<Item> TRINKETS_BACK_SLOT = backSlot("trinkets", "chest/back");

	/** Other mods can add to these. A module for tiers three to five has to go in all three. */
	public static final TagKey<BagModule> TIER_ONE = moduleTag("tier_one");
	public static final TagKey<BagModule> TIER_TWO = moduleTag("tier_two");
	public static final TagKey<BagModule> TIER_THREE = moduleTag("tier_three");
	public static final TagKey<BagModule> TIER_FOUR = moduleTag("tier_four");
	public static final TagKey<BagModule> TIER_FIVE = moduleTag("tier_five");

	public static final TagKey<BagModule> CHISELING = moduleTag("chiseling");

	private static TagKey<Item> itemTag(String path)
	{
		return TagKey.create(Registries.ITEM, Constants.id(path));
	}

	private static TagKey<Item> backSlot(String mod, String path)
	{
		return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(mod, path));
	}

	private static TagKey<BagModule> moduleTag(String path)
	{
		return TagKey.create(BagModule.REGISTRY, Constants.id(path));
	}
}

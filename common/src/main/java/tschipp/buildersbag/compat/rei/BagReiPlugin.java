// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat.rei;

import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.common.plugins.REIServerPlugin;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.registry.ModContent;

/** Despite its name, runs on both sides. */
public class BagReiPlugin implements REIServerPlugin
{
	@Override
	public void registerItemComparators(ItemComparatorRegistry registry)
	{
		registry.register((context, stack) -> BagItem.getTypeKey(stack).hashCode(), ModContent.BAG.get());
	}
}

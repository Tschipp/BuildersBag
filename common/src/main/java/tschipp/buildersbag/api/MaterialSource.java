// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Makes an item in one of a bag's normal slots provide other items.
 * All data must be kept on the stack so it is saved and synced.
 */
public interface MaterialSource
{
	int UNLIMITED = BagModule.UNLIMITED;

	/** Called often, so it should be fast. Must not change {@code source}. */
	void addMaterials(ItemStack source, Level level, Sink sink);

	default int budget(ItemStack source, Level level)
	{
		return UNLIMITED;
	}

	/**
	 * Needs to be the same on client and server.
	 *
	 * @param source may be changed and returned
	 * @param taken  may be more than one stack's worth. Always plain, so leave stacks with components of their own
	 *               alone.
	 */
	ItemStack take(ItemStack source, ItemStack taken, Level level);

	interface Sink
	{
		/** Free items. Stacks with components of their own are skipped. */
		void add(ItemStack items);

		/** Items made when they're needed. {@code cost} is per item. */
		void add(Item item, int count, int cost);
	}
}

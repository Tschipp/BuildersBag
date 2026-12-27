// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public interface WornBags
{
	WornBags NONE = new WornBags()
	{
		@Override
		public Optional<BagLocation> find(Player player)
		{
			return Optional.empty();
		}

		@Override
		public ItemStack read(Player player, String slot, int index)
		{
			return ItemStack.EMPTY;
		}
	};

	Optional<BagLocation> find(Player player);

	/** Has to be the actual stack and read fresh every time, since the menu compares the bag by identity. */
	ItemStack read(Player player, String slot, int index);
}

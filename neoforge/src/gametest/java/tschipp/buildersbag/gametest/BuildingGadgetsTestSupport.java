// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.direwolf20.buildinggadgets2.util.BuildingUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.WornBags;

import java.util.List;

final class BuildingGadgetsTestSupport
{
	static final String MOD_ID = "buildinggadgets2";

	private BuildingGadgetsTestSupport()
	{
	}

	static boolean placeOne(Player player, ItemStack needed)
	{
		try (var ignored = TestSupport.swapWornBags(WornBags.NONE))
		{
			return placeOneWearing(player, needed);
		}
	}

	static boolean placeOneWearing(Player player, ItemStack needed)
	{
		if (!BuildingUtils.removeStacksFromInventory(player, List.of(needed.copy()), true, null, null))
			return false;

		BuildingUtils.removeStacksFromInventory(player, List.of(needed.copy()), false, null, null);
		return true;
	}

	static int count(Player player, ItemStack item)
	{
		try (var ignored = TestSupport.swapWornBags(WornBags.NONE))
		{
			return BuildingUtils.countItemStacks(player, item);
		}
	}

	static void refund(Player player, ItemStack returned)
	{
		try (var ignored = TestSupport.swapWornBags(WornBags.NONE))
		{
			BuildingUtils.giveItemToPlayer(player, returned.copy(), null, null);
		}
	}
}

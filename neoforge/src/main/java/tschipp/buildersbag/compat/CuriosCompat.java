// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.bag.WornBags;

import java.util.Optional;

public final class CuriosCompat implements WornBags
{
	public static final String MOD_ID = "curios";

	private CuriosCompat()
	{
	}

	public static void init()
	{
		PlayerBags.setWornSlots(new CuriosCompat());
	}

	@Override
	public Optional<BagLocation> find(Player player)
	{
		return CuriosApi.getCuriosInventory(player)
				.flatMap(inventory -> inventory.findFirstCurio(stack -> stack.getItem() instanceof BagItem))
				.map(result -> BagLocation.ofAccessory(result.slotContext().identifier(), result.slotContext().index()));
	}

	@Override
	public ItemStack read(Player player, String slot, int index)
	{
		return CuriosApi.getCuriosInventory(player)
				.flatMap(inventory -> inventory.getStacksHandler(slot))
				.filter(handler -> index < handler.getSlots())
				.map(handler -> handler.getStacks().getStackInSlot(index))
				.orElse(ItemStack.EMPTY);
	}
}

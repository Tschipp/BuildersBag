// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import dev.emi.trinkets.api.SlotType;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.bag.WornBags;

import java.util.Map;
import java.util.Optional;

public final class TrinketsCompat implements WornBags
{
	public static final String MOD_ID = "trinkets";

	private TrinketsCompat()
	{
	}

	public static void init()
	{
		PlayerBags.setWornSlots(new TrinketsCompat());
	}

	@Override
	public Optional<BagLocation> find(Player player)
	{
		return TrinketsApi.getTrinketComponent(player)
				.map(component -> component.getEquipped(stack -> stack.getItem() instanceof BagItem))
				.flatMap(bags -> bags.stream().findFirst())
				.map(Tuple::getA)
				.map(reference ->
				{
					SlotType type = reference.inventory().getSlotType();
					return BagLocation.ofAccessory(type.getGroup() + "/" + type.getName(), reference.index());
				});
	}

	@Override
	public ItemStack read(Player player, String slot, int index)
	{
		int split = slot.indexOf('/');
		if (split < 0)
			return ItemStack.EMPTY;

		String group = slot.substring(0, split);
		String name = slot.substring(split + 1);

		return TrinketsApi.getTrinketComponent(player)
				.map(component -> component.getInventory().getOrDefault(group, Map.of()).get(name))
				.filter(inventory -> index < inventory.getContainerSize())
				.map(inventory -> inventory.getItem(index))
				.orElse(ItemStack.EMPTY);
	}
}

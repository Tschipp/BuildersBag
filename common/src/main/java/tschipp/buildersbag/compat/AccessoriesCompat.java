// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.bag.WornBags;
import tschipp.buildersbag.registry.ModContent;

import java.util.Optional;

public final class AccessoriesCompat implements WornBags
{
	public static final String MOD_ID = "accessories";

	private AccessoriesCompat()
	{
	}

	public static void init()
	{
		PlayerBags.setWornSlots(new AccessoriesCompat());
	}

	public static void registerAccessory()
	{
		AccessoriesAPI.registerAccessory(ModContent.BAG.get(), new Accessory()
		{
			/** Right-click opens the bag instead. */
			@Override
			public boolean canEquipFromUse(ItemStack stack)
			{
				return false;
			}
		});
	}

	@Override
	public Optional<BagLocation> find(Player player)
	{
		return AccessoriesCapability.getOptionally(player)
				.map(capability -> capability.getFirstEquipped(stack -> stack.getItem() instanceof BagItem))
				.map(entry -> BagLocation.ofAccessory(entry.reference().slotName(), entry.reference().slot()));
	}

	@Override
	public ItemStack read(Player player, String slot, int index)
	{
		return SlotReference.of(player, slot, index).getStack();
	}
}

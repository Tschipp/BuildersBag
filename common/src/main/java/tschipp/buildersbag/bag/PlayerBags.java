// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.crafting.BagCraftingContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PlayerBags
{
	private static WornBags wornSlots = WornBags.NONE;

	private PlayerBags()
	{
	}

	public static ItemStack held(Player player)
	{
		for (InteractionHand hand : InteractionHand.values())
			if (BagItem.isUsable(player.getItemInHand(hand)))
				return player.getItemInHand(hand);

		return ItemStack.EMPTY;
	}

	public static Optional<BagLocation> worn(Player player)
	{
		return wornSlots.find(player);
	}

	/** Hands first, unlike {@link #carried}, since you select on the bag you're holding. */
	public static ItemStack forSelection(Player player)
	{
		ItemStack held = held(player);
		return held.isEmpty() ? worn(player).map(location -> location.resolve(player)).orElse(ItemStack.EMPTY) : held;
	}

	/** Worn first, since a bag in hand can just be right-clicked. */
	public static Optional<BagLocation> carried(Player player)
	{
		Optional<BagLocation> worn = worn(player);
		if (worn.isPresent())
			return worn;

		for (InteractionHand hand : InteractionHand.values())
			if (player.getItemInHand(hand).getItem() instanceof BagItem)
				return Optional.of(BagLocation.ofHand(hand));

		return Optional.empty();
	}

	public static List<ItemStack> all(Player player)
	{
		Inventory inventory = player.getInventory();
		List<ItemStack> found = new ArrayList<>();

		for (int slot = 0; slot < inventory.getContainerSize(); slot++)
			if (BagItem.isUsable(inventory.getItem(slot)))
				found.add(inventory.getItem(slot));

		worn(player).map(location -> location.resolve(player)).filter(BagItem::isUsable).ifPresent(found::add);

		return found;
	}

	public static List<BagCraftingContext> suppliers(Player player)
	{
		return all(player).stream().flatMap(bag -> BagCraftingContext.ofSupplier(bag, player.level()).stream()).toList();
	}

	public static WornBags wornSlots()
	{
		return wornSlots;
	}

	public static void setWornSlots(WornBags slots)
	{
		wornSlots = slots;
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public record BagLocation(InteractionHand hand, String accessorySlot, int accessoryIndex)
{
	public static final StreamCodec<RegistryFriendlyByteBuf, BagLocation> STREAM_CODEC = StreamCodec.of(
			(buffer, location) ->
			{
				buffer.writeEnum(location.hand());
				buffer.writeUtf(location.accessorySlot());
				buffer.writeVarInt(location.accessoryIndex());
			},
			buffer -> new BagLocation(buffer.readEnum(InteractionHand.class), buffer.readUtf(), buffer.readVarInt()));

	public static BagLocation ofHand(InteractionHand hand)
	{
		return new BagLocation(hand, "", -1);
	}

	public static BagLocation ofAccessory(String slot, int index)
	{
		return new BagLocation(InteractionHand.MAIN_HAND, slot, index);
	}

	public boolean isAccessory()
	{
		return accessoryIndex >= 0;
	}

	public ItemStack resolve(Player player)
	{
		return isAccessory() ? PlayerBags.wornSlots().read(player, accessorySlot, accessoryIndex)
				: player.getItemInHand(hand);
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.networking.serverbound;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.networking.PacketBase;
import tschipp.buildersbag.registry.ModContent;

import java.util.Optional;

public record ServerboundSelectBlockPacket(Optional<Holder<Item>> block) implements PacketBase
{
	public static final Type<ServerboundSelectBlockPacket> TYPE = new Type<>(Constants.PACKET_ID_SELECT_BLOCK);

	public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundSelectBlockPacket> CODEC =
			ByteBufCodecs.optional(ByteBufCodecs.holderRegistry(Registries.ITEM))
					.map(ServerboundSelectBlockPacket::new, ServerboundSelectBlockPacket::block);

	@Override
	public Type<? extends PacketBase> type()
	{
		return TYPE;
	}

	@Override
	public void handle(Player player)
	{
		if (block.isPresent() && !(block.get().value() instanceof BlockItem))
			return;

		ItemStack bag = PlayerBags.forSelection(player);
		if (bag.isEmpty())
			return;

		if (block.isPresent())
			bag.set(ModContent.SELECTED_BLOCK.get(), block.get());
		else
			bag.remove(ModContent.SELECTED_BLOCK.get());
	}
}

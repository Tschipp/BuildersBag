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
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.networking.PacketBase;

public record ServerboundModifyPalettePacket(Holder<Item> block, boolean add) implements PacketBase
{
	public static final Type<ServerboundModifyPalettePacket> TYPE = new Type<>(Constants.PACKET_ID_MODIFY_PALETTE);

	public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundModifyPalettePacket> CODEC = StreamCodec.composite(
			ByteBufCodecs.holderRegistry(Registries.ITEM), ServerboundModifyPalettePacket::block,
			ByteBufCodecs.BOOL, ServerboundModifyPalettePacket::add,
			ServerboundModifyPalettePacket::new);

	@Override
	public Type<? extends PacketBase> type()
	{
		return TYPE;
	}

	@Override
	public void handle(Player player)
	{
		if (!(block.value() instanceof BlockItem))
			return;

		ItemStack bag = PlayerBags.forSelection(player);
		if (!bag.isEmpty())
			BagPalette.modify(bag, block, add);
	}
}

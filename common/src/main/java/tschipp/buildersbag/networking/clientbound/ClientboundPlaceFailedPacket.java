// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.networking.clientbound;

import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.networking.PacketBase;

public record ClientboundPlaceFailedPacket(Reason reason, ItemStack item) implements PacketBase
{
	public static final Type<ClientboundPlaceFailedPacket> TYPE = new Type<>(Constants.PACKET_ID_PLACE_FAILED);

	public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundPlaceFailedPacket> CODEC = StreamCodec.composite(
			ByteBufCodecs.idMapper(ByIdMap.continuous(Reason::ordinal, Reason.values(), ByIdMap.OutOfBoundsStrategy.ZERO),
					Reason::ordinal), ClientboundPlaceFailedPacket::reason,
			ItemStack.OPTIONAL_STREAM_CODEC, ClientboundPlaceFailedPacket::item,
			ClientboundPlaceFailedPacket::new);

	@Override
	public Type<? extends PacketBase> type()
	{
		return TYPE;
	}

	@Override
	public void handle(Player player)
	{
		player.displayClientMessage(Component.translatable(reason.translationKey(), item.getHoverName())
				.withStyle(ChatFormatting.RED), true);

		if (Constants.CLIENT_CONFIG.sounds.playFailSounds)
			player.playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5F, 0.1F);
	}

	public enum Reason
	{
		CANNOT_PLACE("buildersbag.cantplace"),
		NOT_ENOUGH_MATERIALS("buildersbag.nomaterials"),
		NO_BLOCK_SELECTED("buildersbag.noblock");

		private final String translationKey;

		Reason(String translationKey)
		{
			this.translationKey = translationKey;
		}

		public String translationKey()
		{
			return translationKey;
		}
	}
}

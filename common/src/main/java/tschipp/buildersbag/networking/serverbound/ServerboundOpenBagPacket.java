// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.networking.serverbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.networking.PacketBase;
import tschipp.buildersbag.platform.Platform;

public record ServerboundOpenBagPacket() implements PacketBase
{
	public static final Type<ServerboundOpenBagPacket> TYPE = new Type<>(Constants.PACKET_ID_OPEN_BAG);

	public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundOpenBagPacket> CODEC =
			StreamCodec.unit(new ServerboundOpenBagPacket());

	@Override
	public Type<? extends PacketBase> type()
	{
		return TYPE;
	}

	@Override
	public void handle(Player player)
	{
		if (!(player instanceof ServerPlayer serverPlayer))
			return;

		PlayerBags.carried(serverPlayer).ifPresent(location -> Platform.INSTANCE.openBagMenu(serverPlayer, location));
	}
}

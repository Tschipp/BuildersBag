// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.networking;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

public interface PacketBase extends CustomPacketPayload
{
	/** Runs on the main thread. {@code player} is the sender, or the local player for clientbound packets. */
	void handle(Player player);
}

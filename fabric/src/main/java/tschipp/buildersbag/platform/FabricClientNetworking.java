// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import tschipp.buildersbag.networking.PacketBase;

@Environment(EnvType.CLIENT)
public class FabricClientNetworking
{
	public static void sendToServer(PacketBase packet)
	{
		ClientPlayNetworking.send(packet);
	}

	public static <T extends PacketBase> void registerReceiver(CustomPacketPayload.Type<T> type)
	{
		ClientPlayNetworking.registerGlobalReceiver(type, (packet, context) -> packet.handle(context.player()));
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.keybinds;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;
import tschipp.buildersbag.client.wheel.SelectionWheelScreen;
import tschipp.buildersbag.networking.serverbound.ServerboundOpenBagPacket;
import tschipp.buildersbag.platform.Platform;

import java.util.List;

public class ModKeybinds
{
	public static final String CATEGORY = "key.buildersbag.category";

	public static final KeyMapping OPEN_BAG = new KeyMapping("key.buildersbag.open.desc", GLFW.GLFW_KEY_B, CATEGORY);

	public static final KeyMapping WHEEL = new KeyMapping("key.buildersbag.wheel.desc", GLFW.GLFW_KEY_LEFT_ALT, CATEGORY);

	public static final List<KeyMapping> ALL = List.of(OPEN_BAG, WHEEL);

	public static void onClientTick(LocalPlayer player)
	{
		if (player == null)
			return;

		boolean open = false;
		while (OPEN_BAG.consumeClick())
			open = true;

		if (open)
			Platform.INSTANCE.sendPacketToServer(new ServerboundOpenBagPacket());

		boolean wheel = false;
		while (WHEEL.consumeClick())
			wheel = true;

		if (wheel)
			SelectionWheelScreen.tryOpen(Minecraft.getInstance());
	}
}

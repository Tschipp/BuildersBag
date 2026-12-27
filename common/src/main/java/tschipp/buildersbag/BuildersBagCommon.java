// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import tschipp.buildersbag.compat.AccessoriesCompat;
import tschipp.buildersbag.compat.LinearCompat;
import tschipp.buildersbag.config.ConfigLoader;
import tschipp.buildersbag.networking.clientbound.ClientboundPlaceFailedPacket;
import tschipp.buildersbag.networking.serverbound.ServerboundModifyPalettePacket;
import tschipp.buildersbag.networking.serverbound.ServerboundOpenBagPacket;
import tschipp.buildersbag.networking.serverbound.ServerboundSelectBlockPacket;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModBagModuleTypes;
import tschipp.buildersbag.registry.ModContent;

public class BuildersBagCommon
{
	public static void init()
	{
		ModBagModuleTypes.init();
		ModContent.init();

		ConfigLoader.registerConfig(Constants.SERVER_CONFIG);
		ConfigLoader.registerConfig(Constants.CLIENT_CONFIG);

		Platform.INSTANCE.registerServerboundPacket(ServerboundOpenBagPacket.TYPE, ServerboundOpenBagPacket.CODEC);
		Platform.INSTANCE.registerServerboundPacket(ServerboundSelectBlockPacket.TYPE, ServerboundSelectBlockPacket.CODEC);
		Platform.INSTANCE.registerServerboundPacket(ServerboundModifyPalettePacket.TYPE,
				ServerboundModifyPalettePacket.CODEC);
		Platform.INSTANCE.registerClientboundPacket(ClientboundPlaceFailedPacket.TYPE, ClientboundPlaceFailedPacket.CODEC);

		if (Platform.INSTANCE.isModLoaded(AccessoriesCompat.MOD_ID))
			AccessoriesCompat.init();
		if (Platform.INSTANCE.isModLoaded(LinearCompat.MOD_ID))
			LinearCompat.init();
	}

	public static void afterRegistration()
	{
		if (Platform.INSTANCE.isModLoaded(AccessoriesCompat.MOD_ID))
			AccessoriesCompat.registerAccessory();
	}
}

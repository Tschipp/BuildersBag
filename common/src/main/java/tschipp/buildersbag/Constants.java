// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tschipp.buildersbag.config.BuildersBagConfig;

public class Constants
{
	public static final String MOD_ID = "buildersbag";
	public static final String MOD_NAME = "Builder's Bag";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

	public static final BuildersBagConfig.Server SERVER_CONFIG = new BuildersBagConfig.Server();
	public static final BuildersBagConfig.Client CLIENT_CONFIG = new BuildersBagConfig.Client();

	public static final ResourceLocation PACKET_ID_OPEN_BAG = id("open_bag");
	public static final ResourceLocation PACKET_ID_PLACE_FAILED = id("place_failed");
	public static final ResourceLocation PACKET_ID_SELECT_BLOCK = id("select_block");
	public static final ResourceLocation PACKET_ID_MODIFY_PALETTE = id("modify_palette");

	public static ResourceLocation id(String path)
	{
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}

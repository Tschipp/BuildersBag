// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config;

import tschipp.buildersbag.config.annotations.Category;
import tschipp.buildersbag.config.annotations.Config;
import tschipp.buildersbag.config.annotations.Property;

public class BuildersBagConfig
{
	@Config("buildersbag-server")
	public static class Server
	{
		@Property(type = PropertyType.CATEGORY, description = "Crafting settings")
		public Crafting crafting = new Crafting();

		@Category(value = "crafting", translation = "buildersbag.category.crafting")
		public static class Crafting
		{
			@Property(type = PropertyType.INT, min = 100, max = 1000000, description = """
					How many steps the bag may take to find a way to craft something. Only raise this if it fails to \
					craft blocks it has the materials for, which can happen in large modpacks.""")
			public int plannerNodeBudget = 20000;

			@Property(type = PropertyType.INT, min = 1, max = 1000, description = """
					How many milliseconds the bag may take to find a way to craft something, even if it has \
					steps left.""")
			public int plannerTimeBudgetMs = 50;
		}
	}

	@Config("buildersbag-client")
	public static class Client
	{
		@Property(type = PropertyType.CATEGORY, description = "Sound settings")
		public Sounds sounds = new Sounds();

		@Category(value = "sounds", translation = "buildersbag.category.sounds")
		public static class Sounds
		{
			@Property(type = PropertyType.BOOLEAN, description = "Play a sound when the bag cannot place what you asked for")
			public boolean playFailSounds = true;

			@Property(type = PropertyType.BOOLEAN, description = "Play a sound when picking a block with the bag")
			public boolean playPickBlockSounds = true;
		}

		@Property(type = PropertyType.CATEGORY, description = "Performance settings")
		public Performance performance = new Performance();

		@Category(value = "performance", translation = "buildersbag.category.performance")
		public static class Performance
		{
			@Property(type = PropertyType.INT, min = 1, max = 100, description = """
					How many milliseconds per frame may go into counting blocks for other mods' previews, like \
					those of Building Gadgets. Lower it if previews cause lag, raise it if their counts take \
					too long to update.""")
			public int builderToolPreviewBudgetMs = 4;
		}
	}
}

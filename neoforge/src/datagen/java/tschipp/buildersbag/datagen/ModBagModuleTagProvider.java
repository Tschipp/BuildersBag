// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import tschipp.buildersbag.api.BagModule;

import java.util.concurrent.CompletableFuture;

public class ModBagModuleTagProvider extends TagsProvider<BagModule>
{
	public ModBagModuleTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup)
	{
		super(output, BagModule.REGISTRY, lookup);
	}

	@Override
	protected void addTags(HolderLookup.Provider provider)
	{
		ModDatapackEntries.MODULE_TAGS.forEach((tag, modules) ->
		{
			TagAppender<BagModule> appender = tag(tag);
			for (ResourceKey<BagModule> module : modules)
				appender.add(module);
		});
	}

	@Override
	public String getName()
	{
		return "Builder's Bag Module Tags";
	}
}

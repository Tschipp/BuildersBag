// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import tschipp.buildersbag.Constants;

public class ModItemModelProvider extends ItemModelProvider
{
	public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper)
	{
		super(output, Constants.MOD_ID, existingFileHelper);
	}

	@Override
	protected void registerModels()
	{
		// "item/" has to be written out, ItemModelProvider only adds it to paths without a slash.
		for (int tier = 1; tier <= 5; tier++)
			withExistingParent("item/bag/tier_" + tier, mcLoc("item/generated"))
					.texture("layer0", modLoc("item/tier_" + tier));

		withExistingParent("bag", mcLoc("item/generated"))
				.texture("layer0", modLoc("item/tier_1"));
	}

	@Override
	public String getName()
	{
		return "Builder's Bag Item Models";
	}
}

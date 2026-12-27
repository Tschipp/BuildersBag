// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.registry.ModContent;

@JeiPlugin
public class BagJeiPlugin implements IModPlugin
{
	private static final ResourceLocation UID = Constants.id("bags");

	@Override
	public ResourceLocation getPluginUid()
	{
		return UID;
	}

	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration)
	{
		registration.registerSubtypeInterpreter(ModContent.BAG.get(), new ISubtypeInterpreter<>()
		{
			@Override
			public Object getSubtypeData(ItemStack stack, UidContext context)
			{
				return BagItem.getTypeKey(stack).orElse(null);
			}

			@Override
			@SuppressWarnings("deprecation")
			public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context)
			{
				return BagItem.getTypeKey(stack).map(key -> key.location().toString()).orElse("");
			}
		});
	}
}

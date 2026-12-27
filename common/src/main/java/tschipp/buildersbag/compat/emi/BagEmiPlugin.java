// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.registry.ModContent;

@EmiEntrypoint
public class BagEmiPlugin implements EmiPlugin
{
	@Override
	public void register(EmiRegistry registry)
	{
		registry.setDefaultComparison(EmiStack.of(ModContent.BAG.get()),
				Comparison.compareData(stack -> BagItem.getTypeKey(stack.getItemStack())));
	}
}

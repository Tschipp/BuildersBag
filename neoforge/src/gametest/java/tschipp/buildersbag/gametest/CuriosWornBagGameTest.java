// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.compat.AccessoriesCompat;
import tschipp.buildersbag.compat.CuriosCompat;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;

/** Only does something with {@code -Pdev_worn_slot_mod=curios}, otherwise Accessories is used and this just passes. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CuriosWornBagGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInTheCuriosBackSlotIsFoundAndResolved(GameTestHelper helper)
	{
		if (!ModList.get().isLoaded(CuriosCompat.MOD_ID) || ModList.get().isLoaded(AccessoriesCompat.MOD_ID))
		{
			Constants.LOG.info("Curios is not this runtime's slot mod; skipping the Curios worn-bag test");
			helper.succeed();
			return;
		}

		String failure = CuriosTestSupport.wearAndFind(helper);
		if (failure != null)
			helper.fail(failure);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagWornInCuriosSuppliesBuildingGadgets(GameTestHelper helper)
	{
		if (!ModList.get().isLoaded(CuriosCompat.MOD_ID) || ModList.get().isLoaded(AccessoriesCompat.MOD_ID)
				|| !ModList.get().isLoaded(BuildingGadgetsTestSupport.MOD_ID))
		{
			Constants.LOG.info("Curios and Building Gadgets 2 are not both installed; skipping the worn-supply test");
			helper.succeed();
			return;
		}

		String failure = CuriosTestSupport.wearAndSupply(helper);
		if (failure != null)
			helper.fail(failure);
		helper.succeed();
	}
}

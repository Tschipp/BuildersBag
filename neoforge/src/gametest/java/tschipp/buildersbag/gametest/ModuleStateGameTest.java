// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModuleStateGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aFreshBagHasEverythingOff(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		ModuleStates states = BagItem.getModuleStates(bag);

		var modules = bagType(helper).availableModules();
		if (modules.isEmpty())
			helper.fail("the top tier lists no modules, so there is nothing to check");

		for (var module : modules)
			if (states.isEnabled(module.key()))
				helper.fail(module.key().location() + " should start switched off");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void writingAToolLeavesTheModuleOn(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		enable(bag, ModBagModules.STONECUTTING);

		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(ModBagModules.STONECUTTING,
				states.get(ModBagModules.STONECUTTING).withTool(new ItemStack(Items.STONECUTTER))));

		if (!BagItem.getModuleStates(bag).isEnabled(ModBagModules.STONECUTTING))
			helper.fail("writing a tool must not turn the module off");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void switchingOffAgainSticks(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		enable(bag, ModBagModules.CRAFTING);

		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(ModBagModules.CRAFTING,
				states.get(ModBagModules.CRAFTING).withEnabled(false)));

		if (BagItem.getModuleStates(bag).isEnabled(ModBagModules.CRAFTING))
			helper.fail("switching a module back off has to stick");

		helper.succeed();
	}

	private static BagType bagType(GameTestHelper helper)
	{
		return helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getOrThrow(ModBagTypes.TIER_FIVE);
	}
}

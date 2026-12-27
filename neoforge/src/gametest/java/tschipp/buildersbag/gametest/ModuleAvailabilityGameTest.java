// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.List;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.module;

/** The first test uses its own registry, since all the real modules' mods are installed here. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModuleAvailabilityGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aModuleForAMissingModIsLeftOut(GameTestHelper helper)
	{
		ResourceKey<BagModule> always = key("always");
		ResourceKey<BagModule> installed = key("installed");
		ResourceKey<BagModule> missing = key("missing");

		MappedRegistry<BagModule> registry = new MappedRegistry<>(BagModule.REGISTRY, Lifecycle.stable());
		registry.register(always, module(Optional.empty()), RegistrationInfo.BUILT_IN);
		registry.register(installed, module(Optional.of(Constants.MOD_ID)), RegistrationInfo.BUILT_IN);
		registry.register(missing, module(Optional.of("buildersbag_no_such_mod")), RegistrationInfo.BUILT_IN);

		BagType type = new BagType(9, HolderSet.direct(registry::getHolderOrThrow, missing, always, installed),
				Optional.empty(), Constants.id("item/bag"), Component.literal("test"), 0);

		List<ResourceKey<BagModule>> shown = type.availableModules().stream()
				.map(Holder.Reference::key)
				.toList();

		if (!shown.equals(List.of(always, installed)))
			helper.fail("expected only the modules whose mod is installed, in the bag's own order, got " + shown);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void everyShippedModuleIsAvailableWithItsModInstalled(GameTestHelper helper)
	{
		Registry<BagModule> registry = helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY);
		BagType type = helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getOrThrow(ModBagTypes.TIER_FIVE);

		int listed = type.modules().size();
		int shown = type.availableModules().size();
		if (listed == 0)
			helper.fail("the top tier lists no modules at all, so there is nothing to check");
		if (shown != listed)
			helper.fail("expected all " + listed + " modules of the top tier, got " + shown);

		int chiselMods = registry.getOrThrow(ModBagModules.CHISELING).parts().size();
		if (chiselMods != 3)
			helper.fail("expected Chiseling to cover all three chisel mods, covers " + chiselMods);

		helper.succeed();
	}

	private static ResourceKey<BagModule> key(String path)
	{
		return ResourceKey.create(BagModule.REGISTRY, Constants.id("test_" + path));
	}
}

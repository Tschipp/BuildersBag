// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.RegistrySynchronization;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.furnace.FurnaceAddon;
import tschipp.buildersbag.projecte.ProjectEAddon;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.module;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModuleTagGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void tagsExpandInPlaceAndInOrder(GameTestHelper helper)
	{
		ResourceKey<BagModule> first = key("first");
		ResourceKey<BagModule> missingMod = key("missing_mod");
		ResourceKey<BagModule> second = key("second");
		TagKey<BagModule> tag = TagKey.create(BagModule.REGISTRY, Constants.id("test_tag"));
		TagKey<BagModule> undefinedTag = TagKey.create(BagModule.REGISTRY, Constants.id("test_undefined"));

		MappedRegistry<BagModule> registry = new MappedRegistry<>(BagModule.REGISTRY, Lifecycle.stable());
		Holder.Reference<BagModule> firstHolder = registry.register(first, module(Optional.empty()),
				RegistrationInfo.BUILT_IN);
		Holder.Reference<BagModule> missingHolder = registry.register(missingMod,
				module(Optional.of("buildersbag_no_such_mod")), RegistrationInfo.BUILT_IN);
		Holder.Reference<BagModule> secondHolder = registry.register(second, module(Optional.empty()),
				RegistrationInfo.BUILT_IN);
		BagType type = bagType(registry.getOrCreateTag(tag));
		BagType empty = bagType(registry.getOrCreateTag(undefinedTag));
		registry.bindTags(Map.of(tag, List.of(secondHolder, missingHolder, firstHolder)));

		if (!keys(type.availableModules()).equals(List.of(second, first)))
			helper.fail("expected the tag's modules in its order, without the one whose mod is missing, got "
					+ keys(type.availableModules()));
		if (!empty.availableModules().isEmpty())
			helper.fail("a tag nobody defines should just be empty, got " + keys(empty.availableModules()));

		List<ResourceKey<BagModule>> twice =
				keys(bagType(HolderSet.direct(firstHolder, secondHolder, firstHolder)).availableModules());
		if (!twice.equals(List.of(first, second)))
			helper.fail("a module that's listed twice should get one button, got " + twice);

		helper.succeed();
	}

	private static BagType bagType(HolderSet<BagModule> modules)
	{
		return new BagType(9, modules, Optional.empty(), Constants.id("item/bag"), Component.literal("test"), 0);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theBuiltinTiersOfferTheirModules(GameTestHelper helper)
	{
		Map<ResourceKey<BagType>, List<ResourceKey<BagModule>>> expected = Map.of(
				ModBagTypes.TIER_ONE, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE),
				ModBagTypes.TIER_TWO, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
						FurnaceAddon.FURNACE),
				ModBagTypes.TIER_THREE, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
						ModBagModules.CHISELING, ModBagModules.CHISELS_AND_BITS, ModBagModules.LITTLE_TILES,
						FurnaceAddon.FURNACE),
				ModBagTypes.TIER_FOUR, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
						ModBagModules.CHISELING, ModBagModules.CHISELS_AND_BITS, ModBagModules.LITTLE_TILES,
						ModBagModules.CRAFTING, FurnaceAddon.FURNACE),
				ModBagTypes.TIER_FIVE, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
						ModBagModules.CHISELING, ModBagModules.CHISELS_AND_BITS, ModBagModules.LITTLE_TILES,
						ModBagModules.CRAFTING, ModBagModules.SUPPLIER, FurnaceAddon.FURNACE,
						TestSupport.SHULKER_BOX, ProjectEAddon.PROJECTE));

		Registry<BagType> types = helper.getLevel().registryAccess().registryOrThrow(BagType.REGISTRY);

		expected.forEach((tier, wanted) ->
		{
			List<ResourceKey<BagModule>> listed = keys(types.getOrThrow(tier).availableModules());
			if (!listed.equals(wanted))
				helper.fail(tier.location() + " should offer " + wanted + ", got " + listed);
		});

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void moduleTagsAreSentToClients(GameTestHelper helper)
	{
		// Module buttons use the list index, so the client needs the same tags. Vanilla only syncs these.
		if (!RegistrySynchronization.NETWORKABLE_REGISTRIES.contains(BagModule.REGISTRY))
			helper.fail("the module registry's tags would never reach the client");

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void moduleEntriesReadAndWriteBothForms(GameTestHelper helper)
	{
		var codec = RegistryCodecs.homogeneousList(BagModule.REGISTRY);
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		for (String form : List.of("\"#buildersbag:tier_three\"", "[\"buildersbag:palette\",\"buildersbag:random\"]"))
		{
			var json = JsonParser.parseString(form);
			var written = codec.encodeStart(ops, codec.parse(ops, json).getOrThrow()).getOrThrow();
			if (!written.equals(json))
				helper.fail("expected to write back " + json + ", got " + written);
		}

		helper.succeed();
	}

	private static List<ResourceKey<BagModule>> keys(List<Holder.Reference<BagModule>> modules)
	{
		return modules.stream().map(Holder.Reference::key).toList();
	}

	private static ResourceKey<BagModule> key(String path)
	{
		return ResourceKey.create(BagModule.REGISTRY, Constants.id("test_tag_" + path));
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleIcon;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSettings.Priority;
import tschipp.buildersbag.api.ModuleSettings.Tool;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.module.builtin.CombinedModule;
import tschipp.buildersbag.module.builtin.SimpleModule;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.module;
import static tschipp.buildersbag.gametest.TestSupport.skipWithout;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class CombinedModuleGameTest
{
	private static final List<ResourceKey<BagModule>> CHISEL_MODULES =
			List.of(ModBagModules.CHISEL_REBORN, ModBagModules.RECHISELED, ModBagModules.CHIPPED);

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyModulesThatCanWorkArePartOfIt(GameTestHelper helper)
	{
		TagKey<BagModule> tag = TagKey.create(BagModule.REGISTRY, Constants.id("test_combined"));
		MappedRegistry<BagModule> registry = new MappedRegistry<>(BagModule.REGISTRY, Lifecycle.stable());

		CombinedModule combined = new CombinedModule(registry.getOrCreateTag(tag), settings(null, null));
		Holder<BagModule> itself = register(registry, "itself", combined);
		Holder<BagModule> missing = register(registry, "missing", module(Optional.of("buildersbag_no_such_mod")));
		Holder<BagModule> needsTool = register(registry, "needs_tool", new SimpleModule(ModBagModuleTypes.SUPPLIER,
				settings(Items.STICK, new Tool(HolderSet.direct(Items.STICK.builtInRegistryHolder()), 0))));
		Holder<BagModule> first = register(registry, "first", new SimpleModule(ModBagModuleTypes.SUPPLIER,
				settings(Items.BRICKS, null)));
		Holder<BagModule> second = register(registry, "second", module(Optional.of(Constants.MOD_ID)));

		registry.bindTags(Map.of(tag, List.of(itself, missing, needsTool, first, second)));
		if (!combined.parts().equals(List.of(first, second)))
			helper.fail("expected the two modules that can work, got " + combined.parts().size());
		if (!combined.isAvailable())
			helper.fail("it should show up with two modules to switch on");
		if (!combined.icons().equals(List.of(ModuleIcon.item(Items.BRICKS), ModuleIcon.DEFAULT)))
			helper.fail("it should take turns looking like its modules, has " + combined.icons());

		CombinedModule withIcon = new CombinedModule(combined.modules(), settings(Items.STONE, null));
		if (!withIcon.icons().equals(List.of(ModuleIcon.item(Items.STONE))))
			helper.fail("its own icon should win, has " + withIcon.icons());

		registry.bindTags(Map.of(tag, List.of(itself, missing, needsTool)));
		if (combined.isAvailable())
			helper.fail("it should not show up with nothing to switch on");
		if (combined.icons().isEmpty())
			helper.fail("there should always be an icon to draw");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void chiselingSwitchesOnEveryChiselMod(GameTestHelper helper)
	{
		if (skipWithout(helper, CHISEL_MODULES.stream().map(module -> modOf(helper, module)).toArray(String[]::new)))
			return;

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		for (ResourceKey<BagModule> module : CHISEL_MODULES)
			if (context(helper, bag).isModuleActive(module))
				helper.fail(module.location() + " should be off before Chiseling is on");

		BagCraftingContext crafting = context(helper, enable(bag, ModBagModules.CHISELING));
		for (ResourceKey<BagModule> module : CHISEL_MODULES)
			if (!crafting.isModuleActive(module))
				helper.fail(module.location() + " should be on with Chiseling");
		if (crafting.isModuleActive(ModBagModules.CHISELS_AND_BITS))
			helper.fail("Chisels & Bits has its own button");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theWheelHasOneFilterForAllChiselMods(GameTestHelper helper)
	{
		if (skipWithout(helper, "rechiseled", "chipped"))
			return;

		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.ANDESITE)),
				ModBagModules.CHISELING);
		Map<ResourceKey<BagModule>, List<Item>> byModule = context(helper, bag).availableBlocksByModule();
		if (!byModule.keySet().equals(Set.of(ModBagModules.CHISELING)))
			helper.fail("expected a single filter for Chiseling, got " + byModule.keySet());

		List<Item> blocks = byModule.get(ModBagModules.CHISELING);
		for (String mod : List.of("rechiseled", "chipped"))
			blockOf(blocks, mod);
		if (blocks.contains(Items.ANDESITE))
			helper.fail("andesite is already in the bag");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void compactingMergesAcrossTheChiselMods(GameTestHelper helper)
	{
		if (skipWithout(helper, "rechiseled", "chipped"))
			return;

		List<Item> blocks = context(helper, enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.ANDESITE)),
				ModBagModules.CHISELING)).availableBlocks();
		Item rechiseled = blockOf(blocks, "rechiseled");
		Item chipped = blockOf(blocks, "chipped");
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(chipped, 3),
				new ItemStack(rechiseled, 5), new ItemStack(Items.OAK_LOG, 7)), ModBagModules.CHISELING);

		context(helper, bag).compact();
		expectInBag(helper, bag, rechiseled, 8);
		expectInBag(helper, bag, chipped, 0);
		expectInBag(helper, bag, Items.OAK_LOG, 7);
		if (context(helper, bag).compact())
			helper.fail("there should be nothing left to compact");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aModuleCanHaveItsOwnButtonToo(GameTestHelper helper)
	{
		if (skipWithout(helper, "chipped"))
			return;

		BagType type = new BagType(9, TestSupport.modules(ModBagModules.CHISELING, ModBagModules.CHIPPED),
				Optional.empty(), Constants.id("item/bag"), Component.literal("test"), 0);
		ItemStack bag = BagItem.create(Holder.direct(type));
		BagItem.setContents(bag, List.of(new ItemStack(Items.ANDESITE)));

		enable(bag, ModBagModules.CHIPPED);
		if (!context(helper, bag).availableBlocksByModule().keySet().equals(Set.of(ModBagModules.CHIPPED)))
			helper.fail("Chipped should work without Chiseling");

		enable(bag, ModBagModules.CHISELING);
		if (!context(helper, bag).availableBlocksByModule().keySet()
				.equals(Set.of(ModBagModules.CHIPPED, ModBagModules.CHISELING)))
			helper.fail("both buttons should have a filter when both are on");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void itWritesTheTagItReads(GameTestHelper helper)
	{
		RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		JsonElement json = JsonParser.parseString(
				"{\"type\": \"buildersbag:combined\", \"modules\": \"#buildersbag:chiseling\"}");

		BagModule parsed = BagModule.CODEC.parse(ops, json).getOrThrow();
		JsonElement written = BagModule.CODEC.encodeStart(ops, parsed).getOrThrow();
		if (!written.equals(json))
			helper.fail("expected to write back " + json + ", got " + written);
		helper.succeed();
	}

	private static Item blockOf(List<Item> blocks, String mod)
	{
		return blocks.stream()
				.filter(block -> BuiltInRegistries.ITEM.getKey(block).getNamespace().equals(mod))
				.findFirst()
				.orElseThrow(() -> new AssertionError("andesite should turn into something of " + mod + "'s"));
	}

	private static Holder<BagModule> register(MappedRegistry<BagModule> registry, String path, BagModule module)
	{
		return registry.register(ResourceKey.create(BagModule.REGISTRY, Constants.id("test_combined_" + path)),
				module, RegistrationInfo.BUILT_IN);
	}

	private static ModuleSettings settings(Item icon, Tool tool)
	{
		return new ModuleSettings(Priority.NORMAL, 4, Optional.ofNullable(icon).map(ModuleIcon::item),
				Optional.ofNullable(tool), Optional.empty());
	}

	private static String modOf(GameTestHelper helper, ResourceKey<BagModule> module)
	{
		return helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY).getOrThrow(module)
				.settings().requiresMod().orElseThrow();
	}
}

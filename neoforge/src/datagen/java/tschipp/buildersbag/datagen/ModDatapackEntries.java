// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleIcon;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSettings.Priority;
import tschipp.buildersbag.api.ModuleSettings.Tool;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.compat.BagBitInventory;
import tschipp.buildersbag.compat.ChiselRebornCompat;
import tschipp.buildersbag.compat.LittleTilesBagItem;
import tschipp.buildersbag.compat.RechiseledCompat;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.data.ModTags;
import tschipp.buildersbag.module.builtin.ChiselRebornModule;
import tschipp.buildersbag.module.builtin.CombinedModule;
import tschipp.buildersbag.module.builtin.EquivalenceGroupModule;
import tschipp.buildersbag.module.builtin.RechiseledModule;
import tschipp.buildersbag.module.builtin.RecipeTransformModule;
import tschipp.buildersbag.module.builtin.SimpleModule;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static tschipp.buildersbag.api.ModuleIcon.item;

public class ModDatapackEntries
{
	public static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
			.add(BagModule.REGISTRY, ModDatapackEntries::bagModules)
			.add(BagType.REGISTRY, ModDatapackEntries::bagTypes);

	private static void bagModules(BootstrapContext<BagModule> context)
	{
		context.register(ModBagModules.CRAFTING, new RecipeTransformModule(ResourceLocation.withDefaultNamespace("crafting"),
				settings(Priority.LOW, 8, item(Items.CRAFTING_TABLE))));
		context.register(ModBagModules.STONECUTTING,
				new RecipeTransformModule(ResourceLocation.withDefaultNamespace("stonecutting"),
						settings(Priority.HIGH, 4, item(Items.STONECUTTER))));

		context.register(ModBagModules.CHIPPED, new EquivalenceGroupModule(
				ResourceLocation.fromNamespaceAndPath("chipped", "workbench"), settings("chipped", "botanist_workbench")));
		context.register(ModBagModules.RECHISELED,
				new RechiseledModule(settings(RechiseledCompat.MOD_ID, "chisel")));
		context.register(ModBagModules.CHISEL_REBORN,
				new ChiselRebornModule(settings(ChiselRebornCompat.MOD_ID, "chisel")));
		context.register(ModBagModules.CHISELING, new CombinedModule(
				context.lookup(BagModule.REGISTRY).getOrThrow(ModTags.CHISELING), new ModuleSettings(
				Priority.NORMAL, 4, Optional.empty(), Optional.empty(), Optional.empty())));

		HolderSet<Item> bitChisels = context.lookup(Registries.ITEM).getOrThrow(ModTags.BIT_CHISELS);
		context.register(ModBagModules.CHISELS_AND_BITS, new SimpleModule(ModBagModuleTypes.CHISELS_AND_BITS,
				settings(BagBitInventory.MOD_ID, "chisel_diamond", Optional.of(new Tool(bitChisels, 4096)))));
		context.register(ModBagModules.LITTLE_TILES, new SimpleModule(ModBagModuleTypes.LITTLE_TILES,
				settings(LittleTilesBagItem.MOD_ID, "chisel")));

		context.register(ModBagModules.RANDOM,
				new SimpleModule(ModBagModuleTypes.RANDOM, settings(Priority.NORMAL, 4, item(Items.BUNDLE))));
		context.register(ModBagModules.PALETTE, new SimpleModule(ModBagModuleTypes.PALETTE,
				settings(Priority.NORMAL, 4, ModuleIcon.sprite(ModuleIcon.PALETTE_SPRITE))));
		context.register(ModBagModules.SUPPLIER,
				new SimpleModule(ModBagModuleTypes.SUPPLIER, settings(Priority.NORMAL, 4, item(Items.HOPPER))));
	}

	private static ModuleSettings settings(Priority priority, int maxDepth, ModuleIcon icon)
	{
		return new ModuleSettings(priority, maxDepth, Optional.of(icon), Optional.empty(), Optional.empty());
	}

	private static ModuleSettings settings(String mod, String icon)
	{
		return settings(mod, icon, Optional.empty());
	}

	private static ModuleSettings settings(String mod, String icon, Optional<Tool> tool)
	{
		return new ModuleSettings(Priority.NORMAL, 4,
				Optional.of(item(ResourceLocation.fromNamespaceAndPath(mod, icon))), tool, Optional.of(mod));
	}

	/** In button order. */
	public static final Map<TagKey<BagModule>, List<ResourceKey<BagModule>>> MODULE_TAGS = Map.of(
			ModTags.CHISELING, List.of(ModBagModules.CHISEL_REBORN, ModBagModules.RECHISELED, ModBagModules.CHIPPED),
			ModTags.TIER_ONE, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE),
			ModTags.TIER_TWO, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING),
			ModTags.TIER_THREE, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
					ModBagModules.CHISELING, ModBagModules.CHISELS_AND_BITS,
					ModBagModules.LITTLE_TILES),
			ModTags.TIER_FOUR, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
					ModBagModules.CHISELING, ModBagModules.CHISELS_AND_BITS,
					ModBagModules.LITTLE_TILES, ModBagModules.CRAFTING),
			ModTags.TIER_FIVE, List.of(ModBagModules.RANDOM, ModBagModules.PALETTE, ModBagModules.STONECUTTING,
					ModBagModules.CHISELING, ModBagModules.CHISELS_AND_BITS,
					ModBagModules.LITTLE_TILES, ModBagModules.CRAFTING, ModBagModules.SUPPLIER));

	private static void bagTypes(BootstrapContext<BagType> context)
	{
		bag(context, ModBagTypes.TIER_ONE, 1, 9, Optional.of(ModBagTypes.TIER_TWO), ModTags.TIER_ONE);
		bag(context, ModBagTypes.TIER_TWO, 2, 18, Optional.of(ModBagTypes.TIER_THREE), ModTags.TIER_TWO);
		bag(context, ModBagTypes.TIER_THREE, 3, 18, Optional.of(ModBagTypes.TIER_FOUR), ModTags.TIER_THREE);
		bag(context, ModBagTypes.TIER_FOUR, 4, 27, Optional.of(ModBagTypes.TIER_FIVE), ModTags.TIER_FOUR);
		bag(context, ModBagTypes.TIER_FIVE, 5, 36, Optional.empty(), ModTags.TIER_FIVE);
	}

	private static void bag(BootstrapContext<BagType> context, ResourceKey<BagType> key, int tier, int size,
			Optional<ResourceKey<BagType>> upgradesTo, TagKey<BagModule> modules)
	{
		context.register(key, new BagType(size, context.lookup(BagModule.REGISTRY).getOrThrow(modules), upgradesTo,
				Constants.id("bag/tier_" + tier),
				Component.translatable("bag." + Constants.MOD_ID + "." + key.location().getPath()), tier));
	}
}

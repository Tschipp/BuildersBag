// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.registry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.module.builtin.ChiselRebornModule;
import tschipp.buildersbag.module.builtin.CombinedModule;
import tschipp.buildersbag.module.builtin.EquivalenceGroupModule;
import tschipp.buildersbag.module.builtin.MaterialExpansionModule;
import tschipp.buildersbag.module.builtin.RechiseledModule;
import tschipp.buildersbag.module.builtin.RecipeTransformModule;
import tschipp.buildersbag.module.builtin.SimpleModule;
import tschipp.buildersbag.platform.Platform;

import java.util.function.Supplier;

public class ModBagModuleTypes
{
	/** Has to be first, as those below go into it. */
	public static final Registry<BagModuleType<? extends BagModule>> REGISTRY =
			Platform.INSTANCE.createRegistry(BagModuleType.REGISTRY);

	public static final Supplier<BagModuleType<RecipeTransformModule>> RECIPE_TRANSFORM =
			register("recipe_transform", RecipeTransformModule.CODEC);

	public static final Supplier<BagModuleType<EquivalenceGroupModule>> EQUIVALENCE_GROUP =
			register("equivalence_group", EquivalenceGroupModule.CODEC);

	// These pass themselves on, since a simple module only knows its type from its codec.
	public static final Supplier<BagModuleType<SimpleModule>> RANDOM =
			register("random", SimpleModule.codec(() -> ModBagModuleTypes.RANDOM.get()));

	public static final Supplier<BagModuleType<SimpleModule>> PALETTE =
			register("palette", SimpleModule.codec(() -> ModBagModuleTypes.PALETTE.get()));

	public static final Supplier<BagModuleType<SimpleModule>> SUPPLIER =
			register("supplier", SimpleModule.codec(() -> ModBagModuleTypes.SUPPLIER.get()));

	public static final Supplier<BagModuleType<SimpleModule>> CHISELS_AND_BITS =
			register("chiselsandbits", SimpleModule.codec(() -> ModBagModuleTypes.CHISELS_AND_BITS.get()));

	public static final Supplier<BagModuleType<SimpleModule>> LITTLE_TILES =
			register("littletiles", SimpleModule.codec(() -> ModBagModuleTypes.LITTLE_TILES.get()));

	public static final Supplier<BagModuleType<RechiseledModule>> RECHISELED =
			register("rechiseled", RechiseledModule.CODEC);

	public static final Supplier<BagModuleType<ChiselRebornModule>> CHISEL_REBORN =
			register("chisel_reborn", ChiselRebornModule.CODEC);

	public static final Supplier<BagModuleType<MaterialExpansionModule>> MATERIAL_EXPANSION =
			register("material_expansion", MaterialExpansionModule.CODEC);

	public static final Supplier<BagModuleType<CombinedModule>> COMBINED =
			register("combined", CombinedModule.CODEC);

	public static void init()
	{
	}

	private static <T extends BagModule> Supplier<BagModuleType<T>> register(String name, MapCodec<T> codec)
	{
		return Platform.INSTANCE.register(BagModuleType.REGISTRY, Constants.id(name),
				() -> new BagModuleType<>(codec));
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.BagUpgradeRecipe;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.platform.Platform;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

public class ModContent
{
	//Register components before the bag, for fabric

	public static final Supplier<DataComponentType<Holder<BagType>>> BAG_TYPE = register("bag_type",
			DataComponentType.<Holder<BagType>>builder()
					.persistent(RegistryFixedCodec.create(BagType.REGISTRY))
					.networkSynchronized(ByteBufCodecs.holderRegistry(BagType.REGISTRY))
					.build());

	public static final Supplier<DataComponentType<Holder<Item>>> SELECTED_BLOCK = register("selected_block",
			DataComponentType.<Holder<Item>>builder()
					.persistent(RegistryFixedCodec.create(Registries.ITEM))
					.networkSynchronized(ByteBufCodecs.holderRegistry(Registries.ITEM))
					.build());

	public static final Supplier<DataComponentType<List<Holder<Item>>>> PALETTE = register("palette",
			DataComponentType.<List<Holder<Item>>>builder()
					.persistent(RegistryFixedCodec.create(Registries.ITEM).listOf())
					.networkSynchronized(ByteBufCodecs.holderRegistry(Registries.ITEM).apply(ByteBufCodecs.list()))
					.build());

	public static final Supplier<DataComponentType<ModuleStates>> MODULE_STATES = register("module_states",
			DataComponentType.<ModuleStates>builder()
					.persistent(ModuleStates.CODEC)
					.networkSynchronized(ModuleStates.STREAM_CODEC)
					.build());

	public static final Supplier<Item> BAG = Platform.INSTANCE.register(Registries.ITEM, Constants.id("bag"),
			() -> Platform.INSTANCE.createBagItem(new Item.Properties()));

	public static final Supplier<MenuType<BagMenu>> BAG_MENU = Platform.INSTANCE.register(Registries.MENU,
			Constants.id("bag"), Platform.INSTANCE::createBagMenuType);

	public static final Supplier<BagUpgradeRecipe.Serializer> BAG_UPGRADE_SERIALIZER = Platform.INSTANCE.register(
			Registries.RECIPE_SERIALIZER, Constants.id("bag_upgrade"), BagUpgradeRecipe.Serializer::new);

	public static final Supplier<CreativeModeTab> TAB = Platform.INSTANCE.register(Registries.CREATIVE_MODE_TAB,
			Constants.id("bags"), () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
					.title(Component.translatable("itemGroup.buildersbag.bags"))
					.icon(() -> new ItemStack(ModContent.BAG.get()))
					.displayItems((parameters, output) ->
							parameters.holders().lookup(BagType.REGISTRY).ifPresent(lookup -> lookup
									.listElements()
									// Registries iterate in id order, which would list tier_five first.
									.sorted(Comparator.comparingInt(type -> type.value().sortOrder()))
									.forEach(type -> output.accept(BagItem.create(type)))))
					.build());

	public static void init()
	{
		Platform.INSTANCE.registerSynced(BagModule.REGISTRY, BagModule.CODEC);
		Platform.INSTANCE.registerSynced(BagType.REGISTRY, BagType.CODEC);
	}

	private static <T> Supplier<DataComponentType<T>> register(String name, DataComponentType<T> type)
	{
		return Platform.INSTANCE.register(Registries.DATA_COMPONENT_TYPE, Constants.id(name), () -> type);
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.platform;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.config.BuiltConfig;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.networking.PacketBase;

import java.util.ServiceLoader;
import java.util.function.Supplier;

public interface Platform
{
	Platform INSTANCE = ServiceLoader.load(Platform.class).findFirst()
			.orElseThrow(() -> new IllegalStateException("No implementation of " + Platform.class.getName()));

	boolean isModLoaded(String modId);

	/**
	 * Only during mod construction. On Neo the returned Supplier only works after registration has run.
	 */
	<R, T extends R> Supplier<T> register(ResourceKey<? extends Registry<R>> registry, ResourceLocation id,
			Supplier<T> value);

	<T> Registry<T> createRegistry(ResourceKey<Registry<T>> key);

	<T> void registerSynced(ResourceKey<Registry<T>> key, Codec<T> codec);

	/** Some mods only talk to items that implement their interfaces. */
	default BagItem createBagItem(Item.Properties properties)
	{
		return new BagItem(properties);
	}

	MenuType<BagMenu> createBagMenuType();

	void registerConfig(BuiltConfig config);

	<T extends PacketBase> void registerServerboundPacket(CustomPacketPayload.Type<T> type,
			StreamCodec<RegistryFriendlyByteBuf, T> codec);

	<T extends PacketBase> void registerClientboundPacket(CustomPacketPayload.Type<T> type,
			StreamCodec<RegistryFriendlyByteBuf, T> codec);

	void sendPacketToServer(PacketBase packet);

	void sendPacketToPlayer(PacketBase packet, ServerPlayer player);

	void openBagMenu(ServerPlayer player, BagLocation location);

	void saveConfig(BuiltConfig config);

	ItemStack craftingRemainder(ItemStack stack);
}

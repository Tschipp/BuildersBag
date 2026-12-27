// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.platform;

import com.mojang.serialization.Codec;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.config.BuiltConfig;
import tschipp.buildersbag.config.fabric.ConfigLoaderImpl;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.networking.PacketBase;

import java.util.function.Supplier;

public class FabricPlatform implements Platform
{
	@Override
	public boolean isModLoaded(String modId)
	{
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public <R, T extends R> Supplier<T> register(ResourceKey<? extends Registry<R>> registry, ResourceLocation id,
			Supplier<T> value)
	{
		T registered = Registry.register(lookup(registry), id, value.get());
		return () -> registered;
	}

	@SuppressWarnings("unchecked")
	private static <T> Registry<T> lookup(ResourceKey<? extends Registry<T>> key)
	{
		Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
		if (registry == null)
			throw new IllegalStateException("No registry for " + key.location());
		return registry;
	}

	@Override
	public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key)
	{
		return FabricRegistryBuilder.createSimple(key).buildAndRegister();
	}

	@Override
	public <T> void registerSynced(ResourceKey<Registry<T>> key, Codec<T> codec)
	{
		DynamicRegistries.registerSynced(key, codec);
	}

	@Override
	public MenuType<BagMenu> createBagMenuType()
	{
		return new ExtendedScreenHandlerType<>(BagMenu::new, BagLocation.STREAM_CODEC);
	}

	@Override
	public void openBagMenu(ServerPlayer player, BagLocation location)
	{
		ItemStack bag = location.resolve(player);
		if (!bag.isEmpty())
			player.openMenu(new BagMenuProvider(bag.getHoverName(), location));
	}

	private record BagMenuProvider(Component title, BagLocation location)
			implements ExtendedScreenHandlerFactory<BagLocation>
	{
		@Override
		public Component getDisplayName()
		{
			return title;
		}

		@Override
		public BagLocation getScreenOpeningData(ServerPlayer player)
		{
			return location;
		}

		@Override
		public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player)
		{
			return new BagMenu(containerId, inventory, location);
		}
	}

	@Override
	public <T extends PacketBase> void registerServerboundPacket(CustomPacketPayload.Type<T> type,
			StreamCodec<RegistryFriendlyByteBuf, T> codec)
	{
		PayloadTypeRegistry.playC2S().register(type, codec);
		ServerPlayNetworking.registerGlobalReceiver(type, (packet, context) -> packet.handle(context.player()));
	}

	@Override
	public <T extends PacketBase> void registerClientboundPacket(CustomPacketPayload.Type<T> type,
			StreamCodec<RegistryFriendlyByteBuf, T> codec)
	{
		PayloadTypeRegistry.playS2C().register(type, codec);

		if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT)
			FabricClientNetworking.registerReceiver(type);
	}

	@Override
	public void sendPacketToServer(PacketBase packet)
	{
		FabricClientNetworking.sendToServer(packet);
	}

	@Override
	public void sendPacketToPlayer(PacketBase packet, ServerPlayer player)
	{
		ServerPlayNetworking.send(player, packet);
	}

	@Override
	public void registerConfig(BuiltConfig config)
	{
		ConfigLoaderImpl.load(config);
	}

	@Override
	public void saveConfig(BuiltConfig config)
	{
		ConfigLoaderImpl.save(config);
	}

	@Override
	public ItemStack craftingRemainder(ItemStack stack)
	{
		return stack.getRecipeRemainder();
	}
}

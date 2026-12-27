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
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.compat.LittleTilesBagItem;
import tschipp.buildersbag.config.BuiltConfig;
import tschipp.buildersbag.config.neoforge.ConfigLoaderImpl;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.networking.PacketBase;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class NeoForgePlatform implements Platform
{
	private final Map<String, DeferredRegister<?>> deferred = new HashMap<>();

	@Override
	public boolean isModLoaded(String modId)
	{
		return ModList.get().isLoaded(modId);
	}

	private static IEventBus modBus()
	{
		return ModLoadingContext.get().getActiveContainer().getEventBus();
	}

	@Override
	public <R, T extends R> Supplier<T> register(ResourceKey<? extends Registry<R>> registry, ResourceLocation id,
			Supplier<T> value)
	{
		return deferred(registry, id.getNamespace()).register(id.getPath(), value);
	}

	@Override
	public <T> Registry<T> createRegistry(ResourceKey<Registry<T>> key)
	{
		return deferred(key, key.location().getNamespace()).makeRegistry(builder -> builder.sync(true));
	}

	@SuppressWarnings("unchecked")
	private <R> DeferredRegister<R> deferred(ResourceKey<? extends Registry<R>> registry, String namespace)
	{
		return (DeferredRegister<R>) deferred.computeIfAbsent(namespace + "/" + registry.location(), name ->
		{
			DeferredRegister<R> register = DeferredRegister.create(registry, namespace);
			register.register(modBus());
			return register;
		});
	}

	@Override
	public <T> void registerSynced(ResourceKey<Registry<T>> key, Codec<T> codec)
	{
		modBus().addListener(DataPackRegistryEvent.NewRegistry.class, event -> event.dataPackRegistry(key, codec, codec));
	}

	@Override
	public MenuType<BagMenu> createBagMenuType()
	{
		return IMenuTypeExtension.create((containerId, inventory, buffer) ->
				new BagMenu(containerId, inventory, BagLocation.STREAM_CODEC.decode(buffer)));
	}

	@Override
	public void openBagMenu(ServerPlayer player, BagLocation location)
	{
		ItemStack bag = location.resolve(player);
		if (!bag.isEmpty())
			player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) ->
							new BagMenu(containerId, inventory, location), bag.getHoverName()),
					buffer -> BagLocation.STREAM_CODEC.encode(buffer, location));
	}

	@Override
	public <T extends PacketBase> void registerServerboundPacket(CustomPacketPayload.Type<T> type,
			StreamCodec<RegistryFriendlyByteBuf, T> codec)
	{
		onRegisterPayloads(registrar ->
				registrar.playToServer(type, codec, (packet, context) -> packet.handle(context.player())));
	}

	@Override
	public <T extends PacketBase> void registerClientboundPacket(CustomPacketPayload.Type<T> type,
			StreamCodec<RegistryFriendlyByteBuf, T> codec)
	{
		onRegisterPayloads(registrar ->
				registrar.playToClient(type, codec, (packet, context) -> packet.handle(context.player())));
	}

	private static void onRegisterPayloads(Consumer<PayloadRegistrar> registration)
	{
		modBus().addListener(RegisterPayloadHandlersEvent.class,
				event -> registration.accept(event.registrar("1")));
	}

	@Override
	public void sendPacketToServer(PacketBase packet)
	{
		PacketDistributor.sendToServer(packet);
	}

	@Override
	public void sendPacketToPlayer(PacketBase packet, ServerPlayer player)
	{
		PacketDistributor.sendToPlayer(player, packet);
	}

	@Override
	public void registerConfig(BuiltConfig config)
	{
		ConfigLoaderImpl.register(config);
	}

	@Override
	public void saveConfig(BuiltConfig config)
	{
		ConfigLoaderImpl.save(config);
	}

	@Override
	public BagItem createBagItem(Item.Properties properties)
	{
		// Behind a method, or loading this class would look for LittleTiles' interfaces.
		return isModLoaded(LittleTilesBagItem.MOD_ID) ? LittleTilesBagItem.create(properties) : new BagItem(properties);
	}

	@Override
	public ItemStack craftingRemainder(ItemStack stack)
	{
		return stack.getCraftingRemainingItem();
	}
}

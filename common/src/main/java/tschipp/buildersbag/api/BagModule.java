// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.function.Consumers;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.platform.Platform;

import java.util.ArrayList;
import java.util.List;

/** Definition of a Bag Module, without state. Bag state is stored in {@link ModuleState}. */
public interface BagModule
{
	ResourceKey<Registry<BagModule>> REGISTRY = ResourceKey.createRegistryKey(Constants.id("bag_module"));

	Codec<BagModule> CODEC = Codec.lazyInitialized(
			() -> BagModuleType.registry().byNameCodec().dispatch(BagModule::type, BagModuleType::codec));

	StreamCodec<RegistryFriendlyByteBuf, BagModule> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

	int UNLIMITED = Integer.MAX_VALUE;

	BagModuleType<? extends BagModule> type();

	ModuleSettings settings();

	/** Called once per datapack reload and side. */
	default void addConversions(ConversionSink sink)
	{
	}

	/**
	 * Always has to return the same slots, as client and server each build the menu from them. The slot for the
	 * JSON's {@code tool} is added separately so it should not be returned here. Including tool, at most 8 slots.
	 */
	default List<ModuleSlot> slots()
	{
		return List.of();
	}

	static List<ModuleSlot> slotsOf(BagModule module)
	{
		if (module.settings().tool().isEmpty())
			return module.slots();

		List<ModuleSlot> slots = new ArrayList<>();
		slots.add(module.settings().tool().get().toSlot());
		slots.addAll(module.slots());
		return slots;
	}

	default int extraPanelHeight()
	{
		return 0;
	}

	/** In pixels, at most 8. */
	default int roomBesideSlots()
	{
		return 0;
	}

	default boolean isReady(ModuleState state)
	{
		return slotsOf(this).stream().allMatch(slot -> !slot.required() || slot.matches(state.slot(slot.name())));
	}

	/**
	 * How much the module can still pay, in fuel, charge or the like. A module that can't pay for any of its
	 * conversions counts as off.
	 */
	default int budget(ModuleState state)
	{
		return UNLIMITED;
	}

	/** Also called on the client, for copies of a bag. The {@link #budget} has to come out the same on both sides. */
	default ModuleState pay(ModuleState state, int cost, Level level)
	{
		if (!(level instanceof ServerLevel serverLevel))
			return state;

		ModuleState worn = state;
		for (ModuleSlot slot : slotsOf(this))
		{
			ItemStack stack = state.slot(slot.name()).copy();
			if (slot.damages() <= 0 || stack.isEmpty())
				continue;

			int damage = (int) Math.min((long) slot.damages() * cost, Integer.MAX_VALUE);
			stack.hurtAndBreak(damage, serverLevel, (ServerPlayer) null, Consumers.nop());
			worn = worn.withSlot(slot.name(), stack);
		}
		return worn;
	}

	/** Copies of the slots this adds to the bag's own. Used up last, and never filled. */
	default List<ItemStack> expansionSlots(ModuleState state)
	{
		return List.of();
	}

	default ModuleState withExpansionSlots(ModuleState state, List<ItemStack> slots)
	{
		return state;
	}

	// Used for combined modules
	default List<Holder<BagModule>> parts()
	{
		return List.of();
	}

	default boolean isAvailable()
	{
		return settings().requiresMod().map(Platform.INSTANCE::isModLoaded).orElse(true);
	}

	default List<ModuleIcon> icons()
	{
		return List.of(settings().icon().orElse(ModuleIcon.DEFAULT));
	}

	static Component name(ResourceKey<BagModule> module)
	{
		return Component.translatable(module.location().toLanguageKey("module"));
	}
}

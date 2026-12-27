// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class ModuleState
{
	public static final ModuleState DEFAULT = new ModuleState(false, false, Map.of(), DataComponentMap.EMPTY);

	public static final Codec<ModuleState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("enabled", false).forGetter(ModuleState::enabled),
			Codec.BOOL.optionalFieldOf("expanded", false).forGetter(ModuleState::expanded),
			Codec.unboundedMap(Codec.STRING, ItemStack.CODEC).optionalFieldOf("slots", Map.of())
					.forGetter(state -> state.slots),
			DataComponentMap.CODEC.optionalFieldOf("data", DataComponentMap.EMPTY).forGetter(state -> state.data)
	).apply(instance, ModuleState::new));

	private final boolean enabled;
	private final boolean expanded;
	private final Map<String, ItemStack> slots;
	private final DataComponentMap data;

	private ModuleState(boolean enabled, boolean expanded, Map<String, ItemStack> slots, DataComponentMap data)
	{
		this.enabled = enabled;
		this.expanded = expanded;
		this.slots = Map.copyOf(slots);
		this.data = data;
	}

	/** Only the player's choice. Whether it works is up to {@link BagModule#isReady}. */
	public boolean enabled()
	{
		return enabled;
	}

	public boolean expanded()
	{
		return expanded;
	}

	/** Not to be changed, copy it first. */
	public ItemStack slot(String name)
	{
		return slots.getOrDefault(name, ItemStack.EMPTY);
	}

	//Shorthand to get the tool slot
	public ItemStack tool()
	{
		return slot(ModuleSlot.TOOL);
	}

	public <T> @Nullable T get(DataComponentType<T> type)
	{
		return data.get(type);
	}

	public ModuleState withEnabled(boolean value)
	{
		return new ModuleState(value, expanded, slots, data);
	}

	public ModuleState withExpanded(boolean value)
	{
		return new ModuleState(enabled, value, slots, data);
	}

	public ModuleState withSlot(String name, ItemStack stack)
	{
		Map<String, ItemStack> changed = new HashMap<>(slots);
		if (stack.isEmpty())
			changed.remove(name);
		else
			changed.put(name, stack.copy());
		return new ModuleState(enabled, expanded, changed, data);
	}

	public ModuleState withTool(ItemStack stack)
	{
		return withSlot(ModuleSlot.TOOL, stack);
	}

	/** @param type has to be persistent, others are neither saved nor synced */
	public <T> ModuleState with(DataComponentType<T> type, @Nullable T value)
	{
		return new ModuleState(enabled, expanded, slots,
				DataComponentMap.builder().addAll(data).set(type, value).build());
	}

	// Stacks have no equals of their own.
	@Override
	public boolean equals(Object other)
	{
		return this == other || (other instanceof ModuleState state
				&& enabled == state.enabled
				&& expanded == state.expanded
				&& data.equals(state.data)
				&& slots.keySet().equals(state.slots.keySet())
				&& slots.keySet().stream().allMatch(name -> ItemStack.matches(slot(name), state.slot(name))));
	}

	@Override
	public int hashCode()
	{
		int items = 0;
		for (Map.Entry<String, ItemStack> slot : slots.entrySet())
			items += slot.getKey().hashCode() ^ ItemStack.hashItemAndComponents(slot.getValue());
		return Objects.hash(enabled, expanded, items, data);
	}

	@Override
	public String toString()
	{
		return "ModuleState[enabled=" + enabled + ", expanded=" + expanded + ", slots=" + slots + ", data=" + data + "]";
	}
}

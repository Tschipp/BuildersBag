// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.furnace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSlot;
import tschipp.buildersbag.api.ModuleState;

import java.util.List;
import java.util.Objects;

public record FurnaceModule(ResourceLocation recipeType, int fuelConsumption, ModuleSettings settings) implements BagModule
{
	public static final int DEFAULT_FUEL_CONSUMPTION = 2 * AbstractFurnaceBlockEntity.BURN_TIME_STANDARD;

	public static final MapCodec<FurnaceModule> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ResourceLocation.CODEC.fieldOf("recipe_type").forGetter(FurnaceModule::recipeType),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("fuel_consumption", DEFAULT_FUEL_CONSUMPTION)
					.forGetter(FurnaceModule::fuelConsumption),
			ModuleSettings.codec(8).forGetter(FurnaceModule::settings)
	).apply(instance, FurnaceModule::new));

	public static final BagModuleType<FurnaceModule> TYPE = new BagModuleType<>(CODEC);

	public static final String FUEL = "fuel";

	public static final int BAR_WIDTH = 4;

	private static final List<ModuleSlot> SLOTS = List.of(ModuleSlot.optional(FUEL, FurnaceModule::isFuel));

	static FuelRules fuelRules;

	//Initialized differently for neo and fabric
	interface FuelRules
	{
		int burnTime(ItemStack stack);

		ItemStack remainder(ItemStack stack);
	}

	public record Heat(int left, int full)
	{
		public static final Heat NONE = new Heat(0, 0);

		public static final Codec<Heat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ExtraCodecs.NON_NEGATIVE_INT.fieldOf("left").forGetter(Heat::left),
				ExtraCodecs.NON_NEGATIVE_INT.fieldOf("full").forGetter(Heat::full)
		).apply(instance, Heat::new));

		public static final DataComponentType<Heat> TYPE = DataComponentType.<Heat>builder().persistent(CODEC).build();

		public static Heat of(ModuleState state)
		{
			return Objects.requireNonNullElse(state.get(Heat.TYPE), NONE);
		}
	}

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return TYPE;
	}

	@Override
	public List<ModuleSlot> slots()
	{
		return SLOTS;
	}

	@Override
	public int roomBesideSlots()
	{
		return BAR_WIDTH;
	}

	/** We don't consider fuel that leaves remainder if it is stacked*/
	public static boolean isFuel(ItemStack stack)
	{
		return fuelRules.burnTime(stack) > 0
				&& (stack.getMaxStackSize() == 1 || fuelRules.remainder(stack).isEmpty());
	}

	@Override
	public void addConversions(ConversionSink sink)
	{
		for (Recipe<?> recipe : sink.recipes(recipeType))
			if (recipe instanceof AbstractCookingRecipe cooking && !recipe.isSpecial())
				sink.addConversion(cooking.getIngredients(), cooking.getResultItem(sink.registries()), fuelConsumption);
	}

	@Override
	public int budget(ModuleState state)
	{
		ItemStack fuel = state.slot(FUEL);
		long points = Heat.of(state).left();
		if (!fuel.isEmpty() && isFuel(fuel))
			points += (long) fuel.getCount() * fuelRules.burnTime(fuel);
		return (int) Math.min(points, UNLIMITED - 1);
	}

	@Override
	public ModuleState pay(ModuleState state, int cost, Level level)
	{
		Heat heat = Heat.of(state);
		ItemStack fuel = state.slot(FUEL).copy();
		long left = heat.left();
		int full = heat.full();

		while (left < cost && !fuel.isEmpty() && isFuel(fuel))
		{
			full = fuelRules.burnTime(fuel);
			left += full;

			ItemStack remainder = fuelRules.remainder(fuel);
			fuel.shrink(1);
			if (fuel.isEmpty())
				fuel = remainder;
		}

		return BagModule.super.pay(state, cost, level).withSlot(FUEL, fuel)
				.with(Heat.TYPE, new Heat((int) Math.max(0, left - cost), full));
	}
}

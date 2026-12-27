// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.index;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.platform.Platform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class RecipeIndexBuilder implements ConversionSink
{
	private final RegistryAccess registries;
	private final boolean client;
	private final Map<ResourceLocation, List<Recipe<?>>> recipesByType = new HashMap<>();

	private final List<ResourceKey<BagModule>> modules = new ArrayList<>();
	private final Object2IntOpenHashMap<IntList> keyIds = new Object2IntOpenHashMap<>();
	private final List<int[]> keyMembers = new ArrayList<>();
	private final List<RecipeIndex.Conversion> conversions = new ArrayList<>();
	private final List<int[]> groups = new ArrayList<>();
	private final IntArrayList groupModules = new IntArrayList();

	private int currentModule;

	RecipeIndexBuilder(RecipeManager recipeManager, RegistryAccess registries, boolean client)
	{
		this.registries = registries;
		this.client = client;
		this.keyIds.defaultReturnValue(-1);

		for (RecipeHolder<?> holder : recipeManager.getRecipes())
		{
			ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType());
			if (type != null)
				recipesByType.computeIfAbsent(type, id -> new ArrayList<>()).add(holder.value());
		}
	}

	RecipeIndex build()
	{
		registries.registry(BagModule.REGISTRY).ifPresent(registry -> registry.holders().forEach(module ->
		{
			currentModule = modules.size();
			modules.add(module.key());
			if (module.value().isAvailable())
				module.value().addConversions(this);
		}));

		return RecipeIndex.of(BuiltInRegistries.ITEM.size(), modules, keyMembers, conversions, groups,
				groupModules.toIntArray(), usefulItems());
	}

	@Override
	public List<Recipe<?>> recipes(ResourceLocation recipeType)
	{
		return recipesByType.getOrDefault(recipeType, List.of());
	}

	@Override
	public RegistryAccess registries()
	{
		return registries;
	}

	@Override
	public boolean isClient()
	{
		return client;
	}

	@Override
	public void addConversion(List<Ingredient> ingredients, ItemStack result, int cost)
	{
		if (cost < 0)
			throw new IllegalArgumentException("A conversion can't cost " + cost);

		if (result.isEmpty() || !BagSlots.isPlain(result))
			return;

		IntArrayList keys = new IntArrayList(ingredients.size());
		for (Ingredient ingredient : ingredients)
		{
			if (ingredient.isEmpty())
				continue;

			int key = keyId(ingredient);
			if (key < 0)
				return;
			keys.add(key);
		}

		// Not a creation: some mods' recipes don't report their ingredients.
		if (!keys.isEmpty())
			add(keys.toIntArray(), result, cost);
	}

	@Override
	public void addCreation(ItemStack result, int cost)
	{
		if (cost < 1)
			throw new IllegalArgumentException("A creation can't cost " + cost);

		if (!result.isEmpty() && BagSlots.isPlain(result))
			add(new int[0], result, cost);
	}

	private void add(int[] ingredientKeys, ItemStack result, int cost)
	{
		conversions.add(new RecipeIndex.Conversion(ingredientKeys, RecipeIndex.itemId(result.getItem()),
				result.getCount(), currentModule, cost));
	}

	@Override
	public void addGroup(Collection<Item> items)
	{
		IntOpenHashSet members = new IntOpenHashSet();
		for (Item item : items)
			if (item != Items.AIR)
				members.add(RecipeIndex.itemId(item));

		if (members.size() < 2)
			return;

		groups.add(members.toIntArray());
		groupModules.add(currentModule);
	}

	/**
	 * -1 if ingredient is empty, not plain (has components) or leaves crafting remainders (like buckets)
	 */
	private int keyId(Ingredient ingredient)
	{
		int[] items = Arrays.stream(ingredient.getItems()).filter(BagSlots::isPlain)
				.filter(stack -> Platform.INSTANCE.craftingRemainder(stack).isEmpty())
				.mapToInt(stack -> RecipeIndex.itemId(stack.getItem())).sorted().distinct().toArray();
		if (items.length == 0)
			return -1;

		IntList key = IntList.of(items);
		int existing = keyIds.getInt(key);
		if (existing >= 0)
			return existing;

		int id = keyMembers.size();
		keyIds.put(key, id);
		keyMembers.add(items);
		return id;
	}

	//Only blocks are "useful" for placement, so we prune everything that doesn't lead to a block.
	private boolean[] usefulItems()
	{
		boolean[] useful = new boolean[BuiltInRegistries.ITEM.size()];
		for (Item item : BuiltInRegistries.ITEM)
			if (item instanceof BlockItem)
				useful[RecipeIndex.itemId(item)] = true;

		boolean changed = true;
		while (changed)
		{
			changed = false;
			for (RecipeIndex.Conversion conversion : conversions)
			{
				if (!useful[conversion.outputItem()])
					continue;

				for (int key : conversion.ingredientKeys())
					for (int member : keyMembers.get(key))
						if (!useful[member])
						{
							useful[member] = true;
							changed = true;
						}
			}
		}

		for (int[] group : groups)
			if (Arrays.stream(group).anyMatch(member -> useful[member]))
				for (int member : group)
					useful[member] = true;

		return useful;
	}
}

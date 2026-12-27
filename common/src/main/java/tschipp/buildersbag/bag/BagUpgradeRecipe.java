// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import tschipp.buildersbag.registry.ModContent;

import java.util.Optional;

/** The result is the bag type's {@code upgrades_to}, so it isn't in the recipe. */
public class BagUpgradeRecipe extends ShapedRecipe
{
	private static final ItemStack BAG_MARKER = new ItemStack(ModContent.BAG.get());

	private final ShapedRecipePattern pattern;
	private final Holder<BagType> from;

	private NonNullList<Ingredient> displayed;

	public BagUpgradeRecipe(ShapedRecipePattern pattern, Holder<BagType> from, CraftingBookCategory category)
	{
		super("", category, pattern, ItemStack.EMPTY);
		this.pattern = pattern;
		this.from = from;
	}

	public ShapedRecipePattern pattern()
	{
		return pattern;
	}

	public Holder<BagType> from()
	{
		return from;
	}

	@Override
	public boolean matches(CraftingInput input, Level level)
	{
		ItemStack bag = findBag(input);
		return super.matches(input, level) && isExpectedBag(bag) && upgradeTarget(bag).isPresent();
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries)
	{
		ItemStack bag = findBag(input);

		return upgradeTarget(bag)
				.flatMap(target -> registries.lookupOrThrow(BagType.REGISTRY).get(target))
				.map(target ->
				{
					ItemStack upgraded = bag.copyWithCount(1);
					upgraded.set(ModContent.BAG_TYPE.get(), target);
					return upgraded;
				})
				.orElse(ItemStack.EMPTY);
	}

	private boolean isExpectedBag(ItemStack bag)
	{
		return BagItem.getTypeKey(bag)
				.filter(key -> from.unwrapKey().filter(key::equals).isPresent())
				.isPresent();
	}

	private static Optional<ResourceKey<BagType>> upgradeTarget(ItemStack bag)
	{
		return bag.isEmpty() ? Optional.empty() : BagItem.getType(bag).flatMap(type -> type.value().upgradesTo());
	}

	private static ItemStack findBag(CraftingInput input)
	{
		for (int slot = 0; slot < input.size(); slot++)
		{
			ItemStack stack = input.getItem(slot);
			if (stack.getItem() instanceof BagItem)
				return stack;
		}
		return ItemStack.EMPTY;
	}

	/** Display only, {@link #isExpectedBag} checks the tier. */
	@Override
	public NonNullList<Ingredient> getIngredients()
	{
		if (displayed != null)
			return displayed;

		NonNullList<Ingredient> source = pattern.ingredients();
		NonNullList<Ingredient> shown = NonNullList.withSize(source.size(), Ingredient.EMPTY);
		ItemStack required = BagItem.create(from);

		for (int slot = 0; slot < source.size(); slot++)
		{
			Ingredient ingredient = source.get(slot);
			shown.set(slot, ingredient.test(BAG_MARKER) ? Ingredient.of(required) : ingredient);
		}

		displayed = shown;
		return displayed;
	}

	/** The recipe book hides recipes with an empty result. */
	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries)
	{
		return from.value().upgradesTo()
				.flatMap(target -> registries.lookup(BagType.REGISTRY).flatMap(types -> types.get(target)))
				.map(BagItem::create)
				.orElse(ItemStack.EMPTY);
	}

	@Override
	public RecipeSerializer<?> getSerializer()
	{
		return ModContent.BAG_UPGRADE_SERIALIZER.get();
	}

	public static class Serializer implements RecipeSerializer<BagUpgradeRecipe>
	{
		private static final MapCodec<BagUpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				ShapedRecipePattern.MAP_CODEC.forGetter(BagUpgradeRecipe::pattern),
				RegistryFixedCodec.create(BagType.REGISTRY).fieldOf("from").forGetter(BagUpgradeRecipe::from),
				CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC)
						.forGetter(BagUpgradeRecipe::category)
		).apply(instance, BagUpgradeRecipe::new));

		private static final StreamCodec<RegistryFriendlyByteBuf, BagUpgradeRecipe> STREAM_CODEC =
				StreamCodec.composite(
						ShapedRecipePattern.STREAM_CODEC, BagUpgradeRecipe::pattern,
						ByteBufCodecs.holderRegistry(BagType.REGISTRY), BagUpgradeRecipe::from,
						CraftingBookCategory.STREAM_CODEC, BagUpgradeRecipe::category,
						BagUpgradeRecipe::new);

		@Override
		public MapCodec<BagUpgradeRecipe> codec()
		{
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, BagUpgradeRecipe> streamCodec()
		{
			return STREAM_CODEC;
		}
	}
}

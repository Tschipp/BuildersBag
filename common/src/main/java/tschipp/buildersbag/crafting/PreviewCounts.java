// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.planner.CountSearch;

import java.util.Optional;
import java.util.function.BiFunction;

public final class PreviewCounts
{
	public static final int CAP = 4096;

	public static final PreviewCounts SUPPLIED = new PreviewCounts(BagCraftingContext::ofSupplier);

	public static final PreviewCounts OWN = new PreviewCounts(BagCraftingContext::of);

	private final Int2IntMap lastCounts = new Int2IntOpenHashMap();
	private final BagStateCache<BagCounts> bags;

	private PreviewCounts(BiFunction<ItemStack, Level, Optional<BagCraftingContext>> crafting)
	{
		this.bags = new BagStateCache<>(8, (bag, level) -> new BagCounts(crafting.apply(bag, level).orElse(null)));
	}

	public int available(ItemStack bag, Level level, ItemStack block, int most)
	{
		return most <= 0 ? 0 : Math.min(most, bags.get(bag, level).of(block));
	}

	public void clear()
	{
		bags.clear();
		lastCounts.clear();
		PreviewAllowance.renew();
	}

	private final class BagCounts
	{
		private final @Nullable BagCraftingContext crafting;
		private final Int2ObjectMap<Count> plain = new Int2ObjectOpenHashMap<>();

		private BagCounts(@Nullable BagCraftingContext crafting)
		{
			this.crafting = crafting;
		}

		private int of(ItemStack block)
		{
			if (crafting == null)
				return 0;
			if (!BagSlots.isPlain(block))
				return crafting.makeable(block, CAP);

			// A changed bag gets a new Count. lastCounts stays, so counting starts from the previous result.
			Count count = plain.computeIfAbsent(RecipeIndex.itemId(block.getItem()),
					itemId -> new Count(itemId, lastCounts,
							(asked, timeBudget) -> crafting.prepare(itemId, asked, timeBudget).isPresent(),
							PreviewAllowance.SHARED));
			count.count();
			return count.guess();
		}
	}

	/** Counting a big bag is slow, so it's spread over several frames. Until it's done, the last count is shown. */
	static final class Count
	{
		private final int itemId;
		private final Int2IntMap lastCounts;
		private final Maker maker;
		private final PreviewAllowance allowance;

		private @Nullable CountSearch.Search search;
		private int result = -1;

		@FunctionalInterface
		interface Maker
		{
			boolean canMake(int count, long timeBudgetNanos);
		}

		Count(int itemId, Int2IntMap lastCounts, Maker maker, PreviewAllowance allowance)
		{
			this.itemId = itemId;
			this.lastCounts = lastCounts;
			this.maker = maker;
			this.allowance = allowance;
		}

		void count()
		{
			if (result >= 0)
				return;

			if (search == null)
				search = new CountSearch.Search(lastCounts.getOrDefault(itemId, 1), CAP);

			while (!search.done())
			{
				int asked = search.question();
				PreviewAllowance.Answer answer = allowance.ask(timeBudget -> maker.canMake(asked, timeBudget));
				if (answer == PreviewAllowance.Answer.NOT_NOW)
					return; // search stays unanswered, so the next call asks the same question again
				search.answer(answer == PreviewAllowance.Answer.YES);
			}

			result = search.works();
			lastCounts.put(itemId, result);
			search = null;
		}

		int guess()
		{
			if (result >= 0)
				return result;

			int last = lastCounts.get(itemId);
			return search == null ? last : Math.clamp(last, search.works(), search.fails() - 1);
		}
	}
}

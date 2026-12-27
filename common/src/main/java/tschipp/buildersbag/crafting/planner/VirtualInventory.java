// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import tschipp.buildersbag.api.BagModule;

import java.util.ArrayList;
import java.util.List;

public final class VirtualInventory
{
	private static final int TAP = 1 << 30;

	private final Int2IntOpenHashMap counts = new Int2IntOpenHashMap();
	private final Int2IntOpenHashMap budgets = new Int2IntOpenHashMap();
	private final List<Tap> taps = new ArrayList<>();
	private final Int2ObjectMap<List<Tap>> tapsByItem = new Int2ObjectOpenHashMap<>();
	/**
	 * What changed, and by how much: an item id, the inverted module index for what it paid, or {@link #TAP} plus a
	 * tap's index.
	 */
	private final LongArrayList trail = new LongArrayList();

	public VirtualInventory()
	{
		counts.defaultReturnValue(0);
		budgets.defaultReturnValue(BagModule.UNLIMITED);
	}

	public void setBudget(int moduleIndex, int budget)
	{
		if (budget != BagModule.UNLIMITED)
			budgets.put(moduleIndex, budget);
	}

	public void seed(int itemId, int amount)
	{
		if (amount > 0)
			counts.addTo(itemId, amount);
	}

	public void addSource(ProvidedMaterials source)
	{
		Budget budget = new Budget(source.budget());
		for (ProvidedMaterials.Offer offer : source.offers())
		{
			Tap tap = new Tap(taps.size(), source.slot(), offer, budget);
			taps.add(tap);
			tapsByItem.computeIfAbsent(offer.itemId(), id -> new ArrayList<>()).add(tap);
		}
	}

	public List<ProvidedMaterials.Draw> draws()
	{
		return taps.stream().filter(tap -> tap.drawn > 0)
				.map(tap -> new ProvidedMaterials.Draw(tap.slot, tap.offer.itemId(), tap.drawn)).toList();
	}

	public boolean isProvided(int itemId)
	{
		for (Tap tap : tapsOf(itemId))
			if (tap.left() > 0)
				return true;
		return false;
	}

	private List<Tap> tapsOf(int itemId)
	{
		return tapsByItem.getOrDefault(itemId, List.of());
	}

	/** Without what sources provide. */
	public int count(int itemId)
	{
		return counts.get(itemId);
	}

	public Int2IntOpenHashMap counts()
	{
		return counts;
	}

	public int mark()
	{
		return trail.size();
	}

	public void rewind(int mark)
	{
		while (trail.size() > mark)
		{
			long record = trail.removeLong(trail.size() - 1);
			int id = (int) (record >>> 32);
			int delta = (int) record;
			if (id < 0)
				budgets.addTo(~id, -delta);
			else if (id >= TAP)
				taps.get(id - TAP).draw(-delta);
			else
				counts.addTo(id, -delta);
		}
	}

	public int take(int itemId, int amount)
	{
		int taken = Math.min(amount, counts.get(itemId));
		if (taken > 0)
			apply(itemId, -taken);

		for (Tap tap : tapsOf(itemId))
		{
			int drawn = Math.min(amount - taken, tap.left());
			if (drawn <= 0)
				continue;

			tap.draw(drawn);
			log(TAP + tap.index, drawn);
			taken += drawn;
		}
		return taken;
	}

	public void add(int itemId, int amount)
	{
		if (amount > 0)
			apply(itemId, amount);
	}

	public int budget(int moduleIndex)
	{
		return budgets.get(moduleIndex);
	}

	public boolean pay(int moduleIndex, long cost)
	{
		int left = budgets.get(moduleIndex);
		if (left == BagModule.UNLIMITED || cost == 0)
			return true;
		if (cost > left)
			return false;

		budgets.put(moduleIndex, left - (int) cost);
		log(~moduleIndex, (int) -cost);
		return true;
	}

	private void apply(int itemId, int delta)
	{
		counts.addTo(itemId, delta);
		log(itemId, delta);
	}

	private void log(int id, int delta)
	{
		trail.add(((long) id << 32) | (delta & 0xFFFFFFFFL));
	}

	private static final class Budget
	{
		private long left;

		private Budget(int budget)
		{
			this.left = budget == BagModule.UNLIMITED ? Long.MAX_VALUE : budget;
		}
	}

	private static final class Tap
	{
		private final int index;
		private final int slot;
		private final ProvidedMaterials.Offer offer;
		private final Budget budget;
		private int drawn;

		private Tap(int index, int slot, ProvidedMaterials.Offer offer, Budget budget)
		{
			this.index = index;
			this.slot = slot;
			this.offer = offer;
			this.budget = budget;
		}

		private int left()
		{
			int left = offer.count() - drawn;
			return offer.cost() == 0 ? left : (int) Math.min(left, budget.left / offer.cost());
		}

		private void draw(int amount)
		{
			drawn += amount;
			budget.left -= (long) amount * offer.cost();
		}
	}
}

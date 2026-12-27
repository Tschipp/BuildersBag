// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntMaps;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongMaps;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.MaterialSource;
import tschipp.buildersbag.api.MaterialSources;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.bag.BagContainer;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;
import tschipp.buildersbag.crafting.planner.AvailabilitySolver;
import tschipp.buildersbag.crafting.planner.CountSearch;
import tschipp.buildersbag.crafting.planner.CraftingPlanner;
import tschipp.buildersbag.crafting.planner.LastSteps;
import tschipp.buildersbag.crafting.planner.ProvidedMaterials;
import tschipp.buildersbag.crafting.planner.VirtualInventory;
import tschipp.buildersbag.registry.ModBagModuleTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

public final class BagCraftingContext
{
	private final RecipeIndex index;
	private final boolean[] moduleEnabled;
	private final int[] moduleMaxDepth;
	private final int[] modulePriority;
	private final int[] moduleBudget;
	private final Int2ObjectLinkedOpenHashMap<BagModule> switchedOn = new Int2ObjectLinkedOpenHashMap<>();
	/** What each active button switches on: its own module's index, then those of its parts. */
	private final Map<ResourceKey<BagModule>, IntArrayList> buttons = new LinkedHashMap<>();

	private final Level level;
	private final ItemStack bag;
	/** The bag's own slots, then those its modules add. Used up in this order. */
	private final List<ItemStack> slots;
	private final int ownSlots;
	private final List<Expansion> expansions = new ArrayList<>();
	private List<ProvidedMaterials> sources;
	private AvailabilitySolver.Result reach;

	private final List<ItemStack> surplus = new ArrayList<>();

	private BagCraftingContext(RecipeIndex index, Level level, ItemStack bag)
	{
		this.index = index;
		this.moduleEnabled = new boolean[index.moduleCount()];
		this.moduleMaxDepth = new int[index.moduleCount()];
		this.modulePriority = new int[index.moduleCount()];
		this.moduleBudget = new int[index.moduleCount()];
		this.level = level;
		this.bag = bag;
		this.slots = new ArrayList<>(BagItem.getContents(bag));
		this.ownSlots = slots.size();
	}

	public static Optional<BagCraftingContext> of(ItemStack bag, Level level)
	{
		if (!BagItem.isUsable(bag))
			return Optional.empty();

		BagType type = BagItem.getType(bag).orElseThrow().value();
		BagCraftingContext context = new BagCraftingContext(RecipeIndexCache.get(level), level, bag);
		ModuleStates states = BagItem.getModuleStates(bag);

		for (Holder.Reference<BagModule> module : type.availableModules())
			if (states.isEnabled(module.key()))
				context.switchOn(module, states);

		return Optional.of(context);
	}

	public static Optional<BagCraftingContext> of(ItemStack bag, Level level, BagModuleType<?> needed)
	{
		return of(bag, level).filter(crafting -> crafting.isModuleActive(needed));
	}

	public static Optional<BagCraftingContext> ofSupplier(ItemStack bag, Level level)
	{
		return of(bag, level, ModBagModuleTypes.SUPPLIER.get());
	}

	private void switchOn(Holder.Reference<BagModule> module, ModuleStates states)
	{
		if (!module.value().isReady(states.get(module.key())))
			return;

		IntArrayList switched = new IntArrayList();
		activate(module.key(), module.value(), states, switched);
		for (Holder<BagModule> part : module.value().parts())
			part.unwrapKey().ifPresent(id -> activate(id, part.value(), states, switched));
		buttons.put(module.key(), switched);
	}

	private void activate(ResourceKey<BagModule> id, BagModule module, ModuleStates states, IntArrayList switched)
	{
		int moduleIndex = index.moduleIndex(id);
		if (moduleIndex < 0)
			return;   // only if the cached index was built from a different registry

		switched.add(moduleIndex);
		if (switchedOn.putIfAbsent(moduleIndex, module) != null)
			return;   // a pack may list a module on its own and in a combined one

		moduleMaxDepth[moduleIndex] = module.settings().maxDepth();
		modulePriority[moduleIndex] = module.settings().priority().weight();
		checkBudget(moduleIndex, module, states.get(id));

		List<ItemStack> added = moduleEnabled[moduleIndex] ? module.expansionSlots(states.get(id)) : List.of();
		if (added.isEmpty())
			return;
		expansions.add(new Expansion(id, module, moduleIndex, slots.size(), slots.size() + added.size()));
		slots.addAll(added);
	}

	private void checkBudget(int moduleIndex, BagModule module, ModuleState state)
	{
		moduleBudget[moduleIndex] = module.budget(state);
		moduleEnabled[moduleIndex] = module.isReady(state) && moduleBudget[moduleIndex] >= index.cheapestCost(moduleIndex);
	}

	public ItemStack bag()
	{
		return bag;
	}

	public boolean isModuleActive(BagModuleType<?> type)
	{
		return firstActive(type).isPresent();
	}

	private OptionalInt firstActive(BagModuleType<?> type)
	{
		return switchedOn.int2ObjectEntrySet().stream()
				.filter(module -> module.getValue().type() == type && moduleEnabled[module.getIntKey()])
				.mapToInt(Int2ObjectMap.Entry::getIntKey)
				.findFirst();
	}

	public boolean isModuleActive(ResourceKey<BagModule> module)
	{
		int moduleIndex = index.moduleIndex(module);
		return moduleIndex >= 0 && moduleEnabled[moduleIndex];
	}

	private List<ProvidedMaterials> sources()
	{
		if (sources == null)
			sources = ProvidedMaterials.in(slots, level);
		return sources;
	}

	private AvailabilitySolver.Result reach()
	{
		if (reach == null)
			reach = AvailabilitySolver.solve(index, materialIds(), moduleEnabled, moduleMaxDepth);
		return reach;
	}

	public AvailabilitySolver.Result availability()
	{
		List<ItemStack> withData = withData();
		if (withData.isEmpty())
			return reach();

		// Those can be placed too, but nothing can be made from them.
		boolean[] available = reach().available().clone();
		for (ItemStack stack : withData)
			available[RecipeIndex.itemId(stack.getItem())] = true;
		return new AvailabilitySolver.Result(available, reach().depth());
	}

	private List<ItemStack> material()
	{
		return stacks(BagSlots::isPlain);
	}

	private List<ItemStack> withData()
	{
		return stacks(stack -> !BagSlots.isPlain(stack));
	}

	private List<ItemStack> stacks(Predicate<ItemStack> wanted)
	{
		return slots.stream()
				.filter(stack -> !stack.isEmpty() && !BagContainer.isSource(stack) && wanted.test(stack))
				.toList();
	}

	private IntArrayList materialIds()
	{
		IntArrayList ids = new IntArrayList();
		for (ItemStack stack : material())
			ids.add(RecipeIndex.itemId(stack.getItem()));
		for (ProvidedMaterials source : sources())
			for (ProvidedMaterials.Offer offer : source.offers())
				ids.add(offer.itemId());
		return ids;
	}

	/** Includes what sources provide, but not what modules add. */
	public Set<Item> ownBlocks()
	{
		return blocksInSlots(0, ownSlots);
	}

	private Set<Item> blocksInSlots(int first, int end)
	{
		Set<Item> blocks = new LinkedHashSet<>();
		for (ItemStack stack : slots.subList(first, end))
			if (stack.getItem() instanceof BlockItem && !BagContainer.isSource(stack))
				blocks.add(stack.getItem());
		for (ProvidedMaterials source : sources())
			if (source.slot() >= first && source.slot() < end)
				for (ProvidedMaterials.Offer offer : source.offers())
					if (RecipeIndex.item(offer.itemId()) instanceof BlockItem)
						blocks.add(RecipeIndex.item(offer.itemId()));
		return blocks;
	}

	public List<Item> availableBlocks()
	{
		return blocksIn(availability());
	}

	/** Leaves out blocks the bag only has with data, as those can only be placed. */
	public List<Item> materialBlocks()
	{
		return blocksIn(reach());
	}

	private List<Item> blocksIn(AvailabilitySolver.Result result)
	{
		List<Item> blocks = new ArrayList<>();

		for (int itemId = 0; itemId < index.itemCount(); itemId++)
			if (result.isAvailable(itemId) && RecipeIndex.item(itemId) instanceof BlockItem)
				blocks.add(RecipeIndex.item(itemId));

		return blocks;
	}

	/** Plain while there are any, then one with components, e.g. a filled shulker box, which keeps them. */
	public ItemStack toPlace(Item block)
	{
		if (material().stream().noneMatch(stack -> stack.is(block))
				&& sources().stream().noneMatch(source -> source.has(RecipeIndex.itemId(block))))
			for (ItemStack stack : withData())
				if (stack.is(block))
					return stack.copyWithCount(1);

		return new ItemStack(block);
	}

	public int placeable(Item block, int most)
	{
		int withData = withData().stream().filter(stack -> stack.is(block)).mapToInt(ItemStack::getCount).sum();
		return withData >= most ? most : withData + makeable(RecipeIndex.itemId(block), most - withData);
	}

	/** What Palette or Random pick from. Empty means the selected block. */
	public List<Item> placementCandidates()
	{
		boolean palette = isModuleActive(ModBagModuleTypes.PALETTE.get());
		boolean random = isModuleActive(ModBagModuleTypes.RANDOM.get());

		if (palette)
		{
			List<Item> fromPalette = BagPalette.get(bag).stream()
					.map(Holder::value)
					.filter(block -> block instanceof BlockItem && availability().isAvailable(RecipeIndex.itemId(block)))
					.toList();

			if (!fromPalette.isEmpty())
				return fromPalette;
		}

		return random ? availableBlocks() : List.of();
	}

	/**
	 * For each active module, the blocks it can do the last step for, and those in slots it adds. The parts of a
	 * combined module count towards that one.
	 */
	public Map<ResourceKey<BagModule>, List<Item>> availableBlocksByModule()
	{
		Set<Item> own = ownBlocks();
		Set<Item> held = new HashSet<>(own);
		Map<ResourceKey<BagModule>, Set<Item>> byModule = new LinkedHashMap<>();

		for (Expansion expansion : expansions)
		{
			Set<Item> added = blocksInSlots(expansion.first, expansion.end);
			held.addAll(added);
			added.removeAll(own);
			if (!added.isEmpty())
				byModule.put(expansion.id, added);
		}

		LastSteps lastSteps = new LastSteps(index, reach(), moduleEnabled, moduleMaxDepth);
		for (Item block : materialBlocks())
		{
			if (held.contains(block))
				continue;
			IntSet modules = lastSteps.modulesFor(RecipeIndex.itemId(block));
			buttons.forEach((button, switched) ->
			{
				if (switched.intStream().anyMatch(modules::contains))
					byModule.computeIfAbsent(button, id -> new LinkedHashSet<>()).add(block);
			});
		}

		Map<ResourceKey<BagModule>, List<Item>> lists = new LinkedHashMap<>();
		byModule.forEach((id, blocks) -> lists.put(id, List.copyOf(blocks)));
		return lists;
	}

	public ItemStack take(int itemId, int count)
	{
		return prepare(itemId, count).map(this::commit).orElse(ItemStack.EMPTY);
	}

	public ItemStack take(ItemStack wanted, int count)
	{
		return prepare(wanted, count).map(this::commit).orElse(ItemStack.EMPTY);
	}

	public Optional<PreparedTake> prepare(ItemStack wanted, int count)
	{
		if (BagSlots.isPlain(wanted))
			return prepare(RecipeIndex.itemId(wanted.getItem()), count);

		if (countHeld(wanted) < count)
			return Optional.empty();
		return Optional.of(new PreparedTake(wanted.copyWithCount(count), List.of(), Int2IntMaps.EMPTY_MAP, List.of()));
	}

	private int countHeld(ItemStack wanted)
	{
		return stacks(stack -> ItemStack.isSameItemSameComponents(stack, wanted)).stream()
				.mapToInt(ItemStack::getCount).sum();
	}

	/** {@link #commit} this instead of planning again: because of the time budget, the answer could differ. */
	public Optional<PreparedTake> prepare(int itemId, int count)
	{
		return prepare(itemId, count, TimeUnit.MILLISECONDS.toNanos(Constants.SERVER_CONFIG.crafting.plannerTimeBudgetMs));
	}

	/** Running out of time counts as a no. {@link Long#MAX_VALUE} for no limit. */
	public Optional<PreparedTake> prepare(int itemId, int count, long timeBudgetNanos)
	{
		CraftingPlanner planner = new CraftingPlanner(index, reach(), moduleEnabled, moduleMaxDepth, modulePriority,
				Constants.SERVER_CONFIG.crafting.plannerNodeBudget, timeBudgetNanos);
		VirtualInventory inventory = virtualInventory();
		Int2IntOpenHashMap before = new Int2IntOpenHashMap(inventory.counts());

		return planner.plan(inventory, itemId, count).map(steps ->
		{
			Int2IntOpenHashMap change = new Int2IntOpenHashMap();
			for (Int2IntMap.Entry after : inventory.counts().int2IntEntrySet())
				change.put(after.getIntKey(), after.getIntValue() - before.get(after.getIntKey()));
			return new PreparedTake(new ItemStack(RecipeIndex.item(itemId), count), steps, change, inventory.draws());
		});
	}

	public int makeable(int itemId, int most)
	{
		return CountSearch.largest(count -> prepare(itemId, count).isPresent(), most, most);
	}

	public int makeable(ItemStack wanted, int most)
	{
		return BagSlots.isPlain(wanted) ? makeable(RecipeIndex.itemId(wanted.getItem()), most)
				: Math.min(countHeld(wanted), most);
	}

	/** Has no time limit, so trying it on a copy of the bag tells exactly what the bag will give. */
	public int takeUpTo(int itemId, int most)
	{
		int count = CountSearch.largest(asked -> prepare(itemId, asked, Long.MAX_VALUE).isPresent(), most, most);
		if (count > 0)
			commit(prepare(itemId, count, Long.MAX_VALUE).orElseThrow());
		return count;
	}

	public VirtualInventory virtualInventory()
	{
		VirtualInventory inventory = new VirtualInventory();
		for (ItemStack stack : material())
			inventory.seed(RecipeIndex.itemId(stack.getItem()), stack.getCount());
		sources().forEach(inventory::addSource);
		for (int moduleIndex : switchedOn.keySet())
			inventory.setBudget(moduleIndex, moduleBudget[moduleIndex]);
		return inventory;
	}

	/**
	 * @param change by item id, the output already left out. Empty for an output with components, which just gets
	 *               removed
	 */
	public record PreparedTake(ItemStack output, List<CraftingPlanner.Step> steps, Int2IntMap change,
			List<ProvidedMaterials.Draw> draws)
	{
		public int count()
		{
			return output.getCount();
		}
	}

	/** Only valid on the contents the take was prepared from. */
	public ItemStack commit(PreparedTake take)
	{
		if (!BagSlots.isPlain(take.output()))
			BagSlots.remove(slots, take.output(), take.count());
		draw(take.draws());
		apply(take.change());
		save();
		pay(costByModule(index, take.steps()));
		return take.output().copy();
	}

	private void draw(List<ProvidedMaterials.Draw> draws)
	{
		// All looked up first, as a source may turn into another item when it pays.
		List<MaterialSource> payers = draws.stream().map(draw -> MaterialSources.of(slots.get(draw.slot()))).toList();
		for (int i = 0; i < draws.size(); i++)
		{
			ProvidedMaterials.Draw draw = draws.get(i);
			ItemStack taken = new ItemStack(RecipeIndex.item(draw.itemId()), draw.count());
			slots.set(draw.slot(), payers.get(i).take(slots.get(draw.slot()), taken, level));
		}
	}

	public void giveBack(ItemStack blocks)
	{
		add(blocks, blocks.getCount());
		save();
	}

	public boolean compact()
	{
		List<ItemStack> contents = contents();
		List<ItemStack> compacted = new BagCompactor(index, moduleEnabled).compact(contents);

		// Merging should only ever need fewer slots, but don't risk losing items if it doesn't.
		if (compacted.size() > contents.size())
			return false;

		boolean changed = false;
		for (int slot = 0; slot < contents.size(); slot++)
		{
			ItemStack next = slot < compacted.size() ? compacted.get(slot) : ItemStack.EMPTY;
			changed |= !ItemStack.matches(contents.get(slot), next);
			contents.set(slot, next);
		}

		if (changed)
			save();

		return changed;
	}

	public List<ItemStack> drainSurplus()
	{
		List<ItemStack> drained = List.copyOf(surplus);
		surplus.clear();
		return drained;
	}

	public void giveSurplusTo(Player player)
	{
		for (ItemStack stack : drainSurplus())
			player.getInventory().placeItemBackInInventory(stack);
	}

	private List<ItemStack> contents()
	{
		return slots.subList(0, ownSlots);
	}

	private void add(ItemStack stack, int amount)
	{
		BagSlots.addStacks(surplus, stack, BagSlots.add(contents(), stack, amount));
	}

	/** Removals go first, so a full bag has room for the output. */
	private void apply(Int2IntMap change)
	{
		for (Int2IntMap.Entry entry : change.int2IntEntrySet())
			if (entry.getIntValue() < 0)
				BagSlots.remove(slots, new ItemStack(RecipeIndex.item(entry.getIntKey())), -entry.getIntValue());

		for (Int2IntMap.Entry entry : change.int2IntEntrySet())
			if (entry.getIntValue() > 0)
				add(new ItemStack(RecipeIndex.item(entry.getIntKey())), entry.getIntValue());
	}

	/** Stored stacks are never edited in place, that would neither sync nor save. */
	private void save()
	{
		BagItem.setContents(bag, contents());

		ModuleStates states = BagItem.getModuleStates(bag);
		for (Expansion expansion : expansions)
			states = states.with(expansion.id, expansion.module.withExpansionSlots(states.get(expansion.id),
					slots.subList(expansion.first, expansion.end)));
		if (!expansions.isEmpty())
			bag.set(ModContent.MODULE_STATES.get(), states);

		sources = null;
		reach = null;
	}

	public void pay(BagModuleType<?> type, int cost)
	{
		firstActive(type).ifPresent(moduleIndex -> pay(Int2LongMaps.singleton(moduleIndex, cost)));
	}

	private void pay(Int2LongMap costByModule)
	{
		ModuleStates before = BagItem.getModuleStates(bag);
		ModuleStates states = before;

		for (Int2LongMap.Entry entry : costByModule.int2LongEntrySet())
		{
			ResourceKey<BagModule> id = index.modules().get(entry.getIntKey());
			ModuleState state = states.get(id);
			int cost = (int) Math.min(entry.getLongValue(), Integer.MAX_VALUE);
			ModuleState paid = switchedOn.get(entry.getIntKey()).pay(state, cost, level);
			if (paid != state)
				states = states.with(id, paid);
		}

		if (states == before)
			return;

		bag.set(ModContent.MODULE_STATES.get(), states);
		for (int moduleIndex : switchedOn.keySet())
			checkBudget(moduleIndex, switchedOn.get(moduleIndex), states.get(index.modules().get(moduleIndex)));
		// A module that's off now takes its slots with it, like a backpack that wore out.
		expansions.removeIf(expansion ->
		{
			if (moduleEnabled[expansion.moduleIndex])
				return false;
			Collections.fill(slots.subList(expansion.first, expansion.end), ItemStack.EMPTY);
			return true;
		});
		sources = null;
		reach = null;
	}

	static Int2LongOpenHashMap costByModule(RecipeIndex index, List<CraftingPlanner.Step> steps)
	{
		Int2LongOpenHashMap costs = new Int2LongOpenHashMap();

		for (CraftingPlanner.Step step : steps)
		{
			if (step.isGroupConversion())
			{
				costs.addTo(index.groupModule(step.groupId()), step.batches());
				continue;
			}

			RecipeIndex.Conversion conversion = index.conversion(step.conversionId());
			if (conversion.cost() > 0)
				costs.addTo(conversion.moduleIndex(), (long) conversion.cost() * step.batches());
		}

		return costs;
	}

	private record Expansion(ResourceKey<BagModule> id, BagModule module, int moduleIndex, int first, int end)
	{
	}
}

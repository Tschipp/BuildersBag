// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.menu;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleSlot;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.bag.BagContainer;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.ModuleSlotsContainer;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.bag.SelectedBlockContainer;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.registry.ModContent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static tschipp.buildersbag.menu.BagMenuLayout.GRID_LEFT;
import static tschipp.buildersbag.menu.BagMenuLayout.GRID_TOP;
import static tschipp.buildersbag.menu.BagMenuLayout.HOTBAR_OFFSET;
import static tschipp.buildersbag.menu.BagMenuLayout.MAX_ROOM_BESIDE_SLOTS;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_COLUMN_HEIGHT;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_PANEL_BORDER;
import static tschipp.buildersbag.menu.BagMenuLayout.PANEL_WIDTH;
import static tschipp.buildersbag.menu.BagMenuLayout.SELECTED_SLOT_X;
import static tschipp.buildersbag.menu.BagMenuLayout.SELECTED_SLOT_Y;
import static tschipp.buildersbag.menu.BagMenuLayout.SLOT_SIZE;
import static tschipp.buildersbag.menu.BagMenuLayout.inventoryTop;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelHeight;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelX;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelY;
import static tschipp.buildersbag.menu.BagMenuLayout.moduleSlotX;
import static tschipp.buildersbag.menu.BagMenuLayout.sideMargin;

public class BagMenu extends AbstractContainerMenu
{
	private static final int ACTION_TOGGLE_ENABLED = 0;
	private static final int ACTION_TOGGLE_EXPANDED = 1;

	/** Negative so it can't collide with a module button id. */
	public static final int BUTTON_COMPACT = -1;

	private final ItemStack bag;
	private final BagLocation location;
	private final BagContainer contents;
	private final SelectedBlockContainer selected;
	private final List<ModuleEntry> modules = new ArrayList<>();

	private final int bagSlotCount;
	private final int firstPlayerSlot;
	private final int panelLeft;
	private ItemStack updatedFrom = ItemStack.EMPTY;

	public BagMenu(int containerId, Inventory playerInventory, BagLocation location)
	{
		super(ModContent.BAG_MENU.get(), containerId);

		this.location = location;
		this.bag = location.resolve(playerInventory.player);
		this.contents = new BagContainer(bag);
		this.selected = new SelectedBlockContainer(bag);
		this.bagSlotCount = contents.getContainerSize();

		// Modules first: they decide the image width, and the slots are placed relative to the panel.
		List<Holder.Reference<BagModule>> available = BagItem.getType(bag)
				.map(type -> type.value().availableModules()).orElse(List.of());
		this.panelLeft = sideMargin(available.size(), index -> modulePanelHeight(available.get(index).value()) > 0);

		addSlot(new SelectedBlockSlot(selected, panelLeft + SELECTED_SLOT_X, SELECTED_SLOT_Y));
		addBagSlots();
		addModuleSlots(available);

		this.firstPlayerSlot = slots.size();
		addPlayerSlots(playerInventory);
	}

	private void addBagSlots()
	{
		for (int slot = 0; slot < bagSlotCount; slot++)
		{
			int x = panelLeft + GRID_LEFT + (slot % 9) * SLOT_SIZE;
			int y = GRID_TOP + (slot / 9) * SLOT_SIZE;
			addSlot(new FilteredSlot(contents, slot, x, y));
		}
	}

	private void addModuleSlots(List<Holder.Reference<BagModule>> available)
	{
		for (Holder.Reference<BagModule> module : available)
		{
			int index = modules.size();
			int panelHeight = modulePanelHeight(module.value());
			if (panelHeight > MODULE_COLUMN_HEIGHT)
				throw new IllegalStateException("The panel of module " + module.key().location() + " would be "
						+ panelHeight + " pixels high, only " + MODULE_COLUMN_HEIGHT + " fit");
			int roomBeside = module.value().roomBesideSlots();
			if (roomBeside < 0 || roomBeside > MAX_ROOM_BESIDE_SLOTS)
				throw new IllegalStateException("Module " + module.key().location() + " wants " + roomBeside
						+ " pixels beside its slots, only 0 to " + MAX_ROOM_BESIDE_SLOTS + " are possible");

			List<ModuleSlot> definitions = BagModule.slotsOf(module.value());
			ModuleSlotsContainer container = new ModuleSlotsContainer(bag, module.key(), definitions);
			int panelY = modulePanelY(index, panelHeight);
			Map<String, PanelSlot> panelSlots = new LinkedHashMap<>();

			for (int slot = 0; slot < definitions.size(); slot++)
			{
				PanelSlot panelSlot = new PanelSlot(container, slot,
						panelLeft + modulePanelX(index) + moduleSlotX(roomBeside) + 1,
						panelY + MODULE_PANEL_BORDER + 1 + slot * SLOT_SIZE, index);
				addSlot(panelSlot);
				if (panelSlots.put(definitions.get(slot).name(), panelSlot) != null)
					throw new IllegalStateException("Module " + module.key().location() + " has two slots called "
							+ definitions.get(slot).name());
			}

			modules.add(new ModuleEntry(module.key(), module.value(), panelSlots, panelY, panelHeight));
		}
	}

	private void addPlayerSlots(Inventory playerInventory)
	{
		int top = inventoryTop(rows());

		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				addSlot(new Slot(playerInventory, column + row * 9 + 9, panelLeft + GRID_LEFT + column * SLOT_SIZE,
						top + row * SLOT_SIZE));

		for (int column = 0; column < 9; column++)
			addSlot(new BagAwareSlot(playerInventory, column, panelLeft + GRID_LEFT + column * SLOT_SIZE,
					top + 3 * SLOT_SIZE + HOTBAR_OFFSET));
	}

	public int panelLeft()
	{
		return panelLeft;
	}

	public int imageWidth()
	{
		return PANEL_WIDTH + 2 * panelLeft;
	}

	public int rows()
	{
		return Math.max(1, (bagSlotCount + 8) / 9);
	}

	public ItemStack bag()
	{
		return bag;
	}

	public List<ModuleEntry> modules()
	{
		return modules;
	}

	public ModuleState moduleState(ModuleEntry entry)
	{
		return BagItem.getModuleStates(bag).get(entry.id());
	}

	/**
	 * For the client: an update replaces the bag in the inventory with a new stack, while the menu keeps the one it was
	 * opened with.
	 */
	public void updateModuleData(Player player)
	{
		ItemStack current = location.resolve(player);
		if (current == bag || current == updatedFrom || !current.is(bag.getItem()))
			return;

		updatedFrom = current;
		ModuleStates states = BagItem.getModuleStates(bag);
		for (ModuleEntry entry : modules)
		{
			ModuleState own = states.get(entry.id());
			ModuleState updated = BagItem.getModuleStates(current).get(entry.id()).withEnabled(own.enabled())
					.withExpanded(own.expanded());
			for (String slot : entry.slots().keySet())
				updated = updated.withSlot(slot, own.slot(slot));
			if (!updated.equals(own))
				states = states.with(entry.id(), updated);
		}
		bag.set(ModContent.MODULE_STATES.get(), states);
	}

	/** Two that would overlap can both be marked as expanded, e.g. after an upgrade. Then only the first one shows. */
	public boolean isPanelOpen(int moduleIndex)
	{
		ModuleEntry entry = modules.get(moduleIndex);
		return entry.hasPanel() && moduleState(entry).expanded() && IntStream.range(0, moduleIndex)
				.noneMatch(other -> panelsOverlap(other, moduleIndex) && isPanelOpen(other));
	}

	private boolean panelsOverlap(int first, int second)
	{
		ModuleEntry a = modules.get(first);
		ModuleEntry b = modules.get(second);
		return a.hasPanel() && b.hasPanel() && modulePanelX(first) == modulePanelX(second)
				&& a.panelY() < b.panelY() + b.panelHeight() && b.panelY() < a.panelY() + a.panelHeight();
	}

	public static int buttonFor(int moduleIndex, boolean expand)
	{
		return moduleIndex * 2 + (expand ? ACTION_TOGGLE_EXPANDED : ACTION_TOGGLE_ENABLED);
	}

	@Override
	public boolean clickMenuButton(Player player, int id)
	{
		if (id == BUTTON_COMPACT)
		{
			BagCraftingContext.of(bag, player.level()).ifPresent(BagCraftingContext::compact);
			return true;
		}

		int moduleIndex = id / 2;
		if (moduleIndex < 0 || moduleIndex >= modules.size())
			return false;

		ResourceKey<BagModule> module = modules.get(moduleIndex).id();
		ModuleStates states = BagItem.getModuleStates(bag);
		ModuleState state = states.get(module);

		if (id % 2 == ACTION_TOGGLE_EXPANDED)
		{
			boolean open = !isPanelOpen(moduleIndex);
			states = states.with(module, state.withExpanded(open));
			if (open)
				states = closeCoveredPanels(states, moduleIndex);
		}
		else
			states = states.with(module, state.withEnabled(!state.enabled()));

		bag.set(ModContent.MODULE_STATES.get(), states);
		return true;
	}

	private ModuleStates closeCoveredPanels(ModuleStates states, int openedModule)
	{
		for (int other = 0; other < modules.size(); other++)
		{
			ModuleState state = states.get(modules.get(other).id());
			if (other != openedModule && state.expanded() && panelsOverlap(other, openedModule))
				states = states.with(modules.get(other).id(), state.withExpanded(false));
		}
		return states;
	}

	@Override
	public void clicked(int slotId, int button, ClickType clickType, Player player)
	{
		if (slotId >= 0 && slotId < slots.size() && slots.get(slotId) instanceof SelectedBlockSlot slot)
		{
			ItemStack carried = getCarried();
			if (carried.isEmpty())
				slot.container.setItem(0, ItemStack.EMPTY);
			else if (slot.mayPlace(carried))
				slot.container.setItem(0, carried.copyWithCount(1));
			return;
		}

		super.clicked(slotId, button, clickType, player);
	}

	/**
	 * Not from closed panels, where nobody would see it, nor from the selected-block slot, which holds no real item.
	 */
	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot)
	{
		return slot.isActive() && !(slot instanceof SelectedBlockSlot);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index)
	{
		Slot slot = slots.get(index);
		if (!slot.hasItem() || !slot.isActive())
			return ItemStack.EMPTY;

		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();

		if (index >= firstPlayerSlot)
		{
			if (!moveToOpenPanel(stack) && !moveItemStackTo(stack, 1, 1 + bagSlotCount, false))
				return ItemStack.EMPTY;
		}
		else if (!moveItemStackTo(stack, firstPlayerSlot, slots.size(), true))
		{
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();

		return original;
	}

	private boolean moveToOpenPanel(ItemStack stack)
	{
		for (ModuleEntry module : modules)
			for (Slot slot : module.slots().values())
				// Vanilla would add to a stack without asking whether the slot still takes more of it.
				if (slot.isActive() && slot.mayPlace(stack) && moveItemStackTo(stack, slot.index, slot.index + 1, false))
					return true;
		return false;
	}

	/** Compared by identity: if the bag stack is moved or replaced, the menu closes. */
	@Override
	public boolean stillValid(Player player)
	{
		return !bag.isEmpty() && location.resolve(player) == bag;
	}

	public record ModuleEntry(ResourceKey<BagModule> id, BagModule module, Map<String, PanelSlot> slots, int panelY,
			int panelHeight)
	{
		public boolean hasPanel()
		{
			return panelHeight > 0;
		}
	}

	/** A plain slot takes anything, even the open bag itself. */
	private static class FilteredSlot extends Slot
	{
		private FilteredSlot(Container container, int slot, int x, int y)
		{
			super(container, slot, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack)
		{
			return container.canPlaceItem(getContainerSlot(), stack);
		}
	}

	public class PanelSlot extends FilteredSlot
	{
		private final int moduleIndex;

		private PanelSlot(Container container, int slot, int x, int y, int moduleIndex)
		{
			super(container, slot, x, y);
			this.moduleIndex = moduleIndex;
		}

		@Override
		public boolean isActive()
		{
			return isPanelOpen(moduleIndex);
		}
	}

	private static class SelectedBlockSlot extends FilteredSlot
	{
		private SelectedBlockSlot(Container container, int x, int y)
		{
			super(container, 0, x, y);
		}
	}

	private class BagAwareSlot extends Slot
	{
		private BagAwareSlot(Container container, int slot, int x, int y)
		{
			super(container, slot, x, y);
		}

		@Override
		public boolean mayPickup(Player player)
		{
			return getItem() != bag;
		}
	}
}

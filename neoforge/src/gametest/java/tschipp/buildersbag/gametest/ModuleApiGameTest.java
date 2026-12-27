// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import io.netty.buffer.Unpooled;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.gametest.TestAddon.KilnModule;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.menu.BagMenuLayout;
import tschipp.buildersbag.module.builtin.CombinedModule;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestAddon.CONJURER;
import static tschipp.buildersbag.gametest.TestAddon.KILN;
import static tschipp.buildersbag.gametest.TestAddon.module;
import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.INVENTORY_SLOT;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.named;
import static tschipp.buildersbag.gametest.TestSupport.open;
import static tschipp.buildersbag.gametest.TestSupport.shiftClick;
import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModuleApiGameTest
{
	private static final int FIRST_BAG_SLOT = 1;

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anotherModsBackpackNeedsOnlyJson(GameTestHelper helper)
	{
		addsItsSlots(helper, module("backpack"), TestAddon.Backpack.holding(new ItemStack(Items.OAK_LOG, 3)));
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void contentsInAComponentOfItsOwnNeedASmallType(GameTestHelper helper)
	{
		addsItsSlots(helper, module("pouch"), TestAddon.PouchModule.holding(new ItemStack(Items.OAK_LOG, 3)));
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatWearsOutTakesItsSlotsWithIt(GameTestHelper helper)
	{
		ResourceKey<BagModule> id = module("pouch");
		ItemStack bag = enable(bag(id), id);
		ItemStack pouch = TestAddon.PouchModule.holding(new ItemStack(Items.OAK_LOG, 3));
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(id, states.get(id).withTool(pouch)));

		BagCraftingContext crafting = BagCraftingContext.of(bag, helper.getLevel()).orElseThrow();
		if (!crafting.availableBlocks().equals(List.of(Items.OAK_LOG)))
			helper.fail("the pouch has logs, got " + crafting.availableBlocks());
		crafting.pay(TestAddon.PouchModule.TYPE, pouch.getMaxDamage());
		if (!crafting.availableBlocks().isEmpty() || !crafting.take(new ItemStack(Items.OAK_LOG), 1).isEmpty())
			helper.fail("the pouch is gone, so its logs are too");
		if (!BagItem.getModuleStates(bag).get(id).tool().isEmpty())
			helper.fail("the slot should be empty, got " + BagItem.getModuleStates(bag).get(id).tool());
		helper.succeed();
	}

	private static void addsItsSlots(GameTestHelper helper, ResourceKey<BagModule> id, ItemStack container)
	{
		ItemStack bag = enable(enable(bag(id, ModBagModules.CRAFTING), id), ModBagModules.CRAFTING);
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(id, states.get(id).withTool(container)));

		BagCraftingContext crafting = BagCraftingContext.of(bag, helper.getLevel()).orElseThrow();
		if (crafting.take(new ItemStack(Items.OAK_PLANKS), 5).getCount() != 5)
			helper.fail("three logs should make five planks");
		ItemStack left = BagItem.getModuleStates(bag).get(id).tool();
		if (left.getComponents().stream().noneMatch(component -> component.value() instanceof ItemContainerContents contents
				&& contents.stream().mapToInt(ItemStack::getCount).sum() == 1))
			helper.fail("one log should be left, got " + left.getComponents());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void eachSlotTakesOnlyItsItems(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = open(player, bag(module("kiln")));
		Slot mould = slot(menu, 0, KilnModule.MOULD);
		Slot glaze = slot(menu, 0, KilnModule.GLAZE);
		press(menu, player, 0);

		click(menu, player, mould, new ItemStack(Items.GLOWSTONE_DUST));
		click(menu, player, mould, named(new ItemStack(Items.SHEARS)));
		click(menu, player, glaze, new ItemStack(Items.SHEARS));
		if (mould.hasItem() || glaze.hasItem())
			helper.fail("dust and named shears don't go into the mould slot, and shears not into the glaze slot");

		shiftClick(menu, player, new ItemStack(Items.GLOWSTONE_DUST, 5));
		shiftClick(menu, player, new ItemStack(Items.SHEARS));
		shiftClick(menu, player, named(new ItemStack(Items.SHEARS)));
		if (!mould.getItem().is(Items.SHEARS) || !holds(glaze, Items.GLOWSTONE_DUST, 5))
			helper.fail("expected shears and 5 dust, got " + mould.getItem() + " and " + glaze.getItem());
		if (!menu.getSlot(FIRST_BAG_SLOT).getItem().is(Items.SHEARS))
			helper.fail("the named shears fit neither slot and should be in the bag");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aChangedAmountIsAChangedBag(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bag(KILN);
		BagMenu menu = open(player, bag);
		Slot glaze = slot(menu, 0, KilnModule.GLAZE);
		press(menu, player, 0);
		shiftClick(menu, player, new ItemStack(Items.GLOWSTONE_DUST, 5));

		ItemStack sent = bag.copy();
		shiftClick(menu, player, new ItemStack(Items.GLOWSTONE_DUST, 3));
		expectChange(helper, sent, bag, 5, 8, "adding to the stack");

		sent = bag.copy();
		menu.setCarried(ItemStack.EMPTY);
		menu.clicked(glaze.index, 1, ClickType.PICKUP, player);
		expectChange(helper, sent, bag, 8, 4, "taking half of it");

		sent = bag.copy();
		menu.setCarried(ItemStack.EMPTY);
		player.getInventory().setItem(INVENTORY_SLOT, ItemStack.EMPTY);
		menu.clicked(glaze.index, 0, ClickType.QUICK_MOVE, player);
		expectChange(helper, sent, bag, 4, 0, "shift-clicking it out");
		helper.succeed();
	}

	private static void expectChange(GameTestHelper helper, ItemStack before, ItemStack after, int from, int to, String how)
	{
		int had = state(before, KILN).slot(KilnModule.GLAZE).getCount();
		int has = state(after, KILN).slot(KilnModule.GLAZE).getCount();
		if (had != from || has != to || ItemStack.matches(before, after))
			helper.fail(how + " should go from " + from + " to " + to + " and be a change, went from " + had + " to " + has);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatNoLongerFitsCanBeTakenOut(GameTestHelper helper)
	{
		ItemStack bag = kiln(20, named(new ItemStack(Items.SHEARS)));
		if (context(helper, bag).isModuleActive(KILN))
			helper.fail("the kiln must not work with shears it doesn't accept");

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = open(player, bag);
		press(menu, player, 0);
		menu.clicked(slot(menu, 0, KilnModule.MOULD).index, 0, ClickType.PICKUP, player);
		if (!menu.getCarried().is(Items.SHEARS) || !state(bag, KILN).slot(KilnModule.MOULD).isEmpty())
			helper.fail("the shears should come out");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void doubleClickingLeavesClosedPanelsAlone(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = kiln(7, new ItemStack(Items.SHEARS));
		BagMenu menu = open(player, bag);
		Slot glaze = slot(menu, 0, KilnModule.GLAZE);

		collect(menu, player, Items.GLOWSTONE_DUST);
		if (menu.getCarried().getCount() != 1 || !holds(glaze, Items.GLOWSTONE_DUST, 7))
			helper.fail("the closed panel should keep its dust, has " + glaze.getItem());

		press(menu, player, 0);
		collect(menu, player, Items.GLOWSTONE_DUST);
		if (menu.getCarried().getCount() != 8 || glaze.hasItem())
			helper.fail("the open one should give it up, still has " + glaze.getItem());

		menu.setCarried(new ItemStack(Items.DIAMOND_BLOCK));
		menu.clicked(0, 0, ClickType.PICKUP, player);
		collect(menu, player, Items.DIAMOND_BLOCK);
		if (menu.getCarried().getCount() != 1 || !menu.getSlot(0).hasItem())
			helper.fail("the selected block must stay, holding " + menu.getCarried());
		helper.succeed();
	}

	private static void collect(BagMenu menu, Player player, Item item)
	{
		menu.setCarried(new ItemStack(item));
		menu.clicked(FIRST_BAG_SLOT, 0, ClickType.PICKUP_ALL, player);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void openingAPanelClosesTheOnesItCovers(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bag(KILN, module("one_slot"), module("eight_slots"), module("no_slots"), module("supplier"),
				module("two_slots"));
		BagMenu menu = open(player, bag);

		press(menu, player, 5);
		press(menu, player, 0);
		expectOpen(helper, menu, 0, 5);
		press(menu, player, 1);
		expectOpen(helper, menu, 1, 5);
		press(menu, player, 3);
		expectOpen(helper, menu, 1, 3, 5);
		press(menu, player, 2);
		expectOpen(helper, menu, 2, 5);
		press(menu, player, 2);
		expectOpen(helper, menu, 5);
		press(menu, player, 4);
		expectOpen(helper, menu, 5);

		for (ResourceKey<BagModule> module : List.of(KILN, module("one_slot")))
			set(bag, module, state(bag, module).withExpanded(true));
		expectOpen(helper, menu, 0, 5);
		press(menu, player, 1);
		expectOpen(helper, menu, 1, 5);
		press(menu, player, 1);
		expectOpen(helper, menu, 5);
		helper.succeed();
	}

	private static void expectOpen(GameTestHelper helper, BagMenu menu, Integer... expected)
	{
		for (int index = 0; index < menu.modules().size(); index++)
		{
			boolean open = List.of(expected).contains(index);
			if (menu.isPanelOpen(index) != open)
				helper.fail("panel " + index + " should be " + (open ? "open" : "closed"));

			BagMenu.ModuleEntry module = menu.modules().get(index);
			int y = module.panelY() + 8;
			for (Slot slot : module.slots().values())
			{
				if (slot.isActive() != open)
					helper.fail("the slots of panel " + index + " should be " + (open ? "active" : "inactive"));
				if (slot.y != y)
					helper.fail("a slot of panel " + index + " should be at " + y + ", is at " + slot.y);
				y += BagMenuLayout.SLOT_SIZE;
			}
		}
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void roomBesideTheSlotsMovesThem(GameTestHelper helper)
	{
		BagMenu menu = open(helper.makeMockPlayer(GameType.SURVIVAL), bag(module("one_slot"), module("room_beside")));
		Slot plain = menu.modules().get(0).slots().get("a");
		Slot moved = menu.modules().get(1).slots().get("a");
		if (plain.x - moved.x != 3)
			helper.fail("6 pixels beside it should move a slot 3 to the left, not " + (plain.x - moved.x));
		if (menu.imageWidth() != 304)
			helper.fail("the screen should stay 304 wide, not " + menu.imageWidth());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void slotsThatCannotWorkAreReported(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (String broken : List.of("nine_slots", "same_names", "too_much_beside"))
			try
			{
				open(player, bag(module(broken)));
				helper.fail(broken + " should not open");
			}
			catch (IllegalStateException expected)
			{
				if (!expected.getMessage().contains("buildersbag_test:" + broken))
					helper.fail("the error should name the module: " + expected.getMessage());
			}
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aCombinedModuleLeavesOutThoseWithSlots(GameTestHelper helper)
	{
		Registry<BagModule> registry = helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY);
		Holder<BagModule> kiln = registry.getHolderOrThrow(KILN);
		Holder<BagModule> sponges = registry.getHolderOrThrow(module("sponges"));

		CombinedModule combined = new CombinedModule(HolderSet.direct(kiln, sponges), kiln.value().settings());
		if (!combined.parts().equals(List.of(sponges)))
			helper.fail("only the sponges need no slot, got " + combined.parts());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aModuleOnlyDoesAsMuchAsItCan(GameTestHelper helper)
	{
		ItemStack bag = kiln(2, new ItemStack(Items.SHEARS), new ItemStack(Items.CLAY, 64));
		BagCraftingContext crafting = context(helper, bag);
		int bricks = RecipeIndex.itemId(Items.BRICKS);

		if (crafting.makeable(bricks, 64) != 5)
			helper.fail("two dust are enough for 5 blocks, not " + crafting.makeable(bricks, 64));
		if (!crafting.take(bricks, 6).isEmpty())
			helper.fail("a sixth can't be paid for");
		expectKiln(helper, bag, 2, 0, 0);

		if (crafting.take(bricks, 1).getCount() != 1)
			helper.fail("one should be no problem");
		expectKiln(helper, bag, 1, 6, 4);

		if (crafting.take(bricks, 4).getCount() != 4)
			helper.fail("nor the other four");
		expectKiln(helper, bag, 0, 0, 20);
		expectInBag(helper, bag, Items.CLAY, 59);

		if (crafting.isModuleActive(KILN) || context(helper, bag).isModuleActive(KILN))
			helper.fail("without dust the kiln is off");
		if (crafting.availableBlocks().contains(Items.BRICKS))
			helper.fail("so the bag can't make bricks any more");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void oneByOneCostsTheSameAsAllAtOnce(GameTestHelper helper)
	{
		ItemStack together = kiln(5, new ItemStack(Items.SHEARS), new ItemStack(Items.CLAY, 64));
		ItemStack single = together.copy();
		int bricks = RecipeIndex.itemId(Items.BRICKS);

		context(helper, together).take(bricks, 11);
		for (int i = 0; i < 11; i++)
			context(helper, single).take(bricks, 1);

		expectKiln(helper, together, 0, 6, 44);
		if (!ItemStack.matches(together, single))
			helper.fail("expected the same, got " + state(together, KILN) + " and " + state(single, KILN));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBrokenToolSwitchesTheModuleOff(GameTestHelper helper)
	{
		ItemStack shears = new ItemStack(Items.SHEARS);
		shears.setDamageValue(shears.getMaxDamage() - 1);
		ItemStack bag = kiln(5, shears, new ItemStack(Items.CLAY, 64));
		BagCraftingContext crafting = context(helper, bag);

		crafting.take(RecipeIndex.itemId(Items.BRICKS), 1);
		if (!state(bag, KILN).slot(KilnModule.MOULD).isEmpty() || crafting.isModuleActive(KILN))
			helper.fail("the shears should have broken, and the kiln should be off");
		if (KilnModule.charge(state(bag, KILN)) != 6 || state(bag, KILN).slot(KilnModule.GLAZE).getCount() != 4)
			helper.fail("the rest should be unharmed, is " + state(bag, KILN));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void creationsOnlyMakeWhatIsAskedFor(GameTestHelper helper)
	{
		ItemStack bag = enable(bag(CONJURER, ModBagModules.CRAFTING, ModBagModules.RANDOM), ModBagModules.CRAFTING);
		set(bag, CONJURER, ModuleState.DEFAULT.withEnabled(true).with(KilnModule.CHARGE, 10));
		BagItem.setContents(bag, List.of(new ItemStack(Items.OBSIDIAN)));
		BagCraftingContext crafting = context(helper, enable(bag, ModBagModules.RANDOM));

		if (crafting.makeable(new ItemStack(Items.OBSIDIAN), 64) != 4)
			helper.fail("one is in the bag and 10 pays for 3, not " + crafting.makeable(new ItemStack(Items.OBSIDIAN), 64));
		if (crafting.makeable(new ItemStack(Items.OAK_PLANKS), 1) != 0)
			helper.fail("a created log is no material");
		if (crafting.makeable(new ItemStack(Items.BEDROCK), 1) != 0)
			helper.fail("a conversion without ingredients would be free");

		if (!crafting.availableBlocks().equals(List.of(Items.OBSIDIAN))
				|| !crafting.placementCandidates().equals(List.of(Items.OBSIDIAN)))
			helper.fail("only the bag's own block is listed, got " + crafting.availableBlocks());
		if (!crafting.availableBlocksByModule().isEmpty())
			helper.fail("nothing to filter by, got " + crafting.availableBlocksByModule());

		if (crafting.take(new ItemStack(Items.OBSIDIAN), 3).getCount() != 3 || KilnModule.charge(state(bag, CONJURER)) != 4)
			helper.fail("two created ones cost 6, left are " + KilnModule.charge(state(bag, CONJURER)));
		expectInBag(helper, bag, Items.OBSIDIAN, 0);
		if (!crafting.take(new ItemStack(Items.OAK_LOG), 1).isEmpty() || KilnModule.charge(state(bag, CONJURER)) != 4)
			helper.fail("a log costs 5");
		helper.succeed();
	}

	private static void expectKiln(GameTestHelper helper, ItemStack bag, int dust, int charge, int damage)
	{
		ModuleState state = state(bag, KILN);
		if (state.slot(KilnModule.GLAZE).getCount() != dust || KilnModule.charge(state) != charge
				|| state.slot(KilnModule.MOULD).getDamageValue() != damage)
			helper.fail("expected " + dust + " dust, a charge of " + charge + " and " + damage + " damage, got " + state);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void slotsAndDataAreSavedAndSynced(GameTestHelper helper)
	{
		RegistryAccess registries = helper.getLevel().registryAccess();
		ItemStack bag = usedKiln(helper);

		ItemStack loaded = ItemStack.parse(registries, bag.save(registries)).orElseThrow();
		if (!ItemStack.matches(bag, loaded))
			helper.fail("saving changed " + state(bag, KILN) + " to " + state(loaded, KILN));

		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		ItemStack.STREAM_CODEC.encode(buffer, bag);
		ItemStack received = ItemStack.STREAM_CODEC.decode(buffer);
		if (!ItemStack.matches(bag, received))
			helper.fail("syncing changed " + state(bag, KILN) + " to " + state(received, KILN));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void whatARemovedModAddedTakesNothingElseWithIt(GameTestHelper helper)
	{
		RegistryAccess registries = helper.getLevel().registryAccess();
		CompoundTag states = componentsOf((CompoundTag) usedKiln(helper).save(registries))
				.getCompound("buildersbag:module_states");
		CompoundTag kiln = states.getCompound("buildersbag_test:kiln");
		kiln.getCompound("slots").getCompound(KilnModule.MOULD).putString("id", "gone:shears");
		kiln.getCompound("data").putInt("gone:heat", 3);

		ModuleState loaded = state(load(helper, KILN, kiln), KILN);
		if (!loaded.enabled() || !loaded.slot(KilnModule.MOULD).isEmpty()
				|| loaded.slot(KilnModule.GLAZE).getCount() != 1 || KilnModule.charge(loaded) != 6)
			helper.fail("only the shears and the heat should be gone, got " + loaded);
		helper.succeed();
	}

	private static ItemStack load(GameTestHelper helper, ResourceKey<BagModule> module, CompoundTag state)
	{
		RegistryAccess registries = helper.getLevel().registryAccess();
		CompoundTag saved = (CompoundTag) supplyingBag(helper).save(registries);
		componentsOf(saved).getCompound("buildersbag:module_states").put(module.location().toString(), state);

		ItemStack loaded = ItemStack.parse(registries, saved).orElseThrow();
		if (!BagItem.getModuleStates(loaded).isEnabled(ModBagModules.SUPPLIER) || BagItem.getType(loaded).isEmpty())
			helper.fail("the rest of the bag should still be there: " + loaded.getComponents());
		return loaded;
	}

	private static CompoundTag componentsOf(CompoundTag stack)
	{
		return stack.getCompound("components");
	}

	private static ItemStack usedKiln(GameTestHelper helper)
	{
		ItemStack shears = new ItemStack(Items.SHEARS);
		shears.setDamageValue(4);
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		set(bag, KILN, ModuleState.DEFAULT.withEnabled(true).withSlot(KilnModule.MOULD, shears)
				.withSlot(KilnModule.GLAZE, new ItemStack(Items.GLOWSTONE_DUST)).with(KilnModule.CHARGE, 6));
		return bag;
	}

	private static ItemStack kiln(int dust, ItemStack shears, ItemStack... contents)
	{
		ItemStack bag = bag(KILN);
		BagItem.setContents(bag, List.of(contents));
		set(bag, KILN, ModuleState.DEFAULT.withEnabled(true).withSlot(KilnModule.MOULD, shears)
				.withSlot(KilnModule.GLAZE, new ItemStack(Items.GLOWSTONE_DUST, dust)));
		return bag;
	}

	@SafeVarargs
	private static ItemStack bag(ResourceKey<BagModule>... modules)
	{
		return BagItem.create(Holder.direct(new BagType(9, TestSupport.modules(modules),
				Optional.empty(), Constants.id("bag/tier_1"), Component.literal("Addon bag"), 0)));
	}

	private static ModuleState state(ItemStack bag, ResourceKey<BagModule> module)
	{
		return BagItem.getModuleStates(bag).get(module);
	}

	private static void set(ItemStack bag, ResourceKey<BagModule> module, ModuleState state)
	{
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(module, state));
	}

	private static Slot slot(BagMenu menu, int module, String name)
	{
		return menu.modules().get(module).slots().get(name);
	}

	private static void press(BagMenu menu, Player player, int module)
	{
		menu.clickMenuButton(player, BagMenu.buttonFor(module, true));
	}

	private static void click(BagMenu menu, Player player, Slot slot, ItemStack stack)
	{
		menu.setCarried(stack);
		menu.clicked(slot.index, 0, ClickType.PICKUP, player);
	}

	private static boolean holds(Slot slot, Item item, int count)
	{
		return slot.getItem().is(item) && slot.getItem().getCount() == count;
	}
}

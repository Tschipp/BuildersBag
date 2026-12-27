// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSettings.Priority;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.bag.WornBags;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.module.builtin.SimpleModule;
import tschipp.buildersbag.registry.ModBagModuleTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

final class TestSupport
{
	static final String EMPTY_TEMPLATE = "empty";

	static final int DIAMONDS = 5;

	static final int INVENTORY_SLOT = Inventory.INVENTORY_SIZE - 1;

	/** From the Shulker Boxes add-on, which has no code to name it. */
	static final ResourceKey<BagModule> SHULKER_BOX = ResourceKey.create(BagModule.REGISTRY,
			ResourceLocation.fromNamespaceAndPath("buildersbag_shulkerbox", "shulker_box"));

	private TestSupport()
	{
	}

	static ItemStack bagOf(GameTestHelper helper, ResourceKey<BagType> type, ItemStack... contents)
	{
		ItemStack bag = BagItem.create(helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getHolderOrThrow(type));
		if (contents.length > 0)
			BagItem.setContents(bag, List.of(contents));
		return bag;
	}

	static ItemStack supplyingBag(GameTestHelper helper, ItemStack... contents)
	{
		return enable(bagOf(helper, ModBagTypes.TIER_FIVE, contents), ModBagModules.SUPPLIER);
	}

	@SafeVarargs
	static HolderSet<BagModule> modules(ResourceKey<BagModule>... ids)
	{
		Registry<BagModule> registry = ServerLifecycleHooks.getCurrentServer().registryAccess()
				.registryOrThrow(BagModule.REGISTRY);
		return HolderSet.direct(Stream.of(ids).map(registry::getHolderOrThrow).toList());
	}

	static ItemStack enable(ItemStack bag, ResourceKey<BagModule> module)
	{
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(module, states.get(module).withEnabled(true)));
		return bag;
	}

	static BagCraftingContext context(GameTestHelper helper, ItemStack bag)
	{
		return BagCraftingContext.of(bag, helper.getLevel())
				.orElseThrow(() -> new AssertionError("the bag has no bag_type component"));
	}

	static int total(ItemStack bag, Item item)
	{
		return BagItem.getContents(bag).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	static ItemStack filledBox()
	{
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, DIAMONDS))));
		return box;
	}

	static ItemStack named(ItemStack stack)
	{
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
		return stack;
	}

	static boolean holdsFilledBox(ItemStack bag)
	{
		return BagItem.getContents(bag).stream().filter(stack -> ItemStack.matches(stack, filledBox())).count() == 1;
	}

	static int diamondsInBox(GameTestHelper helper, BlockPos pos)
	{
		helper.assertBlockPresent(Blocks.SHULKER_BOX, pos);
		ShulkerBoxBlockEntity box = helper.getBlockEntity(pos);
		return box.countItem(Items.DIAMOND);
	}

	static void expectInBag(GameTestHelper helper, ItemStack bag, Item item, int expected)
	{
		int actual = total(bag, item);
		if (actual != expected)
			helper.fail("expected " + expected + " " + item + " in the bag, found " + actual);
	}

	static void expect(GameTestHelper helper, String what, int expected, int actual)
	{
		if (actual != expected)
			helper.fail(what + ": expected " + expected + ", got " + actual);
	}

	static BagMenu open(Player player, ItemStack bag)
	{
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);
		return new BagMenu(0, player.getInventory(), BagLocation.ofHand(InteractionHand.MAIN_HAND));
	}

	static void shiftClick(BagMenu menu, Player player, ItemStack stack)
	{
		player.getInventory().setItem(INVENTORY_SLOT, stack);
		for (Slot slot : menu.slots)
			if (slot.container == player.getInventory() && slot.getContainerSlot() == INVENTORY_SLOT)
				menu.clicked(slot.index, 0, ClickType.QUICK_MOVE, player);
	}

	static int chippedGroup(RecipeIndex index, int itemId)
	{
		int chipped = index.moduleIndex(ModBagModules.CHIPPED);
		for (int group : index.groupsOf(itemId))
			if (index.groupModule(group) == chipped)
				return group;
		return RecipeIndex.NO_GROUP;
	}

	static BagModule module(Optional<String> requiresMod)
	{
		return new SimpleModule(ModBagModuleTypes.SUPPLIER, new ModuleSettings(Priority.NORMAL, 4, Optional.empty(),
				Optional.empty(), requiresMod));
	}

	/** Ends the test if one of the mods is missing, so the caller only has to return. */
	static boolean skipWithout(GameTestHelper helper, String... modIds)
	{
		if (Stream.of(modIds).noneMatch(TestSupport::isMissing))
			return false;

		helper.succeed();
		return true;
	}

	static boolean isMissing(String modId)
	{
		if (ModList.get().isLoaded(modId))
			return false;

		Constants.LOG.info("{} is not installed; skipping a test that needs it", modId);
		return true;
	}

	/** The helper's mock server player is always creative. */
	static ServerPlayer survivalPlayer(GameTestHelper helper, ItemStack held)
	{
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "builder"),
				false);
		ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(),
				cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection, player, cookie);

		Vec3 standing = helper.absoluteVec(new Vec3(1.5, 1, 2.5));
		player.moveTo(standing.x, standing.y, standing.z);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	static WornBags worn(ItemStack bag)
	{
		return new WornBags()
		{
			@Override
			public Optional<BagLocation> find(Player player)
			{
				return Optional.of(BagLocation.ofAccessory("back", 0));
			}

			@Override
			public ItemStack read(Player player, String slot, int index)
			{
				return bag;
			}
		};
	}

	/** The Accessories lookup would send a payload the tests' fake connections can't take. */
	static SwappedWornBags swapWornBags(WornBags worn)
	{
		SwappedWornBags swapped = new SwappedWornBags(PlayerBags.wornSlots());
		PlayerBags.setWornSlots(worn);
		return swapped;
	}

	record SwappedWornBags(WornBags previous) implements AutoCloseable
	{
		@Override
		public void close()
		{
			PlayerBags.setWornSlots(previous);
		}
	}
}

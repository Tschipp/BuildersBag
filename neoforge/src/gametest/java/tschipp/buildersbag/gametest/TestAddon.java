// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.MaterialSource;
import tschipp.buildersbag.api.MaterialSources;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.api.ModuleSlot;
import tschipp.buildersbag.api.ModuleState;

import java.util.List;
import java.util.Optional;

/** Uses nothing but the api package, like another mod would. */
@EventBusSubscriber(modid = Constants.MOD_ID)
final class TestAddon
{
	static final ResourceKey<BagModule> KILN = module("kiln");
	static final ResourceKey<BagModule> CONJURER = module("conjurer");

	private TestAddon()
	{
	}

	@SubscribeEvent
	static void register(RegisterEvent event)
	{
		event.register(BagModuleType.REGISTRY, id("kiln"), () -> KilnModule.TYPE);
		event.register(BagModuleType.REGISTRY, id("conjurer"), () -> ConjurerModule.TYPE);
		event.register(BagModuleType.REGISTRY, id("panel"), () -> PanelModule.TYPE);
		event.register(Registries.DATA_COMPONENT_TYPE, id("charge"), () -> KilnModule.CHARGE);
		event.register(BagModuleType.REGISTRY, id("pouch"), () -> PouchModule.TYPE);
		event.register(Registries.DATA_COMPONENT_TYPE, id("pouch"), () -> PouchModule.CONTENTS);

		event.register(Registries.BLOCK, id("backpack"), () -> new Block(BlockBehaviour.Properties.of()));
		event.register(Registries.ITEM, id("backpack"), () -> new BlockItem(BuiltInRegistries.BLOCK.get(id("backpack")),
				new Item.Properties().stacksTo(1)));
		event.register(Registries.ITEM, id("rod"), () -> new Item(new Item.Properties().stacksTo(1)));
		event.register(Registries.ITEM, id("spring"), () -> new Item(new Item.Properties()));
	}

	@SubscribeEvent
	static void setUp(FMLCommonSetupEvent event)
	{
		MaterialSources.register(new Backpack(), item("backpack"));
		MaterialSources.register(new Rod(), item("rod"));
		MaterialSources.register(new Spring(), item("spring"));
	}

	private static Item item(String path)
	{
		return BuiltInRegistries.ITEM.get(id(path));
	}

	static ResourceKey<BagModule> module(String path)
	{
		return ResourceKey.create(BagModule.REGISTRY, id(path));
	}

	static ResourceLocation id(String path)
	{
		return ResourceLocation.fromNamespaceAndPath("buildersbag_test", path);
	}

	/** Bricks from clay, at a cost of 4 each. Glowstone dust gives a charge of 10. Needs shears without a name. */
	record KilnModule(ModuleSettings settings) implements BagModule
	{
		static final BagModuleType<KilnModule> TYPE = new BagModuleType<>(
				ModuleSettings.CODEC.xmap(KilnModule::new, KilnModule::settings));

		static final DataComponentType<Integer> CHARGE = DataComponentType.<Integer>builder().persistent(Codec.INT).build();

		static final String MOULD = "mould";
		static final String GLAZE = "glaze";
		static final int CHARGE_PER_DUST = 10;
		static final int COST_PER_BLOCK = 4;

		private static final List<ModuleSlot> SLOTS = List.of(
				ModuleSlot.required(MOULD, stack -> stack.getItem() instanceof ShearsItem
						&& !stack.has(DataComponents.CUSTOM_NAME)).wornBy(1),
				ModuleSlot.optional(GLAZE, stack -> stack.is(Items.GLOWSTONE_DUST)));

		@Override
		public BagModuleType<KilnModule> type()
		{
			return TYPE;
		}

		@Override
		public List<ModuleSlot> slots()
		{
			return SLOTS;
		}

		@Override
		public int extraPanelHeight()
		{
			return 12;
		}

		@Override
		public void addConversions(ConversionSink sink)
		{
			sink.addConversion(List.of(Ingredient.of(Items.CLAY)), new ItemStack(Items.BRICKS), COST_PER_BLOCK);
		}

		@Override
		public int budget(ModuleState state)
		{
			return charge(state) + state.slot(GLAZE).getCount() * CHARGE_PER_DUST;
		}

		@Override
		public ModuleState pay(ModuleState state, int cost, Level level)
		{
			int charge = charge(state);
			ItemStack dust = state.slot(GLAZE).copy();
			for (; charge < cost; charge += CHARGE_PER_DUST)
				dust.shrink(1);
			return BagModule.super.pay(state, cost, level).withSlot(GLAZE, dust).with(CHARGE, charge - cost);
		}

		static int charge(ModuleState state)
		{
			return Optional.ofNullable(state.get(CHARGE)).orElse(0);
		}
	}

	/** Obsidian for a charge of 3, oak logs for 5. */
	record ConjurerModule(ModuleSettings settings) implements BagModule
	{
		static final BagModuleType<ConjurerModule> TYPE = new BagModuleType<>(
				ModuleSettings.CODEC.xmap(ConjurerModule::new, ConjurerModule::settings));

		@Override
		public BagModuleType<ConjurerModule> type()
		{
			return TYPE;
		}

		@Override
		public void addConversions(ConversionSink sink)
		{
			sink.addCreation(new ItemStack(Items.OBSIDIAN), 3);
			sink.addCreation(new ItemStack(Items.OAK_LOG), 5);
			sink.addConversion(List.of(), new ItemStack(Items.BEDROCK));
		}

		@Override
		public int budget(ModuleState state)
		{
			return KilnModule.charge(state);
		}

		@Override
		public ModuleState pay(ModuleState state, int cost, Level level)
		{
			return state.with(KilnModule.CHARGE, KilnModule.charge(state) - cost);
		}
	}

	record PouchModule(ModuleSettings settings) implements BagModule
	{
		static final BagModuleType<PouchModule> TYPE = new BagModuleType<>(
				ModuleSettings.CODEC.xmap(PouchModule::new, PouchModule::settings));

		static final DataComponentType<ItemContainerContents> CONTENTS =
				DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC).build();

		static ItemStack holding(ItemStack... stacks)
		{
			ItemStack pouch = new ItemStack(Items.LEATHER_CHESTPLATE);
			pouch.set(CONTENTS, ItemContainerContents.fromItems(List.of(stacks)));
			return pouch;
		}

		@Override
		public BagModuleType<PouchModule> type()
		{
			return TYPE;
		}

		@Override
		public List<ItemStack> expansionSlots(ModuleState state)
		{
			return state.tool().getOrDefault(CONTENTS, ItemContainerContents.EMPTY).stream().toList();
		}

		@Override
		public ModuleState withExpansionSlots(ModuleState state, List<ItemStack> slots)
		{
			ItemStack pouch = state.tool().copy();
			pouch.set(CONTENTS, ItemContainerContents.fromItems(slots));
			return state.withTool(pouch);
		}
	}

	static final class Backpack implements MaterialSource
	{
		static ItemStack holding(ItemStack... stacks)
		{
			ItemStack backpack = new ItemStack(item("backpack"));
			backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(stacks)));
			return backpack;
		}

		static List<ItemStack> contents(ItemStack backpack)
		{
			return backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList();
		}

		@Override
		public void addMaterials(ItemStack source, Level level, Sink sink)
		{
			contents(source).forEach(sink::add);
		}

		@Override
		public ItemStack take(ItemStack source, ItemStack taken, Level level)
		{
			List<ItemStack> contents = contents(source);
			int left = taken.getCount();
			for (ItemStack stack : contents)
				if (ItemStack.isSameItemSameComponents(stack, taken))
				{
					int used = Math.min(left, stack.getCount());
					stack.shrink(used);
					left -= used;
				}
			source.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
			return source;
		}
	}

	/** Cobblestone costs 1 charge, stone 3. A stick is all that's left of an empty one. */
	static final class Rod implements MaterialSource
	{
		private static final int COBBLESTONE_COST = 1;
		private static final int STONE_COST = 3;

		static ItemStack charged(int charge)
		{
			ItemStack rod = new ItemStack(item("rod"));
			rod.set(KilnModule.CHARGE, charge);
			return rod;
		}

		static int charge(ItemStack rod)
		{
			return rod.getOrDefault(KilnModule.CHARGE, 0);
		}

		@Override
		public void addMaterials(ItemStack source, Level level, Sink sink)
		{
			sink.add(Items.COBBLESTONE, UNLIMITED, COBBLESTONE_COST);
			sink.add(Items.STONE, UNLIMITED, STONE_COST);
		}

		@Override
		public int budget(ItemStack source, Level level)
		{
			return charge(source);
		}

		@Override
		public ItemStack take(ItemStack source, ItemStack taken, Level level)
		{
			int cost = taken.is(Items.STONE) ? STONE_COST : COBBLESTONE_COST;
			int left = charge(source) - cost * taken.getCount();
			if (left == 0)
				return new ItemStack(Items.STICK);

			source.set(KilnModule.CHARGE, left);
			return source;
		}
	}

	static final class Spring implements MaterialSource
	{
		static ItemStack stack()
		{
			return new ItemStack(item("spring"));
		}

		@Override
		public void addMaterials(ItemStack source, Level level, Sink sink)
		{
			sink.add(Items.DIRT, UNLIMITED, 0);
		}

		@Override
		public ItemStack take(ItemStack source, ItemStack taken, Level level)
		{
			return source;
		}
	}

	record PanelModule(List<String> names, int extraPanelHeight, int roomBesideSlots, ModuleSettings settings)
			implements BagModule
	{
		static final BagModuleType<PanelModule> TYPE = new BagModuleType<>(RecordCodecBuilder.mapCodec(instance ->
				instance.group(
				Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(PanelModule::names),
				Codec.INT.optionalFieldOf("extra_height", 0).forGetter(PanelModule::extraPanelHeight),
				Codec.INT.optionalFieldOf("room_beside", 0).forGetter(PanelModule::roomBesideSlots),
				ModuleSettings.CODEC.forGetter(PanelModule::settings)
		).apply(instance, PanelModule::new)));

		@Override
		public BagModuleType<PanelModule> type()
		{
			return TYPE;
		}

		@Override
		public List<ModuleSlot> slots()
		{
			return names.stream().map(name -> ModuleSlot.optional(name, stack -> true)).toList();
		}
	}
}

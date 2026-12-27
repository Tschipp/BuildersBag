// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.BlockHitResult;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.networking.clientbound.ClientboundPlaceFailedPacket;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.Optional;

public class BagItem extends Item
{
	public BagItem(Properties properties)
	{
		super(properties.stacksTo(1));
	}

	public static ItemStack create(Holder<BagType> type)
	{
		ItemStack stack = new ItemStack(ModContent.BAG.get());
		stack.set(ModContent.BAG_TYPE.get(), type);
		return stack;
	}

	public static Optional<Holder<BagType>> getType(ItemStack stack)
	{
		return Optional.ofNullable(stack.get(ModContent.BAG_TYPE.get()));
	}

	public static boolean isUsable(ItemStack stack)
	{
		return stack.getItem() instanceof BagItem && getType(stack).isPresent();
	}

	public static Optional<ResourceKey<BagType>> getTypeKey(ItemStack stack)
	{
		return getType(stack).flatMap(Holder::unwrapKey);
	}

	public static NonNullList<ItemStack> getContents(ItemStack stack)
	{
		int size = getType(stack).map(type -> type.value().size()).orElse(0);
		NonNullList<ItemStack> items = NonNullList.withSize(size, ItemStack.EMPTY);
		stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		return items;
	}

	public static void setContents(ItemStack stack, List<ItemStack> items)
	{
		stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
	}

	public static ModuleStates getModuleStates(ItemStack stack)
	{
		return stack.getOrDefault(ModContent.MODULE_STATES.get(), ModuleStates.EMPTY);
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return getType(stack).map(type -> type.value().name()).orElseGet(() -> super.getName(stack));
	}

	@Override
	public InteractionResult useOn(UseOnContext context)
	{
		Player player = context.getPlayer();
		if (player == null || player.isSecondaryUseActive())
			return InteractionResult.PASS;

		Level level = context.getLevel();
		ItemStack bag = context.getItemInHand();
		BagCraftingContext crafting = BagCraftingContext.of(bag, level).orElse(null);
		if (crafting == null)
			return InteractionResult.PASS;

		ItemStack toPlace = choose(crafting, bag, level.random);
		if (toPlace.isEmpty() || !(toPlace.getItem() instanceof BlockItem))
		{
			notifyFailure(player, ClientboundPlaceFailedPacket.Reason.NO_BLOCK_SELECTED, ItemStack.EMPTY);
			return InteractionResult.FAIL;   // not PASS, that would open the bag
		}

		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		if (player.isCreative())
		{
			InteractionResult result = place(context, player, toPlace);
			if (!result.consumesAction())
				notifyFailure(player, ClientboundPlaceFailedPacket.Reason.CANNOT_PLACE, toPlace);
			return result;
		}

		Optional<BagCraftingContext.PreparedTake> take = crafting.prepare(toPlace, 1);
		if (take.isEmpty())
		{
			notifyFailure(player, ClientboundPlaceFailedPacket.Reason.NOT_ENOUGH_MATERIALS, toPlace);
			return InteractionResult.FAIL;
		}

		InteractionResult result = place(context, player, toPlace);
		if (!result.consumesAction())
		{
			notifyFailure(player, ClientboundPlaceFailedPacket.Reason.CANNOT_PLACE, toPlace);
			return result;
		}

		// Only now, so a refused block costs and crafts nothing.
		crafting.commit(take.get());
		crafting.giveSurplusTo(player);
		return result;
	}

	private static void notifyFailure(Player player, ClientboundPlaceFailedPacket.Reason reason, ItemStack block)
	{
		if (player instanceof ServerPlayer serverPlayer)
			Platform.INSTANCE.sendPacketToPlayer(new ClientboundPlaceFailedPacket(reason, block.copyWithCount(1)),
					serverPlayer);
	}

	/** Places like a player holding the block, so claim mods get the loader's place event before the bag pays. */
	private static InteractionResult place(UseOnContext context, Player player, ItemStack block)
	{
		// Two, so using one up doesn't look like the held stack ran out. Refill mods react to that.
		ItemStack stack = block.copyWithCount(2);
		BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
				context.getClickedPos(), context.isInside());

		BlockPlaceContext placement = new BlockPlaceContext(player, context.getHand(), stack, hit);
		ItemStack bag = player.getItemInHand(context.getHand());
		InteractionResult result = stack.useOn(placement);
		ItemStack held = player.getItemInHand(context.getHand());
		if (held != bag)
		{
			// A bucket of powder snow puts the empty bucket in the hand, in place of the bag.
			player.setItemInHand(context.getHand(), bag);
			if (result.consumesAction() && held != stack)   // creative players keep the full one
				player.getInventory().placeItemBackInInventory(held);
		}
		if (!result.consumesAction())
			return InteractionResult.FAIL;

		playPlaceSoundTo(player, placement.getClickedPos());
		return result;
	}

	/** Vanilla leaves the sound to the placer's client, but the bag only places on the server. */
	private static void playPlaceSoundTo(Player player, BlockPos pos)
	{
		if (!(player instanceof ServerPlayer serverPlayer))
			return;

		SoundType sound = serverPlayer.level().getBlockState(pos).getSoundType();
		serverPlayer.connection.send(new ClientboundSoundPacket(
				BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.getPlaceSound()), SoundSource.BLOCKS,
				pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				(sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F, serverPlayer.getRandom().nextLong()));
	}

	public static ItemStack choose(BagCraftingContext crafting, ItemStack bag, RandomSource random)
	{
		List<Item> candidates = crafting.placementCandidates();
		if (!candidates.isEmpty())
			return crafting.toPlace(candidates.get(random.nextInt(candidates.size())));

		ItemStack selected = SelectedBlockContainer.toStack(bag);
		return selected.isEmpty() ? selected : crafting.toPlace(selected.getItem());
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (getType(stack).isEmpty())
			return InteractionResultHolder.pass(stack);

		if (player instanceof ServerPlayer serverPlayer)
			Platform.INSTANCE.openBagMenu(serverPlayer, BagLocation.ofHand(hand));

		return InteractionResultHolder.consume(stack);   // not success, that would swing the arm
	}
}

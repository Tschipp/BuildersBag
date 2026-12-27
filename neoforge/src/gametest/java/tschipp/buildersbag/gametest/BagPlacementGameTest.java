// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.SelectedBlockContainer;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.networking.clientbound.ClientboundPlaceFailedPacket;
import tschipp.buildersbag.networking.serverbound.ServerboundSelectBlockPacket;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static tschipp.buildersbag.gametest.TestSupport.DIAMONDS;
import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.diamondsInBox;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.filledBox;
import static tschipp.buildersbag.gametest.TestSupport.holdsFilledBox;
import static tschipp.buildersbag.gametest.TestSupport.total;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagPlacementGameTest
{
	private static final BlockPos FLOOR = new BlockPos(1, 1, 1);
	private static final BlockPos ABOVE = FLOOR.above();

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void survivalPlacementSpendsOneBlock(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagSelecting(helper, player, Items.COBBLESTONE, new ItemStack(Items.COBBLESTONE, 5));

		InteractionResult result = placeOnFloor(helper, player);

		if (!result.consumesAction())
			helper.fail("placing a block the bag holds should succeed, got " + result);
		helper.assertBlockPresent(Blocks.COBBLESTONE, ABOVE);
		expectInBag(helper, bag, Items.COBBLESTONE, 4);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void creativePlacementSpendsNothing(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		ItemStack bag = bagSelecting(helper, player, Items.COBBLESTONE, new ItemStack(Items.COBBLESTONE, 5));

		placeOnFloor(helper, player);

		helper.assertBlockPresent(Blocks.COBBLESTONE, ABOVE);
		expectInBag(helper, bag, Items.COBBLESTONE, 5);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void creativePlacesWhatTheBagDoesNotHold(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		bagSelecting(helper, player, Items.COBBLESTONE);

		placeOnFloor(helper, player);

		helper.assertBlockPresent(Blocks.COBBLESTONE, ABOVE);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anEmptyBagFailsToPlace(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		bagSelecting(helper, player, Items.COBBLESTONE);

		InteractionResult result = placeOnFloor(helper, player);

		if (result != InteractionResult.FAIL)
			helper.fail("with no materials the placement has to fail, got " + result);
		helper.assertBlockNotPresent(Blocks.COBBLESTONE, ABOVE);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRefusedPlacementCostsNothing(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagCraftingFences(helper, player);
		helper.setBlock(ABOVE, Blocks.STONE);

		InteractionResult result = placeOnFloor(helper, player);

		if (result.consumesAction())
			helper.fail("placing into an occupied spot must not succeed, got " + result);
		expectInBag(helper, bag, Items.OAK_LOG, 4);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPlacementAnotherModCancelsCostsNothing(GameTestHelper helper)
	{
		// What claim mods do. The event only comes once the block is down.
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagCraftingFences(helper, player);
		BlockPos claimed = helper.absolutePos(ABOVE);
		Consumer<BlockEvent.EntityPlaceEvent> claim = event ->
		{
			if (event.getPos().equals(claimed))
				event.setCanceled(true);
		};

		InteractionResult result;
		NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, claim);
		try
		{
			result = placeOnFloor(helper, player);
		}
		finally
		{
			NeoForge.EVENT_BUS.unregister(claim);
		}

		if (result != InteractionResult.FAIL)
			helper.fail("a cancelled placement has to fail, got " + result);
		helper.assertBlockNotPresent(Blocks.OAK_FENCE, ABOVE);
		expectInBag(helper, bag, Items.OAK_LOG, 4);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aLowCeilingDoesNotStopTheBag(GameTestHelper helper)
	{
		// Vanilla makes the player crouch there without the sneak key.
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		bagSelecting(helper, player, Items.COBBLESTONE, new ItemStack(Items.COBBLESTONE, 5));
		player.setPose(Pose.CROUCHING);

		placeOnFloor(helper, player);

		helper.assertBlockPresent(Blocks.COBBLESTONE, ABOVE);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void powderSnowDoesNotReplaceTheBag(GameTestHelper helper)
	{
		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE))
		{
			helper.setBlock(ABOVE, Blocks.AIR);
			Player player = helper.makeMockPlayer(mode);
			player.getAbilities().instabuild = mode.isCreative();
			ItemStack bag = bagSelecting(helper, player, Items.POWDER_SNOW_BUCKET, new ItemStack(Items.POWDER_SNOW_BUCKET));

			placeOnFloor(helper, player);

			helper.assertBlockPresent(Blocks.POWDER_SNOW, ABOVE);
			if (player.getMainHandItem() != bag)
				helper.fail("the bag is gone, the player now holds " + player.getMainHandItem() + " in " + mode);
			if (player.getInventory().countItem(Items.BUCKET) != (mode.isCreative() ? 0 : 1))
				helper.fail("only a survival player should get the empty bucket, wrong in " + mode);
			expectInBag(helper, bag, Items.POWDER_SNOW_BUCKET, mode.isCreative() ? 1 : 0);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void sneakingLeavesTheClickToTheMenu(GameTestHelper helper)
	{
		// While flying the sneak key doesn't make the player crouch.
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		bagSelecting(helper, player, Items.COBBLESTONE, new ItemStack(Items.COBBLESTONE, 5));
		player.setShiftKeyDown(true);

		InteractionResult result = placeOnFloor(helper, player);

		if (result != InteractionResult.PASS)
			helper.fail("sneaking should pass so the bag opens, got " + result);
		helper.assertBlockNotPresent(Blocks.COBBLESTONE, ABOVE);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void thePlacerHearsThePlacement(GameTestHelper helper)
	{
		ServerPlayer player = listeningPlayer(helper);
		EmbeddedChannel channel = (EmbeddedChannel) player.connection.getConnection().channel();
		bagSelecting(helper, player, Items.COBBLESTONE, new ItemStack(Items.COBBLESTONE, 5));

		placeOnFloor(helper, player);
		helper.assertBlockPresent(Blocks.COBBLESTONE, ABOVE);

		boolean heard = false;
		for (Object sent = channel.readOutbound(); sent != null; sent = channel.readOutbound())
			if (sent instanceof ClientboundSoundPacket sound && sound.getSound().value() == SoundEvents.STONE_PLACE)
				heard = true;

		if (!heard)
			helper.fail("the player placing the block should have been sent its place sound");
		helper.succeed();
	}

	/** Not {@code makeMockServerPlayerInLevel}: joining makes Accessories send a payload NeoForge refuses. */
	private static ServerPlayer listeningPlayer(GameTestHelper helper)
	{
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(
				new GameProfile(UUID.randomUUID(), "bag-listener"), false);
		ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
				cookie.gameProfile(), cookie.clientInformation());

		// Passed to the channel's constructor so the connection gets the channel when it goes active.
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection, player, cookie);
		return player;
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theFailureReasonSurvivesTheWire(GameTestHelper helper)
	{
		for (ClientboundPlaceFailedPacket.Reason reason : ClientboundPlaceFailedPacket.Reason.values())
		{
			RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
					helper.getLevel().registryAccess());
			ClientboundPlaceFailedPacket.CODEC.encode(buffer,
					new ClientboundPlaceFailedPacket(reason, new ItemStack(Items.OAK_PLANKS)));

			ClientboundPlaceFailedPacket decoded = ClientboundPlaceFailedPacket.CODEC.decode(buffer);
			if (decoded.reason() != reason || !decoded.item().is(Items.OAK_PLANKS))
				helper.fail("sent " + reason + " with oak planks, received " + decoded);
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void selectingABlockSetsTheHeldBag(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagSelecting(helper, player, null);

		select(player, Items.STONE_BRICKS);

		if (!SelectedBlockContainer.toStack(bag).is(Items.STONE_BRICKS))
			helper.fail("the held bag should now place stone bricks, not " + SelectedBlockContainer.toStack(bag));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInTheOffhandIsSelectedToo(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		player.setItemInHand(InteractionHand.OFF_HAND, bag);

		select(player, Items.STONE_BRICKS);

		if (!SelectedBlockContainer.toStack(bag).is(Items.STONE_BRICKS))
			helper.fail("with the main hand free, the off-hand bag is the one to change");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyBlocksCanBeSelected(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagSelecting(helper, player, Items.COBBLESTONE);

		select(player, Items.DIAMOND);

		if (!SelectedBlockContainer.toStack(bag).is(Items.COBBLESTONE))
			helper.fail("a diamond is not a block; the selection should still be cobblestone");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anEmptySelectionClearsIt(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagSelecting(helper, player, Items.COBBLESTONE);

		new ServerboundSelectBlockPacket(Optional.empty()).handle(player);

		if (bag.has(ModContent.SELECTED_BLOCK.get()))
			helper.fail("an empty selection should clear the component, not leave " + SelectedBlockContainer.toStack(bag));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void selectingWithoutABagChangesNothing(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 3));

		select(player, Items.STONE_BRICKS);

		if (!player.getMainHandItem().is(Items.COBBLESTONE) || player.getMainHandItem().getCount() != 3)
			helper.fail("a player holding no bag has nothing to select into");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aFilledShulkerBoxKeepsItsContents(GameTestHelper helper)
	{
		for (boolean random : new boolean[] {false, true})
		{
			helper.setBlock(ABOVE, Blocks.AIR);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			ItemStack bag = bagSelecting(helper, player, random ? null : Items.SHULKER_BOX, filledBox());
			if (random)
				enable(bag, ModBagModules.RANDOM);

			placeOnFloor(helper, player);

			if (diamondsInBox(helper, ABOVE) != DIAMONDS)
				helper.fail("the placed box should hold the diamonds, holds " + diamondsInBox(helper, ABOVE));
			expectInBag(helper, bag, Items.SHULKER_BOX, 0);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anEmptyShulkerBoxGoesBeforeAFilledOne(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagSelecting(helper, player, Items.SHULKER_BOX, filledBox(), new ItemStack(Items.SHULKER_BOX));

		placeOnFloor(helper, player);

		if (diamondsInBox(helper, ABOVE) != 0)
			helper.fail("the empty box should have been placed first");
		if (!holdsFilledBox(bag) || total(bag, Items.SHULKER_BOX) != 1)
			helper.fail("only the filled box should be left, the bag holds " + BagItem.getContents(bag));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aRefusedFilledShulkerBoxStaysInTheBag(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagSelecting(helper, player, Items.SHULKER_BOX, filledBox());
		helper.setBlock(ABOVE, Blocks.STONE);

		placeOnFloor(helper, player);

		if (!holdsFilledBox(bag))
			helper.fail("the box should still be in the bag with its diamonds, which holds " + BagItem.getContents(bag));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void withNoBlockSelectedPlacingFails(GameTestHelper helper)
	{
		for (ItemStack[] contents : List.of(new ItemStack[] {new ItemStack(Items.COBBLESTONE, 5)}, new ItemStack[0]))
		{
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			ItemStack bag = bagSelecting(helper, player, null, contents);

			InteractionResult result = placeOnFloor(helper, player);

			if (result != InteractionResult.FAIL)
				helper.fail("with no block selected the placement has to fail, got " + result);
			helper.assertBlockNotPresent(Blocks.COBBLESTONE, ABOVE);
			expectInBag(helper, bag, Items.COBBLESTONE, contents.length == 0 ? 0 : 5);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theNoBlockMessageNeedsNoItem(GameTestHelper helper)
	{
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
				helper.getLevel().registryAccess());
		ClientboundPlaceFailedPacket.CODEC.encode(buffer, new ClientboundPlaceFailedPacket(
				ClientboundPlaceFailedPacket.Reason.NO_BLOCK_SELECTED, ItemStack.EMPTY));

		ClientboundPlaceFailedPacket decoded = ClientboundPlaceFailedPacket.CODEC.decode(buffer);
		if (decoded.reason() != ClientboundPlaceFailedPacket.Reason.NO_BLOCK_SELECTED || !decoded.item().isEmpty())
			helper.fail("sent no block selected without an item, received " + decoded);
		helper.succeed();
	}

	private static ItemStack bagCraftingFences(GameTestHelper helper, Player player)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.OAK_LOG, 4)));
		enable(bag, ModBagModules.CRAFTING);
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.OAK_FENCE.builtInRegistryHolder());

		player.setItemInHand(InteractionHand.MAIN_HAND, bag);
		return bag;
	}

	private static ItemStack bagSelecting(GameTestHelper helper, Player player, Item selected, ItemStack... contents)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagItem.setContents(bag, List.of(contents));
		if (selected != null)
			bag.set(ModContent.SELECTED_BLOCK.get(), selected.builtInRegistryHolder());

		player.setItemInHand(InteractionHand.MAIN_HAND, bag);
		return bag;
	}

	private static void select(Player player, Item block)
	{
		new ServerboundSelectBlockPacket(Optional.of(block.builtInRegistryHolder())).handle(player);
	}

	private static InteractionResult placeOnFloor(GameTestHelper helper, Player player)
	{
		helper.setBlock(FLOOR, Blocks.STONE);
		BlockPos floor = helper.absolutePos(FLOOR);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);

		return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}
}

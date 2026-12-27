// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.client.model.SelectedBlockBagModel;

public final class BagItemRenderer
{
	private BagItemRenderer()
	{
	}

	public static void render(ItemStack bag, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
			int light, int overlay)
	{
		Minecraft minecraft = Minecraft.getInstance();
		ItemRenderer items = minecraft.getItemRenderer();

		BakedModel resolved = items.getModel(bag, minecraft.level, null, 0);
		// Not the wrapper itself, that would end up back here.
		BakedModel bagModel = resolved instanceof SelectedBlockBagModel showing ? showing.bag() : resolved;
		Item block = HeldBlockDisplay.displayed(bag, minecraft.level);

		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);

		boolean leftHand = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
				|| context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
		boolean hand = leftHand || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
				|| context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;

		// The block may have changed since the model was resolved.
		if (block == null)
			items.render(bag, context, false, pose, buffers, light, overlay, bagModel);
		else if (hand)
			renderBlock(minecraft, new ItemStack(block), context, leftHand, pose, buffers, light, overlay);
		else if (context == ItemDisplayContext.GUI)
			renderInSlot(minecraft, bag, bagModel, new ItemStack(block), pose, buffers, light, overlay);
		else
			items.render(bag, context, false, pose, buffers, light, overlay, bagModel);

		pose.popPose();
	}

	private static void renderBlock(Minecraft minecraft, ItemStack block, ItemDisplayContext context, boolean leftHand,
			PoseStack pose, MultiBufferSource buffers, int light, int overlay)
	{
		BakedModel model = minecraft.getItemRenderer().getModel(block, minecraft.level, null, 0);
		minecraft.getItemRenderer().render(block, context, leftHand, pose, buffers, light, overlay, model);
	}

	private static void renderInSlot(Minecraft minecraft, ItemStack bag, BakedModel bagModel, ItemStack block,
			PoseStack pose, MultiBufferSource buffers, int light, int overlay)
	{
		ItemRenderer items = minecraft.getItemRenderer();
		items.render(bag, ItemDisplayContext.GUI, false, pose, buffers, light, overlay, bagModel);

		BakedModel model = items.getModel(block, minecraft.level, null, 0);

		// Flat item lighting washes out blocks. Flush the bag before switching.
		boolean relight = model.usesBlockLight() && buffers instanceof MultiBufferSource.BufferSource;
		if (relight)
		{
			((MultiBufferSource.BufferSource) buffers).endBatch();
			Lighting.setupFor3DItems();
		}

		pose.pushPose();
		pose.translate(0.25F, 0.25F, 0.5F);
		pose.scale(0.5F, 0.5F, 0.5F);
		items.render(block, ItemDisplayContext.GUI, false, pose, buffers, light, overlay, model);
		pose.popPose();

		if (relight)
		{
			((MultiBufferSource.BufferSource) buffers).endBatch();
			Lighting.setupForFlatItems();
		}
	}
}

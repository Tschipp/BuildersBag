// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.client.model.BagModelDispatch;
import tschipp.buildersbag.client.render.BagItemRenderer;
import tschipp.buildersbag.registry.ModContent;

public final class ModelHooks
{
	private static final ModelResourceLocation BAG = ModelResourceLocation.inventory(Constants.id("bag"));

	private ModelHooks()
	{
	}

	public static void register(IEventBus modBus)
	{
		modBus.addListener(ModelEvent.RegisterAdditional.class, ModelHooks::registerAdditional);
		modBus.addListener(ModelEvent.ModifyBakingResult.class, ModelHooks::wrapBagModel);
		modBus.addListener(RegisterClientExtensionsEvent.class, ModelHooks::registerItemRenderer);
	}

	private static void registerAdditional(ModelEvent.RegisterAdditional event)
	{
		var ids = BagModelDispatch.modelIds(Minecraft.getInstance().getResourceManager());
		for (ResourceLocation id : ids)
			event.register(standalone(id));

		Constants.LOG.debug("Baking {} bag models: {}", ids.size(), ids);
	}

	private static void wrapBagModel(ModelEvent.ModifyBakingResult event)
	{
		event.getModels().computeIfPresent(BAG, (key, model) -> new BagModelDispatch(model, ModelHooks::bakedModel));
	}

	private static void registerItemRenderer(RegisterClientExtensionsEvent event)
	{
		event.registerItem(new IClientItemExtensions()
		{
			private BlockEntityWithoutLevelRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer()
			{
				// Created lazily, the models don't exist yet when this event fires.
				if (renderer == null)
				{
					Minecraft minecraft = Minecraft.getInstance();
					renderer = new BlockEntityWithoutLevelRenderer(minecraft.getBlockEntityRenderDispatcher(),
							minecraft.getEntityModels())
					{
						@Override
						public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
								MultiBufferSource buffers, int light, int overlay)
						{
							BagItemRenderer.render(stack, context, pose, buffers, light, overlay);
						}
					};
				}
				return renderer;
			}
		}, ModContent.BAG.get());
	}

	private static BakedModel bakedModel(ResourceLocation id)
	{
		var models = Minecraft.getInstance().getModelManager();
		BakedModel model = models.getModel(standalone(id));
		return model == models.getMissingModel() ? null : model;
	}

	/** {@code RegisterAdditional} only accepts the {@code standalone} variant. */
	private static ModelResourceLocation standalone(ResourceLocation id)
	{
		return ModelResourceLocation.standalone(BagModelDispatch.modelPath(id));
	}
}

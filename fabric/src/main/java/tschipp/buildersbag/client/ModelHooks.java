// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client;

import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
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

	public static void register()
	{
		ModelLoadingPlugin.register(context ->
		{
			var ids = BagModelDispatch.modelIds(Minecraft.getInstance().getResourceManager());
			for (ResourceLocation id : ids)
				context.addModels(BagModelDispatch.modelPath(id));

			Constants.LOG.debug("Baking {} bag models: {}", ids.size(), ids);

			context.modifyModelAfterBake().register((model, ctx) ->
					model != null && BAG.equals(ctx.topLevelId())
							? new BagModelDispatch(model, ModelHooks::bakedModel)
							: model);
		});

		BuiltinItemRendererRegistry.INSTANCE.register(ModContent.BAG.get(), BagItemRenderer::render);
	}

	private static BakedModel bakedModel(ResourceLocation id)
	{
		return ((FabricBakedModelManager) Minecraft.getInstance().getModelManager())
				.getModel(BagModelDispatch.modelPath(id));
	}
}

// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.model;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

abstract class DelegatingModel implements BakedModel
{
	protected final BakedModel model;

	protected DelegatingModel(BakedModel model)
	{
		this.model = model;
	}

	@Override
	public List<BakedQuad> getQuads(BlockState state, Direction direction, RandomSource random)
	{
		return model.getQuads(state, direction, random);
	}

	@Override
	public boolean useAmbientOcclusion()
	{
		return model.useAmbientOcclusion();
	}

	@Override
	public boolean isGui3d()
	{
		return model.isGui3d();
	}

	@Override
	public boolean usesBlockLight()
	{
		return model.usesBlockLight();
	}

	@Override
	public boolean isCustomRenderer()
	{
		return model.isCustomRenderer();
	}

	@Override
	public TextureAtlasSprite getParticleIcon()
	{
		return model.getParticleIcon();
	}

	@Override
	public ItemTransforms getTransforms()
	{
		return model.getTransforms();
	}

	@Override
	public ItemOverrides getOverrides()
	{
		return model.getOverrides();
	}
}

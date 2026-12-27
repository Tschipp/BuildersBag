// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config.neoforge;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.config.BuiltCategory;
import tschipp.buildersbag.config.BuiltConfig;
import tschipp.buildersbag.config.PropertyData;
import tschipp.buildersbag.config.annotations.Property;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = Constants.MOD_ID)
public final class ConfigLoaderImpl
{
	private static final Map<BuiltConfig, Registered> CONFIGS = new HashMap<>();

	private ConfigLoaderImpl()
	{
	}

	public static void register(BuiltConfig config)
	{
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
		Map<PropertyData, ModConfigSpec.ConfigValue<Object>> values = new HashMap<>();
		define(builder, config, values);
		ModConfigSpec spec = builder.build();
		CONFIGS.put(config, new Registered(spec, values));

		ModConfig.Type type = config.fileName.contains("client") ? ModConfig.Type.CLIENT : ModConfig.Type.COMMON;
		ModLoadingContext.get().getActiveContainer().registerConfig(type, spec, config.fileName + ".toml");
	}

	public static void save(BuiltConfig config)
	{
		Registered registered = CONFIGS.get(config);
		registered.values().forEach((property, value) -> value.set(property.get()));
		registered.spec().save();
	}

	@SubscribeEvent
	public static void onConfigLoad(ModConfigEvent.Loading event)
	{
		read(event.getConfig().getSpec());
	}

	@SubscribeEvent
	public static void onConfigReload(ModConfigEvent.Reloading event)
	{
		read(event.getConfig().getSpec());
	}

	private static void read(IConfigSpec spec)
	{
		for (Registered config : CONFIGS.values())
			if (config.spec() == spec)
				config.values().forEach((property, value) -> property.set(value.get()));
	}

	private static void define(ModConfigSpec.Builder builder, BuiltCategory category,
			Map<PropertyData, ModConfigSpec.ConfigValue<Object>> values)
	{
		for (PropertyData property : category.properties)
			values.put(property, define(builder.comment(property.getData().description()), property));

		for (BuiltCategory child : category.categories)
		{
			if (child.description != null)
				builder.comment(child.description);
			builder.push(child.name);
			define(builder, child, values);
			builder.pop();
		}
	}

	@SuppressWarnings("unchecked")
	private static ModConfigSpec.ConfigValue<Object> define(ModConfigSpec.Builder builder, PropertyData property)
	{
		String id = property.getId();
		Property allowed = property.getData();

		return (ModConfigSpec.ConfigValue<Object>) switch (allowed.type())
		{
			case BOOLEAN -> builder.define(id, (boolean) property.get());
			case INT -> builder.defineInRange(id, (int) property.get(), allowed.min(), allowed.max());
			case DOUBLE -> builder.defineInRange(id, (double) property.get(), allowed.minD(), allowed.maxD());
			case STRING_ARRAY -> builder.defineListAllowEmpty(id, (List<String>) property.get(), () -> "",
					value -> value instanceof String);
			case CATEGORY -> throw new IllegalArgumentException(id + " is a category");
		};
	}

	private record Registered(ModConfigSpec spec, Map<PropertyData, ModConfigSpec.ConfigValue<Object>> values)
	{
	}
}

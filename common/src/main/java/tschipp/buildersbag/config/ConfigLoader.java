// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config;

import tschipp.buildersbag.config.annotations.Category;
import tschipp.buildersbag.config.annotations.Config;
import tschipp.buildersbag.config.annotations.Property;
import tschipp.buildersbag.platform.Platform;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Many thanks to ThatGravyBoat for this template! */
public class ConfigLoader
{
	public static final List<BuiltConfig> CONFIGS = new ArrayList<>();

	public static void registerConfig(Object object)
	{
		Config annotation = object.getClass().getAnnotation(Config.class);
		if (annotation == null)
			throw new IllegalArgumentException(object.getClass() + " does not have a @Config annotation");

		BuiltConfig config = new BuiltConfig(annotation.value());
		addProperties(config, object);
		CONFIGS.add(config);
		Platform.INSTANCE.registerConfig(config);
	}

	private static void addProperties(BuiltCategory category, Object object)
	{
		for (Field field : object.getClass().getDeclaredFields())
		{
			Property annotation = field.getAnnotation(Property.class);
			if (annotation == null)
				continue;

			PropertyData property = new PropertyData(object, field);
			if (annotation.type() != PropertyType.CATEGORY)
			{
				category.properties.add(property);
				continue;
			}

			Object settings = property.get();
			Category child = settings.getClass().getAnnotation(Category.class);
			if (child == null)
				throw new IllegalArgumentException(settings.getClass() + " does not have a @Category annotation");

			BuiltCategory built = new BuiltCategory(annotation.description(), child.value(), child.translation());
			addProperties(built, settings);
			category.categories.add(built);
		}
	}
}

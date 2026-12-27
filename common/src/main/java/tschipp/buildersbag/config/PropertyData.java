// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config;

import tschipp.buildersbag.config.annotations.Property;

import java.lang.reflect.Field;
import java.util.List;

/** Values are a {@code Boolean}, {@code Integer}, {@code Double} or, for string arrays, a {@code List<String>}. */
public class PropertyData
{
	private final Object owner;
	private final Field field;
	private final Object defaultValue;

	public PropertyData(Object owner, Field field)
	{
		this.owner = owner;
		this.field = field;
		this.defaultValue = get();
	}

	public String getId()
	{
		return field.getName();
	}

	public Property getData()
	{
		return field.getAnnotation(Property.class);
	}

	public Object getDefault()
	{
		return defaultValue;
	}

	public Object get()
	{
		try
		{
			Object value = field.get(owner);
			return value instanceof String[] strings ? List.of(strings) : value;
		}
		catch (IllegalAccessException e)
		{
			throw new IllegalStateException("Config field " + field + " has to be public", e);
		}
	}

	public void set(Object value)
	{
		try
		{
			field.set(owner, value instanceof List<?> strings ? strings.toArray(String[]::new) : value);
		}
		catch (IllegalAccessException e)
		{
			throw new IllegalStateException("Config field " + field + " has to be public and not final", e);
		}
	}
}

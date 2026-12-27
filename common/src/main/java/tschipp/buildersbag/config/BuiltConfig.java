// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config;

public class BuiltConfig extends BuiltCategory
{
	public final String fileName;

	public BuiltConfig(String fileName)
	{
		super(null, fileName, "buildersbag.category." + fileName);
		this.fileName = fileName;
	}
}

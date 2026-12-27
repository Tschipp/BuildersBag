// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config.annotations;

import tschipp.buildersbag.config.PropertyType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Property
{
	PropertyType type();

	String description();

	int min() default Integer.MIN_VALUE;

	int max() default Integer.MAX_VALUE;

	double minD() default -Double.MAX_VALUE;

	double maxD() default Double.MAX_VALUE;

	String validationRegex() default ".*";
}

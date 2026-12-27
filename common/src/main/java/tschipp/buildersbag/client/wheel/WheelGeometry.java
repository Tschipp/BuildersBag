// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.wheel;

/** Origin at the centre, y pointing up, one unit per pixel of {@code blockselector.png}. */
public final class WheelGeometry
{
	public static final int WHEEL_WIDTH = 238;
	public static final int WHEEL_HEIGHT = 235;
	public static final int SLICES = 9;
	public static final int RADIUS = WHEEL_HEIGHT / 2;
	public static final int HEXAGON_RADIUS = 38;

	public static final int SELECTED_Y = 178;
	public static final int FILTER_Y = -180;
	public static final int FILTER_SPACING = 66;

	private static final int[][] CORNERS = corners();

	private WheelGeometry()
	{
	}

	/** 0 to 8 clockwise from twelve o'clock, or -1 outside the wheel. */
	public static int sliceAt(double x, double y)
	{
		for (int slice = 0; slice < SLICES; slice++)
		{
			int[] from = CORNERS[slice];
			int[] to = CORNERS[(slice + 1) % SLICES];
			if (inTriangle(x, y, 0, 0, from[0], from[1], to[0], to[1]))
				return slice;
		}
		return -1;
	}

	public static double[] iconCentre(int slice)
	{
		int[] from = CORNERS[slice];
		int[] to = CORNERS[(slice + 1) % SLICES];
		return new double[] { (from[0] + to[0]) / 2.0 * 0.75, (from[1] + to[1]) / 2.0 * 0.75 };
	}

	public static boolean inSelectedHexagon(double x, double y)
	{
		return inHexagon(x, y, 0, SELECTED_Y);
	}

	/** Hexagons are 68 wide but 66 apart. */
	public static int filterX(int index, int count)
	{
		return (count % 2 == 0 ? 34 : 0) + (index - count / 2) * FILTER_SPACING;
	}

	public static int filterAt(double x, double y, int count)
	{
		for (int index = 0; index < count; index++)
			if (inHexagon(x, y, filterX(index, count), FILTER_Y))
				return index;
		return -1;
	}

	public static int arrowAt(double x, double y)
	{
		// Both arrows are a square with a triangle on the end, mirrored.
		double reach = Math.abs(x);
		boolean over = (reach >= 140 && reach <= 163 && Math.abs(y) <= 14)
				|| inTriangle(reach, y, 163, -28, 189, 0, 163, 28);
		return over ? (int) Math.signum(x) : 0;
	}

	public static double easeOutElastic(double t)
	{
		if (t <= 0)
			return 0;
		if (t >= 1)
			return 1;
		return Math.pow(4.5, -8 * t) * Math.sin((8 * t - 0.75) * (2 * Math.PI / 3)) + 1;
	}

	private static boolean inHexagon(double x, double y, double centreX, double centreY)
	{
		boolean negative = false;
		boolean positive = false;

		for (int corner = 0; corner < 6; corner++)
		{
			double fromAngle = Math.toRadians(corner * 60 - 90);
			double toAngle = Math.toRadians((corner + 1) * 60 - 90);
			double side = cross(x, y,
					centreX + Math.cos(fromAngle) * HEXAGON_RADIUS, centreY - Math.sin(fromAngle) * HEXAGON_RADIUS,
					centreX + Math.cos(toAngle) * HEXAGON_RADIUS, centreY - Math.sin(toAngle) * HEXAGON_RADIUS);
			negative |= side < 0;
			positive |= side > 0;
		}

		return !(negative && positive);
	}

	private static boolean inTriangle(double x, double y, double ax, double ay, double bx, double by, double cx, double cy)
	{
		double first = cross(x, y, ax, ay, bx, by);
		double second = cross(x, y, bx, by, cx, cy);
		double third = cross(x, y, cx, cy, ax, ay);

		boolean negative = first < 0 || second < 0 || third < 0;
		boolean positive = first > 0 || second > 0 || third > 0;
		return !(negative && positive);
	}

	private static double cross(double x, double y, double ax, double ay, double bx, double by)
	{
		return (x - bx) * (ay - by) - (ax - bx) * (y - by);
	}

	private static int[][] corners()
	{
		int[][] corners = new int[SLICES][];
		for (int slice = 0; slice < SLICES; slice++)
		{
			double angle = Math.toRadians((slice * 40 - 90) % 360);
			corners[slice] = new int[] { (int) (Math.cos(angle) * RADIUS), -(int) (Math.sin(angle) * RADIUS) };
		}
		return corners;
	}
}

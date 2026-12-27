// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.wheel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tschipp.buildersbag.bag.BagPalette;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WheelGeometryTest
{
	@Test
	@DisplayName("every slice's item icon sits inside that same slice's hit area")
	void iconsLandInTheirOwnSlice()
	{
		for (int slice = 0; slice < WheelGeometry.SLICES; slice++)
		{
			double[] centre = WheelGeometry.iconCentre(slice);
			assertEquals(slice, WheelGeometry.sliceAt(centre[0], centre[1]), "icon of slice " + slice);
		}
	}

	@Test
	@DisplayName("slices run clockwise from twelve o'clock")
	void slicesRunClockwise()
	{
		assertEquals(0, WheelGeometry.sliceAt(5, 100), "just right of the top");
		assertEquals(8, WheelGeometry.sliceAt(-5, 100), "just left of the top");
		assertEquals(4, WheelGeometry.sliceAt(0, -100), "straight down");
		assertEquals(-1, WheelGeometry.sliceAt(0, 150), "above the wheel");
		assertEquals(-1, WheelGeometry.sliceAt(200, 0), "beside the wheel");
	}

	@Test
	@DisplayName("the selection hexagon sits above the wheel and nowhere else")
	void selectedHexagon()
	{
		assertTrue(WheelGeometry.inSelectedHexagon(0, WheelGeometry.SELECTED_Y), "its centre");
		assertFalse(WheelGeometry.inSelectedHexagon(0, 120), "inside the wheel");
		assertFalse(WheelGeometry.inSelectedHexagon(40, WheelGeometry.SELECTED_Y), "past its side");
	}

	@Test
	@DisplayName("each filter hexagon's centre hits that filter, for any number of filters")
	void filtersHitThemselves()
	{
		for (int count = 1; count <= 6; count++)
			for (int index = 0; index < count; index++)
			{
				int x = WheelGeometry.filterX(index, count);
				assertEquals(index, WheelGeometry.filterAt(x, WheelGeometry.FILTER_Y, count),
						"filter " + index + " of " + count);
			}

		assertEquals(-WheelGeometry.filterX(2, 3), WheelGeometry.filterX(0, 3), "an odd row is centred");
		assertEquals(-1, WheelGeometry.filterAt(0, 0, 3), "nothing inside the wheel");
	}

	@Test
	@DisplayName("page arrows sit either side of the wheel")
	void arrows()
	{
		assertEquals(1, WheelGeometry.arrowAt(150, 0), "right shaft");
		assertEquals(1, WheelGeometry.arrowAt(175, 10), "right head");
		assertEquals(-1, WheelGeometry.arrowAt(-175, 0), "left head");
		assertEquals(0, WheelGeometry.arrowAt(0, 0), "the middle");
		assertEquals(0, WheelGeometry.arrowAt(150, 40), "above the shaft");
	}

	@Test
	@DisplayName("the opening animation starts at nothing and settles at full size")
	void easing()
	{
		assertEquals(0, WheelGeometry.easeOutElastic(0));
		assertEquals(1, WheelGeometry.easeOutElastic(1));
		assertTrue(Math.abs(WheelGeometry.easeOutElastic(0.5) - 1) < 0.05, "mostly settled by halfway");
	}

	@Test
	@DisplayName("pages hold nine blocks and turning wraps both ways")
	void pages()
	{
		assertEquals(0, WheelPages.pageCount(0));
		assertEquals(1, WheelPages.pageCount(9));
		assertEquals(2, WheelPages.pageCount(10));

		List<Integer> items = List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
		assertEquals(List.of(9), WheelPages.page(items, 1), "the tenth block starts page two");
		assertEquals(List.of(), WheelPages.page(items, 2), "no third page");

		assertEquals(1, WheelPages.turn(0, 1, 2));
		assertEquals(0, WheelPages.turn(1, 1, 2), "forward past the end wraps");
		assertEquals(1, WheelPages.turn(0, -1, 2), "back past the start wraps");
		assertEquals(0, WheelPages.turn(0, 1, 0), "no pages at all");
	}

	@Test
	@DisplayName("sneak+scroll steps through the palette and wraps")
	void paletteSteps()
	{
		assertEquals(1, BagPalette.step(3, 0, 1));
		assertEquals(0, BagPalette.step(3, 2, 1), "forward past the end");
		assertEquals(2, BagPalette.step(3, 0, -1), "back past the start");
		assertEquals(0, BagPalette.step(3, -1, 1), "nothing selected, forward starts at the first");
		assertEquals(2, BagPalette.step(3, -1, -1), "nothing selected, backward starts at the last");
	}
}

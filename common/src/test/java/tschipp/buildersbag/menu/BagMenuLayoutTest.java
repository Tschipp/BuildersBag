// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.menu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tschipp.buildersbag.menu.BagMenuLayout.MAX_ROOM_BESIDE_SLOTS;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULES_PER_COLUMN;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_BUTTON_SIZE;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_COLUMN_HEIGHT;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_PANEL_BORDER;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_PANEL_WIDTH;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_ROW_HEIGHT;
import static tschipp.buildersbag.menu.BagMenuLayout.PANEL_WIDTH;
import static tschipp.buildersbag.menu.BagMenuLayout.SLOT_SIZE;
import static tschipp.buildersbag.menu.BagMenuLayout.moduleButtonX;
import static tschipp.buildersbag.menu.BagMenuLayout.moduleButtonY;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelHeight;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelX;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelY;
import static tschipp.buildersbag.menu.BagMenuLayout.moduleSlotX;
import static tschipp.buildersbag.menu.BagMenuLayout.sideMargin;

class BagMenuLayoutTest
{
	private static final int MODULE_COUNT = 2 * MODULES_PER_COLUMN + 2;

	private static final int ONE_SLOT = modulePanelHeight(1, 0);

	@Test
	@DisplayName("The first five modules run down the right-hand edge, the rest down the left from the top")
	void modulesSpillOntoTheLeft()
	{
		for (int index = 0; index < MODULES_PER_COLUMN; index++)
		{
			assertEquals(PANEL_WIDTH, moduleButtonX(index), "module " + index + " is right of the panel");
			assertEquals(index * MODULE_ROW_HEIGHT, moduleButtonY(index));
		}

		int sixth = MODULES_PER_COLUMN;
		assertEquals(-MODULE_BUTTON_SIZE, moduleButtonX(sixth),
				"the sixth ends flush with the panel's left edge");
		assertEquals(0, moduleButtonY(sixth), "and starts level with the top again");
		assertEquals(MODULE_ROW_HEIGHT, moduleButtonY(sixth + 1));
	}

	@Test
	@DisplayName("Module buttons and panels with one slot overlap neither each other nor the bag panel")
	void nothingOverlaps()
	{
		List<Box> boxes = new ArrayList<>();

		for (int index = 0; index < MODULE_COUNT; index++)
		{
			int y = moduleButtonY(index);
			boxes.add(new Box("button " + index, moduleButtonX(index), y, MODULE_BUTTON_SIZE));
			assertEquals(y, modulePanelY(index, ONE_SLOT), "panel " + index + " is level with its button");
			boxes.add(new Box("panel " + index, modulePanelX(index), y, ONE_SLOT));
		}

		for (Box box : boxes)
			assertFalse(box.x() < PANEL_WIDTH && 0 < box.x() + box.size(), box.name() + " covers the bag panel");

		for (int a = 0; a < boxes.size(); a++)
			for (int b = a + 1; b < boxes.size(); b++)
				assertFalse(boxes.get(a).overlaps(boxes.get(b)), boxes.get(a).name() + " overlaps " + boxes.get(b).name());
	}

	@Test
	@DisplayName("A higher panel moves up as far as it has to, but never past the first button or away from its own")
	void highPanelsStayNextToTheButtons()
	{
		assertEquals(MODULE_PANEL_WIDTH, ONE_SLOT, "one slot makes a square");

		for (int height = ONE_SLOT; height <= MODULE_COLUMN_HEIGHT; height++)
			for (int index = 0; index < MODULE_COUNT; index++)
			{
				String panel = "panel " + index + " of height " + height;
				int buttonTop = moduleButtonY(index);
				int buttonBottom = buttonTop + MODULE_BUTTON_SIZE;
				int top = modulePanelY(index, height);

				assertTrue(top >= 0, panel + " starts above the first button");
				assertTrue(top + height <= Math.max(MODULE_COLUMN_HEIGHT, buttonBottom), panel + " is too low");
				assertTrue(top <= buttonTop && top + height >= buttonBottom, panel + " isn't next to its button");
			}
	}

	@Test
	@DisplayName("Eight slots fit, nine don't")
	void slotLimit()
	{
		assertTrue(modulePanelHeight(8, 0) <= MODULE_COLUMN_HEIGHT);
		assertFalse(modulePanelHeight(9, 0) <= MODULE_COLUMN_HEIGHT);
	}

	@Test
	@DisplayName("Slots and the room beside them are centred together, and stay off the panel's edges")
	void roomBesideTheSlots()
	{
		assertEquals(MODULE_PANEL_BORDER, moduleSlotX(0), "the slots alone");

		for (int room = 0; room <= MAX_ROOM_BESIDE_SLOTS; room++)
		{
			int left = moduleSlotX(room);
			int right = MODULE_PANEL_WIDTH - left - SLOT_SIZE - room;
			assertTrue(left >= 3 && right >= 3, "on the panel's edge with " + room);
			assertTrue(right - left == 0 || right - left == 1, "not centred with " + room);
		}
	}

	@Test
	@DisplayName("The image reaches past the panel just far enough for the widest button and module panel, on both sides")
	void sideMarginFitsWhatHangsOffThePanel()
	{
		int button = MODULE_BUTTON_SIZE;
		int withPanel = MODULE_BUTTON_SIZE + MODULE_PANEL_WIDTH;
		int sixth = MODULES_PER_COLUMN;

		assertEquals(0, sideMargin(0, index -> false), "nothing hangs off the panel");
		assertEquals(button, sideMargin(2, index -> false), "buttons alone");
		assertEquals(withPanel, sideMargin(3, index -> index == 1), "a panel on the right");
		assertEquals(withPanel, sideMargin(sixth + 1, index -> index == sixth), "a panel on the left");
	}

	private record Box(String name, int x, int y, int size)
	{
		boolean overlaps(Box other)
		{
			return x < other.x + other.size && other.x < x + size && y < other.y + other.size && other.y < y + size;
		}
	}
}

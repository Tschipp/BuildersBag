// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.menu;

import tschipp.buildersbag.api.BagModule;

import java.util.function.IntPredicate;

/** Has to match the GUI texture. */
public final class BagMenuLayout
{
	public static final int SLOT_SIZE = 18;
	public static final int PANEL_WIDTH = 176;
	public static final int LEFT_OFFSET = 7;
	public static final int TOP_OFFSET = 15;
	public static final int INV_OFFSET = 14;
	public static final int HOTBAR_OFFSET = 4;
	public static final int BOTTOM_OFFSET = 7;

	public static final int GRID_LEFT = LEFT_OFFSET + 1;
	public static final int GRID_TOP = TOP_OFFSET + 1;

	public static final int SELECTED_SLOT_X = 80;
	public static final int SELECTED_SLOT_Y = -24;
	public static final int SELECTED_PANEL_X = 72;
	public static final int SELECTED_PANEL_Y = -32;
	public static final int PANEL_TILE = 32;

	public static final int COMPACT_BUTTON_X = SELECTED_PANEL_X;
	public static final int COMPACT_BUTTON_SIZE = 32;

	public static final int MODULES_PER_COLUMN = 5;
	public static final int MODULE_BUTTON_SIZE = 32;
	public static final int MODULE_ROW_HEIGHT = 34;
	public static final int MODULE_COLUMN_HEIGHT = (MODULES_PER_COLUMN - 1) * MODULE_ROW_HEIGHT + MODULE_BUTTON_SIZE;

	public static final int MODULE_PANEL_WIDTH = PANEL_TILE;
	public static final int MODULE_PANEL_BORDER = 7;
	public static final int MAX_ROOM_BESIDE_SLOTS = MODULE_PANEL_WIDTH - 2 * 3 - SLOT_SIZE;

	private BagMenuLayout()
	{
	}

	public static int inventoryTop(int rows)
	{
		return GRID_TOP + rows * SLOT_SIZE + INV_OFFSET;
	}

	public static int panelHeight(int rows)
	{
		return TOP_OFFSET + (rows + 4) * SLOT_SIZE + HOTBAR_OFFSET + INV_OFFSET + BOTTOM_OFFSET;
	}

	public static boolean isModuleOnLeft(int index)
	{
		return index >= MODULES_PER_COLUMN;
	}

	public static int moduleButtonX(int index)
	{
		return isModuleOnLeft(index) ? -MODULE_BUTTON_SIZE : PANEL_WIDTH;
	}

	public static int moduleButtonY(int index)
	{
		return (isModuleOnLeft(index) ? index - MODULES_PER_COLUMN : index) * MODULE_ROW_HEIGHT;
	}

	public static int modulePanelX(int index)
	{
		return isModuleOnLeft(index) ? moduleButtonX(index) - MODULE_PANEL_WIDTH : moduleButtonX(index) + MODULE_BUTTON_SIZE;
	}

	public static int modulePanelY(int index, int height)
	{
		int buttonY = moduleButtonY(index);
		int bottom = Math.max(MODULE_COLUMN_HEIGHT, buttonY + MODULE_BUTTON_SIZE);
		return Math.min(buttonY, bottom - height);
	}

	public static int moduleSlotX(int roomBeside)
	{
		return (MODULE_PANEL_WIDTH - SLOT_SIZE - roomBeside) / 2;
	}

	public static int modulePanelHeight(int slots, int extraHeight)
	{
		return 2 * MODULE_PANEL_BORDER + slots * SLOT_SIZE + extraHeight;
	}

	public static int modulePanelHeight(BagModule module)
	{
		int slots = BagModule.slotsOf(module).size();
		int extraHeight = module.extraPanelHeight();
		return slots == 0 && extraHeight == 0 ? 0 : modulePanelHeight(slots, extraHeight);
	}

	/** Keeps recipe viewers from covering the module buttons. The same on both sides, so the panel stays centred. */
	public static int sideMargin(int moduleCount, IntPredicate hasPanel)
	{
		int margin = 0;

		for (int index = 0; index < moduleCount; index++)
		{
			int left = moduleButtonX(index);
			int right = left + MODULE_BUTTON_SIZE;

			if (hasPanel.test(index))
			{
				left = Math.min(left, modulePanelX(index));
				right = Math.max(right, modulePanelX(index) + MODULE_PANEL_WIDTH);
			}

			margin = Math.max(margin, Math.max(-left, right - PANEL_WIDTH));
		}

		return margin;
	}
}
